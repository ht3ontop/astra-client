package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Toggle Sprint Display (like Lunar / Badlion): shows "[Sprinting (Toggled)]", "[Sprinting (Key Held)]",
 * "[Sneaking]"… on the HUD. Movable in the HUD editor (element "sprintdisplay"). Style 0 = plain text,
 * 1 = a small pill with an icon.
 */
public final class SprintDisplay {
   public static final String[] STYLES = {"Text", "Icon + text"};

   private SprintDisplay() {
   }

   /** What to show right now, or null for nothing. */
   public static String text(Minecraft mc) {
      if (mc.player == null) {
         return null;
      }

      boolean editor = mc.screen instanceof com.astra.gui.HudEditorScreen;
      if (Effects.sprintDisplaySneak && mc.player.isShiftKeyDown()) {
         return "Sneaking" + (mc.options.toggleCrouch().get() ? " (Toggled)" : " (Key Held)");
      }

      if (Modules.alwaysSprint() && (mc.player.isSprinting() || editor)) {
         return "Sprinting (Always)";
      }

      boolean toggle = mc.options.toggleSprint().get();
      if (toggle && mc.options.keySprint.isDown()) {
         return "Sprinting (Toggled)";
      }

      if (mc.player.isSprinting()) {
         if (MiniMods.sprintAlways()) {
            return "Sprinting (Always)";
         }

         return mc.options.keySprint.isDown() ? "Sprinting (Key Held)" : "Sprinting (Vanilla)";
      }

      return editor ? "Sprinting (Toggled)" : null;
   }

   public static void render(GuiGraphics ctx, Minecraft mc) {
      if (!Effects.sprintDisplay) {
         return;
      }

      String t = text(mc);
      if (t == null) {
         return;
      }

      Font font = mc.font;
      int colour = 0xFF000000 | Effects.sprintDisplayColor;
      if (Effects.sprintDisplayStyle == 0) {
         String s = "[" + t + "]";
         int w = font.width(s);
         int[] at = HudLayout.place("sprintdisplay", ctx, w, 9, 4, 40);
         ctx.drawString(font, s, at[0], at[1], colour, true);
         return;
      }

      int w = font.width(t) + 24;
      int h = 16;
      int[] at = HudLayout.place("sprintdisplay", ctx, w, h, 4, 40);
      com.astra.gui.AstraScreen.round(ctx, at[0], at[1], w, h, 0x90000000);
      com.astra.gui.AstraScreen.outline(ctx, at[0], at[1], w, h, 0x30000000 | colour & 0xFFFFFF);
      ItemStack icon = new ItemStack(t.startsWith("Sneaking") ? Items.LEATHER_BOOTS : Items.SUGAR);
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, at[0] + 3, at[1] + 2);
      com.astra.compat.Gui.scale(ctx, 0.75F, 0.75F);
      ctx.renderItem(icon, 0, 0);
      com.astra.compat.Gui.pop(ctx);
      ctx.drawString(font, t, at[0] + 19, at[1] + 4, colour, true);
   }
}
