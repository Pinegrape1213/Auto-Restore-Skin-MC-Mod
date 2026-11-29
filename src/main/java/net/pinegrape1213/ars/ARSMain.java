package net.pinegrape1213.ars;

import net.fabricmc.api.ModInitializer;

import net.pinegrape1213.ars.network.MannequinIdentityNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ARSMain implements ModInitializer {

	public static final String MOD_ID = "auto-restore-skin-pinegrape1213";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override public void onInitialize() {
		LOGGER.info("[ARS] Initializing");
		MannequinIdentityNetworking.register();
		LOGGER.info("[ARS] Skin events registered");
	}
}