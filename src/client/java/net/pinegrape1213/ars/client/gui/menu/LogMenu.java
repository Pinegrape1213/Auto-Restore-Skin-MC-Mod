package net.pinegrape1213.ars.client.gui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.gui.player.PlayerEntry;
import net.pinegrape1213.ars.client.gui.preview.SkinPreview;
import net.pinegrape1213.ars.client.gui.preview.SkinPreviewRenderer;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.skin.SkinResult;

import java.util.Map;

import static net.pinegrape1213.ars.client.util.GuiButtonUtil.addCopyButton;

public class LogMenu extends AbstractSkinMenu {
    public LogMenu(ArsScreen screen) {super(screen);}

    @Override public String getTitle() {return "Skin Log";}

    @Override public void init() {
        screen.setTitle(Component.literal("Skin Log"));
        screen.setTotal(Component.literal("Total Player: " + ClientSkinManager.getAll().size()));
        createPlayerList(); reloadPlayers(); editMode = false; supportEditMode = false;}

    @Override public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.text(screen.getFont(), Component.literal("Player Info"), screen.getInfoX() + 10, screen.getMargin() + 10, 0xFFFF55);

        if (selectedEntry == null) {
            Component text = Component.literal("Select a player to view info");
            int x = screen.getInfoX() + (screen.getInfoWidth() - screen.getFont().width(text)) / 2;
            int y = screen.getMargin() + (screen.getInfoHeight() - screen.getFont().lineHeight) / 2;
            graphics.text(screen.getFont(), text, x, y, 0xFFFF5555); return;}

        SkinResult result = ClientSkinManager.get(selectedEntry.name);
        if (result == null) return;
        SkinPreviewRenderer.render(graphics, screen.getInfoX(), screen.getMargin(), screen.getInfoX() + screen.getInfoWidth(),
                screen.getMargin() + getModelHeight(), 25, mouseX, mouseY, result, SkinPreview.LOG);
        graphics.outline(screen.getInfoX(), screen.getMargin(), screen.getInfoWidth(), getModelHeight(), 0xFFFFFFFF);
        int y = getInfoStartY();
        y = drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "Name:");
        y = drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "ID:");
        if (result.hasSkin())
            y = drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "Skin:");
        if (result.hasCape())
            drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "Cape:");}

    @Override protected long getRevision() {return ClientSkinManager.getVersion();}

    @Override protected SkinResult getSkinResult(String player) {return ClientSkinManager.get(player);}

    @Override protected void reloadPlayers() {
        Map<String, SkinResult> players = Map.copyOf(ClientSkinManager.getAll());
        players.forEach((name, result) -> getOrCreateEntry(name, result.status()));
        entries.entrySet().removeIf(e -> !players.containsKey(e.getKey()));
        rebuildList(); screen.setTotal(Component.literal("Total Player: " + players.size()));}

    @Override protected void updateInfoButtons(SkinResult result) {
        clearInfoButtons(); if (result == null) return;
        int y = getInfoStartY(); addCopyButton(screen, screen.getMinecraft(), screen.getFont(), infoButtons,
                result.name(), screen.getInfoX() + 10 + screen.getFont().width("Name: "), y,
                screen.getInfoWidth() - 20 - screen.getFont().width("Name: "), getItemHeight(), "Name");
        y += getItemHeight() + getGap(); addCopyButton(screen, screen.getMinecraft(), screen.getFont(),
                infoButtons, result.id() == null ? null : result.id().toString(),
                screen.getInfoX() + 10 + screen.getFont().width("ID: "), y,
                screen.getInfoWidth() - 20 - screen.getFont().width("ID: "), getItemHeight(), "ID");
        if (result.hasSkin()) {y += getItemHeight() + getGap();
            addCopyButton(screen, screen.getMinecraft(), screen.getFont(), infoButtons, result.skinUrl(),
                    screen.getInfoX() + 10 + screen.getFont().width("Skin: "), y,
                    screen.getInfoWidth() - 20 - screen.getFont().width("Skin: "), getItemHeight(), "Skin");}
        if (result.hasCape()) {y += getItemHeight() + getGap();
            addCopyButton(screen, screen.getMinecraft(), screen.getFont(), infoButtons, result.capeUrl(),
                    screen.getInfoX() + 10 + screen.getFont().width("Cape: "), y,
                    screen.getInfoWidth() - 20 - screen.getFont().width("Cape: "), getItemHeight(), "Cape");}
        for (Button button : infoButtons) {screen.removeArsWidget(button); screen.addArsWidget(button);}}

    @Override protected void deleteSelection() {}
    @Override protected void deleteCurrent(PlayerEntry entry) {}
}