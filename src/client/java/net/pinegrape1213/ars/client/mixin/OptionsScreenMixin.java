package net.pinegrape1213.ars.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.ARSClient;
import net.pinegrape1213.ars.client.gui.settings.SettingsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(OptionsScreen.class) public class OptionsScreenMixin {
    @ModifyArg(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addToContents(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;"
    ), index = 0) private LayoutElement ars$addSettingsButton(LayoutElement element) {
        if (!(element instanceof GridLayout grid)) return element;
        Screen parent = (Screen) (Object) this; Button arsButton = Button.builder(Component.literal("ARS"), button ->
                Minecraft.getInstance().setScreen(new SettingsScreen(parent, ARSClient.getModUpdateManager()))).build();
        grid.addChild(arsButton, 5, 0); return grid;
    }
}
