package com.astra.gui;

import com.astra.Accounts;
import com.astra.MiniMeFeature;
import com.astra.compat.Gui;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * The account switcher on the title screen and the server list: a glass card at the top left with
 * your head and name; click it and a list of your accounts drops down (click one to switch,
 * ✕ to forget it), with "+ Add account" at the bottom (Microsoft sign-in in the astra menu).
 */
public final class AccountSwitcher {
   private static final int X = 8;
   private static final int Y = 8;
   private static final int W = 160;
   private static final int CARD_H = 28;
   private static final int ROW_H = 24;

   private static boolean open;
   private static String message = "";
   private static boolean busy;

   private record Row(String name, UUID uuid, Accounts.Account account) {
   }

   private AccountSwitcher() {
   }

   private static List<Row> rows() {
      List<Row> out = new ArrayList<>();
      User launcher = Accounts.launcherUser();
      if (launcher != null) {
         out.add(new Row(launcher.getName(), launcher.getProfileId(), null));
      }

      for (Accounts.Account a : Accounts.list()) {
         if (out.stream().noneMatch(r -> a.uuid.equals(r.uuid))) {
            out.add(new Row(a.name, a.uuid, a));
         }
      }

      return out;
   }

   private static int dropY() {
      return Y + CARD_H + 6;
   }

   private static int dropH(int n) {
      return 22 + n * ROW_H + 4 + 26 + 8;
   }

   private static void head(GuiGraphics ctx, String name, int x, int y, int size) {
      Identifier skin = MiniMeFeature.skinTexture(name);
      if (skin == null) {
         AstraScreen.round(ctx, x, y, size, size, 0xFF3A3A44);
         return;
      }

      // Face (8,8) and hat layer (40,8) of a 64x64 skin.
      Gui.region(ctx, skin, x, y, size, size, 8, 8, 8, 8, 64, 64);
      Gui.region(ctx, skin, x, y, size, size, 40, 8, 8, 8, 64, 64);
   }

   /** 0 = closed, 1 = open: eased towards where it should be every frame (the list unfolds and folds away). */
   private static float shown;
   private static long lastFrame;

   private static float ease(float t) {
      float u = 1.0F - Math.max(0.0F, Math.min(1.0F, t));
      return 1.0F - u * u * u;
   }

   private static int alpha(int argb, float a) {
      return Math.round((argb >>> 24) * Math.max(0.0F, Math.min(1.0F, a))) << 24 | argb & 0xFFFFFF;
   }

   public static void render(Screen screen, GuiGraphics ctx, int mx, int my) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      long now = System.currentTimeMillis();
      float dt = lastFrame == 0L ? 0.016F : Math.min(0.1F, (now - lastFrame) / 1000.0F);
      lastFrame = now;
      shown += ((open ? 1.0F : 0.0F) - shown) * Math.min(1.0F, dt * 14.0F);
      if (Math.abs(shown - (open ? 1.0F : 0.0F)) < 0.002F) {
         shown = open ? 1.0F : 0.0F;
      }

      if (com.astra.gui.lab.Lab.on() && !com.astra.gui.lab.Lab.drawing()) {
         renderLab(ctx, mx, my);
         return;
      }

      String me = mc.getUser().getName();
      int accent = com.astra.MenuTheme.accent();
      boolean hoverCard = mx >= X && mx < X + W && my >= Y && my < Y + CARD_H;
      // The card: calm until you point at it, then it lights up with your accent along the left edge.
      com.astra.MenuTheme.shadow(ctx, X, Y, W, CARD_H, 8, 4, hoverCard || open ? 70 : 30);
      AstraScreen.round(ctx, X, Y, W, CARD_H, hoverCard || open ? 0x46FFFFFF : 0x1AFFFFFF);
      AstraScreen.outline(ctx, X, Y, W, CARD_H, hoverCard || open ? alpha(accent | 0xFF000000, 0.75F) : 0x28FFFFFF);
      if (hoverCard || open) {
         ctx.fill(X + 1, Y + 6, X + 3, Y + CARD_H - 6, accent | 0xFF000000);
      }

      head(ctx, me, X + 6, Y + 5, 18);
      ctx.drawString(font, font.plainSubstrByWidth(me, W - 52), X + 30, Y + 5, 0xFFFFFFFF, true);
      Gui.push(ctx);
      Gui.translate(ctx, X + 30, Y + 16);
      Gui.scale(ctx, 0.75F, 0.75F);
      ctx.drawString(font, busy ? "Switching…" : "Playing", 0, 0, busy ? 0xFFFFD27A : 0xFF8EE6A0, false);
      Gui.pop(ctx);
      // the arrow points down while the list is open
      ctx.drawString(font, shown > 0.5F ? "▾" : "▸", X + W - 14, Y + 10, hoverCard || open ? 0xFFFFFFFF : 0xFF9A9AA6, false);
      if (shown <= 0.01F) {
         return;
      }

      List<Row> rows = rows();
      int y0 = dropY();
      int full = dropH(rows.size());
      float k = ease(shown);
      int h = Math.max(8, Math.round(full * k));
      com.astra.MenuTheme.shadow(ctx, X, y0, W, h, 10, 6, Math.round(90 * k));
      AstraScreen.round(ctx, X, y0, W, h, alpha(0xEE101014, k));
      AstraScreen.outline(ctx, X, y0, W, h, alpha(0x40FFFFFF, k));
      ctx.enableScissor(X, y0, X + W, y0 + h);
      Gui.push(ctx);
      Gui.translate(ctx, X + 10, y0 + 9);
      Gui.scale(ctx, 0.75F, 0.75F);
      ctx.drawString(font, "ACCOUNTS · " + rows.size(), 0, 0, alpha(0xFF8A8A96, k), false);
      Gui.pop(ctx);
      UUID current = Accounts.current();
      int y = y0 + 22;
      int i = 0;
      for (Row r : rows) {
         // each row slides in a moment after the one above it
         float ri = ease(shown * 1.6F - i * 0.12F);
         int slide = Math.round((1.0F - ri) * 10.0F);
         boolean active = r.uuid.equals(current);
         boolean hover = open && mx >= X + 6 && mx < X + W - 6 && my >= y && my < y + ROW_H - 2;
         if (hover || active) {
            AstraScreen.round(ctx, X + 6 + slide, y, W - 12, ROW_H - 2, alpha(active ? 0x30FFFFFF : 0x1CFFFFFF, ri));
         }

         if (active) {
            ctx.fill(X + 6 + slide, y + 4, X + 8 + slide, y + ROW_H - 6, alpha(accent | 0xFF000000, ri));
         }

         head(ctx, r.name, X + 11 + slide + (hover ? 1 : 0), y + 3, 16);
         ctx.drawString(font, font.plainSubstrByWidth(r.name, W - 70), X + 33 + slide, y + 7, alpha(active ? 0xFFFFFFFF : hover ? 0xFFEDEDF5 : 0xFFC8C8D0, ri), false);
         if (active) {
            ctx.drawString(font, "●", X + W - 16, y + 7, alpha(0xFF7CE38B, ri), false);
         } else if (hover && r.account != null) {
            boolean onX = mx >= X + W - 20;
            ctx.drawString(font, "✕", X + W - 17, y + 7, onX ? 0xFFFF6B6B : 0xFF8A8A96, false);
         } else if (hover) {
            ctx.drawString(font, "↵", X + W - 17, y + 7, 0xFF9A9AA6, false);
         }

         y += ROW_H;
         i++;
      }

      y += 4;
      boolean hoverAdd = open && mx >= X + 6 && mx < X + W - 6 && my >= y && my < y + 22;
      float ai = ease(shown * 1.6F - i * 0.12F);
      AstraScreen.round(ctx, X + 6, y, W - 12, 22, alpha(hoverAdd ? accent | 0x60000000 : 0x22FFFFFF, ai));
      AstraScreen.outline(ctx, X + 6, y, W - 12, 22, alpha(hoverAdd ? accent | 0xC0000000 : 0x18FFFFFF, ai));
      String add = "+   Add account";
      ctx.drawString(font, add, X + (W - font.width(add)) / 2, y + 7, alpha(0xFFE6E6EE, ai), false);
      ctx.disableScissor();
      if (!message.isEmpty()) {
         ctx.drawString(font, font.plainSubstrByWidth(message, 300), X + 2, y0 + full + 4, 0xFFFFB86B, true);
      }
   }

   /** Glass / Graphite: the same card and list, as rounded glass with Astra fonts and line icons. */
   private static void renderLab(GuiGraphics ctx, int mx, int my) {
      Minecraft mc = Minecraft.getInstance();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      String me = mc.getUser().getName();
      boolean hoverCard = mx >= X && mx < X + W && my >= Y && my < Y + CARD_H;
      float hc = hoverCard || open ? 1.0F : 0.0F;
      List<Row> rows = rows();
      int y0 = dropY();
      int full = dropH(rows.size());
      float k = ease(shown);
      float h = Math.max(8.0F, full * k);
      UUID current = Accounts.current();
      float cr = Math.min(d.panelRadius * 0.5F, CARD_H / 2.0F);
      // pass 1: shapes
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.shadow(X, Y + (d.seeThrough ? 0.0F : 2.0F), W, CARD_H, cr, 8.0F, d.softShadow, d.seeThrough);
      com.astra.gui.lab.Lab.rect(X, Y, W, CARD_H, cr, com.astra.gui.lab.Lab.mix(d.window, d.cardHover, hc * 0.5F), d.windowLow);
      com.astra.gui.lab.Lab.border(X, Y, W, CARD_H, cr, 1.0F, com.astra.gui.lab.Lab.mix(d.windowLine, d.accent, hc * 0.6F), d.windowLineLow);
      com.astra.gui.lab.Lab.rect(X + 5.0F, Y + 4.0F, 20.0F, 20.0F, 6.0F, d.wellFill);
      if (shown > 0.01F) {
         float r = Math.min(d.panelRadius * 0.5F, 12.0F);
         com.astra.gui.lab.Lab.alpha(k);
         com.astra.gui.lab.Lab.shadow(X, y0 + (d.seeThrough ? 0.0F : 3.0F), W, h, r, 12.0F, d.shadow, d.seeThrough);
         com.astra.gui.lab.Lab.rect(X, y0, W, h, r, d.seeThrough ? 0xD80C1220 : d.window, d.seeThrough ? 0xE8080C18 : d.windowLow);
         com.astra.gui.lab.Lab.border(X, y0, W, h, r, 1.0F, d.windowLine, d.windowLineLow);
         com.astra.gui.lab.Lab.clip(X, y0, W, h);
         int y = y0 + 22;
         int i = 0;
         for (Row row : rows) {
            float ri = ease(shown * 1.6F - i * 0.12F);
            float slide = (1.0F - ri) * 10.0F;
            boolean active = row.uuid.equals(current);
            boolean hover = open && mx >= X + 6 && mx < X + W - 6 && my >= y && my < y + ROW_H - 2;
            com.astra.gui.lab.Lab.alpha(k * ri);
            if (hover || active) {
               float rr = Math.min(d.rowRadius * 0.5F, (ROW_H - 2) / 2.0F);
               com.astra.gui.lab.Lab.rect(X + 6 + slide, y, W - 12, ROW_H - 2, rr, active ? d.selected : d.cardHover, active ? d.selectedLow : d.cardHover);
               if (active) {
                  com.astra.gui.lab.Lab.border(X + 6 + slide, y, W - 12, ROW_H - 2, rr, 1.0F, d.selectedLine, d.selectedLow);
               }
            }

            com.astra.gui.lab.Lab.rect(X + 10 + slide, y + 2, 18.0F, 18.0F, 5.0F, d.wellFill);
            y += ROW_H;
            i++;
         }

         y += 4;
         boolean hoverAdd = open && mx >= X + 6 && mx < X + W - 6 && my >= y && my < y + 22;
         com.astra.gui.lab.Lab.alpha(k * ease(shown * 1.6F - i * 0.12F));
         com.astra.gui.lab.Lab.rect(X + 6, y, W - 12, 22.0F, 11.0F, hoverAdd ? com.astra.gui.lab.Lab.fade(d.accent, 0.25F) : d.control);
         com.astra.gui.lab.Lab.border(X + 6, y, W - 12, 22.0F, 11.0F, 1.0F, hoverAdd ? com.astra.gui.lab.Lab.fade(d.accent, 0.7F) : d.controlLine, d.controlLine);
         com.astra.gui.lab.Lab.unclip();
         com.astra.gui.lab.Lab.alpha(1.0F);
      }

      com.astra.gui.lab.Lab.end();
      // pass 2: the heads (skin textures)
      head(ctx, me, X + 7, Y + 6, 16);
      if (shown > 0.01F) {
         ctx.enableScissor(X, y0, X + W, y0 + Math.round(h));
         int y = y0 + 22;
         int i = 0;
         for (Row row : rows) {
            float ri = ease(shown * 1.6F - i * 0.12F);
            if (ri > 0.3F) {
               head(ctx, row.name, X + 11 + Math.round((1.0F - ri) * 10.0F), y + 3, 16);
            }

            y += ROW_H;
            i++;
         }

         ctx.disableScissor();
      }

      // pass 3: text and icons
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, me, W - 52.0F), X + 30.0F, Y + 10.0F, d.text);
      com.astra.gui.lab.Lab.rect(X + 30.0F, Y + 17.5F, 4.0F, 4.0F, 2.0F, busy ? 0xFFFFD27A : 0xFF8EE6A0);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.5F, busy ? "Switching..." : "Playing", X + 37.0F, Y + 19.5F, d.muted);
      com.astra.gui.lab.Lab.icon(shown > 0.5F ? com.astra.gui.lab.Icon.CHEVRON : com.astra.gui.lab.Icon.NEXT, X + W - 13.0F, Y + CARD_H / 2.0F, 8.0F, d.iconStroke, hoverCard || open ? d.text : d.muted);
      if (shown > 0.01F) {
         com.astra.gui.lab.Lab.clip(X, y0, W, h);
         com.astra.gui.lab.Lab.alpha(k);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 6.2F, "ACCOUNTS  " + rows.size(), X + 10.0F, y0 + 11.0F, d.muted);
         int y = y0 + 22;
         int i = 0;
         for (Row row : rows) {
            float ri = ease(shown * 1.6F - i * 0.12F);
            float slide = (1.0F - ri) * 10.0F;
            boolean active = row.uuid.equals(current);
            boolean hover = open && mx >= X + 6 && mx < X + W - 6 && my >= y && my < y + ROW_H - 2;
            com.astra.gui.lab.Lab.alpha(k * ri);
            float cy = y + (ROW_H - 2) / 2.0F;
            com.astra.gui.lab.Lab.text(active ? com.astra.gui.lab.Lab.SEMIBOLD : com.astra.gui.lab.Lab.MEDIUM, 7.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.5F, row.name, W - 70.0F), X + 33 + slide, cy, active || hover ? d.text : d.muted);
            if (active) {
               com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.CHECK, X + W - 15.0F, cy, 8.0F, d.iconStroke + 0.3F, 0xFF7CE38B);
            } else if (hover && row.account != null) {
               boolean onX = mx >= X + W - 20;
               com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.CLOSE, X + W - 15.0F, cy, 7.0F, d.iconStroke, onX ? 0xFFFF6B6B : d.muted);
            } else if (hover) {
               com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.NEXT, X + W - 15.0F, cy, 7.5F, d.iconStroke, d.muted);
            }

            y += ROW_H;
            i++;
         }

         y += 4;
         com.astra.gui.lab.Lab.alpha(k * ease(shown * 1.6F - i * 0.12F));
         String add = "Add account";
         float aw = 11.0F + com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, add);
         float ax = X + (W - aw) / 2.0F;
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.PLUS, ax + 3.5F, y + 11.0F, 7.5F, d.iconStroke, d.text);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, add, ax + 11.0F, y + 11.0F, d.text);
         com.astra.gui.lab.Lab.unclip();
         com.astra.gui.lab.Lab.alpha(1.0F);
         if (!message.isEmpty()) {
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, message, 300.0F), X + 2.0F, y0 + full + 8.0F, 0xFFFFB86B);
         }
      }

      com.astra.gui.lab.Lab.end();
   }

   /** True when the click was ours (the screen then ignores it). */
   public static boolean click(Screen screen, double mx, double my) {
      if (mx >= X && mx < X + W && my >= Y && my < Y + CARD_H) {
         open = !open;
         message = "";
         return true;
      }

      if (!open) {
         return false;
      }

      List<Row> rows = rows();
      int y0 = dropY();
      if (mx < X || mx >= X + W || my < y0 || my >= y0 + dropH(rows.size())) {
         open = false;
         return false;
      }

      int y = y0 + 22;
      for (Row r : rows) {
         if (my >= y && my < y + ROW_H - 2) {
            if (r.uuid.equals(Accounts.current()) || busy) {
               return true;
            }

            if (r.account != null && mx >= X + W - 20) {
               Accounts.remove(r.uuid);
               return true;
            }

            switchTo(screen, r);
            return true;
         }

         y += ROW_H;
      }

      y += 4;
      if (my >= y && my < y + 22) {
         open = false;
         AstraScreen m = new AstraScreen(screen);
         Minecraft.getInstance().setScreen(m);
         m.showAccounts();
      }

      return true;
   }

   private static void switchTo(Screen screen, Row r) {
      Minecraft mc = Minecraft.getInstance();
      if (r.account == null) {
         String err = Accounts.switchToLauncher();
         done(screen, err);
         return;
      }

      busy = true;
      message = "Switching to " + r.name + "…";
      Accounts.switchTo(r.account).thenAccept(err -> mc.execute(() -> done(screen, err)));
   }

   private static void done(Screen screen, String err) {
      busy = false;
      message = err == null ? "" : err;
      if (err == null) {
         open = false;
         // The title screen shows the new name everywhere.
         if (Minecraft.getInstance().screen == screen) {
            screen.init(screen.width, screen.height);
         }
      }
   }
}
