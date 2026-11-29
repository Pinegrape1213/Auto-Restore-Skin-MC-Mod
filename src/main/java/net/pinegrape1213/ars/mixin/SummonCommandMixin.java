package net.pinegrape1213.ars.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.phys.Vec3;
import net.pinegrape1213.ars.identity.MannequinIdentity;
import net.pinegrape1213.ars.skin.UniversalSkinProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Mixin(SummonCommand.class)
public abstract class SummonCommandMixin {

    @Unique private static final String[] ARS_PROVIDERS = {"ely", "mojang", "tlauncher"};

    @Unique private static final SimpleCommandExceptionType ARS_INVALID_PROVIDER =
            new SimpleCommandExceptionType(Component.literal("Invalid provider! Allowed: ely, mojang, tlauncher"));

    @Unique private static final SimpleCommandExceptionType ARS_MISSING_PROFILE =
            new SimpleCommandExceptionType(Component.literal("Cannot use 'provider' without specifying a 'profile'!"));

    @Unique private static final ThreadLocal<String> ARS_CURRENT_PROVIDER = new ThreadLocal<>();

    @Inject(method = "spawnEntity", at = @At("HEAD"))
    private static void ars$validateMannequinNbt(
            CommandSourceStack source, Holder.Reference<EntityType<?>> type,
            Vec3 pos, CompoundTag nbt, boolean finalize, CallbackInfoReturnable<Integer> cir
    ) throws CommandSyntaxException {ARS_CURRENT_PROVIDER.remove();
        if (!type.unwrapKey().map(key ->
                key.identifier().toString().equals("minecraft:mannequin")).orElse(false)
                || !nbt.contains("provider")) return;
        if (!ars$hasValidProfile(nbt)) throw ARS_MISSING_PROFILE.create();
        String provider = nbt.getString("provider").orElse(""); boolean valid = false;
        for (String allowed : ARS_PROVIDERS) if (allowed.equals(provider)) {valid = true; break;}
        if (!valid) throw ARS_INVALID_PROVIDER.create();
        ARS_CURRENT_PROVIDER.set(provider);}

    @ModifyVariable(method = "spawnEntity", at = @At("STORE"), ordinal = 0)
    private static Entity ars$resolveMannequinSkin(
            Entity entity, CommandSourceStack source, Holder.Reference<EntityType<?>> type,
            Vec3 pos, CompoundTag nbt, boolean finalize) {
        String requestedProvider = ARS_CURRENT_PROVIDER.get();
        if (requestedProvider == null || !(entity instanceof Mannequin mannequin)) return entity;
        ResolvableProfile currentProfile = mannequin.getProfile();
        GameProfile partial = currentProfile != null ? currentProfile.partialProfile() : null;
        if (partial == null || partial.name() == null || partial.name().isBlank()) {
            source.sendFailure(Component.literal("§c[ARS] Profile must include a valid player name to fetch skin."));
            return entity;}
        GameProfile requestProfile = new GameProfile(partial.id(), partial.name());
        MinecraftServer server = source.getServer();
        UUID initialUuid = partial.id() != null ? partial.id() : mannequin.getUUID();
        MannequinIdentity.save(mannequin, initialUuid, requestedProvider);
        MannequinIdentity.save(mannequin, null, requestedProvider);
        CompletableFuture.supplyAsync(() -> UniversalSkinProvider.findSkinByProvider(requestProfile, requestedProvider)
        ).thenAccept(result -> server.execute(() -> {
            if (mannequin.isRemoved()) return;
            if (result == null || !result.hasSkin() || result.id() == null) {
                if (result != null && result.isNoInternet()) source.sendSuccess(
                        () -> Component.literal("§e[ARS] No internet connection. Saved provider '" + requestedProvider
                                + "' for '" + requestProfile.name() + "', will resolve when online."), false);
                else source.sendFailure(Component.literal("§c[ARS] No skin found for '" + requestProfile.name()
                        + "' on " + requestedProvider + " or other sources."));
                return;}

            String actualProvider = switch (result.status()) {
                case ELY_SKIN -> "ely";
                case TLAUNCHER_SKIN -> "tlauncher";
                case MINECRAFT_SKIN -> "mojang";
                case CUSTOM_URL_SKIN -> "custom";
                default -> "mojang";
            };

            MannequinIdentity.save(mannequin, result.id(), actualProvider);

            if (actualProvider.equals(requestedProvider)) source.sendSuccess(() -> Component.literal(
                    "§a[ARS] Applied skin '" + result.name() + "' from source: " + actualProvider), false);
            else source.sendSuccess(() -> Component.literal("§e[ARS] No skin available for '" + requestedProvider +
                    "', used an alternative source: " + actualProvider), false);}));
        return entity;}

    @Redirect(method = "spawnEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/commands/CommandSourceStack;sendSuccess(Ljava/util/function/Supplier;Z)V"))
    private static void ars$replaceSuccessMessage(
            CommandSourceStack source, Supplier<Component> messageSupplier, boolean allowLogging) {
        String provider = ARS_CURRENT_PROVIDER.get(); ARS_CURRENT_PROVIDER.remove();
        if (provider == null) source.sendSuccess(messageSupplier, allowLogging);}

    @Unique private static boolean ars$hasValidProfile(CompoundTag nbt) {
        if (!nbt.contains("profile")) return false;
        Tag profileTag = nbt.get("profile"); if (profileTag instanceof CompoundTag compound) {
            String name = compound.getString("name").orElse("");
            return !name.isBlank() || compound.contains("id");}
        String rawString = nbt.getString("profile").orElse(""); return !rawString.isBlank();
    }
}