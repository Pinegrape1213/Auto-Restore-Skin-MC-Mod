package net.pinegrape1213.ars.client.client;

import net.minecraft.client.Minecraft;

import net.pinegrape1213.ars.client.gui.common.ViewMode;
import net.pinegrape1213.ars.skin.SkinResult;
import net.pinegrape1213.ars.skin.SkinStatus;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientSkinManager {
    private static int version; private static ViewMode viewMode = ViewMode.LOG;
    private static final Map<String, SkinResult> PLAYERS = new ConcurrentHashMap<>();
    private static final Map<String, SkinStatus> STATUS = new ConcurrentHashMap<>();

    private ClientSkinManager() {}

    public static boolean isServerSkinCache() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getCurrentServer() != null || (mc.getConnection() != null && !mc.hasSingleplayerServer());}

    //========================================================
    // View
    //========================================================

    public static void setViewMode(ViewMode mode) {if (mode != null) viewMode = mode;}

    public static ViewMode getViewMode() {return viewMode;}

    public static boolean isLogView() {return viewMode == ViewMode.LOG;}

    public static boolean isWorldView() {return viewMode == ViewMode.WORLD;}

    public static boolean isStorageView() {return viewMode == ViewMode.SKINS;}

    //========================================================
    // Player
    //========================================================

    public static void setPlayer(String player, SkinResult result) {
        if (player == null || result == null) return;
        SkinResult old = PLAYERS.put(player, result); STATUS.put(player, result.status());
        if (old != result) version++;}

    public static SkinResult get(String player) {return PLAYERS.get(player);}

    public static Map<String, SkinResult> getAll() {return PLAYERS;}

    //========================================================
    // Status
    //========================================================

    public static void setStatus(String player, SkinStatus status) {
        if (player == null || status == null) return;
        SkinStatus old = STATUS.put(player, status);
        if (old != status) version++;}

    public static SkinStatus getStatus(String player) {
        SkinStatus status = STATUS.get(player); return status == null ? SkinStatus.NO_SKIN : status;
    }

    //========================================================
    // Remove
    //========================================================

    public static void remove(String player) {
        if (PLAYERS.remove(player) != null) version++;
        STATUS.remove(player);}

    public static void clearLog() {
        if (PLAYERS.isEmpty() && STATUS.isEmpty()) return;
        PLAYERS.clear(); STATUS.clear(); version++;}

    public static int getVersion() {return version;}
}