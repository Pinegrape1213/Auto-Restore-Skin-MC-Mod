package net.pinegrape1213.ars.client.modrinth;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.pinegrape1213.ars.client.setings.ARSSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

public class ModUpdateManager {
    private static final String MOD_ID = "auto-restore-skin";
    private static final Logger LOGGER = LoggerFactory.getLogger("Auto Restore Skin");

    private final ModrinthVersionChecker checker = new ModrinthVersionChecker();
    private final HttpClient client = HttpClient.newHttpClient();

    private volatile ModVersion availableUpdate; private volatile boolean downloading, downloadComplete;
    private volatile long downloadedBytes, totalBytes = -1; private volatile String updateStatus = "";

    public void check() {
        LOGGER.info("[ARS] Checking update ...");

        new Thread(() -> {try {
            ModVersion latest = checker.getLatestVersion(); if (latest == null) return;
            String installed = checker.getInstalledVersion();
            if (!ARSSettings.getCurrent().equals(installed)) ARSSettings.setCurrent(installed);
            if (!ARSSettings.getCheck().equals(latest.version())) {
                ARSSettings.setCheck(latest.version()); ARSSettings.setSkip(false);}
            if (!checker.isNewer(installed, latest.version())) {availableUpdate = null; return;}
            if (ARSSettings.isSkip()) {
                LOGGER.info("[ARS] Update skipped: " + latest.version()); availableUpdate = null;return;}
            availableUpdate = latest; LOGGER.info("[ARS] Update available: " + latest.version());
        } catch (Exception e) {LOGGER.info("[ARS] Update check failed: " + e.getMessage());}
        }, "ARS-Modrinth-Update").start();
    }

    public void downloadAndInstall(Minecraft minecraft, Runnable onComplete) {
        if (availableUpdate == null || downloading || downloadComplete) return;
        downloading = true; downloadedBytes = 0; totalBytes = -1; updateStatus = "Downloading update...";
        new Thread(() -> {Path downloadedJar = null; try {Optional<Path> modPath = getModPath();
            if (modPath.isEmpty()) throw new IOException("Cannot find current ARS JAR.");
            Path currentJar = modPath.get();
            if (!Files.isRegularFile(currentJar)) throw new IOException("Development environment detected.");
            if (!System.getProperty("os.name").toLowerCase().contains("win"))
                throw new IOException("The automatic updater currently supports Windows.");
            Path modsDirectory = currentJar.getParent(); downloadedJar = modsDirectory.resolve(".ars-update-temp.jar");
            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(availableUpdate.downloadUrl()))
                    .header("User-Agent", "Auto-Restore-Skin").GET().build();
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                response.body().close(); throw new IOException("Download failed: HTTP " + response.statusCode());}
            totalBytes = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            try (InputStream input = response.body()) {
                Files.copy(new ProgressInputStream(input), downloadedJar, StandardCopyOption.REPLACE_EXISTING);}
            updateStatus = "Preparing updater..."; Path updater = modsDirectory.resolve("ars_updater.java");
            try (InputStream updaterSource = ModUpdateManager.class.getResourceAsStream("/ars_updater.java")) {
                if (updaterSource == null) throw new IOException("Updater source file is missing.");
                Files.copy(updaterSource, updater, StandardCopyOption.REPLACE_EXISTING);}
            String javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java.exe").toString();
            new ProcessBuilder(javaExecutable, updater.toAbsolutePath().toString(), currentJar.toAbsolutePath().toString(),
                    downloadedJar.toAbsolutePath().toString(), Long.toString(ProcessHandle.current().pid()),
                    updater.toAbsolutePath().toString()).directory(modsDirectory.toFile()).start();
            downloadComplete = true; updateStatus = "Download complete. Restart Minecraft to apply.";
            LOGGER.info("[ARS] Update downloaded.\n[ARS] Exit Minecraft normally to apply the update.");
            minecraft.execute(onComplete);
        } catch (Exception e) {
            updateStatus = "Update failed: " + e.getMessage(); LOGGER.error("[ARS] Update download failed.", e);
            if (downloadedJar != null) try {Files.deleteIfExists(downloadedJar);} catch (IOException ignored) {}
        } finally {downloading = false;}}, "ARS-Modrinth-Download").start();
    }

    public String getInstalledVersion() {return checker.getInstalledVersion();}
    public ModVersion getAvailableUpdate() {return availableUpdate;}
    public String getUpdateStatus() {return updateStatus;}
    public boolean isDownloading() {return downloading;}
    public boolean isDownloadComplete() {return downloadComplete;}
    public long getDownloadedBytes() {return downloadedBytes;}
    public long getTotalBytes() {return totalBytes;}
    public int getProgressPercent() {
        if (totalBytes <= 0) return -1;
        return (int) Math.min(100, downloadedBytes * 100 / totalBytes);}
    private Optional<Path> getModPath() {return FabricLoader.getInstance()
            .getModContainer(MOD_ID).map(container -> container.getOrigin().getPaths().getFirst());}
    public void skipCurrentUpdate() {
        ARSSettings.setSkip(true); availableUpdate = null;}
    public void resetSkip() {
        ARSSettings.setSkip(false);}
    private class ProgressInputStream extends InputStream {
        private final InputStream input; private ProgressInputStream(InputStream input) {this.input = input;}
        @Override public int read() throws IOException {
            int value = input.read(); if (value != -1) downloadedBytes++;
            return value;}
        @Override public int read(byte[] buffer, int offset, int length) throws IOException {
            int count = input.read(buffer, offset, length); if (count > 0) downloadedBytes += count;
            return count;}
        @Override public void close() throws IOException {input.close();}
    }
}
