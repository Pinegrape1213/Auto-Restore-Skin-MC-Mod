package net.pinegrape1213.ars.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.pinegrape1213.ars.player.ArsPlayerIdentity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class) public class ServerPlayerMixin implements ArsPlayerIdentity {

	@Unique private String arsIdentity = "";

	@Override public String getArsIdentity() {return arsIdentity;}

	@Override public void setArsIdentity(String identity) {arsIdentity = identity == null ? "" : identity;}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void ars$readAdditionalSaveData(ValueInput input, CallbackInfo info) {
		arsIdentity = input.getString("ars_identity").orElse("");}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void ars$addAdditionalSaveData(ValueOutput output, CallbackInfo info) {
		if (!arsIdentity.isEmpty()) output.putString("ars_identity", arsIdentity);}
}