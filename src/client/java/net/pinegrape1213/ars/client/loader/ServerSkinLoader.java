package net.pinegrape1213.ars.client.loader;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.player.PlayerSkin;
import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.skin.SkinDownloader;
import net.pinegrape1213.ars.skin.SkinResult;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class ServerSkinLoader {
    private ServerSkinLoader() {}

    public static CompletableFuture<Optional<PlayerSkin>> load(GameProfile profile) {
        if (profile == null || profile.id() == null) return null;
        if (ClientSkinManager.isServerSkinCache()) {
            SkinResult result = ClientSkinCache.getResult(profile);
            if (result != null && result.skinUrl() != null && !result.skinUrl().isBlank())
                return SkinDownloader.loadServer(profile, result);}
        return null;
    }
}