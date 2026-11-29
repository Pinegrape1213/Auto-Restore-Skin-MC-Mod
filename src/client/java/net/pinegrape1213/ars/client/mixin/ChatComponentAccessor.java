package net.pinegrape1213.ars.client.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatComponent.class) public interface ChatComponentAccessor {
    @Invoker("addMessage") void ars$addMessage(
            Component message, @Nullable MessageSignature signature, GuiMessageSource source, @Nullable GuiMessageTag tag);
}