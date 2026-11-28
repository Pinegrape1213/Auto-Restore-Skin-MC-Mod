package net.pinegrape1213.ars.skin;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ElyByProvider {

    private static final HttpClient CLIENT = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(5)).build();

    public static String getSkin(String username) {
        if (username == null || username.isBlank()) return null;
        String url = "https://skinsystem.ely.by/skins/" + username;try {
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<Void> response = CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
            int code = response.statusCode(); if (code == 400 || code == 404) return null;
            if (code == 301 || code == 302 || code == 307 || code == 308) {
                String location = response.headers().firstValue("Location").orElse(null);
                if (location == null || location.isBlank()) return null;
                if (location.startsWith("/")) {location = "https://skinsystem.ely.by" + location;
                    if (location.endsWith("/") || location.endsWith("/skins")) return null;
                } else if (location.startsWith("http://")) location = "https://" + location.substring(7);
                if (!location.startsWith("https://")) return null;
                return location;}
        } catch (IOException | InterruptedException e) { return "NoInternet";
        } catch (Exception ignored) {return null;}
        return null;
    }

    public static boolean isElyUrlSkin(String url) {
        if (url == null || url.isBlank()) return false;
        return url.startsWith("https://ely.by/storage/skins/") || url.startsWith("http://ely.by/storage/skins/");
    }
}