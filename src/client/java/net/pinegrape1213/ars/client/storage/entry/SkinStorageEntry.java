package net.pinegrape1213.ars.client.storage.entry;

import net.pinegrape1213.ars.client.storage.io.SkinStorageIO;
import net.pinegrape1213.ars.skin.SkinStatus;

public class SkinStorageEntry {
    public String skinName = "";
    public String skinUrl = "";
    public SkinStatus status = SkinStatus.NO_SKIN;
    public boolean favorite = false;
    public byte[] image = new byte[0];
    public String verify = "";
    public boolean same(SkinStorageEntry other) {
        if (other == null) return false;
        return SkinStorageIO.safe(skinUrl).equals(SkinStorageIO.safe(other.skinUrl))
                && SkinStorageIO.safe(skinName).equals(SkinStorageIO.safe(other.skinName))
                && favorite == other.favorite && java.util.Arrays.equals(image, other.image);
    }
}
