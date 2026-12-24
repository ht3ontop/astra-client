package com.astra.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The preview window in the menus, drawn completely by Astra (like the Trails preview): a little
 * night stage with Steve and the effect as an animation. Nothing is put into
 * your world, so it works everywhere (in walls, on servers, out of a world).
 * kill: the hologram gets hit and the picked kill effect plays; mace / heavy: it jumps and smashes
 * the floor; pop: a totem pops on it; render: your own player model on the stage.
 */
public final class GenPreview {
   private static final float LOOP = 2.8F;

   private GenPreview() {
   }

   /** Draws the whole preview into the box. effect = the picked effect's id or name (kill / mace), rgb = its colour. */
   public static void draw(GuiGraphics c, Font font, String kind, String effect, int rgb, int x0, int y0, int x1, int y1, int mx, int my) {
      draw(c, font, kind, effect, rgb, x0, y0, x1, y1, mx, my, false);
   }

   /** off: the module is switched off: the preview still plays (what you would get), dimmed, with an "Off" chip. */
   public static void draw(GuiGraphics c, Font font, String kind, String effect, int rgb, int x0, int y0, int x1, int y1, int mx, int my, boolean off) {
      float t = (System.currentTimeMillis() % 1000000L) / 1000.0F;
      float lt = t % LOOP;
      int w = x1 - x0;
      int h = y1 - y0;
      c.enableScissor(x0, y0, x1, y1);
      stage(c, x0, y0, x1, y1, rgb, t);
      float cx = x0 + w / 2.0F;
      float floor = y0 + h * 0.78F;
      // the figure (35 px * s high) and the effect above it fit the window
      float s = Math.max(0.7F, Math.min(w / 62.0F, h * 0.5F / 35.0F));
      String e = effect == null ? "" : effect.toLowerCase(java.util.Locale.ROOT);
      if (kind.equals("kill") && (e.isEmpty() || e.equals("off") || e.equals("none"))) {
         // nothing picked: show a sample so the window is never empty
         e = "lightning";
         off = true;
      }
      switch (kind) {
         case "render" -> render(c, x0, y0, x1, y1, floor, mx, my, rgb, t);
         case "pop" -> pop(c, cx, floor, s, rgb, lt);
         case "mace" -> mace(c, cx, floor, s, rgb, lt, false);
         case "heavy" -> mace(c, cx, floor, s, rgb, lt, true);
         default -> kill(c, cx, floor, s, e, rgb, lt);
      }

      vignette(c, x0, y0, x1, y1);
      if (off) {
         FxDraw.off(c, font, x0, y0, x1, y1);
      }

      c.disableScissor();
   }

   // ----- the stage

   private static void stage(GuiGraphics c, int x0, int y0, int x1, int y1, int rgb, float t) {
      int w = x1 - x0;
      int h = y1 - y0;
      float cx = (x0 + x1) / 2.0F;
      int fy = y0 + (int)(h * 0.78F);
      // a night backdrop lit from behind the figure in the effect's colour
      c.fillGradient(x0, y0, x1, y1, 0xFF06080F, 0xFF10131F);
      FxDraw.oval(c, cx, y0 + h * 0.48F, w * 0.62F, h * 0.55F, 0.20F + 0.04F * (float)Math.sin(t * 1.3F), dark(rgb, 0.55F));
      FxDraw.oval(c, cx, y0 + h * 0.42F, w * 0.3F, h * 0.34F, 0.12F, lighten(rgb, 0.3F));
      // dust in the light, drifting up slowly
      for (int i = 0; i < 18; i++) {
         float sx = x0 + hash(i, 1) * w;
         float sy = y0 + h * 0.75F - ((t * (4.0F + hash(i, 4) * 6.0F) + hash(i, 2) * h) % (h * 0.75F));
         float tw = 0.25F + 0.35F * (0.5F + 0.5F * (float)Math.sin(t * (1.0F + hash(i, 3) * 2.0F) + i));
         FxDraw.glow(c, sx, sy, 1.4F + hash(i, 5) * 1.2F, tw * 0.7F, lighten(rgb, 0.7F));
      }

      // the floor: a dark plane, a glowing horizon line and a pool of light under the figure
      c.fillGradient(x0, fy, x1, y1, 0xFF0B0D16, 0xFF05060A);
      for (int i = -6; i <= 6; i++) {
         float bx = cx + i * w / 5.0F;
         FxDraw.beam(c, cx + i * 7.0F, fy, bx, y1, 0.5F, 0.07F, rgb);
      }

      FxDraw.beam(c, x0, fy, x1, fy, 0.7F, 0.35F, rgb);
      FxDraw.oval(c, cx, fy + 2, w * 0.3F, 6.0F, 0.45F, rgb);
      FxDraw.oval(c, cx, fy + 1, w * 0.12F, 2.5F, 0.5F, lighten(rgb, 0.6F));
   }

   /** Darker corners, so the middle (the effect) stands out. */
   private static void vignette(GuiGraphics c, int x0, int y0, int x1, int y1) {
      int h = y1 - y0;
      c.fillGradient(x0, y0, x1, y0 + h / 5, 0x70000000, 0x00000000);
      c.fillGradient(x0, y1 - h / 6, x1, y1, 0x00000000, 0x60000000);
   }

   private static int dark(int rgb, float k) {
      return (int)((rgb >> 16 & 255) * k) << 16 | (int)((rgb >> 8 & 255) * k) << 8 | (int)((rgb & 255) * k);
   }

   // ----- kill

   private static void kill(GuiGraphics c, float cx, float floor, float s, String e, int rgb, float lt) {
      float hit = 0.45F;
      float after = lt - hit;
      float fade = lt < 2.3F ? 1.0F : Math.max(0.0F, 1.0F - (lt - 2.3F) / 0.4F);
      // the hologram stands, gets hit (flash) and is gone
      // a real player with your skin: gets hit, falls over, is gone when the effect plays
      victim(c, cx, floor, s, lt, "die");

      if (after < 0.0F) {
         return;
      }

      if (after < 0.25F) {
         // the hit: a white flash and a burst of light in the colour
         float k = 1.0F - after / 0.25F;
         FxDraw.glow(c, cx, floor - 20 * s, 45 * s, 0.55F * k, rgb);
         FxDraw.glow(c, cx, floor - 20 * s, 16 * s, 0.8F * k, 0xFFFFFF);
      }

      if (has(e, "lightning", "thunder", "bolt", "both")) {
         bolts(c, cx, floor, s, after, rgb, fade);
      } else if (has(e, "firework", "confetti", "nova", "star", "popup")) {
         burst(c, cx, floor - 40 * s, s, after, rgb, fade, has(e, "confetti"));
      } else if (has(e, "heart", "cherry")) {
         hearts(c, cx, floor, s, after, rgb, fade, has(e, "cherry") ? 0xFFB7D5 : rgb);
      } else if (has(e, "vortex", "hole", "tornado", "dragon", "ender", "ufo")) {
         swirl(c, cx, floor, s, after, has(e, "ender") ? 0xB26BFF : rgb, fade);
      } else if (has(e, "frost", "freeze", "ice")) {
         frost(c, cx, floor, s, after, fade);
      } else if (has(e, "blood", "ink", "flame", "lava")) {
         splash(c, cx, floor, s, after, has(e, "blood") ? 0xC0202A : has(e, "ink") ? 0x1A1A24 : has(e, "flame") ? 0xFF8A2A : rgb, fade);
      } else if (has(e, "note", "music")) {
         notes(c, cx, floor, s, after, rgb, fade);
      } else if (has(e, "soul", "angel", "halo", "reaper", "grave", "pillar", "totem")) {
         rise(c, cx, floor, s, after, has(e, "totem") ? 0xFFD24A : rgb, fade, has(e, "angel", "halo"));
      } else if (has(e, "cage", "blade", "katana", "sword", "snap")) {
         slashes(c, cx, floor, s, after, rgb, fade);
      } else {
         shock(c, cx, floor, s, after, rgb, fade);
      }
   }

   private static void bolts(GuiGraphics c, float cx, float floor, float s, float a, int rgb, float fade) {
      for (int k = 0; k < 3; k++) {
         float st = k * 0.18F;
         float bt = a - st;
         if (bt < 0.0F || bt > 0.7F) {
            continue;
         }

         float al = (1.0F - bt / 0.7F) * fade * (0.75F + 0.25F * (float)Math.sin(bt * 60.0F));
         FxDraw.glow(c, cx + (k - 1) * 4 * s, floor - 4 * s, 26 * s, al * 0.5F, rgb);
         float x = cx + (k - 1) * 9 * s;
         float y = floor - 90 * s;
         int seed = (int)((a - bt) * 10) + k * 7;
         for (int i = 0; i < 9; i++) {
            float nx = cx + (k - 1) * 2 * s + (hash(seed + i, 5) - 0.5F) * 18 * s * (1.0F - i / 9.0F);
            float ny = y + (floor - y) / 9.0F;
            line(c, x, y, nx, ny, 2.4F * s / 2, al * 0.35F, rgb);
            line(c, x, y, nx, ny, 0.9F * s / 2, al, 0xFFFFFF);
            x = nx;
            y = ny;
         }
      }

      shock(c, cx, floor, s, a - 0.1F, rgb, fade);
   }

   private static void burst(GuiGraphics c, float cx, float cy, float s, float a, int rgb, float fade, boolean confetti) {
      for (int b = 0; b < 3; b++) {
         float bt = a - b * 0.25F;
         if (bt < 0.0F) {
            continue;
         }

         float bx = cx + (b - 1) * 22 * s;
         float by = cy - (b == 1 ? 12 * s : 0);
         float r = 26 * s * ease(Math.min(1.0F, bt / 0.6F));
         float al = Math.max(0.0F, 1.0F - bt / 1.6F) * fade;
         int col = b == 1 ? lighten(rgb, 0.5F) : b == 2 ? 0xFFD36B : rgb;
         for (int i = 0; i < 18; i++) {
            double ang = Math.PI * 2 * i / 18.0 + b;
            float dx = (float)Math.cos(ang);
            float dy = (float)Math.sin(ang);
            float drop = bt * bt * 10 * s;
            if (confetti) {
               int cc = java.awt.Color.HSBtoRGB(hash(i, b) , 0.7F, 1.0F);
               dot(c, bx + dx * r, by + dy * r + drop, 2.2F * s / 1.5F, al, cc);
            } else {
               line(c, bx + dx * r * 0.55F, by + dy * r * 0.55F + drop, bx + dx * r, by + dy * r + drop, 1.0F, al, col);
               dot(c, bx + dx * r, by + dy * r + drop, 1.6F, al, 0xFFFFFF);
            }
         }
      }
   }

   private static void hearts(GuiGraphics c, float cx, float floor, float s, float a, int rgb, float fade, int col) {
      for (int i = 0; i < 10; i++) {
         float st = hash(i, 9) * 0.6F;
         float bt = a - st;
         if (bt < 0.0F) {
            continue;
         }

         float x = cx + (hash(i, 4) - 0.5F) * 40 * s + (float)Math.sin(bt * 3 + i) * 4 * s;
         float y = floor - 20 * s - bt * 30 * s;
         float al = Math.max(0.0F, 1.0F - bt / 1.8F) * fade;
         FxDraw.glow(c, x, y, 7.0F * s, al * 0.45F, col);
         pixelHeart(c, x, y, Math.max(1, Math.round(s * (0.8F + hash(i, 6)))), al, i % 3 == 0 ? lighten(col, 0.5F) : col);
      }
   }

   private static void swirl(GuiGraphics c, float cx, float floor, float s, float a, int rgb, float fade) {
      float cy = floor - 32 * s;
      float pull = Math.min(1.0F, a / 1.6F);
      float core = 7 * s * (1.0F - pull * 0.4F);
      FxDraw.glow(c, cx, cy, core * 4.0F, 0.45F * fade, rgb);
      FxDraw.ring(c, cx, cy, core * 1.25F, core * 1.25F * 0.5F, 0.9F * fade, lighten(rgb, 0.5F), false);
      FxDraw.oval(c, cx, cy, core, core, 0.95F * fade, 0x000000);
      FxDraw.oval(c, cx, cy, core * 0.8F, core * 0.8F, 0.95F * fade, 0x000000);
      for (int arm = 0; arm < 3; arm++) {
         for (int i = 0; i < 26; i++) {
            float u = i / 26.0F;
            double ang = a * 5.0 + u * 7.0 + arm * Math.PI * 2 / 3;
            float r = (6 + u * 34) * s * (1.0F - pull * 0.6F);
            float x = cx + (float)Math.cos(ang) * r;
            float y = cy + (float)Math.sin(ang) * r * 0.45F;
            dot(c, x, y, (2.4F - u * 1.4F) * s / 1.4F, (1.0F - u) * fade, arm == 0 ? rgb : lighten(rgb, 0.4F));
         }
      }
   }

   private static void frost(GuiGraphics c, float cx, float floor, float s, float a, float fade) {
      if (a < 0.9F) {
         // frozen in a block of ice, then it cracks
         float shiver = a > 0.6F ? (float)Math.sin(a * 70) * 0.8F : 0.0F;
         figure(c, cx + shiver, floor, s, 0.9F, 0x9FD8FF, 0.0F);
         float hgt = 34 * s * ease(Math.min(1.0F, a / 0.15F));
         c.fillGradient((int)(cx - 10 * s), (int)(floor - hgt), (int)(cx + 10 * s), (int)floor, mulA(0xD8F2FF, 0.45F), mulA(0x7FC8FF, 0.3F));
         outline(c, (int)(cx - 10 * s), (int)(floor - hgt), (int)(20 * s), (int)hgt, mulA(0xE6F6FF, 0.8F));
         FxDraw.oval(c, cx, floor - hgt / 2, 16 * s, hgt * 0.7F, 0.25F, 0x9FD8FF);
         return;
      }

      float bt = a - 0.9F;
      for (int i = 0; i < 26; i++) {
         float vx = (hash(i, 1) - 0.5F) * 60 * s;
         float vy = -(20 + hash(i, 2) * 40) * s;
         float x = cx + vx * bt;
         float y = floor - 17 * s + vy * bt + 60 * s * bt * bt;
         if (y > floor) {
            y = floor;
         }

         float sz = (1.5F + hash(i, 3) * 2.5F) * s / 1.3F;
         dot(c, x, y, sz, Math.max(0.0F, 1.0F - bt / 1.1F) * fade, i % 3 == 0 ? 0xFFFFFF : 0xA8E6FF);
      }

      ellipse(c, cx, floor, 30 * s * ease(Math.min(1.0F, bt / 0.4F)), 5, 30, Math.max(0.0F, 1.0F - bt / 0.6F), 0xE6F6FF, 2.0F);
   }

   private static void splash(GuiGraphics c, float cx, float floor, float s, float a, int col, float fade) {
      for (int i = 0; i < 34; i++) {
         float vx = (hash(i, 1) - 0.5F) * 70 * s;
         float vy = -(25 + hash(i, 2) * 45) * s;
         float x = cx + vx * a;
         float y = floor - 20 * s + vy * a + 90 * s * a * a;
         float al = Math.max(0.0F, 1.0F - a / 1.8F) * fade;
         if (y >= floor) {
            y = floor - 1;
            c.fill((int)(x - 2 * s), (int)y, (int)(x + 2 * s), (int)y + 1, mulA(col, al));
         } else {
            dot(c, x, y, (1.4F + hash(i, 3) * 2) * s / 1.4F, al, col);
         }
      }
   }

   private static void notes(GuiGraphics c, float cx, float floor, float s, float a, int rgb, float fade) {
      Font f = Minecraft.getInstance().font;
      for (int i = 0; i < 9; i++) {
         float bt = a - hash(i, 7) * 0.5F;
         if (bt < 0.0F) {
            continue;
         }

         float x = cx + (hash(i, 4) - 0.5F) * 44 * s + (float)Math.sin(bt * 4 + i) * 5;
         float y = floor - 20 * s - bt * 28 * s;
         int col = java.awt.Color.HSBtoRGB(hash(i, 5), 0.6F, 1.0F);
         float al = Math.max(0.0F, 1.0F - bt / 1.8F) * fade;
         if (al > 0.05F) {
            c.drawString(f, i % 2 == 0 ? "♪" : "♫", (int)x, (int)y, mulA(col, al), false);
         }
      }
   }

   private static void rise(GuiGraphics c, float cx, float floor, float s, float a, int rgb, float fade, boolean halo) {
      float up = ease(Math.min(1.0F, a / 1.8F)) * 40 * s;
      float al = Math.max(0.0F, 1.0F - a / 2.0F) * fade;
      // beam
      FxDraw.beam(c, cx, floor, cx, floor - 140 * s, 7.0F * s, al * 0.55F, rgb);
      FxDraw.oval(c, cx, floor, 16 * s, 4 * s, al * 0.7F, lighten(rgb, 0.4F));

      figure(c, cx, floor - up, s, al * 0.6F, lighten(rgb, 0.6F), 0.0F);
      if (halo) {
         ellipse(c, cx, floor - up - 37 * s, 5 * s, 1.6F * s, 18, al, 0xFFE9A0, 1.4F);
      }

      for (int i = 0; i < 14; i++) {
         float y = floor - ((a * 30 * s + hash(i, 2) * 60 * s) % (70 * s));
         float x = cx + (hash(i, 1) - 0.5F) * 30 * s;
         dot(c, x, y, 1.4F, al * 0.8F, rgb);
      }
   }

   private static void slashes(GuiGraphics c, float cx, float floor, float s, float a, int rgb, float fade) {
      float cy = floor - 20 * s;
      for (int k = 0; k < 3; k++) {
         float bt = a - k * 0.12F;
         if (bt < 0.0F) {
            continue;
         }

         float grow = ease(Math.min(1.0F, bt / 0.15F));
         float al = Math.max(0.0F, 1.0F - bt / 0.9F) * fade;
         float ang = (float)Math.toRadians(-35 + k * 35);
         float len = 34 * s * grow;
         float dx = (float)Math.cos(ang) * len;
         float dy = (float)Math.sin(ang) * len;
         line(c, cx - dx, cy - dy, cx + dx, cy + dy, 3.0F * s / 2, al * 0.3F, rgb);
         line(c, cx - dx, cy - dy, cx + dx, cy + dy, 1.0F, al, 0xFFFFFF);
      }

      shock(c, cx, floor, s, a - 0.2F, rgb, fade * 0.7F);
   }

   private static void shock(GuiGraphics c, float cx, float floor, float s, float a, int rgb, float fade) {
      if (a < 0.0F) {
         return;
      }

      for (int k = 0; k < 2; k++) {
         float bt = (a - k * 0.18F) / 1.0F;
         if (bt <= 0.0F || bt >= 1.0F) {
            continue;
         }

         float r = (4 + 50 * ease(bt)) * s;
         ellipse(c, cx, floor, r, r * 0.22F, 40, (1.0F - bt) * fade, k == 0 ? rgb : lighten(rgb, 0.5F), 2.0F);
      }

      for (int i = 0; i < 16; i++) {
         float vx = (hash(i, 1) - 0.5F) * 60 * s;
         float vy = -(20 + hash(i, 2) * 35) * s;
         float x = cx + vx * a;
         float y = floor - 10 * s + vy * a + 80 * s * a * a;
         if (y < floor) {
            dot(c, x, y, 1.8F * s / 1.4F, Math.max(0.0F, 1.0F - a / 1.4F) * fade, i % 2 == 0 ? rgb : 0xFFFFFF);
         }
      }
   }

   // ----- mace

   private static void mace(GuiGraphics c, float cx, float floor, float s, int rgb, float lt, boolean heavy) {
      float upT = 0.55F;
      float top = (heavy ? 42 : 26) * s;
      float hit = upT * 2;
      float y;
      if (lt < hit) {
         float u = lt / hit;
         y = floor - top * 4 * u * (1 - u);
      } else {
         y = floor;
      }

      float after = lt - hit;
      float shake = after > 0 && after < 0.25F ? (float)Math.sin(after * 90) * (heavy ? 3 : 1.5F) * (1 - after / 0.25F) : 0;
      // the swing: a mace drawn as a bar over the head, coming down at the hit
      victim(c, cx + shake, floor, s, lt, "mace:" + ((floor - y) / (35.0F * s) * 2.0F));
      float sw = lt < hit ? Math.min(1.0F, Math.max(0.0F, (lt - hit + 0.25F) / 0.25F)) : 1.0F;
      double ang = Math.toRadians(-100 + 150 * sw);
      float hx = cx + 4 * s + shake;
      float hy = y - 22 * s;
      float mx2 = hx + (float)Math.cos(ang) * 14 * s;
      float my2 = hy + (float)Math.sin(ang) * 14 * s;
      item(c, net.minecraft.world.item.Items.MACE, (hx + mx2) / 2.0F, (hy + my2) / 2.0F, 1.1F * s, (float)ang + (float)Math.PI * 0.25F);
      if (lt < hit && lt > hit - 0.25F) {
         FxDraw.glow(c, mx2, my2, 9 * s, 0.5F, rgb);
      }
      if (after < 0) {
         if (lt > upT) {
            // falling streaks
            for (int i = 0; i < 4; i++) {
               float lx = cx + (i - 1.5F) * 4 * s;
               line(c, lx, y - 40 * s, lx, y - 30 * s - hash(i, 3) * 8 * s, 0.8F, 0.35F, rgb);
            }
         }

         return;
      }

      float big = heavy ? 1.5F : 1.0F;
      for (int k = 0; k < (heavy ? 3 : 2); k++) {
         float bt = (after - k * 0.15F) / 1.1F;
         if (bt <= 0.0F || bt >= 1.0F) {
            continue;
         }

         float r = (6 + 55 * big * ease(bt)) * s;
         ellipse(c, cx, floor, r, r * 0.22F, 44, 1.0F - bt, k == 1 ? lighten(rgb, 0.5F) : rgb, 2.4F);
      }

      if (after < 0.3F) {
         float k = 1.0F - after / 0.3F;
         FxDraw.oval(c, cx, floor, 40 * s * big, 12 * s, 0.8F * k, rgb);
         FxDraw.glow(c, cx, floor - 4 * s, 18 * s, 0.9F * k, 0xFFFFFF);
      }

      // cracks running out over the floor
      for (int i = 0; i < 7; i++) {
         float ca = (float)(Math.PI * 2 * i / 7 + hash(i, 8));
         float len = (18 + hash(i, 9) * 22) * s * big * ease(Math.min(1.0F, after / 0.25F));
         float cal = Math.max(0.0F, 1.0F - after / 1.6F);
         FxDraw.beam(c, cx, floor, cx + (float)Math.cos(ca) * len, floor + (float)Math.sin(ca) * len * 0.22F, 0.9F, cal, rgb);
      }

      // floor pieces flying up
      for (int i = 0; i < (heavy ? 22 : 14); i++) {
         float vx = (hash(i, 1) - 0.5F) * 70 * s * big;
         float vy = -(25 + hash(i, 2) * 45) * s * big;
         float x = cx + vx * after;
         float yy = floor + vy * after + 100 * s * after * after;
         if (yy < floor) {
            float sz = (2 + hash(i, 3) * 2.5F) * s / 1.3F;
            c.fill((int)(x - sz / 2), (int)(yy - sz / 2), (int)(x + sz / 2), (int)(yy + sz / 2), mulA(i % 3 == 0 ? rgb : 0x5A7A3A, 0.95F));
         }
      }
   }

   // ----- totem pop

   private static void pop(GuiGraphics c, float cx, float floor, float s, int rgb, float lt) {
      float hit = 0.5F;
      float after = lt - hit;
      figure(c, cx, floor, s, 0.85F, 0xBFD8FF, 0.0F);
      if (after < 0) {
         return;
      }

      // the ghost of the player: a glowing copy that grows and fades (like Pop Chams)
      float gt = Math.min(1.0F, after / 1.4F);
      float gs = s * (1.0F + gt * 0.25F);
      FxDraw.oval(c, cx, floor - 17 * gs, 14 * gs, 22 * gs, (1.0F - gt) * 0.45F, rgb);
      figure(c, cx, floor, gs, (1.0F - gt) * 0.7F, rgb, 0.0F);
      FxDraw.ring(c, cx, floor, 30 * s * ease(gt), 7 * s * ease(gt), (1.0F - gt) * 0.8F, 0xFFE27A, true);
      // totem in the middle flying up
      if (after < 0.9F) {
         float ty = floor - 20 * s - after * 40 * s;
         float tsz = s * (3 + after * 6);
         float al = 1.0F - after / 0.9F;
         FxDraw.glow(c, cx, ty, tsz * 4.0F, al * 0.6F, 0xFFD24A);
         if (al > 0.2F) {
            item(c, net.minecraft.world.item.Items.TOTEM_OF_UNDYING, cx, ty, tsz / 4.0F, (float)Math.sin(after * 9.0F) * 0.25F);
         }
      }

      // yellow and green bits
      for (int i = 0; i < 40; i++) {
         float vx = (hash(i, 1) - 0.5F) * 55 * s;
         float vy = -(30 + hash(i, 2) * 40) * s;
         float x = cx + vx * after;
         float y = floor - 20 * s + vy * after + 45 * s * after * after;
         float al = Math.max(0.0F, 1.0F - after / 1.8F);
         dot(c, x, y, 1.6F * s / 1.3F, al, i % 3 == 0 ? 0x3FCF5A : i % 3 == 1 ? 0xF2D24A : 0xFFF2A0);
      }
   }

   // ----- render (player looks): your own model, turning, with a soft light

   private static void render(GuiGraphics c, int x0, int y0, int x1, int y1, float floor, int mx, int my, int rgb, float t) {
      Minecraft mc = Minecraft.getInstance();
      float cx = (x0 + x1) / 2.0F;
      ellipse(c, cx, floor, (x1 - x0) * 0.16F, 3, 30, 0.5F, rgb, 2.0F);
      if (mc.player == null) {
         figure(c, cx, floor, Math.max(1.2F, Math.min(x1 - x0, y1 - y0) / 70.0F), 0.85F, 0xBFD8FF, 0.0F);
         return;
      }

      int size = Math.max(20, (int)((y1 - y0) * 0.36));
      // the look is drawn on this model even when Renders is off or "Yourself" is off (GlowFeature reads this)
      com.astra.GlowFeature.previewAt = System.currentTimeMillis();
      try {
         net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(c, x0, y0 + 4, x1, (int)floor + 6, size, 0.0625F, mx, my, mc.player);
      } catch (RuntimeException e) {
         figure(c, cx, floor, 2.0F, 0.85F, 0xBFD8FF, 0.0F);
      }
   }

   // ----- the hologram figure

   /**
    * A blocky person made of small glowing squares, feet on floorY. dissolve 0..1 breaks it into
    * squares that drift up and fade.
    */
   /** The 3D player, its feet on the floor line, about as tall as the old outline figure. */
   private static void victim(GuiGraphics c, float cx, float floorY, float s, float lt, String what) {
      int h = (int)(52.0F * s);
      int w = (int)(56.0F * s);
      float yaw = 25.0F + (float)Math.sin(lt * 1.1F) * 12.0F;
      com.astra.studio.preview.StylePreviews.victimPreview(c, (int)(cx - w / 2.0F), (int)(floorY - h * 0.95F), w, h, lt, yaw, what);
   }

   private static void figure(GuiGraphics c, float cx, float floorY, float s, float a, int rgb, float dissolve) {
      if (a < 0.02F) {
         return;
      }

      if (dissolve <= 0.0F) {
         steve(c, cx, floorY, s, a, rgb);
         return;
      }

      // parts in "pixels" (a player is 16 wide, 32 high): x, y from the top, w, h
      int[][] parts = {{-4, 0, 8, 8}, {-4, 8, 8, 12}, {-8, 8, 4, 12}, {4, 8, 4, 12}, {-4, 20, 4, 12}, {0, 20, 4, 12}};
      float px = s * 1.1F;
      float top = floorY - 32 * px;
      int edge = lighten(rgb, 0.6F);
      for (int p = 0; p < parts.length; p++) {
         int[] q = parts[p];
         for (int gy = 0; gy < q[3]; gy += 2) {
            for (int gx = 0; gx < q[2]; gx += 2) {
               float x = cx + (q[0] + gx) * px;
               float y = top + (q[1] + gy) * px;
               float al = a;
               if (dissolve > 0.0F) {
                  float r = hash(p * 97 + gx * 13 + gy, 11);
                  float d = Math.max(0.0F, dissolve * 1.6F - r * 0.6F);
                  x += (hash(p * 31 + gx + gy * 7, 12) - 0.5F) * d * 30 * s;
                  y -= d * 26 * s;
                  al *= Math.max(0.0F, 1.0F - d);
               }

               boolean border = gx == 0 || gy == 0 || gx + 2 >= q[2] || gy + 2 >= q[3];
               int col = border ? edge : rgb;
               float sz = px * 2 - 0.5F;
               c.fill((int)x, (int)y, (int)Math.ceil(x + sz), (int)Math.ceil(y + sz), mulA(col, al * (border ? 0.95F : 0.45F)));
            }
         }
      }

      // eyes
      if (dissolve <= 0.0F) {
         c.fill((int)(cx - 3 * px), (int)(top + 4 * px), (int)(cx - 1 * px), (int)(top + 5 * px), mulA(0x0A0F1A, a));
         c.fill((int)(cx + 1 * px), (int)(top + 4 * px), (int)(cx + 3 * px), (int)(top + 5 * px), mulA(0x0A0F1A, a));
      }
   }

   /** Steve from the front (Minecraft's default skin), feet on floorY; a colour other than the usual blue tints him. */
   private static void steve(GuiGraphics c, float cx, float floorY, float s, float a, int rgb) {
      net.minecraft.resources.Identifier tex = net.minecraft.client.resources.DefaultPlayerSkin.getDefaultSkin().body().texturePath();
      float px = s * 1.1F;
      int tint = rgb == 0xBFD8FF ? 0xFFFFFF : lighten(rgb, 0.45F);
      int col = Math.round(Math.max(0.0F, Math.min(1.0F, a / 0.85F)) * 255.0F) << 24 | tint;
      // x, y in the figure (16 x 32), w, h, u, v on the 64 x 64 skin
      int[][] parts = {
         {4, 0, 8, 8, 8, 8}, {4, 8, 8, 12, 20, 20}, {0, 8, 4, 12, 44, 20}, {12, 8, 4, 12, 36, 52},
         {4, 20, 4, 12, 4, 20}, {8, 20, 4, 12, 20, 52}, {4, 0, 8, 8, 40, 8}};
      // a soft shadow at his feet
      for (int k = -2; k <= 1; k++) {
         float half = 8 * px * (float)Math.sqrt(1.0 - (k + 0.5) * (k + 0.5) / 6.25);
         c.fill((int)(cx - half), (int)(floorY + k * px * 0.6F), (int)(cx + half), (int)(floorY + (k + 1) * px * 0.6F), mulA(0x000000, 0.18F * a));
      }
      c.pose().pushMatrix();
      c.pose().translate(cx - 8 * px, floorY - 32 * px);
      c.pose().scale(px, px);
      for (int[] q : parts) {
         c.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, q[0], q[1], q[4], q[5], q[2], q[3], q[2], q[3], 64, 64, col);
      }

      c.pose().popMatrix();
   }

   // ----- small helpers

   private static boolean has(String e, String... keys) {
      for (String k : keys) {
         if (e.contains(k)) {
            return true;
         }
      }

      return false;
   }

   private static void pixelHeart(GuiGraphics c, float x, float y, int p, float a, int rgb) {
      String[] rows = {".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."};
      for (int r = 0; r < rows.length; r++) {
         for (int k = 0; k < rows[r].length(); k++) {
            if (rows[r].charAt(k) == 'X') {
               int px = (int)(x + (k - 3.5F) * p);
               int py = (int)(y + (r - 3) * p);
               c.fill(px, py, px + p, py + p, mulA(r == 1 && k == 1 ? 0xFFFFFF : rgb, a));
            }
         }
      }
   }

   private static void ellipse(GuiGraphics c, float cx, float cy, float rx, float ry, int n, float a, int rgb, float size) {
      // one smooth ring (and a soft one around it) instead of a ring of square dots
      FxDraw.ring(c, cx, cy, rx, ry, a * 0.55F, rgb, true);
      FxDraw.ring(c, cx, cy, rx, ry, a, lighten(rgb, 0.35F), false);
   }

   private static void line(GuiGraphics c, float ax, float ay, float bx, float by, float w, float a, int rgb) {
      FxDraw.beam(c, ax, ay, bx, by, Math.max(0.7F, w), a, rgb);
   }

   /** An item (mace, totem) drawn at (x, y), scale 1 = 16 px, turned by rot radians. */
   private static void item(GuiGraphics c, net.minecraft.world.item.Item it, float x, float y, float scale, float rot) {
      c.pose().pushMatrix();
      c.pose().translate(x, y);
      c.pose().rotate(rot);
      c.pose().scale(scale, scale);
      c.renderItem(new net.minecraft.world.item.ItemStack(it), -8, -8);
      c.pose().popMatrix();
   }

   private static void outline(GuiGraphics c, int x, int y, int w, int h, int col) {
      c.fill(x, y, x + w, y + 1, col);
      c.fill(x, y + h - 1, x + w, y + h, col);
      c.fill(x, y, x + 1, y + h, col);
      c.fill(x + w - 1, y, x + w, y + h, col);
   }

   static void dot(GuiGraphics c, float x, float y, float r, float a, int rgb) {
      if (a < 0.03F) {
         return;
      }

      // a soft spark instead of a square
      FxDraw.spark(c, x, y, Math.max(0.8F, r * 0.75F), a, rgb);
   }

   private static int mulA(int rgb, float a) {
      return (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   private static int lighten(int rgb, float k) {
      int r = rgb >> 16 & 255;
      int g = rgb >> 8 & 255;
      int b = rgb & 255;
      return (int)(r + (255 - r) * k) << 16 | (int)(g + (255 - g) * k) << 8 | (int)(b + (255 - b) * k);
   }

   private static float ease(float t) {
      float k = 1.0F - Math.max(0.0F, Math.min(1.0F, t));
      return 1.0F - k * k * k;
   }

   /** A fixed random number 0..1 for (i, salt). */
   private static float hash(int i, int salt) {
      int h = i * 374761393 + salt * 668265263;
      h = (h ^ h >>> 13) * 1274126177;
      h ^= h >>> 16;
      return (h & 0xFFFFFF) / (float)0x1000000;
   }
}
