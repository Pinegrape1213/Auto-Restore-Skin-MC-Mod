package net.pinegrape1213.ars.client.mixin;

import net.minecraft.client.gui.screens.ChatScreen;
import net.pinegrape1213.ars.client.ARSClient;
import net.pinegrape1213.ars.client.command.CommandUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class) public class ChatScreenMixin {
    @Inject(method = "handleChatInput", at = @At("HEAD"))
    private void ars$checkMannequinSummon(String msg, boolean addToRecent, CallbackInfo ci) {
        if (ARSClient.hasInternet) return;
        String command = msg.toLowerCase(); if (!command.startsWith("/summon ")) return;
        if (!command.contains("minecraft:mannequin")) return;
        CommandUtil.error("No Internet Connection. Mannequin GameProfile lookup unavailable.");
    }
}