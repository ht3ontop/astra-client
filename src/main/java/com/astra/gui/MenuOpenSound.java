package com.astra.gui;

import com.astra.Effects;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Menu Sounds: a short soft chime (assets/astra/sounds/ui/menu_open.ogg) when Astra's menu opens.
 * AstraScreen calls {@link #opened(AstraScreen)} from init(); init runs again on resize, after a sub-screen
 * returns to the same menu and so on, so the chime only plays the first time a new menu instance is shown,
 * and never twice within a short time (some pages re-create the menu right away).
 */
public final class MenuOpenSound {
   private static final long MIN_GAP_MS = 1500L;
   private static SoundEvent event;
   private static WeakReference<AstraScreen> last = new WeakReference<>(null);
   private static long lastAt;
   /** For the game test: chimes played so far. */
   public static int playedForTest;

   private MenuOpenSound() {
   }

   public static void opened(AstraScreen screen) {
      if (screen == null || last.get() == screen) {
         return;
      }

      last = new WeakReference<>(screen);
      long now = System.currentTimeMillis();
      boolean tooSoon = now - lastAt < MIN_GAP_MS;
      lastAt = now;
      if (tooSoon || !Effects.menuOpenSound || Effects.menuOpenSoundVolume <= 0) {
         return;
      }

      if (event == null) {
         event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("astra", "ui.menu_open"));
      }

      float volume = Math.max(0.0F, Math.min(1.0F, Effects.menuOpenSoundVolume / 100.0F)) * 0.6F;
      playedForTest++;
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, 1.0F, volume));
   }
}
