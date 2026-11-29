package net.pinegrape1213.ars.client.skin;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.mixin.SkinManagerAccessor;
import net.pinegrape1213.ars.client.storage.StorageFileBuilder;
import net.pinegrape1213.ars.client.storage.StorageFileCache;
import net.pinegrape1213.ars.client.storage.StorageFileDownloader;
import net.pinegrape1213.ars.client.storage.StorageFileHasher;
import net.pinegrape1213.ars.client.storage.StorageFileImage;
import net.pinegrape1213.ars.client.storage.StorageFileNative;
import net.pinegrape1213.ars.client.storage.entry.AccountStorageEntry;
import net.pinegrape1213.ars.client.storage.entry.WorldStorageEntry;
import net.pinegrape1213.ars.skin.ServerSkinDecoder;
import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static net.pinegrape1213.ars.ARSMain.LOGGER;

public final class SkinDownloader {
    private static final Executor ARS_STORAGE_EXECUTOR = Util.nonCriticalIoPool().forName("arsWorldStorage");
    private SkinDownloader() {}

    /*
     * ============================================================
     * Downloaded Textures
     * ============================================================
     */

    public record DownloadedTextures(byte[] skinImage, byte[] capeImage) {}

    /*
     * ============================================================
     * SERVER
     * ============================================================
     */

    public static CompletableFuture<Optional<PlayerSkin>> loadServer(GameProfile profile, SkinResult result) {
        try {
            String skinUrl = result.skinUrl();
            if (skinUrl == null || skinUrl.isBlank()) return CompletableFuture.completedFuture(Optional.empty());
            SkinTextureDownloader downloader = ((SkinManagerAccessor) Minecraft.getInstance().getSkinManager()).ars$getSkinTextureDownloader();
            Path dir = Path.of("Auto Restore Skin", "Server Skin Cache");
            Files.createDirectories(dir); String id = profile.id().toString().replace("-", "");
            Identifier skinTexture = Identifier.fromNamespaceAndPath("ars", "skins/" + id); Path skinFile = dir.resolve(id + "_skin.png");
            CompletableFuture<ClientAsset.Texture> skinFuture = downloader.downloadAndRegisterSkin(skinTexture, skinFile, skinUrl, true);
            CompletableFuture<ClientAsset.Texture> capeFuture; String capeUrl = result.capeUrl();

            if (capeUrl != null && !capeUrl.isBlank()) {
                Identifier capeTexture = Identifier.fromNamespaceAndPath("ars", "capes/" + id);
                Path capeFile = dir.resolve(id + "_cape.png");
                capeFuture = downloader.downloadAndRegisterSkin(capeTexture, capeFile, capeUrl, false).exceptionally(throwable -> null);
            } else capeFuture = CompletableFuture.completedFuture(null);

            return skinFuture.thenCombine(capeFuture, (body, cape) -> {
                        if (body == null) return Optional.<PlayerSkin>empty();
                        PlayerModelType model = ServerSkinDecoder.isSlim(result.textures()) ? PlayerModelType.SLIM : PlayerModelType.WIDE;
                        PlayerSkin skin = PlayerSkin.insecure(body, cape, cape, model);
                        ClientSkinCache.putSkin(profile, skin); markLoaded(profile, result); return Optional.of(skin);})
                    .exceptionally(throwable -> {
                        LOGGER.warn("Failed to load server skin: {}", profile.name(), throwable); return Optional.empty();});
        } catch (Exception e) {LOGGER.warn("Failed to prepare server skin: {}", profile.name(), e);
            return CompletableFuture.completedFuture(Optional.empty());}
    }

    /*
     * ============================================================
     * WORLD
     * ============================================================
     */

    public static CompletableFuture<Optional<PlayerSkin>> loadWorld(GameProfile profile, SkinResult result) {
        PlayerSkin cached = ClientSkinCache.getSkin(profile);
        if (cached != null) return CompletableFuture.completedFuture(Optional.of(cached));
        CompletableFuture<Optional<PlayerSkin>> pending = ClientSkinCache.getPending(profile.id());
        if (pending != null) return pending;
        try {
            WorldStorageEntry entry = StorageFileCache.findWorldUuid(profile.id().toString());
            if (entry == null && profile.name() != null && !profile.name().isBlank())
                for (WorldStorageEntry candidate : StorageFileCache.worldEntries()) {
                    if (candidate != null && candidate.playerName != null
                            && candidate.playerName.equalsIgnoreCase(profile.name())
                            && StorageFileHasher.worldVerify(candidate)
                            && StorageFileImage.isSkin(candidate.skinImage)) {
                        entry = candidate; break;}}

            if (entry != null && StorageFileHasher.worldVerify(entry) && StorageFileImage.isSkin(entry.skinImage)) {
                SkinResult worldResult = restoreWorldResult(profile, entry);
                if (worldResult != null) ClientSkinCache.putResult(profile, worldResult);
                final SkinResult finalResult = worldResult; PlayerModelType model = PlayerModelType.WIDE;
                if (finalResult != null && finalResult.textures() != null
                        && ServerSkinDecoder.isSlim(finalResult.textures())) model = PlayerModelType.SLIM;
                final PlayerModelType finalModel = model;
                CompletableFuture<Optional<PlayerSkin>> future = StorageFileNative
                        .registerPlayerSkin(Minecraft.getInstance().getTextureManager(), Minecraft.getInstance(), entry.verify,
                                entry.skinImage, entry.capeImage, finalModel).thenApply(playerSkin -> {
                                    if (playerSkin == null) return Optional.<PlayerSkin>empty();
                                    ClientSkinCache.putSkin(profile, playerSkin);
                                    if (finalResult != null && finalResult.id() != null)
                                        ClientSkinCache.putAlias(profile.id(), finalResult.id(), playerSkin);
                                    markLoaded(profile, finalResult); return Optional.of(playerSkin);})
                        .exceptionally(throwable -> {
                            LOGGER.warn("Failed to load world skin: {}", profile.name(), throwable);
                            return Optional.empty();});
                ClientSkinCache.putPending(profile.id(), future); return future;}
            if (result == null || result.skinUrl() == null || result.skinUrl().isBlank())
                return CompletableFuture.completedFuture(Optional.empty());
            CompletableFuture<byte[]> skinFuture = StorageFileDownloader.downloadAsync(result.skinUrl())
                    .thenApply(png -> {
                        if (!StorageFileImage.isSkin(png)) return null;
                        return png;}).exceptionally(throwable -> null);

            CompletableFuture<byte[]> capeFuture; if (result.capeUrl() != null && !result.capeUrl().isBlank())
                capeFuture = StorageFileDownloader.downloadAsync(result.capeUrl()).thenApply(
                        png -> {if (!StorageFileImage.isCape(png)) return null;
                            return png;}).exceptionally(throwable -> null);
            else capeFuture = CompletableFuture.completedFuture(null);
            CompletableFuture<Optional<PlayerSkin>> future = skinFuture
                    .thenCombine(capeFuture, DownloadedTextures::new).thenCompose(textures -> {
                        byte[] skinImage = textures.skinImage, capeImage = textures.capeImage;
                        if (skinImage == null)
                            return CompletableFuture.completedFuture(Optional.<PlayerSkin>empty());
                        scheduleWorldStorage(result, skinImage, capeImage);
                        PlayerModelType model = PlayerModelType.WIDE;
                        if (result.textures() != null && ServerSkinDecoder.isSlim(result.textures()))
                            model = PlayerModelType.SLIM;
                        final PlayerModelType finalModel = model;
                        String textureId = result.id() != null ? result.id().toString() : profile.id().toString();
                        return StorageFileNative.registerPlayerSkin(Minecraft.getInstance().getTextureManager(),
                                        Minecraft.getInstance(), textureId, skinImage, capeImage, finalModel)
                                .thenApply(playerSkin -> {
                                    if (playerSkin == null) return Optional.<PlayerSkin>empty();
                                    ClientSkinCache.putSkin(profile, playerSkin);
                                    if (result.id() != null) ClientSkinCache.putAlias(profile.id(), result.id(), playerSkin);
                                    markLoaded(profile, result); return Optional.of(playerSkin);});}
                    ).exceptionally(throwable -> {
                        LOGGER.warn("Failed to download world skin: {}", profile.name(), throwable); return Optional.empty();});
            ClientSkinCache.putPending(profile.id(), future); return future;} catch (Exception e) {
            LOGGER.warn("Failed to prepare world skin: {}", profile.name(), e);
            CompletableFuture<Optional<PlayerSkin>> failed = CompletableFuture.completedFuture(Optional.empty());
            ClientSkinCache.putPending(profile.id(), failed); return failed;}
    }

    /*
     * ============================================================
     * RESTORE WORLD RESULT
     * ============================================================
     */

    private static SkinResult restoreWorldResult(GameProfile profile, WorldStorageEntry entry) {
        if (profile == null || profile.id() == null || entry == null) return null;
        try {UUID resultId;
            try {resultId = UUID.fromString(entry.uuid);} catch (Exception ignored) {resultId = profile.id();}
            String playerName = entry.playerName != null && !entry.playerName.isBlank() ? entry.playerName : profile.name();
            return new SkinResult(playerName, resultId, entry.skinUrl, entry.capeUrl, null, entry.status);
        } catch (Exception e) {LOGGER.warn("Cannot restore SkinResult from WorldStorage: {}", profile.name(), e);
            return null;}}

    /*
     * ============================================================
     * ACCOUNT
     * ============================================================
     */

    private static boolean isStorageSkin(AccountStorageEntry entry) {
        return entry != null && !"Default".equals(entry.skinName) && StorageFileImage.isSkin(entry.skinStorageImage);
    }

    public static CompletableFuture<Optional<PlayerSkin>> loadAccount(GameProfile profile, AccountStorageEntry entry) {
        if (profile == null || profile.id() == null || entry == null)
            return CompletableFuture.completedFuture(Optional.empty());
        CompletableFuture<Optional<PlayerSkin>> pending = ClientSkinCache.getPending(profile.id());
        if (pending != null) return pending;
        boolean storageSkin = isStorageSkin(entry);
        byte[] skinImage = storageSkin ? entry.skinStorageImage : entry.skinImage;
        SkinResult accountResult = restoreAccountResult(profile, entry);
        if (accountResult != null) ClientSkinCache.putResult(profile, accountResult);
        final SkinResult finalResult = accountResult;
        PlayerModelType model = StorageFileImage.isSlim(skinImage) ? PlayerModelType.SLIM : PlayerModelType.WIDE;
        CompletableFuture<Optional<PlayerSkin>> future = StorageFileNative
                .registerPlayerSkin(Minecraft.getInstance().getTextureManager(), Minecraft.getInstance(),
                        entry.verify, skinImage, entry.capeImage, model)
                .thenApply(playerSkin -> {
                    if (playerSkin == null) return Optional.<PlayerSkin>empty();
                    ClientSkinCache.putSkin(profile, playerSkin); markLoaded(profile, finalResult);
                    return Optional.of(playerSkin);
                }).exceptionally(throwable -> {
                    LOGGER.warn("Failed to load account skin: {}", profile.name(), throwable);
                    return Optional.empty();});
        ClientSkinCache.putPending(profile.id(), future); return future;}

    /*
     * ============================================================
     * RESTORE ACCOUNT RESULT
     * ============================================================
     */

    private static SkinResult restoreAccountResult(GameProfile profile, AccountStorageEntry entry) {
        if (profile == null || profile.id() == null || entry == null) return null;
        try {
            UUID resultId; try {resultId = UUID.fromString(entry.uuid);} catch (Exception ignored) {resultId = profile.id();}
            String playerName = entry.playerName != null && !entry.playerName.isBlank() ? entry.playerName : profile.name();
            boolean storageSkin = isStorageSkin(entry);
            String skinUrl = storageSkin ? entry.skinStorageUrl : entry.skinUrl;
            SkinStatus status = storageSkin ? entry.skinStatus : entry.status;
            return new SkinResult(playerName, resultId, skinUrl, entry.capeUrl, null, status);
        } catch (Exception e) {
            LOGGER.warn("Cannot restore SkinResult from AccountStorage: {}", profile.name(), e); return null;
        }
    }

    /*
     * ============================================================
     * SCHEDULE WORLD STORAGE
     * ============================================================
     */

    private static void scheduleWorldStorage(SkinResult result, byte[] skinImage, byte[] capeImage) {
        CompletableFuture
                .supplyAsync(() -> StorageFileBuilder.buildWorld(result, skinImage, capeImage), ARS_STORAGE_EXECUTOR)
                .thenAccept(entry -> {
                    if (entry == null) return;
                    Minecraft.getInstance().execute(() -> {
                        WorldStorageEntry oldEntry = StorageFileCache.findWorldUuid(entry.uuid);
                        if (oldEntry == null) StorageFileCache.addWorld(entry);
                        else StorageFileCache.replaceWorld(oldEntry.verify, entry);
                    });}).exceptionally(throwable -> {
                        LOGGER.warn("Failed to save World Storage", throwable); return null;});
    }

    private static void markLoaded(GameProfile profile, SkinResult result) {
        if (profile == null || result == null) return;
        if (!result.hasSkin()) return;
        ClientSkinManager.setPlayer(profile.name(), result);}
}