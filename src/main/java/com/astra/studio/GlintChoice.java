package com.astra.studio;

import com.astra.studio.glow.GlintColor;
import net.minecraft.client.Minecraft;

final class GlintChoice {
   static String current() {
      Minecraft mc = Minecraft.getInstance();
      StylesScreen menu = mc.screen instanceof SettingsScreen sx ? sx.stylesParent() : (mc.screen instanceof StylesScreen s ? s : null);
      String pack = menu != null ? menu.selectedGlint() : StyleSwitcher.activeIn(mc, StyleCatalog.Category.GLINT);
      return pack.isEmpty() ? "vanilla" : pack;
   }

   static void color(String color) {
      GlintColor.set(current(), color);
   }

   private GlintChoice() {
   }
}
