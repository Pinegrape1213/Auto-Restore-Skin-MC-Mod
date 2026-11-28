package net.pinegrape1213.ars.client.gui.preview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.gui.dialog.EditSkinDialogScreen;
import net.pinegrape1213.ars.client.mixin.ClientMannequinAccessor;
import net.pinegrape1213.ars.client.storage.*;
import net.pinegrape1213.ars.client.storage.entry.*;
import net.pinegrape1213.ars.skin.ServerSkinDecoder;
import net.pinegrape1213.ars.skin.SkinResult;

import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.minecraft.world.entity.player.PlayerModelType.SLIM;
import static net.minecraft.world.entity.player.PlayerModelType.WIDE;

public final class SkinPreviewRenderer {

    private static ClientMannequin mannequin;
    private static UUID lastUuid;
    private static PlayerSkin currentSkin;
    private static boolean forceFallback;

    private static boolean renderingPreview;

    private static String lastEditVerify;

    public static boolean isRenderingPreview() {return renderingPreview;}

    private static final ClientAsset.ResourceTexture NO_SKIN = new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("auto-restore-skin", "no_skin"));

    private static final PlayerSkin FALLBACK_SKIN = PlayerSkin.insecure(NO_SKIN, null, null, WIDE);

    private SkinPreviewRenderer() {}

    public static PlayerSkin getCurrentSkin() {return currentSkin;}

    public static boolean shouldForceFallback() {return forceFallback;}

    private static ClientMannequin mannequin() {
        Minecraft mc = Minecraft.getInstance();
        if (mannequin == null && mc.level != null) {
            mannequin = new ClientMannequin(mc.level, mc.playerSkinRenderCache()); mannequin.setId(-1);}
        return mannequin;
    }

    private static void updateProfile(SkinResult result, SkinPreview mode) {
        ClientMannequin mannequin = mannequin();
        if (mannequin == null || result == null) {currentSkin = FALLBACK_SKIN; forceFallback = true; return;}
        Minecraft mc = Minecraft.getInstance(); switch (mode) {
            case LOG -> updateLogSkin(mannequin, result);
            case WORLD -> updateWorldSkin(mannequin, result, mc);
            case SKINS -> updateStorageSkin(mannequin, result, mc);
            case ACCOUNT_NO_CAPE -> updateAccountNoCapeSkin(mannequin, result, mc);
            case EDIT_SKIN -> updateEditSkin(mannequin, mc);
        }
    }

    private static void updateLogSkin(ClientMannequin mannequin, SkinResult result) {
        UUID uuid = result.id();
        if (uuid == null) {currentSkin = FALLBACK_SKIN; forceFallback = true; return;}
        if (!uuid.equals(lastUuid)) lastUuid = uuid;
        PlayerSkin skin = ClientSkinCache.getSkin(uuid);
        if (skin != null) {currentSkin = skin; forceFallback = false; ((ClientMannequinAccessor) mannequin).ars$setSkin(skin);}
        else {currentSkin = FALLBACK_SKIN; forceFallback = true; ((ClientMannequinAccessor) mannequin).ars$setSkin(FALLBACK_SKIN);}
    }

    private static void updateWorldSkin(ClientMannequin mannequin, SkinResult result, Minecraft mc) {
        if (result.skinUrl() == null || result.skinUrl().isBlank()) {setFallback(mannequin); return;}
        WorldStorageEntry entry = StorageFileCache.findWorldUrl(result.skinUrl());
        if (entry == null || !StorageFileImage.isSkin(entry.skinImage)) {setFallback(mannequin); return;}
        UUID uuid; try {uuid = UUID.fromString(entry.uuid);}
        catch (Exception e) {setFallback(mannequin); return;}
        if (!uuid.equals(lastUuid)) lastUuid = uuid;
        PlayerModelType model = StorageFileImage.isSlim(entry.skinImage) ? SLIM : WIDE;
        byte[] capeImage = StorageFileImage.isCape(entry.capeImage) ? entry.capeImage : null;
        StorageFileNative.registerPlayerSkin(
                mc.getTextureManager(), mc::execute, entry.verify, entry.skinImage, capeImage, model)
                .thenAccept(skin -> {
                    currentSkin = skin; forceFallback = false;
                    ClientMannequin current = mannequin();
                    if (current != null) ((ClientMannequinAccessor) current).ars$setSkin(skin);});
    }

    private static void updateStorageSkin(ClientMannequin mannequin, SkinResult result, Minecraft mc) {
        if (result.skinUrl() == null || result.skinUrl().isBlank()) {setFallback(mannequin); return;}
        SkinStorageEntry entry = StorageFileCache.findStorageUrl(result.skinUrl());
        if (entry == null || !StorageFileImage.isSkin(entry.image)) {setFallback(mannequin); return;}
        UUID uuid = UUID.nameUUIDFromBytes(("ars:storage:" + entry.verify).getBytes(UTF_8));
        if (!uuid.equals(lastUuid)) lastUuid = uuid;
        PlayerModelType model = ServerSkinDecoder.isSlim(result.textures()) ? SLIM : WIDE;
        StorageFileNative.registerPlayerSkin(
                mc.getTextureManager(), mc::execute, entry.verify, entry.image, null, model)
                .thenAccept(skin -> {
                    currentSkin = skin; forceFallback = false; ClientMannequin current = mannequin();
                    if (current != null) ((ClientMannequinAccessor) current).ars$setSkin(skin);});}

    private static void updateAccountSkin(ClientMannequin mannequin, SkinResult result, Minecraft mc) {
        if (result.skinUrl() == null || result.skinUrl().isBlank()) {setFallback(mannequin); return;}
        AccountStorageEntry entry = StorageFileCache.findAccountUrl(result.skinUrl());
        if (entry == null || !StorageFileImage.isSkin(entry.skinImage)) {setFallback(mannequin); return;}
        UUID uuid = UUID.nameUUIDFromBytes(("ars:storage:" + entry.verify).getBytes(UTF_8));
        if (entry.uuid != null) uuid = UUID.fromString(entry.uuid);
        if (!uuid.equals(lastUuid)) lastUuid = uuid;
        PlayerModelType model = ServerSkinDecoder.isSlim(result.textures()) ? SLIM : WIDE;
        StorageFileNative.registerPlayerSkin(
                        mc.getTextureManager(), mc::execute, entry.verify, entry.skinImage, null, model)
                .thenAccept(skin -> {
                    currentSkin = skin; forceFallback = false; ClientMannequin current = mannequin();
                    if (current != null) ((ClientMannequinAccessor) current).ars$setSkin(skin);});}

    private static void updateAccountNoCapeSkin(ClientMannequin mannequin, SkinResult result, Minecraft mc) {
        UUID targetUuid = result.id();
        if (targetUuid == null && mc.getUser() != null) targetUuid = mc.getUser().getProfileId();
        AccountStorageEntry entry = null;
        if (targetUuid != null) entry = StorageFileCache.findAccountUuid(targetUuid.toString());
        if (entry == null && result.skinUrl() != null && !result.skinUrl().isBlank())
            entry = StorageFileCache.findAccountUrl(result.skinUrl());
        if (entry == null || !StorageFileImage.isSkin(entry.skinImage)) {setFallback(mannequin); return;}
        UUID uuid = targetUuid != null ? targetUuid
                : UUID.nameUUIDFromBytes(("ars:account:" + entry.verify).getBytes(UTF_8));
        if (!uuid.equals(lastUuid)) lastUuid = uuid;
        PlayerModelType model = StorageFileImage.isSlim(entry.skinImage) ? SLIM : WIDE;
        StorageFileNative.registerPlayerSkin(
                        mc.getTextureManager(), mc::execute, entry.verify + "_default", entry.skinImage, null, model)
                .thenAccept(skin -> {
                    if (skin == null) return;
                    currentSkin = skin; forceFallback = false; ClientMannequin current = mannequin();
                    if (current != null) ((ClientMannequinAccessor) current).ars$setSkin(skin);
                });
    }

    private static void updateEditSkin(ClientMannequin mannequin, Minecraft mc) {
        byte[] image = EditSkinDialogScreen.getSkinImage();
        if (image == null || !StorageFileImage.isSkin(image)) {lastEditVerify = null; setFallback(mannequin); return;}
        String verify = StorageFileHasher.createPreviewVerify(image);
        if (verify.equals(lastEditVerify)) return;
        lastEditVerify = verify; PlayerModelType model = StorageFileImage.isSlim(image) ? SLIM : WIDE;
        StorageFileNative.registerPlayerSkin(mc.getTextureManager(), mc::execute, verify, image, null, model)
                .thenAccept(skin -> mc.execute(() -> {
                    if (!verify.equals(lastEditVerify)) return;
                    currentSkin = skin; forceFallback = false; ClientMannequin current = mannequin();
                    if (current != null) ((ClientMannequinAccessor) current).ars$setSkin(skin);}));
    }

    private static void setFallback(ClientMannequin mannequin) {
        currentSkin = FALLBACK_SKIN; forceFallback = true;
        ((ClientMannequinAccessor) mannequin).ars$setSkin(FALLBACK_SKIN);}

    public static void render(
            GuiGraphicsExtractor graphics, int left, int top, int right, int bottom,
            int size, float mouseX, float mouseY, SkinResult result, SkinPreview mode) {
        ClientMannequin mannequin = mannequin(); if (mannequin == null || result == null) return;
        updateProfile(result, mode); renderingPreview = true;
        try {InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left, top, right, bottom, size,
                0.0625F, mouseX, mouseY, mannequin);} finally {renderingPreview = false;}}

    public static void clear() {mannequin = null; lastUuid = null; currentSkin = null; forceFallback = false; lastEditVerify = null;}
}