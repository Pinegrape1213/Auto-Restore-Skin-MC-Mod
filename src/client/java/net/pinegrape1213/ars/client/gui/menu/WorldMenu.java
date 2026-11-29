package net.pinegrape1213.ars.client.gui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.gui.player.PlayerEntry;
import net.pinegrape1213.ars.client.gui.preview.SkinPreview;
import net.pinegrape1213.ars.client.gui.preview.SkinPreviewRenderer;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.client.gui.dialog.DeleteDialogScreen;
import net.pinegrape1213.ars.client.gui.dialog.ReadOnlyErrorDialogScreen;
import net.pinegrape1213.ars.client.storage.StorageFileCache;
import net.pinegrape1213.ars.client.storage.entry.WorldStorageEntry;
import net.pinegrape1213.ars.client.storage.io.WorldStorageIO;
import net.pinegrape1213.ars.skin.SkinResult;

import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static net.pinegrape1213.ars.client.util.GuiButtonUtil.*;

public class WorldMenu extends AbstractSkinMenu {
    private boolean lastEditMode; public WorldMenu(ArsScreen screen) {super(screen);}

    @Override public String getTitle() {return "World Skin";}

    @Override public void tick() {super.tick();
        if (WorldStorageIO.isReadOnly() && ClientSkinManager.isWorldView()) screen.getMinecraft().gui.setScreen(new ReadOnlyErrorDialogScreen(screen, "World Storage"));
        if (lastEditMode != editMode) {lastEditMode = editMode; reloadPlayers();}}

    @Override public void init() {
        screen.setTitle(Component.literal("World Skin"));
        screen.setTotal(Component.literal("Total Player: " + StorageFileCache.worldSize()));
        createPlayerList(); reloadPlayers(); supportEditMode = true;}

    @Override public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (editMode) {renderEditPreview(graphics, mouseX, mouseY); return;}
        if (selectedEntry == null) {renderEmpty(graphics); return;}
        renderPlayerInfo(graphics, mouseX, mouseY);}

    @Override protected long getRevision() {return StorageFileCache.world().revision;}

    @Override protected SkinResult getSkinResult(String player) {
        WorldStorageEntry entry = StorageFileCache.findWorldPlayer(player);
        if (entry == null) return null;
        UUID uuid; try {uuid = entry.uuid == null || entry.uuid.isBlank() ?
                UUID.nameUUIDFromBytes(("ars:storage:" + entry.verify).getBytes(UTF_8)) : UUID.fromString(entry.uuid);
        } catch (IllegalArgumentException ignored) {
            uuid = UUID.nameUUIDFromBytes(("ars:storage:" + entry.verify).getBytes(UTF_8));}
        return new SkinResult(entry.playerName, uuid, entry.skinUrl, entry.capeUrl, null, entry.status);}

    @Override protected void reloadPlayers() {
        StorageFileCache.worldEntries().forEach(entry -> getOrCreateEntry(entry.playerName, entry.status));
        entries.entrySet().removeIf(e -> StorageFileCache.findWorldPlayer(e.getKey()) == null);
        rebuildList(); screen.setTotal(Component.literal("Total Player: " + StorageFileCache.worldSize()));}

    private void renderEmpty(GuiGraphicsExtractor graphics) {
        Component text = Component.literal("Select a player to view info");
        int x = screen.getInfoX() + (screen.getInfoWidth() - screen.getFont().width(text)) / 2;
        int y = screen.getMargin() + (screen.getInfoHeight() - screen.getFont().lineHeight) / 2;
        graphics.text(screen.getFont(), text, x, y, 0xFFFF5555); updateSelectionButtons();}

    private void renderPlayerInfo(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (selectedEntry == null) return;
        SkinResult result = getSkinResult(selectedEntry.name);
        if (result == null) {selectedEntry = null; return;}
        updateSelectionButtons(); if (editMode) {clearInfoButtons(); renderSelection(graphics); return;}
        renderPreview(graphics, mouseX, mouseY, result); renderInfo(graphics, result);}

    private void renderPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY, SkinResult result) {
        SkinPreviewRenderer.render(graphics, screen.getInfoX(), screen.getMargin(), screen.getInfoX() + screen.getInfoWidth(),
                screen.getMargin() + getModelHeight(), 25, mouseX, mouseY, result, SkinPreview.WORLD);
        graphics.outline(screen.getInfoX(), screen.getMargin(), screen.getInfoWidth(), getModelHeight(), 0xFFFFFFFF);}

    private void renderEditPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        PlayerEntry previewEntry = getPreviewEntry();
        if (previewEntry == null) {renderSelection(graphics); return;}
        SkinResult result = getSkinResult(previewEntry.name);
        if (result == null) {renderSelection(graphics); return;}
        SkinPreviewRenderer.render(graphics, screen.getInfoX(), screen.getMargin(), screen.getInfoX() + screen.getInfoWidth(),
                screen.getMargin() + getModelHeight(), 25, mouseX, mouseY, result, SkinPreview.WORLD);
        graphics.outline(screen.getInfoX(), screen.getMargin(), screen.getInfoWidth(), getModelHeight(), 0xFFFFFFFF);
        renderSelection(graphics);}

    private void renderInfo(GuiGraphicsExtractor graphics, SkinResult result) { int y = getInfoStartY();
        y = drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "Name:");
        y = drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "ID:");
        if (result.hasSkin())
            y = drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "Skin:");
        if (result.hasCape())
            drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "Cape:");}

    private void renderSelection(GuiGraphicsExtractor graphics) {
        Component text = Component.literal("Selected: " + getSelectedCount() + " / " + getEntryCount());
        int y = screen.getMargin() + 10; if (getPreviewEntry() != null) y = screen.getMargin() + getModelHeight() + 10;
        graphics.text(screen.getFont(), text, screen.getInfoX() + 10, y, 0xFFFFFFFF);}

    @Override protected void updateInfoButtons(SkinResult result) {
        clearInfoButtons(); if (result == null || editMode) return;
        int y = getInfoStartY(), deleteWidth = screen.getInfoWidth() - 20 - getGap() - getButtonHeight();
        addCopyButton(screen, screen.getMinecraft(), screen.getFont(), infoButtons, result.name(),
                screen.getInfoX() + 10 + screen.getFont().width("Name: "), y,
                screen.getInfoWidth() - 20 - screen.getFont().width("Name: "),
                getItemHeight(), "Name");
        y += getItemHeight() + getGap(); addCopyButton(
                screen, screen.getMinecraft(), screen.getFont(), infoButtons,
                result.id() == null ? null : result.id().toString(),
                screen.getInfoX() + 10 + screen.getFont().width("ID: "), y,
                screen.getInfoWidth() - 20 - screen.getFont().width("ID: "),
                getItemHeight(), "ID");
        if (result.hasSkin()) {y += getItemHeight() + getGap(); addCopyButton(
                    screen, screen.getMinecraft(), screen.getFont(), infoButtons,
                    result.skinUrl(), screen.getInfoX() + 10 + screen.getFont().width("Skin: "), y,
                    screen.getInfoWidth() - 20 - screen.getFont().width("Skin: "),
                    getItemHeight(), "Skin");}
        if (result.hasCape()) {y += getItemHeight() + getGap(); addCopyButton(
                screen, screen.getMinecraft(), screen.getFont(), infoButtons,
                result.capeUrl(), screen.getInfoX() + 10 + screen.getFont().width("Cape: "), y,
                screen.getInfoWidth() - 20 - screen.getFont().width("Cape: "),
                getItemHeight(), "Cape");}
        y = screen.getMargin() + screen.getInfoHeight() - getButtonHeight() - 10;
        addIconButton(screen, infoButtons, "edit_icon", "Edit", screen.getInfoX() + 10, y,
                getButtonHeight(), getButtonHeight(),
                b -> {editMode = true; clearInfoButtons(); updateSelectionButtons();});
        addInfoButton(screen, infoButtons, "Delete",
                screen.getInfoX() + screen.getInfoWidth() - deleteWidth - 10,
                y, deleteWidth, getButtonHeight(), b -> screen.getMinecraft().gui.setScreen(
                        new DeleteDialogScreen(screen, 1, this::deleteCurrent)));
        for (Button button : infoButtons) {screen.removeArsWidget(button); screen.addArsWidget(button);}}

    @Override protected void deleteCurrent(PlayerEntry entry) {
        WorldStorageEntry storage = StorageFileCache.findWorldPlayer(entry.name);
        if (storage != null) StorageFileCache.removeWorld(storage.verify);}

    @Override protected void deleteSelection() {
        for (PlayerEntry entry : getCheckedEntries()) {
            WorldStorageEntry storage = StorageFileCache.findWorldPlayer(entry.name);
            if (storage != null) StorageFileCache.removeWorld(storage.verify);}
        reloadPlayers();}
}