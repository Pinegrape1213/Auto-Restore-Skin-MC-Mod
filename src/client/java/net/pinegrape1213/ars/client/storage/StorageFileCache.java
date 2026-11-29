package net.pinegrape1213.ars.client.storage;

import net.pinegrape1213.ars.client.ARSClient;
import net.pinegrape1213.ars.client.storage.entry.*;
import net.pinegrape1213.ars.client.storage.file.*;
import net.pinegrape1213.ars.client.storage.io.*;
import net.pinegrape1213.ars.skin.SkinResult;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

public final class StorageFileCache {
    private static WorldStorageFile world, worldTemp;
    private static SkinStorageFile skins;
    private static AccountStorageFile account, accountTemp;

    private StorageFileCache() {}

    //====================
    // Init
    //====================

    public static void initialize() {
        if (world == null) world = WorldStorageIO.load();
        if (skins == null) skins = SkinStorageIO.load();
        if (account == null) account = AccountStorageIO.load();
    }

    //====================
    // Valid
    //====================

    private static boolean hasValidOptionalSkin(byte[] image) {
        return image == null || image.length == 0 || StorageFileImage.isSkin(image);
    }

    private static boolean hasValidOptionalCape(byte[] image) {
        return image == null || image.length == 0 || StorageFileImage.isCape(image);
    }

    private static boolean isValidWorldEntry(WorldStorageEntry entry) {
        if (entry == null) return false;
        if (entry.verify == null || entry.verify.isBlank()) return false;
        if (!StorageFileHasher.worldVerify(entry)) return false;
        if (entry.playerName == null) return false;
        if (!hasValidOptionalSkin(entry.skinImage)) return false;
        return hasValidOptionalCape(entry.capeImage);
    }

    private static boolean isValidStorageEntry(SkinStorageEntry entry) {
        if (entry == null) return false;
        if (entry.verify == null || entry.verify.isBlank()) return false;
        if (!StorageFileHasher.storageVerify(entry)) return false;
        return entry.image != null && entry.image.length > 0 && StorageFileImage.isSkin(entry.image);
    }

    private static boolean isValidAccountEntry(AccountStorageEntry entry) {
        if (entry == null) return false;
        if (entry.verify == null || entry.verify.isBlank()) return false;
        if (!StorageFileHasher.accountVerify(entry)) return false;
        if (entry.playerName == null) return false;
        if (!hasValidOptionalSkin(entry.skinImage)) return false;
        if (!hasValidOptionalCape(entry.capeImage)) return false;
        if (!hasValidOptionalSkin(entry.skinStorageImage)) return false;
        return hasValidOptionalCape(entry.capeStorageImage);
    }

    //====================
    // World
    //====================

    public static synchronized WorldStorageFile world() {initialize(); return world;}

    public static void world(WorldStorageFile storage) {world = storage; WorldStorageIO.markDirty();}

    public static void reloadWorld() {world = WorldStorageIO.load();}

    //====================
    // Storage
    //====================

    public static synchronized SkinStorageFile storage() {initialize(); return skins;}

    public static void storage(SkinStorageFile storage) {skins = storage; SkinStorageIO.markDirty();}

    public static void reloadStorage() {skins = SkinStorageIO.load();}

    //====================
    // Account
    //====================

    public static synchronized AccountStorageFile account() {initialize(); return account;}

    public static void account(AccountStorageFile storage) {account = storage; AccountStorageIO.markDirty();}

    public static void reloadAccount() {account = AccountStorageIO.load();}

    //====================
    // WorldTemp
    //====================

    public static void updateWorldTemp() {initialize(); worldTemp = WorldStorageIO.copy(world);}

    public static WorldStorageFile worldSource() {
        initialize(); return WorldStorageIO.isReadOnly() ? worldTemp : world;}

    public static void resetWorldTemp() {worldTemp = new WorldStorageFile();}

    public static WorldStorageFile worldTemp() {
        if (worldTemp == null) worldTemp = WorldStorageIO.copy(world());
        return worldTemp;}

    //====================
    // AccountTemp
    //====================

    public static void updateAccountTemp() {initialize(); accountTemp = AccountStorageIO.copy(account);}

    public static AccountStorageFile accountSource() {
        initialize(); return AccountStorageIO.isReadOnly() ? accountTemp : account;}

    public static void resetAccountTemp() {accountTemp = new AccountStorageFile();}

    public static AccountStorageFile accountTemp() {
        if (accountTemp == null) accountTemp = AccountStorageIO.copy(account());
        return accountTemp;}

    //====================
    // Save
    //====================

    public static void saveWorld() {
        if (world == null) return;
        WorldStorageIO.save(world);}

    public static void saveStorage() {
        if (skins== null) return;
        SkinStorageIO.save(skins);}

    public static void saveAccount() {
        if (account == null) return;
        AccountStorageIO.save(account);}

    public static void save() {saveWorld(); saveStorage(); saveAccount();}

    //====================
    // Clear
    //====================

    public static void clearWorld() {world = new WorldStorageFile(); WorldStorageIO.markDirty();}
    public static void clearStorage() {skins = new SkinStorageFile(); SkinStorageIO.markDirty();}
    public static void clearAccount() {account = new AccountStorageFile(); AccountStorageIO.markDirty();}
    public static void clear() {
        world = new WorldStorageFile(); skins = new SkinStorageFile(); account = new AccountStorageFile();}

    //====================
    // Dirty
    //====================

    public static void markWorldDirty() {WorldStorageIO.markDirty();}

    public static void markStorageDirty() {SkinStorageIO.markDirty();}

    public static void markAccountDirty() {AccountStorageIO.markDirty();}

    //====================
    // Find
    //====================

    private static WorldStorageEntry findWorld(WorldStorageFile storage, Predicate<WorldStorageEntry> predicate) {
        if (storage == null) {initialize(); storage = world;}
        for (WorldStorageEntry entry : storage.skins) if (predicate.test(entry)) return entry;
        return null;
    }

    private static SkinStorageEntry findStorage(SkinStorageFile storage, Predicate<SkinStorageEntry> predicate) {
        if (storage == null) {initialize(); storage = skins;}
        for (SkinStorageEntry entry : storage.skins) if (predicate.test(entry)) return entry;
        return null;
    }

    private static AccountStorageEntry findAccount(AccountStorageFile storage, Predicate<AccountStorageEntry> predicate) {
        if (storage == null) {initialize(); storage = account;}
        for (AccountStorageEntry entry : storage.skins) if (predicate.test(entry)) return entry;
        return null;
    }

    public static WorldStorageEntry findWorldPlayer(String player) {
        return findWorld(world, e -> player.equals(e.playerName));}

    public static SkinStorageEntry findStoragePlayer(String player) {
        return findStorage(skins, e -> player.equals(e.skinName));}

    public static AccountStorageEntry findAccountPlayer(String player) {
        return findAccount(account, e -> player.equals(e.playerName));}

    public static WorldStorageEntry findWorldUrl(String url) {
        return findWorld(world, e -> url.equals(e.skinUrl));
    }

    public static SkinStorageEntry findStorageUrl(String url) {
        return findStorage(skins, e -> url.equals(e.skinUrl));}

    public static AccountStorageEntry findAccountUrl(String url) {
        return findAccount(account, e -> url.equals(e.skinUrl));}

    public static WorldStorageEntry findWorldUuid(String uuid) {
        return findWorld(world, e -> uuid.equals(e.uuid));
    }

    public static AccountStorageEntry findAccountUuid(String uuid) {
        return findAccount(account, e -> uuid.equals(e.uuid));}

    public static WorldStorageEntry findWorldVerify(String verify) {
        return findWorld(world, e -> verify.equals(e.verify));}

    public static SkinStorageEntry findStorageVerify(String verify) {
        return findStorage(skins, e -> verify.equals(e.verify));}

    public static AccountStorageEntry findAccountVerify(String verify) {
        return findAccount(account, e -> verify.equals(e.verify));}

    //====================
    // Contains
    //====================

    public static boolean containsWorld(String verify) {
        return findWorldVerify(verify) != null;
    }

    public static boolean containsStorage(String verify) {
        return findStorageVerify(verify) != null;
    }

    public static boolean containsAccount(String verify) {
        return findAccountVerify(verify) != null;
    }

    //====================
    // Add
    //====================

    private static boolean addWorld(WorldStorageFile storage, WorldStorageEntry entry) {
        initialize(); if (!isValidWorldEntry(entry)) return false;
        for (WorldStorageEntry e : storage.skins) if (e != null && entry.verify.equals(e.verify)) return false;
        storage.skins.add(entry); WorldStorageIO.markDirty(); return true;}

    public static boolean addWorld(WorldStorageEntry entry) {
        return addWorld(world(), entry);
    }

    private static boolean addStorage(SkinStorageFile storage, SkinStorageEntry entry) {
        initialize(); if (!isValidStorageEntry(entry)) return false;
        for (SkinStorageEntry e : storage.skins) if (e != null && entry.verify.equals(e.verify)) return false;
        storage.skins.add(entry); SkinStorageIO.markDirty(); return true;}

    public static boolean addStorage(SkinStorageEntry entry) {
        return addStorage(storage(), entry);
    }

    private static boolean addAccount(AccountStorageFile storage, AccountStorageEntry entry) {
        initialize(); if (!isValidAccountEntry(entry)) return false;

        for (AccountStorageEntry e : storage.skins) if (e != null && entry.verify.equals(e.verify)) return false;
        storage.skins.add(entry); AccountStorageIO.markDirty(); return true;}

    public static boolean addAccount(AccountStorageEntry entry) {
        return addAccount(account(), entry);
    }

    //====================
    // Remove
    //====================

    private static boolean removeWorld(WorldStorageFile storage, String verify) {
        initialize(); boolean removed = storage.skins.removeIf(e -> verify.equals(e.verify));
        if (removed) WorldStorageIO.markDirty();
        return removed;
    }

    public static boolean removeWorld(String verify) {
        return removeWorld(world(), verify);
    }

    private static boolean removeStorage(SkinStorageFile storage, String verify) {
        initialize(); boolean removed = storage.skins.removeIf(e -> verify.equals(e.verify));
        if (removed) SkinStorageIO.markDirty();
        return removed;
    }

    public static boolean removeStorage(String verify) {
        return removeStorage(storage(), verify);
    }

    private static boolean removeAccount(AccountStorageFile storage, String verify) {
        initialize(); boolean removed = storage.skins.removeIf(e -> verify.equals(e.verify));
        if (removed) AccountStorageIO.markDirty();
        return removed;}

    public static boolean removeAccount(String verify) {
        return removeAccount(account(), verify);
    }

    //====================
    // Replace
    //====================

    private static boolean replaceWorld(WorldStorageFile storage, WorldStorageEntry entry) {
        if (entry == null) return false;
        removeWorld(storage, entry.verify); return addWorld(storage, entry);}

    public static boolean replaceWorld(WorldStorageEntry entry) {
        return replaceWorld(world(), entry);
    }

    public static boolean replaceWorld(String oldVerify, WorldStorageEntry entry) {
        initialize(); if (oldVerify == null || oldVerify.isBlank()) return false;
        if (!isValidWorldEntry(entry)) return false;
        for (int i = 0; i < world.skins.size(); i++) {
            WorldStorageEntry current = world.skins.get(i);
            if (current != null && oldVerify.equals(current.verify)) {
                world.skins.set(i, entry); WorldStorageIO.markDirty(); return true;}}
        return false;}

    private static boolean replaceStorage(SkinStorageFile storage, SkinStorageEntry entry) {
        if (entry == null) return false;
        removeStorage(storage, entry.verify); return addStorage(storage, entry);}

    public static boolean replaceStorage(SkinStorageEntry entry) {
        return replaceStorage(storage(), entry);
    }

    public static boolean replaceStorage(String oldVerify, SkinStorageEntry entry) {
        initialize(); if (oldVerify == null || oldVerify.isBlank()) return false;
        if (!isValidStorageEntry(entry)) return false;
        for (int i = 0; i < skins.skins.size(); i++) {
            SkinStorageEntry current = skins.skins.get(i);
            if (current != null && oldVerify.equals(current.verify)) {
                skins.skins.set(i, entry); SkinStorageIO.markDirty(); return true;}}
        return false;}

    private static boolean replaceAccount(AccountStorageFile storage, AccountStorageEntry entry) {
        if (entry == null) return false;
        removeAccount(storage, entry.verify); return addAccount(storage, entry);}

    public static boolean replaceAccount(AccountStorageEntry entry) {
        return replaceAccount(account(), entry);
    }

    public static boolean replaceAccount(String oldVerify, AccountStorageEntry entry) {
        initialize(); if (oldVerify == null || oldVerify.isBlank()) return false;
        if (!isValidAccountEntry(entry)) return false;
        for (int i = 0; i < account.skins.size(); i++) {
            AccountStorageEntry current = account.skins.get(i);
            if (current != null && oldVerify.equals(current.verify)) {
                account.skins.set(i, entry); AccountStorageIO.markDirty(); return true;}}
        return false;}

    //====================
    // List
    //====================

    private static List<WorldStorageEntry> worldEntries(WorldStorageFile storage) {
        initialize(); return new ArrayList<>(storage.skins);}

    public static List<WorldStorageEntry> worldEntries() {
        initialize();
        if (WorldStorageIO.isReadOnly()) return worldEntries(worldTemp());
        return worldEntries(world());}

    private static List<SkinStorageEntry> storageEntries(SkinStorageFile storage) {
        initialize(); return new ArrayList<>(storage.skins);}

    public static List<SkinStorageEntry> storageEntries() {
        initialize(); if (SkinStorageIO.isReadOnly()) {
            UUID playerID = ARSClient.getAccountUuid(); if (playerID != null) {
                AccountStorageEntry accountEntry = findAccountUuid(playerID.toString());
                if (accountEntry != null && accountEntry.skinImage != null && accountEntry.skinImage.length > 0
                        && StorageFileImage.isSkin(accountEntry.skinImage)) {
                    SkinResult result = new SkinResult(accountEntry.playerName, playerID, accountEntry.skinUrl,
                            accountEntry.capeUrl, null, accountEntry.status);
                    SkinStorageEntry generated = StorageFileBuilder.buildSkin(result, false, accountEntry.skinImage);
                    if (generated != null) {
                        List<SkinStorageEntry> resultList = new ArrayList<>(); resultList.add(generated); return resultList;}}}
            return List.of();}
        return storageEntries(storage());}

    private static List<AccountStorageEntry> accountEntries(AccountStorageFile storage) {
        initialize(); return new ArrayList<>(storage.skins);}

    public static List<AccountStorageEntry> accountEntries() {
        initialize();
        if (AccountStorageIO.isReadOnly()) return accountEntries(accountTemp());
        return accountEntries(account());}

    //====================
// Size
//====================

    private static int worldSize(WorldStorageFile storage) {initialize(); return storage.skins.size();}

    public static int worldSize() {return worldSize(world());}

    private static int storageSize(SkinStorageFile storage) {initialize(); return storage.skins.size();}

    public static int storageSize() {return storageSize(storage());}

    private static int accountSize(AccountStorageFile storage) {initialize(); return storage.skins.size();}

    public static int accountSize() {return accountSize(account());}

    //====================
    // Empty
    //====================

    public static boolean worldEmpty() {return worldSize() == 0;}

    public static boolean storageEmpty() {return storageSize() == 0;}

    public static boolean accountEmpty() {return accountSize() == 0;}

    private static Object get(StorageFileType type) {
        initialize(); return switch (type) {case WORLD -> world; case STORAGE -> skins; case ACCOUNT -> account;
            default -> throw new IllegalArgumentException("LOG has no storage");};
    }

    private static void dirty(StorageFileType type) {
        switch (type) {
            case WORLD -> WorldStorageIO.markDirty();
            case STORAGE -> SkinStorageIO.markDirty();
            case ACCOUNT -> AccountStorageIO.markDirty();
        }
    }
}