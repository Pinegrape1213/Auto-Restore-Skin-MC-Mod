package net.pinegrape1213.ars.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.client.gui.common.ViewMode;
import net.pinegrape1213.ars.client.gui.dialog.InfoScreen;
import net.pinegrape1213.ars.client.gui.menu.LogMenu;
import net.pinegrape1213.ars.client.gui.menu.SkinMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class) public class PauseScreenMixin {
    @Inject(method = "createPauseMenu", at = @At("TAIL")) private void ars$addButtons(CallbackInfo ci) {
        PauseScreen screen = (PauseScreen) (Object) this;
        int gap = 4, buttonSize = 20, y = 4, rightX = screen.width - 4;
        for (var child : screen.children()) if (child instanceof AbstractWidget widget && widget.getWidth() <= 24
                && widget.getHeight() <= 24 && widget.getY() < 30 && widget.getX() > screen.width / 2)
                    {rightX = widget.getX(); y = widget.getY(); break;}
        int storageX = rightX - gap - buttonSize, infoX = storageX - gap - buttonSize, logX = infoX - gap - buttonSize;
        SpriteIconButton logButton = buildButton("skin_log", "Skin Log", b -> {
            ArsScreen arsScreen = new ArsScreen(Component.literal("Skin Log")) {};
            ClientSkinManager.setViewMode(ViewMode.LOG); arsScreen.setMenu(new LogMenu(arsScreen));
            Minecraft.getInstance().gui.setScreen(arsScreen);});
        SpriteIconButton infoButton = buildButton("info_icon", "Info", b -> {
            Minecraft.getInstance().gui.setScreen(new InfoScreen(screen));});
        SpriteIconButton storageButton = buildButton("skin_storage", "Skin Storage", b -> {
            ArsScreen arsScreen = new ArsScreen(Component.literal("Storage")) {};
            ClientSkinManager.setViewMode(ViewMode.SKINS); arsScreen.setMenu(new SkinMenu(arsScreen));
            Minecraft.getInstance().gui.setScreen(arsScreen);});
        logButton.setX(logX); logButton.setY(y); infoButton.setX(infoX); infoButton.setY(y);
        storageButton.setX(storageX); storageButton.setY(y); ScreenAccessor accessor = (ScreenAccessor) screen;
        accessor.ars$addRenderableWidget(logButton); accessor.ars$addRenderableWidget(infoButton);
        accessor.ars$addRenderableWidget(storageButton);}

    @Unique private static SpriteIconButton buildButton(String icon, String tooltip, Button.OnPress press) {
        Identifier sprite = Identifier.fromNamespaceAndPath("auto-restore-skin", "button_icons/" + icon);
        return SpriteIconButton.builder(Component.literal(tooltip), press, true).size(20, 20)
                .sprite(sprite, 16, 16).withTootip().build();
    }
}