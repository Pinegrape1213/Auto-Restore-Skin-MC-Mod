package net.pinegrape1213.ars.client.gui.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.client.EquippedSkinService;
import net.pinegrape1213.ars.client.gui.player.PlayerEntry;
import net.pinegrape1213.ars.client.gui.preview.SkinPreview;
import net.pinegrape1213.ars.client.gui.preview.SkinPreviewRenderer;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.client.gui.dialog.*;
import net.pinegrape1213.ars.client.storage.*;
import net.pinegrape1213.ars.client.storage.entry.*;
import net.pinegrape1213.ars.client.storage.io.*;
import net.pinegrape1213.ars.skin.SkinResult;

import static net.pinegrape1213.ars.client.util.GuiButtonUtil.*;

public class SkinMenu extends AbstractSkinMenu {
    private boolean lastEditMode = false, lastAccountReadOnly, accountReadOnly;
    private PlayerEntry equippedEntry; private Button addSkinButton;

    public SkinMenu(ArsScreen screen) {super(screen);}

    @Override public String getTitle() {return "Storage";}

    @Override public void tick() {
        super.tick(); accountReadOnly = AccountStorageIO.isReadOnly();
        if (lastAccountReadOnly && !accountReadOnly) {StorageFileCache.account(StorageFileCache.accountTemp()); StorageFileCache.saveAccount();}
        lastAccountReadOnly = accountReadOnly;
        if (SkinStorageIO.isReadOnly() && ClientSkinManager.isStorageView()) {
            screen.getMinecraft().gui.setScreen(new ReadOnlyErrorDialogScreen(screen, "Storage Skin")); return;}
        if (lastEditMode != editMode) {
            lastEditMode = editMode;
            if (editMode && selectedEntry != null && "Default".equals(selectedEntry.name)) selectedEntry = null;
            reloadPlayers();}}

    @Override public void init() {
        screen.setTitle(Component.literal("Skin Storage"));
        screen.setTotal(Component.literal("Total Skin: " + StorageFileCache.storageSize()));
        createPlayerList(); reloadPlayers(); supportEditMode = true; initAddSkinButton();
        lastAccountReadOnly = AccountStorageIO.isReadOnly();}

    @Override public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (editMode) {renderEditPreview(graphics, mouseX, mouseY); return;}
        if (selectedEntry == null) {renderEmpty(graphics); return;}
        renderPlayerInfo(graphics, mouseX, mouseY);}

    @Override protected long getRevision() {return StorageFileCache.storage().revision;}

    @Override protected SkinResult getSkinResult(String player) {
        if ("Default".equals(player)) {
            AccountStorageEntry account = StorageFileCache.findAccountUuid(Minecraft.getInstance().getUser().getProfileId().toString());
            if (account == null) return null;
            return new SkinResult(account.playerName, Minecraft.getInstance().getUser().getProfileId(), account.skinUrl, account.capeUrl, null, account.status);}
        SkinStorageEntry entry = StorageFileCache.findStoragePlayer(player);
        if (entry == null) return null;
        return new SkinResult(entry.skinName, null, entry.skinUrl, null, null, entry.status);}

    @Override protected void reloadPlayers() {
        list.clearPlayers(); equippedEntry = null;

        AccountStorageEntry playerMainEntry = StorageFileCache.findAccountUuid(
                Minecraft.getInstance().getUser().getProfileId().toString());

        if (!editMode && playerMainEntry != null) {
            PlayerEntry defaultP = getOrCreateEntry("Default", playerMainEntry.status); defaultP.setGroup(null);
            list.addPlayer(defaultP); if ("Default".equals(playerMainEntry.skinName)) equippedEntry = defaultP;}

        boolean hasFavourite = false, hasOther = false;
        for (SkinStorageEntry entry : StorageFileCache.storageEntries())
            if (entry.favorite) hasFavourite = true; else hasOther = true;

        if (hasFavourite) {list.addHeader("Favourite", 0xff2ae873);
            for (SkinStorageEntry entry : StorageFileCache.storageEntries()) {
                if (!entry.favorite) continue;
                PlayerEntry player = getOrCreateEntry(entry.skinName, entry.status);
                player.setGroup("Favourite"); list.addPlayer(player);}}

        if (hasOther) {list.addHeader("Other", 0xfffafa05);
            for (SkinStorageEntry entry : StorageFileCache.storageEntries()) {
                if (entry.favorite) continue;
                PlayerEntry player = getOrCreateEntry(entry.skinName, entry.status);
                player.setGroup("Other"); list.addPlayer(player);}}

        if (!editMode && playerMainEntry != null && !"Default".equals(playerMainEntry.skinName)) {
            equippedEntry = list.getEntryByName(playerMainEntry.skinName); if (equippedEntry == null) {
                equippedEntry = getOrCreateEntry(playerMainEntry.skinName, playerMainEntry.skinStatus);
                list.addPlayer(equippedEntry);}}

        screen.setTotal(Component.literal("Total Skin: " + StorageFileCache.storageSize()));

        if (!editMode && playerMainEntry != null && !"Default".equals(playerMainEntry.skinName) && equippedEntry == null) {
            playerMainEntry.skinName = "Default";
            playerMainEntry.skinStorageUrl = playerMainEntry.skinUrl;
            playerMainEntry.skinStorageImage = playerMainEntry.skinImage;
            playerMainEntry.skinStatus = playerMainEntry.status;
            StorageFileCache.replaceAccount(playerMainEntry.verify, playerMainEntry);
        }
    }

    @Override public boolean isEquipped(String name) {
        return equippedEntry != null && name.equals(equippedEntry.name);}

    private void renderEmpty(GuiGraphicsExtractor graphics) {
        Component text = Component.literal("Select a skin to view info");
        int x = screen.getInfoX() + (screen.getInfoWidth() - screen.getFont().width(text)) / 2,
                y = screen.getMargin() + (screen.getInfoHeight() - screen.getFont().lineHeight) / 2;
        graphics.text(screen.getFont(), text, x, y, 0xFFFF5555); updateSelectionButtons();}

    private void renderPlayerInfo(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (selectedEntry == null) return;
        SkinResult result = getSkinResult(selectedEntry.name);
        if (result == null) {selectedEntry = null; return;}
        updateSelectionButtons(); if (editMode) {clearInfoButtons(); renderSelection(graphics); return;}
        renderPreview(graphics, mouseX, mouseY, result, "Default".equals(selectedEntry.name)); renderInfo(graphics);}

    private void renderPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY, SkinResult result, boolean isDefault) {
        SkinPreviewRenderer.render(graphics, screen.getInfoX(), screen.getMargin(), screen.getInfoX() + screen.getInfoWidth(),
                screen.getMargin() + getModelHeight(), 25, mouseX, mouseY, result, isDefault ? SkinPreview.ACCOUNT_NO_CAPE : SkinPreview.SKINS);
        graphics.outline(screen.getInfoX(), screen.getMargin(), screen.getInfoWidth(), getModelHeight(), 0xFFFFFFFF);}

    private void renderEditPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        PlayerEntry previewEntry = getPreviewEntry();
        if (previewEntry == null) {renderSelection(graphics); return;}
        SkinResult result = getSkinResult(previewEntry.name);
        if (result == null) {renderSelection(graphics); return;}
        SkinPreviewRenderer.render(graphics, screen.getInfoX(), screen.getMargin(), screen.getInfoX() + screen.getInfoWidth(),
                screen.getMargin() + getModelHeight(), 25, mouseX, mouseY, result, "Default".equals(previewEntry.name) ? SkinPreview.ACCOUNT_NO_CAPE : SkinPreview.SKINS);
        graphics.outline(screen.getInfoX(), screen.getMargin(), screen.getInfoWidth(), getModelHeight(), 0xFFFFFFFF);
        renderSelection(graphics);}

    private void renderInfo(GuiGraphicsExtractor graphics) { int y = getInfoStartY();
        y = drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "Name:");
        drawInfoItem(graphics, screen.getInfoX() + 10, y, getItemHeight(), getGap(), "URL:");}

    private void renderSelection(GuiGraphicsExtractor graphics) {
        Component text = Component.literal("Selected: " + getSelectedCount() + " / " + getEntryCount());
        int y = screen.getMargin() + 10; if (getPreviewEntry() != null) y = screen.getMargin() + getModelHeight() + 10;
        graphics.text(screen.getFont(), text, screen.getInfoX() + 10, y, 0xFFFFFFFF);}

    private void equipSkin(String name) {
        if (EquippedSkinService.equipSkin(name, accountReadOnly)) reloadPlayers();
    }

    private void initAddSkinButton() {
        int buttonW = screen.width / 5, x = screen.getMargin() / 4, y = screen.height - x - 20;
        addSkinButton = Button.builder(Component.literal("Add Skin"),
                b -> screen.getMinecraft().gui.setScreen(new EditSkinDialogScreen(screen))
        ).bounds(x, y, buttonW, 20).build(); screen.addArsWidget(addSkinButton);}

    @Override protected void updateInfoButtons(SkinResult result) {
        clearInfoButtons(); if (result == null || editMode) return;
        boolean isDefault = selectedEntry != null && "Default".equals(selectedEntry.name);
        int infoX = screen.getInfoX(), infoWidth = screen.getInfoWidth(), padding = 10, y = getInfoStartY(),
            actionY = y + (getItemHeight() + getGap()) * 2,
            changeX = infoX + infoWidth - padding - getButtonHeight(),
            bottomY = screen.getMargin() + screen.getInfoHeight() - getButtonHeight() - 10,
            deleteWidth = infoWidth - padding * 2 - getGap() - getButtonHeight();
        addCopyButton(screen, screen.getMinecraft(), screen.getFont(), infoButtons, result.name(),
                infoX + padding + screen.getFont().width("Name: "), y,
                infoWidth - padding * 2 - screen.getFont().width("Name: "),
                getItemHeight(), "Name");
        y += getItemHeight() + getGap(); addCopyButton(screen, screen.getMinecraft(), screen.getFont(),
                infoButtons, result.skinUrl(), infoX + padding + screen.getFont().width("URL: "), y,
                infoWidth - padding * 2 - screen.getFont().width("URL: "), getItemHeight(), "URL");
        Button equipButton; if (isDefault) {equipButton = buildIconButton("equip_icon", "Equip",
                    infoX + infoWidth - padding - getButtonHeight(), actionY, getButtonHeight(), getButtonHeight(),
                    b -> {b.active = false; equipSkin(selectedEntry.name);});
            addInfoButton(screen, infoButtons, "Edit", infoX + padding, bottomY, infoWidth - padding * 2,
                    getButtonHeight(), b -> openEdit());}
        else {equipButton = buildIconButton("equip_icon", "Equip",
                    changeX - getGap() - getButtonHeight(), actionY, getButtonHeight(), getButtonHeight(),
                    b -> {b.active = false; equipSkin(selectedEntry.name);});
            addIconButton(screen, infoButtons, "change_icon", "Change",
                    infoX + infoWidth - padding - getButtonHeight(), actionY, getButtonHeight(),
                    getButtonHeight(), b -> {
                        SkinStorageEntry entry = StorageFileCache.findStoragePlayer(result.name());
                        if (entry != null) screen.getMinecraft().gui.setScreen(new EditSkinDialogScreen(screen, entry));});
            addIconButton(screen, infoButtons, "edit_icon", "Edit", infoX + padding, bottomY,
                    getButtonHeight(), getButtonHeight(), b -> openEdit());
            addInfoButton(screen, infoButtons, "Delete", infoX + infoWidth - deleteWidth - padding,
                    bottomY, deleteWidth, getButtonHeight(), b -> screen.getMinecraft().gui.setScreen(
                            new DeleteDialogScreen(screen, 1, this::deleteCurrent)));}
        equipButton.active = selectedEntry != equippedEntry; infoButtons.add(equipButton);
        for (Button button : infoButtons) {screen.removeArsWidget(button); screen.addArsWidget(button);}
    }

    @Override protected void deleteCurrent(PlayerEntry entry) {
        SkinStorageEntry storage = StorageFileCache.findStoragePlayer(entry.name);
        if (storage != null) StorageFileCache.removeStorage(storage.verify);}

    @Override protected void deleteSelection() {
        for (PlayerEntry entry : getCheckedEntries()) {
            SkinStorageEntry storage = StorageFileCache.findStoragePlayer(entry.name);
            if (storage != null) StorageFileCache.removeStorage(storage.verify);}
        reloadPlayers();}

    @Override public void removed() {
        if (addSkinButton != null) {screen.removeArsWidget(addSkinButton); addSkinButton = null;}
        super.removed();}
}
