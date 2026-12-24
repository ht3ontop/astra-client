package com.astra.gui;

import com.astra.Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * A soft sound when the mouse moves onto another module card, emote card, menu entry or row in Astra's menu.
 * Whatever is under the mouse reports itself with {@link #hover(Object)} while it is drawn; when it is a
 * new thing (and not too soon after the last sound), the sound plays once.
 */
public final class HoverSound {
   public static final String[] SOUNDS = {"Off", "Tick", "Pop", "Click", "Soft", "Bubble", "Glass", "Tap"};
   private static final String[] OWN = {"soft", "bubble", "glass", "tap"};
   private static final java.util.Map<String, SoundEvent> EVENTS = new java.util.HashMap<>();
   private static Object last;
   private static Object now;
   private static long lastAt;
   /** For the game test: sounds played so far. */
   public static int playedForTest;

   private HoverSound() {
   }

   /** Called by whatever the mouse is on while it is drawn. */
   public static void hover(Object key) {
      if (key != null) {
         now = key;
      }
   }

   /** Once per frame, after everything is drawn. */
   public static void endFrame() {
      Object key = now;
      now = null;
      if (key == null) {
         last = null;
         return;
      }

      if (key.equals(last)) {
         return;
      }

      last = key;
      long t = System.currentTimeMillis();
      if (Effects.hoverSound == 0 || t - lastAt < 45L) {
         return;
      }

      lastAt = t;
      playedForTest++;
      if (Effects.hoverSound >= 4 && Effects.hoverSound < 4 + OWN.length) {
         // Astra's own soft UI sounds, a little different each time so they never sound like a machine gun
         String n = OWN[Effects.hoverSound - 4];
         SoundEvent own = EVENTS.computeIfAbsent(n, k -> SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "ui.hover_" + k)));
         float vol = Math.max(0.0F, Math.min(1.0F, Effects.hoverSoundVolume / 100.0F)) * 0.55F;
         float pitch = 0.97F + (float)Math.random() * 0.06F;
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(own, pitch, vol));
         return;
      }

      SoundEvent s = switch (Effects.hoverSound) {
         case 2 -> SoundEvents.ITEM_PICKUP;
         case 3 -> SoundEvents.UI_BUTTON_CLICK.value();
         default -> SoundEvents.NOTE_BLOCK_HAT.value();
      };
      float pitch = switch (Effects.hoverSound) {
         case 2 -> 1.9F;
         case 3 -> 1.8F;
         default -> 1.7F;
      };
      float volume = Math.max(0.0F, Math.min(1.0F, Effects.hoverSoundVolume / 100.0F)) * 0.35F;
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch, volume));
   }
}
