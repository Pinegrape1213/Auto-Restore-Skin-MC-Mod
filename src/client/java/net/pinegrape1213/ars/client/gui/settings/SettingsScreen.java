package net.pinegrape1213.ars.client.gui.settings;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.setings.ARSSettings;
import net.pinegrape1213.ars.client.modrinth.ModUpdateManager;

public class SettingsScreen extends Screen {
    private final Screen parent;
    private final ModUpdateManager updateManager;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this, 33);

    public SettingsScreen(Screen parent, ModUpdateManager updateManager) {
        super(Component.literal("Auto Restore Skin Settings"));
        this.parent = parent; this.updateManager = updateManager;}

    @Override protected void init() {
        layout.addTitleHeader(Component.literal("Auto Restore Skin Settings"), font);
        LinearLayout content = layout.addToContents(LinearLayout.vertical().spacing(8));
        content.addChild(new StringWidget(Component.literal("Come back soon"), font),
                LayoutSettings::alignHorizontallyCenter);
        content.addChild(Button.builder(Component.literal("Skip update: " + ARSSettings.isSkip()), button -> {
            if (!ARSSettings.isSkip()) updateManager.skipCurrentUpdate();
            else {updateManager.resetSkip(); updateManager.check();}
            clearWidgets(); init();}).width(200).build(), LayoutSettings::alignHorizontallyCenter);
        content.addChild(Button.builder(Component.literal("Show skipped update"),
                button -> {updateManager.resetSkip(); updateManager.check();}).width(200).build(),
                LayoutSettings::alignHorizontallyCenter);
        layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
        layout.visitWidgets(this::addRenderableWidget); repositionElements();
    }

    @Override protected void repositionElements() {layout.arrangeElements();}
    @Override public void onClose() {minecraft.setScreen(parent);}
}