package net.pinegrape1213.ars.skin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

public final class GameProfileResolver {

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private GameProfileResolver() {}

    //========================================================
    // Offline UUID
    //========================================================

    public static UUID offlineUuid(String name) {
        if (name == null || name.isBlank()) return null;
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));}

    public static boolean isOffline(GameProfile profile) {
        if (profile == null) return false;
        return isOffline(profile.id(), profile.name());}

    public static boolean isOffline(UUID uuid, String name) {
        if (uuid == null || name == null || name.isBlank()) return false;
        UUID offline = offlineUuid(name); return offline != null && offline.equals(uuid);}

    public static boolean isOnline(GameProfile profile) {return profile != null && !isOffline(profile);}

    //========================================================
    // Resolve UUID -> Name
    //========================================================

    public static String getName(UUID uuid) {return uuid == null ? null : getName(uuid.toString());}

    public static String getName(String uuid) {
        if (uuid == null || uuid.isBlank()) return null;
        String clean = uuid.replace("-", ""), name = getMinecraftName(clean);
        if (name != null) return name;
        return getElyName(clean);
    }

    //========================================================
    // Mojang UUID -> Name
    //========================================================

    public static String getMinecraftName(UUID uuid) {
        return uuid == null ? null : getMinecraftName(uuid.toString());
    }

    public static String getMinecraftName(String uuid) {try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(
                    "https://sessionserver.mojang.com/session/minecraft/profile/" + uuid.replace("-", "")
            )).timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return null;
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            if (!json.has("name")) return null;
            return json.get("name").getAsString();} catch (Exception ignored) {}
        return null;
    }

    //========================================================
    // Ely UUID -> Name
    //========================================================

    public static String getElyName(UUID uuid) {
        return uuid == null ? null : getElyName(uuid.toString());
    }

    public static String getElyName(String uuid) {try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(
                    "https://authserver.ely.by/api/user/profiles/" + uuid.replace("-", "") + "/names"
            )).timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) return null;
            JsonArray array = JsonParser.parseString(response.body()).getAsJsonArray(); if (array.isEmpty()) return null;
            JsonObject last = array.get(array.size() - 1).getAsJsonObject(); if (!last.has("name")) return null;
            return last.get("name").getAsString();} catch (Exception ignored) {}
        return null;
    }
}