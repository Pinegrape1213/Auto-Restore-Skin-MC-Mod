package net.pinegrape1213.ars.client.storage;

import net.pinegrape1213.ars.client.storage.entry.*;
import net.pinegrape1213.ars.skin.SkinResult;

public final class StorageFileBuilder {
    private StorageFileBuilder() {}

    public static WorldStorageEntry buildWorld(SkinResult result, byte[] skinImage, byte[] capeImage) {
        if (result == null) return null;
        if (skinImage == null) return null;
        if (!StorageFileImage.isSkin(skinImage)) return null;
        WorldStorageEntry entry = new WorldStorageEntry(); entry.playerName = result.name();
        entry.uuid = result.id() == null ? "" : result.id().toString(); entry.skinUrl = result.skinUrl();
        entry.capeUrl = result.capeUrl(); entry.status = result.status(); entry.skinImage = skinImage;
        entry.capeImage = capeImage == null ? new byte[0] : capeImage;
        entry.verify = StorageFileHasher.createWorldVerify(entry); return entry;
    }

    public static SkinStorageEntry buildSkin(SkinResult result, boolean favourite, byte[] image) {
        if (result == null) return null;
        if (image == null) return null;
        if (!StorageFileImage.isSkin(image)) return null;
        SkinStorageEntry entry = new SkinStorageEntry(); entry.skinName = result.name(); entry.skinUrl = result.skinUrl();
        entry.status = result.status(); entry.favorite = favourite; entry.image = image;
        entry.verify = StorageFileHasher.createStorageVerify(entry); return entry;
    }

    public static AccountStorageEntry buildAccount(SkinResult result, byte[] skinImage, byte[] capeImage) {
        if (result == null) return null;

        // Skin optional
        if (skinImage != null && skinImage.length > 0 && !StorageFileImage.isSkin(skinImage)) return null;

        // Cape optional
        if (capeImage != null && capeImage.length > 0 && !StorageFileImage.isCape(capeImage)) capeImage = new byte[0];

        AccountStorageEntry entry = new AccountStorageEntry();

        // =====================================================
        // ACCOUNT
        // =====================================================

        entry.playerName = result.name() == null ? "" : result.name();
        entry.uuid = result.id() == null ? "" : result.id().toString();
        entry.skinUrl = result.skinUrl() == null ? "" : result.skinUrl();
        entry.capeUrl = result.capeUrl() == null ? "" : result.capeUrl();
        entry.status = result.status();
        entry.skinImage = skinImage == null ? new byte[0] : skinImage;
        entry.capeImage = capeImage == null ? new byte[0] : capeImage;

        // =====================================================
        // STORAGE SKIN
        // =====================================================

        entry.skinName = "Default"; entry.skinStorageUrl = entry.skinUrl; entry.capeName = "Default";
        entry.capeStorageUrl = entry.capeUrl; entry.skinStatus = entry.status; entry.skinStorageImage = entry.skinImage;
        entry.capeStorageImage = entry.capeImage;

        // =====================================================
        // VERIFY
        // =====================================================

        entry.verify = StorageFileHasher.createAccountVerify(entry); return entry;
    }
}