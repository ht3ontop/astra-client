package com.astra;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

/**
 * Options › Controls › Key Binds gets a search box: type part of a name ("zoom", "drop") or a key
 * ("R") and only those binds stay, with their categories.
 */
public final class KeybindSearch {
   private static String last = "";

   private KeybindSearch() {
   }

   /** Game test: what the search box starts with. */
   public static void queryForTest(String q) {
      last = q;
   }

   public static void init(Minecraft mc, Screen screen) {
      if (!(screen instanceof KeyBindsScreen keys)) {
         return;
      }

      KeyBindsList list = ((com.astra.mixin.KeybindListAccess)keys).astra$list();
      List<Object> all = new ArrayList<>(list.children());
      EditBox field = new EditBox(mc.font, screen.width - 166, 7, 158, 16, Component.literal("Search"));
      field.setHint(Component.literal("Search keybinds…"));
      field.setResponder(q -> {
         last = q;
         filter(list, all, q);
      });
      Screens.getButtons(screen).add(field);
      if (!last.isEmpty()) {
         field.setValue(last);
      }
   }

   private static void filter(KeyBindsList list, List<Object> all, String query) {
      String q = query.trim().toLowerCase(Locale.ROOT);
      List<Object> out = new ArrayList<>();
      Object category = null;
      for (Object e : all) {
         if (e instanceof KeyBindsList.CategoryEntry) {
            category = e;
            continue;
         }

         if (e instanceof com.astra.mixin.KeyEntryAccess k) {
            String name = k.astra$name().getString().toLowerCase(Locale.ROOT);
            String key = k.astra$key().getTranslatedKeyMessage().getString().toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !name.contains(q) && !key.equals(q) && !key.contains(q)) {
               continue;
            }
         }

         if (category != null) {
            out.add(category);
            category = null;
         }

         out.add(e);
      }

      ((com.astra.mixin.EntryListInvoker)list).astra$replaceEntries(out);
      list.setScrollAmount(0.0);
   }
}
