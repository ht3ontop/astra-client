package com.astra.studio.cosmetic;

import java.awt.Color;
import java.util.List;
import com.astra.studio.ui.Lang;
import net.minecraft.util.Mth;

public final class OwnFx {
   public static final int COUNT = 7;

   private OwnFx() {
   }

   public static String label(int fx) {
      return switch (fx) {
         case 1 -> Lang.t("Shine", "Glanz");
         case 2 -> Lang.t("Sparkle", "Funkeln");
         case 3 -> Lang.t("Embers", "Glut");
         case 4 -> Lang.t("Snow", "Schnee");
         case 5 -> Lang.t("Glow", "Leuchten");
         case 6 -> Lang.t("Rainbow", "Regenbogen");
         default -> Lang.t("None", "Keine");
      };
   }

   static void set(String id, int fx, ArtCapes.Art art, int accent) {
      CapeFx.forget(id);
      int[] pal = new int[]{accent | 0xFF000000, -1, -34274, -8054};
      switch (fx) {
         case 1:
            CapeFx.add(id, accent, pal, List.of(new CapeFx.Layer(full(art), false, (u, v, t, p, uv) -> {
               float s = CapeFx.sweep(u * 0.6F + v * 0.4F, t, 4.0F, 1.6F, 0.11F);
               return Auras.lit(Auras.mix(p[0], p[1], 0.3F + 0.6F * s), 0.75F * s);
            }, 3)));
            break;
         case 2:
            CapeFx.add(id, accent, pal, List.of(), CapeFx.twinkle(16, 91, 1.2F, 0.0F, 1.0F, 0));
            break;
         case 3:
            CapeFx.add(id, accent, pal, List.of(), CapeFx.drift(26, 92, 0.42F, 0.16F, 0.05F, 3, 2, 0.95F));
            break;
         case 4:
            CapeFx.add(id, accent, pal, List.of(), CapeFx.drift(30, 93, 0.42F, -0.09F, 0.04F, 1, 1, 0.85F));
            break;
         case 5:
            CapeFx.add(
               id,
               accent,
               pal,
               List.of(
                  new CapeFx.Layer(
                     CapeFx.bright(art, 0.35, 1.2), false, (u, v, t, p, uv) -> Auras.lit(p[0], 0.4F + 0.35F * Mth.sin(t * 2.2F - v * 2.0F)), 2
                  )
               )
            );
            break;
         case 6:
            CapeFx.add(
               id,
               accent,
               pal,
               List.of(
                  new CapeFx.Layer(
                     full(art), false, (u, v, t, p, uv) -> Auras.lit(Color.HSBtoRGB(CapeFx.frac(u * 0.35F + v * 0.55F - t * 0.16F), 0.85F, 1.0F), 0.42F), 3
                  )
               )
            );
      }
   }

   private static ArtCapes.Art full(ArtCapes.Art art) {
      return c -> {
         art.paint(c);

         for (int i = 0; i < c.px.length; i++) {
            if (c.px[i] != 0) {
               c.px[i] = -1;
            }
         }
      };
   }
}
