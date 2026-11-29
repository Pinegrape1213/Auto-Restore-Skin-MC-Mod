package net.pinegrape1213.ars.client.setings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ARSSettings {
    private static final Path ROOT = Path.of("Auto Restore Skin"), FILE = ROOT.resolve("ars_settings.ini");
    private static String current = "",check = ""; private static boolean skip = false;

    private ARSSettings() {}

    // Init
    public static synchronized void initialize() {try {Files.createDirectories(ROOT); if (!Files.exists(FILE)) save();
        } catch (IOException | SecurityException e) {e.printStackTrace();}}

    // Load
    public static synchronized void load() {
        current = check = ""; skip = false; if (!Files.exists(FILE)) {save();return;}
        try {List<String> lines = Files.readAllLines(FILE, StandardCharsets.UTF_8); boolean updateSection = false;
            for (String line : lines) {
                line = line.trim(); if (line.isEmpty() || line.startsWith(";") || line.startsWith("#")) continue;
                if (line.startsWith("[") && line.endsWith("]")) {
                    updateSection = line.equalsIgnoreCase("[update]"); continue;}
                if (!updateSection || !line.contains("=")) continue;
                String[] parts = line.split("=", 2); String key = parts[0].trim(), value = parts[1].trim();
                switch (key) {case "current" -> current = value; case "check" -> check = value; case "skip" -> {
                    if (value.equalsIgnoreCase("true")) skip = true;
                    else if (value.equalsIgnoreCase("false")) skip = false;}}}
        } catch (IOException | SecurityException e) {e.printStackTrace();}
    }

    // Save
    public static synchronized boolean save() {try {
            Files.createDirectories(ROOT);if (!canWrite(FILE)) return false;
            Files.writeString(FILE, "[update]\n" + "current=" + current + "\n" + "check=" + check + "\n"
                    + "skip=" + skip + "\n", StandardCharsets.UTF_8);return true;
        } catch (IOException | SecurityException e) {e.printStackTrace();return false;}}

    // Can Write
    public static boolean canWrite(Path file) {try {
        if (!Files.exists(file)) return Files.isWritable(file.getParent());
        return Files.isWritable(file);} catch (Exception e) {return false;}}

    public static boolean canWrite() {return canWrite(FILE);}

    // Read Only
    public static boolean isReadOnly(Path file) {return !canWrite(file);}
    public static boolean isReadOnly() {return isReadOnly(FILE);}

    // Path
    public static Path getRoot() {return ROOT;}
    public static Path getFile() {return FILE;}

    // Current
    public static synchronized String getCurrent() {return current;}
    public static synchronized void setCurrent(String value) {current = value == null ? "" : value; save();}

    // Check
    public static synchronized String getCheck() {return check;}
    public static synchronized void setCheck(String value) {check = value == null ? "" : value; save();}

    // Skip
    public static synchronized boolean isSkip() {return skip;}
    public static synchronized void setSkip(boolean value) {skip = value; save();}
}