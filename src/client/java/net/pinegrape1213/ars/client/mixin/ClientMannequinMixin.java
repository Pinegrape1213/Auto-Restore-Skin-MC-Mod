package net.pinegrape1213.ars.client.mixin;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.pinegrape1213.ars.client.ARSClient;
import net.pinegrape1213.ars.client.client.*;
import net.pinegrape1213.ars.client.skin.SkinDownloader;
import net.pinegrape1213.ars.client.util.ClientMannequinRequestAccessor;
import net.pinegrape1213.ars.identity.MannequinIdentity;
import net.pinegrape1213.ars.network.MannequinIdentityPayload;
import net.pinegrape1213.ars.skin.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Mixin(ClientMannequin.class) public abstract class ClientMannequinMixin implements ClientMannequinRequestAccessor {
    @Unique private boolean ars$requestedSkin;
    @Unique private int ars$retryCooldown;
    @Override public void ars$resetSkinRequest() {this.ars$requestedSkin = false; this.ars$retryCooldown = 0;}
    @Inject(method = "tick", at = @At("HEAD")) private void ars$tick(CallbackInfo ci) {
        if (ars$requestedSkin) return;
        if (ars$retryCooldown > 0) {ars$retryCooldown--; return;}

        ClientMannequin mannequin = (ClientMannequin) (Object) this; ResolvableProfile profile = mannequin.getProfile();
        GameProfile partial = profile.partialProfile();
        if (partial == null || partial.name() == null || partial.name().isBlank()) return;
        ClientMannequinIdentity.Identity identity = ClientMannequinIdentity.get(mannequin.getId());
        boolean online = ARSClient.hasInternet; if (online && identity == null) return;
        boolean unresolved = (identity != null && MannequinIdentity.isUnresolved(identity.resolveUuid()));
        GameProfile requestProfile = new GameProfile(partial.id(), partial.name());
        UUID targetUuid = (identity != null && !unresolved) ? identity.resolveUuid() : partial.id();
        GameProfile resolvedProfile = new GameProfile(targetUuid, partial.name()); ars$requestedSkin = true;
        CompletableFuture.runAsync(() -> {
            SkinResult result = ClientSkinCache.getResult(resolvedProfile);
            if (result == null || !result.hasSkin()) result = ClientSkinCache.getResult(requestProfile);
            if ((result == null || !result.hasSkin()) && ARSClient.hasInternet) {
                String provider = (identity != null) ? identity.provider() : null;
                result = UniversalSkinProvider.findSkinByProvider(requestProfile, provider);
                if (result != null && result.isNoInternet())
                    ARSClient.notifyConnectionLost(Minecraft.getInstance());}
            UUID finalUuid = (result != null && result.id() != null) ? result.id() : targetUuid;
            GameProfile finalProfile = new GameProfile(finalUuid, partial.name());
            if (result != null && result.hasSkin()) {
                ClientSkinCache.putResult(finalProfile, result);
                ClientSkinManager.setPlayer(result.name(), result);}
            Optional<PlayerSkin> loadedSkin = SkinDownloader.loadWorld(finalProfile, result).join();
            SkinResult resolvedResult = ClientSkinCache.getResult(finalProfile);
            if (resolvedResult == null) resolvedResult = ClientSkinCache.getResult(requestProfile);
            if (loadedSkin.isEmpty() && (resolvedResult == null || !resolvedResult.hasSkin())) {
                Minecraft.getInstance().execute(() -> {
                    ars$requestedSkin = false; ars$retryCooldown = ARSClient.hasInternet ? 60 : 10;});
                return;}
            final SkinResult finalResult = resolvedResult; final PlayerSkin directSkin = loadedSkin.orElse(null);
            Minecraft.getInstance().execute(() -> {
                ClientMannequin self = (ClientMannequin) (Object) this;
                if (unresolved && finalResult != null && finalResult.id() != null
                        && !MannequinIdentity.isUnresolved(finalResult.id())) {
                    String resolvedProvider = switch (finalResult.status()) {
                        case ELY_SKIN -> "ely";
                        case TLAUNCHER_SKIN -> "tlauncher";
                        case MINECRAFT_SKIN -> "mojang";
                        case CUSTOM_URL_SKIN -> "custom";
                        default -> (identity != null ? identity.provider() : "mojang");
                    };
                    ClientMannequinIdentity.put(self.getId(), requestProfile.id(), finalResult.id(), resolvedProvider);
                    if (ClientPlayNetworking.canSend(MannequinIdentityPayload.TYPE)) {
                        MannequinIdentity.save(self, finalResult.id(), resolvedProvider);
                        ClientPlayNetworking.send(new MannequinIdentityPayload(
                                self.getId(), requestProfile.id(), finalResult.id(), resolvedProvider));
                    }
                }

                ((MannequinAccessor) self).ars$setProfile(ResolvableProfile.createResolved(finalProfile));
                Minecraft.getInstance().getSkinManager().get(finalProfile);
                PlayerSkinRenderCache cache = ((ClientMannequinSkinAccessor) self).ars$getSkinRenderCache();
                ResolvableProfile currentProfile = self.getProfile();
                ((PlayerSkinRenderCacheAccessor) cache).ars$getRenderInfoCache().invalidate(currentProfile);
                ((PlayerSkinRenderCacheAccessor) cache).ars$getDefaultSkinCache().invalidate(currentProfile);
                PlayerSkin skin = directSkin;
                if (skin == null && finalResult != null && finalResult.id() != null) skin = ClientSkinCache.getSkin(finalResult.id());
                if (skin == null) skin = ClientSkinCache.getSkin(finalProfile);
                if (skin == null) skin = ClientSkinCache.getSkin(requestProfile);
                if (skin != null) ((ClientMannequinAccessor) self).ars$setSkin(skin);
                ((ClientMannequinAccessor) self).ars$updateSkin();
            });
        });
    }
}