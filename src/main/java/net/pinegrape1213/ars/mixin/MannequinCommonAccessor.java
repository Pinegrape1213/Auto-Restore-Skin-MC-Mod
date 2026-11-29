package net.pinegrape1213.ars.mixin;

import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mannequin.class) public interface MannequinCommonAccessor {
    @Invoker("setProfile") void ars$setCommonProfile(ResolvableProfile profile);
}