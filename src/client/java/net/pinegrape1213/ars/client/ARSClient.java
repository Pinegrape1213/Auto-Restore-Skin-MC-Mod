package net.pinegrape1213.ars.client;

import com.mojang.authlib.GameProfile;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.client.*;
import net.pinegrape1213.ars.client.command.*;
import net.pinegrape1213.ars.client.gui.dialog.UpdateDialogScreen;
import net.pinegrape1213.ars.client.loader.SkinPreloader;
import net.pinegrape1213.ars.client.loader.WorldSkinUpdater;
import net.pinegrape1213.ars.client.modrinth.*;
import net.pinegrape1213.ars.client.setings.ARSSettings;
import net.pinegrape1213.ars.client.storage.StorageFileCache;
import net.pinegrape1213.ars.client.storage.io.*;
import net.pinegrape1213.ars.client.util.ClientMannequinRequestAccessor;
import net.pinegrape1213.ars.client.util.SkinCacheUtil;
import net.pinegrape1213.ars.client.compat.NbtacIntegration;
import net.pinegrape1213.ars.identity.MannequinIdentity;
import net.pinegrape1213.ars.network.MannequinIdentityPayload;

import java.util.UUID;

import static net.pinegrape1213.ars.ARSMain.LOGGER;
import static net.pinegrape1213.ars.network.InternetChecker.hasInternet;

public class ARSClient implements ClientModInitializer {

    public static volatile boolean hasInternet = false;
    private static final ModUpdateManager MOD_UPDATE_MANAGER = new ModUpdateManager();
    private static String lastDimension; private static UUID accountUuid;
    private static long nextAccountRefresh = 0L;
    private static boolean showOverlayNoInternet = false, updateScreenShown = false;

    public static void notifyConnectionLost(net.minecraft.client.Minecraft client) {
        hasInternet = false; if (!showOverlayNoInternet && client != null) {
            showOverlayNoInternet = true;client.execute(() -> {
                if (client.gui != null) client.gui.hud.setOverlayMessage(
                        Component.literal("No Internet Connection").withStyle(ChatFormatting.RED), false);});}
    }

    public static ModUpdateManager getModUpdateManager() {return MOD_UPDATE_MANAGER;}

    public static UUID getAccountUuid() {return accountUuid;}

    @Override public void onInitializeClient() {
        SkinStorageIO.initialize(); WorldStorageIO.initialize(); AccountStorageIO.initialize(); ARSSettings.load();
        StorageFileCache.initialize(); NbtacIntegration.init(); ArsCommand.register(); WorldSkinUpdater.registerEvents();
        SkinStorageIO.startWorker(); WorldStorageIO.startWorker(); AccountStorageIO.startWorker(); MOD_UPDATE_MANAGER.check();

        PayloadTypeRegistry.clientboundPlay().register(MannequinIdentityPayload.TYPE, MannequinIdentityPayload.CODEC);

        ClientPlayNetworking.registerGlobalReceiver(MannequinIdentityPayload.TYPE,
                (payload, context) -> context.client().execute(() -> {
                    UUID resolvedUuid = MannequinIdentity.isUnresolved(payload.resolveUuid()) ? null : payload.resolveUuid();
                    ClientMannequinIdentity.put(payload.entityId(), payload.profileUuid(), resolvedUuid, payload.provider());
                    if (context.client().level != null) {
                        var entity = context.client().level.getEntity(payload.entityId());
                        if (entity instanceof net.minecraft.client.entity.ClientMannequin mannequin)
                            ((ClientMannequinRequestAccessor) mannequin).ars$resetSkinRequest();}}));

        LOGGER.info("[ARS] Client initialized");

        ClientTickEvents.START_CLIENT_TICK.register(client -> {try {
            ModVersion update = MOD_UPDATE_MANAGER.getAvailableUpdate();
            if (update != null && !updateScreenShown && client.gui.screen() instanceof TitleScreen) {
                updateScreenShown = true;
                client.gui.setScreen(new UpdateDialogScreen(client.gui.screen(), MOD_UPDATE_MANAGER));}
            if (client.getUser() == null) return;
            GameProfile profile = client.getGameProfile();
            if (profile == null || profile.id() == null) return;
            if (!profile.id().equals(accountUuid)) {accountUuid = profile.id(); AccountClient.clientAccount(profile);}
            long now = System.currentTimeMillis();
            if (now >= nextAccountRefresh) {nextAccountRefresh = now + 60_000L; AccountClient.refreshAccount(profile);}
        } catch (Exception e) {e.printStackTrace();}});

        ClientTickEvents.END_CLIENT_TICK.register(client -> {try {
            if (client.level != null && client.getConnection() != null) {
                String currentDimension = client.level.dimension().identifier().toString(); boolean refreshWorldSkins = false;
                if (lastDimension == null) {lastDimension = currentDimension; refreshWorldSkins = true;}
                else if (!lastDimension.equals(currentDimension)) {lastDimension = currentDimension; refreshWorldSkins = true;}
                if (refreshWorldSkins) {
                    ClientSkinManager.clearLog(); if (ClientSkinManager.isServerSkinCache()) ClientSkinCache.clearNonServer();
                    else {ClientSkinCache.clear(); SkinCacheUtil.clearServerCache();}
                    SkinPreloader.clear(); StorageFileCache.reloadWorld(); StorageFileCache.updateWorldTemp();
                    java.util.concurrent.CompletableFuture.runAsync(() -> {
                        boolean online = hasInternet(); hasInternet = online;
                        if (online) {showOverlayNoInternet = false; client.execute(() -> WorldSkinUpdater.refresh(client));}
                        else notifyConnectionLost(client);});}
                SkinPreloader.tick(client);}} catch (Exception e) {e.printStackTrace();}});

        ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> {
                    hasInternet = false; ClientSkinManager.clearLog(); ClientSkinCache.clear();
                    SkinPreloader.clear(); WorldSkinUpdater.cancel(); SkinCacheUtil.clearServerCache();
                    StorageFileCache.resetWorldTemp(); lastDimension = null;});}
}