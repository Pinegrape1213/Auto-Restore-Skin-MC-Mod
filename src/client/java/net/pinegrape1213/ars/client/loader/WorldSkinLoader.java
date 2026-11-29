package net.pinegrape1213.ars.client.loader;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.PlayerSkin;
import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.skin.SkinDownloader;
import net.pinegrape1213.ars.skin.SkinResult;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class WorldSkinLoader {
    private WorldSkinLoader() {}

    public static CompletableFuture<Optional<PlayerSkin>> load(GameProfile profile) {
        if (profile == null || profile.id() == null) return CompletableFuture.completedFuture(Optional.empty());
        SkinResult result = null;
        if (profile.name() != null && !profile.name().isBlank()) result = ClientSkinManager.get(profile.name());
        if (result == null) result = ClientSkinCache.getResult(profile);
        if (result != null && result.hasSkin()) return SkinDownloader.loadWorld(profile, result);
        return CompletableFuture.completedFuture(Optional.empty());
    }
}