package com.astra.gui.lab;

public final class Colors {
    private Colors() {}

    static int fade(int argb, float alpha) {
        return Math.round((argb >>> 24) * Math.clamp(alpha, 0f, 1f)) << 24 | argb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int ca = a >>> shift & 0xFF, cb = b >>> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * t) << shift;
        }
        return out;
    }
}
