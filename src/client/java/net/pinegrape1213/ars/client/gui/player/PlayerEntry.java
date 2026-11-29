package net.pinegrape1213.ars.client.gui.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.skin.SkinStatus;
import org.jspecify.annotations.NullMarked;

public class PlayerEntry extends ObjectSelectionList.Entry<PlayerEntry> {

    public interface SelectionListener {void select(PlayerEntry entry);}

    private final PlayerList list; private final SelectionListener listener; public final String name;
    private SkinStatus status; private final Font font; private boolean checked;
    private final boolean header; private String group; private int color;

    public boolean isChecked() {return checked;}
    public void setChecked(boolean checked) {this.checked = checked;}
    public void toggleChecked() {checked = !checked;}
    public PlayerEntry(PlayerList list, String name, SkinStatus status, SelectionListener listener, Font font) {
        this.list = list; this.name = name; this.status = status; this.listener = listener; this.font = font; this.header = false;
    }

    public PlayerEntry(PlayerList list, String title, int color, SelectionListener listener, Font font) {
        this.list = list; this.name = title; this.font = font; this.listener = listener; this.header = true; this.color = color;
    }

    public boolean isHeader() {return header;}
    public String getHeaderName() {return header ? name : null;}
    public SkinStatus getStatus() {return status;}
    public String getGroup() {return group;}
    public void setGroup(String group) {this.group = group;}

    public boolean setStatus(SkinStatus status) {
        if (this.status == status) return false;
        this.status = status; return true;}

    @Override @NullMarked public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        super.mouseClicked(event, doubleClick);
        if (listener != null)
            if (list.isEditMode()) {
                listener.select(this);
                if (header) list.toggleGroup(group);
                else list.toggleEntry(this);
                return true;}
            else listener.select(this);
        return true;}

    @Override @NullMarked
    public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {
        int rowHeight = list.getItemHeight(), index = list.children().indexOf(this),
                y = list.getRowTop(index), textY = y + (rowHeight - font.lineHeight) / 2,
                x = list.getX() + 10, right = list.getRight() - 8, box = 9, boxX = x + 4,
                boxY = y + (rowHeight - box) / 2, playerTextX = list.isEditMode() ? boxX + box + 6 : x + 5;
        // Header
        if (header) {
            if (list.isEditMode()) {
                graphics.outline(boxX, boxY, box, box, 0xFFFFFFFF);
                if (list.isGroupChecked(group)) graphics.fill(boxX + 2, boxY + 2, boxX + box - 2, boxY + box - 2, 0xFFFFFFFF);
            }
            graphics.text(font, Component.literal(name), playerTextX, textY, color); return;
        }
        // Player
        if (list.isEditMode()) {
            graphics.outline(boxX, boxY, box, box, 0xFFFFFFFF);
            if (checked) graphics.fill(boxX + 2, boxY + 2, boxX + box - 2, boxY + box - 2, 0xFFFFFFFF);
        }
        boolean isClient = false; Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getGameProfile() != null) isClient = minecraft.getGameProfile().name().equals(name);
        boolean isEquipped = list.getMenu().isEquipped(name); String statusText = formatStatus(status);
        int availableWidth = right - playerTextX; if (availableWidth < 120) {
            graphics.text(font, Component.literal(trimText(name, availableWidth)), playerTextX, textY,
                    isClient ? 0xFF00E5FF : isEquipped ? 0xFF55FF55 : 0xFFFFFFFF); return;}
        int statusWidth = font.width(statusText), statusX = right - statusWidth - 5, gap = 8, playerWidth = statusX - playerTextX - gap;
        if (availableWidth < 160) playerWidth -= 20;
        String playerName = trimText(name, playerWidth);
        graphics.text(font, Component.literal(playerName), playerTextX, textY, isClient ? 0xFF00E5FF : isEquipped ? 0xFF55FF55 : 0xFFFFFFFF);
        graphics.text(font, Component.literal(statusText), statusX, textY, getColor(status));
    }

    @Override @NullMarked public Component getNarration() {return Component.literal(name);}

    public static String formatStatus(SkinStatus status) {
        return switch (status) {
            case MINECRAFT_SKIN -> "Minecraft Skin";
            case ELY_SKIN -> "Ely Skin";
            case TLAUNCHER_SKIN -> "TLauncher Skin";
            case SERVER_SKIN -> "Server Skin";
            case CUSTOM_URL_SKIN -> "Custom URL Skin";
            case DOWNLOADING -> "Downloading";
            case NO_SKIN -> "No Skin";
            case ERROR -> "Error";
            default -> "";
        };
    }

    public static int getColor(SkinStatus status) {
        return switch (status) {
            case MINECRAFT_SKIN -> 0xFF55AAFF;   // Blue
            case ELY_SKIN -> 0xFF55FF55;         // Green
            case TLAUNCHER_SKIN -> 0xFFFFAA00;   // Orange
            case SERVER_SKIN -> 0xFF00E5FF;      // Cyan / Aqua
            case CUSTOM_URL_SKIN -> 0xFFAA55FF;  // Purple
            case DOWNLOADING -> 0xFFFFFF55;      // Yellow
            case NO_SKIN -> 0xFFFF5555;          // Light red
            case ERROR -> 0xFFFF0000;            // Deep red
            default -> 0;
        };
    }

    private String trimText(String text, int maxWidth) {
        if (text == null || text.isBlank()) return "";
        if (font.width(text) <= maxWidth) return text;
        int dots = font.width("..."); if (maxWidth <= dots) return "";
        return font.plainSubstrByWidth(text, maxWidth - dots) + "...";
    }
}