package com.astra;

import java.util.Locale;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

/**
 * Sounds › Bass boost: more bass on the sounds you pick (hits and explosions, plus music, or everything).
 * An OpenAL equalizer on an effect slot: lows +12 dB below 200 Hz, the rest a bit quieter so it doesn't clip.
 * Drivers without effects (EFX) just play the normal sound.
 */
public final class BassBoost {
   public static final String[] NAMES = {"Off", "Hits & explosions", "Hits, explosions & music", "All sounds"};
   private static long context;
   private static int effect;
   private static int slot;
   private static boolean usable;
   private static int errors;

   private BassBoost() {
   }

   public static boolean wanted(Identifier file, SoundSource group) {
      int mode = Effects.bassBoost;
      if (mode <= 0) {
         return false;
      }
      if (mode >= 3) {
         return true;
      }
      if ((group == SoundSource.MUSIC || group == SoundSource.RECORDS) && mode == 2) {
         return true;
      }
      String p = file == null ? "" : file.getPath().toLowerCase(Locale.ROOT);
      return p.contains("attack") || p.contains("explode") || p.contains("explosion") || p.contains("hurt") || p.contains("totem")
         || p.contains("crit") || p.contains("mace") || p.contains("anchor") || p.contains("crystal") || p.contains("thunder") || p.contains("shield");
   }

   public static boolean unused() {
      return slot == 0;
   }

   /** On the sound thread: puts the source on the bass slot, or takes it off. */
   public static void attach(int source, boolean wanted) {
      try {
         if (!ready() || !AL10.alIsSource(source)) {
            return;
         }
         AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, wanted ? slot : EXTEfx.AL_EFFECTSLOT_NULL, 0, EXTEfx.AL_FILTER_NULL);
         if (AL10.alGetError() != 0 && ++errors > 20) {
            usable = false;
         }
      } catch (Throwable e) {
         usable = false;
         AstraClient.LOGGER.warn("Bass boost doesn't work with this audio driver: {}", e.toString());
      }
   }

   private static boolean ready() {
      long now = ALC10.alcGetCurrentContext();
      if (now == 0L) {
         return false;
      }
      if (now != context) {
         context = now;
         errors = 0;
         usable = setup(now);
      }
      return usable;
   }

   private static boolean setup(long ctx) {
      long device = ALC10.alcGetContextsDevice(ctx);
      if (!ALC10.alcIsExtensionPresent(device, "ALC_EXT_EFX") || ALC10.alcGetInteger(device, EXTEfx.ALC_MAX_AUXILIARY_SENDS) < 1) {
         AstraClient.LOGGER.info("Bass boost: this audio driver has no effects");
         return false;
      }
      AL10.alGetError();
      effect = EXTEfx.alGenEffects();
      EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_EQUALIZER);
      EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_LOW_GAIN, 3.98F);
      EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_LOW_CUTOFF, 200.0F);
      EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_MID1_GAIN, 0.126F);
      EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_MID2_GAIN, 0.126F);
      EXTEfx.alEffectf(effect, EXTEfx.AL_EQUALIZER_HIGH_GAIN, 0.126F);
      slot = EXTEfx.alGenAuxiliaryEffectSlots();
      EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
      return AL10.alGetError() == 0;
   }

   public static boolean usableForTest() {
      return usable;
   }
}
