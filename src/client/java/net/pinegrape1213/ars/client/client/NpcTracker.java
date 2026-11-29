package net.pinegrape1213.ars.client.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;

import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;
import net.pinegrape1213.ars.skin.UniversalSkinProvider;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class NpcTracker {
    private static final Map<UUID, AbstractClientPlayer> NPCS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> NPC_NAMES = new ConcurrentHashMap<>();
    private static final Set<UUID> FALLBACK_REQUESTED = ConcurrentHashMap.newKeySet();
    private static int tickCounter; private static String lastDimension; private static boolean initialized;
    private NpcTracker() {}

    private record ProfileTextures(String skinUrl, String capeUrl, String textureValue) { }

    public static void initialize() {
        if (initialized) return;
        initialized = true; ClientTickEvents.END_CLIENT_TICK.register(NpcTracker::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());}

    private static void tick(Minecraft mc) {
        if (mc == null || mc.level == null || mc.getConnection() == null) return;
        String dimension = mc.level.dimension().identifier().toString();
        if (lastDimension == null) lastDimension = dimension;
        else if (!lastDimension.equals(dimension)) {clear(); lastDimension = dimension;}
        if (++tickCounter < 5) return;
        tickCounter = 0; scan(mc);}

    public static void scan(Minecraft mc) {
        if (mc == null || mc.level == null || mc.getConnection() == null) return;
        Map<String, PlayerInfo> tabByName = new ConcurrentHashMap<>(); Set<UUID> tabUuids = ConcurrentHashMap.newKeySet();
        Collection<PlayerInfo> online = mc.getConnection().getOnlinePlayers();

        for (PlayerInfo info : online) {
            if (info == null || info.getProfile() == null) continue;
            GameProfile profile = info.getProfile();
            if (profile.name() == null || profile.name().isBlank()) continue;
            String key = normalize(profile.name()); tabByName.putIfAbsent(key, info);
            if (profile.id() != null) tabUuids.add(profile.id());
            cacheProfileTexture(profile);}

        Set<UUID> currentNpcIds = ConcurrentHashMap.newKeySet();
        Map<String, Integer> entityNameCounts = new ConcurrentHashMap<>();

        for (AbstractClientPlayer entity : mc.level.players()) {
            if (entity == null || entity.getGameProfile() == null) continue;
            String name = entity.getGameProfile().name();
            if (name == null || name.isBlank()) continue;
            entityNameCounts.merge(normalize(name), 1, Integer::sum);}

        for (AbstractClientPlayer entity : mc.level.players()) {
            if (entity == null || entity.getGameProfile() == null) continue;
            GameProfile entityProfile = entity.getGameProfile();
            if (entityProfile.id() == null) continue;
            String name = entityProfile.name();
            PlayerInfo matchingPlayer = name == null ? null : tabByName.get(normalize(name));
            boolean uuidIsInTab = tabUuids.contains(entityProfile.id()),
                    duplicateName = name != null && entityNameCounts.getOrDefault(normalize(name), 0) > 1,
                    isPlayer = uuidIsInTab || (matchingPlayer != null && !duplicateName);
            if (isPlayer) {
                NPCS.remove(entityProfile.id()); NPC_NAMES.remove(entityProfile.id());
                FALLBACK_REQUESTED.remove(entityProfile.id()); continue;}
            currentNpcIds.add(entityProfile.id()); NPCS.put(entityProfile.id(), entity);
            NPC_NAMES.put(entityProfile.id(), name == null ? "" : name); processNpc(entityProfile, name, tabByName);}

        NPCS.keySet().removeIf(uuid -> !currentNpcIds.contains(uuid));
        NPC_NAMES.keySet().removeIf(uuid -> !currentNpcIds.contains(uuid));
        FALLBACK_REQUESTED.removeIf(uuid -> !currentNpcIds.contains(uuid));
    }

    private static void processNpc(GameProfile npcProfile, String npcName, Map<String, PlayerInfo> tabByName) {
        if (npcProfile == null || npcProfile.id() == null) return;

        if (npcName != null && !npcName.isBlank()) {
            PlayerInfo sameName = tabByName.get(normalize(npcName));
            if (sameName != null) {
                GameProfile playerProfile = sameName.getProfile();
                SkinResult playerResult = ClientSkinCache.getResult(playerProfile);
                if (playerResult != null && playerResult.hasSkin()) {
                    copyResultToNpc(npcProfile, playerResult); triggerSkinLoad(npcProfile); return;}
                if (cacheProfileTexture(playerProfile)) {
                    playerResult = ClientSkinCache.getResult(playerProfile);
                    if (playerResult != null && playerResult.hasSkin()) {
                        copyResultToNpc(npcProfile, playerResult); triggerSkinLoad(npcProfile); return;}
                }
            }
        }

        if (cacheProfileTexture(npcProfile)) {triggerSkinLoad(npcProfile); return;}

        if (FALLBACK_REQUESTED.add(npcProfile.id())) {
            CompletableFuture.runAsync(() -> {try {
                    SkinResult result = UniversalSkinProvider.findSkin(npcProfile);
                    if (result == null) {FALLBACK_REQUESTED.remove(npcProfile.id()); return;}
                    if (result.isNoInternet()) {FALLBACK_REQUESTED.remove(npcProfile.id()); return;}
                    if (!result.hasSkin()) return;
                    ClientSkinCache.putResult(npcProfile, result); triggerSkinLoad(npcProfile);
                } catch (Exception ignored) {FALLBACK_REQUESTED.remove(npcProfile.id());}
            });
        }
    }

    private static boolean cacheProfileTexture(GameProfile profile) {
        if (profile == null || profile.id() == null) return false;
        var properties = profile.properties().get("textures");
        if (properties == null || properties.isEmpty()) return false;
        for (var property : properties) {
            if (property == null || property.value() == null) continue;
            String encoded = property.value(); if (encoded.isBlank()) continue;
            ProfileTextures textures = decodeTextures(encoded);
            if (textures == null || textures.skinUrl() == null || textures.skinUrl().isBlank()) continue;
            SkinResult result = new SkinResult(profile.name(), profile.id(), textures.skinUrl(),
                    textures.capeUrl(), textures.textureValue(), SkinStatus.CUSTOM_URL_SKIN);
            ClientSkinCache.putResult(profile, result);
            return true;}
        return false;
    }

    private static void copyResultToNpc(GameProfile npc, SkinResult playerResult) {
        if (npc == null || npc.id() == null || playerResult == null) return;
        String textures = playerResult.textures();
        ClientSkinCache.putResult(npc, new SkinResult(npc.name(), npc.id(), playerResult.skinUrl(), playerResult.capeUrl(),
                textures, playerResult.status()));
    }

    private static void triggerSkinLoad(GameProfile profile) {
        if (profile == null || profile.id() == null) return;
        try {Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {try {mc.getSkinManager().get(profile);} catch (Exception ignored) {}});
        } catch (Exception ignored) {}
    }

    private static ProfileTextures decodeTextures(String encoded) {
        try {
            byte[] bytes = Base64.getDecoder().decode(encoded);
            String json = new String(bytes, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!root.has("textures") || !root.get("textures").isJsonObject()) return null;
            JsonObject textures = root.getAsJsonObject("textures"); String skinUrl = null, capeUrl = null;

            if (textures.has("SKIN") && textures.get("SKIN").isJsonObject()) {
                JsonObject skin = textures.getAsJsonObject("SKIN");
                if (skin.has("url") && skin.get("url").isJsonPrimitive()) skinUrl = skin.get("url").getAsString();}

            if (textures.has("CAPE") && textures.get("CAPE").isJsonObject()) {
                JsonObject cape = textures.getAsJsonObject("CAPE");
                if (cape.has("url") && cape.get("url").isJsonPrimitive()) capeUrl = cape.get("url").getAsString();}
            if (skinUrl != null && skinUrl.isBlank()) skinUrl = null;
            if (capeUrl != null && capeUrl.isBlank()) capeUrl = null;
            if (skinUrl == null) return null;
            return new ProfileTextures(skinUrl, capeUrl, encoded);
        } catch (Exception ignored) {return null;}
    }

    private static String normalize(String name) {return name.toLowerCase(java.util.Locale.ROOT);}

    public static boolean isNpc(UUID uuid) {return uuid != null && NPCS.containsKey(uuid);}

    public static boolean isNpc(GameProfile profile) {return profile != null && isNpc(profile.id());}

    public static String getNpcName(UUID uuid) {return uuid == null ? null : NPC_NAMES.get(uuid);}

    public static Collection<AbstractClientPlayer> getNpcs() {return Collections.unmodifiableCollection(NPCS.values());}

    public static int size() {return NPCS.size();}

    public static void clear() {
        NPCS.clear(); NPC_NAMES.clear(); FALLBACK_REQUESTED.clear(); tickCounter = 0; lastDimension = null;
    }
}
