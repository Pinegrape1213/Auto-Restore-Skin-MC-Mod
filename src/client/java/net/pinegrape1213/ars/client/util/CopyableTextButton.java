package net.pinegrape1213.ars.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

public final class CopyableTextButton extends Button {

    private static final int VALUE_COLOR = 0xFF55FF55, UNKNOWN_COLOR = 0xFFFFFFFF, COPIED_COLOR = 0xFFFFFFFF;

    private static final long FEEDBACK_DURATION_NS = 500_000_000L;

    private static final String ELLIPSIS = "...";

    private final Minecraft minecraft;
    private final Font font;
    private final String value;
    private final boolean hasValue;

    private long copiedUntilNanos;

    public CopyableTextButton(
            Minecraft minecraft, Font font, int x, int y, int width, int height, @Nullable String value, String type) {
        super(x, y, width, height, Component.literal(value == null || value.isBlank() ? "Unknown" : value),
                button -> {}, DEFAULT_NARRATION);
        this.minecraft = minecraft; this.font = font; this.value = value; this.hasValue = value != null && !value.isBlank();
        this.active = this.hasValue;
    }

    @Override @NullMarked public void onPress(InputWithModifiers input) {
        if (!this.hasValue) return;
        this.minecraft.keyboardHandler.setClipboard(this.value);
        this.copiedUntilNanos = System.nanoTime() + FEEDBACK_DURATION_NS;
    }

    private String getDisplayText() {
        if (!this.hasValue) return "Unknown";
        String text = this.value; int maxWidth = Math.max(1, this.getWidth());
        if (this.font.width(text) <= maxWidth) return text;
        int availableTextWidth = Math.max(1, maxWidth - this.font.width(ELLIPSIS)), end = text.length();
        while (end > 0 && this.font.width(text.substring(0, end)) > availableTextWidth) end--;
        if (end <= 0) return ELLIPSIS;
        return text.substring(0, end) + ELLIPSIS;
    }

    @Override @NullMarked protected void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        String displayText = this.getDisplayText(); int color;
        boolean copied = this.hasValue && System.nanoTime() < this.copiedUntilNanos,
                hovered = this.hasValue && this.isHovered();
        if (!this.hasValue) color = UNKNOWN_COLOR;
        else if (copied) color = COPIED_COLOR;
        else color = VALUE_COLOR;
        Component component = Component.literal(displayText);
        if (hovered && !copied) component = component.copy().withStyle(Style.EMPTY.withColor(color).withUnderlined(true));
        else component = component.copy().withStyle(Style.EMPTY.withColor(color));
        graphics.text(this.font, component, this.getX(), this.getY(), color, true);
        if (hovered) this.handleCursor(graphics);
    }

    @Override public boolean isMouseOver(double mouseX, double mouseY) {
        if (!this.hasValue || !this.isActive()) return false;
        String displayText = this.getDisplayText();
        int textWidth = this.font.width(displayText), textHeight = this.font.lineHeight, textX = this.getX(),
                textY = this.getY() + (this.getHeight() - textHeight) / 2;
        return mouseX >= textX && mouseX < textX + textWidth && mouseY >= textY && mouseY < textY + textHeight;
    }
}