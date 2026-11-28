package net.pinegrape1213.ars.client.storage.entry;

import net.pinegrape1213.ars.client.storage.io.SkinStorageIO;
import net.pinegrape1213.ars.skin.SkinStatus;

public class WorldStorageEntry {
    public String playerName = "";
    public String uuid = "";
    public String skinUrl = "";
    public String capeUrl = "";
    public SkinStatus status = SkinStatus.NO_SKIN;
    public byte[] skinImage = new byte[0];
    public byte[] capeImage = new byte[0];
    public String verify = "";
    public boolean same(WorldStorageEntry other) {
        if (other == null) {
            return false;
        }

        return SkinStorageIO.safe(playerName).equals(SkinStorageIO.safe(other.playerName))
                && SkinStorageIO.safe(uuid).equals(SkinStorageIO.safe(other.uuid))
                && SkinStorageIO.safe(skinUrl).equals(SkinStorageIO.safe(other.skinUrl))
                && SkinStorageIO.safe(capeUrl).equals(SkinStorageIO.safe(other.capeUrl))
                && status == other.status
                && java.util.Arrays.equals(skinImage, other.skinImage)
                && java.util.Arrays.equals(capeImage, other.capeImage);
    }
}
