package net.pinegrape1213.ars.skin;

import java.util.UUID;

public record SkinResult(String name, UUID id, String skinUrl, String capeUrl, String textures, SkinStatus status) {
    public boolean hasSkin() {return skinUrl != null && !skinUrl.isBlank();}

    public boolean hasCape() {return capeUrl != null && !capeUrl.isBlank();}

    public boolean isNoInternet() {return status==SkinStatus.NO_INTERNET;}

    public static SkinResult noInternetResult(String name, UUID id) {
        return new SkinResult(name, id, null, null, null, SkinStatus.NO_INTERNET);}

    public static SkinResult noSkin(String name, UUID id) {
        return new SkinResult(name, id, null, null, null, SkinStatus.NO_SKIN);}
}