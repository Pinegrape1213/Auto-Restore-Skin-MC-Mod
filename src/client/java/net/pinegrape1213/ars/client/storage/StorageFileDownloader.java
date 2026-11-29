package net.pinegrape1213.ars.client.storage;

import net.minecraft.util.Util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class StorageFileDownloader {
    private static final HttpClient CLIENT = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(5)).build();
    private static final Executor DOWNLOAD_EXECUTOR = Util.nonCriticalIoPool().forName("arsSkinStorageDownload");
    private StorageFileDownloader() {}
    public record DownloadResult(boolean success, int statusCode, byte[] image, String error) {
        public static DownloadResult success(int statusCode, byte[] image) {
            return new DownloadResult(true, statusCode, image, null);}
        public static DownloadResult error(int statusCode, String error) {
            return new DownloadResult(false, statusCode, null, error);}}
    public static CompletableFuture<DownloadResult> downloadCheckedAsync(String url) {
        if (url == null || url.isBlank()) return CompletableFuture.completedFuture(DownloadResult.error(0, "URL is empty."));
        final HttpRequest request;try {request = HttpRequest.newBuilder(URI.create(url)).GET().timeout(Duration.ofSeconds(10))
                    .header("User-Agent", "AutoRestoreSkin")
                    .header("Accept", "image/png,image/*,*/*").build();
        } catch (Exception e) {return CompletableFuture.completedFuture(DownloadResult.error(0, "Invalid URL."));}
        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
                .thenApplyAsync(response -> {
                    int status = response.statusCode();
                    if (status < 200 || status >= 300) return DownloadResult.error(status, "HTTP " + status);
                    byte[] body = response.body();
                    if (body == null || body.length == 0) return DownloadResult.error(status, "Empty response.");
                    return DownloadResult.success(status, body);
                }, DOWNLOAD_EXECUTOR)
                .exceptionally(error -> DownloadResult.error(0, error.getCause() != null ? error.getCause().getMessage() : error.getMessage()));}
    public static CompletableFuture<byte[]> downloadAsync(String url) {
        return downloadCheckedAsync(url).thenApply(result -> result.success() ? result.image() : null);
    }
}