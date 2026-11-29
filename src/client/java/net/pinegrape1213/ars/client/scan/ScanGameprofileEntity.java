package net.pinegrape1213.ars.client.scan;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.pinegrape1213.ars.client.client.ClientMannequinIdentity;

import java.nio.charset.StandardCharsets;
import java.util.*;

public final class ScanGameprofileEntity {

    private static final UUID ZERO_UUID = new UUID(0, 0);

    private ScanGameprofileEntity() {}

    public static List<MannequinProfile> getMannequinProfiles() {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null) return List.of();
        List<MannequinProfile> mannequins = new ArrayList<>(); for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ClientMannequin mannequin)) continue;
            GameProfile profile = mannequin.getProfile().partialProfile(); if (profile == null) continue;
            String name = profile.name(); if (name == null || name.isBlank()) continue;
            ClientMannequinIdentity.Identity identity = ClientMannequinIdentity.get(mannequin.getId());
            UUID profileUuid = profile.id(), resolveUuid = identity == null ? null : identity.resolveUuid();
            if (resolveUuid == null || resolveUuid.equals(ZERO_UUID)) resolveUuid = profileUuid;
            if (resolveUuid == null || resolveUuid.equals(ZERO_UUID)) resolveUuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
            mannequins.add(new MannequinProfile(mannequin.getId(), profileUuid, name, resolveUuid,
                    identity == null ? null : identity.provider()));}
        return mannequins;
    }

    public static List<GameProfile> getNpcProfiles() {
        Minecraft mc = Minecraft.getInstance(); if (mc.level == null || mc.getConnection() == null) return List.of();
        Set<UUID> tabUuids = new HashSet<>(); Set<String> tabNames = new HashSet<>();
        Collection<PlayerInfo> infos = mc.getConnection().getOnlinePlayers(); for (PlayerInfo info : infos) {
            if (info == null) continue;
            GameProfile profile = info.getProfile(); if (profile == null) continue;
            if (profile.id() != null) tabUuids.add(profile.id());
            if (profile.name() != null && !profile.name().isBlank()) tabNames.add(normalize(profile.name()));}
        List<GameProfile> npcs = new ArrayList<>(); for (AbstractClientPlayer entity : mc.level.players()) {
            if (entity == null) continue;
            GameProfile profile = entity.getGameProfile(); if (profile == null) continue;
            boolean inTab = profile.id() != null && tabUuids.contains(profile.id());
            if (!inTab && profile.name() != null && !profile.name().isBlank())
                inTab = tabNames.contains(normalize(profile.name()));
            if (!inTab) npcs.add(profile);}
        return npcs;
    }

    private static String normalize(String name) {return name.toLowerCase(Locale.ROOT);}
}
