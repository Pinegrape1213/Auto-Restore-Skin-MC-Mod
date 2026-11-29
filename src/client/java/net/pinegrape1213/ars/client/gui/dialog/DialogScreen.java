package net.pinegrape1213.ars.client.gui.dialog;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class DialogScreen extends Screen {

    protected final Screen parent;

    protected DialogScreen(Screen parent, Component title) {super(title); this.parent = parent;}

    public void drawCentered(GuiGraphicsExtractor graphics, Component text, int centerX, int y, int color) {
        graphics.text(font, text, centerX - font.width(text) / 2, y, color);}

    @Override public void onClose() {minecraft.gui.setScreen(parent);}
}