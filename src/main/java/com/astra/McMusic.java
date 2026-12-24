package com.astra;

import net.minecraft.client.Minecraft;

/** Controls Minecraft's own background music: skip to the next track, stop / resume. Keys are polled like MediaKeys. */
public final class McMusic {
   /** While true the game's music manager does not start new tracks. */
   public static volatile boolean paused;
   private static final boolean[] WAS = new boolean[2];
   private static long last;

   /** The track you picked yourself (null = the game chooses). While it plays, the game starts nothing else. */
   private static net.minecraft.client.resources.sounds.SoundInstance custom;
   private static String customName;

   private McMusic() {
   }

   /** {id, name, category} of every track. */
   public static String[][] tracks() {
      return McTracks.ALL;
   }

   /** Plays exactly that track now (id from {@link #tracks()}), replacing what plays. */
   public static void play(String id, String name) {
      Minecraft mc = Minecraft.getInstance();
      stopCustom();
      paused = false;
      mc.getMusicManager().stopPlaying();
      net.minecraft.sounds.SoundEvent ev = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
         net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "mc_music." + id));
      custom = net.minecraft.client.resources.sounds.SimpleSoundInstance.forMusic(ev);
      customName = name;
      mc.getSoundManager().play(custom);
   }

   private static void stopCustom() {
      if (custom != null) {
         Minecraft.getInstance().getSoundManager().stop(custom);
         custom = null;
         customName = null;
      }
   }

   /**
    * Joining another world or server (or switching between servers) used to cut the music off: the game stops every
    * sound when the level changes, and the "no world" screens in between ask for the menu music. The music now keeps
    * playing through all of that; it only stops when you leave for the title screen or the track ends.
    */
   public static boolean holdAcrossWorlds() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null || mc.getMusicManager().getCurrentMusicTranslationKey() == null) {
         return false;
      }

      // Title screen and its menus pick their own music; every other screen without a world is the way to the next one.
      net.minecraft.client.gui.screens.Screen s = mc.screen;
      return !(s instanceof net.minecraft.client.gui.screens.TitleScreen
         || s instanceof net.minecraft.client.gui.screens.worldselection.SelectWorldScreen
         || s instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen);
   }

   /** Stops every sound of a level change except the background music (see {@link #holdAcrossWorlds()}). */
   public static void stopSoundsKeepMusic(net.minecraft.client.sounds.SoundManager sm) {
      for (net.minecraft.sounds.SoundSource src : net.minecraft.sounds.SoundSource.values()) {
         if (src != net.minecraft.sounds.SoundSource.MUSIC) {
            sm.stop(null, src);
         }
      }
   }

   /** True while a track you picked is still playing (the game's own music waits for it). */
   public static boolean customPlaying() {
      if (custom == null) {
         return false;
      }

      if (!Minecraft.getInstance().getSoundManager().isActive(custom)) {
         custom = null;
         customName = null;
         return false;
      }

      return true;
   }

   /** The music is switched on in the sound options (the master and music sliders are above 0). */
   public static boolean enabled(Minecraft mc) {
      return mc.getMusicVolume() > 0.0F;
   }

   /** Ends the current track and starts the next fitting one at once. */
   public static void skip() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null && mc.screen == null) {
         return;
      }

      paused = false;
      stopCustom();
      mc.getMusicManager().stopPlaying();
      mc.getMusicManager().startPlaying(mc.getSituationalMusic());
   }

   /** Stops the current track; no new one starts until you resume. */
   public static void togglePause() {
      Minecraft mc = Minecraft.getInstance();
      paused = !paused;
      if (paused) {
         stopCustom();
         mc.getMusicManager().stopPlaying();
      } else {
         mc.getMusicManager().startPlaying(mc.getSituationalMusic());
      }
   }

   /** The track that plays now, or null. */
   public static String nowPlaying() {
      if (customPlaying()) {
         return customName;
      }

      String key = Minecraft.getInstance().getMusicManager().getCurrentMusicTranslationKey();
      if (key == null) {
         return null;
      }

      // "music/game/broken_clocks" -> "Broken Clocks"
      String name = key.substring(key.lastIndexOf('/') + 1).replace('_', ' ');
      StringBuilder b = new StringBuilder();
      for (String w : name.split(" ")) {
         if (!w.isEmpty()) {
            b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
         }
      }

      return b.toString().trim();
   }

   public static void tick(Minecraft mc) {
      if (mc.player == null || mc.screen != null) {
         java.util.Arrays.fill(WAS, false);
         return;
      }

      int[] keys = {Effects.mcMusicKeySkip, Effects.mcMusicKeyPause};
      long now = System.currentTimeMillis();
      for (int i = 0; i < 2; i++) {
         boolean down = keys[i] >= 0 && com.astra.compat.Keys.down(keys[i]);
         if (down && !WAS[i] && now - last > 300L && KeyCombo.isClean(keys[i])) {
            last = now;
            if (i == 0) {
               skip();
            } else {
               togglePause();
            }
         }

         WAS[i] = down;
      }
   }
}
