package net.pinegrape1213.ars.client.gui.dialog;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.gui.common.ArsEditBox;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.client.gui.preview.SkinPreview;
import net.pinegrape1213.ars.client.gui.preview.SkinPreviewRenderer;
import net.pinegrape1213.ars.client.scan.*;
import net.pinegrape1213.ars.client.storage.*;
import net.pinegrape1213.ars.client.storage.entry.*;
import net.pinegrape1213.ars.skin.*;
import org.jspecify.annotations.NullMarked;

import java.net.URI;

public class EditSkinDialogScreen extends DialogScreen {
    private final ArsScreen parent;
    private final SkinStorageEntry originalEntry;
    private boolean originalFavourite;
    private String originalName, previousUrl = "";
    private ArsEditBox nameBox, urlBox;
    private Button urlChangeButton, urlCancelButton, saveButton;
    private boolean urlValid = false, checkingUrl = false, editingUrl = false, nsfw = false, nameDuplicate = false, favourite = false;
    private String statusMessage = ""; private int statusColor = 0xFFAAAAAA;
    private String nameStatus = ""; private int nameStatusColor = 0xFFFFFFFF;
    private String urlStatus = ""; private int urlStatusColor = 0xFFFFFFFF;
    private final int margin = 20; private int boxW;
    private static byte[] skinImage;
    private byte[] previousSkinImage;
    private SkinResult previewResult;

    public EditSkinDialogScreen(ArsScreen parent) {this(parent, null);}

    public EditSkinDialogScreen(ArsScreen parent, SkinStorageEntry originalEntry) {
        super(parent, Component.literal(originalEntry == null ? "Add Skin" : "Change Skin"));
        this.parent = parent; this.originalEntry = originalEntry;if (originalEntry != null) {
            this.favourite = originalEntry.favorite; this.originalFavourite = this.favourite;
            this.originalName = originalEntry.skinName; skinImage = originalEntry.image;
            previousSkinImage = originalEntry.image;}}

    private boolean isChangeMode() {return originalEntry != null;}

    public static byte[] getSkinImage() {return skinImage;}

    private void renderPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int previewX = width - margin - (width - margin * 2) / 3, previewY = margin,
                previewW = (width - margin * 2) / 3, previewH = height - margin * 2;
        graphics.outline(previewX, previewY, previewW, previewH, 0xFFFFFFFF);
        graphics.fill(previewX, previewY, previewX + previewW, previewY + previewH, 0xAA000000);
        if (skinImage == null || previewResult == null) {
            Component text = Component.literal("Skin Preview");
            int textX = previewX + (previewW - font.width(text)) / 2,
                    textY = previewY + (previewH - font.lineHeight) / 2;
            graphics.text(font, text, textX, textY, 0xFFAAAAAA); return;}
        SkinPreviewRenderer.render(graphics, previewX, previewY, previewX + previewW,
                previewY + previewH, 80, mouseX, mouseY, previewResult, SkinPreview.EDIT_SKIN);}

    // =========================================================
    // INIT
    // =========================================================

    @Override protected void init() {
        boxW = width - margin * 2 - (width - margin * 2) / 3 - 10; int width = this.width,
                height = this.height, boxH = (height - margin * 2 - 25) / 6, y = margin + boxH + 5;
        // Name
        nameBox = new ArsEditBox(font, margin, y, boxW, boxH, Component.literal("Skin Name"));
        nameBox.setMaxLength(15); if (isChangeMode()) {
            nameBox.setValue(originalEntry.skinName == null ? "" : originalEntry.skinName);
            favourite = originalEntry.favorite;
        } else {nameBox.setValue(generateSkinName()); favourite = false;}
        nameBox.setResponder(value -> {checkName();updateSaveButton();}); addRenderableWidget(nameBox);
        // URL
        y += boxH * 2 + 5; urlBox = new ArsEditBox(font, margin, y, boxW, boxH, Component.literal("Skin URL"));
        urlBox.setMaxLength(2048);
        if (isChangeMode()) urlBox.setValue(originalEntry.skinUrl == null ? "" : originalEntry.skinUrl);
        urlBox.setEditable(false); addRenderableWidget(urlBox);
        // Change
        y += boxH + 5; urlChangeButton = Button.builder(Component.literal("Change"),
                button -> {if (editingUrl) checkUrl(); else startUrlEdit();})
                .bounds(margin, y, boxW, boxH).build(); addRenderableWidget(urlChangeButton);
        // Cancel Edit
        urlCancelButton = Button.builder(Component.literal("Cancel"), button -> cancelUrlEdit()
        ).bounds(margin + boxW / 2 + 5 / 2, y, boxW / 2 - 5 / 2, boxH).build();
        urlCancelButton.visible = false; addRenderableWidget(urlCancelButton);
        y += boxH + 5; Button favouriteButton = Button.builder(
                Component.literal("Favourite: " + (favourite ? "ON" : "OFF")),
                this::toggleFavourite).bounds(margin, y, boxW, boxH).build();
        addRenderableWidget(favouriteButton);
        // Change Skins Action Buttons
        y = height - 18; int actionWidth = width / 8, actionsX = width - actionWidth - 4;
        saveButton = Button.builder(Component.literal(isChangeMode() ? "Save" : "Add"), button -> save()
        ).bounds(actionsX - actionWidth - 3, y, actionWidth, 16).build();
        saveButton.active = false; addRenderableWidget(saveButton);
        Button cancelButton = Button.builder(Component.literal("Cancel"), button -> closeToParent()
        ).bounds(actionsX, y, actionWidth, 16).build(); addRenderableWidget(cancelButton);
        // INITIAL STATE
        checkName();
        if (isChangeMode()) {
            setStatus("Press Change to verify the skin.", 0xFFFFFF55);
            if (skinImage != null && StorageFileImage.isSkin(skinImage)) {
                String url = originalEntry.skinUrl;
                SkinStatus status = UniversalSkinProvider.getSkinStatusFromUrl(url);
                previewResult = new SkinResult(originalEntry.skinName, null, url, null, null, status);
        }} else setStatus("Enter a skin URL and press Change.", 0xFFAAAAAA);
        updateSaveButton();}

    private void cancelUrlEdit() {
        editingUrl = checkingUrl = urlValid = urlCancelButton.visible = urlCancelButton.active = false;
        urlBox.setEditable(false); urlChangeButton.setWidth(boxW); urlChangeButton.active = true; if (isChangeMode()) {
            urlBox.setValue(originalEntry.skinUrl == null ? "" : originalEntry.skinUrl); skinImage = previousSkinImage;
            if (skinImage != null && StorageFileImage.isSkin(skinImage)) {
                String url = originalEntry.skinUrl; SkinStatus status = UniversalSkinProvider.getSkinStatusFromUrl(url);
                previewResult = new SkinResult(originalEntry.skinName, null, url, null, null, status);}
        } else {urlBox.setValue(""); skinImage = null; previewResult = null;}
        setUrlStatus("", 0xFFFFFFFF); updateSaveButton();}

    private String generateSkinName() {
        int number = 1; while (true) { String name = "Skin " + number;
            if (!nameExists(name)) return name;
            number++;}}

    private boolean nameExists(String name) {
        if (name == null || name.isBlank()) return true;
        for (SkinStorageEntry entry : StorageFileCache.storageEntries()) {
            if (entry == null) continue;
            if (isChangeMode() && originalEntry.verify != null && originalEntry.verify.equals(entry.verify)) continue;
            if (entry.skinName != null && entry.skinName.equals(name)) return true;}
        return false;}

    private void checkName() {
        String name = nameBox.getValue().trim();
        if (name.isBlank()) {nameDuplicate = true; setNameStatus("Empty", 0xFFFF5555);
            updateSaveButton(); return;}
        nameDuplicate = nameExists(name);
        if (nameDuplicate) setNameStatus("Duplicate", 0xFFFF5555);
        else setNameStatus("Available", 0xFF55FF55);
        updateSaveButton();}

    private void startUrlEdit() {
        if (checkingUrl) return;
        editingUrl = true; urlValid = nsfw = false; previewResult = null;
        previousUrl = urlBox.getValue(); urlBox.setEditable(true); urlBox.setFocused(true);
        urlBox.moveCursorToEnd(false); urlChangeButton.setWidth(boxW / 2 - 5 / 2);
        urlCancelButton.visible = urlCancelButton.active = true;
        setUrlStatus("Editing URL", 0xFFFFFF55); updateSaveButton();}

    private void checkUrl() {
        if (checkingUrl) return;
        String url = urlBox.getValue().trim(); if (url.isBlank()) {
            urlValid = false; setUrlStatus("Empty", 0xFFFF5555); return;}
        try {
            URI uri = URI.create(url); String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http")
                    && !scheme.equalsIgnoreCase("https"))) {
                urlValid = false;
                setUrlStatus("Invalid URL. Use http:// or https://", 0xFFFF5555);
                return;}
        } catch (Exception e) {urlValid = false; setUrlStatus("Invalid URL.", 0xFFFF5555); return;}
        checkingUrl = true; urlValid = nsfw = false; urlBox.setEditable(false);
        urlChangeButton.active = urlCancelButton.active = false;
        setUrlStatus("Checking skin...", 0xFFFFFF55); updateSaveButton();
        StorageFileDownloader.downloadAsync(url)
                .thenAccept(bytes -> minecraft.execute(() -> handleDownloadedSkin(bytes)))
                .exceptionally(throwable -> {
                    minecraft.execute(() -> {checkingUrl = urlValid = false;
                        setUrlStatus("Skin download failed.", 0xFFFF5555); finishUrlCheck(false);});
                    return null;});}

    private void handleDownloadedSkin(byte[] bytes) {
        checkingUrl = false; if (bytes == null) {
            urlValid = false;
            setUrlStatus("Skin could not be downloaded. URL may be invalid or unavailable.", 0xFFFF5555);
            finishUrlCheck(false); return;}
        if (!StorageFileImage.isSkin(bytes)) {
            urlValid = false; TextureType type = StorageFileImage.detectType(bytes);
            if (type == TextureType.CAPE) setUrlStatus("This URL is a cape, not a skin.", 0xFFFF5555);
            else setUrlStatus("Invalid Minecraft skin image. Must be 64×32 or 64×64.", 0xFFFF5555);
            finishUrlCheck(false); return;}
        try (NativeImage image = StorageFileImage.toNativeImage(bytes)) {
            SkinScanResult scan = SkinNsfwScanner.scan(image);
            nsfw = scan.nsfw(); if (nsfw) {
                urlValid = false;
                setUrlStatus("Warning: AI detected potentially inappropriate content. " + "Score: " + scan.score(), 0xFFFF5555);
                finishUrlCheck(false); return;}} catch (Exception e) {
            urlValid = false; setUrlStatus("Skin could not be scanned.", 0xFFFF5555);
            finishUrlCheck(false); return;}
        urlValid = true; skinImage = bytes; String url = urlBox.getValue().trim();
        SkinStatus status = UniversalSkinProvider.getSkinStatusFromUrl(url);
        previewResult = new SkinResult(nameBox.getValue().trim(), null, url, null, null, status);
        setUrlStatus("Skin URL is valid and passed the AI scan.", 0xFF55FF55);
        finishUrlCheck(true);}

    private void finishUrlCheck(boolean success) {
        if (!success) urlBox.setValue(previousUrl); checkingUrl = editingUrl = false; urlBox.setEditable(false);
        urlChangeButton.active = true;urlChangeButton.setWidth(boxW);
        urlCancelButton.visible = urlCancelButton.active = false; updateSaveButton();}

    private void save() {
        if (!canSave()) return;
        String name = nameBox.getValue().trim(), url = urlBox.getValue().trim();
        if (skinImage == null || !StorageFileImage.isSkin(skinImage)) {
            setStatus("No valid skin image selected.", 0xFFFF5555);
            updateSaveButton(); return;}
        checkingUrl = true; saveButton.active = false;
        setStatus(isChangeMode() ? "Saving skin..." : "Adding skin...", 0xFFFFFF55);
        minecraft.execute(() -> {if (isChangeMode()) finishSave(name, url, skinImage);
            else finishAdd(name, url, skinImage);});}

    private void finishSave(String name, String url, byte[] bytes) {
        checkingUrl = false;
        // VALIDATE SKIN
        if (bytes == null || bytes.length == 0) {
            setStatus("Skin download failed.", 0xFFFF5555); updateSaveButton(); return;}
        if (!StorageFileImage.isSkin(bytes)) {
            setStatus("Downloaded image is not a valid Minecraft skin.", 0xFFFF5555);
            updateSaveButton(); return;}
        // NSFW SCAN
        if (!scanSkin(bytes)) {updateSaveButton(); return;}
        // BUILD
        SkinStatus status = UniversalSkinProvider.getSkinStatusFromUrl(url);
        SkinResult result = new SkinResult(name, null, url, null, null, status);
        SkinStorageEntry entry = StorageFileBuilder.buildSkin(result, favourite, bytes);
        if (entry == null) {
            setStatus("Failed to create skin entry.", 0xFFFF5555); updateSaveButton(); return;}
        // REPLACE
        boolean success = StorageFileCache.replaceStorage(originalEntry.verify, entry);
        if (!success) {setStatus("Could not save skin.", 0xFFFF5555); updateSaveButton(); return;}
        StorageFileCache.saveStorage(); closeToParent();}

    private void finishAdd(String name, String url, byte[] bytes) {
        checkingUrl = false;
        // VALIDATE SKIN
        if (bytes == null || bytes.length == 0) {
            setStatus("Skin download failed.", 0xFFFF5555); updateSaveButton(); return;}
        if (!StorageFileImage.isSkin(bytes)) {
            setStatus("Downloaded image is not a valid Minecraft skin.", 0xFFFF5555);
            updateSaveButton(); return;}
        // NSFW SCAN
        if (!scanSkin(bytes)) {updateSaveButton(); return;}
        // BUILD
        SkinStatus status = UniversalSkinProvider.getSkinStatusFromUrl(url);
        SkinResult result = new SkinResult(name, null, url, null, null, status);
        SkinStorageEntry entry = StorageFileBuilder.buildSkin(result, favourite, bytes);
        if (entry == null) {setStatus("Failed to create skin entry.", 0xFFFF5555);
            updateSaveButton(); return;}
        // ADD
        boolean success = StorageFileCache.addStorage(entry);
        if (!success) {setStatus("Could not add skin.", 0xFFFF5555); updateSaveButton(); return;}
        StorageFileCache.saveStorage(); closeToParent();}

    private boolean scanSkin(byte[] bytes) {
        try (NativeImage image = StorageFileImage.toNativeImage(bytes)) {
            SkinScanResult scan = SkinNsfwScanner.scan(image); nsfw = scan.nsfw(); if (nsfw) {setStatus("Save blocked: AI detected potentially inappropriate content. " + "Score: " + scan.score(), 0xFFFF5555); return false;}
            return true;} catch (Exception e) {setStatus("Could not scan the skin.", 0xFFFF5555); return false;}}

    private boolean canSave() {
        String currentName = nameBox.getValue().trim(), currentUrl = urlBox.getValue().trim();
        if (checkingUrl || nsfw) return false;
        boolean validImage = skinImage != null && StorageFileImage.isSkin(skinImage);
        if (!isChangeMode()) return !nameDuplicate && !currentName.isBlank() && !currentUrl.isBlank() && urlValid && validImage;
        boolean nameChanged = !java.util.Objects.equals(originalName, currentName),
                favouriteChanged = originalFavourite != favourite,
                urlChanged = !java.util.Objects.equals(originalEntry.skinUrl, currentUrl),
                urlReady = !urlChanged || urlValid, hasChanges = nameChanged || favouriteChanged || urlChanged;
        return hasChanges && !nameDuplicate && !currentName.isBlank() && !currentUrl.isBlank() && urlReady && validImage;}

    private void updateSaveButton() {if (saveButton != null) saveButton.active = canSave();}

    // =========================================================
    // STATUS
    // =========================================================

    private void setStatus(String message, int color) {statusMessage = message; statusColor = color;}

    // =========================================================
    // RENDER
    // =========================================================

    @Override @NullMarked
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderPreview(graphics, mouseX, mouseY); int centerX = width / 2;
        drawCentered(graphics, Component.literal(isChangeMode() ? "Change Skin" : "Add Skin"), centerX, 10, 0xFFFFFFFF);
        int boxH = (height - margin * 2 - 25) / 6, contentW = width - margin * 2,
                boxW = contentW - contentW / 3 - 10;
        drawTitleWithStatus(graphics, "Name", nameStatus, nameStatusColor, margin, margin + boxH / 2, boxW, mouseX, mouseY);
        int urlTitleY = margin + boxH * 2 + boxH / 2 + 5;
        drawTitleWithStatus(graphics, "Skin URL", urlStatus, urlStatusColor, margin, urlTitleY, boxW, mouseX, mouseY);
        if (!statusMessage.isBlank()) drawCentered(graphics, Component.literal(statusMessage), centerX, 245, statusColor);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);}

    // =========================================================
    // CLOSE
    // =========================================================

    private void closeToParent() {parent.setMenu(parent.getCurrentMenu()); minecraft.gui.setScreen(parent); parent.initForDialogReturn();}

    private int getContentWidth() {return Math.min((int)(width * 0.75), 900);}

    private int getContentX() {return (width - getContentWidth()) / 2;}

    private void toggleFavourite(Button button) {
        favourite = !favourite;
        button.setMessage(Component.literal("Favourite: " + (favourite ? "True" : "False")));
        updateSaveButton();}

    private void setNameStatus(String message, int color) {nameStatus = message; nameStatusColor = color;}

    private void setUrlStatus(String message, int color) {urlStatus = message; urlStatusColor = color;}

    private void drawTitleWithStatus(GuiGraphicsExtractor graphics, String title, String status,
            int statusColor, int x, int y, int maxWidth, int mouseX, int mouseY) {
        Component titleComponent = Component.literal(title);
        int titleWidth = font.width(titleComponent);
        graphics.text(font, titleComponent, x, y, 0xFFFFFFFF);
        if (status == null || status.isBlank()) return;
        String separator = " | "; int separatorWidth = font.width(separator), statusX = x + titleWidth,
                availableWidth = maxWidth - titleWidth;
        if (availableWidth <= 0) return;
        String displayStatus = separator + status;
        if (font.width(displayStatus) <= availableWidth) {
            graphics.text(font, Component.literal(displayStatus), statusX, y, statusColor);
            return;}
        String ellipsis = "..."; int ellipsisWidth = font.width(ellipsis),
                textWidth = availableWidth - separatorWidth - ellipsisWidth;
        if (textWidth <= 0) return;
        String truncatedStatus = trimToWidth(status, textWidth);
        displayStatus = separator + truncatedStatus + ellipsis;
        graphics.text(font, Component.literal(displayStatus), statusX, y, statusColor);
        int displayedWidth = font.width(displayStatus);
        boolean hovering = mouseX >= statusX && mouseX < statusX + displayedWidth && mouseY >= y - 2 && mouseY <= y + font.lineHeight + 2;
        if (hovering) graphics.setTooltipForNextFrame(Component.literal(status), mouseX, mouseY);}

    private String trimToWidth(String text, int maxWidth) {
        if (text == null || text.isEmpty()) return "";
        int end = text.length();
        while (end > 0) {String candidate = text.substring(0, end);
            if (font.width(candidate) <= maxWidth) return candidate;
            end--;} return "";}

    @Override public boolean shouldCloseOnEsc() {return true;}
    @Override public void onClose() {closeToParent();}
}