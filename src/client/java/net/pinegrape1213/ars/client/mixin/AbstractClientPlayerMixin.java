package net.pinegrape1213.ars.client.mixin;

import com.mojang.authlib.GameProfile;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

import net.pinegrape1213.ars.client.client.ClientSkinCache;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Locale;

@Mixin(AbstractClientPlayer.class) public abstract class AbstractClientPlayerMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void ars$getNpcSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this; GameProfile profile = self.getGameProfile();
        if (profile == null || profile.id() == null) return;
        Minecraft mc = Minecraft.getInstance(); if (mc.getConnection() == null) return;
        if (isInPlayerInfo(mc, profile)) return;
        PlayerSkin skin = ClientSkinCache.getSkin(profile); if (skin != null) {cir.setReturnValue(skin); return;}
        try {mc.getSkinManager().get(profile);} catch (Exception ignored) {}
        skin = ClientSkinCache.getSkin(profile); if (skin != null) cir.setReturnValue(skin);}

    @Unique private static boolean isInPlayerInfo(Minecraft mc, GameProfile profile) {
        String name = profile.name(); for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            GameProfile infoProfile = info.getProfile();
            if (infoProfile == null) continue;
            if (infoProfile.id() != null && infoProfile.id().equals(profile.id())) return true;
            if (name != null && infoProfile.name() != null && name.equalsIgnoreCase(infoProfile.name())) return true;}
        return false;
    }
}