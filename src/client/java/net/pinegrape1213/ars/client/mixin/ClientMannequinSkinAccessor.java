package net.pinegrape1213.ars.client.mixin;

import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientMannequin.class) public interface ClientMannequinSkinAccessor {
    @Accessor("skinRenderCache") PlayerSkinRenderCache ars$getSkinRenderCache();
}