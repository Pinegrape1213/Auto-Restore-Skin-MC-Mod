package net.pinegrape1213.ars.client.client;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;

import net.pinegrape1213.ars.client.storage.StorageFileBuilder;
import net.pinegrape1213.ars.client.storage.StorageFileCache;
import net.pinegrape1213.ars.client.storage.StorageFileDownloader;
import net.pinegrape1213.ars.client.storage.StorageFileHasher;
import net.pinegrape1213.ars.client.storage.StorageFileImage;

import net.pinegrape1213.ars.client.storage.entry.AccountStorageEntry;
import net.pinegrape1213.ars.client.storage.io.AccountStorageIO;

import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.UniversalSkinProvider;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class AccountClient {

    private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();

    private AccountClient() {}

    private record AccountTextures(byte[] skinImage, byte[] capeImage) { }

    public static void clientAccount(GameProfile profile) {
        if (profile == null || profile.id() == null) return;
        UUID uuid = profile.id(); AccountStorageIO.reload();
        AccountStorageEntry entry = StorageFileCache.findAccountUuid(uuid.toString());
        if (isValid(entry)) return;
        if (!PENDING.add(uuid)) return;
        if (entry == null) addAccount(profile);
        else repairAccount(profile, entry);
    }

    private static boolean isValid(AccountStorageEntry entry) {
        if (entry == null) return false;
        if (entry.uuid == null || entry.uuid.isBlank()) return false;
        if (entry.playerName == null || entry.playerName.isBlank()) return false;
        if (entry.verify == null || entry.verify.isBlank()) return false;
        if (!StorageFileImage.isSkin(entry.skinImage)) return false;
        if (entry.capeImage != null && entry.capeImage.length > 0 && !StorageFileImage.isCape(entry.capeImage)) return false;
        return StorageFileHasher.accountVerify(entry);
    }

    private static CompletableFuture<AccountTextures> downloadTextures(SkinResult result) {
        CompletableFuture<byte[]> skinFuture = StorageFileDownloader.downloadAsync(result.skinUrl()).thenApply(png -> {
            if (!StorageFileImage.isSkin(png)) return null;
            return png;});
        CompletableFuture<byte[]> capeFuture; if (result.capeUrl() != null && !result.capeUrl().isBlank())
            capeFuture = StorageFileDownloader.downloadAsync(result.capeUrl()).thenApply(png -> {
                if (!StorageFileImage.isCape(png)) return null;
                return png;}).exceptionally(throwable -> null);
        else capeFuture = CompletableFuture.completedFuture(null);
        return skinFuture.thenCombine(capeFuture, AccountTextures::new);
    }

    private static void addAccount(GameProfile profile) {
        CompletableFuture.supplyAsync(() -> UniversalSkinProvider.findSkin(profile))
                .thenCompose(result -> {
                    if (result == null || result.isNoInternet() || !result.hasSkin())
                        return CompletableFuture.completedFuture(null);
                    return downloadTextures(result).thenApply(textures -> {
                        if (textures == null || textures.skinImage() == null) return null;
                        return StorageFileBuilder.buildAccount(result, textures.skinImage(), textures.capeImage());
                    });
                })
                .thenAccept(entry -> {
                    if (entry == null) {PENDING.remove(profile.id()); return;}
                    Minecraft.getInstance().execute(() -> {try {
                            if (StorageFileCache.findAccountUuid(entry.uuid) == null) StorageFileCache.addAccount(entry);
                        } finally {PENDING.remove(profile.id());}
                    });
                })
                .exceptionally(throwable -> {
                    throwable.printStackTrace(); PENDING.remove(profile.id()); return null;
                });
    }

    private static void repairAccount(GameProfile profile, AccountStorageEntry oldEntry) {
        CompletableFuture.supplyAsync(() -> UniversalSkinProvider.findSkin(profile))
                .thenCompose(result -> {
                    if (result == null || result.isNoInternet() || !result.hasSkin())
                        return CompletableFuture.completedFuture(null);
                    return downloadTextures(result).thenApply(textures -> {
                        if (textures == null || textures.skinImage() == null) return null;
                        return StorageFileBuilder.buildAccount(result, textures.skinImage(), textures.capeImage());});
                })
                .thenAccept(newEntry -> {
                    if (newEntry == null) {PENDING.remove(profile.id()); return;}
                    Minecraft.getInstance().execute(() -> {try {
                            preserveStorageSkin(oldEntry, newEntry);
                            StorageFileCache.replaceAccount(oldEntry.verify, newEntry);
                        } finally {PENDING.remove(profile.id());}});
                })
                .exceptionally(throwable -> {
                    throwable.printStackTrace(); PENDING.remove(profile.id()); return null;
                });
    }

    public static void refreshAccount(GameProfile profile) {
        if (profile == null || profile.id() == null) return;
        UUID uuid = profile.id(); if (!PENDING.add(uuid)) return;

        CompletableFuture.supplyAsync(() -> UniversalSkinProvider.findSkin(profile))
                .thenCompose(result -> {
                    if (result == null || result.isNoInternet() || !result.hasSkin())
                        return CompletableFuture.completedFuture(null);
                    return downloadTextures(result).thenApply(textures -> {
                        if (textures == null || textures.skinImage() == null) return null;
                        return StorageFileBuilder.buildAccount(result, textures.skinImage(), textures.capeImage());
                    });
                })
                .thenAccept(newEntry -> {
                    if (newEntry == null) {PENDING.remove(uuid); return;}
                    Minecraft.getInstance().execute(() -> {try {
                        AccountStorageEntry current = StorageFileCache.findAccountUuid(uuid.toString());
                        if (current == null) StorageFileCache.addAccount(newEntry);
                        else {preserveStorageSkin(current, newEntry);
                            StorageFileCache.replaceAccount(current.verify, newEntry);}
                        } finally {PENDING.remove(uuid);}
                    });
                })
                .exceptionally(throwable -> {throwable.printStackTrace(); PENDING.remove(uuid); return null;});
    }

    private static void preserveStorageSkin(AccountStorageEntry oldEntry, AccountStorageEntry newEntry) {
        if (oldEntry == null || newEntry == null) return;
        newEntry.skinName = oldEntry.skinName;
        newEntry.skinStorageUrl = oldEntry.skinStorageUrl;
        newEntry.skinStorageImage = oldEntry.skinStorageImage;
        newEntry.skinStatus = oldEntry.skinStatus;}

    public static void clearPending() {PENDING.clear();}
}