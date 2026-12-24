package com.astra.styles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** the social badge: the recipe book button shows your platform logo, your name next to it. */
public final class SocialBadge {
   public static final String[] SOCIALS = {"youtube", "tiktok", "twitch", "instagram", "x", "kick"};
   public static final String[] NAMES = {"Off", "YouTube", "TikTok", "Twitch", "Instagram", "X", "Kick"};
   private static final int NAME_SPACE = 43;

   private SocialBadge() {
   }

   public static Identifier icon(String social) {
      return Identifier.fromNamespaceAndPath("astra", "textures/gui/social/" + social + ".png");
   }

   public static boolean valid(String social) {
      for (String s : SOCIALS) {
         if (s.equals(social)) {
            return true;
         }
      }

      return false;
   }

   /** Index in NAMES (0 = off). */
   public static int index() {
      for (int i = 0; i < SOCIALS.length; i++) {
         if (SOCIALS[i].equals(StyleFx.socialLogo)) {
            return i + 1;
         }
      }

      return 0;
   }

   public static boolean draw(GuiGraphics ctx, AbstractWidget button) {
      String social = StyleFx.socialLogo;
      if (!valid(social)) {
         return false;
      }

      int bx = button.getX();
      int by = button.getY();
      int size = Math.min(button.getWidth(), button.getHeight());
      int tint = button.isHovered() ? 0xFFFFFFFF : 0xFFEDEDED;
      ctx.blit(RenderPipelines.GUI_TEXTURED, icon(social), bx + (button.getWidth() - size) / 2, by + (button.getHeight() - size) / 2, 0.0F, 0.0F, size, size, 128, 128, 128, 128, tint);
      String name = StyleFx.socialName;
      if (name != null && !name.isBlank()) {
         Font font = Minecraft.getInstance().font;
         int left = bx + button.getWidth() + 3;
         int width = font.width(name);
         int top = by + (button.getHeight() - 8) / 2;
         if (width <= NAME_SPACE) {
            ctx.drawString(font, name, left, top, 0xFF404040, false);
         } else {
            // a long name is shown whole: smaller, in steps where the font pixels stay sharp
            double gui = Minecraft.getInstance().getWindow().getGuiScale();
            int k = Math.max(1, (int)Math.floor(gui * NAME_SPACE / (double)width));
            float scale = (float)(k / gui);
            float y = (float)(Math.round((by + (button.getHeight() - 8 * scale) / 2.0F) * gui) / gui);
            ctx.pose().pushMatrix();
            ctx.pose().translate(left, y);
            ctx.pose().scale(scale, scale);
            ctx.drawString(font, font.plainSubstrByWidth(name, (int)(NAME_SPACE / scale)), 0, 0, 0xFF404040, false);
            ctx.pose().popMatrix();
         }
      }

      return true;
   }
}
