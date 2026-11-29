package net.pinegrape1213.ars.client.storage.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import net.pinegrape1213.ars.client.storage.*;
import net.pinegrape1213.ars.client.storage.entry.AccountStorageEntry;
import net.pinegrape1213.ars.client.storage.file.AccountStorageFile;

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

public final class AccountStorageIO {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(byte[].class, new ByteArrayTypeAdapter())
            .setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path ROOT = Path.of("Auto Restore Skin");
    private static final Path ACCOUNT_FILE = ROOT.resolve("Account Storage.json");
    private static final ReentrantLock STORAGE_LOCK = new ReentrantLock(true);
    private static volatile boolean dirty, initialized;

    private AccountStorageIO() {}
    // Path
    public static Path getRoot() {return ROOT;}
    public static Path getFile() {return ACCOUNT_FILE;}
    // Init
    public static void initialize() {
        if (initialized) return; synchronized (AccountStorageIO.class) {
            if (initialized) return; try {
                Files.createDirectories(ROOT); createIfMissing(ACCOUNT_FILE);
                initialized = true;} catch (IOException e) {e.printStackTrace();}
        }
    }
    private static void createIfMissing(Path file) throws IOException {
        if (Files.exists(file)) return;
        AccountStorageFile storage = new AccountStorageFile(); write(file, storage);}
    // Load
    public static AccountStorageFile load() {return loadAndRepair(ACCOUNT_FILE);}
    public static AccountStorageFile load(Path file) {
        initialize(); try (Reader reader = Files.newBufferedReader(file)) {
            AccountStorageFile storage = GSON.fromJson(reader, AccountStorageFile.class);
            return normalize(storage);}
        catch (JsonSyntaxException e) {e.printStackTrace();return new AccountStorageFile();}
        catch (IOException e) {e.printStackTrace();return new AccountStorageFile();}}
    private static AccountStorageFile loadAndRepair(Path file) {initialize(); try {
        AccountStorageFile storage = load(file); int oldSize = storage.skins.size(); verifyAll(storage);
        removeDuplicate(storage); boolean changed = oldSize != storage.skins.size(); if (changed) {STORAGE_LOCK.lock();
            try {storage.revision++;writeRetry(file, storage);} finally {STORAGE_LOCK.unlock();}}
        return storage;} catch (Exception e) {e.printStackTrace(); return new AccountStorageFile();}}
    // Normalize
    private static AccountStorageFile normalize(AccountStorageFile storage) {
        if (storage == null) storage = new AccountStorageFile();
        if (storage.skins == null) storage.skins = new ArrayList<>();
        if (storage.version <= 0) storage.version = 1;
        for (AccountStorageEntry entry : storage.skins) {
            if (entry == null) continue;
            if (entry.playerName == null) entry.playerName = "";
            if (entry.uuid == null) entry.uuid = "";
            if (entry.skinUrl == null) entry.skinUrl = "";
            if (entry.capeUrl == null) entry.capeUrl = "";
            if (entry.skinImage == null) entry.skinImage = new byte[0];
            if (entry.capeImage == null) entry.capeImage = new byte[0];
            if (entry.skinName == null) entry.skinName = "";
            if (entry.skinStorageUrl == null) entry.skinStorageUrl = "";
            if (entry.capeName == null) entry.capeName = "";
            if (entry.capeStorageUrl == null) entry.capeStorageUrl = "";
            if (entry.skinStorageImage == null) entry.skinStorageImage = new byte[0];
            if (entry.capeStorageImage == null) entry.capeStorageImage = new byte[0];
            if (entry.status == null) entry.status = net.pinegrape1213.ars.skin.SkinStatus.NO_SKIN;
            if (entry.skinStatus == null) entry.skinStatus = net.pinegrape1213.ars.skin.SkinStatus.NO_SKIN;
            if (entry.verify == null) entry.verify = "";}
        return storage;}
    // Exists
    public static boolean exists() {return Files.exists(ACCOUNT_FILE);}
    // Read Helper
    public static String readString(Path file) {
        try {return Files.readString(file);} catch (IOException e) {return "";}}
    // Write Helper
    static void write(Path file, AccountStorageFile storage) throws IOException {
        try (Writer writer = Files.newBufferedWriter(file)) {GSON.toJson(storage, writer);}}
    public static void save(AccountStorageFile storage) {save(ACCOUNT_FILE, storage);}
    public static synchronized void save(Path file, AccountStorageFile storage) {
        initialize(); storage = normalize(storage); STORAGE_LOCK.lock(); try {
            verifyAll(storage); removeDuplicate(storage);
            storage.revision++; writeRetry(file, storage);
        } catch (IOException e) {e.printStackTrace();} finally {STORAGE_LOCK.unlock();}}
    // Safe
    public static String safe(String value) {return value == null ? "" : value;}
    // Worker
    private static final ScheduledExecutorService WORKER =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "ARS-AccountStorage");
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

        STORAGE_LOCK.lock();
        try {
            AccountStorageFile storage = AccountStorageIO.copy(StorageFileCache.account());
            if (storage == null) return;

            verifyAll(storage);
            removeDuplicate(storage);
            storage.revision++;

            writeRetry(ACCOUNT_FILE, storage);
            dirty = false;
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            STORAGE_LOCK.unlock();
        }
    }
    // Retry Helper
    private static boolean canWrite(Path file) {
        try {
            if (!Files.exists(file)) return true;
            return Files.isWritable(file);
        } catch (Exception e) {return false;}}
    // ReadOnly
    public static boolean isReadOnly(Path file) {return !canWrite(file);}
    public static boolean isReadOnly() {return isReadOnly(ACCOUNT_FILE);}
    // Retry Write
    private static void writeRetry(Path file, AccountStorageFile storage) throws IOException {
        IOException last; for (int i = 0; ; i++) {
            try {write(file, storage);return;}
            catch (IOException e) {last = e;}
            if (i >= 24) throw last;
            try {Thread.sleep(200);}
            catch (InterruptedException ignored) {Thread.currentThread().interrupt(); throw last;}}}
    // Verify All
    public static boolean verifyAll(AccountStorageFile storage) {
        if (storage == null || storage.skins == null) return false;
        int oldSize = storage.skins.size(); storage.skins.removeIf(entry -> {
            if (entry == null) return true;
            if (entry.verify == null || entry.verify.isBlank()) return true;
            if (!StorageFileHasher.accountVerify(entry)) return true;
            if (entry.playerName == null) return true;
            if (entry.uuid == null) return true;
            if (entry.skinImage != null && entry.skinImage.length > 0
                    && !StorageFileImage.isSkin(entry.skinImage)) return true;
            if (entry.capeImage != null && entry.capeImage.length > 0
                    && !StorageFileImage.isCape(entry.capeImage)) return true;
            if (entry.skinStorageImage != null && entry.skinStorageImage.length > 0
                    && !StorageFileImage.isSkin(entry.skinStorageImage)) return true;
            if (entry.capeStorageImage != null && entry.capeStorageImage.length > 0
                    && !StorageFileImage.isCape(entry.capeStorageImage)) return true;
            return false;});
        return oldSize != storage.skins.size();
    }
    // Remove Duplicate
    public static void removeDuplicate(AccountStorageFile storage) {
        if (storage == null) return;
        LinkedHashMap<String, AccountStorageEntry> map = new LinkedHashMap<>();
        for (AccountStorageEntry entry : storage.skins) {
            if (entry == null) continue;
            if (entry.verify == null || entry.verify.isBlank()) continue;
            map.putIfAbsent(entry.verify, entry);}
        storage.skins.clear(); storage.skins.addAll(map.values());}
    // Repair
    public static void repair(Path file) { STORAGE_LOCK.lock(); try {
        AccountStorageFile storage = load(file); verifyAll(storage);
        removeDuplicate(storage); storage.revision++; writeRetry(file, storage);}
    catch (Exception e) {e.printStackTrace();} finally {STORAGE_LOCK.unlock();}}
    // Force Save
    public static void forceSave() {repair(ACCOUNT_FILE);}
    // Shutdown
    public static void shutdown() {stopWorker();
        try {if (!WORKER.awaitTermination(5, TimeUnit.SECONDS)) WORKER.shutdownNow();}
        catch (InterruptedException e) {WORKER.shutdownNow(); Thread.currentThread().interrupt();}}
    // Reload
    public static AccountStorageFile reload() {
        StorageFileCache.reloadAccount(); return StorageFileCache.account();}
    // Clear
    public static void clear() {save(new AccountStorageFile());}
    // Delete
    public static boolean delete() {return delete(ACCOUNT_FILE);}
    private static boolean delete(Path file) {
        STORAGE_LOCK.lock(); try {
            if (!Files.exists(file)) return true;
            try {Files.delete(file);}
            catch (AccessDeniedException e) {write(file, new AccountStorageFile());}
            return true;}
        catch (Exception e) {return false;} finally {STORAGE_LOCK.unlock();}}
    // Reload + Repair
    public static AccountStorageFile reloadAndRepair() {
        AccountStorageFile storage = load(); verifyAll(storage); removeDuplicate(storage); return storage;}
    // Validate File
    public static boolean validate(Path file) {
        try {AccountStorageFile storage = load(file); verifyAll(storage); return true;}
        catch (Exception e) {return false;}}
    // Touch
    public static void touch() {dirty = true;}
    // Revision
    public static long revision() {return load().revision;}
    // Copy
    public static AccountStorageFile copy(AccountStorageFile storage) {
        return storage == null ? new AccountStorageFile() : fromJson(toJson(storage));}
    // Export
    public static String toJson(AccountStorageFile storage) {return GSON.toJson(storage);}
    // Import
    public static AccountStorageFile fromJson(String json) {
        try {return normalize(GSON.fromJson(json, AccountStorageFile.class));}
        catch (Exception e) {return new AccountStorageFile();}
    }
}