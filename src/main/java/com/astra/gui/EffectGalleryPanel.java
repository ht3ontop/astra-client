package com.astra.gui;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.astra.Trails;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Kill effects and mace effects as a gallery: a search box and category chips over a grid of big animated
 * tiles on the left, a large live preview of the picked effect (or its animated icon when you're not in a
 * world) on the right, with colour, size and sound right under it.
 */
final class EffectGalleryPanel extends PanelBase {
   private static final String[] KILL_CATS = {"All", "Drawn", "Particles", "Winter", "Animations"};
   private static final String[] MACE_CATS = {"All", "Effects", "Animations"};
   private static final String[] MACE_ICONS = {"ring", "freeze", "lightning", "blackhole", "meteor", "crater", "anime", "gravity", "shatter", "meteor", "damage", "moon"};
   private final boolean kill;
   private final TrailsPanel icons;
   private int cat;
   private String search = "";
   private net.minecraft.client.gui.components.EditBox box;
   private float scrollPx;
   private final Glide glide = new Glide();

   private ColourPopup popup;
   private Slider drag;

   private record Slider(int x, int w, double min, double max, double snap, DoubleConsumer set) {
   }

   private record Tile(String name, String icon, boolean selected, Runnable pick) {
   }

   EffectGalleryPanel(AstraScreen screen, Font font, boolean kill) {
      super(screen, font);
      this.kill = kill;
      this.icons = new TrailsPanel(screen, font);
   }

   @Override
   protected void init() {
      this.box = this.field(0, 0, 100, "Search effects", this.search, 30);
   }

   private static int card() {
      return AstraScreen.withAlpha(0x000000, 90);
   }

   private int colour() {
      return this.kill ? Effects.killColor : Effects.maceColor;
   }

   private void setColour(int rgb) {
      // one colour for the effects and the animations
      if (this.kill) {
         Effects.killColor = rgb;
         com.astra.styles.StyleFx.killColor = rgb & 0xFFFFFF;
      } else {
         Effects.maceColor = rgb;
         com.astra.styles.StyleFx.maceColor = rgb & 0xFFFFFF;
      }

      Effects.save();
      com.astra.styles.StyleFx.save();
   }

   /** Icon for one of the kill animations (the big 3D ones). */
   private static String animIcon(String id) {
      return switch (id) {
         case "lightning", "shockwave", "pillar", "popup", "soul", "ufo", "blackhole", "meteor", "grave", "snap", "rocket", "anvil", "tornado", "freeze" -> id;
         case "blacklightning", "thunderstorm" -> "lightning";
         case "frostbolt" -> "freeze";
         case "sworddrop", "blades", "katana" -> "p:fall:DDE6F0";
         case "dragon" -> "p:spiral:B26BFF";
         case "reaper" -> "p:rise:3A3A55";
         case "fireworks", "nova", "cage" -> "p:burst";
         case "halo" -> "p:rise:FFE9A0";
         case "vortex" -> "p:spiral:6BD6FF";
         case "heart" -> "p:rise:FF6B9A";
         default -> "p:burst";
      };
   }

   private static String maceAnimIcon(String id) {
      return switch (id) {
         case "ring", "crater", "lightning", "anime", "meteor", "shatter", "gravity", "damage", "blackhole" -> id;
         case "twinwave", "nova" -> "shockwave";
         case "firemeteor" -> "meteor";
         case "thunder" -> "lightning";
         case "cracks" -> "crater";
         case "runes" -> "gravity";
         case "crystals" -> "freeze";
         case "blades" -> "anime";
         case "windburst" -> "tornado";
         default -> "ring";
      };
   }

   private static boolean animOn() {
      return com.astra.styles.KillEffect.valid(com.astra.styles.StyleFx.killEffect);
   }

   private static boolean maceAnimOn() {
      return com.astra.styles.MaceEffect.valid(com.astra.styles.StyleFx.maceEffect);
   }

   private static void pickAnim(String id) {
      com.astra.styles.StyleFx.killEffect = id;
      Effects.killEffect = Effects.KillEffect.OFF;
      com.astra.styles.StyleFx.save();
      restartPreview("kill");
   }

   private static void pickMaceAnim(String id) {
      com.astra.styles.StyleFx.maceEffect = id;
      Effects.maceRing = false;
      com.astra.styles.StyleFx.save();
      restartPreview("mace");
   }

   private static void clearAnims(boolean kill) {
      if (kill) {
         com.astra.styles.StyleFx.killEffect = "off";
      } else {
         com.astra.styles.StyleFx.maceEffect = "off";
      }

      com.astra.styles.StyleFx.save();
   }

   /** The live preview plays the new pick right away instead of finishing the old one. */
   private static void restartPreview(String what) {
      if (com.astra.EffectPreview.live()) {
         com.astra.EffectPreview.start(what);
      }
   }

   private static String killIcon(Effects.KillEffect k) {
      return switch (k) {
         case LIGHTNING -> "lightning";
         case SHOCKWAVE -> "shockwave";
         case LIGHT_PILLAR -> "pillar";
         case POPUP -> "popup";
         case SOUL, SOULS -> "soul";
         case DRONE -> "ufo";
         case BLACK_HOLE -> "blackhole";
         case METEOR -> "meteor";
         case GRAVESTONE -> "grave";
         case SNAP -> "snap";
         case ROCKET -> "rocket";
         case ANVIL -> "anvil";
         case TORNADO -> "tornado";
         case ICE_STATUE, FROST -> "freeze";
         case OBSIDIAN_CUT -> "glasscut";
         case FIREWORK -> "p:burst:multi";
         case EXPLOSION -> "p:flash:FF8A2A";
         case BLOOD -> "p:fall:C81E2B";
         case HEARTS -> "p:rise:FF5C8A";
         case TOTEM -> "p:burst:7CE38B";
         case ENDER -> "p:spiral:B26BFF";
         case CONFETTI -> "p:fall:multi";
         case FLAMES, FLAME_CROWN -> "p:rise:FF7A1A";
         case ANGEL, WINGS, ASCENSION -> "p:rise:FFF3B0";
         case SONIC_BOOM -> "p:ring:3FE0FF";
         case INK -> "p:burst:3A3A55";
         case CHERRY -> "p:fall:FFB3D0";
         case VORTEX, RUNE_SEAL -> "p:spiral";
         case NOTES -> "p:rise:7AD7FF";
         case PIXEL_BURST, SHATTER, GIFT -> "p:burst";
         case BLIZZARD -> "p:fall:E6F4FF";
         case ICE_SPIKES -> "p:rise:9EE3FF";
         case STARFALL -> "p:fall:FFE27A";
         case BALLOON -> "p:rise:multi";
         case VAMPIRE -> "p:spiral:A0101A";
         case STONE_STATUE, GLITCH -> "p:flash";
         case WITHERING -> "p:fall:5A5A66";
         case ASHES -> "p:fall:9A9AA6";
         case SKY_BEAM, ORBITAL_BEAM -> "pillar";
         case VOID_BEAM -> "p:rise:B04DFF";
         case ICE_BEAM -> "p:rise:CFF4FF";
         case SNOW_CLOUD -> "p:fall:FFFFFF";
         case STARDUST -> "p:spiral:FFD54A";
         case FIRE_RING -> "p:ring:FF9A1A";
         default -> "p:burst";
      };
   }

   private static int hex(String h, int fallback, float u) {
      if (h == null || h.isEmpty()) {
         return fallback;
      }

      if (h.equals("multi")) {
         return java.awt.Color.HSBtoRGB(u % 1.0F, 0.6F, 1.0F) & 0xFFFFFF;
      }

      return Integer.parseInt(h, 16);
   }

   private static void px(GuiGraphics c, float x, float y, float r, float a, int rgb) {
      if (a < 0.03F) {
         return;
      }

      int s = Math.max(1, Math.round(r));
      int ix = Math.round(x - s / 2.0F);
      int iy = Math.round(y - s / 2.0F);
      c.fill(ix, iy, ix + s, iy + s, (int)(Math.min(1.0F, a) * 255.0F) << 24 | rgb & 0xFFFFFF);
   }

   /** A drawn effect icon: Trails' own ones, or a generic animated pattern ("p:burst", "p:rise:FF7A1A"...). */
   private void drawIcon(GuiGraphics c, String kind, float cx, float cy, float s, float t, int rgb) {
      if (!kind.startsWith("p:")) {
         TrailsPanel.icon(c, this.font, kind, cx, cy, s, t, rgb);
         return;
      }

      String[] p = kind.split(":");
      String name = p[1];
      String colour = p.length > 2 ? p[2] : null;
      int base = colour == null ? rgb : -1;
      for (int i = 0; i < 14; i++) {
         float u = i / 14.0F;
         int col = base != -1 ? base : hex(colour, rgb, u);
         switch (name) {
            case "burst" -> {
               double ang = Math.PI * 2 * u + 0.4;
               float rad = (0.06F + 0.42F * t) * s * (0.7F + 0.3F * (i % 3) / 2.0F);
               px(c, cx + (float)Math.cos(ang) * rad, cy + (float)Math.sin(ang) * rad, 3.0F - 1.5F * t, 1.0F - t, col);
            }
            case "rise" -> {
               float f = (t + u) % 1.0F;
               float x = cx + ((i % 5) - 2) * s * 0.14F + (float)Math.sin(f * 6.0F + i) * s * 0.05F;
               px(c, x, cy + s * 0.4F - f * s * 0.8F, 3.0F, (float)Math.sin(f * Math.PI), col);
            }
            case "fall" -> {
               float f = (t + u) % 1.0F;
               float x = cx + ((i % 5) - 2) * s * 0.14F + (float)Math.sin(f * 5.0F + i) * s * 0.04F;
               px(c, x, cy - s * 0.4F + f * s * 0.8F, 3.0F, (float)Math.sin(f * Math.PI), col);
            }
            case "ring" -> {
               float rad = (0.08F + 0.42F * ((t + (i % 2) * 0.35F) % 1.0F)) * s;
               double ang = Math.PI * 2 * u * 2.0;
               px(c, cx + (float)Math.cos(ang) * rad, cy + (float)Math.sin(ang) * rad * 0.5F, 2.0F, 1.0F - (t + (i % 2) * 0.35F) % 1.0F, col);
            }
            case "spiral" -> {
               double ang = u * 9.0 + t * Math.PI * 2;
               float rad = (0.05F + 0.4F * u) * s;
               px(c, cx + (float)Math.cos(ang) * rad, cy + (float)Math.sin(ang) * rad * 0.7F, 2.5F, 0.3F + 0.7F * (1.0F - u), col);
            }
            default -> {
               // flash: a bright core and rays
               double ang = Math.PI * 2 * u * 2.0;
               float rad = (0.05F + 0.45F * t) * s * (i % 2 == 0 ? 1.0F : 0.6F);
               px(c, cx + (float)Math.cos(ang) * rad, cy + (float)Math.sin(ang) * rad, 2.5F, 1.0F - t, col);
               if (i == 0) {
                  px(c, cx, cy, 8.0F * (1.0F - t) + 2.0F, 1.0F - t * 0.8F, 0xFFFFFF);
               }
            }
         }
      }
   }

   private static int killCat(Effects.KillEffect k) {
      if (k.label.startsWith("❄")) {
         return 3;
      }

      return k.render != null ? 1 : 2;
   }

   private static String initials(String name) {
      StringBuilder b = new StringBuilder();
      for (String w : name.replaceAll("[^A-Za-z0-9 ]", "").trim().split(" +")) {
         if (!w.isEmpty() && b.length() < 2) {
            b.append(w.charAt(0));
         }
      }

      return b.toString();
   }

   private static String clean(String label) {
      return label.replaceAll("^[✦❄]\\s*", "");
   }

   private List<Tile> tiles() {
      List<Tile> out = new ArrayList<>();
      String q = this.search.trim().toLowerCase(Locale.ROOT);
      if (this.kill) {
         out.add(new Tile("None", "", Effects.killEffect == Effects.KillEffect.OFF && !animOn(), () -> {
            Effects.killEffect = Effects.KillEffect.OFF;
            clearAnims(true);
         }));
         // The big animations first (they were their own module before 2.0.59).
         if (this.cat == 0 || this.cat == 4) {
            for (String[] a : com.astra.styles.KillEffect.EFFECTS) {
               if (!q.isEmpty() && !a[1].toLowerCase(Locale.ROOT).contains(q)) {
                  continue;
               }

               out.add(new Tile(a[1], animIcon(a[0]), a[0].equals(com.astra.styles.StyleFx.killEffect), () -> pickAnim(a[0])));
            }
         }

         for (Effects.KillEffect k : Effects.KillEffect.values()) {
            if (k == Effects.KillEffect.OFF || this.cat == 4 || this.cat > 0 && killCat(k) != this.cat || !q.isEmpty() && !k.label.toLowerCase(Locale.ROOT).contains(q)) {
               continue;
            }

            out.add(new Tile(clean(k.label), killIcon(k), Effects.killEffect == k, () -> {
               Effects.killEffect = k;
               clearAnims(true);
               restartPreview("kill");
            }));
         }
      } else {
         out.add(new Tile("None", "", !Effects.maceRing && !maceAnimOn(), () -> {
            Effects.maceRing = false;
            clearAnims(false);
         }));
         if (this.cat != 1) {
            for (String[] a : com.astra.styles.MaceEffect.EFFECTS) {
               if (!q.isEmpty() && !a[1].toLowerCase(Locale.ROOT).contains(q)) {
                  continue;
               }

               out.add(new Tile(a[1], maceAnimIcon(a[0]), a[0].equals(com.astra.styles.StyleFx.maceEffect), () -> pickMaceAnim(a[0])));
            }
         }

         for (int i = 0; i < Effects.MACE_STYLES.length && this.cat != 2; i++) {
            if (!q.isEmpty() && !Effects.MACE_STYLES[i].toLowerCase(Locale.ROOT).contains(q)) {
               continue;
            }

            int idx = i;
            out.add(new Tile(Effects.MACE_STYLES[i], MACE_ICONS[i], Effects.maceRing && Effects.maceStyle == i, () -> {
               Effects.maceRing = true;
               Effects.maceStyle = idx;
               clearAnims(false);
               restartPreview("mace");
            }));
         }
      }

      return out;
   }

   private void act(Runnable r) {
      r.run();
      Effects.save();
   }

   // --- input ------------------------------------------------------------------------------------

   @Override
   boolean click(double mx, double my) {
      if (this.popup != null) {
         if (this.popup.click(mx, my)) {
            return true;
         }

         this.popup = null;
      }

      boolean r = super.click(mx, my);
      if (r) {
         Effects.save();
      }

      return r;
   }

   @Override
   boolean drag(double mx, double my) {
      if (this.popup != null && this.popup.dragging()) {
         this.popup.move(mx, my);
         return true;
      }

      if (this.drag != null) {
         this.apply(this.drag, mx);
         return true;
      }

      return false;
   }

   @Override
   void release() {
      if (this.popup != null) {
         this.popup.release();
      }

      if (this.drag != null) {
         this.drag = null;
         Effects.save();
      }
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scrollPx = Math.max(0.0F, this.scrollPx - (float)amount * 28.0F);
      return true;
   }

   private void apply(Slider s, double mx) {
      double f = Math.max(0.0, Math.min(1.0, (mx - s.x) / s.w));
      double v = s.min + (s.max - s.min) * f;
      if (s.snap > 0) {
         v = Math.round(v / s.snap) * s.snap;
      }

      s.set.accept(Math.max(s.min, Math.min(s.max, v)));
   }

   private void slider(GuiGraphics ctx, int x, int cy, int w, double min, double max, double snap, double value, DoubleConsumer set) {
      roundBox(ctx, x, cy - 2, w, 4, 0x40FFFFFF);
      float f = (float)Math.max(0.0, Math.min(1.0, (value - min) / (max - min)));
      roundBox(ctx, x, cy - 2, Math.max(4, Math.round(w * f)), 4, AstraScreen.withAlpha(MenuTheme.accent(), 230));
      roundBox(ctx, x + Math.round(w * f) - 4, cy - 4, 8, 8, 0xFFFFFFFF);
      Slider s = new Slider(x, w, min, max, snap, set);
      this.hit(x - 4, cy - 7, w + 8, 14, () -> {
         this.drag = s;
         this.apply(s, this.clickX);
      });
   }

   // --- drawing ----------------------------------------------------------------------------------

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      boolean wide = this.w >= 330;
      int gw = wide ? Math.min(this.w * 52 / 100, this.w - 190) : this.w;
      int top = this.y;
      float t = (System.currentTimeMillis() % 3000L) / 3000.0F;
      int rgb = this.colour();
      if (!wide) {
         // Narrow drawer: the preview sits on top, the grid below it.
         int pv = Math.max(56, Math.min(96, (this.bottom - this.y) * 36 / 100));
         this.preview(ctx, this.x, top, this.x + this.w, top + pv, null, t, rgb);
         top += pv + 6;
      }

      // Search box.
      int sw = Math.min(gw, 150);
      if (this.box != null) {
         this.box.setX(this.x);
         this.box.setY(top);
         this.box.setWidth(sw);
         this.box.setHeight(16);
         this.box.render(ctx, mx, my, 0.0F);
         String now = this.box.getValue();
         if (!now.equals(this.search)) {
            this.search = now;
            this.scrollPx = 0.0F;
            this.glide.jump(0);
         }
      }

      // Category chips.
      int cx = this.x + sw + 6;
      String[] cats = this.kill ? KILL_CATS : MACE_CATS;
      {
         for (int i = 0; i < cats.length; i++) {
            int cw = this.font.width(cats[i]) + 12;
            if (cx + cw > this.x + gw) {
               break;
            }

            boolean sel = this.cat == i;
            boolean hov = over(mx, my, cx, top, cw, 16);
            roundBox(ctx, cx, top, cw, 16, sel ? AstraScreen.withAlpha(MenuTheme.accent(), 90) : hov ? 0x26FFFFFF : card());
            this.text(ctx, cats[i], cx + 6, top + 4, sel || hov ? MenuTheme.text() : MenuTheme.subtext());
            int idx = i;
            this.hit(cx, top, cw, 16, () -> {
               this.cat = idx;
               this.scrollPx = 0.0F;
               this.glide.jump(0);

            });
            cx += cw + 3;
         }
      }

      int gy = top + 22;
      int gh = this.bottom - 12 - gy - (wide ? 0 : 26);
      List<Tile> tiles = this.tiles();
      Tile hover = null;
      int cols = Math.max(3, (gw + 4) / 58);
      int gap = 4;
      int ts = (gw - gap * (cols - 1)) / cols;
      int rowH = ts + 11;
      int rows = (tiles.size() + cols - 1) / cols;
      int content = rows * rowH;
      this.scrollPx = Math.max(0.0F, Math.min(this.scrollPx, Math.max(0, content - gh)));
      // Smooth scrolling: the tiles glide to the new place.
      int drawnPx = this.glide.follow(Math.round(this.scrollPx));
      ctx.enableScissor(this.x - 2, gy, this.x + gw + 2, gy + gh);
      for (int i = 0; i < tiles.size(); i++) {
         Tile tile = tiles.get(i);
         int tx = this.x + (i % cols) * (ts + gap);
         int ty = gy + (i / cols) * rowH - drawnPx;
         if (ty + rowH < gy || ty > gy + gh) {
            continue;
         }

         boolean hov = over(mx, my, tx, ty, ts, ts) && my >= gy && my < gy + gh;
         if (hov) {
            hover = tile;
         }

         roundBox(ctx, tx, ty, ts, ts, tile.selected ? AstraScreen.withAlpha(MenuTheme.accent(), 80) : hov ? 0x26FFFFFF : card());
         if (tile.selected) {
            outlineBox(ctx, tx, ty, ts, ts, AstraScreen.withAlpha(MenuTheme.accent(), 230));
         }

         ctx.enableScissor(tx + 1, Math.max(ty + 1, gy), tx + ts - 1, Math.min(ty + ts - 1, gy + gh));
         this.tileIcon(ctx, tile, tx, ty, ts, t, rgb, hov || tile.selected);
         ctx.disableScissor();
         String label = this.fit(tile.name, ts + 2);
         this.textCentered(ctx, label, tx + (ts - this.font.width(label)) / 2, tx + (ts) / 2.0F, ty + ts + 2, tile.selected || hov ? MenuTheme.text() : MenuTheme.subtext());
         if (hov) {
            this.hit(tx, Math.max(ty, gy), ts, Math.min(ts, gy + gh - Math.max(ty, gy)), () -> tile.pick.run());
         }
      }

      ctx.disableScissor();
      if (tiles.size() <= 1) {
         this.text(ctx, "Nothing found", this.x, gy + 4, MenuTheme.subtext());
      }

      if (content > gh) {
         int barH = Math.max(14, gh * gh / content);
         int barY = gy + (gh - barH) * drawnPx / Math.max(1, content - gh);
         roundBox(ctx, this.x + gw + 1, barY, 2, barH, AstraScreen.withAlpha(MenuTheme.accent(), 160));
      }

      this.text(ctx, "Only you see effects", this.x, this.bottom - 8, MenuTheme.subtext());

      // Preview + controls.
      int px = wide ? this.x + gw + 12 : this.x;
      int pw = wide ? this.w - gw - 12 : this.w;
      if (wide) {
         this.side(ctx, mx, my, px, top, pw, this.bottom - top - 12, hover, t, rgb);
      } else {
         this.colourRow(ctx, mx, my, this.x, this.bottom - 24, this.w);
      }

      if (this.popup != null) {
         this.popup.render(ctx, this.font, System.currentTimeMillis() / 1000.0);
      }
   }

   private void tileIcon(GuiGraphics ctx, Tile tile, int tx, int ty, int ts, float t, int rgb, boolean lively) {
      if (tile.name.equals("None")) {
         roundBox(ctx, tx + ts / 2 - 2, ty + ts / 2 - 2, 4, 4, 0x80808090);
         return;
      }

      this.drawIcon(ctx, tile.icon, tx + ts / 2.0F, ty + ts / 2.0F + ts * 0.07F, ts * 0.64F, lively ? t : 0.35F, rgb);
      if (tile.icon.isEmpty()) {
         String ini = initials(tile.name);
         ctx.drawString(this.font, ini, tx + (ts - this.font.width(ini)) / 2, ty + (ts - 8) / 2, AstraScreen.withAlpha(rgb, 235), false);
      }
   }

   /** The right column: the preview, then colour, size and sound. */
   private void side(GuiGraphics ctx, int mx, int my, int px, int top, int pw, int ph, Tile hover, float t, int rgb) {
      int controlsH = this.kill ? 94 : 74;
      int vh = Math.max(70, ph - controlsH);
      this.preview(ctx, px, top, px + pw, top + vh, hover, t, rgb);
      int y = top + vh + 8;
      this.colourRow(ctx, mx, my, px, y, pw);
      y += 22;
      if (this.kill) {
         String[] names = com.astra.KillSounds.NAMES;
         this.text(ctx, "Sound", px, y + 4, MenuTheme.text());
         int bw = Math.min(110, pw - 40);
         int bx = px + pw - bw;
         int cur = Math.floorMod(Effects.killSound, names.length);
         this.button(ctx, bx, y, 16, 16, "<", mx, my, false, () -> this.act(() -> {
            Effects.killSound = Math.floorMod(cur - 1, names.length);
            com.astra.KillSounds.test();
         }));
         this.button(ctx, bx + bw - 16, y, 16, 16, ">", mx, my, false, () -> this.act(() -> {
            Effects.killSound = Math.floorMod(cur + 1, names.length);
            com.astra.KillSounds.test();
         }));
         String nm = names[cur];
         this.text(ctx, this.fit(nm, bw - 40), bx + 20 + (bw - 40 - Math.min(this.font.width(nm), bw - 40)) / 2, y + 4, MenuTheme.text());
         y += 20;
         if (Effects.killSound != 0) {
            this.text(ctx, "Volume", px, y + 1, MenuTheme.subtext());
            this.slider(ctx, px + 44, y + 5, pw - 44 - 34, 0, 200, 5, Effects.killSoundVolume, v -> Effects.killSoundVolume = (int)Math.round(v));
            String v = Effects.killSoundVolume + "%";
            this.text(ctx, v, px + pw - this.font.width(v), y + 1, MenuTheme.subtext());
         }

         y += 20;
         if (animOn()) {
            boolean only = com.astra.styles.StyleFx.killOnlyMine;
            this.text(ctx, "Only my kills", px, y + 3, MenuTheme.text());
            int tx = px + pw - 22;
            roundBox(ctx, tx, y + 1, 22, 11, only ? AstraScreen.withAlpha(MenuTheme.accent(), 230) : 0x40FFFFFF);
            roundBox(ctx, only ? tx + 12 : tx + 1, y + 2, 9, 9, only ? 0xFFFFFFFF : 0xFFB0B4C0);
            this.hit(tx - 2, y - 1, 26, 15, () -> {
               com.astra.styles.StyleFx.killOnlyMine = !com.astra.styles.StyleFx.killOnlyMine;
               com.astra.styles.StyleFx.save();
            });
         }
      } else {
         this.text(ctx, "Size", px, y + 4, MenuTheme.text());
         this.slider(ctx, px + 44, y + 8, pw - 44 - 34, 25, 150, 5, Effects.maceSize, v -> {
            Effects.maceSize = (int)Math.round(v);
            com.astra.styles.StyleFx.maceSize = Math.max(25, Math.round(Effects.maceSize / 25.0F) * 25);
            com.astra.styles.StyleFx.save();
         });
         String v = Effects.maceSize + "%";
         this.text(ctx, v, px + pw - this.font.width(v), y + 4, MenuTheme.subtext());
         y += 20;
         this.text(ctx, "Heavy smash boom", px, y + 3, MenuTheme.text());
         int tx = px + pw - 22;
         roundBox(ctx, tx, y + 1, 22, 11, Effects.maceBoom ? AstraScreen.withAlpha(MenuTheme.accent(), 230) : 0x40FFFFFF);
         roundBox(ctx, Effects.maceBoom ? tx + 12 : tx + 1, y + 2, 9, 9, Effects.maceBoom ? 0xFFFFFFFF : 0xFFB0B4C0);
         this.hit(tx - 2, y - 1, 26, 15, () -> this.act(() -> Effects.maceBoom = !Effects.maceBoom));
      }
   }

   private void colourRow(GuiGraphics ctx, int mx, int my, int px, int y, int pw) {
      int cur = this.colour();
      int sel = -1;
      for (int i = 0; i < Trails.FX_COLOURS.length; i++) {
         if (Trails.paletteRgb(i) == (cur & 0xFFFFFF)) {
            sel = i;
         }
      }

      this.text(ctx, "Colour", px, y + 3, MenuTheme.text());
      int sw = 10;
      int gap = Math.max(3, Math.min(6, (pw - 50 - 7 * sw) / 6));
      int x0 = px + pw - 7 * sw - 6 * gap;
      for (int i = 0; i < 7; i++) {
         int sx = x0 + i * (sw + gap);
         boolean custom = i == 6;
         int col = custom ? cur : Trails.paletteRgb(i);
         boolean on = custom ? sel < 0 : i == sel;
         if (on || over(mx, my, sx - 3, y - 3, sw + 6, sw + 6)) {
            roundBox(ctx, sx - 2, y + 1, sw + 4, sw + 4, on ? 0xFFFFFFFF : 0x60FFFFFF);
            roundBox(ctx, sx - 1, y + 2, sw + 2, sw + 2, 0xFF101018);
         }

         roundBox(ctx, sx, y + 3, sw, sw, 0xFF000000 | col);
         int idx = i;
         this.hit(sx - 3, y, sw + 6, sw + 8, () -> {
            if (idx < 6) {
               this.setColour(Trails.paletteRgb(idx));
            } else {
               this.popup = new ColourPopup(this.kill ? "Kill colour" : "Mace colour", cur, (int)this.clickX - 60, (int)this.clickY + 12, this.x, this.x + this.w, this.y, this.bottom + 30, this::setColour);
            }
         });
      }
   }

   /** The mace preview shows the heavy smash (the Heavy chip). */
   private boolean heavyPreview;

   /** The preview: drawn by Astra (no stand-in in your world), the hovered or picked effect. */
   private void preview(GuiGraphics ctx, int x0, int y0, int x1, int y1, Tile hover, float t, int rgb) {
      roundBox(ctx, x0, y0, x1 - x0, y1 - y0, 0x50000000);
      String name = hover != null ? hover.name : this.pickedName();
      outlineBox(ctx, x0 - 1, y0 - 1, x1 - x0 + 2, y1 - y0 + 2, MenuTheme.edgeSoft());
      String kind = this.kill ? "kill" : this.heavyPreview ? "heavy" : "mace";
      // Off (and not hovering another tile): still plays what you would get, dimmed, with an "Off" chip.
      boolean off = hover == null && !this.kill && !(Effects.maceRing || com.astra.styles.MaceEffect.valid(com.astra.styles.StyleFx.maceEffect));
      GenPreview.draw(ctx, this.font, kind, name, rgb & 0xFFFFFF, x0, y0, x1, y1, (x0 + x1) / 2, (y0 + y1) / 2, off);
      this.previewCaption(ctx, "Preview · " + name, x0, x1, y1);
      if (!this.kill) {
         this.chip(ctx, x1 - 46, y0 + 3, "Heavy", this.heavyPreview, () -> this.heavyPreview = !this.heavyPreview);
      }
   }

   private void chip(GuiGraphics ctx, int x, int y, String label, boolean on, Runnable run) {
      int w = this.font.width(label) + 14;
      roundBox(ctx, x, y, w, 12, on ? AstraScreen.withAlpha(MenuTheme.accent(), 190) : 0xA0000000);
      this.text(ctx, label, x + 7, y + 2, on ? 0xFFFFFFFF : 0xFFB8BCC8);
      this.hit(x, y, w, 12, run);
   }

   private static String animName(String[][] list, String id) {
      for (String[] a : list) {
         if (a[0].equals(id)) {
            return a[1];
         }
      }

      return id;
   }

   private String pickedName() {
      if (this.kill) {
         if (animOn()) {
            return animName(com.astra.styles.KillEffect.EFFECTS, com.astra.styles.StyleFx.killEffect);
         }

         return Effects.killEffect == Effects.KillEffect.OFF ? "None" : clean(Effects.killEffect.label);
      }

      if (maceAnimOn()) {
         return animName(com.astra.styles.MaceEffect.EFFECTS, com.astra.styles.StyleFx.maceEffect);
      }

      return Effects.maceRing ? Effects.MACE_STYLES[Effects.maceStyle] : "None";
   }

   private String pickedIcon() {
      if (this.kill) {
         if (animOn()) {
            return animIcon(com.astra.styles.StyleFx.killEffect);
         }

         return Effects.killEffect == Effects.KillEffect.OFF ? "" : killIcon(Effects.killEffect);
      }

      if (maceAnimOn()) {
         return maceAnimIcon(com.astra.styles.StyleFx.maceEffect);
      }

      return Effects.maceRing ? MACE_ICONS[Effects.maceStyle] : "";
   }
}
