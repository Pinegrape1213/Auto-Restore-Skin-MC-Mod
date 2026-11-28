package net.pinegrape1213.ars.client.storage;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import net.pinegrape1213.ars.client.mixin.TextureManagerAccessor;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public final class StorageFileNative {
    private static final Executor IMAGE_EXECUTOR = Util.nonCriticalIoPool().forName("arsSkinImage");

    private StorageFileNative() {}

    public static NativeImage read(byte[] bytes) {
        try {NativeImage image = NativeImage.read(bytes); return processLegacySkin(image);
        } catch (IOException e) {throw new RuntimeException("Failed to read skin image", e);}
    }

    private static NativeImage processLegacySkin(NativeImage image) {
        int width = image.getWidth(), height = image.getHeight();
        if (width != 64 || (height != 32 && height != 64)) {
            image.close(); throw new IllegalStateException("Invalid skin size " + width + "x" + height);}
        boolean legacy = height == 32; if (legacy) {
            NativeImage newImage = new NativeImage(64, 64, true);
            newImage.copyFrom(image); image.close(); image = newImage;
            newImage.fillRect(0, 32, 64, 32, 0);
            newImage.copyRect(4, 16, 16, 32, 4, 4, true, false);
            newImage.copyRect(8, 16, 16, 32, 4, 4, true, false);
            newImage.copyRect(0, 20, 24, 32, 4, 12, true, false);
            newImage.copyRect(4, 20, 16, 32, 4, 12, true, false);
            newImage.copyRect(8, 20, 8, 32, 4, 12, true, false);
            newImage.copyRect(12, 20, 16, 32, 4, 12, true, false);
            newImage.copyRect(44, 16, -8, 32, 4, 4, true, false);
            newImage.copyRect(48, 16, -8, 32, 4, 4, true, false);
            newImage.copyRect(40, 20, 0, 32, 4, 12, true, false);
            newImage.copyRect(44, 20, -8, 32, 4, 12, true, false);
            newImage.copyRect(48, 20, -16, 32, 4, 12, true, false);
            newImage.copyRect(52, 20, -8, 32, 4, 12, true, false);
        }
        setNoAlpha(image, 0, 0, 32, 16);
        if (legacy) doNotchTransparencyHack(image, 32, 0, 64, 32);
        setNoAlpha(image, 0, 16, 64, 32); setNoAlpha(image, 16, 48, 48, 64);
        return image;}

    private static void setNoAlpha(NativeImage image, int x0, int y0, int x1, int y1) {
        for (int x = x0; x < x1; x++) for (int y = y0; y < y1; y++)
            image.setPixel(x, y, ARGB.opaque(image.getPixel(x, y)));}

    private static void doNotchTransparencyHack(NativeImage image, int x0, int y0, int x1, int y1) {
        for (int x = x0; x < x1; x++) for (int y = y0; y < y1; y++)
            if (ARGB.alpha(image.getPixel(x, y)) < 128) return;
        for (int x = x0; x < x1; x++) for (int y = y0; y < y1; y++)
            image.setPixel(x, y, image.getPixel(x, y) & 0x00FFFFFF);
    }

    public static NativeImage readSkin(byte[] bytes) {
        try {NativeImage image = NativeImage.read(bytes); return processLegacySkin(image);
        } catch (IOException e) {throw new RuntimeException("Failed to read skin image", e);}
    }

    public static NativeImage readCape(byte[] bytes) {
        try {
            NativeImage image = NativeImage.read(bytes); int width = image.getWidth(), height = image.getHeight();
            if (width != 64 || height != 32) {
                image.close(); throw new IllegalStateException("Invalid cape size: " + width + "x" + height);}
            return image;
        } catch (IOException e) {throw new RuntimeException("Failed to read cape image", e);}
    }

    public static CompletableFuture<ClientAsset.Texture> register(TextureManager textureManager, Executor mainThreadExecutor, Identifier textureId, byte[] image) {
        return CompletableFuture.supplyAsync(() -> read(image), IMAGE_EXECUTOR).thenApplyAsync(nativeImage -> {
            DynamicTexture texture = new DynamicTexture(textureId::toString, nativeImage);
            textureManager.register(textureId, texture);
            return new ClientAsset.DownloadedTexture(textureId, "ars");}, mainThreadExecutor);
    }

    private static Identifier createTextureId(String verify) {
        String safe = verify == null ? "unknown" : verify;
        safe = safe.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9/._-]", "");
        return Identifier.fromNamespaceAndPath("ars", "skins/" + safe);
    }

    public static CompletableFuture<ClientAsset.Texture> registerSkin(
            TextureManager textureManager, Executor mainThreadExecutor, Identifier textureId, byte[] image) {
        return CompletableFuture.supplyAsync(() -> readSkin(image), IMAGE_EXECUTOR).thenApplyAsync(
                nativeImage -> {
                    DynamicTexture texture = new DynamicTexture(textureId::toString, nativeImage);
                    textureManager.register(textureId, texture);
                    return new ClientAsset.DownloadedTexture(textureId, "ars");},
                mainThreadExecutor);
    }

    public static CompletableFuture<ClientAsset.Texture> registerCape(
            TextureManager textureManager, Executor mainThreadExecutor, Identifier textureId, byte[] image) {
        return CompletableFuture.supplyAsync(() -> readCape(image), IMAGE_EXECUTOR).thenApplyAsync(nativeImage -> {
                    DynamicTexture texture = new DynamicTexture(textureId::toString, nativeImage);
                    textureManager.register(textureId, texture);
                    return new ClientAsset.DownloadedTexture(textureId, "ars");},
                mainThreadExecutor);
    }

    public static CompletableFuture<PlayerSkin> registerPlayerSkin(TextureManager textureManager, Executor mainThreadExecutor,
            String verify, byte[] skinImage, byte[] capeImage, PlayerModelType modelType) {
        Identifier skinTextureId = createTextureId(verify + "_skin"),
                capeTextureId = createTextureId(verify + "_cape");
        Map<Identifier, AbstractTexture> map = ((TextureManagerAccessor) textureManager).ars$getByPath();

        // =============================================
        // SKIN
        // =============================================

        CompletableFuture<ClientAsset.Texture> skinFuture;

        skinFuture = map.containsKey(skinTextureId) ?
                CompletableFuture.completedFuture(new ClientAsset.DownloadedTexture(skinTextureId, "ars")) :
                registerSkin(textureManager, mainThreadExecutor, skinTextureId, skinImage);

        // =============================================
        // CAPE
        // =============================================

        CompletableFuture<ClientAsset.Texture> capeFuture;

        if (capeImage == null || capeImage.length == 0) capeFuture = CompletableFuture.completedFuture(null);
        else if (map.containsKey(capeTextureId))
            capeFuture = CompletableFuture.completedFuture(new ClientAsset.DownloadedTexture(capeTextureId, "ars"));
        else capeFuture = registerCape(textureManager, mainThreadExecutor, capeTextureId, capeImage);

        // =============================================
        // PLAYER SKIN
        // =============================================

        return skinFuture.thenCombine(capeFuture, (skinTexture, capeTexture) ->
                PlayerSkin.insecure(skinTexture,capeTexture, capeTexture,modelType));
    }
}