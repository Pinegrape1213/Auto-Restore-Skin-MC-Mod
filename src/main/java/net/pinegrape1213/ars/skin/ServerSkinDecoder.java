package net.pinegrape1213.ars.skin;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class ServerSkinDecoder {

    private ServerSkinDecoder() {}

    public static String getSkinUrl(String textures) {
        if (textures == null || textures.isBlank()) return null;
        try {String json = new String(Base64.getDecoder().decode(textures), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject(),
                    texturesObject = root.getAsJsonObject("textures");
            if (texturesObject == null) return null;
            JsonObject skin = texturesObject.getAsJsonObject("SKIN"); if (skin == null) return null;
            if (!skin.has("url")) return null;
            return skin.get("url").getAsString();} catch (Exception ignored) {}
        return null;
    }

    public static String getCapeUrl(String textures) {
        if (textures == null || textures.isBlank()) return null;
        try {String json = new String(Base64.getDecoder().decode(textures), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject(),
                    texturesObject = root.getAsJsonObject("textures");
            if (texturesObject == null) return null;
            JsonObject cape = texturesObject.getAsJsonObject("CAPE"); if (cape == null) return null;
            if (!cape.has("url")) return null;
            return cape.get("url").getAsString();} catch (Exception ignored) {}
        return null;
    }

    public static boolean isSlim(String textures) {
        if (textures == null || textures.isBlank()) return false;
        try {String json = new String(Base64.getDecoder().decode(textures), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject(),
                    texturesObject = root.getAsJsonObject("textures");
            if (texturesObject == null) return false;
            JsonObject skin = texturesObject.getAsJsonObject("SKIN"); if (skin == null) return false;
            JsonObject metadata = skin.getAsJsonObject("metadata"); if (metadata == null) return false;
            return metadata.has("model") &&
                    metadata.get("model").getAsString().equalsIgnoreCase("slim");} catch (Exception ignored) {}
        return false;
    }
}