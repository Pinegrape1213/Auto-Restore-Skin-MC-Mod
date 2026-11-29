package net.pinegrape1213.ars.client.storage.entry;

import net.pinegrape1213.ars.client.storage.io.SkinStorageIO;
import net.pinegrape1213.ars.skin.SkinStatus;

public class AccountStorageEntry {
    public String playerName = "";
    public String uuid = "";
    public String skinUrl = "";
    public String capeUrl = "";
    public SkinStatus status = SkinStatus.NO_SKIN;
    public byte[] skinImage = new byte[0];
    public byte[] capeImage = new byte[0];
    public String skinName = "Default";
    public String skinStorageUrl = "";
    public byte[] skinStorageImage = new byte[0];
    public SkinStatus skinStatus = SkinStatus.NO_SKIN;
    public String capeName = "Default";
    public String capeStorageUrl = "";
    public byte[] capeStorageImage = new byte[0];
    public String verify = "";
    public boolean same(AccountStorageEntry other) {
        if (other == null) return false;
        return SkinStorageIO.safe(playerName).equals(SkinStorageIO.safe(other.playerName))
                && SkinStorageIO.safe(uuid).equals(SkinStorageIO.safe(other.uuid))
                && SkinStorageIO.safe(skinUrl).equals(SkinStorageIO.safe(other.skinUrl))
                && SkinStorageIO.safe(capeUrl).equals(SkinStorageIO.safe(other.capeUrl))
                && java.util.Arrays.equals(skinImage, other.skinImage)
                && java.util.Arrays.equals(capeImage, other.capeImage)
                && SkinStorageIO.safe(skinName).equals(SkinStorageIO.safe(other.skinName))
                && SkinStorageIO.safe(capeName).equals(SkinStorageIO.safe(other.capeName))
                && SkinStorageIO.safe(skinStorageUrl).equals(SkinStorageIO.safe(other.skinStorageUrl))
                && SkinStorageIO.safe(capeStorageUrl).equals(SkinStorageIO.safe(other.capeStorageUrl))
                && java.util.Arrays.equals(skinStorageImage, other.skinStorageImage)
                && java.util.Arrays.equals(capeStorageImage, other.capeStorageImage);
    }
}
