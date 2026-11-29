package net.pinegrape1213.ars.client.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.mt1006.nbtac.api.NBTacAPI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NbtacIntegration {
    private static final Logger LOGGER = LoggerFactory.getLogger("ARS-NBTAC");
    private static final String NBTAC_MOD_ID = "nbtac";

    public static void init() {
        if (!FabricLoader.getInstance().isModLoaded(NBTAC_MOD_ID)) return;
        try {register();} catch (Throwable t) {LOGGER.error("Failed to register NBT Autocomplete suggestions: ", t);}}

    private static void register() {
        String suggestionData = """
                mannequin
                +provider :Enum(ely, mojang, tlauncher)
                """;
        NBTacAPI.addCustomSuggestions("entity", "minecraft", suggestionData, false);
    }
}