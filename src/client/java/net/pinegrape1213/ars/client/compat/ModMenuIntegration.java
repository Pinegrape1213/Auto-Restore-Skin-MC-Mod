package net.pinegrape1213.ars.client.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.pinegrape1213.ars.client.ARSClient;
import net.pinegrape1213.ars.client.gui.settings.SettingsScreen;

public class ModMenuIntegration implements ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new SettingsScreen(parent, ARSClient.getModUpdateManager());}
}