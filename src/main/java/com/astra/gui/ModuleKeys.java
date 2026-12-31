package com.astra.gui;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * One key per module with a switch (unbound at first), under Controls › Astra Modules: pressing it
 * turns the module on or off in game. Also settable on each module's page ("Toggle key").
 */
public final class ModuleKeys {
   private static final Map<String, KeyMapping> KEYS = new LinkedHashMap<>();

   private ModuleKeys() {
   }

   static String slug(String name) {
      return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
   }

   /** At client start (key mappings can only be added then). */
   public static void register() {
      KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("astra", "modules"));
      // The keys modules use while held (Shulker Box Tooltip, Drop Guard...), set on each module's page.
      com.astra.HoldKeys.register();
      for (MenuShell.Module m : MenuShell.modules()) {
         if (m.toggles() && !KEYS.containsKey(m.name())) {
            KEYS.put(m.name(), KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astra.module." + slug(m.name()), com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM, com.astra.compat.Keys.NONE, cat)));
         }
      }
   }

   public static KeyMapping key(String module) {
      return KEYS.get(module);
   }

   /** Every client tick: a pressed module key flips that module. */
   public static void tick(Minecraft mc) {
      if (KEYS.isEmpty()) {
         return;
      }

      for (MenuShell.Module m : MenuShell.modules()) {
         KeyMapping k = KEYS.get(m.name());
         while (k != null && com.astra.KeyCombo.consumeClick(k)) {
            if (m.toggles() && mc.screen == null) {
               boolean on = !m.on().getAsBoolean();
               m.set().accept(on);
               com.astra.Effects.save();
               com.astra.Social.toastOnce(new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(1200L), m.name(), on ? "On" : "Off");
            }
         }
      }
   }
}
