package com.astra.studio.glow;

import java.util.List;
import java.util.Map;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.perf.FpsSaver;

public final class TrimGlow {
   private static final Map<String, Integer> COLORS = Map.ofEntries(
      Map.entry("amethyst", 10116294),
      Map.entry("copper", 11823181),
      Map.entry("diamond", 7269586),
      Map.entry("emerald", 1155126),
      Map.entry("gold", 14594349),
      Map.entry("iron", 15527148),
      Map.entry("lapis", 4288151),
      Map.entry("netherite", 6445145),
      Map.entry("quartz", 14931140),
      Map.entry("redstone", 9901575),
      Map.entry("resin", 16415242)
   );
   public static boolean flushPending;

   public static boolean active() {
      ModConfig c = ModConfig.get();
      return c.trimGlowOn && c.trimGlow > 0.01F && AccessControl.isAllowed() && !FpsSaver.off("glow");
   }

   public static int passes() {
      float s = ModConfig.get().trimGlow;
      return s > 2.01F ? 3 : (s > 1.01F ? 2 : 1);
   }

   public static int colorFor(String texturePath) {
      String p = texturePath;
      int slash = texturePath.lastIndexOf(47);
      if (slash >= 0) {
         p = texturePath.substring(slash + 1);
      }

      if (p.endsWith(".png")) {
         p = p.substring(0, p.length() - 4);
      }

      if (p.endsWith("_darker")) {
         p = p.substring(0, p.length() - 7);
      }

      Integer c = null;

      for (int i = p.indexOf(95); c == null && i >= 0; i = p.indexOf(95, i + 1)) {
         c = COLORS.get(p.substring(i + 1));
      }

      if (c == null) {
         c = COLORS.get(p);
      }

      if (c == null) {
         return -1;
      } else {
         int r = c >> 16 & 0xFF;
         int g = c >> 8 & 0xFF;
         int b = c & 0xFF;
         int max = Math.max(1, Math.max(r, Math.max(g, b)));
         return 0xFF000000 | r * 255 / max << 16 | g * 255 / max << 8 | b * 255 / max;
      }
   }

   public static int tint(int pass, int color) {
      float s = Math.max(0.0F, Math.min(1.0F, ModConfig.get().trimGlow - pass));
      int r = Math.round((color >> 16 & 0xFF) * s);
      int g = Math.round((color >> 8 & 0xFF) * s);
      int b = Math.round((color & 0xFF) * s);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   public static Object key() {
      return List.of("astrax_trim_glow", ModConfig.get().trimGlow);
   }

   private TrimGlow() {
   }

   public interface TrimLayer {
      boolean astra$hasTrim();
   }

   public interface TrimState {
      boolean astra$hasTrim();
   }
}
