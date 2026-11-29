package net.pinegrape1213.ars.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.layouts.GridLayout$ChildContainer")
public interface GridLayoutChildAccessor {
    @Accessor("row") int ars$getRow();
    @Accessor("column") int ars$getColumn();
    @Accessor("occupiedRows") int ars$getOccupiedRows();
    @Accessor("occupiedColumns") int ars$getOccupiedColumns();
}