package net.pinegrape1213.ars.skin;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

public class TLauncherProvider {

    private static final String DEFAULT_SKIN_SHA256 = "28f71997dfd841d8ddd26d6f68a62aa843b96f88ca11ad5942a0e4c11963d0c5";

    private static final HttpClient CLIENT = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(3)).build();

    public static String getSkin(String name) {
        if (name == null || name.isBlank()) return null;
        String url = "https://tlauncher.org/catalog/nickname/download/tlauncher_" + name + ".png"; try {
            URI uri = URI.create(url); HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
            conn.setConnectTimeout(3000); conn.setReadTimeout(3000); if (conn.getResponseCode() != 200) return null;
            byte[] bytes = conn.getInputStream().readAllBytes();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String hash = HexFormat.of().formatHex(md.digest(bytes)); return !DEFAULT_SKIN_SHA256.equals(hash) ? url : null;
        } catch (IOException e) {return "NoInternet";} catch (Exception e) { return null; }
    }

    public static String getCape(String username) {
        if (username == null || username.isBlank()) return "";
        String url = "https://tlauncher.org/catalog/cloaks/download/" + username + ".png";try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).timeout(Duration.ofSeconds(3)).GET().build();
            HttpResponse<Void> response = CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() == 200) return url;} catch (Exception ignored) {}
        return "";
    }

    public static boolean isTlauncherUrlSkin(String url) {
        if (url == null || url.isBlank()) return false;
        return url.startsWith("https://tlauncher.org/catalog/nickname/download/")
                || url.startsWith("http://tlauncher.org/catalog/nickname/download/")
                || url.startsWith("https://tlauncher.org/catalog/skins/download/")
                || url.startsWith("http://tlauncher.org/catalog/skins/download/");
    }
}