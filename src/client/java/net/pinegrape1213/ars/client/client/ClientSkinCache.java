package net.pinegrape1213.ars.client.client;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.PlayerSkin;
import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientSkinCache {
    private static final Map<UUID, SkinResult> RESULT_CACHE = new ConcurrentHashMap<>();
    private static final Map<UUID, PlayerSkin> SKIN_CACHE = new ConcurrentHashMap<>();
    private static final Map<UUID, UUID> ALIAS = new ConcurrentHashMap<>();
    private static final Map<UUID, CompletableFuture<Optional<PlayerSkin>>> PENDING = new ConcurrentHashMap<>();

    private ClientSkinCache() {}

    //========================================================
    // Skin Result
    //========================================================

    public static void putResult(GameProfile profile, SkinResult result) {
        if (profile == null || profile.id() == null || result == null) return;
        RESULT_CACHE.put(profile.id(), result);
        if (result.id() != null) RESULT_CACHE.put(result.id(), result);
        String name = profile.name();
        if (name != null && !name.isBlank()) ClientSkinManager.setPlayer(name, result);}

    public static SkinResult getResult(GameProfile profile) {
        if (profile == null) return null;
        return getResult(profile.id());}

    public static SkinResult getResult(UUID uuid) {
        if (uuid == null) return null;
        SkinResult result = RESULT_CACHE.get(uuid);
        if (result != null) return result;
        UUID alias = ALIAS.get(uuid);
        if (alias != null) return RESULT_CACHE.get(alias);
        return null;}

    //========================================================
    // Player Skin
    //========================================================

    public static void putSkin(GameProfile profile, PlayerSkin skin) {
        if (profile == null || profile.id() == null || skin == null) return;
        putSkin(profile.id(), skin);}

    public static void putSkin(UUID uuid, PlayerSkin skin) {
        if (uuid == null || skin == null) return;
        SKIN_CACHE.put(uuid, skin); UUID alias = ALIAS.get(uuid);
        if (alias != null) SKIN_CACHE.put(alias, skin);}

    public static PlayerSkin getSkin(GameProfile profile) {
        if (profile == null) return null;
        return getSkin(profile.id());}

    public static PlayerSkin getSkin(UUID uuid) {
        if (uuid == null) return null;
        PlayerSkin skin = SKIN_CACHE.get(uuid);
        if (skin != null) return skin;
        UUID alias = ALIAS.get(uuid);
        if (alias != null) return SKIN_CACHE.get(alias);
        return null;}

    //========================================================
    // Alias
    //========================================================

    public static void putAlias(UUID original, UUID resolved) {
        if (original == null || resolved == null) return;
        if (original.equals(resolved)) return;
        ALIAS.put(original, resolved);
        PlayerSkin skin = SKIN_CACHE.get(resolved);
        if (skin != null) SKIN_CACHE.put(original, skin);
        SkinResult result = RESULT_CACHE.get(resolved);
        if (result != null) RESULT_CACHE.put(original, result);
    }

    public static void putAlias(UUID original, UUID resolved, PlayerSkin skin) {
        putAlias(original, resolved);
        if (skin != null) {SKIN_CACHE.put(original, skin); SKIN_CACHE.put(resolved, skin);}
    }

    //========================================================
    // Pending Request
    //========================================================

    public static CompletableFuture<Optional<PlayerSkin>> getPending(UUID uuid) {
        if (uuid == null) return null;
        return PENDING.get(uuid);
    }

    public static void putPending(UUID uuid, CompletableFuture<Optional<PlayerSkin>> future) {
        if (uuid == null || future == null) return;
        PENDING.put(uuid, future); future.whenComplete((r, t) -> PENDING.remove(uuid, future));
    }

    //========================================================
    // Remove
    //========================================================

    public static void remove(GameProfile profile) {
        if (profile == null || profile.id() == null) return;
        UUID uuid = profile.id(), alias = ALIAS.remove(uuid);
        RESULT_CACHE.remove(uuid); SKIN_CACHE.remove(uuid); PENDING.remove(uuid);
        if (alias != null) {RESULT_CACHE.remove(alias); SKIN_CACHE.remove(alias); PENDING.remove(alias);}
    }

    public static void clear() {RESULT_CACHE.clear(); SKIN_CACHE.clear(); ALIAS.clear(); PENDING.clear();}

    public static void clearNonServer() {
        RESULT_CACHE.entrySet().removeIf(entry -> {
            SkinResult result = entry.getValue();
            return result == null || result.status() != SkinStatus.SERVER_SKIN;});

        SKIN_CACHE.keySet().removeIf(uuid -> {
            SkinResult result = RESULT_CACHE.get(uuid);
            return result == null || result.status() != SkinStatus.SERVER_SKIN;});

        ALIAS.entrySet().removeIf(entry -> {
            UUID original = entry.getKey(), resolved = entry.getValue();
            SkinResult result = RESULT_CACHE.get(original);
            if (result == null && resolved != null) result = RESULT_CACHE.get(resolved);
            return result == null || result.status() != SkinStatus.SERVER_SKIN;});

        PENDING.keySet().removeIf(uuid -> {
            SkinResult result = RESULT_CACHE.get(uuid);
            return result == null || result.status() != SkinStatus.SERVER_SKIN;});
    }

    public static void clearPending() {PENDING.clear();}

    public static void clearResult() {RESULT_CACHE.clear(); ALIAS.clear();}

    public static void clearSkin() {SKIN_CACHE.clear();}
}