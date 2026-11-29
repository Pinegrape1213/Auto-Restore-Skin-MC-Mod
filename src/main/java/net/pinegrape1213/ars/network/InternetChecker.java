package net.pinegrape1213.ars.network;

import java.net.InetSocketAddress;
import java.net.Socket;

public class InternetChecker {
    /*
     * ============================================================
     * Internet Check
     * ============================================================
     */

    public static boolean hasInternet() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("1.1.1.1", 443), 3000); return true;
        } catch (Exception ignored) {return false;}
    }
}
