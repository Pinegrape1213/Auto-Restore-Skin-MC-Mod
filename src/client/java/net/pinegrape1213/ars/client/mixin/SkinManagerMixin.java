package net.pinegrape1213.ars.client.mixin;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.resources.SkinManager;
import net.minecraft.world.entity.player.PlayerSkin;

import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.loader.AccountSkinLoader;
import net.pinegrape1213.ars.client.loader.ServerSkinLoader;
import net.pinegrape1213.ars.client.loader.WorldSkinLoader;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Mixin(SkinManager.class) public abstract class SkinManagerMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void ars$get(GameProfile profile, CallbackInfoReturnable<CompletableFuture<Optional<PlayerSkin>>> cir) {
        if (profile == null || profile.id() == null) return;
        CompletableFuture<Optional<PlayerSkin>> accountFuture = AccountSkinLoader.load(profile);
        if (accountFuture != null) {cir.setReturnValue(accountFuture); return;}
        if (ClientSkinManager.isServerSkinCache()) {
            CompletableFuture<Optional<PlayerSkin>> serverFuture = ServerSkinLoader.load(profile);
            if (serverFuture != null) {cir.setReturnValue(serverFuture); return;}
            cir.setReturnValue(CompletableFuture.completedFuture(Optional.empty()));
        } else {
            CompletableFuture<Optional<PlayerSkin>> worldFuture = WorldSkinLoader.load(profile);
            if (worldFuture != null) cir.setReturnValue(worldFuture);
            else cir.setReturnValue(CompletableFuture.completedFuture(Optional.empty()));
        }
    }
}