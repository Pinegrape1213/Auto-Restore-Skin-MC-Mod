package net.pinegrape1213.ars.client.loader;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.scan.*;
import net.pinegrape1213.ars.client.storage.*;
import net.pinegrape1213.ars.client.storage.entry.WorldStorageEntry;
import net.pinegrape1213.ars.skin.*;

import java.util.*;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public final class SkinPreloader {

    private static final AtomicLong GENERATION = new AtomicLong();

    private static final Set<UUID> KNOWN_NPCS = ConcurrentHashMap.newKeySet(),
            KNOWN_PLAYERS = ConcurrentHashMap.newKeySet();

    private static final Queue<GameProfile> NPC_QUEUE = new ConcurrentLinkedQueue<>(),
            PLAYER_QUEUE = new ConcurrentLinkedQueue<>();

    private static final Set<UUID> QUEUED_NPCS = ConcurrentHashMap.newKeySet(),
            QUEUED_PLAYERS = ConcurrentHashMap.newKeySet(),
            LOADING_PLAYERS = ConcurrentHashMap.newKeySet();

    private static final Queue<MannequinProfile> MANNEQUIN_QUEUE = new ConcurrentLinkedQueue<>();
    private static final Set<Integer> KNOWN_MANNEQUINS = ConcurrentHashMap.newKeySet();
    private static final Set<Integer> QUEUED_MANNEQUINS = ConcurrentHashMap.newKeySet();

    private static final ConcurrentHashMap<UUID, Long> RETRY_AFTER = new ConcurrentHashMap<>();

    private static final long RETRY_DELAY_MS = 2000L;

    private SkinPreloader() {}

    // ============================================================
    // TICK
    // ============================================================

    public static void tick(Minecraft mc) {
        if (mc == null || mc.getConnection() == null || mc.level == null) return;

        //NPC SCAN

        List<GameProfile> npcs = ScanGameprofileEntity.getNpcProfiles();
        if (npcs != null) for (GameProfile profile : npcs) {
            if (profile == null || profile.id() == null) continue;
            UUID uuid = profile.id();
            if (KNOWN_NPCS.contains(uuid)) continue;
            if (LOADING_PLAYERS.contains(uuid)) continue;
            if (!canRetry(uuid)) continue;
            if (QUEUED_NPCS.add(uuid)) NPC_QUEUE.offer(profile);}

        // MANNEQUIN SCAN

        List<MannequinProfile> mannequins = ScanGameprofileEntity.getMannequinProfiles(); for (var mannequin : mannequins) {
            if (KNOWN_MANNEQUINS.contains(mannequin.entityId())) continue;
            if (QUEUED_MANNEQUINS.add(mannequin.entityId())) MANNEQUIN_QUEUE.offer(mannequin);}

        //PLAYER SCAN

        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info == null) continue;
            GameProfile profile = info.getProfile();
            if (profile == null || profile.id() == null) continue;
            UUID uuid = profile.id();
            if (KNOWN_PLAYERS.contains(uuid)) continue;
            if (LOADING_PLAYERS.contains(uuid)) continue;
            if (!canRetry(uuid)) continue;
            if (QUEUED_PLAYERS.add(uuid)) PLAYER_QUEUE.offer(profile);
        }

        GameProfile npc = NPC_QUEUE.poll();
        if (npc != null && npc.id() != null) {QUEUED_NPCS.remove(npc.id()); preloadNpc(npc); return;}

        var mannequin = MANNEQUIN_QUEUE.poll();
        if (mannequin != null) {QUEUED_MANNEQUINS.remove(mannequin.entityId()); preloadMannequin(mannequin); return;}

        GameProfile player = PLAYER_QUEUE.poll();
        if (player != null && player.id() != null) {QUEUED_PLAYERS.remove(player.id()); preloadPlayer(player);}
    }

    // ============================================================
    // NPC
    // ============================================================

    private static void preloadNpc(GameProfile profile) {
        UUID uuid = profile.id(); if (uuid == null) return;
        SkinResult cached = ClientSkinCache.getResult(profile);
        if (cached != null && cached.hasSkin()) {
            ClientSkinManager.setStatus(profile.name(), cached.status());
            ClientSkinManager.setPlayer(profile.name(), cached);
            KNOWN_NPCS.add(uuid); RETRY_AFTER.remove(uuid); return;}
        var properties = profile.properties().get("textures");
        if (properties == null || properties.isEmpty()) {retryLater(uuid); return;}
        String textures = null; for (var property : properties) {
            if (property == null) continue;
            String value = property.value();
            if (value != null && !value.isBlank()) {textures = value; break;}}
        if (textures == null || textures.isBlank()) {retryLater(uuid); return;}
        String skinUrl = ServerSkinDecoder.getSkinUrl(textures);
        String capeUrl = ServerSkinDecoder.getCapeUrl(textures);
        if (skinUrl == null || skinUrl.isBlank()) {retryLater(uuid); return;}
        if (capeUrl != null && capeUrl.isBlank()) capeUrl = null;
        SkinStatus status = UniversalSkinProvider.getSkinStatusFromUrl(skinUrl);
        SkinResult result = new SkinResult(profile.name(), profile.id(), skinUrl, capeUrl, textures, status);
        ClientSkinCache.putResult(profile, result); ClientSkinManager.setStatus(profile.name(), status);
        ClientSkinManager.setPlayer(profile.name(), result); KNOWN_NPCS.add(uuid); RETRY_AFTER.remove(uuid);}

    // ============================================================
    // Mannequin
    // ============================================================

    private static void preloadMannequin(MannequinProfile mannequin) {
        UUID profileUuid = mannequin.profileUuid(), resolveUuid = mannequin.resolveUuid(); if (resolveUuid == null) return;
        String name = mannequin.name(); GameProfile profile = new GameProfile(resolveUuid, name);
        if (profileUuid != null) ClientSkinCache.putAlias(profileUuid, resolveUuid);
        SkinResult cached = ClientSkinCache.getResult(resolveUuid); if (cached != null && cached.hasSkin()) {
            ClientSkinManager.setPlayer(name, cached); KNOWN_MANNEQUINS.add(mannequin.entityId()); return;}
        long generation = GENERATION.get(); ClientSkinManager.setStatus(name, SkinStatus.DOWNLOADING);
        CompletableFuture.runAsync(() -> {SkinResult result;
            try {result = UniversalSkinProvider.findSkin(profile);} catch (Exception e) {return;}
            if (generation != GENERATION.get()) return;
            if (result == null || !result.hasSkin()) return;
            ClientSkinCache.putResult(profile, result); KNOWN_MANNEQUINS.add(mannequin.entityId());
        });
    }

    // ============================================================
    // PLAYER
    // ============================================================

    private static void preloadPlayer(GameProfile profile) {
        UUID uuid = profile.id(); if (uuid == null) return;
        SkinResult cached = ClientSkinCache.getResult(profile); if (cached != null && cached.hasSkin()) {
            ClientSkinManager.setPlayer(profile.name(), cached);
            KNOWN_PLAYERS.add(uuid); RETRY_AFTER.remove(uuid); return;}
        WorldStorageEntry worldEntry = StorageFileCache.findWorldUuid(uuid.toString());
        if (worldEntry != null && StorageFileHasher.worldVerify(worldEntry) && StorageFileImage.isSkin(worldEntry.skinImage)) {
            SkinResult result = new SkinResult(profile.name(), uuid, worldEntry.skinUrl, worldEntry.capeUrl, null, worldEntry.status);
            ClientSkinCache.putResult(profile, result);
            ClientSkinManager.setPlayer(profile.name(), result); KNOWN_PLAYERS.add(uuid); RETRY_AFTER.remove(uuid); return;}
        long generation = GENERATION.get(); ClientSkinManager.setStatus(profile.name(), SkinStatus.DOWNLOADING);
        LOADING_PLAYERS.add(uuid); CompletableFuture.runAsync(() -> {try {
                SkinResult result = UniversalSkinProvider.findSkin(profile); if (generation != GENERATION.get()) return;
                if (result == null || result.isNoInternet() || !result.hasSkin()) {retryLater(uuid, generation); return;}
                ClientSkinCache.putResult(profile, result); ClientSkinManager.setPlayer(profile.name(), result);
                KNOWN_PLAYERS.add(uuid); RETRY_AFTER.remove(uuid);
            } catch (Exception e) {retryLater(uuid, generation);} finally {
                if (generation == GENERATION.get()) LOADING_PLAYERS.remove(uuid);}});
    }

    // ============================================================
    // RETRY
    // ============================================================

    private static boolean canRetry(UUID uuid) {
        Long retry = RETRY_AFTER.get(uuid); if (retry == null) return true;
        return System.currentTimeMillis() >= retry;}

    private static void retryLater(UUID uuid) {retryLater(uuid, GENERATION.get());}

    private static void retryLater(UUID uuid, long generation) {
        if (uuid == null || generation != GENERATION.get()) return;
        RETRY_AFTER.put(uuid, System.currentTimeMillis() + RETRY_DELAY_MS);
    }

    // ============================================================
    // CLEAR
    // ============================================================

    public static void clear() {GENERATION.incrementAndGet(); KNOWN_NPCS.clear(); KNOWN_PLAYERS.clear(); NPC_QUEUE.clear();
        PLAYER_QUEUE.clear(); QUEUED_NPCS.clear(); QUEUED_PLAYERS.clear(); LOADING_PLAYERS.clear(); RETRY_AFTER.clear();
        MANNEQUIN_QUEUE.clear(); KNOWN_MANNEQUINS.clear(); QUEUED_MANNEQUINS.clear();}

    // ============================================================
    // REFRESH
    // ============================================================

    public static void refresh() {clear(); Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getConnection() == null || mc.level == null) return;
        tick(mc);
    }
}