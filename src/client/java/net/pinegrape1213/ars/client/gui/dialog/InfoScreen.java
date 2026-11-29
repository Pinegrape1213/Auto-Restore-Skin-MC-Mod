package net.pinegrape1213.ars.client.gui.dialog;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NullMarked;

public class InfoScreen extends DialogScreen {

    public InfoScreen(Screen parent) {super(parent, Component.literal("Auto Restore Skin"));}

    @Override protected void init() {
        int buttonW = (int)(width / 2.5), buttonH = 20, x = width / 2 - buttonW / 2, y = height - 10 - buttonH;

        addRenderableWidget(Button.builder(Component.literal("Ok"), b -> minecraft.gui.setScreen(parent))
                .bounds(x, y, buttonW, buttonH).build());
    }

    @Override @NullMarked
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Component title = Component.literal("Auto Restore Skin");
        Component line1 = Component.literal("Auto Restore Skin restores and manages player skins.");
        Component line2 = Component.literal("Skin information may come from different online sources.");
        Component line3 = Component.literal("Displayed skin names or labels may not always be accurate.");
        Component line4 = Component.literal("A skin may also be unavailable or change over time.");
        Component line5 = Component.literal("ARS stores some information locally for offline use.");
        Component line6 = Component.literal("Custom skins can be managed through Skin Storage.");
        Component line7 = Component.literal("Skin Log shows the sources detected by ARS.");
        int centerX = width / 2, y = 10;
        drawCentered(graphics, title, centerX, y, 0xFFFFFFFF);
        drawCentered(graphics, line1, centerX, y + 25, 0xFFFFFFFF);
        drawCentered(graphics, line2, centerX, y + 42, 0xFFFFFFFF);
        drawCentered(graphics, line3, centerX, y + 59, 0xFFFFFFFF);
        drawCentered(graphics, line4, centerX, y + 76, 0xFFFFFFFF);
        drawCentered(graphics, line5, centerX, y + 93, 0xFFFFFFFF);
        drawCentered(graphics, line6, centerX, y + 110, 0xFFFFFFFF);
        drawCentered(graphics, line7, centerX, y + 127, 0xFFFFFFFF);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean shouldCloseOnEsc() {return true;}
}