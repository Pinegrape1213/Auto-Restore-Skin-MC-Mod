package net.pinegrape1213.ars.client.gui.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.pinegrape1213.ars.client.gui.menu.AbstractSkinMenu;
import org.jspecify.annotations.NullMarked;

import java.util.List;

public class PlayerList extends ObjectSelectionList<PlayerEntry> {
    private final EditBox searchBox; private final int itemHeight; private final AbstractSkinMenu menu;

    public PlayerList(Minecraft minecraft, int width, int height, int y, int itemHeight, EditBox searchBox, AbstractSkinMenu menu) {
        super(minecraft, width, height, y, itemHeight); this.searchBox = searchBox; this.itemHeight = itemHeight; this.menu = menu;}

    public boolean isEditMode() {return menu.editMode;}

    public AbstractSkinMenu getMenu() {return menu;}

    public int getCheckedCount() {
        int count = 0; for (PlayerEntry entry : children()) if (!entry.isHeader() && entry.isChecked()) count++;
        return count;}

    public void addHeader(String title, int color) {
        PlayerEntry header = new PlayerEntry(this, title, color, menu::selectEntry, menu.screen.getFont());
        header.setGroup(title); addPlayer(header);}

    public void clearChecked() {
        for (PlayerEntry entry : children()) if(!entry.isHeader()) entry.setChecked(false);
        menu.updateSelectionButtons();}
    public void selectAll() {
        for (PlayerEntry entry : children()) if(!entry.isHeader()) entry.setChecked(true);
        menu.updateSelectionButtons();}

    public int getItemHeight() {return itemHeight;}

    public List<PlayerEntry> getEntries() {return children();}
    public PlayerEntry getEntryByName(String name) {
        if (name == null) return null;
        for (PlayerEntry e : children()) if (!e.isHeader() && name.equals(e.name)) return e;
        return null;}

    public boolean hasEntryByName(String name) {
        if (name==null) return false;
        for (PlayerEntry e : children()) if (!e.isHeader() && name.equals(e.name)) return true;
        return false;}

    public void clearPlayers() {super.clearEntries();}
    public void addPlayer(PlayerEntry entry) {
        if (entry == null) return;
        super.addEntry(entry);}

    public void moveClientToTop() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getGameProfile() == null) return;
        String clientName = minecraft.getGameProfile().name();
        List<PlayerEntry> all = new java.util.ArrayList<>(children()); PlayerEntry clientEntry = null;
        for (PlayerEntry entry : all) if (!entry.isHeader() && clientName.equals(entry.name)) {clientEntry = entry; break;}
        if (clientEntry == null) return;
        all.remove(clientEntry); clearPlayers(); addPlayer(clientEntry); for (PlayerEntry entry : all) addPlayer(entry);
    }

    @Override @NullMarked protected void extractListSeparators(GuiGraphicsExtractor graphics) {}

    @Override protected void extractListBackground(GuiGraphicsExtractor graphics) {
        graphics.fill(getX(), getY(), getRight(), getBottom(), 0xAA000000);
        if (searchBox != null) graphics.outline(searchBox.getX(), searchBox.getY(), searchBox.getWidth(), searchBox.getHeight(), 0xFFFFFFFF);
    }

    @Override public int getRowWidth() {return getWidth() - 20;}
    @Override protected int scrollBarX() {return getRight() - 6;}

    public void toggleGroup(String group) {
        if (group == null) return;
        boolean allChecked = true;
        for (PlayerEntry e : children()) if (!e.isHeader() && group.equals(e.getGroup()) && !e.isChecked()) {
            allChecked = false; break;}
        for (PlayerEntry e : children()) if (!e.isHeader() && group.equals(e.getGroup())) e.setChecked(!allChecked);
        menu.updateSelectionButtons();}

    public void toggleEntry(PlayerEntry entry) {
        entry.setChecked(!entry.isChecked()); menu.updateSelectionButtons();}

    public boolean isGroupChecked(String group) {
        if (group == null) return false;
        for (PlayerEntry e : children()) if (!e.isHeader() && group.equals(e.getGroup()) && !e.isChecked()) return false;
        return true;}
}