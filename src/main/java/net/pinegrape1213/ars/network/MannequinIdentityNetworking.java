package net.pinegrape1213.ars.network;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.pinegrape1213.ars.identity.MannequinIdentity;

import java.util.HashSet;
import java.util.UUID;

public final class MannequinIdentityNetworking {

    private static final HashSet<String> SYNCED = new HashSet<>();

    private MannequinIdentityNetworking() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(MannequinIdentityPayload.TYPE, MannequinIdentityPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(MannequinIdentityPayload.TYPE, (payload, context) -> {
                    ServerPlayer player = context.player(); Entity entity = player.level().getEntity(payload.entityId());
                    if (!(entity instanceof Mannequin mannequin)) return;
                    if (mannequin.isRemoved()) return;
                    if (mannequin.level() != player.level()) return;
                    if (!mannequin.closerThan(player, 16.0)) return;
                    UUID resolveUuid = payload.resolveUuid(); if (resolveUuid == null) return;
                    String provider = payload.provider(); if (provider == null || provider.isBlank()) return;
                    if (!isValidProvider(provider)) return;
                    MannequinIdentity.save(mannequin, resolveUuid, provider); send(player, mannequin);
                });

        ServerTickEvents.END_SERVER_TICK.register(server -> {

            for (ServerPlayer player : server.getPlayerList().getPlayers())
                for (Entity entity : player.level().getAllEntities()) {
                    if (!(entity instanceof Mannequin mannequin)) continue;
                    if (mannequin.isRemoved()) continue;
                    if (!mannequin.closerThan(player, 32.0)) continue;
                    if (!MannequinIdentity.has(mannequin)) continue;
                    String key = player.getUUID() + ":" + mannequin.getId();
                    if (SYNCED.contains(key)) continue;
                    send(player, mannequin); SYNCED.add(key);}
            SYNCED.removeIf(key -> {
                int separator = key.lastIndexOf(':'); if (separator < 0) return true;
                UUID playerUuid;try {playerUuid = UUID.fromString(key.substring(0, separator));}
                catch (IllegalArgumentException e) {return true;}
                int entityId; try {entityId = Integer.parseInt(key.substring(separator + 1));}
                catch (NumberFormatException e) {return true;}
                ServerPlayer player = server.getPlayerList().getPlayer(playerUuid); if (player == null) return true;
                Entity entity = player.level().getEntity(entityId);
                return !(entity instanceof Mannequin mannequin) || mannequin.isRemoved();
            });
        });
    }

    private static void send(ServerPlayer player, Mannequin mannequin) {
        UUID resolveUuid = MannequinIdentity.getResolveUuid(mannequin);
        String provider = MannequinIdentity.getProvider(mannequin); if (provider == null || provider.isBlank()) return;
        GameProfile profile = mannequin.getProfile().partialProfile(); if (profile == null || profile.id() == null) return;
        UUID syncUuid = (resolveUuid != null) ? resolveUuid : MannequinIdentity.UNRESOLVED_UUID;
        ServerPlayNetworking.send(player, new MannequinIdentityPayload(mannequin.getId(), profile.id(), syncUuid, provider));
    }

    public static String normalizeProvider(String provider) {
        if (provider == null || provider.isBlank()) return "mojang";
        return switch (provider.trim().toLowerCase()) {
            case "ely", "elyby" -> "ely";
            case "tlauncher" -> "tlauncher";
            case "custom" -> "custom";
            default -> "mojang";
        };
    }

    private static boolean isValidProvider(String provider) {
        String norm = normalizeProvider(provider);
        return norm.equals("mojang") || norm.equals("ely") || norm.equals("tlauncher") || norm.equals("custom");
    }
}