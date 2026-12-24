package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Kill sounds: a sound of your choice (Minecraft's own) when you kill a player, optionally rising with your streak. */
public final class KillSounds {
   public static final String[] NAMES = {
      "Off", "Ding", "Level Up", "Bell", "Chime", "Pling", "Crystal", "Challenge", "Totem", "Thunder", "Anvil", "Glass Break", "Firework", "Hit Marker", "Wither", "Explosion", "Style Kill"
   };
   /** Per name: the sound, its base pitch and base volume. */
   private static final Object[][] EVENTS = {
      {null, 1.0F, 1.0F},
      {SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F},
      {SoundEvents.PLAYER_LEVELUP, 1.0F, 0.9F},
      {SoundEvents.NOTE_BLOCK_BELL, 1.2F, 1.0F},
      {SoundEvents.NOTE_BLOCK_CHIME, 1.2F, 1.0F},
      {SoundEvents.NOTE_BLOCK_PLING, 1.4F, 1.0F},
      {SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.2F},
      {SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.8F},
      {SoundEvents.TOTEM_USE, 1.2F, 0.7F},
      {SoundEvents.LIGHTNING_BOLT_THUNDER, 1.3F, 0.7F},
      {SoundEvents.ANVIL_LAND, 1.2F, 0.7F},
      {SoundEvents.GLASS_BREAK, 1.0F, 1.0F},
      {SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F, 1.0F},
      {SoundEvents.ARROW_HIT_PLAYER, 1.0F, 1.0F},
      {SoundEvents.WITHER_BREAK_BLOCK, 1.0F, 0.6F},
      {SoundEvents.GENERIC_EXPLODE, 1.3F, 0.7F},
      // The kill sound of the styles (assets/astra/sounds/style_kill.ogg); new ones go at the end so saved picks stay.
      {SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "style_kill")), 1.0F, 1.0F}
   };
   private static long lastKill;
   private static int streak;

   private KillSounds() {
   }

   private static SoundEvent event(Object o) {
      return o instanceof Holder<?> h ? (SoundEvent)h.value() : (SoundEvent)o;
   }

   /** You killed a player. */
   public static void onKill() {
      long now = System.currentTimeMillis();
      streak = now - lastKill <= 8000L ? streak + 1 : 0;
      lastKill = now;
      play(Effects.killSoundStreak ? Math.min(streak, 12) : 0);
   }

   /** The test button. */
   public static void test() {
      play(0);
   }

   private static void play(int step) {
      int i = Math.floorMod(Effects.killSound, NAMES.length);
      Object[] e = EVENTS[i];
      if (e[0] == null) {
         return;
      }

      float pitch = (Float)e[1] * Effects.killSoundPitch / 100.0F * (float)Math.pow(1.0595, step);
      float volume = (Float)e[2] * Effects.killSoundVolume / 100.0F;
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event(e[0]), Math.max(0.5F, Math.min(2.0F, pitch)), Math.max(0.0F, volume)));
   }
}
