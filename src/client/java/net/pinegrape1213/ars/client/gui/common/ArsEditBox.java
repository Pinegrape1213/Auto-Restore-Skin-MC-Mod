package net.pinegrape1213.ars.client.gui.common;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public class ArsEditBox extends EditBox {
    public ArsEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message); setTextColor(0xFFFFFFFF); setTextColorUneditable(0xFFFFFFFF);
        setHint(Component.literal("Search").withStyle(style -> style.withColor(0xFFFFFFFF)));}}