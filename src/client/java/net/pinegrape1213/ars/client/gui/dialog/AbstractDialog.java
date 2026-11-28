package net.pinegrape1213.ars.client.gui.dialog;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;

public abstract class AbstractDialog {

    protected final ArsScreen screen; protected boolean visible;

    protected AbstractDialog(ArsScreen screen) {this.screen = screen;}

    public boolean isVisible() {return visible;}

    public void hide() {visible = false;}

    public abstract void render(GuiGraphicsExtractor graphics);
}