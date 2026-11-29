package net.pinegrape1213.ars.client.gui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;

public abstract class ArsMenu {
    public final ArsScreen screen;
    protected ArsMenu(ArsScreen screen) {this.screen = screen;}
    public abstract String getTitle();
    public void init() {}
    public void tick() {}
    public void removed() {}
    public abstract void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick);
}