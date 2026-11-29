package net.pinegrape1213.ars.client.command;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class ArsCommand {
    private ArsCommand() {}

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) ->
                dispatcher.register(literal("ars")
                        .then(OpenCommand.register()).then(RefreshLogCommand.register())));
    }
}