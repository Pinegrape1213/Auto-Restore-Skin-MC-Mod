
package net.pinegrape1213.ars.client.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.EquippedSkinService;
import net.pinegrape1213.ars.skin.SkinResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

@Mixin(PlayerInfo.class) public abstract class PlayerInfoMixin {
    @Shadow private Supplier<PlayerSkin> skinLookup;
    @Shadow public abstract GameProfile getProfile();
    @Unique private boolean ars$loaded;
    @Inject(method = "getSkin", at = @At("HEAD"))
    private void ars$getSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        GameProfile profile = getProfile();
        if (profile == null || profile.id() == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (EquippedSkinService.consumePlayerReload(profile.id())) {
            ars$loaded = false; this.skinLookup = mc.getSkinManager().createLookup(profile, false);}
        SkinResult result = ClientSkinCache.getResult(profile);
        if (result == null || !result.hasSkin()) {ars$loaded = false; return;}
        if (ars$loaded) return;
        this.skinLookup = mc.getSkinManager().createLookup(profile, false); ars$loaded = true;
    }
}
