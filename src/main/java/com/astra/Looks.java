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
   private static RenderType addNear;
   private static RenderType addX;
   private static RenderType wireNear;
   private static RenderType wireX;

   private Looks() {
   }

   // --- render types (render thread only) ---------------------------------------------------------

   private static RenderPipeline.Builder entity(String name, boolean through) {
      RenderPipeline.Builder b = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET).withLocation("pipeline/astra_" + name)
         .withShaderDefine("ALPHA_CUTOUT", 0.1F).withShaderDefine("PER_FACE_LIGHTING").withSampler("Sampler1").withCull(false).withDepthWrite(false);
      return through ? b.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST) : b;
   }

   private static net.minecraft.resources.Identifier grid;

   /** A 64x64 texture of thin lines every 4 pixels: on the player's skin layout that draws every model cube as a grid. */
   private static net.minecraft.resources.Identifier grid() {
      if (grid == null) {
         com.mojang.blaze3d.platform.NativeImage img = new com.mojang.blaze3d.platform.NativeImage(64, 64, true);
         for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
               com.astra.compat.Gui.setPx(img, x, y, x % 4 == 0 || y % 4 == 0 ? -1 : 0);
            }
         }

         grid = net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "looks_grid");
         Minecraft.getInstance().getTextureManager().register(grid, com.astra.compat.Gui.dynamicTexture("Astra grid", img));
      }

      return grid;
   }

   // --- animated patterns (Hologram, Galaxy, Energy) ----------------------------------------------

   private static final int PATTERNS = 3;
   private static final net.minecraft.resources.Identifier[] PAT_ID = new net.minecraft.resources.Identifier[PATTERNS];
   private static final net.minecraft.client.renderer.texture.DynamicTexture[] PAT_TEX = new net.minecraft.client.renderer.texture.DynamicTexture[PATTERNS];
   private static final long[] PAT_AT = new long[PATTERNS];
   private static final RenderType[] PAT_NEAR = new RenderType[PATTERNS];
   private static final RenderType[] PAT_X = new RenderType[PATTERNS];

   /**
    * A 64x64 white pattern on the skin layout, redrawn at most 20 times a second and only while a style
    * that uses it is on screen (one small upload, nothing per player).
    */
   private static net.minecraft.resources.Identifier pattern(int n) {
      if (PAT_ID[n] == null) {
         PAT_TEX[n] = com.astra.compat.Gui.dynamicTexture("Astra look pattern " + n, 64, 64);
         PAT_ID[n] = net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "looks_pattern_" + n);
         Minecraft.getInstance().getTextureManager().register(PAT_ID[n], PAT_TEX[n]);
      }

      long now = System.currentTimeMillis();
      if (now - PAT_AT[n] >= 50L) {
         PAT_AT[n] = now;
         com.mojang.blaze3d.platform.NativeImage img = PAT_TEX[n].getPixels();
         if (img != null) {
            float t = (now % 3_600_000L) / 1000.0F;
            for (int y = 0; y < 64; y++) {
               for (int x = 0; x < 64; x++) {
                  float a = switch (n) {
                     case 0 -> hologram(x, y, t);
                     case 1 -> stars(x, y, t);
                     default -> energy(x, y, t);
                  };
                  int al = Math.round(Mth.clamp(a, 0.0F, 1.0F) * 255.0F);
                  com.astra.compat.Gui.setPx(img, x, y, al << 24 | 0xFFFFFF);
               }
            }

            PAT_TEX[n].upload();
         }
      }

      return PAT_ID[n];
   }

   private static float hash(int x, int y) {
      int h = x * 374761393 + y * 668265263;
      h = (h ^ h >>> 13) * 1274126177;
      return ((h ^ h >>> 16) & 0xFFFF) / 65535.0F;
   }

   /** Scan lines running down, a brighter sweep, and now and then a glitchy row. */
   private static float hologram(int x, int y, float t) {
      float line = (y + (int)(t * 12.0F)) % 3 == 0 ? 0.85F : 0.18F;
      float sweep = Mth.frac(y / 64.0F - t * 0.35F);
      float glow = sweep > 0.9F ? (sweep - 0.9F) * 7.0F : 0.0F;
      float glitch = hash(y, (int)(t * 8.0F)) > 0.94F ? 0.6F : 0.0F;
      return line + glow + glitch;
   }

   /** A starry sky: dim dust and twinkling stars that drift slowly. */
   private static float stars(int x, int y, float t) {
      int sx = Math.floorMod(x + (int)(t * 2.0F), 64);
      float h = hash(sx, y);
      if (h > 0.93F) {
         return 0.55F + 0.45F * Mth.sin(t * 3.0F + h * 40.0F);
      }

      return h > 0.6F ? 0.08F : 0.0F;
   }

   /** Flowing streaks of energy, like plasma. */
   private static float energy(int x, int y, float t) {
      float v = Mth.sin(x * 0.35F + t * 2.6F + Mth.sin(y * 0.27F - t * 1.3F) * 2.0F) + Mth.sin(y * 0.41F - t * 2.1F + Mth.sin(x * 0.19F + t) * 1.5F);
      float b = 1.0F - Math.abs(v) * 0.9F;
      return b * b * b;
   }

   /** Additive light drawn with an animated pattern. */
   private static RenderType pat(int n, boolean through) {
      net.minecraft.resources.Identifier tex = pattern(n);
      RenderType[] cache = through ? PAT_X : PAT_NEAR;
      if (cache[n] == null) {
         String name = "pat" + n + (through ? "_x" : "");
         RenderPipeline pipe = entity(name, through).withShaderDefine("EMISSIVE").withShaderDefine("NO_OVERLAY").withShaderDefine("NO_CARDINAL_LIGHTING")
            .withBlend(BlendFunction.ADDITIVE).build();
         cache[n] = RenderType.create("astra_" + name, RenderSetup.builder(pipe).withTexture("Sampler0", tex).useLightmap().useOverlay().sortOnUpload().createRenderSetup());
      }

      return cache[n];
   }

   private static RenderType make(String name, RenderPipeline pipe) {
      return RenderType.create("astra_" + name, RenderSetup.builder(pipe).withTexture("Sampler0", name.startsWith("wire") ? grid() : SongPanel.white()).useLightmap().useOverlay().sortOnUpload().createRenderSetup());
   }

   private static RenderType fill(boolean through) {
      if (!through) {
         return RenderTypes.entityTranslucent(SongPanel.white());
      }

      if (fillX == null) {
         fillX = make("fill_x", entity("fill_x", true).withBlend(BlendFunction.TRANSLUCENT).build());
      }

      return fillX;
   }

   private static RenderType add(boolean through) {
      if (through ? addX == null : addNear == null) {
         RenderPipeline.Builder b = entity(through ? "add_x" : "add", through).withShaderDefine("EMISSIVE").withShaderDefine("NO_OVERLAY").withShaderDefine("NO_CARDINAL_LIGHTING")
            .withBlend(BlendFunction.ADDITIVE);
         RenderType t = make(through ? "add_x" : "add", b.build());
         if (through) {
            addX = t;
         } else {
            addNear = t;
         }
      }

      return through ? addX : addNear;
   }

   private static RenderType wire(boolean through) {
      if (through ? wireX == null : wireNear == null) {
         RenderType t = make(through ? "wire_x" : "wire", entity(through ? "wire_x" : "wire", through).withBlend(BlendFunction.TRANSLUCENT).build());
         if (through) {
            wireX = t;
         } else {
            wireNear = t;
         }
      }

      return through ? wireX : wireNear;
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

   /** Health colour: red at no health, green at full. */
   private static int healthColour(float frac) {
      return lerp(0xFF3030, 0x40FF60, Mth.clamp(frac, 0.0F, 1.0F));
   }

   /** Health of a player as 0..1, or -1 when the colour should not follow health. */
   public static float health(net.minecraft.world.entity.Entity e) {
      if (Effects.glowHealth && e instanceof net.minecraft.world.entity.LivingEntity l && l.getMaxHealth() > 0.0F) {
         return l.getHealth() / l.getMaxHealth();
      }

      return -1.0F;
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
      var e = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getEntity(entityId) : null;
      float hp = health(e);
      int c1 = hp >= 0.0F ? healthColour(hp) : Effects.glowColor;
      int c2 = hp >= 0.0F ? healthColour(hp) : Effects.glowColor2;
      return switch (style) {
         case CHAMS -> c2 & 0xFFFFFF;
         case PULSE, RAINBOW, GRADIENT, WIRE, RIM -> tint(style, c1, c2, Effects.glowSpeed, entityId * 0.173F);
         default -> c1 & 0xFFFFFF;
      };
   }

   /** Does this style put Minecraft's outline around players? */
   public static boolean wantsOutline() {
      return Effects.glowStyle == OUTLINE || Effects.glowStyle != AURA && Effects.glowOutline;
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
      playerShells(style, entityId, -1.0F, out);
   }

   /** {@code health}: 0..1 to colour by health, -1 for the chosen colours. */
   public static void playerShells(int style, int entityId, float health, Shells out) {
      int lvl = Effects.glowThickness;
      boolean x = Effects.glowSeeThrough;
      float k = Effects.glowIntensity / 100.0F;
      float fill = Math.min(1.0F, Effects.glowFill / 100.0F * k);
      float phase = entityId * 0.173F;
      int c1 = health >= 0.0F ? healthColour(health) : Effects.glowColor;
      int c2 = health >= 0.0F ? healthColour(health) : Effects.glowColor2;
      int rgb = tint(style, c1, c2, Effects.glowSpeed, phase);
      switch (style) {
         case AURA -> {
            float pulse = 0.75F + 0.25F * Mth.sin((System.currentTimeMillis() % 100_000L) / 300.0F * (0.25F * Effects.glowSpeed));
            out.draw(0.15F * lvl, add(x), light(c1, 0.55F * pulse * k), 2);
            out.draw(0.43F * lvl, add(x), light(c1, 0.22F * pulse * k), 3);
         }
         case CHAMS -> {
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(rgb, fill), 2);
            }
         }
         case PULSE -> {
            float w = 0.35F + 0.65F * wave(clock(Effects.glowSpeed, phase));
            int c = lerp(c1, c2, 1.0F - w);
            out.draw(0.03F, fill(x), argb(c, fill * w), 2);
            out.draw(0.1F * lvl, add(x), light(c, 0.5F * w * k), 3);
         }
         case RAINBOW, GRADIENT -> {
            out.draw(0.03F, fill(x), argb(rgb, fill), 2);
            out.draw(0.08F * lvl, add(x), light(rgb, 0.4F * k), 3);
         }
         case WIRE -> out.draw(0.02F + 0.02F * lvl, wire(x), argb(rgb, Math.min(1.0F, (0.4F + 0.6F * fill) * k)), 2);
         case RIM -> {
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(rgb, fill * 0.5F), 2);
            }

            out.draw(0.04F * lvl, add(x), light(rgb, 0.5F * k), 3);
            out.draw(0.1F * lvl, add(x), light(rgb, 0.22F * k), 4);
            out.draw(0.2F * lvl, add(x), light(rgb, 0.09F * k), 5);
         }
         case HOLO -> {
            float flicker = 0.85F + 0.15F * Mth.sin(clock(Effects.glowSpeed, phase) * 37.0F);
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c1, fill * 0.45F), 2);
            }

            out.draw(0.05F, pat(0, x), light(c1, 0.9F * flicker * k), 3);
            out.draw(0.12F * lvl, add(x), light(c2, 0.14F * k), 4);
         }
         case GALAXY -> {
            out.draw(0.03F, fill(x), argb(lerp(c1, 0x05030F, 0.78F), Math.max(0.55F, fill) * Math.min(1.0F, k)), 2);
            out.draw(0.045F, pat(1, x), light(lerp(0xFFFFFF, c2, 0.35F), 0.95F * k), 3);
            out.draw(0.1F * lvl, add(x), light(c1, 0.2F * k), 4);
         }
         case ENERGY -> {
            int c = lerp(c1, c2, wave(clock(Effects.glowSpeed, phase) * 0.5F));
            out.draw(0.04F, pat(2, x), light(c, 0.95F * k), 2);
            out.draw(0.09F * lvl, add(x), light(c, 0.28F * k), 3);
            out.draw(0.18F * lvl, add(x), light(c2, 0.1F * k), 4);
         }
         case GHOST -> {
            float breath = 0.55F + 0.45F * wave(clock(Effects.glowSpeed, phase) * 0.5F);
            if (fill > 0.0F) {
               out.draw(0.03F, fill(x), argb(c1, fill * breath), 2);
            }

            // echoes that grow outwards and fade, one after the other
            for (int i = 0; i < 3; i++) {
               float f = Mth.frac(clock(Effects.glowSpeed, phase) * 0.6F + i / 3.0F);
               out.draw((0.04F + 0.45F * f) * lvl, add(x), light(lerp(c1, c2, f), 0.42F * (1.0F - f) * (1.0F - f) * k), 3 + i);
            }
         }
         default -> {
         }
      }
   }

   // --- hands -------------------------------------------------------------------------------------

   /** Renders: the style on your first-person hand / sleeve. */
   public static void hand(PoseStack ms, SubmitNodeCollector q, int light, net.minecraft.client.model.geom.ModelPart arm) {
      if (!Effects.handChams) {
         return;
      }

      int style = Effects.handStyle;
      float op = Math.max(5, Math.min(100, Effects.handChamsOpacity)) / 100.0F * Effects.handIntensity / 100.0F;
      op = Math.min(1.0F, op);
      int lvl = Effects.handThickness;
      int sp = Effects.handSpeed;
      int c1 = Effects.handChamsColor;
      int c2 = Effects.handColor2;
      switch (style) {
         case 0 -> solid(ms, q, light, arm, fill(false), argb(c1, op));
         case 1 -> {
            float w = 0.35F + 0.65F * wave(clock(sp, 0.0F));
            int c = lerp(c1, c2, 1.0F - w);
            solid(ms, q, light, arm, fill(false), argb(c, op * w));
            grown(ms, q, arm, 1.0F + 0.012F * lvl, light(c, 0.45F * w));
         }
         case 2 -> {
            int c = tint(RAINBOW, c1, c2, sp, 0.0F);
            solid(ms, q, light, arm, fill(false), argb(c, op));
            grown(ms, q, arm, 1.0F + 0.01F * lvl, light(c, 0.35F));
         }
         case 3 -> {
            int c = tint(GRADIENT, c1, c2, sp, 0.0F);
            solid(ms, q, light, arm, fill(false), argb(c, op));
            grown(ms, q, arm, 1.0F + 0.01F * lvl, light(c, 0.35F));
         }
         case 4 -> solid(ms, q, light, arm, wire(false), argb(c1, 0.4F + 0.6F * op));
         case 5 -> {
            int c = tint(RIM, c1, c2, sp, 0.0F);
            solid(ms, q, light, arm, fill(false), argb(c, op * 0.5F));
            grown(ms, q, arm, 1.0F + 0.008F * lvl, light(c, 0.5F));
            grown(ms, q, arm, 1.0F + 0.02F * lvl, light(c, 0.22F));
            grown(ms, q, arm, 1.0F + 0.04F * lvl, light(c, 0.09F));
         }
         case 7 -> {
            float flicker = 0.85F + 0.15F * Mth.sin(clock(sp, 0.0F) * 37.0F);
            solid(ms, q, light, arm, fill(false), argb(c1, op * 0.45F));
            grownType(ms, q, arm, 1.0F + 0.006F * lvl, pat(0, false), light(c1, 0.9F * flicker));
            grown(ms, q, arm, 1.0F + 0.02F * lvl, light(c2, 0.14F));
         }
         case 8 -> {
            solid(ms, q, light, arm, fill(false), argb(lerp(c1, 0x05030F, 0.78F), Math.max(0.55F, op)));
            grownType(ms, q, arm, 1.0F + 0.005F * lvl, pat(1, false), light(lerp(0xFFFFFF, c2, 0.35F), 0.95F));
            grown(ms, q, arm, 1.0F + 0.015F * lvl, light(c1, 0.2F));
         }
         case 9 -> {
            int c = lerp(c1, c2, wave(clock(sp, 0.0F) * 0.5F));
            grownType(ms, q, arm, 1.0F + 0.005F * lvl, pat(2, false), light(c, 0.95F * op + 0.05F));
            grown(ms, q, arm, 1.0F + 0.015F * lvl, light(c, 0.28F));
         }
         case 10 -> {
            float breath = 0.55F + 0.45F * wave(clock(sp, 0.0F) * 0.5F);
            solid(ms, q, light, arm, fill(false), argb(c1, op * breath));
            for (int i = 0; i < 3; i++) {
               float f = Mth.frac(clock(sp, 0.0F) * 0.6F + i / 3.0F);
               grown(ms, q, arm, 1.0F + (0.01F + 0.06F * f) * lvl, light(lerp(c1, c2, f), 0.4F * (1.0F - f) * (1.0F - f)));
            }
         }
         default -> {
            float pulse = 0.75F + 0.25F * Mth.sin((System.currentTimeMillis() % 100_000L) / 300.0F * (0.25F * sp));
            grown(ms, q, arm, 1.0F + 0.02F * lvl, light(c1, 0.96F * pulse * op));
            grown(ms, q, arm, 1.0F + 0.05F * lvl, light(c1, 0.4F * pulse * op));
         }
      }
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

   /** The hand blown up a bit around its origin, added on top like light. */
   private static void grown(PoseStack ms, SubmitNodeCollector q, net.minecraft.client.model.geom.ModelPart arm, float scale, int argb) {
      ms.pushPose();
      ms.scale(scale, scale, scale);
      q.submitModelPart(arm, ms, add(false), 0xF000F0, OverlayTexture.NO_OVERLAY, null, argb, null);
      ms.popPose();
   }
}
