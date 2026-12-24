package com.astra;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/**
 * Renders: Astra's own looks for players and your hands. Every look is a few translucent / additive /
 * wireframe copies of the model in an animated colour; the pipelines are Astra's own (no Minecraft
 * shader is replaced, so Sodium / Iris keep working). Only static settings and the clock are read
 * and nothing is allocated per frame.
 */
public final class Looks {
   public static final String[] PLAYER_STYLES = {"Outline", "Soft aura", "Chams", "Pulse", "Rainbow", "Gradient", "Wireframe", "Rim light", "Hologram", "Galaxy", "Energy", "Ghost"};
   public static final String[] HAND_STYLES = {"Chams", "Pulse", "Rainbow", "Gradient", "Wireframe", "Rim light", "Soft aura", "Hologram", "Galaxy", "Energy", "Ghost"};
   public static final int OUTLINE = 0;
   public static final int AURA = 1;
   public static final int CHAMS = 2;
   public static final int PULSE = 3;
   public static final int RAINBOW = 4;
   public static final int GRADIENT = 5;
   public static final int WIRE = 6;
   public static final int RIM = 7;
   public static final int HOLO = 8;
   public static final int GALAXY = 9;
   public static final int ENERGY = 10;
   public static final int GHOST = 11;
   /** Hand style index -> the matching player style. */
   public static final int[] HAND_TO_PLAYER = {CHAMS, PULSE, RAINBOW, GRADIENT, WIRE, RIM, AURA, HOLO, GALAXY, ENERGY, GHOST};

   private static RenderType fillX;
   /** Look textures drawn as light: [kind * 2 + through]. */
   private static final RenderType[] GLOW = new RenderType[40];

   private Looks() {
   }

   // --- render types (render thread only) ---------------------------------------------------------

   private static RenderType fill(boolean through) {
      if (!through) {
         return RenderTypes.entityTranslucent(SongPanel.white());
      }

      if (fillX == null) {
         RenderPipeline pipe = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET).withLocation("pipeline/astra_fill_x")
            .withShaderDefine("ALPHA_CUTOUT", 0.1F).withShaderDefine("PER_FACE_LIGHTING").withSampler("Sampler1").withCull(false).withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withBlend(BlendFunction.TRANSLUCENT).build();
         fillX = RenderType.create("astra_fill_x", RenderSetup.builder(pipe).withTexture("Sampler0", SongPanel.white()).useLightmap().useOverlay().sortOnUpload().createRenderSetup());
      }

      return fillX;
   }

   /**
    * A look texture (LookTex) added on top like light: texture alpha x colour alpha is how strong, with no hard
    * cut-out, so soft edges stay soft. Only the faces turned to you are drawn (clean lines, no doubled back edges),
    * and only where the player is in sight unless "See through walls" is on.
    */
   private static RenderType glow(int kind, boolean through, int c1, int c2) {
      net.minecraft.resources.Identifier tex = LookTex.get(kind, c1, c2);
      int key = kind * 2 + (through ? 1 : 0);
      if (GLOW[key] == null) {
         String name = "look" + kind + (through ? "_x" : "");
         RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET).withLocation("pipeline/astra_" + name)
            .withShaderDefine("EMISSIVE").withShaderDefine("NO_OVERLAY").withShaderDefine("NO_CARDINAL_LIGHTING")
            .withSampler("Sampler1").withCull(true).withDepthWrite(false).withBlend(BlendFunction.LIGHTNING);
         if (through) {
            b = b.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST);
         }

         GLOW[key] = RenderType.create("astra_" + name, RenderSetup.builder(b.build()).withTexture("Sampler0", tex).useLightmap().useOverlay().sortOnUpload().createRenderSetup());
      }

      return GLOW[key];
   }

   // --- colours -----------------------------------------------------------------------------------

   /** Seconds on the animation clock, sped up by the speed setting (1-10). */
   private static float clock(int speed, float phase) {
      return (System.currentTimeMillis() % 3_600_000L) / 1000.0F * (0.12F * speed) + phase;
   }

   private static float wave(float t) {
      return 0.5F + 0.5F * Mth.sin(t * Mth.TWO_PI);
   }

   private static int lerp(int a, int b, float k) {
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * k);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * k);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * k);
      return r << 16 | g << 8 | bl;
   }

   /** The colour of a style right now (RGB). {@code phase} spreads the animation between players. */
   private static int tint(int style, int c1, int c2, int speed, float phase) {
      return switch (style) {
         case RAINBOW -> Mth.hsvToRgb(Mth.frac(clock(speed, phase)), 0.72F, 1.0F);
         case GRADIENT, RIM -> lerp(c1, c2, wave(clock(speed, phase)));
         default -> c1 & 0xFFFFFF;
      };
   }

   /** Renders: is this player left out (too far away, or a teammate)? */
   public static boolean skip(net.minecraft.world.entity.Entity e) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || e == mc.player) {
         return false;
      }

      if (Effects.glowDistance > 0 && e.distanceToSqr(mc.player) > (double)Effects.glowDistance * Effects.glowDistance) {
         return true;
      }

      return Effects.glowSkipTeam && e.isAlliedTo(mc.player);
   }

   /** The outline colour of a player (vanilla outline, colour from Entity.getTeamColor). */
   public static int outline(int entityId) {
      int style = Effects.glowStyle;
      int c1 = Effects.glowColor;
      int c2 = Effects.glowColor2;
      return switch (style) {
         case CHAMS -> c2 & 0xFFFFFF;
         case PULSE, RAINBOW, GRADIENT, WIRE, RIM -> tint(style, c1, c2, Effects.glowSpeed, entityId * 0.173F);
         default -> c1 & 0xFFFFFF;
      };
   }

   /** Does the look put Minecraft's own (thick, flat) outline around players too? Only when switched on: the looks draw their own clean edges. */
   public static boolean wantsOutline() {
      return Effects.glowOutline && Effects.glowStyle != AURA;
   }

   /** Additive light: a darker colour is a fainter glow. */
   private static int light(int rgb, float k) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      return 0xFF000000 | (int)((rgb >> 16 & 255) * k) << 16 | (int)((rgb >> 8 & 255) * k) << 8 | (int)((rgb & 255) * k);
   }

   private static int argb(int rgb, float alpha) {
      return Math.round(Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   // --- players -----------------------------------------------------------------------------------

   /** One shell to draw: how much bigger than the player, what type, what colour, in which order. */
   public interface Shells {
      void draw(float grow, RenderType type, int argb, int order);
   }

   /** Works out the shells of a player style and calls {@code out} once per shell. */
   public static void playerShells(int style, int entityId, Shells out) {
      int c1 = Effects.glowColor & 0xFFFFFF;
      int c2 = Effects.glowColor2 & 0xFFFFFF;
      shells(style, c1, c2, false, Effects.glowThickness, Effects.glowSpeed, Effects.glowIntensity / 100.0F, Effects.glowFill / 100.0F,
         Effects.glowSeeThrough, entityId * 0.173F, out);
   }

   /**
    * Every look: a few shells around the model, each with a look texture. The edges of each part carry the light
    * (thin lines, soft rims), the middles stay clear, so the player's skin still shows and nothing is a flat block.
    * {@code mono}: one flat colour pair (no texture with baked-in colours).
    */
   private static void shells(int style, int c1, int c2, boolean mono, int lvl, int speed, float k, float fillPct, boolean x, float phase, Shells out) {
      float fill = Math.min(1.0F, fillPct * k);
      float t = clock(speed, phase);
      switch (style) {
         case OUTLINE -> {
            // a crisp thin line round every part and a faint soft halo just outside it
            out.draw(0.04F + 0.008F * lvl, glow(LookTex.LINES, x, c1, c2), argb(c1, k), 3);
            out.draw(0.08F + 0.05F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c1, 0.28F * k), 4);
         }
         case AURA -> {
            float pulse = 0.8F + 0.2F * Mth.sin(t * Mth.TWO_PI * 0.5F);
            out.draw(0.05F + 0.03F * lvl, glow(LookTex.SOFT, x, c1, c2), argb(c1, 0.5F * pulse * k), 2);
            out.draw(0.14F + 0.11F * lvl, glow(LookTex.SOFT, x, c1, c2), argb(lerp(c1, c2, 0.3F), 0.3F * pulse * k), 3);
            out.draw(0.28F + 0.24F * lvl, glow(LookTex.RIM, x, c1, c2), argb(lerp(c1, c2, 0.65F), 0.18F * pulse * k), 4);
         }
         case CHAMS -> {
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c1, fill), 2);
            }

            out.draw(0.05F, glow(LookTex.LINES, x, c1, c2), argb(c2, 0.95F * k), 3);
            out.draw(0.06F + 0.04F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c2, 0.18F * k), 4);
         }
         case PULSE -> {
            float w = 0.35F + 0.65F * wave(t);
            int c = lerp(c1, c2, 1.0F - w);
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c, fill * 0.6F * w), 2);
            }

            out.draw(0.05F, glow(LookTex.PULSE, x, c1, c2), argb(c, (0.6F + 0.4F * w) * k), 3);
            out.draw(0.07F + 0.09F * lvl * w, glow(LookTex.RIM, x, c1, c2), argb(c, 0.4F * w * k), 4);
         }
         case RAINBOW -> {
            int c = tint(RAINBOW, c1, c2, speed, phase);
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c, fill * 0.5F), 2);
            }

            out.draw(0.05F, glow(LookTex.RAINBOW, x, c1, c2), argb(0xFFFFFF, k), 3);
            out.draw(0.07F + 0.06F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c, 0.28F * k), 4);
         }
         case GRADIENT -> {
            int c = lerp(c1, c2, wave(t));
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c, fill * 0.5F), 2);
            }

            if (mono) {
               out.draw(0.05F, glow(LookTex.LINES, x, c1, c2), argb(c1, k), 3);
            } else {
               out.draw(0.05F, glow(LookTex.GRADIENT, x, c1, c2), argb(0xFFFFFF, k), 3);
            }

            out.draw(0.07F + 0.06F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c, 0.28F * k), 4);
         }
         case WIRE -> {
            out.draw(0.03F + 0.012F * lvl, glow(LookTex.GRID, x, c1, c2), argb(c1, Math.min(1.0F, (0.65F + 0.35F * fill) * k)), 3);
            out.draw(0.07F + 0.04F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c2, 0.14F * k), 4);
         }
         case RIM -> {
            int c = tint(RIM, c1, c2, speed, phase);
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c, fill * 0.3F), 2);
            }

            out.draw(0.04F, glow(LookTex.RIM, x, c1, c2), argb(c, 0.95F * k), 3);
            out.draw(0.08F + 0.06F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c, 0.4F * k), 4);
            out.draw(0.16F + 0.14F * lvl, glow(LookTex.SOFT, x, c1, c2), argb(c, 0.12F * k), 5);
         }
         case HOLO -> {
            float flicker = 0.88F + 0.12F * Mth.sin(t * 37.0F);
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c1, fill * 0.35F), 2);
            }

            out.draw(0.045F, glow(LookTex.HOLO, x, c1, c2), argb(c1, flicker * k), 3);
            out.draw(0.08F + 0.05F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c2, 0.2F * k), 4);
         }
         case GALAXY -> {
            out.draw(0.03F, fill(x), argb(lerp(c1, 0x05030F, 0.8F), Math.max(0.6F, fill) * Math.min(1.0F, k)), 2);
            out.draw(0.045F, glow(LookTex.STARS, x, c1, c2), argb(lerp(0xFFFFFF, c2, 0.3F), k), 3);
            out.draw(0.07F + 0.06F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c1, 0.38F * k), 4);
         }
         case ENERGY -> {
            int c = lerp(c1, c2, wave(t * 0.5F));
            out.draw(0.045F, glow(LookTex.ENERGY, x, c1, c2), argb(c, k), 2);
            out.draw(0.08F + 0.06F * lvl, glow(LookTex.RIM, x, c1, c2), argb(c2, 0.28F * k), 3);
         }
         case GHOST -> {
            float breath = 0.55F + 0.45F * wave(t * 0.5F);
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c1, fill * breath * 0.7F), 2);
            }

            out.draw(0.04F, glow(LookTex.RIM, x, c1, c2), argb(c1, 0.65F * breath * k), 3);
            // echoes that grow outwards and fade, one after the other
            for (int i = 0; i < 3; i++) {
               float f = Mth.frac(t * 0.6F + i / 3.0F);
               out.draw(0.05F + 0.14F * f * lvl, glow(LookTex.SOFT, x, c1, c2), argb(lerp(c1, c2, f), 0.5F * (1.0F - f) * (1.0F - f) * k), 4 + i);
            }
         }
         default -> {
         }
      }
   }

   // --- hands -------------------------------------------------------------------------------------

   /** Renders: the style on your first-person hand / sleeve (the same looks as on players, a little tighter). */
   public static void hand(PoseStack ms, SubmitNodeCollector q, int light, net.minecraft.client.model.geom.ModelPart arm) {
      if (!Effects.handChams) {
         return;
      }

      int style = HAND_TO_PLAYER[Math.max(0, Math.min(HAND_TO_PLAYER.length - 1, Effects.handStyle))];
      float op = Math.max(5, Math.min(100, Effects.handChamsOpacity)) / 100.0F;
      float k = Effects.handIntensity / 100.0F;
      shells(style, Effects.handChamsColor & 0xFFFFFF, Effects.handColor2 & 0xFFFFFF, false, Effects.handThickness, Effects.handSpeed, k, op, false, 0.0F,
         (grow, type, argb, order) -> {
            if (grow <= 0.035F) {
               solid(ms, q, light, arm, type, argb);
            } else {
               grownType(ms, q, arm, 1.0F + grow * 0.12F, type, argb);
            }
         });
   }

   private static void solid(PoseStack ms, SubmitNodeCollector q, int light, net.minecraft.client.model.geom.ModelPart arm, RenderType type, int argb) {
      q.submitModelPart(arm, ms, type, light, OverlayTexture.NO_OVERLAY, null, argb, null);
   }

   private static void grownType(PoseStack ms, SubmitNodeCollector q, net.minecraft.client.model.geom.ModelPart arm, float scale, RenderType type, int argb) {
      ms.pushPose();
      ms.scale(scale, scale, scale);
      q.submitModelPart(arm, ms, type, 0xF000F0, OverlayTexture.NO_OVERLAY, null, argb, null);
      ms.popPose();
   }
}
