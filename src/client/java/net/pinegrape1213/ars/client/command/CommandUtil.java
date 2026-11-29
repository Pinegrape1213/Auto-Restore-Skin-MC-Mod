package net.pinegrape1213.ars.client.command;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.mixin.ChatComponentAccessor;

public final class CommandUtil {
    private CommandUtil() {}

    public static Minecraft minecraft() {return Minecraft.getInstance();}

    public static boolean isAvailable() {Minecraft mc = minecraft(); return mc.player != null && mc.level != null;}

    public static void success(String message) {send(Component.literal("§a[ARS] " + message));}

    public static void info(String message) {send(Component.literal("§7[ARS] " + message));}

    public static void error(String message) {send(Component.literal("§c[ARS] " + message));}

    public static void send(Component component) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui == null) return;
        ChatComponent chat = mc.gui.hud.getChat();
        ((ChatComponentAccessor) chat).ars$addMessage(component, null, GuiMessageSource.SYSTEM_CLIENT, null);}
}