// Client Kits by walksy / RedVortex, MIT License (resources/licenses/clientkits-MIT.txt) - rebuilt for Astra.
package com.astra.kits;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.ChestMenu;

/** The ender chest: is one open, and the kit bar above it (◀ kit ▶, Load, Save). */
public final class EnderChest {
   private static int index;
   private static String status;
   private static long statusAt;

   private EnderChest() {
   }

   public static ChestMenu menuOf(Screen screen) {
      if (screen instanceof AbstractContainerScreen<?> c && c.getMenu() instanceof ChestMenu chest && chest.getContainer().getContainerSize() == 27 && isEnderTitle(screen.getTitle())) {
         return chest;
      }

      return null;
   }

   private static boolean isEnderTitle(Component title) {
      if (title.getContents() instanceof TranslatableContents t && "container.enderchest".equals(t.getKey())) {
         return true;
      }

      String plain = title.getString();
      return plain.equals(Component.translatable("container.enderchest").getString()) || plain.equals("Ender Chest");
   }

   public static ChestMenu openMenu() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player == null ? null : menuOf(mc.screen);
   }

   public static void register() {
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         if (menuOf(screen) == null) {
            return;
         }

         ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> render((AbstractContainerScreen<?>)s, ctx, mx, my));
         ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !click((AbstractContainerScreen<?>)s, click.x(), click.y()));
      });
   }

   private static int[][] buttons(AbstractContainerScreen<?> screen) {
      // a port where the accessor mixin did not apply: no buttons rather than a ClassCastException every frame
      if (!((Object)screen instanceof com.astra.mixin.MouseTweaksScreenAccessor acc)) {
         return new int[0][];
      }

      int x = acc.mousetweaks$getLeftPos();
      int y = acc.mousetweaks$getTopPos() - 17;
      return new int[][]{{x, y, 12, 14}, {x + 13, y, 74, 14}, {x + 88, y, 12, 14}, {x + 102, y, 36, 14}, {x + 140, y, 36, 14}};
   }

   private static void render(AbstractContainerScreen<?> screen, GuiGraphics ctx, int mx, int my) {
      if (!ClientKits.on()) {
         return;
      }

      var font = Minecraft.getInstance().font;
      var names = ClientKits.names(ClientKits.Kind.ENDER);
      index = names.isEmpty() ? 0 : Math.floorMod(index, names.size());
      String[] labels = {"◀", names.isEmpty() ? "No ender kits" : names.get(index), "▶", "Load", "Save"};
      int accent = com.astra.MenuTheme.accent() | 0xFF000000;
      int[][] b = buttons(screen);
      if (b.length == 0) {
         return;
      }

      for (int i = 0; i < b.length; i++) {
         boolean hot = mx >= b[i][0] && mx < b[i][0] + b[i][2] && my >= b[i][1] && my < b[i][1] + b[i][3];
         int fill = i == 3 ? accent : hot ? 0xFF3A2F5C : 0xE0221E30;
         com.astra.gui.AstraScreen.round(ctx, b[i][0], b[i][1], b[i][2], b[i][3], fill);
         String t = font.plainSubstrByWidth(labels[i], b[i][2] - 4);
         ctx.drawString(font, t, b[i][0] + (b[i][2] - font.width(t)) / 2, b[i][1] + 3, 0xFFFFFFFF, false);
      }

      if (status != null && System.currentTimeMillis() - statusAt < 5000L) {
         ctx.drawString(font, font.plainSubstrByWidth(status, 220), b[0][0], b[0][1] - 11, 0xFFFFFFFF, true);
      }
   }

   private static boolean click(AbstractContainerScreen<?> screen, double mx, double my) {
      if (!ClientKits.on()) {
         return false;
      }

      int[][] b = buttons(screen);
      for (int i = 0; i < b.length; i++) {
         if (mx >= b[i][0] && mx < b[i][0] + b[i][2] && my >= b[i][1] && my < b[i][1] + b[i][3]) {
            var names = ClientKits.names(ClientKits.Kind.ENDER);
            switch (i) {
               case 0 -> index--;
               case 2 -> index++;
               case 3 -> {
                  if (names.isEmpty()) {
                     say("Save an ender chest first");
                  } else {
                     String err = ClientKits.loadEnder(names.get(Math.floorMod(index, names.size())));
                     say(err == null ? "Loading…" : err);
                  }
               }
               case 4 -> {
                  String name = ClientKits.freeName(ClientKits.Kind.ENDER, "EnderKit");
                  String err = ClientKits.saveEnder(name);
                  say(err == null ? "✔ Saved as " + name : err);
                  index = ClientKits.names(ClientKits.Kind.ENDER).indexOf(name);
               }
               default -> {
               }
            }

            return true;
         }
      }

      return false;
   }

   private static void say(String s) {
      status = s;
      statusAt = System.currentTimeMillis();
   }
}
