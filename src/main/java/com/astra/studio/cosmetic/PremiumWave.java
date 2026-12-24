package com.astra.studio.cosmetic;

import java.util.List;
import net.minecraft.util.Mth;

final class PremiumWave {
   static final String PREFIX = "prem_";

   private PremiumWave() {
   }

   static void register() {
      capes();
      wings();
      Cosmetics.auraDef("prem_aura_gold", "Gold Dust Aura", "Goldstaub-Aura");
      Cosmetics.auraDef("prem_aura_storm", "Storm Aura", "Gewitter-Aura");
      Cosmetics.auraDef("prem_aura_stars", "Star Ring Aura", "Sternenring-Aura");
      Cosmetics.auraDef("prem_aura_comet", "Comet Aura", "Kometen-Aura");
      PremiumPets.register();
   }

   private static void capes() {
      Cosmetics.artCape("prem_cape_gold", "Golden Sun Cape", "Goldsonnen-Cape", -3633110, c -> CapeArt.gold(c, false), true);
      CapeFx.add("prem_cape_gold", -3633110, new int[]{-16310, -3920}, List.of(new CapeFx.Layer(c -> CapeArt.gold(c, true), false, (u, v, t, p, uv) -> {
         float s = CapeFx.sweep(u * 0.55F + v * 0.45F, t, 4.5F, 1.8F, 0.1F);
         return Auras.lit(Auras.mix(p[0], p[1], s), 0.14F + 0.1F * Mth.sin(t * 1.5F - v * 5.0F) + 0.9F * s);
      })), CapeFx.twinkle(14, 11, 1.1F, 0.02F, 0.98F, 1), CapeFx.drift(12, 12, 0.36F, 0.09F, 0.03F, 0, 1, 0.65F));
      Cosmetics.artCape("prem_cape_galaxy", "Spiral Galaxy Cape", "Spiralgalaxie-Cape", -8762144, CapeArt::galaxy, true);
      CapeFx.add("prem_cape_galaxy", -8762144, new int[]{-3632, -4165377, -11886337, -1}, List.of(new CapeFx.Layer(CapeArt::spiral, true, (u, v, t, p, uv) -> {
         float dx = u * 80.0F - 40.0F;
         float dy = v * 128.0F - 50.0F;
         float r = Mth.sqrt(dx * dx + dy * dy);
         turn(dx, dy, -t * 0.4F, 1.0F, uv);
         if (r > 40.0F) {
            return Auras.lit(0, 0.0F);
         } else {
            float f = r / 38.0F;
            int c = f < 0.4F ? Auras.mix(p[0], p[1], f / 0.4F) : Auras.mix(p[1], p[2], Math.min(1.0F, (f - 0.4F) / 0.6F));
            return Auras.lit(c, 0.95F - 0.2F * f);
         }
      })), CapeFx.twinkle(18, 21, 0.9F, 0.0F, 1.0F, 3), CapeFx.shooting(5.5F, 3));
      Cosmetics.artCape("prem_cape_lava", "Living Lava Cape", "Lava-Cape", -2076646, c -> CapeArt.lava(c, false), true);
      CapeFx.add(
         "prem_cape_lava", -2076646, new int[]{-4710906, -34274, -8054}, List.of(new CapeFx.Layer(c -> CapeArt.lava(c, true), false, (u, v, t, p, uv) -> {
            float b = CapeFx.blob(u, v * 1.6F, t);
            uv[0] += 0.006F * Mth.sin(t * 0.7F + v * 9.0F);
            int c = b < 0.5F ? Auras.mix(p[0], p[1], b * 2.0F) : Auras.mix(p[1], p[2], b * 2.0F - 1.0F);
            return Auras.lit(c, (0.2F + 0.8F * b) * (0.6F + 0.4F * v));
         })), CapeFx.drift(26, 31, 0.42F, 0.16F, 0.05F, 2, 1, 0.95F)
      );
      Cosmetics.artCape("prem_cape_ice", "Glacier Cape", "Gletscher-Cape", -9783056, c -> CapeArt.ice(c, false), true);
      CapeFx.add("prem_cape_ice", -9783056, new int[]{-9648908, -2558209, -1}, List.of(new CapeFx.Layer(c -> CapeArt.ice(c, true), false, (u, v, t, p, uv) -> {
         float s = CapeFx.sweep(u * 0.35F + v * 0.65F, t, 5.0F, 2.4F, 0.12F);
         return Auras.lit(Auras.mix(p[0], p[1], s), 0.08F + 0.18F * CapeFx.blob(u, v, t * 0.8F) + 0.8F * s);
      })), CapeFx.drift(30, 41, 0.4F, -0.09F, 0.04F, 1, 2, 0.85F), CapeFx.twinkle(12, 42, 1.1F, 0.0F, 1.0F, 2));
      Cosmetics.artCape("prem_cape_neon", "Neon City Cape", "Neon-Cape", -2606416, c -> CapeArt.neon(c, false), true);
      float horizon = 0.5625F;
      CapeFx.add(
         "prem_cape_neon",
         -2606416,
         new int[]{-53606, -13244161, -1},
         List.of(
            new CapeFx.Layer(
               c -> CapeArt.neon(c, true),
               false,
               (u, v, t, p, uv) -> Auras.lit(
                  Auras.mix(p[0], p[1], 0.5F + 0.5F * Mth.sin(t * 0.9F + v * 5.0F - u * 2.0F)),
                  0.42F + 0.2F * Mth.sin(t * 2.4F + v * 3.0F)
               )
            )
         ),
         new CapeFx.Dust(false, (t, p, out) -> {
            for (int i = 0; i < 8; i++) {
               float f = CapeFx.frac(t * 0.28F + i / 8.0F);
               float v = horizon + (0.995F - horizon) * (float)Math.pow(f, 2.1);
               int c = Auras.lit(Auras.mix(p[0], p[1], 0.5F + 0.5F * Mth.sin(t * 0.9F + v * 5.0F)), 0.15F + 0.85F * f);

               for (int k = 0; k < 3; k++) {
                  out.put(0.26F + k * 0.24F, v, 2.6F, 0.1F + 0.26F * f, 0.0F, c);
               }
            }
         }),
         CapeFx.twinkle(8, 51, 0.8F, 0.0F, 0.4F, 2)
      );
   }

   static void turn(float dx, float dy, float angle, float scale, float[] uv) {
      float c = Mth.cos(angle);
      float s = Mth.sin(angle);
      uv[0] = 0.5F + (dx * c - dy * s) / (80.0F * scale);
      uv[1] = 0.5F + (dx * s + dy * c) / (80.0F * scale);
   }

   private static void wings() {
      Cosmetics.artWings("prem_wings_angel", "Golden Angel Wings", "Goldene Engelsflügel", -1197243, CapeArt::angelWing, false, 0.35F, 0.12F, 0.085F);
      CapeFx.add(
         "prem_wings_angel",
         -1197243,
         new int[]{-14240, -2352},
         List.of(new CapeFx.Layer(CapeFx.bright(CapeArt::angelWing, 0.6, 1.5), false, (u, v, t, p, uv) -> {
            float s = CapeFx.sweep(u * 0.8F + v * 0.2F, t, 3.8F, 1.5F, 0.13F);
            return Auras.lit(Auras.mix(p[0], p[1], s), 0.07F + 0.06F * Mth.sin(t * 1.8F - u * 5.0F) + 0.75F * s);
         }, 2)),
         CapeFx.twinkle(9, 61, 1.1F, 0.05F, 0.75F, 1),
         CapeFx.drift(12, 62, 0.4F, -0.08F, 0.03F, 0, 1, 0.8F)
      );
      ArtCapes.Art dragon = c -> CapeArt.dragonWing(c, -15396851, -12570594, -1525686, -22994, 721, false);
      Cosmetics.artWings("prem_wings_dragon", "Gold Dragon Wings", "Golddrachen-Flügel", -1525686, dragon, false, 0.32F, 0.16F, 0.075F);
      CapeFx.add(
         "prem_wings_dragon",
         -1525686,
         new int[]{-2594288, -18886, -3920},
         List.of(new CapeFx.Layer(c -> CapeArt.dragonWing(c, -15396851, -12570594, -1525686, -22994, 721, true), false, (u, v, t, p, uv) -> {
            float b = CapeFx.blob(u * 0.8F, v * 1.3F, t * 1.2F);
            float s = CapeFx.sweep(u, t, 3.2F, 1.3F, 0.16F);
            return Auras.lit(Auras.mix(Auras.mix(p[0], p[1], b), p[2], s), 0.15F + 0.45F * b + 0.7F * s);
         })),
         CapeFx.drift(16, 72, 0.45F, 0.13F, 0.05F, 2, 0, 0.9F)
      );
      Cosmetics.artWings("prem_wings_shadow", "Shadow Wings", "Schatten-Flügel", -7712528, c -> CapeArt.shadowWing(c, false), false, 0.34F, 0.13F, 0.08F);
      CapeFx.add(
         "prem_wings_shadow",
         -7712528,
         new int[]{-10871072, -5218049, -1521409},
         List.of(new CapeFx.Layer(c -> CapeArt.shadowWing(c, true), false, (u, v, t, p, uv) -> {
            float b = CapeFx.blob(u * 1.4F, v * 1.2F - t * 0.12F, t);
            return Auras.lit(b < 0.6F ? Auras.mix(p[0], p[1], b / 0.6F) : Auras.mix(p[1], p[2], (b - 0.6F) / 0.4F), 0.18F + 0.8F * b * b);
         })),
         CapeFx.drift(18, 82, 0.6F, -0.1F, 0.05F, 0, 1, 0.75F)
      );
   }
}
