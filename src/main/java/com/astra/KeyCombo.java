package com.astra;

import com.astra.compat.Keys;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.IntPredicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Astra's own keys fire only when pressed alone: not as part of F3 + key (the debug combos such as
 * F3 + B), and not with Ctrl / Shift / Alt held, unless the bind itself is (or uses) that modifier.
 * Modifiers held to move (the sprint and sneak keys) don't count, so a key still works while sprinting
 * or sneaking. A key pressed while F3 (or a blocking modifier) was held stays "dirty" until it is let go,
 * so it doesn't fire on release or keep repeating after F3 is released first.
 */
public final class KeyCombo {
   private KeyCombo() {
   }

   /** The game's key codes of the modifier keys (left and right Shift, Ctrl, Alt). */
   private static int[] mods;

   private static int[] mods() {
      if (mods == null) {
         mods = new int[]{Keys.of(340), Keys.of(344), Keys.of(341), Keys.of(345), Keys.of(342), Keys.of(346)};
      }

      return mods;
   }

   /** 1 = Shift, 2 = Ctrl, 3 = Alt for a modifier key, 0 for any other key. */
   public static int kind(int key) {
      if (key < 0) {
         return 0;
      }

      int[] m = mods();
      for (int i = 0; i < m.length; i++) {
         if (m[i] == key) {
            return i / 2 + 1;
         }
      }

      return 0;
   }

   /** The key that is held for the debug combos (F3 unless rebound). */
   public static int debugKey() {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.options != null) {
            InputConstants.Key k = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(mc.options.keyDebugModifier);
            if (k.getType() == InputConstants.Type.KEYSYM && k.getValue() >= 0) {
               return k.getValue();
            }
         }
      } catch (Throwable ignored) {
      }

      return Keys.of(292);
   }

   /** Whether the debug key (F3) is held right now. */
   public static boolean debugHeld() {
      return Keys.down(debugKey());
   }

   /** A modifier key bound to sprint or sneak: held to move, not as part of a combo. */
   private static boolean movementKey(int key) {
      try {
         Minecraft mc = Minecraft.getInstance();
         if (mc == null || mc.options == null) {
            return false;
         }

         return bound(mc.options.keySprint, key) || bound(mc.options.keyShift, key);
      } catch (Throwable e) {
         return false;
      }
   }

   private static boolean bound(KeyMapping km, int key) {
      InputConstants.Key k = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(km);
      return k.getType() == InputConstants.Type.KEYSYM && k.getValue() == key;
   }

   /**
    * The rule itself, with the key state passed in (so a test can feed it any state).
    * key = the bind's key, withKey = a second key the bind needs held (-1 = none).
    */
   public static boolean clean(int key, int withKey, IntPredicate held, int debugKey, IntPredicate movement) {
      if (debugKey >= 0 && key != debugKey && withKey != debugKey && held.test(debugKey)) {
         return false;
      }

      int own = kind(key);
      int with = kind(withKey);
      for (int m : mods()) {
         int k = kind(m);
         if (k != own && k != with && held.test(m) && !movement.test(m)) {
            return false;
         }
      }

      return true;
   }

   /** Whether the key (game key code) is free of F3 and foreign modifiers right now. */
   public static boolean isClean(int key) {
      return isClean(key, -1);
   }

   public static boolean isClean(int key, int withKey) {
      return clean(key, withKey, Keys::down, debugKey(), KeyCombo::movementKey);
   }

   /** Same for a key mapping (its bound key; a mouse button only gets the F3 / modifier check). */
   public static boolean isClean(KeyMapping km) {
      InputConstants.Key k = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(km);
      return isClean(k.getType() == InputConstants.Type.KEYSYM ? k.getValue() : Integer.MIN_VALUE);
   }

   /**
    * Drop-in for {@code km.consumeClick()} in a while loop: clicks made during a combo (F3 + key,
    * Ctrl + key ...) are thrown away. Minecraft itself already drops the click when F3 + key did something.
    */
   public static boolean consumeClick(KeyMapping km) {
      while (km.consumeClick()) {
         if (isClean(km)) {
            return true;
         }
      }

      return false;
   }

   /** Press / release edges of one polled bind, ignoring presses that are part of a combo. */
   public static final class Edge {
      public static final int NONE = 0;
      public static final int PRESS = 1;
      public static final int RELEASE = 2;
      private boolean was;
      private boolean dirty;

      /** Polls the key (and the second key it needs, -1 = none). */
      public int update(int key, int withKey) {
         boolean down = key >= 0 && Keys.down(key) && (withKey < 0 || Keys.down(withKey));
         return this.update(down, !down || isClean(key, withKey));
      }

      /** down = the bind is held; clean = no F3 / foreign modifier held right now. */
      public int update(boolean down, boolean clean) {
         int r = NONE;
         if (down && !this.was) {
            this.dirty = !clean;
            r = this.dirty ? NONE : PRESS;
         } else if (down) {
            this.dirty |= !clean;
         } else if (this.was) {
            r = this.dirty ? NONE : RELEASE;
            this.dirty = false;
         }

         this.was = down;
         return r;
      }

      /** Held down and not part of a combo (for keys that act while held). */
      public boolean held() {
         return this.was && !this.dirty;
      }

      /** Held at all (combo or not), as of the last update. */
      public boolean down() {
         return this.was;
      }

      public void reset() {
         this.was = false;
         this.dirty = false;
      }
   }
}
