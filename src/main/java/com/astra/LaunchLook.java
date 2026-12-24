package com.astra;

import com.astra.compat.Gui;
import com.astra.gui.lab.Design;
import com.astra.gui.lab.Lab;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/**
 * The start-up screen and the resource pack reload screen in the look of the new menus: the Astra logo, the
 * wordmark, a glass card with what is loading and a slim bar that follows the real progress, all drawn with the
 * menu kit (sharp fonts, rounded shapes, soft shadows). Time-driven, so a picture at t seconds can be tested.
 *
 * At start-up the game hasn't loaded our resources yet, so the menu kit's shader is built once from the jar
 * (ready()). If that ever fails, AstraLaunch draws its older plain-rectangle screen instead.
 */
public final class LaunchLook {
   private static int state;
   private static float shown;
   private static double lastT = -1.0;
   private static long lastNanos;

   private LaunchLook() {
   }

   /** The menu kit can draw (its shader is built, from the jar if the game hasn't loaded our resources yet). */
   public static boolean ready() {
      //#if MC >= 26.3
      //$$ // 26.3 can't build the shader from the jar before the game loaded our resources: the new look once a screen exists
      //$$ // (resource pack reloads), the simple one during the very first start.
      //$$ if (true) {
      //$$    return com.astra.gui.lab.Canvas.compiled();
      //$$ }
      //#endif
      if (state == 0) {
         state = -1;
         try {
            java.lang.reflect.Field f = com.astra.gui.lab.Canvas.class.getDeclaredField("PIPELINE");
            f.setAccessible(true);
            RenderPipeline pipeline = (RenderPipeline)f.get(null);
            //#if MC < 26.3
            com.mojang.blaze3d.shaders.ShaderSource fromJar = (id, type) -> {
               Identifier file = type.idConverter().idToFile(id);
               try (InputStream in = LaunchLook.class.getResourceAsStream("/assets/" + file.getNamespace() + "/" + file.getPath())) {
                  return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
               } catch (Exception e) {
                  return null;
               }
            };
            // Cached by the device until the game's own shader reload, which builds it again from the resources.
            state = RenderSystem.getDevice().precompilePipeline(pipeline, fromJar).isValid() ? 1 : -1;
            AstraClient.LOGGER.info("Launch screen: menu kit {}", state == 1 ? "ready" : "not available, using the simple one");
            //#endif
         } catch (Throwable e) {
            AstraClient.LOGGER.warn("Launch screen: menu kit not available, using the simple one: {}", e.toString());
         }
      }

      return state == 1;
   }

   /** Background colour under everything (also what Minecraft's own loading screen is painted with). */
   public static int backdrop() {
      return glass() ? 0xFF080D1A : 0xFF0D0D10;
   }

   private static boolean glass() {
      return Lab.d().seeThrough;
   }

   private static float ease(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return (float)(1.0 - Math.pow(1.0 - t, 3.0));
   }

   /**
    * One picture. t = seconds since this screen began, progress 0..1 (the real loading), fade 1 = there, 0 = gone,
    * done = loading finished (bar full, "Ready"), reload = a resource pack reload (logo already there, no intro).
    */
   public static void draw(GuiGraphics g, int w, int h, double t, float progress, float fade, boolean done, boolean reload) {
      if (fade <= 0.002F) {
         return;
      }

      // The bar glides after the real progress (time-based, never backwards); a new screen starts from zero.
      long now = System.nanoTime();
      float dt = lastNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
      lastNanos = now;
      if (t < lastT || t < 0.02) {
         shown = 0.0F;
      }

      lastT = t;
      float target = done ? 1.0F : Math.max(0.0F, Math.min(1.0F, progress));
      shown = Math.max(shown, shown + (target - shown) * (1.0F - (float)Math.exp(-dt * (done ? 14.0F : 7.0F))));
      if (dt == 0.0F) {
         shown = Math.max(shown, target); // a still picture (preview / test): show the given progress
      }

      Design d = Lab.d();
      boolean glass = glass();
      float k = Math.max(0.75F, Math.min(1.6F, Math.min(w / 480.0F, h / 270.0F)));
      float cx = w / 2.0F;
      float cy = h / 2.0F - 16.0F * k;
      // intro: logo, then the name, then the card (a reload starts with everything there)
      float aLogo = reload ? 1.0F : ease((t - 0.05) / 0.55);
      float aName = reload ? 1.0F : ease((t - 0.3) / 0.55);
      float aCard = reload ? 1.0F : ease((t - 0.55) / 0.55);
      float zoom = 1.0F + 0.035F * (1.0F - fade);
      Gui.push(g);
      Gui.translate(g, cx, h / 2.0F);
      Gui.scale(g, zoom, zoom);
      Gui.translate(g, -cx, -h / 2.0F);
      Lab.begin(g);
      try {
         Lab.alpha(fade);
         int top = glass ? 0xFF0B1426 : 0xFF121215;
         int bottom = glass ? 0xFF060A14 : 0xFF09090B;
         Lab.rect(-w * 0.1F, -h * 0.1F, w * 1.2F, h * 1.2F, 0.0F, top, bottom);
         // a soft light behind the logo that breathes slowly, and a darker floor
         float breath = 0.8F + 0.2F * (float)Math.sin(t * 1.4);
         int accent = d.accent;
         Lab.shadow(cx - 70.0F * k, cy - 46.0F * k, 140.0F * k, 92.0F * k, 46.0F * k, 80.0F * k,
            Lab.fade(glass ? accent : 0xFFFFFFFF, (glass ? 0.13F : 0.06F) * breath * aLogo), false);
         Lab.shadow(-40.0F, h * 0.82F, w + 80.0F, h * 0.4F, 0.0F, 60.0F * k, 0x55000000, false);

         // logo: fades in and settles from a little below
         float logoSize = 42.0F * k;
         float ly = cy - 14.0F * k + (1.0F - aLogo) * 7.0F * k + (float)Math.sin(t * 1.6) * 0.6F * k;
         if (aLogo > 0.0F) {
            Lab.logo(cx, ly, logoSize, Lab.fade(d.text, aLogo));
         }

         // wordmark and the spaced "CLIENT" under it
         if (aName > 0.0F) {
            float ny = cy + 19.0F * k + (1.0F - aName) * 4.0F * k;
            float size = 15.0F * k;
            Lab.text(Lab.BOLD, size, "Astra", cx - Lab.width(Lab.BOLD, size, "Astra") / 2.0F, ny, Lab.fade(d.text, aName));
            spaced("CLIENT", cx, ny + 13.0F * k, 5.5F * k, 2.4F * k, Lab.fade(d.muted, 0.85F * aName));
         }

         // the glass card with the status, the percentage and the bar
         if (aCard > 0.0F) {
            float cw = 176.0F * k;
            float ch = 32.0F * k;
            float x = cx - cw / 2.0F;
            float y = cy + 52.0F * k + (1.0F - aCard) * 6.0F * k;
            float r = 11.0F * k;
            Lab.shadow(x, y + 3.0F * k, cw, ch, r, 16.0F * k, Lab.fade(0xFF000000, 0.45F * aCard), true);
            Lab.rect(x, y, cw, ch, r, Lab.fade(glass ? 0x24FFFFFF : 0xFF1C1C20, aCard), Lab.fade(glass ? 0x12FFFFFF : 0xFF18181B, aCard));
            Lab.border(x, y, cw, ch, r, 1.0F, Lab.fade(glass ? 0x40FFFFFF : 0xFF34343A, aCard), Lab.fade(glass ? 0x14FFFFFF : 0xFF26262B, aCard));
            float pad = 11.0F * k;
            float ts = 6.6F * k;
            String status = done ? "Ready" : reload ? "Reloading resources" : shown < 0.12F ? "Starting Astra" : shown < 0.75F ? "Loading resources" : "Almost there";
            if (!done) {
               int dots = (int)(t * 2.5) % 4;
               status = status + ".".repeat(dots);
            }

            float rowY = y + 11.5F * k;
            Lab.text(Lab.MEDIUM, ts, status, x + pad, rowY, Lab.fade(d.muted, aCard));
            String pct = (done ? 100 : Math.round(shown * 100.0F)) + "%";
            Lab.text(Lab.SEMIBOLD, ts, pct, x + cw - pad - Lab.width(Lab.SEMIBOLD, ts, pct), rowY, Lab.fade(d.text, aCard));
            float bx = x + pad;
            float bw = cw - pad * 2.0F;
            float bh = Math.max(2.0F, 2.6F * k);
            float by = y + ch - pad + 1.0F * k - bh;
            Lab.rect(bx, by, bw, bh, bh / 2.0F, Lab.fade(0xFFFFFFFF, 0.10F * aCard));
            float fw = bw * shown;
            if (fw > 0.5F) {
               int c0 = glass ? Lab.mix(accent, 0xFFFFFFFF, 0.15F) : 0xFFD9D9E0;
               Lab.shadow(bx, by, fw, bh, bh / 2.0F, 4.0F * k, Lab.fade(glass ? accent : 0xFFFFFFFF, 0.28F * aCard), true);
               Lab.rect(bx, by, Math.max(bh, fw), bh, bh / 2.0F, Lab.fade(c0, aCard));
               // a light running along the filled part
               float run = (float)((t * 0.7) % 1.6 - 0.3);
               float sw = 26.0F * k;
               float sx0 = Math.max(bx, bx + run * bw - sw / 2.0F);
               float sx1 = Math.min(bx + fw, bx + run * bw + sw / 2.0F);
               if (sx1 - sx0 > 1.0F && !done) {
                  Lab.rect(sx0, by, sx1 - sx0, bh, bh / 2.0F, Lab.fade(0xFFFFFFFF, 0.45F * aCard));
               }
            }
         }
      } finally {
         Lab.alpha(1.0F);
         Lab.end();
         Gui.pop(g);
      }
   }

   private static void spaced(String s, float cx, float cy, float size, float gap, int color) {
      float total = -gap;
      for (int i = 0; i < s.length(); i++) {
         total += Lab.width(Lab.SEMIBOLD, size, s.substring(i, i + 1)) + gap;
      }

      float x = cx - total / 2.0F;
      for (int i = 0; i < s.length(); i++) {
         String ch = s.substring(i, i + 1);
         Lab.text(Lab.SEMIBOLD, size, ch, x, cy, color);
         x += Lab.width(Lab.SEMIBOLD, size, ch) + gap;
      }
   }
}
