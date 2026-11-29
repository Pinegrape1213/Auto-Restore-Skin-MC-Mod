package net.pinegrape1213.ars.client.gui.dialog;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import org.jspecify.annotations.NullMarked;

public class DeleteDialogScreen extends DialogScreen {
    private final ArsScreen parent; private final Runnable yesAction; private final int amount;

    public DeleteDialogScreen(ArsScreen parent, int amount, Runnable yesAction) {
        super(parent, Component.literal("Delete"));
        this.parent = parent; this.amount = amount; this.yesAction = yesAction;
    }

    @Override
    protected void init() {
        int buttonW = width / 5, buttonH = 20, gap = 20, x = width / 2 - buttonW - gap / 2, y = height * 2 / 3;

        addRenderableWidget(Button.builder(Component.literal("Yes"), b -> {
            if (yesAction != null) yesAction.run();
            minecraft.gui.setScreen(parent);
        }).bounds(x, y, buttonW, buttonH).build());

        addRenderableWidget(Button.builder(Component.literal("No"), b -> {
            minecraft.gui.setScreen(parent); parent.getCurrentMenu().refreshInfoButtons();
        }).bounds(x + buttonW + gap, y, buttonW, buttonH).build());
    }

    @Override @NullMarked
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {

        Component title = Component.literal(amount == 1 ? "Delete Skin" : "Delete Skins");
        Component line1 = Component.literal(
                amount == 1 ? "Are you sure to delete this skin?" : "Are you sure to delete these " + amount + " skins?");
        Component line2 = Component.literal("It can be recreated if the world uses the skin");
        Component line3 = Component.literal("(if you have an internet connection).");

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