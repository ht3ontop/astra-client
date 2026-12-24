package com.astra.studio.fun;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;

public final class AutoText {
   private static final Map<ModConfig.AutoTextEntry, Boolean> WAS_DOWN = new HashMap<>();
   private static final Set<ModConfig.AutoTextEntry> SUPERSEDED = new HashSet<>();
   /** Entries pressed during F3 + key: ignored until let go. */
   private static final Set<ModConfig.AutoTextEntry> COMBO = new HashSet<>();
   private static long lastSent;

   public static void tick(Minecraft mc) {
      ModConfig c = ModConfig.get();
      if (c.autoTextOn && mc.player != null && AccessControl.isAllowed()) {
         boolean inGame = mc.screen == null;
         List<ModConfig.AutoTextEntry> list = c.autoTexts;

         for (ModConfig.AutoTextEntry e : list) {
            if (!e.keys.isEmpty() && !e.text.isBlank()) {
               boolean down = inGame && allDown(mc, e.keys);
               boolean was = WAS_DOWN.getOrDefault(e, false);
               // Pressed as part of F3 + key (debug combos): never sends, also not on release.
               if (down && com.astra.KeyCombo.debugHeld() && !e.keys.contains(com.astra.KeyCombo.debugKey())) {
                  COMBO.add(e);
               }

               if (COMBO.contains(e)) {
                  if (!down) {
                     COMBO.remove(e);
                     SUPERSEDED.remove(e);
                  }

                  WAS_DOWN.put(e, down);
                  continue;
               }

               boolean partOfLonger = hasLonger(list, e);
               if (down && !was) {
                  if (!partOfLonger) {
                     send(mc, e.text);
                  }

                  for (ModConfig.AutoTextEntry o : list) {
                     if (o != e && e.keys.containsAll(o.keys)) {
                        SUPERSEDED.add(o);
                     }
                  }
               }

               if (!down && was) {
                  if (partOfLonger && inGame && !SUPERSEDED.remove(e)) {
                     send(mc, e.text);
                  }

                  SUPERSEDED.remove(e);
               }

               WAS_DOWN.put(e, down);
            }
         }
      }
   }

   private static boolean hasLonger(List<ModConfig.AutoTextEntry> list, ModConfig.AutoTextEntry e) {
      for (ModConfig.AutoTextEntry o : list) {
         if (o != e && o.keys.size() > e.keys.size() && o.keys.containsAll(e.keys)) {
            return true;
         }
      }

      return false;
   }

   private static boolean allDown(Minecraft mc, List<Integer> keys) {
      for (int k : keys) {
         if (!InputConstants.isKeyDown(mc.getWindow(), k)) {
            return false;
         }
      }

      return true;
   }

   private static void send(Minecraft mc, String text) {
      long now = Util.getMillis();
      if (now - lastSent >= 400L) {
         lastSent = now;
         String t = text.trim();
         if (t.startsWith("/")) {
            mc.player.connection.sendCommand(t.substring(1));
         } else {
            mc.player.connection.sendChat(t);
         }
      }
   }

   public static String keysName(List<Integer> keys) {
      if (keys.isEmpty()) {
         return "-";
      } else {
         StringBuilder sb = new StringBuilder();

         for (int k : keys) {
            if (!sb.isEmpty()) {
               sb.append(" + ");
            }

            sb.append(Type.KEYSYM.getOrCreate(k).getDisplayName().getString());
         }

         return sb.toString();
      }
   }

   private AutoText() {
   }
}
