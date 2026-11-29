package net.pinegrape1213.ars.client.command;

import com.mojang.brigadier.builder.ArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.gui.common.ArsScreen;
import net.pinegrape1213.ars.client.gui.common.ViewMode;
import net.pinegrape1213.ars.client.gui.menu.LogMenu;
import net.pinegrape1213.ars.client.gui.menu.SkinMenu;
import net.pinegrape1213.ars.client.gui.menu.WorldMenu;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class OpenCommand {
    private OpenCommand() {}

    public static ArgumentBuilder<FabricClientCommandSource, ?> register() {

        return literal("open")
                .then(literal("log").executes(c -> {openLog(); return 1;}))
                .then(literal("world").executes(c -> {openWorld(); return 1;}))
                .then(literal("skins").executes(c -> {openStorageSkin(); return 1;}));
    }

    private static void openLog() {
        Minecraft mc = Minecraft.getInstance(); mc.execute(() -> {
            ClientSkinManager.setViewMode(ViewMode.LOG);
            ArsScreen screen = new ArsScreen(Component.literal("Skin Log")) {};
            screen.setMenu(new LogMenu(screen)); mc.gui.setScreen(screen);
        });
    }

    private static void openWorld() {
        Minecraft mc = Minecraft.getInstance(); mc.execute(() -> {
            ClientSkinManager.setViewMode(ViewMode.WORLD);
            ArsScreen screen = new ArsScreen(Component.literal("World Storage")) {};
            screen.setMenu(new WorldMenu(screen)); mc.gui.setScreen(screen);
        });
    }

    private static void openStorageSkin() {
        Minecraft mc = Minecraft.getInstance(); mc.execute(() -> {
            ClientSkinManager.setViewMode(ViewMode.SKINS);
            ArsScreen screen = new ArsScreen(Component.literal("Skin Storage")) {};
            screen.setMenu(new SkinMenu(screen)); mc.gui.setScreen(screen);
        });
    }
}