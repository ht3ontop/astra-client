package com.astra.gui;

import com.astra.Effects;
import com.astra.MenuTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Title screen: a glass card right of the buttons with you in your own skin (looking at the mouse)
 * and a "Wardrobe" button under it that opens Astra's wardrobe.
 */
public final class TitleWardrobe {
   public static final int CARD_W = 92;
   private static final int BUTTON_H = 20;
   private static java.util.function.Supplier<PlayerSkin> skin;
   private static String skinOf;

   private TitleWardrobe() {
   }

   public static boolean shown() {
      boolean pause = Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.PauseScreen;
      // Also with the normal (non-Astra) title screen: the card sits right of Minecraft's own buttons.
      return pause ? Effects.pauseWardrobe : Effects.titleWardrobe;
   }

   /** x, y, w, h of the card, or null when there's no room (the button column sits left of it). */
   private static int[] card(Screen screen, int colRight, int top, int bottom) {
      int x = layLeft ? colRight - 10 - CARD_W : colRight + 10;
      int w = CARD_W;
      if (layLeft && x < 4) {
         // Small windows: the card on the left gets narrower instead of vanishing (down to 64 px).
         w -= 4 - x;
         x = 4;
      }
      if (!shown() || x + w > screen.width - 4 || x < 4 || w < 64) {
         return null;
      }
      return new int[]{x, top, w, bottom - top};
   }

   private static boolean laidOut;
   /** The card goes left of the column (layCol is then the column's left edge). */
   private static boolean layLeft;
   private static int layCol;
   private static int layTop;
   private static int layBottom;

   public static int[] cardForTest() {
      Screen s = Minecraft.getInstance().screen;
      return s == null ? null : resolve(s);
   }

   /** No card on this screen (until the next layout). */
   public static void hide() {
      laidOut = false;
   }

   /** The card on the left of a button column whose left edge is colLeft (escape menu). */
   public static void layoutLeft(Screen screen, int colLeft, int top, int bottom) {
      layout(screen, colLeft, top, bottom);
      layLeft = true;
   }

   public static void layout(Screen screen, int colRight, int top, int bottom) {
      layLeft = false;
      laidOut = true;
      layCol = colRight;
      layTop = top;
      layBottom = bottom;
   }

   /**
    * The card for this frame. It keeps clear of every other widget on the screen (other mods add their own
    * buttons beside Minecraft's): if one is in the way, the card moves to the right of it; with no room left it
    * gets narrower, and below 64 px it is dropped instead of covering something.
    */
   private static int[] resolve(Screen screen) {
      if (!laidOut) {
         return null;
      }

      int[] c = card(screen, layCol, layTop, layBottom);
      if (c == null) {
         return null;
      }

      for (int pass = 0; pass < 8; pass++) {
         boolean moved = false;
         for (var e : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen)) {
            if (!(e instanceof net.minecraft.client.gui.components.AbstractWidget w) || !w.visible || (layLeft ? w.getX() >= layCol : w.getX() + w.getWidth() <= layCol)) {
               continue;
            }

            boolean hits = c[0] < w.getX() + w.getWidth() && c[0] + c[2] > w.getX() && c[1] < w.getY() + w.getHeight() && c[1] + c[3] > w.getY();
            if (hits) {
               c[0] = layLeft ? w.getX() - 4 - c[2] : w.getX() + w.getWidth() + 4;
               moved = true;
            }
         }

         if (!moved) {
            break;
         }
      }

      if (layLeft) {
         if (c[0] < 4) {
            c[2] -= 4 - c[0];
            c[0] = 4;
         }

         return c[2] < 64 ? null : c;
      }

      int room = screen.width - 4 - c[0];
      if (room < 64) {
         return null;
      }

      c[2] = Math.min(c[2], room);
      return c;
   }

   public static void render(Screen screen, GuiGraphics ctx, int mx, int my) {
      int[] c0 = resolve(screen);
      if (c0 == null || !shown()) {
         return;
      }
      // Slides in from the right with the title screen's fade-in.
      // (not in the escape menu: there it's just there)
      boolean winter = Effects.customTitle;
      float slide = !winter || screen instanceof net.minecraft.client.gui.screens.PauseScreen ? 0.0F : 1.0F - com.astra.TitleSnow.fade();
      int[] c = {c0[0] + Math.round(slide * (layLeft ? -24.0F : 24.0F)), c0[1], c0[2], c0[3]};

      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      MenuTheme.smooth(ctx, c[0], c[1], c[2], c[3], 6.0F, 0x58101826, 0x24BFD0F0);
      String name = mc.getUser().getName();
      if (font.width(name) > c[2] - 8) {
         name = font.plainSubstrByWidth(name, c[2] - 12) + "…";
      }
      ctx.drawCenteredString(font, name, c[0] + c[2] / 2, c[1] + 5, 0xFFE6ECF8);

      int bx = c[0] + 6;
      int by = c[1] + c[3] - BUTTON_H - 6;
      int bw = c[2] - 12;
      boolean hover = mx >= bx && mx < bx + bw && my >= by && my < by + BUTTON_H;
      MenuTheme.drawGlass(ctx, bx, by, bw, BUTTON_H, hover, true, false);
      if (winter) {
         com.astra.TitleSnow.cap(ctx, c[0], c[1], c[2], com.astra.TitleSnow.fade());
         com.astra.TitleSnow.cap(ctx, bx, by, bw, com.astra.TitleSnow.fade());
      }
      ctx.drawCenteredString(font, "Wardrobe", bx + bw / 2, by + 6, 0xFFFFFFFF);

      int x0 = c[0] + 4;
      int y0 = c[1] + 16;
      int x1 = c[0] + c[2] - 4;
      int y1 = by - 2;
      if (y1 - y0 > 30) {
         model(ctx, x0, y0, x1, y1, mx, my);
      }
   }

   /** You in your own skin, turned towards the mouse like the player in the inventory. */
   static void model(GuiGraphics ctx, int x0, int y0, int x1, int y1, int mx, int my) {
      AvatarRenderState st = new AvatarRenderState();
      st.entityType = EntityType.PLAYER;
      st.skin = skin();
      // The emote menu's preview plays on this figure too.
      com.astra.Emotes.tagPreviewState(st);
      st.showHat = st.showJacket = st.showLeftPants = st.showRightPants = st.showLeftSleeve = st.showRightSleeve = true;
      st.boundingBoxWidth = 0.6F;
      st.boundingBoxHeight = 1.8F;
      st.lightCoords = 15728880;
      float cx = (x0 + x1) / 2.0F;
      float cy = y0 + (y1 - y0) * 0.3F;
      float f = (float)Math.atan((cx - mx) / 40.0F);
      float g = (float)Math.atan((cy - my) / 40.0F);
      st.bodyRot = 180.0F + f * 20.0F;
      st.yRot = f * 20.0F;
      st.xRot = -g * 20.0F;
      float size = Math.min((x1 - x0) * 0.62F, (y1 - y0) / 1.9F) * (com.astra.Emotes.menuPreviewing() ? 0.6F : 1.0F);
      org.joml.Quaternionf rot = new org.joml.Quaternionf().rotateZ((float)Math.PI);
      org.joml.Quaternionf cam = new org.joml.Quaternionf().rotateX(g * 20.0F * (float)(Math.PI / 180.0));
      rot.mul(cam);
      ctx.submitEntityRenderState(st, size, new org.joml.Vector3f(0.0F, st.boundingBoxHeight / 2.0F, 0.0F), rot, cam, x0, y0, x1, y1);
   }

   /** Another account: its skin is looked up again. */
   public static void forgetSkin() {
      skin = null;
      skinOf = null;
   }

   /** Your skin (the default one until it has loaded). */
   static PlayerSkin skin() {
      Minecraft mc = Minecraft.getInstance();
      String me = mc.getUser().getName();
      if (skin == null || !me.equals(skinOf)) {
         skinOf = me;
         skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
      }
      return com.astra.OwnSkin.apply(skin.get());
   }

   public static boolean click(Screen screen, double mx, double my) {
      int[] c = resolve(screen);
      if (c == null || !shown()) {
         return false;
      }

      int bx = c[0] + 6;
      int by = c[1] + c[3] - BUTTON_H - 6;
      if (mx >= bx && mx < bx + c[2] - 12 && my >= by && my < by + BUTTON_H) {
         com.astra.compat.Gui.clickSound();
         openWardrobe(screen);
         return true;
      }
      return false;
   }

   public static void openWardrobe(Screen parent) {
      MenuShell.nav = MenuShell.Nav.WARDROBE;
      MenuShell.detail = false;
      Minecraft.getInstance().setScreen(new AstraScreen(parent));
   }
}
