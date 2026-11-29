package net.pinegrape1213.ars.client.gui.dialog;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.pinegrape1213.ars.client.modrinth.ModUpdateManager;
import net.pinegrape1213.ars.client.modrinth.ModVersion;
import org.jspecify.annotations.NullMarked;

public class UpdateDialogScreen extends DialogScreen {
    private static final Identifier ARS_ICON = Identifier.fromNamespaceAndPath("auto-restore-skin", "icon.png");
    private final ModUpdateManager updateManager; private Button updateButton;

    public UpdateDialogScreen(Screen parent, ModUpdateManager updateManager) {super(parent, Component.literal("Update Available!")); this.updateManager = updateManager;}

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double value = bytes; String[] units = {"B", "KB", "MB", "GB", "TB"}; int unit = 0;
        while (value >= 1024 && unit < units.length - 1) {value /= 1024; unit++;}
        return String.format(java.util.Locale.ROOT, "%.1f %s", value, units[unit]);}

    @Override protected void init() {
        int buttonWidth = Math.clamp(width / 4, 90, 140), buttonHeight = Math.clamp(height / 14, 18, 24),
                gap = Math.clamp(width / 48, 8, 16), totalWidth = buttonWidth * 2 + gap,
                startX = width / 2 - totalWidth / 2, buttonY = height - buttonHeight - Math.clamp(height / 20, 14, 36);
        updateButton = Button.builder(Component.literal("Update"),
                button -> updateManager.downloadAndInstall(minecraft, () -> {
                    SystemToast.add(minecraft.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                            Component.literal("Auto Restore Skin"),
                            Component.literal("Update downloaded. Restart Minecraft to apply."));
                    minecraft.gui.setScreen(parent);})).bounds(startX, buttonY, buttonWidth, buttonHeight).build();
        Button laterButton = Button.builder(Component.literal("Later"), button -> {
                    updateManager.skipCurrentUpdate();onClose();})
                .bounds(startX + buttonWidth + gap, buttonY, buttonWidth, buttonHeight).build();
        addRenderableWidget(updateButton); addRenderableWidget(laterButton);}

    @Override @NullMarked
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int centerX = width / 2, iconSize = Math.clamp(Math.min(width, height) / 10, 20, 40),
                iconTextGap = Math.clamp(iconSize / 3, 6, 12),
                stepSmall = Math.clamp(height / 24, 11, 18), stepLarge = Math.clamp(height / 16, 16, 28);
        ModVersion latest = updateManager.getAvailableUpdate(); boolean downloading = updateManager.isDownloading();
        String installed = updateManager.getInstalledVersion(), latestVersion = latest == null ? "Unknown" : latest.version(),
                status = updateManager.getUpdateStatus();
        if (updateButton != null) {
            updateButton.active = !downloading && !updateManager.isDownloadComplete();
            updateButton.setMessage(Component.literal(downloading ? "Downloading..." : "Update"));}
        int progressHeight = downloading ? 12 : 0, contentHeight = iconSize + stepSmall + font.lineHeight + stepSmall
                + font.lineHeight + stepLarge + font.lineHeight + stepSmall + font.lineHeight + (downloading ? stepSmall
                + progressHeight + font.lineHeight + stepSmall : 0) + (!status.isEmpty() ? stepSmall + font.lineHeight : 0),
                usableBottom = height - Math.clamp(height / 12, 42, 68), currentY = Math.max(12, (usableBottom - contentHeight) / 2);
        Component modName = Component.literal("Auto Restore Skin");
        int textWidth = font.width(modName), headerWidth = iconSize + iconTextGap + textWidth,
                headerStartX = centerX - headerWidth / 2, textY = currentY + (iconSize - font.lineHeight) / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, ARS_ICON, headerStartX, currentY, 0f, 0f, iconSize, iconSize,
                iconSize, iconSize, iconSize, iconSize);
        graphics.text(font, modName, headerStartX + iconSize + iconTextGap, textY, 0xFFFFFFFF);
        int underlineHalf = Math.max(24, headerWidth / 2);
        graphics.fill(centerX - underlineHalf, currentY + iconSize + Math.max(3, iconSize / 6),
                centerX + underlineHalf, currentY + iconSize + Math.max(4, iconSize / 6 + 1), 0x44FFFFFF);
        currentY += iconSize + stepSmall + 2;
        drawCentered(graphics, Component.literal("Update Available!"), centerX, currentY, 0xFFFFFF55);
        MutableComponent versionLine = Component.empty()
                .append(Component.literal(installed).withStyle(style -> style.withColor(0xFFEEEEEE)))
                .append(Component.literal("  ->  ").withStyle(style -> style.withColor(0xFFFFDD55)))
                .append(Component.literal(latestVersion).withStyle(style -> style.withColor(0xFF55FF55)));
        currentY += font.lineHeight + stepSmall; drawCentered(graphics, versionLine, centerX, currentY, 0xFFFFFFFF);
        currentY += font.lineHeight;
        if (downloading) {currentY += stepSmall;
            long total = updateManager.getTotalBytes(), downloaded = updateManager.getDownloadedBytes();
            int percent = updateManager.getProgressPercent();
            String downloadedText = formatBytes(downloaded), totalText = total > 0 ? formatBytes(total) : "Unknown",
                    percentText = percent >= 0 ? percent + "%" : "--%",
                    progressText = downloadedText + " / " + totalText + " - " + percentText;
            int textWidthProgress = font.width(progressText), barWidth = Math.min(width - 40, 180), gap = 10,
                    rowWidth = barWidth + gap + textWidthProgress, barX = centerX - rowWidth / 2,
                    barY = currentY + (font.lineHeight - progressHeight) / 2;
            graphics.fill(barX, barY, barX + barWidth, barY + progressHeight, 0xFF333333);
            if (total > 0) {
                int filledWidth = (int) (barWidth * Math.min(1.0, (double) downloaded / total));
                if (filledWidth > 0) graphics.fill(barX, barY, barX + filledWidth, barY + progressHeight, 0xFF55CC55);}
            graphics.text(font, Component.literal(progressText), barX + barWidth + gap, currentY, 0xFFFFFFFF);
            currentY += font.lineHeight + stepSmall;} else currentY += stepLarge;
        drawCentered(graphics, Component.literal("A new version of ARS is ready."), centerX, currentY, 0xFFD8D8D8);
        currentY += font.lineHeight + stepSmall;
        drawCentered(graphics, Component.literal("Click Update to download the latest version."), centerX, currentY, 0xFFB8B8B8);
        if (!status.isEmpty()) {currentY += font.lineHeight + stepSmall;
            drawCentered(graphics, Component.literal(status), centerX, currentY, downloading ? 0xFFFFFF55 : 0xFFB8B8B8);}
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);}

    @Override public boolean shouldCloseOnEsc() {return true;}
}
