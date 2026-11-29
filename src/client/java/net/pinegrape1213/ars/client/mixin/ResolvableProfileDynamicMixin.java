package net.pinegrape1213.ars.client.mixin;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.server.players.ProfileResolver;
import net.minecraft.world.item.component.ResolvableProfile;

import net.pinegrape1213.ars.client.ARSClient;
import net.pinegrape1213.ars.client.client.ClientMannequinIdentity;
import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;
import net.pinegrape1213.ars.skin.UniversalSkinProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

import static net.pinegrape1213.ars.ARSMain.LOGGER;

@Mixin(ResolvableProfile.Dynamic.class) public abstract class ResolvableProfileDynamicMixin {
    @Inject(method = "resolveProfile", at = @At("HEAD"), cancellable = true)
    private void ars$resolve(ProfileResolver resolver, CallbackInfoReturnable<CompletableFuture<GameProfile>> cir) {
        GameProfile partial = ((ResolvableProfile) (Object) this).partialProfile();
        if (partial == null || partial.name() == null || partial.name().isBlank()) return;
        if (ClientSkinManager.getStatus(partial.name()) == SkinStatus.SERVER_SKIN) return;
        if (!ARSClient.hasInternet) {
            ClientMannequinIdentity.Identity identity = ClientMannequinIdentity.get(partial.id());
            if (identity == null) return;
            GameProfile profile = new GameProfile(identity.resolveUuid(), partial.name());
            SkinResult result = ClientSkinCache.getResult(profile);
            if (result != null) ClientSkinManager.setPlayer(result.name(), result);
            cir.setReturnValue(CompletableFuture.completedFuture(profile));
            LOGGER.info("[ARS] Offline identity resolve: " + partial.name() + " -> " + identity.resolveUuid() +
                    " (" + identity.provider() + ")"); return;}
        SkinResult result = UniversalSkinProvider.findSkin(partial); if (result == null) return;
        if (result.isNoInternet()) {
            ARSClient.notifyConnectionLost(Minecraft.getInstance());
            ClientMannequinIdentity.Identity identity = ClientMannequinIdentity.get(partial.id());
            if (identity == null) return;
            GameProfile profile = new GameProfile(identity.resolveUuid(), partial.name());
            SkinResult cached = ClientSkinCache.getResult(profile);
            if (cached != null) ClientSkinManager.setPlayer(cached.name(), cached);
            cir.setReturnValue(CompletableFuture.completedFuture(profile)); return;}
        GameProfile profile = new GameProfile(result.id() != null ? result.id() : partial.id(), result.name());
        ClientSkinCache.putResult(profile, result);
        cir.setReturnValue(CompletableFuture.completedFuture(profile));
    }
}