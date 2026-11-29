package net.pinegrape1213.ars.client.gui.dialog;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.client.gui.common.ViewMode;
import org.jspecify.annotations.NullMarked;

public class ReadOnlyErrorDialogScreen extends DialogScreen {
    private final ArsScreen parent; private final String storageName;

    public ReadOnlyErrorDialogScreen(ArsScreen parent, String name) {
        super(parent, Component.literal("Read Only Error")); this.parent = parent; this.storageName = name;}

    @Override protected void init() {
        int buttonW = (int)(width / 2.5), buttonH = 20, gap = 20, x = width / 2 - buttonW / 2, y = height * 2 / 3;
        addRenderableWidget(Button.builder(Component.literal("Ok"), b -> {
            ClientSkinManager.setViewMode(ViewMode.LOG); minecraft.gui.setScreen(parent);
        }).bounds(x, y, buttonW, buttonH).build());
    }

    @Override @NullMarked
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Component title = Component.literal("Read Only Error");
        Component line1 = Component.literal(this.storageName + " is currently in Read Mode.");
        Component line2 = Component.literal("Changes cannot be saved until Read Mode is disabled.");
        Component line3 = Component.literal("The Log tab is still available.");
        int centerX = width / 2;
        drawCentered(graphics, title, centerX, height / 3, 0xFFFFFFFF);
        drawCentered(graphics, line1, centerX, height / 3 + 25, 0xFFFFFFFF);
        drawCentered(graphics, line2, centerX, height / 3 + 45, 0xFFAAAAAA);
        drawCentered(graphics, line3, centerX, height / 3 + 58, 0xFFAAAAAA);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean shouldCloseOnEsc() {return true;}
    @Override public void onClose() {minecraft.gui.setScreen(parent);}
}
