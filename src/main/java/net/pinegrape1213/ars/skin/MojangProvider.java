package net.pinegrape1213.ars.skin;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

public final class MojangProvider {

    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    private MojangProvider() {}

    public static MojangLookup getSkin(String username) {

        if (username == null || username.isBlank()) return null;

        try {

            //====================================================
            // Lookup Profile
            //====================================================

            HttpRequest profileRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.minecraftservices.com/minecraft/profile/lookup/name/" + username))
                    .timeout(Duration.ofSeconds(4)).GET().build();
            HttpResponse<String> profileResponse = CLIENT.send(profileRequest, HttpResponse.BodyHandlers.ofString());
            if (profileResponse.statusCode() != 200) return null;
            JsonObject profile = JsonParser.parseString(profileResponse.body()).getAsJsonObject();
            String canonicalName = profile.get("name").getAsString(), uuidString = profile.get("id").getAsString();
            UUID uuid = UUID.fromString(
                    uuidString.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));

            //====================================================
            // Session Server
            //====================================================

            HttpRequest sessionRequest = HttpRequest.newBuilder()
                    .uri(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + uuidString))
                    .timeout(Duration.ofSeconds(4)).GET().build();
            HttpResponse<String> sessionResponse = CLIENT.send(sessionRequest, HttpResponse.BodyHandlers.ofString());
            if (sessionResponse.statusCode() != 200) return null;
            JsonObject session = JsonParser.parseString(sessionResponse.body()).getAsJsonObject();
            JsonArray properties = session.getAsJsonArray("properties");
            for (int i = 0; i < properties.size(); i++) {
                JsonObject property = properties.get(i).getAsJsonObject();
                if (!"textures".equals(property.get("name").getAsString())) continue;
                String value = property.get("value").getAsString();
                String decoded = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
                JsonObject textureData = JsonParser.parseString(decoded).getAsJsonObject(),
                        textures = textureData.getAsJsonObject("textures");
                if (!textures.has("SKIN")) return null;

                //====================================================
                // Skin
                //====================================================

                String skinUrl = textures.getAsJsonObject("SKIN").get("url").getAsString();

                //====================================================
                // Cape
                //====================================================

                String capeUrl = "";
                if (textures.has("CAPE")) {
                    JsonObject cape = textures.getAsJsonObject("CAPE");
                    if (cape.has("url")) capeUrl = cape.get("url").getAsString();}
                return new MojangLookup(canonicalName, uuid, skinUrl, capeUrl);
            }

        } catch (IOException | InterruptedException e) {
            return new MojangLookup(username, null, "NoInternet", null);} catch (Exception ignored) {}
        return null;
    }

    public static boolean isMojangFromUrl(String url) {
        if (url == null || url.isBlank()) return false;
        return url.startsWith("http://textures.minecraft.net/texture/") ||
                url.startsWith("https://textures.minecraft.net/texture/");
    }
}