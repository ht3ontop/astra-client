package com.astra;

import com.astra.compat.Gui;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/**
 * The title screen and the pause menu in the glass look: their buttons are sorted into one tidy
 * column (others' buttons, like Mod Menu's "Mods", stay and get a place in it), a few vanilla
 * extras are tucked away, and astra's own buttons join them. The buttons themselves are drawn
 * as glass by AbstractButtonMixin.
 */
public final class GlassMenus {
   private static final Identifier ICON = Identifier.fromNamespaceAndPath("astra", "icon.png");
   private static final Identifier ICON_PREMIUM = Identifier.fromNamespaceAndPath("astra", "icon_premium.png");
   private static final int H = 20;
   private static final int GAP = 5;

   private GlassMenus() {
   }

   /** The translation key of a button's text, or "" (other mods' buttons, plain text). */
   public static String key(AbstractWidget w) {
      return w.getMessage().getContents() instanceof TranslatableContents t ? t.getKey() : "";
   }

   /** Leaving buttons get a warm rim. */
   public static boolean isDanger(AbstractWidget w) {
      String k = key(w);
      return k.equals("menu.disconnect") || k.equals("menu.returnToMenu") || k.equals("menu.quit");
   }

   private static boolean isMods(AbstractWidget w) {
      return w.getClass().getName().contains("modmenu") || w.getMessage().getString().startsWith("Mods");
   }

   private static AbstractWidget find(List<AbstractWidget> all, String key) {
      for (AbstractWidget w : all) {
         if (key(w).equals(key)) {
            return w;
         }
      }

      return null;
   }

   /** The small icon buttons (language, accessibility): matched by part of their key. */
   private static AbstractWidget findIcon(List<AbstractWidget> all, String part) {
      for (AbstractWidget w : all) {
         if (w.getWidth() <= 24 && key(w).contains(part)) {
            return w;
         }
      }

      return null;
   }

   private static AbstractWidget findMods(List<AbstractWidget> all) {
      for (AbstractWidget w : all) {
         if (isMods(w)) {
            return w;
         }
      }

      return null;
   }

   private static void place(AbstractWidget w, int x, int y, int width) {
      if (w != null) {
         w.setPosition(x, y);
         w.setWidth(width);
         w.setHeight(H);
      }
   }

   private static void hide(AbstractWidget w) {
      if (w != null) {
         w.visible = false;
         w.active = false;
      }
   }

   private static List<AbstractWidget> widgets(Screen screen) {
      List<AbstractWidget> out = new ArrayList<>();
      for (var e : Screens.getButtons(screen)) {
         if (e instanceof AbstractWidget w) {
            out.add(w);
         }
      }

      return out;
   }

   /** Moves the pause menu's button block so it sits in the middle (below the "Game Menu" title). */
   public static void centerButtons(Minecraft client, PauseScreen screen) {
      if (client.screen != screen || find(widgets(screen), "menu.returnToGame") == null) {
         return;
      }

      int top = Integer.MAX_VALUE;
      int bottom = Integer.MIN_VALUE;
      List<AbstractWidget> block = new ArrayList<>();
      List<AbstractWidget> labels = new ArrayList<>();
      for (AbstractWidget w : widgets(screen)) {
         // Corner buttons (GUI: Normal, Astra) stay where they are.
         if (!w.visible || w.getY() < 30) {
            continue;
         }

         // The "Game Menu" title is a text widget: it goes right above the buttons, not with its old gap.
         if (w instanceof net.minecraft.client.gui.components.StringWidget) {
            labels.add(w);
            continue;
         }

         block.add(w);
         top = Math.min(top, w.getY());
         bottom = Math.max(bottom, w.getY() + w.getHeight());
      }

      if (block.isEmpty()) {
         return;
      }

      // Title (9 px + 12 px gap) and buttons together sit in the middle of the screen.
      int titleRoom = labels.isEmpty() ? 0 : 21;
      int height = bottom - top + titleRoom;
      int newTop = Math.max(30 + titleRoom, (screen.height - height) / 2 + titleRoom);
      int dy = newTop - top;
      for (AbstractWidget w : block) {
         w.setY(w.getY() + dy);
      }

      for (AbstractWidget l : labels) {
         l.setY(newTop - titleRoom);
      }

      // The wardrobe card (you in your skin) left of the buttons.
      int left = Integer.MAX_VALUE;
      for (AbstractWidget w : block) {
         left = Math.min(left, w.getX());
      }

      com.astra.gui.TitleWardrobe.layoutLeft(screen, left, newTop, newTop + (bottom - top));
   }

   private static int columnWidth(Screen screen) {
      return Math.min(300, screen.width - 40);
   }

   // --- title screen --------------------------------------------------------------------------

   /** Top of the button column on the title screen (the logo sits above it). */
   private static int titleTop(Screen screen) {
      return Math.max(screen.height / 4 + 48, 96);
   }

   public static void title(Minecraft client, TitleScreen screen) {
      if (!Effects.customTitle) {
         // Normal title screen: keep Minecraft's buttons, only add the wardrobe card on their right.
         List<AbstractWidget> plain = widgets(screen);
         AbstractWidget first = find(plain, "menu.singleplayer");
         AbstractWidget quit = find(plain, "menu.quit");
         if (first == null || quit == null) {
            com.astra.gui.TitleWardrobe.hide();
         } else {
            com.astra.gui.TitleWardrobe.layoutLeft(screen, first.getX(), first.getY(), quit.getY() - 6);
         }

         return;
      }

      TitleSnow.opened();
      // astra's menu where Realms was.
      Button astra = Button.builder(Component.literal("Astra menu"), b -> client.setScreen(new com.astra.gui.AstraScreen(screen))).bounds(0, 0, 100, H).build();
      Screens.getButtons(screen).add(astra);
      layoutTitle(screen, astra);
      // Other mods add their buttons after this (Mod Menu's "Mods" in place of Realms, icon buttons at
      // Minecraft's old spots): sort the column once more right before the first frame.
      boolean[] again = {true};
      //#if MC >= 26.1
      //$$ net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeExtract(screen).register((s, ctx, mx, my, delta) -> {
      //#else
      net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, delta) -> {
      //#endif
         if (again[0]) {
            again[0] = false;
            layoutTitle(screen, astra);
         }
      });
   }

   /**
    * The title screen's buttons in Minecraft's own arrangement (a 200 px column, rows 24 px apart):
    * Singleplayer, Multiplayer, Astra menu | Mods, then [language] Options... | Quit Game [accessibility].
    * They keep Astra's button look (AbstractButtonMixin).
    */
   private static void layoutTitle(TitleScreen screen, Button astra) {
      List<AbstractWidget> all = widgets(screen);
      int w = 200;
      int x = screen.width / 2 - 100;
      int half = 98;
      int right = x + w - half;
      int y = titleTop(screen);
      int top = y;
      List<AbstractWidget> mine = new ArrayList<>();
      AbstractWidget single = find(all, "menu.singleplayer");
      AbstractWidget multi = find(all, "menu.multiplayer");
      place(single, x, y, w);
      int row2 = y + 24;
      place(multi, x, row2, w);
      int row3 = row2 + 24;
      hide(find(all, "menu.online"));
      // The old corner button is not needed with this one; the copyright line is drawn smaller (titleLogo).
      for (AbstractWidget o : all) {
         String m = o.getMessage().getString();
         if (m.equals("✦ Astra") || m.contains("Mojang AB")) {
            hide(o);
         }
      }

      // Astra menu | Mods where Realms is in Minecraft (Mod Menu's own spot).
      AbstractWidget mods = findMods(all);
      if (mods != null) {
         place(astra, x, row3, half);
         place(mods, right, row3, half);
      } else {
         place(astra, x, row3, w);
      }

      // Options row 12 px lower, like Minecraft's; the icon buttons sit outside the column, 4 px from it.
      y = row3 + 36;
      AbstractWidget lang = findIcon(all, "language");
      AbstractWidget access = findIcon(all, "accessibility");
      //#if MC >= 26.1
      //$$ // 26.x: the friends list button sits with the other icon buttons.
      //$$ AbstractWidget friends = all.stream().filter(o -> o instanceof net.minecraft.client.gui.components.FriendsButton).findFirst().orElse(null);
      //#else
      AbstractWidget friends = null;
      //#endif
      if (lang != null) {
         lang.setPosition(x - 24, y);
      }

      int end = x + w + 4;
      if (access != null) {
         access.setPosition(end, y);
         end += H + 4;
      }

      if (friends != null) {
         friends.setPosition(end, y);
         end += H + 4;
      }

      AbstractWidget options = find(all, "menu.options");
      AbstractWidget quit = find(all, "menu.quit");
      place(options, x, y, half);
      place(quit, right, y, half);
      for (AbstractWidget o : new AbstractWidget[]{single, multi, astra, mods, lang, access, friends, options, quit}) {
         if (o != null) {
            mine.add(o);
         }
      }

      // Other mods' icons in a strip right of the block (past the accessibility icon), one per row.
      lineUpStrays(screen, mine, x, Math.max(w, end - 4 - x), new int[]{top, row2, row3, y}, x + w + 4);
      // The wardrobe card on the left keeps room for you in your skin: it reaches up beside the logo.
      int cardTop = Math.max(40, Math.min(top, y + H - 108));
      com.astra.gui.TitleWardrobe.layoutLeft(screen, lang != null ? x - 24 : x, cardTop, y + H);
   }

   /**
    * Small icon buttons of other mods that sit on the column (they place themselves where Minecraft's own
    * buttons used to be) move to the first free spot right of it, so they cover none of the buttons.
    */
   private static void tidyStrays(Screen screen, List<AbstractWidget> mine, int x, int top, int w, int bottom) {
      List<AbstractWidget> all = widgets(screen);
      for (AbstractWidget s : all) {
         if (!s.visible || mine.contains(s) || s.getWidth() > 24 || s.getHeight() > 24) {
            continue;
         }

         boolean onColumn = false;
         for (AbstractWidget m : mine) {
            if (m.visible && overlaps(s.getX(), s.getY(), s.getWidth(), s.getHeight(), m)) {
               onColumn = true;
               break;
            }
         }

         if (!onColumn) {
            continue;
         }

         int sx = x + w + GAP;
         for (int sy = top; sy + s.getHeight() <= screen.height; sy += H + GAP) {
            boolean free = sx + s.getWidth() <= screen.width;
            for (AbstractWidget o : all) {
               if (o != s && o.visible && overlaps(sx, sy, s.getWidth(), s.getHeight(), o)) {
                  free = false;
                  break;
               }
            }

            if (free) {
               s.setPosition(sx, sy);
               break;
            }
         }
      }
   }

   /**
    * Title screen: small icon buttons of other mods (In-Game Account Switcher, ToadLib's config button...) that sit on
    * the column or just beside it go into a neat strip right of it, one per button row (same height and top edge as the
    * row), in the order they were on screen. More icons than rows continue below; with no room on the right they
    * stay where they are unless they cover a button (then the old free-spot search moves them).
    */
   private static void lineUpStrays(Screen screen, List<AbstractWidget> mine, int x, int w, int[] rows, int sx) {
      int bottom = rows[rows.length - 1] + H;
      List<AbstractWidget> strays = new ArrayList<>();
      for (AbstractWidget s : widgets(screen)) {
         if (!s.visible || mine.contains(s) || s.getWidth() > 24 || s.getHeight() > 24) {
            continue;
         }

         // On the column, or within a short reach of its right edge and between its top and bottom row.
         boolean near = s.getX() < x + w + 40 && s.getX() + s.getWidth() > x - 4 && s.getY() + s.getHeight() > rows[0] - 12 && s.getY() < bottom + 12;
         if (near) {
            strays.add(s);
         }
      }

      if (strays.isEmpty()) {
         return;
      }

      strays.sort((a, b) -> a.getY() != b.getY() ? Integer.compare(a.getY(), b.getY()) : Integer.compare(a.getX(), b.getX()));
      int slot = 0;
      List<AbstractWidget> left = new ArrayList<>();
      for (AbstractWidget s : strays) {
         int sy = slot < rows.length ? rows[slot] : bottom + GAP + (slot - rows.length) * (H + GAP);
         // Slots taken by the column's own icons (accessibility in the last row) are skipped.
         while (slotTaken(mine, sx, sy)) {
            slot++;
            sy = slot < rows.length ? rows[slot] : bottom + GAP + (slot - rows.length) * (H + GAP);
         }
         if (sx + s.getWidth() > screen.width - 2 || sy + s.getHeight() > screen.height - 2) {
            left.add(s);
            continue;
         }

         // Centred in the 20 px row when the icon is smaller.
         s.setPosition(sx + (H - s.getWidth()) / 2, sy + (H - s.getHeight()) / 2);
         slot++;
      }

      if (!left.isEmpty()) {
         tidyStrays(screen, mine, x, rows[0], w, bottom);
      }
   }

   private static boolean slotTaken(List<AbstractWidget> mine, int x, int y) {
      for (AbstractWidget m : mine) {
         if (m.visible && overlaps(x, y, H, H, m)) {
            return true;
         }
      }

      return false;
   }

   private static boolean overlaps(int x, int y, int w, int h, AbstractWidget o) {
      return x < o.getX() + o.getWidth() && x + w > o.getX() && y < o.getY() + o.getHeight() && y + h > o.getY();
   }

   /** The astra logo over the buttons (the Minecraft logo and splash are switched off). */
   /** Inventory credits: the logo + "Astra Client", small and faint, in the bottom right corner. */
   public static void credits(Screen screen, GuiGraphics ctx) {
      if (!Effects.inventoryCredits || !Watermarks.shown()) {
         return;
      }

      Font font = Minecraft.getInstance().font;
      String name = "Astra Client";
      int x = screen.width - font.width(name) - 18;
      int y = screen.height - 13;
      Gui.texture(ctx, WindowIcon.premium() ? ICON_PREMIUM : ICON, x - 2, y - 2, 12, 12, 128, 128, 0xC0FFFFFF);
      ctx.drawString(font, name, x + 13, y, 0x90FFFFFF, true);
   }

   public static void titleLogo(Screen screen, GuiGraphics ctx) {
      if (!Effects.customTitle) {
         return;
      }

      Font font = Minecraft.getInstance().font;
      // Fades in and slides down a little when the title screen opens.
      float fade = TitleSnow.fade();
      int cy = titleTop(screen) - 44 - Math.round((1.0F - fade) * 10.0F);
      int alpha = Math.max(4, Math.round(fade * 255.0F)) << 24;
      String copy = "Copyright Mojang AB. Do not distribute!";
      if (!Watermarks.shown()) {
         // Watermarks off (owner / admin): no big logo, only the copyright line.
         smallText(ctx, font, copy, screen.width - 2 - (int)Math.ceil(font.width(copy) * SMALL), screen.height - 7);
         return;
      }

      String name = "Astra";
      float scale = 3.2F;
      int tw = (int)(font.width(name) * scale);
      int total = 30 + 8 + tw;
      int x = (screen.width - total) / 2;
      Gui.texture(ctx, WindowIcon.premium() ? ICON_PREMIUM : ICON, x, cy - 3, 30, 30, 128, 128, alpha | 0xFFFFFF);
      Gui.push(ctx);
      Gui.translate(ctx, x + 38, cy);
      Gui.scale(ctx, scale, scale);
      ctx.drawString(font, name, 0, 0, alpha | 0xFFFFFF, true);
      Gui.pop(ctx);
      smallText(ctx, font, copy, screen.width - 2 - (int)Math.ceil(font.width(copy) * SMALL), screen.height - 7);
   }

   /** The corner texts on the title screen (version, copyright) at this size. */
   public static final float SMALL = 0.6F;

   public static void smallText(GuiGraphics ctx, Font font, String text, int x, int y) {
      Gui.push(ctx);
      Gui.translate(ctx, x, y);
      Gui.scale(ctx, SMALL, SMALL);
      ctx.drawString(font, text, 0, 0, 0xB0FFFFFF, false);
      Gui.pop(ctx);
   }

   // --- pause menu ----------------------------------------------------------------------------

   public static void pause(Minecraft client, PauseScreen screen) {
      com.astra.gui.TitleWardrobe.hide();
      if (!Effects.customTitle && client.level != null) {
         // Normal GUI: Minecraft's own buttons, but in the middle of the screen instead of near the top
         // (after the other mods added theirs, e.g. Mod Menu's "Mods").
         client.execute(() -> centerButtons(client, screen));
         return;
      }

      if (!Effects.customTitle || client.level == null) {
         return;
      }

      List<AbstractWidget> all = widgets(screen);
      AbstractWidget back = find(all, "menu.returnToGame");
      if (back == null) {
         return; // the small "Game Menu" variant (F3+Esc) has no buttons
      }

      // One centred column; with the wardrobe card on, room for it on the right (like the title screen).
      int w = columnWidth(screen);
      if (Effects.pauseWardrobe) {
         w = Math.max(200, Math.min(w, screen.width - 2 * (com.astra.gui.TitleWardrobe.CARD_W + 16)));
      }

      int x = (screen.width - w) / 2;
      int half = (w - GAP) / 2;
      int rows = 6;
      // Below the "Game Menu" title (drawn at y 40).
      int y = Math.max(56, (screen.height - rows * (H + GAP)) / 2);
      int top = y;
      place(back, x, y, w);
      y += H + GAP;
      place(find(all, "gui.advancements"), x, y, half);
      place(find(all, "gui.stats"), x + half + GAP, y, half);
      y += H + GAP;
      Button astra = Button.builder(Component.literal("Astra Menu"), b -> client.setScreen(new com.astra.gui.AstraScreen(screen))).bounds(x, y, half, H).build();
      Button friends = Button.builder(Component.literal("Friends"), b -> {
         com.astra.gui.AstraScreen m = new com.astra.gui.AstraScreen(screen);
         client.setScreen(m);
         m.showFriends();
      }).bounds(x + half + GAP, y, half, H).build();
      Screens.getButtons(screen).add(astra);
      Screens.getButtons(screen).add(friends);
      y += H + GAP;
      AbstractWidget lan = find(all, "menu.shareToLan");
      //#if MC >= 26.1
      //$$ // 26.x: "Open to LAN" became the multiplayer options button; the vanilla friends list
      //$$ // (an icon button) goes next to the Options row.
      //$$ if (lan == null) {
      //$$    lan = find(all, "menu.multiplayerOptions.button");
      //$$ }
      //$$ for (AbstractWidget o : all) {
      //$$    if (o instanceof net.minecraft.client.gui.components.FriendsButton) {
      //$$       o.setPosition(x + w + GAP, y);
      //$$    }
      //$$ }
      //#endif
      // Options | Player Reporting on a server, Options | Open to LAN in singleplayer.
      AbstractWidget report = find(all, "menu.playerReporting");
      AbstractWidget second = report != null && report.visible ? report : lan != null && lan.visible ? lan : null;
      if (second == report && lan != null) {
         hide(lan);
      }

      if (second != null) {
         place(find(all, "menu.options"), x, y, half);
         place(second, x + half + GAP, y, half);
      } else {
         place(find(all, "menu.options"), x, y, w);
      }

      y += H + GAP;
      AbstractWidget mods = findMods(all);
      if (mods != null) {
         place(mods, x, y, w);
         y += H + GAP;
      }

      AbstractWidget leave = find(all, "menu.disconnect");
      if (leave == null) {
         leave = find(all, "menu.returnToMenu");
      }

      place(leave, x, y, w);
      // Escape menu: the wardrobe card sits on the left of the buttons.
      com.astra.gui.TitleWardrobe.layoutLeft(screen, x, top, y + H);
      for (String k : new String[]{"menu.sendFeedback", "menu.reportBugs", "menu.server_links"}) {
         hide(find(all, k));
      }

      // Other mods' small icon buttons that land on the column (e.g. at Minecraft's old spot of a
      // button) move right of it, once before the first frame (after every mod has added its own).
      int colTop = top;
      int colBottom = y + H;
      int colX = x;
      int colW = w;
      boolean[] again = {true};
      //#if MC >= 26.1
      //$$ net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeExtract(screen).register((s, ctx, mx, my, delta) -> {
      //#else
      net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, delta) -> {
      //#endif
         if (!again[0]) {
            return;
         }

         again[0] = false;
         if (com.astra.gui.PauseEditor.hasLayout()) {
            return; // the player's own arrangement stays as it is
         }

         List<AbstractWidget> column = new ArrayList<>();
         for (AbstractWidget o : widgets(screen)) {
            if (o.visible && o.getWidth() > 24 && o.getX() >= colX && o.getX() + o.getWidth() <= colX + colW && o.getY() >= colTop && o.getY() < colBottom) {
               column.add(o);
            }
         }

         tidyStrays(screen, column, colX, colTop, colW, colBottom);
      });
   }
}
