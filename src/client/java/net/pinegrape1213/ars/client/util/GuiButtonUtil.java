package net.pinegrape1213.ars.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class GuiButtonUtil {

    private GuiButtonUtil() {}

    public static void addCopyButton(ArsScreen screen, Minecraft minecraft, Font font, List<Button> buttons,
                                     @Nullable String value, int x, int y, int width, int height, String type) {
        boolean hasValue = value != null && !value.isBlank(); String displayText = hasValue ? value : "Unknown";
        int textWidth = font.width(displayText), buttonWidth = Math.clamp(textWidth, 1, width);
        CopyableTextButton button = new CopyableTextButton(minecraft, font, x, y, buttonWidth, height, value, type);
        screen.addArsWidget(button); buttons.add(button);}

    public static void addInfoButton(ArsScreen screen, List<Button> buttons, String text, int x, int y, int width, int height, Button.OnPress press) {
        Button button = Button.builder(Component.literal(text), press).bounds(x, y, width, height).build(); screen.addArsWidget(button); buttons.add(button);}

    public static void addIconButton(ArsScreen screen, List<Button> buttons, String icon, String tooltip, int x, int y, int width, int height, Button.OnPress press) {
        SpriteIconButton button = buildIconButton(icon, tooltip, x, y, width, height, press); screen.addArsWidget(button); buttons.add(button);}

    public static SpriteIconButton buildIconButton(String icon, String tooltip, int x, int y, int width, int height, Button.OnPress press) {
        Identifier sprite = Identifier.fromNamespaceAndPath("auto-restore-skin", "button_icons/" + icon);
        int iconSize = Math.min(width, height) - 4; SpriteIconButton button = SpriteIconButton.builder(Component.literal(tooltip), press, true)
                .size(width, height).sprite(sprite, iconSize, iconSize).withTootip().build(); button.setX(x); button.setY(y); return button;}
}