package net.pinegrape1213.ars.client.client;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;

import net.minecraft.client.multiplayer.PlayerInfo;
import net.pinegrape1213.ars.client.storage.StorageFileCache;
import net.pinegrape1213.ars.client.storage.StorageFileHasher;
import net.pinegrape1213.ars.client.storage.StorageFileImage;
import net.pinegrape1213.ars.client.storage.entry.AccountStorageEntry;
import net.pinegrape1213.ars.client.storage.entry.SkinStorageEntry;
import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;

import java.util.UUID;

public final class EquippedSkinService {
    private EquippedSkinService() {}

    private static final java.util.Set<UUID> FORCE_RELOAD = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static void requestPlayerReload(UUID uuid) {
        if (uuid == null) return;
        Minecraft mc = Minecraft.getInstance(); String playerName = mc.getUser().getName();
        if (mc.getConnection() != null) {
            for (PlayerInfo info : mc.getConnection().getListedOnlinePlayers()) {
                GameProfile profile = info.getProfile();
                if (profile == null || !profile.name().equalsIgnoreCase(playerName)) continue;
                FORCE_RELOAD.add(profile.id()); return;}}
        FORCE_RELOAD.add(uuid);}

    public static boolean consumePlayerReload(UUID uuid) {return uuid != null && FORCE_RELOAD.remove(uuid);}

    public static boolean equipSkin(String targetName, boolean readOnly) {
        if (readOnly || targetName == null || targetName.isBlank()) return false;

        Minecraft mc = Minecraft.getInstance(); UUID uuid = mc.getUser().getProfileId();
        if (uuid == null) return false;

        AccountStorageEntry account = StorageFileCache.findAccountUuid(uuid.toString());
        if (account == null) return false;

        String oldVerify = account.verify; AccountStorageEntry updated = copyAccount(account);

        if ("Default".equals(targetName)) {
            updated.skinName = "Default"; updated.skinStorageUrl = account.skinUrl;
            updated.skinStorageImage = account.skinImage; updated.skinStatus = account.status;
        } else {
            SkinStorageEntry storageEntry = StorageFileCache.findStoragePlayer(targetName);
            if (storageEntry == null) return false;
            updated.skinName = storageEntry.skinName; updated.skinStorageUrl = storageEntry.skinUrl;
            updated.skinStorageImage = storageEntry.image; updated.skinStatus = storageEntry.status;}

        updated.verify = StorageFileHasher.createAccountVerify(updated);
        if (!StorageFileCache.replaceAccount(oldVerify, updated)) return false;
        StorageFileCache.saveAccount(); applyLocalPlayerSkin(mc, uuid, updated); relayToArsServerIfConnected(uuid, updated);
        return true;}

    public static void resetToDefaultIfMissing(AccountStorageEntry account) {
        if (account == null) return;
        String oldVerify = account.verify; account.skinName = "Default"; account.skinStorageUrl = account.skinUrl;
        account.skinStorageImage = account.skinImage; account.skinStatus = account.status;
        account.verify = StorageFileHasher.createAccountVerify(account);
        if (StorageFileCache.replaceAccount(oldVerify, account)) StorageFileCache.saveAccount();}

    private static void applyLocalPlayerSkin(Minecraft mc, UUID uuid, AccountStorageEntry updated) {
        String playerName = (updated.playerName != null && !updated.playerName.isBlank())
                ? updated.playerName : mc.getUser().getName();
        GameProfile profile = new GameProfile(uuid, playerName); ClientSkinCache.remove(profile);
        boolean usingStorage = updated.skinName != null && !"Default".equals(updated.skinName)
                && StorageFileImage.isSkin(updated.skinStorageImage);

        String skinUrl = usingStorage ? updated.skinStorageUrl : updated.skinUrl;
        SkinStatus status = usingStorage ? updated.skinStatus : updated.status;

        SkinResult result = new SkinResult(playerName, uuid, skinUrl, updated.capeUrl, null, status);
        ClientSkinCache.putResult(profile, result); ClientSkinManager.setPlayer(playerName, result);

        requestPlayerReload(uuid);mc.execute(() -> {
            if (mc.getConnection() != null) {
                PlayerInfo info = mc.getConnection().getPlayerInfo(uuid);
                if (info != null) info.getSkin();}
            mc.getSkinManager().get(profile);
        });
    }

    private static void relayToArsServerIfConnected(UUID uuid, AccountStorageEntry updated) {
        if (!ClientSkinManager.isServerSkinCache()) return;}

    private static AccountStorageEntry copyAccount(AccountStorageEntry src) {
        AccountStorageEntry dst = new AccountStorageEntry(); dst.playerName = src.playerName; dst.uuid = src.uuid;
        dst.skinUrl = src.skinUrl; dst.capeUrl = src.capeUrl; dst.status = src.status; dst.skinImage = src.skinImage;
        dst.capeImage = src.capeImage; dst.skinName = src.skinName; dst.skinStorageUrl = src.skinStorageUrl;
        dst.skinStorageImage = src.skinStorageImage; dst.skinStatus = src.skinStatus; dst.capeName = src.capeName;
        dst.capeStorageUrl = src.capeStorageUrl; dst.capeStorageImage = src.capeStorageImage; return dst;}
}