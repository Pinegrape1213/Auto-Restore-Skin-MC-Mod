package net.pinegrape1213.ars.client.gui.settings;

import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.modrinth.ModUpdateManager;
import org.jspecify.annotations.NullMarked;

import static java.lang.Math.clamp;

public class SettingsScreen extends Screen {
    private final Screen parent; private final ModUpdateManager updateManager;
    private HeaderAndFooterLayout layout;
    private final Component message = Component.literal("Come back soon");

    public SettingsScreen(Screen parent, ModUpdateManager updateManager) {
        super(Component.literal("Auto Restore Skin Settings")); this.parent = parent; this.updateManager = updateManager;}

    @Override protected void init() {
        layout = new HeaderAndFooterLayout(this, 33);
        layout.addTitleHeader(Component.literal("Auto Restore Skin Settings"), font);
        layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
        layout.visitWidgets(this::addRenderableWidget); repositionElements();}

    @Override protected void repositionElements() {layout.arrangeElements();}

    @Override @NullMarked
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        float scale = clamp(Math.min(width / 320.0F, height / 180.0F), 1.0F, 5.0F);
        int centerX = (int) (width / (2.0F * scale)), centerY = (int) (height / (2.0F * scale) - font.lineHeight / 2.0F);
        ActiveTextCollector.Parameters parameters = graphics.textRenderer().defaultParameters().withScale(scale);
        graphics.textRenderer().accept(TextAlignment.CENTER, centerX, centerY, parameters, message);
    }

    @Override public void onClose() {minecraft.gui.setScreen(parent);}
}