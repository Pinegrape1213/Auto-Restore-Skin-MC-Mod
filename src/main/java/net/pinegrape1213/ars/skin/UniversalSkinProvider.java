package net.pinegrape1213.ars.skin;

import com.mojang.authlib.GameProfile;

import java.util.UUID;

public final class UniversalSkinProvider {

    private UniversalSkinProvider() {}

    public static SkinResult findSkinByProvider(GameProfile profile, String provider) {
        if (provider == null || provider.isBlank()) return findSkin(profile);
        return switch (provider.trim().toLowerCase()) {
            case "ely" -> findElySkin(profile);
            case "tlauncher" -> findTLSkin(profile);
            default -> findSkin(profile);
        };
    }

    public static SkinResult findSkin(GameProfile profile) {
        if (profile == null) return SkinResult.noSkin(null, null);
        String name = profile.name(); UUID profileId = profile.id();
        if (name == null || name.isBlank()) return SkinResult.noSkin(name, profileId);
        SkinResult result = mojangResult(name, profileId); if (result.hasSkin() || result.isNoInternet()) return result;
        result = elyResult(name, profileId); if (result.hasSkin() || result.isNoInternet()) return result;
        return tlauncherResult(name, profileId);
    }

    public static SkinResult findElySkin(GameProfile profile) {
        if (profile == null) return SkinResult.noSkin(null, null);
        String name = profile.name(); UUID profileId = profile.id();
        if (name == null || name.isBlank()) return SkinResult.noSkin(name, profileId);
        SkinResult result = elyResult(name, profileId); if (result.hasSkin() || result.isNoInternet()) return result;
        result = mojangResult(name, profileId); if (result.hasSkin() || result.isNoInternet()) return result;
        return tlauncherResult(name, profileId);
    }

    public static SkinResult findTLSkin(GameProfile profile) {
        if (profile == null) return SkinResult.noSkin(null, null);
        String name = profile.name(); UUID profileId = profile.id();
        if (name == null || name.isBlank()) return SkinResult.noSkin(name, profileId);
        SkinResult result = tlauncherResult(name, profileId); if (result.hasSkin() || result.isNoInternet()) return result;
        result = mojangResult(name, profileId); if (result.hasSkin() || result.isNoInternet()) return result;
        return elyResult(name, profileId);
    }

    private static SkinResult mojangResult(String name, UUID id) {
        MojangLookup mojang = MojangProvider.getSkin(name);
        if (mojang == null) return SkinResult.noSkin(name, id);
        if ("NoInternet".equalsIgnoreCase(mojang.skinUrl())) return SkinResult.noInternetResult(name, id);
        return isValidMojang(mojang, name) ? new SkinResult(mojang.canonicalName(), mojang.uuid(), mojang.skinUrl(),
                emptyToNull(mojang.capeUrl()), null, SkinStatus.MINECRAFT_SKIN) : SkinResult.noSkin(name, id);
    }

    private static boolean isValidMojang(MojangLookup lookup, String requestedName) {
        if (lookup == null) return false;
        if (!hasUrl(lookup.skinUrl())) return false;
        if (lookup.canonicalName() == null || requestedName == null) return false;
        return lookup.canonicalName().equals(requestedName);
    }

    private static SkinResult elyResult(String name, UUID id) {
        String elySkin = ElyByProvider.getSkin(name);
        if ("NoInternet".equalsIgnoreCase(elySkin)) return SkinResult.noInternetResult(name, id);
        return hasUrl(elySkin) ? new SkinResult(name, id, elySkin, null, null, SkinStatus.ELY_SKIN)
                : SkinResult.noSkin(name, id);
    }

    private static SkinResult tlauncherResult(String name, UUID id) {
        String tlauncherSkin = TLauncherProvider.getSkin(name);
        return "NoInternet".equalsIgnoreCase(tlauncherSkin) ? SkinResult.noInternetResult(name, id)
                : (hasUrl(tlauncherSkin) ? new SkinResult(
                name, id, tlauncherSkin, emptyToNull(TLauncherProvider.getCape(name)),
                null, SkinStatus.TLAUNCHER_SKIN) : SkinResult.noSkin(name, id));
    }

    public static boolean hasUrl(String value) {
        return value != null && !value.isBlank();
    }

    public static String emptyToNull(String value) {
        return hasUrl(value) ? value : null;
    }

    public static SkinStatus getSkinStatusFromUrl(String url) {
        if (!hasUrl(url)) return SkinStatus.NO_SKIN;
        if (MojangProvider.isMojangFromUrl(url)) return SkinStatus.MINECRAFT_SKIN;
        if (ElyByProvider.isElyUrlSkin(url)) return SkinStatus.ELY_SKIN;
        if (TLauncherProvider.isTlauncherUrlSkin(url)) return SkinStatus.TLAUNCHER_SKIN;
        return SkinStatus.CUSTOM_URL_SKIN;
    }
}