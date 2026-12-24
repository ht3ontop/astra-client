package com.astra.studio.sound;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCapabilities;
import org.lwjgl.openal.EXTEfx;
import org.lwjgl.openal.SOFTLoopback;
import org.slf4j.LoggerFactory;

public final class BassBoost {
   private static final float LOW_GAIN = 3.98F;
   private static final float LOW_CUTOFF = 200.0F;
   private static final float REST_GAIN = 0.126F;
   private static long context;
   private static int effect;
   private static int slot;
   private static boolean usable;
   private static float applied = -1.0F;
   private static boolean testing;
   private static int errors;
   private static int errorsTotal;

   public static boolean wanted(Identifier file, SoundSource group) {
      ModConfig c = ModConfig.get();
      if (!c.bassBoostOn) {
         return false;
      } else if (testing) {
         return true;
      } else {
         boolean music = group == SoundSource.MUSIC || group == SoundSource.RECORDS;
         SoundCatalog.Category category = music ? null : SoundStyles.categoryOf(file);
         return picked(music ? "music" : (category == null ? SoundCatalog.Category.OTHER.id : category.id));
      }
   }

   public static boolean picked(String id) {
      return ("," + ModConfig.get().bassBoostSounds + ",").contains("," + id + ",");
   }

   public static void toggle(String id) {
      ModConfig c = ModConfig.get();
      List<String> ids = new ArrayList<>(List.of(c.bassBoostSounds.split(",")));
      ids.remove("");
      if (!ids.remove(id)) {
         ids.add(id);
      }

      c.bassBoostSounds = String.join(",", ids);
   }

   public static void pickAll(boolean all) {
      List<String> ids = new ArrayList<>();
      if (all) {
         for (SoundCatalog.Category category : SoundCatalog.Category.values()) {
            ids.add(category.id);
         }

         ids.add("music");
      }

      ModConfig.get().bassBoostSounds = String.join(",", ids);
   }

   public static void playTest() {
      testing = true;

      try {
         Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE, 1.0F));
      } finally {
         testing = false;
      }
   }

   public static boolean unused() {
      return slot == 0;
   }

   public static void attach(int source, boolean wanted) {
      ModConfig c = ModConfig.get();
      float strength = c.bassBoostOn ? c.bassBoost : 0.0F;
      boolean called = false;

      try {
         if (!ready()) {
            return;
         }

         called = true;
         if (AL10.alIsSource(source)) {
            if (strength != applied) {
               EXTEfx.alAuxiliaryEffectSlotf(slot, 2, strength);
               if (ok("Staerke")) {
                  applied = strength;
               }
            }

            AL10.alSourcef(source, 131080, 1.0F);
            ok("Entfernung");
            AL11.alSource3i(source, 131078, wanted && strength > 0.0F ? slot : 0, 0, 0);
            ok("Effekt");
            return;
         }
      } catch (RuntimeException var9) {
         usable = false;
         LoggerFactory.getLogger("Astra").warn("Bass Boost geht hier nicht: {}", var9.toString());
         return;
      } finally {
         if (called) {
            AL10.alGetError();
         }
      }
   }

   private static boolean ok(String what) {
      int error = AL10.alGetError();
      if (error == 0) {
         return true;
      } else {
         errors++;
         errorsTotal++;
         if (errorsTotal <= 5) {
            LoggerFactory.getLogger("Astra").warn("Bass Boost: OpenAL-Fehler bei {} (0x{})", what, Integer.toHexString(error));
         }

         if (errors >= 20 && usable) {
            usable = false;
            LoggerFactory.getLogger("Astra").warn("Bass Boost: zu viele OpenAL-Fehler, fuer diesen Audio-Start aus");
         }

         return false;
      }
   }

   private static boolean ready() {
      long now = ALC10.alcGetCurrentContext();
      if (now == 0L) {
         return false;
      } else {
         if (now != context || usable && !alive()) {
            context = now;
            applied = -1.0F;
            errors = 0;
            usable = setup(now);
            if (!usable) {
               LoggerFactory.getLogger("Astra").warn("Bass Boost: Audio-Treiber unterstuetzt keine Effekte");
            }
         }

         return usable;
      }
   }

   private static boolean alive() {
      try {
         boolean alive = slot != 0 && EXTEfx.alIsAuxiliaryEffectSlot(slot) && EXTEfx.alIsEffect(effect);
         AL10.alGetError();
         return alive;
      } catch (RuntimeException var1) {
         return false;
      }
   }

   public static int errorsForTest() {
      return errorsTotal;
   }

   private static boolean setup(long ctx) {
      long device = ALC10.alcGetContextsDevice(ctx);
      if (ALC10.alcIsExtensionPresent(device, "ALC_EXT_EFX") && ALC10.alcGetInteger(device, 131075) >= 1) {
         AL10.alGetError();
         effect = EXTEfx.alGenEffects();
         EXTEfx.alEffecti(effect, 32769, 12);
         EXTEfx.alEffectf(effect, 1, 3.98F);
         EXTEfx.alEffectf(effect, 2, 200.0F);
         EXTEfx.alEffectf(effect, 3, 0.126F);
         EXTEfx.alEffectf(effect, 6, 0.126F);
         EXTEfx.alEffectf(effect, 9, 0.126F);
         slot = EXTEfx.alGenAuxiliaryEffectSlots();
         EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
         return AL10.alGetError() == 0;
      } else {
         return false;
      }
   }

   public static String measureForTest() {
      long oldContext = ALC10.alcGetCurrentContext();
      ALCapabilities oldCaps = AL.getCapabilities();
      long savedContext = context;
      int savedEffect = effect;
      int savedSlot = slot;
      boolean savedUsable = usable;
      boolean savedOn = ModConfig.get().bassBoostOn;
      float savedApplied = applied;
      float savedBass = ModConfig.get().bassBoost;
      long device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((ByteBuffer)null);
      IntBuffer attrs = BufferUtils.createIntBuffer(7).put(new int[]{6544, 5377, 6545, 5126, 4103, 48000, 0});
      attrs.flip();
      long ctx = ALC10.alcCreateContext(device, attrs);

      String var28;
      try {
         ALC10.alcMakeContextCurrent(ctx);
         AL.createCapabilities(ALC.createCapabilities(device));
         StringBuilder out = new StringBuilder();

         for (int hz : new int[]{60, 120, 1000, 5000}) {
            double dry = rms(device, hz, false);
            double wet = rms(device, hz, true);
            out.append(hz).append("Hz=").append(String.format(Locale.ROOT, "%+.1fdB ", 20.0 * Math.log10(wet / dry)));
         }

         var28 = out.append("efx=").append(usable).toString().trim();
      } finally {
         ALC10.alcMakeContextCurrent(oldContext);
         AL.setCurrentProcess(oldCaps);
         ALC10.alcDestroyContext(ctx);
         ALC10.alcCloseDevice(device);
         context = savedContext;
         effect = savedEffect;
         slot = savedSlot;
         usable = savedUsable;
         applied = savedApplied;
         ModConfig.get().bassBoostOn = savedOn;
         ModConfig.get().bassBoost = savedBass;
      }

      return var28;
   }

   private static double rms(long device, int hz, boolean boosted) {
      int frames = 48000;
      ShortBuffer wave = BufferUtils.createShortBuffer(frames);

      for (int i = 0; i < frames; i++) {
         wave.put(i, (short)(Math.sin((Math.PI * 2) * hz * i / 48000.0) * 8000.0));
      }

      int buffer = AL10.alGenBuffers();
      int source = AL10.alGenSources();
      AL10.alBufferData(buffer, 4353, wave, 48000);
      AL10.alSourcei(source, 4105, buffer);
      ModConfig.get().bassBoostOn = true;
      ModConfig.get().bassBoost = boosted ? 1.0F : 0.0F;
      attach(source, true);
      AL10.alSourcePlay(source);
      FloatBuffer out = BufferUtils.createFloatBuffer(frames * 2);
      SOFTLoopback.alcRenderSamplesSOFT(device, out, frames);
      AL10.alSourceStop(source);
      double sum = 0.0;

      for (int i = frames / 2; i < frames; i++) {
         sum += out.get(i) * out.get(i);
      }

      AL10.alDeleteSources(source);
      AL10.alDeleteBuffers(buffer);
      return Math.sqrt(sum / (frames / 2.0));
   }

   private BassBoost() {
   }
}
