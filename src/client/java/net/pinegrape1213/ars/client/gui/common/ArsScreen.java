package net.pinegrape1213.ars.client.gui.common;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.gui.menu.AbstractSkinMenu;
import net.pinegrape1213.ars.client.gui.menu.LogMenu;
import net.pinegrape1213.ars.client.gui.menu.SkinMenu;
import net.pinegrape1213.ars.client.gui.menu.WorldMenu;
import net.pinegrape1213.ars.client.gui.dialog.ReadOnlyErrorDialogScreen;
import net.pinegrape1213.ars.client.storage.io.*;
import org.jspecify.annotations.NullMarked;

public class ArsScreen extends Screen {

    private AbstractSkinMenu currentMenu;

    private final LogMenu logMenu = new LogMenu(this);
    private final WorldMenu worldMenu = new WorldMenu(this);
    private final SkinMenu skinMenu = new SkinMenu(this);

    public void setMenu(AbstractSkinMenu menu) {
        if (currentMenu != null) currentMenu.removed();
        currentMenu = menu;}

    /* ------------------------------------------------------------
     * Layout
     * ------------------------------------------------------------ */

    protected final int margin = 28;

    protected int listWidth, listHeight, infoX, infoWidth, infoHeight;

    protected Button serverButton, worldButton, skinButton, closeButton;

    /* ------------------------------------------------------------
     * Header
     * ------------------------------------------------------------ */

    protected StringWidget titleWidget, totalWidget;

    protected ArsEditBox searchBox;

    protected ArsScreen(Component title) {super(title);}

    @Override
    protected void init() {
        String search = searchBox == null ? "" : searchBox.getValue(); clearWidgets(); calculateLayout();
        initHeader(); initTabs(); updateTabButtons(); initSearch(); searchBox.setValue(search);
        initCloseButton(); if (currentMenu != null) {
            currentMenu.init(); currentMenu.refreshInfoButtons(); currentMenu.updateSelectionButtons();}}

    @Override @NullMarked
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderFrame(graphics); if (currentMenu != null) currentMenu.render(graphics, mouseX, mouseY, partialTick);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);}

    @Override public void tick() {super.tick(); if (currentMenu != null) currentMenu.tick();}

    /* ------------------------------------------------------------
     * Layout
     * ------------------------------------------------------------ */

    protected void calculateLayout() {
        listWidth = (width - margin * 2) / 5 * 3; listHeight = height - margin - margin / 2 - 20;
        infoX = listWidth + margin; infoWidth = width - infoX - margin; infoHeight = listHeight;}

    /* ------------------------------------------------------------
     * Tab Button
     * ------------------------------------------------------------ */

    protected void initTabs() {
        int tabWidth = width / 8, tabHeight = 20, gap = width / 100,
                startX = this.width / 2 - (int)(tabWidth * 1.5) - gap, y = 5;
        serverButton = Button.builder(Component.literal("Log"), b -> {
            ClientSkinManager.setViewMode(ViewMode.LOG); updateTabButtons(); setMenu(logMenu);
            if (currentMenu != null) currentMenu.init();}).bounds(startX, y, tabWidth, tabHeight).build();
        worldButton = Button.builder(Component.literal("World"), b -> {
            if (WorldStorageIO.isReadOnly()) {minecraft.gui.setScreen(new ReadOnlyErrorDialogScreen(this, "World Storage")); return;}
            ClientSkinManager.setViewMode(ViewMode.WORLD); updateTabButtons(); setMenu(worldMenu);
            if (currentMenu != null) currentMenu.init();
        }).bounds(startX + tabWidth + gap, y, tabWidth, tabHeight).build();
        skinButton = Button.builder(Component.literal("Skins"), b -> {
            if (SkinStorageIO.isReadOnly()) {
                minecraft.gui.setScreen(new ReadOnlyErrorDialogScreen(this, "Skin Storage")); return;}
            ClientSkinManager.setViewMode(ViewMode.SKINS); updateTabButtons(); setMenu(skinMenu);
            if (currentMenu != null) currentMenu.init();
        }).bounds(startX + (tabWidth + gap) * 2, y, tabWidth, tabHeight).build();
        addRenderableWidget(serverButton); addRenderableWidget(worldButton); addRenderableWidget(skinButton);}

    /* ------------------------------------------------------------
     * Header
     * ------------------------------------------------------------ */

    protected void initHeader() {
        titleWidget = new StringWidget(20, 5, font.width(title), 20, title, font);
        totalWidget = new StringWidget(width - 120, 5, 120, 20, Component.empty(), font);
        addRenderableWidget(titleWidget); addRenderableWidget(totalWidget);}

    protected void initSearch() {
        searchBox = new ArsEditBox(font, margin, margin, listWidth, 20, Component.literal("Search"));
        addRenderableWidget(searchBox);}

    protected void initCloseButton() {
        int btnWidth = width / 10,  btnHeight = 20;
        closeButton = Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(width - margin / 4 - btnWidth, height - btnHeight - margin / 4, btnWidth, btnHeight).build();
        addRenderableWidget(closeButton);
    }

    /* ------------------------------------------------------------
     * Frame
     * ------------------------------------------------------------ */

    protected void renderFrame(GuiGraphicsExtractor graphics) {
        graphics.outline(margin, margin , listWidth, listHeight, 0xFFFFFFFF);
        graphics.fill(infoX, margin, infoX + infoWidth, margin + infoHeight, 0xAA000000);
        graphics.outline(infoX, margin, infoWidth, infoHeight, 0xFFFFFFFF);
    }

    /* ------------------------------------------------------------
     * Helper
     * ------------------------------------------------------------ */

    public void initForDialogReturn() {clearWidgets(); init();}

    protected void updateTabButtons() {
        serverButton.active = !ClientSkinManager.isLogView();
        worldButton.active = !ClientSkinManager.isWorldView();
        skinButton.active = !ClientSkinManager.isStorageView();
    }

    public void setTitle(Component title) {titleWidget.setMessage(title); titleWidget.setWidth(font.width(title));}
    public void setTotal(Component total) {totalWidget.setMessage(total); totalWidget.setWidth(font.width(total)); totalWidget.setX(width - font.width(total) - 20);}
    public String getSearchText() {return searchBox.getValue();}
    public ArsEditBox getSearchBox() {return searchBox;}
    public int getListWidth() {return listWidth;}
    public int getListHeight() {return listHeight;}
    public int getInfoX() {return infoX;}
    public int getInfoWidth() {return infoWidth;}
    public int getInfoHeight() {return infoHeight;}
    public AbstractSkinMenu getCurrentMenu() {return currentMenu;}
    @Override
    public void onClose() {minecraft.gui.setScreen(null);}
    public Minecraft getMinecraft() {return minecraft;}
    @NullMarked
    public Font getFont() {return font;}
    public int getMargin() {return margin;}
    public <T extends GuiEventListener & Renderable & NarratableEntry> T addArsWidget(T widget) {return addRenderableWidget(widget);}
    @NullMarked public void removeArsWidget(GuiEventListener widget) {super.removeWidget(widget);}
}