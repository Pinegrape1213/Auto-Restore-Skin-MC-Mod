package net.pinegrape1213.ars.client.storage.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import net.pinegrape1213.ars.client.storage.*;
import net.pinegrape1213.ars.client.storage.entry.SkinStorageEntry;
import net.pinegrape1213.ars.client.storage.file.SkinStorageFile;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public final class SkinStorageIO {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(byte[].class, new ByteArrayTypeAdapter())
            .setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path ROOT = Path.of("Auto Restore Skin");
    private static final Path STORAGE_FILE = ROOT.resolve("Skin Storage.json");
    private static final ReentrantLock STORAGE_LOCK = new ReentrantLock(true);
    private static volatile boolean dirty, initialized;

    private SkinStorageIO() {}
    // Path
    public static Path getRoot() {return ROOT;}
    public static Path getFile() {return STORAGE_FILE;}
    // Init
    public static void initialize() {
        if (initialized) return; synchronized (SkinStorageIO.class) {
            if (initialized) return; try {
                Files.createDirectories(ROOT); createIfMissing(STORAGE_FILE);
                initialized = true;} catch (IOException e) {e.printStackTrace();}
        }
    }
    private static void createIfMissing(Path file) throws IOException {
        if (Files.exists(file)) return;
        SkinStorageFile storage = new SkinStorageFile(); write(file, storage);}
    // Load
    public static SkinStorageFile load() {return loadAndRepair(STORAGE_FILE);}
    public static SkinStorageFile load(Path file) {
        initialize(); try (Reader reader = Files.newBufferedReader(file)) {
            SkinStorageFile storage = GSON.fromJson(reader, SkinStorageFile.class);
            return normalize(storage);}
        catch (JsonSyntaxException e) {e.printStackTrace();return new SkinStorageFile();}
        catch (IOException e) {e.printStackTrace();return new SkinStorageFile();}}
    private static SkinStorageFile loadAndRepair(Path file) {initialize(); try {
        SkinStorageFile storage = load(file); int oldSize = storage.skins.size(); verifyAll(storage);
        removeDuplicate(storage); boolean changed = oldSize != storage.skins.size(); if (changed) {STORAGE_LOCK.lock();
            try {storage.revision++;writeRetry(file, storage);} finally {STORAGE_LOCK.unlock();}}
        return storage;} catch (Exception e) {e.printStackTrace(); return new SkinStorageFile();}}
    // Normalize
    private static SkinStorageFile normalize(SkinStorageFile storage) {
        if (storage == null) storage = new SkinStorageFile();
        if (storage.skins == null) storage.skins = new ArrayList<>();
        if (storage.version <= 0) storage.version = 1;
        return storage;}
    // Exists
    public static boolean exists() {return Files.exists(STORAGE_FILE);}
    // Read Helper
    public static String readString(Path file) {
        try {return Files.readString(file);} catch (IOException e) {return "";}}
    // Write Helper
    static void write(Path file, SkinStorageFile storage) throws IOException {
        try (Writer writer = Files.newBufferedWriter(file)) {GSON.toJson(storage, writer);}
    }
    public static void save(SkinStorageFile storage) {save(STORAGE_FILE, storage);}
    public static synchronized void save(Path file, SkinStorageFile storage) {
        initialize(); storage = normalize(storage); STORAGE_LOCK.lock(); try {
            verifyAll(storage); removeDuplicate(storage);
            storage.revision++; writeRetry(file, storage);
        } catch (IOException e) {e.printStackTrace();} finally {STORAGE_LOCK.unlock();}}
    // Safe
    public static String safe(String value) {return value == null ? "" : value;}
    // Worker
    private static final ScheduledExecutorService WORKER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "ARS-SkinStorage");
                thread.setDaemon(true); return thread;
            });
    private static volatile boolean workerStarted;
    // Worker Init
    public static void startWorker() {
        if (workerStarted) return; workerStarted = true; WORKER.scheduleWithFixedDelay(
                () -> {try {flush();} catch (Throwable t) {t.printStackTrace();}},
                5, 5, TimeUnit.SECONDS);}
    // Worker Stop
    public static void stopWorker() {flush(); WORKER.shutdown(); workerStarted = false;}
    // Dirty API
    public static void markDirty() {dirty = true;}
    public static boolean isDirty() {return dirty;}
    // Flush
    public static void flush() {
        if (!dirty) return;
        STORAGE_LOCK.lock(); try {
            SkinStorageFile storage = StorageFileCache.storage(); verifyAll(storage);
            removeDuplicate(storage); save(storage); dirty = false;
        } finally {STORAGE_LOCK.unlock();}}
    // Retry Helper
    private static boolean canWrite(Path file) {
        try {
            if (!Files.exists(file)) return true;
            return Files.isWritable(file);
        } catch (Exception e) {return false;}}
    // ReadOnly
    public static boolean isReadOnly(Path file) {return !canWrite(file);}
    public static boolean isReadOnly() {return isReadOnly(STORAGE_FILE);}
    // Retry Write
    private static void writeRetry(Path file, SkinStorageFile storage) throws IOException {
        IOException last; for (int i = 0; ; i++) {
            try {write(file, storage);return;}
            catch (IOException e) {last = e;}
            if (i >= 24) throw last;
            try {Thread.sleep(200);}
            catch (InterruptedException ignored) {Thread.currentThread().interrupt(); throw last;}}}
    // Verify All
    public static boolean verifyAll(SkinStorageFile storage) {
        if (storage == null || storage.skins == null) return false;
        int oldSize = storage.skins.size(); storage.skins.removeIf(entry -> {
            if (entry == null) return true;
            if (entry.verify == null || entry.verify.isBlank()) return true;
            if (!StorageFileHasher.storageVerify(entry)) return true;
            if (!StorageFileImage.isValid(entry.image)) return true;
            if (entry.skinName == null) return true;
            return false;});
        return oldSize != storage.skins.size();}
    // Remove Duplicate
    public static void removeDuplicate(SkinStorageFile storage) {
        if (storage == null) return;
        LinkedHashMap<String, SkinStorageEntry> map = new LinkedHashMap<>();
        for (SkinStorageEntry entry : storage.skins) {
            if (entry == null) continue;
            if (entry.verify == null || entry.verify.isBlank()) continue;
            map.putIfAbsent(entry.verify, entry);}
        storage.skins.clear(); storage.skins.addAll(map.values());}
    // Repair
    public static void repair(Path file) { STORAGE_LOCK.lock(); try {
        SkinStorageFile storage = load(file); verifyAll(storage);
        removeDuplicate(storage); storage.revision++; writeRetry(file, storage);}
    catch (Exception e) {e.printStackTrace();} finally {STORAGE_LOCK.unlock();}}
    // Force Save
    public static void forceSave() {repair(STORAGE_FILE);}
    // Shutdown
    public static void shutdown() {stopWorker();
        try {if (!WORKER.awaitTermination(5, TimeUnit.SECONDS)) WORKER.shutdownNow();}
        catch (InterruptedException e) {WORKER.shutdownNow(); Thread.currentThread().interrupt();}}
    // Reload
    public static SkinStorageFile reload() {
        StorageFileCache.reloadStorage(); return StorageFileCache.storage();}
    // Clear
    public static void clear() {save(new SkinStorageFile());}
    // Delete
    public static boolean delete() {return delete(STORAGE_FILE);}
    private static boolean delete(Path file) {
        STORAGE_LOCK.lock(); try {
            if (!Files.exists(file)) return true;
            try {Files.delete(file);}
            catch (AccessDeniedException e) {write(file, new SkinStorageFile());}
            return true;}
        catch (Exception e) {return false;} finally {STORAGE_LOCK.unlock();}}
    // Reload + Repair
    public static SkinStorageFile reloadAndRepair() {
        SkinStorageFile storage = load(); verifyAll(storage); removeDuplicate(storage); return storage;}
    // Validate File
    public static boolean validate(Path file) {
        try {SkinStorageFile storage = load(file); verifyAll(storage); return true;}
        catch (Exception e) {return false;}}
    // Touch
    public static void touch() {dirty = true;}
    // Revision
    public static long revision() {return load().revision;}
    // Copy
    public static SkinStorageFile copy(SkinStorageFile storage) {
        return storage == null ? new SkinStorageFile() : fromJson(toJson(storage));}
    // Export
    public static String toJson(SkinStorageFile storage) {return GSON.toJson(storage);}
    // Import
    public static SkinStorageFile fromJson(String json) {
        try {return normalize(GSON.fromJson(json, SkinStorageFile.class));}
        catch (Exception e) {return new SkinStorageFile();}
    }
}