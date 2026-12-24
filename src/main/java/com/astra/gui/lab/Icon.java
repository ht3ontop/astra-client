package com.astra.gui.lab;

import java.util.ArrayList;
import java.util.List;

/**
 * Line icons on a 24 x 24 grid. Path commands (all absolute): M x y, L x y, Z,
 * Q cx cy x y (quadratic curve), O cx cy r (circle), A cx cy r from to (arc in degrees,
 * 0 = right, 90 = down), R x y w h r (rounded rectangle).
 */
public enum Icon {
    USERS("O9 8.5 3.5 M2.5 20 Q2.5 14 9 14 Q15.5 14 15.5 20 M15.5 5.2 Q19 5.6 19 8.8 Q19 12 15.5 12.3 M17.2 14.3 Q21.5 15.2 21.5 20"),
    SPARKLE("M11 3 Q12 10 19 12 Q12 14 11 21 Q10 14 3 12 Q10 10 11 3 Z M19 2.5 L19 7 M16.8 4.8 L21.2 4.8"),
    BACK("M14.5 5.5 L8 12 L14.5 18.5"),
    NEXT("M9.5 5.5 L16 12 L9.5 18.5"),
    PLUS("M12 5 L12 19 M5 12 L19 12"),
    LOGO("M12 2.5 L21.5 12 L12 21.5 L2.5 12 Z M12 8 L16 12 L12 16 L8 12 Z"),
    GRID("R3.5 3.5 7 7 1.8 R13.5 3.5 7 7 1.8 R3.5 13.5 7 7 1.8 R13.5 13.5 7 7 1.8"),
    MONITOR("R2.5 4 19 13 2.5 M8.5 20.5 L15.5 20.5 M12 17 L12 20.5"),
    USER("O12 8 4 M4.5 20.5 Q4.5 14.5 12 14.5 Q19.5 14.5 19.5 20.5"),
    SHIRT("M8.5 3.5 L3 7 L5 11 L7.5 10 L7.5 20.5 L16.5 20.5 L16.5 10 L19 11 L21 7 L15.5 3.5 Q12 7.5 8.5 3.5 Z"),
    SLIDERS("M3 7 L12 7 M18 7 L21 7 O15 7 2.7 M3 17 L6 17 M12 17 L21 17 O9 17 2.7"),
    GAMEPAD("M7.5 6 L16.5 6 Q20 6 21 11 Q22.3 18.5 19.5 18.5 Q17.8 18.5 15.5 15 L8.5 15 Q6.2 18.5 4.5 18.5 Q1.7 18.5 3 11 Q4 6 7.5 6 Z M6.8 10.5 L10.2 10.5 M8.5 8.8 L8.5 12.2 M15.5 11.8 L15.5 11.81 M17.7 9.3 L17.7 9.31"),
    CLOSE("M6 6 L18 18 M18 6 L6 18"),
    CHEVRON("M6 9.5 L12 15.5 L18 9.5"),
    CHECK("M5 12.5 L10 17.5 L19.5 7"),
    SEARCH("O10.5 10.5 6.5 M15.4 15.4 L20.5 20.5"),
    SWORD("M20.5 3.5 L20.5 7.5 L10.5 17.5 L6.5 13.5 L16.5 3.5 Z M5 12 L12 19 M8.2 15.8 L3.5 20.5"),
    WIND("M3 9 L13 9 A13 6 3 90 -135 M3 13 L18 13 A18 16 3 -90 135 M3 17 L10 17"),
    EYE("M2 12 Q6.5 5 12 5 Q17.5 5 22 12 Q17.5 19 12 19 Q6.5 19 2 12 Z O12 12 3"),
    WRENCH("M14 7 L17.5 3.6 Q13 2 10.6 5 Q9 7.4 10 10 L3.6 16.4 Q2.6 18.4 4.1 19.9 Q5.6 21.4 7.6 20.4 L14 14 Q16.6 15 19 13.4 Q22 11 20.4 6.5 L17 10 L14.6 9.4 Z"),
    TARGET("O12 12 9 O12 12 4.5 M12 12 L12 12.01"),
    CROSSHAIR("O12 12 7.5 M12 2 L12 7 M12 17 L12 22 M2 12 L7 12 M17 12 L22 12"),
    SHIELD("M12 2.8 L20 5.8 L20 11.5 Q20 18 12 21.3 Q4 18 4 11.5 L4 5.8 Z"),
    BOLT("M13 2.5 L4.5 13.5 L11 13.5 L10.5 21.5 L19.5 10.5 L13 10.5 Z"),
    HEART("M12 20.5 Q3 14.5 3 8.8 Q3 4 7.4 4 Q10.4 4 12 7 Q13.6 4 16.6 4 Q21 4 21 8.8 Q21 14.5 12 20.5 Z"),
    CLOCK("O12 12 9 M12 7 L12 12 L15.5 14"),
    COMPASS("O12 12 9 M16 8 L13.8 13.8 L8 16 L10.2 10.2 Z"),
    SUN("O12 12 4 M12 2.5 L12 4.5 M12 19.5 L12 21.5 M2.5 12 L4.5 12 M19.5 12 L21.5 12 M5.3 5.3 L6.7 6.7 M17.3 17.3 L18.7 18.7 M5.3 18.7 L6.7 17.3 M17.3 6.7 L18.7 5.3"),
    CLOUD("M7 18.5 Q2.5 18.5 2.5 14.5 Q2.5 11 6 10.5 Q7 5.5 12 5.5 Q16.8 5.5 17.6 10.3 Q21.5 10.6 21.5 14.4 Q21.5 18.5 17 18.5 Z"),
    CUBE("M12 2.8 L20 7.3 L20 16.7 L12 21.2 L4 16.7 L4 7.3 Z M4 7.3 L12 11.8 L20 7.3 M12 11.8 L12 21.2"),
    CHAT("M5.5 4 L18.5 4 Q21 4 21 6.5 L21 14 Q21 16.5 18.5 16.5 L11 16.5 L6.5 20.5 L6.5 16.5 L5.5 16.5 Q3 16.5 3 14 L3 6.5 Q3 4 5.5 4 Z"),
    MAP("M3 6 L9 3.5 L15 6.5 L21 4 L21 18 L15 20.5 L9 17.5 L3 20 Z M9 3.5 L9 17.5 M15 6.5 L15 20.5"),
    FLAME("M12 2.5 Q13 6.5 16 9 Q19 11.8 19 15 Q19 21.5 12 21.5 Q5 21.5 5 15 Q5 11.5 8 9 Q8.5 11.5 10 12 Q12.6 8 12 2.5 Z"),
    KEY("O8 15.5 4.5 M11.3 12.3 L20 3.5 M16 7.5 L19 10.5"),
    LAYERS("M12 3 L21 8 L12 13 L3 8 Z M3 12.3 L12 17.3 L21 12.3 M3 16.3 L12 21.3 L21 16.3"),
    CAMERA("M8 6.5 L9.5 4 L14.5 4 L16 6.5 L19 6.5 Q21.5 6.5 21.5 9 L21.5 17 Q21.5 19.5 19 19.5 L5 19.5 Q2.5 19.5 2.5 17 L2.5 9 Q2.5 6.5 5 6.5 Z O12 12.8 3.7"),
    NOTE("O6.5 18 3 O17.5 16 3 M9.5 18 L9.5 5.5 L20.5 3.5 L20.5 16"),
    PALETTE("M12 3 Q21 3 21 11 Q21 15 17 15 L15 15 Q13 15 13.5 17.5 Q14 21 11.5 21 Q3 20.5 3 12 Q3 3 12 3 Z M7.5 11.5 L7.5 11.51 M11 7.5 L11 7.51 M16 9 L16 9.01"),
    GLOBE("O12 12 9 M3 12 L21 12 M12 3 Q7.5 7.5 7.5 12 Q7.5 16.5 12 21 M12 3 Q16.5 7.5 16.5 12 Q16.5 16.5 12 21"),
    BELL("M4.5 17 Q6.5 14.5 6.5 10 Q6.5 4 12 4 Q17.5 4 17.5 10 Q17.5 14.5 19.5 17 Z M10 20.5 Q12 21.8 14 20.5"),
    LOCK("R4.5 10.5 15 10.5 2.5 M8 10.5 L8 8 A12 8 4 180 360 M16 8 L16 10.5"),
    KEYBOARD("R2.5 6 19 12.5 2.5 M6.5 10 L6.5 10.01 M10.2 10 L10.2 10.01 M13.8 10 L13.8 10.01 M17.5 10 L17.5 10.01 M8 14.5 L16 14.5"),
    FEATHER("M4 20 L14 10 M8.5 15.5 L8.5 10.5 L14 5 Q18 2 20.5 3.5 Q22 6 19 10 L13.5 15.5 Z"),
    CHART("M4 20 L4 12 M9.3 20 L9.3 7 M14.7 20 L14.7 14 M20 20 L20 4"),
    STAR("M12 3 L14.7 8.8 L21 9.6 L16.4 14 L17.6 20.3 L12 17.2 L6.4 20.3 L7.6 14 L3 9.6 L9.3 8.8 Z"),
    FOLDER("M5 4.5 L9.5 4.5 L12 7.5 L19 7.5 Q21.5 7.5 21.5 10 L21.5 17 Q21.5 19.5 19 19.5 L5 19.5 Q2.5 19.5 2.5 17 L2.5 7 Q2.5 4.5 5 4.5 Z"),
    TOTEM("R7 2.5 10 8 2.5 M9.8 6 L9.8 6.01 M14.2 6 L14.2 6.01 M8.5 10.5 L8.5 20.5 L15.5 20.5 L15.5 10.5 M8.5 13 L3.5 11 L3.5 14.5 L8.5 16 M15.5 13 L20.5 11 L20.5 14.5 L15.5 16"),
    PARTICLES("O6 7 1.8 O16.5 5 1.3 O12 12 2.4 O5.5 17 1.3 O18 15.5 2 O11 19.5 1"),
    TRAIL("M3 20 Q7 12 13 11 Q19 10 21 4 M3 15 Q5 12 8 11 M8 20.5 Q11 16 15 15.5"),
    HUD("R2.5 3.5 19 17 2.5 M5.5 7 L10 7 M5.5 9.5 L8.5 9.5 M14.5 16.5 L18.5 16.5 M16.5 14.5 L16.5 18.5"),
    SKULL("M5 15.5 Q3.5 13 3.5 10.5 Q3.5 3 12 3 Q20.5 3 20.5 10.5 Q20.5 13 19 15.5 L17 16 L17 20 L7 20 L7 16 Z O8.7 10.5 2 O15.3 10.5 2 M10.5 20 L10.5 17.5 M13.5 20 L13.5 17.5"),
    WINGS("M12 9 Q8 3 2.5 4 Q3 10 6 12 Q3.5 13 4 16 Q8 17 12 13 Q16 17 20 16 Q20.5 13 18 12 Q21 10 21.5 4 Q16 3 12 9 Z M12 9 L12 20"),
    TAG("M3 4 L11 4 L20.5 13.5 L13.5 20.5 L4 11 Z O7.8 7.8 1.4"),
    GAUGE("M3.8 17 A12 14 8.5 160 380 M12 14 L16.5 8.5 M12 14 L12 14.01"),
    CHIP("R6 6 12 12 2 R9.5 9.5 5 5 1 M9.5 2.5 L9.5 6 M14.5 2.5 L14.5 6 M9.5 18 L9.5 21.5 M14.5 18 L14.5 21.5 M2.5 9.5 L6 9.5 M2.5 14.5 L6 14.5 M18 9.5 L21.5 9.5 M18 14.5 L21.5 14.5"),
    REFRESH("M19.5 12 A12 12 7.5 0 270 M12 4.5 L9.5 2 M12 4.5 L9.5 7"),
    HAND("M8 12 L8 5 Q8 3.5 9.4 3.5 Q10.8 3.5 10.8 5 L10.8 11 M10.8 9.5 L10.8 3.8 Q10.8 2.5 12.2 2.5 Q13.6 2.5 13.6 3.8 L13.6 11 M13.6 5 Q13.6 3.8 15 3.8 Q16.4 3.8 16.4 5 L16.4 11.5 M16.4 7 Q16.4 6 17.7 6 Q19 6 19 7.5 L19 14 Q19 21 12.5 21 Q8.5 21 6.5 17.5 L3.8 12.5 Q3.3 11 4.6 10.5 Q6 10.2 7 11.5 L8 13"),
    BOOK("M4 4.5 Q8.5 3.5 12 6 Q15.5 3.5 20 4.5 L20 19 Q15.5 18 12 20.5 Q8.5 18 4 19 Z M12 6 L12 20.5"),
    POTION("M9.5 3 L14.5 3 M10.5 3 L10.5 8.5 Q4.5 11 4.5 15.5 Q4.5 21 12 21 Q19.5 21 19.5 15.5 Q19.5 11 13.5 8.5 L13.5 3 M5.5 14.5 L18.5 14.5"),
    ARROW("M4 20 L20 4 M20 4 L14 4.5 M20 4 L19.5 10 M4 20 L4 16.5 M4 20 L7.5 20 M6.5 17.5 L4.5 15.5 M6.5 17.5 L8.5 19.5"),
    PICKAXE("M4 20 L14.5 9.5 M5.5 6.5 Q12 2 18.5 5.5 Q22 12 17.5 18.5 Q16 12 12 10 Q10 7.5 5.5 6.5 Z"),
    DROP("M12 3 Q19 11 19 15 Q19 21 12 21 Q5 21 5 15 Q5 11 12 3 Z"),
    MOON("M15.5 3.5 Q8 4 7.5 12 Q8 19.5 16 20.5 Q12 22 8.5 20 Q3 17 3 12 Q3 6 8.5 4 Q12 2.5 15.5 3.5 Z"),
    CROWN("M3.5 7 L8 12 L12 4.5 L16 12 L20.5 7 L19 18 L5 18 Z M5 20.5 L19 20.5"),
    MOUSE("R6 2.5 12 19 6 M12 2.5 L12 9 M6 9 L18 9"),
    APPLE("M12 7.5 Q8 5 5.5 7 Q2.5 10 4 15 Q6 21 9.5 20.5 Q11 20 12 19.5 Q13 20 14.5 20.5 Q18 21 20 15 Q21.5 10 18.5 7 Q16 5 12 7.5 Z M12 7.5 Q12 4.5 14.5 2.5"),
    CAPE("M7 3.5 L17 3.5 L19.5 20.5 L15.5 19 L12 21 L8.5 19 L4.5 20.5 Z M7 3.5 Q12 6.5 17 3.5"),
    ZOOM("O10.5 10.5 6.5 M15.4 15.4 L20.5 20.5 M8 10.5 L13 10.5 M10.5 8 L10.5 13"),
    TIMER("O12 13.5 7.5 M12 13.5 L12 9.5 M9.5 2.5 L14.5 2.5 M12 2.5 L12 6 M18 6.5 L19.5 5");

    private final List<float[]> lines = new ArrayList<>(); // x0 y0 x1 y1 x2 y2 ...

    Icon(String path) {
        String[] t = path.replaceAll("([A-Z])", " $1 ").trim().split("\\s+");
        List<Float> cur = null;
        int i = 0;
        while (i < t.length) {
            String cmd = t[i++];
            switch (cmd) {
                case "M" -> {
                    end(cur);
                    cur = new ArrayList<>(List.of(num(t[i++]), num(t[i++])));
                }
                case "L" -> {
                    cur.add(num(t[i++]));
                    cur.add(num(t[i++]));
                }
                case "Q" -> {
                    float x0 = cur.get(cur.size() - 2), y0 = cur.getLast();
                    float cx = num(t[i++]), cy = num(t[i++]), x1 = num(t[i++]), y1 = num(t[i++]);
                    for (int s = 1; s <= 14; s++) {
                        float f = s / 14f, g = 1 - f;
                        cur.add(g * g * x0 + 2 * g * f * cx + f * f * x1);
                        cur.add(g * g * y0 + 2 * g * f * cy + f * f * y1);
                    }
                }
                case "Z" -> {
                    float x = cur.get(0), y = cur.get(1);
                    cur.add(x);
                    cur.add(y);
                }
                case "O" -> {
                    end(cur);
                    cur = new ArrayList<>();
                    arc(cur, num(t[i++]), num(t[i++]), num(t[i++]), 0, 360);
                }
                case "A" -> {
                    // continues the current line, so a stroke can run into its curl
                    if (cur == null) cur = new ArrayList<>();
                    arc(cur, num(t[i++]), num(t[i++]), num(t[i++]), num(t[i++]), num(t[i++]));
                }
                case "R" -> {
                    end(cur);
                    cur = new ArrayList<>();
                    float x = num(t[i++]), y = num(t[i++]), w = num(t[i++]), h = num(t[i++]), r = num(t[i++]);
                    arc(cur, x + r, y + r, r, 180, 270);
                    arc(cur, x + w - r, y + r, r, 270, 360);
                    arc(cur, x + w - r, y + h - r, r, 0, 90);
                    arc(cur, x + r, y + h - r, r, 90, 180);
                    cur.add(cur.get(0));
                    cur.add(cur.get(1));
                }
                default -> throw new IllegalStateException(name() + ": unknown command " + cmd);
            }
        }
        end(cur);
    }

    private static float num(String s) {
        return Float.parseFloat(s);
    }

    private static void arc(List<Float> out, float cx, float cy, float r, float from, float to) {
        int steps = Math.max(6, (int) (Math.abs(to - from) / 10));
        for (int s = 0; s <= steps; s++) {
            double a = Math.toRadians(from + (to - from) * s / steps);
            out.add(cx + r * (float) Math.cos(a));
            out.add(cy + r * (float) Math.sin(a));
        }
    }

    private void end(List<Float> cur) {
        if (cur == null) return;
        float[] line = new float[cur.size()];
        for (int k = 0; k < line.length; k++) line[k] = cur.get(k);
        lines.add(line);
    }

    /** Alpha coverage of the icon at px x px pixels; stroke is the line width in grid units. */
    byte[] rasterize(int px, float stroke) {
        byte[] out = new byte[px * px];
        float grid = 24f / px, half = Math.max(stroke / grid, 1f) / 2;
        for (int y = 0; y < px; y++) {
            for (int x = 0; x < px; x++) {
                float gx = (x + 0.5f) * grid, gy = (y + 0.5f) * grid, best = Float.MAX_VALUE;
                for (float[] l : lines) {
                    for (int k = 0; k + 3 < l.length; k += 2) best = Math.min(best, distSq(gx, gy, l[k], l[k + 1], l[k + 2], l[k + 3]));
                }
                float d = (float) Math.sqrt(best) / grid;
                out[y * px + x] = (byte) Math.round(255 * Math.clamp(half - d + 0.5f, 0f, 1f));
            }
        }
        return out;
    }

    private static float distSq(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay, len = dx * dx + dy * dy;
        float t = len == 0 ? 0 : Math.clamp(((px - ax) * dx + (py - ay) * dy) / len, 0f, 1f);
        float ex = px - ax - t * dx, ey = py - ay - t * dy;
        return ex * ex + ey * ey;
    }
}
