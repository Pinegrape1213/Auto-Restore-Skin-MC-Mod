package net.pinegrape1213.ars.client.storage;

import com.mojang.blaze3d.platform.NativeImage;
import net.pinegrape1213.ars.skin.MinecraftTextureChecker;
import net.pinegrape1213.ars.skin.TextureType;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public final class StorageFileImage {

    private StorageFileImage() {}

    public static TextureType detectType(byte[] png) {
        if (png == null || png.length == 0) return TextureType.UNKNOWN;
        try {BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
            if (image == null) return TextureType.UNKNOWN;
            return MinecraftTextureChecker.detectTextureType(image);
        } catch (Exception ignored) {return TextureType.UNKNOWN;}
    }

    public static boolean isSkin(byte[] png) {return detectType(png) == TextureType.SKIN;}

    public static boolean isCape(byte[] png) {return detectType(png) == TextureType.CAPE;}

    public static boolean isValid(byte[] png) {return detectType(png) != TextureType.UNKNOWN;}

    public static NativeImage toNativeImage(byte[] png) throws IOException {
        return NativeImage.read(new ByteArrayInputStream(png));
    }

    public static boolean canRead(byte[] png) {
        try (NativeImage ignored = toNativeImage(png)) {return true;} catch (Exception ignored) {return false;}
    }

    public static int width(byte[] png) {
        try (NativeImage image = toNativeImage(png)) {return image.getWidth();} catch (Exception ignored) {return -1;}
    }

    public static int height(byte[] png) {
        try (NativeImage image = toNativeImage(png)) {return image.getHeight();} catch (Exception ignored) {return -1;}
    }

    public static boolean isSlim(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) return false;
        try (NativeImage image = toNativeImage(imageBytes)) {
            if (image == null || image.getWidth() != 64 || image.getHeight() != 64) return false;
            int[] slimPixels = {image.getPixel(54, 20), image.getPixel(54, 21), image.getPixel(54, 22)};
            for (int pixel : slimPixels) {
                int alpha = (pixel >> 24) & 0xFF;
                if (alpha != 0) return false;}
            return true;} catch (Exception ignored) {return false;}
    }
}