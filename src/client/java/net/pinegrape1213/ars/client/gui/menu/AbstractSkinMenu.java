package net.pinegrape1213.ars.client.gui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.gui.player.PlayerEntry;
import net.pinegrape1213.ars.client.gui.player.PlayerList;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.client.gui.dialog.DeleteDialogScreen;
import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class AbstractSkinMenu extends ArsMenu {
    protected PlayerList list; protected final Map<String, PlayerEntry> entries = new HashMap<>();
    protected final List<Button> infoButtons = new ArrayList<>(), selectionButtons = new ArrayList<>();
    protected final List<PlayerEntry> selectedOrder = new ArrayList<>();
    protected PlayerEntry selectedEntry, lastSelectedEntry;
    protected long lastVersion = -1; protected String lastSearch = "";
    public boolean editMode = false; protected boolean supportEditMode = false, hideEditPreview = false;

    protected AbstractSkinMenu(ArsScreen screen) {super(screen);}

    @Override public void tick() {
        if (editMode) updateSelectedOrder();
        if (selectedEntry != lastSelectedEntry) {
            lastSelectedEntry = selectedEntry;
            updateInfoButtons(selectedEntry == null ? null : getSkinResult(selectedEntry.name));}
        String search = screen.getSearchText();
        if (!search.equals(lastSearch)) {lastSearch = search; rebuildList();}
        long version = getRevision();
        if (version != lastVersion) {lastVersion = version; reloadPlayers();}}

    protected void createPlayerList() {entries.clear();
        list = new PlayerList(screen.getMinecraft(), screen.getListWidth() - 1, screen.getListHeight() - 21, screen.getMargin(), 18, screen.getSearchBox(), this);
        list.setPosition(screen.getMargin() + 1, screen.getMargin() + 20); screen.addArsWidget(list);}

    protected void rebuildList() {
        if (list == null) return;
        String search = screen.getSearchText().toLowerCase(); list.clearPlayers();
        entries.values().stream().sorted((a, b) -> a.name.compareToIgnoreCase(b.name))
                .filter(entry -> search.isBlank() || entry.name.toLowerCase().contains(search))
                .forEach(list::addPlayer); list.moveClientToTop();
        if (selectedEntry != null && !list.getEntries().contains(selectedEntry)) selectedEntry = null;}

    @Override public void removed() {clearInfoButtons(); clearSelectionButtons(); entries.clear();
        selectedEntry = lastSelectedEntry = null; lastVersion = -1; lastSearch = "";
        if (list != null) {screen.removeArsWidget(list); list = null;}}

    public boolean isEquipped(String name) {
        return false;
    }

    protected abstract long getRevision();

    protected abstract SkinResult getSkinResult(String player);

    protected abstract void reloadPlayers();

    protected int drawInfoItem(GuiGraphicsExtractor graphics, int x, int y, int itemH, int gap, String text) {
        graphics.text(screen.getFont(), Component.literal(text), x, y, 0xFFFFFFFF);return y + itemH + gap;}

    protected PlayerEntry getOrCreateEntry(String name, SkinStatus status) {
        PlayerEntry entry = entries.get(name);
        if (entry == null) {entry = createEntry(name, status); entries.put(name, entry);}
        else entry.setStatus(status);
        return entry;}

    protected PlayerEntry createEntry(String name, SkinStatus status) {
        return new PlayerEntry(list, name, status, this::selectEntry, screen.getFont());}

    public void selectEntry(PlayerEntry entry) {
        if (editMode) {
            if (entry == null) return;
            selectedOrder.remove(entry); selectedOrder.add(entry); return;}
        if (selectedEntry == entry) selectedEntry = null;
        else selectedEntry = entry;}

    protected int getSelectedCount() {
        if (list == null) return 0;
        int count = 0; for (PlayerEntry entry : list.getEntries()) if (entry.isChecked()) count++;
        return count;}

    protected void deleteCurrent() {
        if (selectedEntry == null) return;
        deleteCurrent(selectedEntry); selectedEntry = null; reloadPlayers(); clearInfoButtons();}

    protected abstract void deleteCurrent(PlayerEntry entry);

    protected abstract void updateInfoButtons(SkinResult result);

    protected void clearInfoButtons() {infoButtons.forEach(screen::removeArsWidget); infoButtons.clear();}

    protected int getEntryCount() {
        int count = 0; for (PlayerEntry e : list.getEntries()) if (!e.isHeader()) count++;
        return count;}

    protected List<PlayerEntry> getCheckedEntries() {
        List<PlayerEntry> checked = new ArrayList<>(); if (list == null) return checked;
        for (PlayerEntry entry : list.getEntries()) if (entry.isChecked()) checked.add(entry);
        return checked;}

    protected int getModelHeight() {return screen.getInfoHeight() / 3;}

    protected int getItemHeight() {
        return Math.clamp((screen.getInfoHeight() - getModelHeight()) / 12, 10, 16);}

    protected int getGap() {return getItemHeight() / 2;}

    protected int getButtonHeight() {return getItemHeight() + getItemHeight() / 2;}

    protected int getInfoStartY() {return screen.getMargin() + getModelHeight() + 10;}

    protected void clearSelectionButtons() {
        selectionButtons.forEach(screen::removeArsWidget); selectionButtons.clear();}

    protected void addButton(String text, int x, int y, int width, int height, boolean active, Button.OnPress press) {
        Button button = Button.builder(Component.literal(text), press).bounds(x, y, width, height).build();
        button.active = active; selectionButtons.add(button); screen.removeArsWidget(button); screen.addArsWidget(button);}

    protected void unselectAll() {
        if (list == null) return;
        for (PlayerEntry entry : list.getEntries()) entry.setChecked(false);
        selectedOrder.clear(); selectedEntry = null;}

    protected void deleteSelection() {selectedEntry = null; unselectAll(); reloadPlayers();
        selectedOrder.clear(); hideEditPreview = editMode = false; list.clearChecked();updateSelectionButtons();}

    protected void cancelSelection() {editMode = hideEditPreview = false; selectedEntry = null; selectedOrder.clear();
        if (list != null) list.clearChecked();
        updateSelectionButtons();}

    public void updateSelectionButtons() {
        clearSelectionButtons();
        int w = screen.getInfoWidth() - 20, h = getButtonHeight(),
                x = screen.getInfoX() + (screen.getInfoWidth() - w) / 2,
                y = screen.getMargin() + screen.getInfoHeight() - h - 10;
        if (!supportEditMode) return;
        if (!editMode) {
            if (selectedEntry != null) return;
            addButton("Edit", x, y, w, h, getEntryCount() > 0, b -> openEdit()); return;}
        boolean isSelected = getSelectedCount() > 0; addButton("Cancel", x, y, w, h, true, b -> cancelSelection());
        y -= getGap() + h; addButton("Delete", x, y, w, h, list.getCheckedCount() > 0, b ->
            screen.getMinecraft().gui.setScreen(new DeleteDialogScreen(screen, list.getCheckedCount(), this::deleteSelection)));
        y -= getGap() + h; addButton(isSelected ? "Unselect" : "Select All", x, y, w, h, true, b -> {
            if (isSelected) list.clearChecked(); else list.selectAll();
            updateSelectionButtons();});}

    protected void updateSelectedOrder() {
        if (list == null) {selectedOrder.clear(); return;}
        selectedOrder.removeIf(entry -> {
            if (entry == null) return true;
            if (entry.isHeader()) return false;
            return !entry.isChecked();});}

    protected PlayerEntry getPreviewEntry() {
        if (selectedOrder.isEmpty()) return null;
        PlayerEntry entry = selectedOrder.getLast();
        if (entry == null || entry.isHeader()) return null;
        if (!entry.isChecked()) return null;
        return entry;}

    protected SkinResult getSelectedPreviewSkin() {
        PlayerEntry entry = getPreviewEntry();
        if (entry == null) return null;
        return getSkinResult(entry.name);}

    public void refreshInfoButtons() {
        updateInfoButtons(selectedEntry == null ? null : getSkinResult(selectedEntry.name));}

    protected void openEdit() {editMode = true; clearInfoButtons(); updateSelectionButtons();}
}