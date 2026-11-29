package net.pinegrape1213.ars.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.pinegrape1213.ars.identity.MannequinIdentity;
import net.pinegrape1213.ars.network.MannequinIdentityNetworking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(Mannequin.class) public abstract class MannequinProviderMixin {

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void ars$readProvider(ValueInput input, CallbackInfo ci) {
        Mannequin self = (Mannequin) (Object) this;
        String rawProvider = input.getStringOr("provider", "");
        if (rawProvider.isBlank()) return;
        String provider = MannequinIdentityNetworking.normalizeProvider(rawProvider);
        GameProfile partial = self.getProfile() != null ? self.getProfile().partialProfile() : null;
        UUID resolveUuid = (partial != null && partial.id() != null) ? partial.id() : self.getUUID();
        MannequinIdentity.save(self, resolveUuid, provider);
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void ars$writeProvider(ValueOutput output, CallbackInfo ci) {
        Mannequin self = (Mannequin) (Object) this; String provider = MannequinIdentity.getProvider(self);
        if (provider != null && !provider.isBlank()) output.putString("provider", provider);
    }
}