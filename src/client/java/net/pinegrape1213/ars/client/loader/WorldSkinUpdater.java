package net.pinegrape1213.ars.client.loader;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Util;
import net.pinegrape1213.ars.client.ARSClient;
import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.scan.ScanGameprofileEntity;
import net.pinegrape1213.ars.client.skin.SkinDownloader;
import net.pinegrape1213.ars.client.storage.StorageFileCache;
import net.pinegrape1213.ars.client.storage.StorageFileDownloader;
import net.pinegrape1213.ars.client.storage.StorageFileHasher;
import net.pinegrape1213.ars.client.storage.StorageFileImage;
import net.pinegrape1213.ars.client.storage.entry.AccountStorageEntry;
import net.pinegrape1213.ars.client.storage.entry.WorldStorageEntry;
import net.pinegrape1213.ars.client.storage.io.SkinStorageIO;
import net.pinegrape1213.ars.skin.ServerSkinDecoder;
import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;
import net.pinegrape1213.ars.skin.UniversalSkinProvider;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;

public final class WorldSkinUpdater {

    private static final Executor UPDATE_EXECUTOR = Util.nonCriticalIoPool().forName("arsWorldSkinUpdate");
    private static final AtomicLong GENERATION = new AtomicLong();

    private static volatile boolean worldReady = false;
    private static volatile boolean hasRefreshed = false;
    private static int tickCounter = 0;
    private static final int INITIAL_DELAY_TICKS = 40;

    private WorldSkinUpdater() {}

    public static void registerEvents() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            worldReady = false; hasRefreshed = false; tickCounter = 0;});
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || client.player == null) return;
            if (!worldReady) {tickCounter++;
                if (tickCounter >= INITIAL_DELAY_TICKS) {worldReady = true; refresh(client);}}});
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {reset(); cancel();});
    }

    public static void reset() {worldReady = false; hasRefreshed = false; tickCounter = 0;}

    public static CompletableFuture<Void> refresh(Minecraft mc) {
        if (mc == null || mc.level == null || mc.getConnection() == null || !worldReady)
            return CompletableFuture.completedFuture(null);
        if (hasRefreshed) return CompletableFuture.completedFuture(null);
        hasRefreshed = true; restoreLoadedPlayers(); final long generation = GENERATION.incrementAndGet();
        return CompletableFuture.runAsync(() -> {
            if (generation != GENERATION.get()) return;
            final List<StoredProfile> stored = snapshotStoredEntries();
            if (stored.isEmpty()) return;
            final List<ProfileSnapshot> profiles = snapshotCurrentProfiles(mc);
            if (profiles.isEmpty()) return;
            checkProfilesAsync(generation, stored, profiles);
        }, UPDATE_EXECUTOR).exceptionally(throwable -> null);
    }

    public static void cancel() {GENERATION.incrementAndGet();}

    private static void checkProfilesAsync(
            long generation, List<StoredProfile> stored, List<ProfileSnapshot> profiles) {
        Map<UUID, StoredProfile> byUuid = new HashMap<>();
        Map<String, List<StoredProfile>> byName = new HashMap<>();
        for (StoredProfile entry : stored) {
            if (entry.uuid != null) byUuid.put(entry.uuid, entry);
            if (entry.playerName != null && !entry.playerName.isBlank())
                byName.computeIfAbsent(entry.playerName, ignored -> new ArrayList<>()).add(entry);}

        for (ProfileSnapshot snapshot : profiles) {
            if (generation != GENERATION.get()) break;
            if (!ARSClient.hasInternet) break;
            if (snapshot == null || snapshot.profile == null) continue;
            GameProfile profile = snapshot.profile; CompletableFuture.runAsync(() -> {try {
                if (generation != GENERATION.get() || !ARSClient.hasInternet) return;

                SkinResult current = resolveCurrentSkin(profile, snapshot.npc);
                if (current == null) return;

                if (current.isNoInternet()) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc != null) mc.execute(() -> ARSClient.notifyConnectionLost(mc));
                    return;}

                if (!current.hasSkin()) return;
                StoredProfile storedEntry = byUuid.get(profile.id());
                if (storedEntry == null && current.id() != null) storedEntry = byUuid.get(current.id());
                if (storedEntry == null && profile.name() != null) {
                    List<StoredProfile> sameName = byName.get(profile.name());
                    if (sameName != null && sameName.size() == 1) storedEntry = sameName.get(0);}
                if (storedEntry == null) return;
                final StoredProfile target = storedEntry;
                final String currentSkinUrl = current.skinUrl(), currentCapeUrl = current.capeUrl();
                final SkinStatus currentStatus = resolveStatus(current);
                boolean skinUrlChanged = !SkinStorageIO.safe(target.skinUrl).equals(SkinStorageIO.safe(currentSkinUrl)),
                        capeUrlChanged = !SkinStorageIO.safe(target.capeUrl).equals(SkinStorageIO.safe(currentCapeUrl)),
                        statusChanged = target.status != currentStatus;
                StorageFileDownloader.downloadAsync(currentSkinUrl)
                        .thenAcceptAsync(png -> {
                            if (generation != GENERATION.get()) return;
                            if (png == null || png.length == 0) return;
                            String oldHash = StorageFileHasher.imageHash(target.skinImage);
                            String newHash = StorageFileHasher.imageHash(png);
                            boolean imageChanged = !oldHash.equals(newHash);
                            if (!imageChanged && !skinUrlChanged && !capeUrlChanged && !statusChanged) return;
                            Minecraft.getInstance().execute(() -> {
                                if (generation != GENERATION.get()) return;
                                applyChangeAndReload(profile, current, target, png, imageChanged);
                            });
                        }, UPDATE_EXECUTOR);
                } catch (Exception ignored) {}
            }, UPDATE_EXECUTOR);
        }
    }

    private static SkinResult resolveCurrentSkin(GameProfile profile, boolean npc) {
        if (profile == null || profile.id() == null) return null;
        if (npc) {String textures = firstTexture(profile);
            if (textures != null && !textures.isBlank()) {
                String skinUrl = ServerSkinDecoder.getSkinUrl(textures);
                String capeUrl = ServerSkinDecoder.getCapeUrl(textures);
                if (skinUrl != null && !skinUrl.isBlank()) {
                    SkinStatus status = UniversalSkinProvider.getSkinStatusFromUrl(skinUrl);
                    return new SkinResult(profile.name(), profile.id(), skinUrl, capeUrl, textures, status);}}
            return null;}
        try {return UniversalSkinProvider.findSkin(profile);} catch (Exception ignored) {return null;}
    }

    private static SkinStatus resolveStatus(SkinResult result) {
        if (result == null) return SkinStatus.NO_SKIN;
        if (result.status() != null) return result.status();
        return UniversalSkinProvider.getSkinStatusFromUrl(result.skinUrl());
    }

    private static String firstTexture(GameProfile profile) {
        var properties = profile.properties().get("textures");
        if (properties == null || properties.isEmpty()) return null;
        for (var property : properties) {
            if (property == null) continue;
            String value = property.value();
            if (value != null && !value.isBlank()) return value;}
        return null;
    }

    private static List<StoredProfile> snapshotStoredEntries() {
        List<StoredProfile> snapshot = new ArrayList<>();
        for (WorldStorageEntry entry : StorageFileCache.worldEntries()) {
            if (entry == null) continue;
            UUID uuid = null; try {
                if (entry.uuid != null && !entry.uuid.isBlank()) uuid = UUID.fromString(entry.uuid);
            } catch (IllegalArgumentException ignored) {}
            if (uuid == null && (entry.playerName == null || entry.playerName.isBlank())) continue;
            snapshot.add(new StoredProfile(
                    entry.playerName, uuid, entry.skinUrl, entry.capeUrl,
                    entry.status, entry.skinImage, entry.capeImage, entry.verify));}
        return snapshot;
    }

    private static List<ProfileSnapshot> snapshotCurrentProfiles(Minecraft mc) {
        Map<UUID, ProfileSnapshot> profiles = new HashMap<>();
        Collection<PlayerInfo> online = mc.getConnection().getOnlinePlayers();
        for (PlayerInfo info : online) {
            if (info == null || info.getProfile() == null) continue;
            GameProfile profile = info.getProfile();
            if (profile.id() != null) profiles.putIfAbsent(profile.id(), new ProfileSnapshot(profile, false));}
        for (GameProfile npc : ScanGameprofileEntity.getNpcProfiles()) {
            if (npc == null || npc.id() == null) continue;
            profiles.putIfAbsent(npc.id(), new ProfileSnapshot(npc, true));}
        return new ArrayList<>(profiles.values());
    }

    private static void applyChangeAndReload(
            GameProfile profile, SkinResult current, StoredProfile old, byte[] png, boolean imageChanged) {
        if (profile == null || current == null || old == null) return;

        SkinStatus newStatus = resolveStatus(current);
        WorldStorageEntry replacement = new WorldStorageEntry();
        replacement.playerName = profile.name() == null ? old.playerName : profile.name();
        replacement.uuid = old.uuid == null ? profile.id().toString() : old.uuid.toString();
        replacement.skinUrl = SkinStorageIO.safe(current.skinUrl());
        replacement.skinImage = imageChanged ? png : old.skinImage;
        replacement.capeUrl = SkinStorageIO.safe(current.capeUrl());
        replacement.capeImage = old.capeImage;
        replacement.status = newStatus;
        replacement.verify = StorageFileHasher.createWorldVerify(replacement);

        WorldStorageEntry currentEntry = findCurrentEntry(old);
        if (currentEntry == null) return;
        if (!StorageFileCache.replaceWorld(currentEntry.verify, replacement)) return;

        SkinResult updatedResult = new SkinResult(
                profile.name(), profile.id(), replacement.skinUrl,
                replacement.capeUrl, current.textures(), replacement.status);

        ClientSkinCache.remove(profile);
        ClientSkinCache.putResult(profile, updatedResult);
        if (replacement.playerName != null && !replacement.playerName.isBlank())
            ClientSkinManager.setPlayer(replacement.playerName, updatedResult);

        SkinDownloader.loadWorld(profile, updatedResult);
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.getSkinManager() != null) mc.getSkinManager().get(profile);}

    private static WorldStorageEntry findCurrentEntry(StoredProfile old) {
        if (old.verify == null || old.verify.isBlank()) return null;
        return StorageFileCache.findWorldVerify(old.verify);}

    private static final class ProfileSnapshot {
        private final GameProfile profile; private final boolean npc;
        private ProfileSnapshot(GameProfile profile, boolean npc) {this.profile = profile; this.npc = npc;}
    }

    private static final class StoredProfile {
        private final String playerName, skinUrl, capeUrl, verify;
        private final UUID uuid; private final SkinStatus status;
        private final byte[] skinImage, capeImage;

        private StoredProfile(
                String playerName, UUID uuid, String skinUrl, String capeUrl,
                SkinStatus status, byte[] skinImage, byte[] capeImage, String verify) {
            this.playerName = playerName; this.uuid = uuid; this.skinUrl = skinUrl; this.capeUrl = capeUrl;
            this.status = status; this.skinImage = skinImage == null ? new byte[0] : skinImage;
            this.capeImage = capeImage == null ? new byte[0] : capeImage; this.verify = verify;}
    }

    private static void restoreLoadedPlayers() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.getConnection() == null) return;
        Set<UUID> currentUuids = new HashSet<>(); Set<String> currentNames = new HashSet<>();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info == null || info.getProfile() == null) continue;
            GameProfile profile = info.getProfile();
            if (profile.id() != null) currentUuids.add(profile.id());
            if (profile.name() != null && !profile.name().isBlank()) currentNames.add(profile.name());}
        for (GameProfile profile : ScanGameprofileEntity.getNpcProfiles()) {
            if (profile == null) continue;
            if (profile.id() != null) currentUuids.add(profile.id());
            if (profile.name() != null && !profile.name().isBlank()) currentNames.add(profile.name());}
        if (currentUuids.isEmpty() && currentNames.isEmpty()) return;
        for (WorldStorageEntry entry : StorageFileCache.worldEntries()) {
            if (entry == null) continue;
            if (!StorageFileHasher.worldVerify(entry)) continue;
            if (!StorageFileImage.isSkin(entry.skinImage)) continue;
            if (entry.playerName == null || entry.playerName.isBlank()) continue;
            UUID uuid = null; try {if (entry.uuid != null && !entry.uuid.isBlank()) uuid = UUID.fromString(entry.uuid);
            } catch (IllegalArgumentException ignored) {}
            boolean matches = uuid != null && currentUuids.contains(uuid);
            if (!matches) matches = currentNames.contains(entry.playerName);
            if (!matches) continue;
            SkinResult result = new SkinResult(entry.playerName, uuid, SkinStorageIO.safe(entry.skinUrl),
                    SkinStorageIO.safe(entry.capeUrl), null, entry.status);
            if (!result.hasSkin()) continue;
            ClientSkinManager.setPlayer(entry.playerName, result);
        }

        GameProfile accountProfile = mc.getGameProfile();
        if (accountProfile == null || accountProfile.id() == null) return;
        AccountStorageEntry accountEntry = StorageFileCache.findAccountUuid(accountProfile.id().toString());
        if (accountEntry == null) return;
        if (!StorageFileHasher.accountVerify(accountEntry)) return;
        if (!StorageFileImage.isSkin(accountEntry.skinImage)) return;
        String accountName = accountEntry.playerName != null && !accountEntry.playerName.isBlank()
                ? accountEntry.playerName : accountProfile.name();
        SkinResult accountResult = new SkinResult(accountName, accountProfile.id(), SkinStorageIO.safe(accountEntry.skinUrl),
                SkinStorageIO.safe(accountEntry.capeUrl), null, accountEntry.status);
        if (!accountResult.hasSkin()) return;
        ClientSkinManager.setPlayer(accountName, accountResult);
    }
}