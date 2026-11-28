package net.pinegrape1213.ars.client.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public final class SkinCacheUtil {

    private SkinCacheUtil() {}

    public static void clearServerCache() {try {
            Path dir = Path.of("Auto Restore Skin", "Server Skin Cache"); if (!Files.exists(dir)) return;
            try (Stream<Path> stream = Files.list(dir)) {
                stream.forEach(path -> {try {Files.deleteIfExists(path);} catch (Exception ignored) {}});}
        } catch (Exception e) {e.printStackTrace();}
    }
}