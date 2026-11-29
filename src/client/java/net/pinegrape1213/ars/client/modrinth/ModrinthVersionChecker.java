package net.pinegrape1213.ars.client.modrinth;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class ModrinthVersionChecker {
    private static final String MOD_ID = "auto-restore-skin";
    private static final String API = "https://api.modrinth.com/v2/project/" + MOD_ID + "/version";
    private final HttpClient client = HttpClient.newHttpClient();

    public ModVersion getLatestVersion() throws IOException, InterruptedException {
        return getLatestVersion(SharedConstants.getCurrentVersion().name());
    }

    public ModVersion getLatestVersion(String minecraftVersion) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API)).header("User-Agent", "Auto-Restore-Skin").GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200)
            throw new IOException("Modrinth API returned HTTP " + response.statusCode());

        JsonArray versions = JsonParser.parseString(response.body()).getAsJsonArray(); ModVersion latest = null;

        for (JsonElement element : versions) {
            JsonObject version = element.getAsJsonObject();
            if (!supportsMinecraft(version, minecraftVersion)) continue;
            JsonArray files = version.getAsJsonArray("files");
            if (files.isEmpty()) continue;
            JsonObject file = files.get(0).getAsJsonObject();
            ModVersion current = new ModVersion(version.get("version_number").getAsString(), file.get("url").getAsString());
            if (latest == null || compareVersion(current.version(), latest.version()) > 0) latest = current;
        }

        return latest;
    }

    public String getInstalledVersion() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    public boolean isNewer(String installed, String latest) {
        return compareVersion(latest, installed) > 0;
    }

    private boolean supportsMinecraft(JsonObject version, String minecraftVersion) {
        JsonArray gameVersions = version.getAsJsonArray("game_versions");
        for (JsonElement gameVersion : gameVersions)
            if (matchesMinecraft(minecraftVersion, gameVersion.getAsString())) return true;
        return false;
    }

    private boolean matchesMinecraft(String current, String supported) {
        if (supported.equals(current)) return true;
        if (supported.endsWith(".x")) {String prefix = supported.substring(0, supported.length() - 2);
            return current.equals(prefix) || current.startsWith(prefix + ".");}
        return false;
    }

    private int compareVersion(String first, String second) {
        first = cleanVersion(first); second = cleanVersion(second);
        VersionParts firstParts = parseVersion(first), secondParts = parseVersion(second);
        int result = compareNumbers(firstParts.numbers(), secondParts.numbers());
        if (result != 0) return result;
        if (firstParts.type() != secondParts.type()) return Integer.compare(firstParts.type(), secondParts.type());
        return Integer.compare(firstParts.number(), secondParts.number());
    }

    private String cleanVersion(String version) {
        return version.trim().replaceFirst("-\\d+(?:\\.\\d+)+$", "");
    }

    private int compareNumbers(List<Integer> first, List<Integer> second) {
        int length = Math.max(first.size(), second.size()); for (int i = 0; i < length; i++) {
            int firstNumber = i < first.size() ? first.get(i) : 0, secondNumber = i < second.size() ? second.get(i) : 0;
            if (firstNumber != secondNumber) return Integer.compare(firstNumber, secondNumber);}
        return 0;
    }

    private VersionParts parseVersion(String version) {
        String clean = version.trim().toLowerCase(); String[] split = clean.split("-", 2);
        List<Integer> numbers = parseNumbers(split[0]);
        if (split.length == 1) return new VersionParts(numbers, 3, 0);
        String preRelease = split[1]; String[] parts = preRelease.split("[.-]", 2); String typeName = parts[0];
        int type = switch (typeName) {case "alpha" -> 0; case "beta" -> 1; case "rc" -> 2; default -> 0;}, number = 0;
        if (parts.length > 1) try {number = Integer.parseInt(parts[1]);} catch (NumberFormatException ignored) {}
        return new VersionParts(numbers, type, number);
    }

    private List<Integer> parseNumbers(String version) {
        List<Integer> numbers = new ArrayList<>(); StringBuilder number = new StringBuilder();
        for (char c : version.toCharArray()) {
            if (Character.isDigit(c)) number.append(c);
            else if (!number.isEmpty()) {numbers.add(Integer.parseInt(number.toString())); number.setLength(0);}}
        if (!number.isEmpty()) numbers.add(Integer.parseInt(number.toString()));
        return numbers;}

    private record VersionParts(List<Integer> numbers, int type, int number) {}
}
