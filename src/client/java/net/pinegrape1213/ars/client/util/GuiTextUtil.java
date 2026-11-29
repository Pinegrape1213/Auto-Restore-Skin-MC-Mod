package net.pinegrape1213.ars.client.util;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public final class GuiTextUtil {

    private GuiTextUtil() {}

    public static void drawScaledText(
            GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int width, int height) {
        if (text == null) text = "Unknown";
        if (text.length() > 15) text = text.substring(0, 15) + "...";
        float scaleX = width / (float) font.width(text), scaleY = height / (float) font.lineHeight,
                scale = Math.min(scaleX, scaleY); scale = Math.min(scale, 1.0F);
        int scaledWidth = (int) (font.width(text) * scale), scaledHeight = (int) (font.lineHeight * scale);
        float drawX = x + (width - scaledWidth) / 2F, drawY = y + (height - scaledHeight) / 2F;
        graphics.pose().pushMatrix(); graphics.pose().translate(drawX, drawY); graphics.pose().scale(scale, scale);
        graphics.text(font, Component.literal(text), 0, 0, 0xFFFFFFFF); graphics.pose().popMatrix();
    }
}