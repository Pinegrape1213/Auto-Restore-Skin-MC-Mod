package net.pinegrape1213.ars.client.mixin;

import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientMannequin.class) public interface ClientMannequinAccessor {
    @Invoker("updateSkin") void ars$updateSkin();
    @Invoker("setSkin") void ars$setSkin(PlayerSkin skin);
}
