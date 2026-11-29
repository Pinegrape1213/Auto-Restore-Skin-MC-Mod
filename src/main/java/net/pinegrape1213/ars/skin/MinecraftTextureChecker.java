package net.pinegrape1213.ars.skin;

import java.awt.image.BufferedImage;

public final class MinecraftTextureChecker {

    private MinecraftTextureChecker() {}

    public static TextureType detectTextureType(BufferedImage image) {
        if (image == null) return TextureType.UNKNOWN;
        int width = image.getWidth(), height = image.getHeight();
        if (width == 64 && height == 64) return TextureType.SKIN;
        if (width == 64 && height == 32) return detect64x32(image);
        return TextureType.UNKNOWN;}

    private static TextureType detect64x32(BufferedImage image) {
        int outsidePixels = 0;
        for (int y = 0; y < 32; y++) for (int x = 0; x < 64; x++) {
            if (isCapeOrElytraArea(x, y)) continue;
            int alpha = (image.getRGB(x, y) >>> 24) & 0xFF; if (alpha > 10) outsidePixels++;
        }
        if (outsidePixels >= 10) return TextureType.SKIN;
        return TextureType.CAPE;}

    private static boolean isCapeOrElytraArea(int x, int y) {return x >= 0 && x <= 45 && y >= 0 && y <= 21;}
}