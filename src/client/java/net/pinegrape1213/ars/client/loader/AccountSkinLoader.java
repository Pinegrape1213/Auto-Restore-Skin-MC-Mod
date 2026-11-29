
package net.pinegrape1213.ars.client.loader;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.PlayerSkin;

import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.skin.SkinDownloader;
import net.pinegrape1213.ars.client.storage.StorageFileCache;
import net.pinegrape1213.ars.client.storage.StorageFileHasher;
import net.pinegrape1213.ars.client.storage.StorageFileImage;
import net.pinegrape1213.ars.client.storage.entry.AccountStorageEntry;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class AccountSkinLoader {
    private AccountSkinLoader() {}

    public static CompletableFuture<Optional<PlayerSkin>> load(GameProfile profile) {
        if (profile == null || profile.id() == null) return null;
        Minecraft mc = Minecraft.getInstance();
        boolean isLocalPlayer = mc.player != null && mc.player.getGameProfile().id().equals(profile.id());
        String accountUuid = isLocalPlayer ? mc.getUser().getProfileId().toString() : profile.id().toString();
        AccountStorageEntry accountEntry = StorageFileCache.findAccountUuid(accountUuid);
        if (accountEntry == null || !StorageFileHasher.accountVerify(accountEntry)) return null;
        boolean hasStorageSkin = StorageFileImage.isSkin(accountEntry.skinStorageImage),
                hasDefaultSkin = StorageFileImage.isSkin(accountEntry.skinImage);
        if (!hasStorageSkin && !hasDefaultSkin) return null;
        if (isLocalPlayer) ClientSkinCache.putAlias(profile.id(), mc.getUser().getProfileId());
        return SkinDownloader.loadAccount(profile, accountEntry);
    }
}
