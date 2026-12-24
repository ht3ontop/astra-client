package com.astra.styles;

import net.minecraft.resources.Identifier;

/** Small shared bits of the 3D cosmetic models: the white texture and the colour helpers. */
public final class StyleAssets {
    public static final Identifier WHITE = Identifier.fromNamespaceAndPath("astra", "textures/styles/white.png");

    private StyleAssets() {
    }

    /** The tint for coloured parts (halo, ears, blade halo...): Astra's pink. */
    public static int color() {
        return 0xFF5AC8;
    }

    public static int mix(int a, int b, float t) {
        int r = Math.round((float)(a >> 16 & 0xFF) * (1.0f - t) + (float)(b >> 16 & 0xFF) * t);
        int g = Math.round((float)(a >> 8 & 0xFF) * (1.0f - t) + (float)(b >> 8 & 0xFF) * t);
        int bl = Math.round((float)(a & 0xFF) * (1.0f - t) + (float)(b & 0xFF) * t);
        return r << 16 | g << 8 | bl;
    }

    /** Hue 0..1, saturation 0..1, value 0..1 to 0xRRGGBB. */
    public static int hsv(float h, float s, float v) {
        return java.awt.Color.HSBtoRGB(h - (float)Math.floor(h), s, v) & 0xFFFFFF;
    }
}
