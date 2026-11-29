package net.pinegrape1213.ars.client.command;

import com.mojang.brigadier.builder.ArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.pinegrape1213.ars.client.client.ClientSkinCache;
import net.pinegrape1213.ars.client.client.ClientSkinManager;
import net.pinegrape1213.ars.client.loader.SkinPreloader;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class RefreshLogCommand {
    private RefreshLogCommand() {}

    public static ArgumentBuilder<FabricClientCommandSource, ?> register() {
        return literal("refresh_log").executes(context -> {
            if (!CommandUtil.isAvailable()) {CommandUtil.error("You must join a world first."); return 0;}
            refresh(); CommandUtil.success("Skin log refreshed."); return 1;
        });
    }

    private static void refresh() {ClientSkinManager.clearLog(); ClientSkinCache.clearNonServer(); SkinPreloader.refresh();}
}
