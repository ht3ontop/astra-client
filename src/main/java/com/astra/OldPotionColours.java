package com.astra;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

/**
 * Old Potions › old colours: every effect (and so every potion and its particles) gets the colour it
 * had before Minecraft 1.19.4 changed them. The values are Minecraft's own old colours.
 */
public final class OldPotionColours {
   private static Map<MobEffect, Integer> colours;

   private OldPotionColours() {
   }

   public static boolean on() {
      return Effects.oldPotionColours && !MiniMods.installed("oldpotions");
   }

   private static void put(Map<MobEffect, Integer> m, Holder<MobEffect> effect, int rgb) {
      m.put(effect.value(), rgb);
   }

   private static synchronized Map<MobEffect, Integer> colours() {
      if (colours == null) {
         Map<MobEffect, Integer> m = new HashMap<>();
         put(m, MobEffects.SPEED, 0x7CAFC6);
         put(m, MobEffects.SLOWNESS, 0x5A6C81);
         put(m, MobEffects.HASTE, 0xD9C043);
         put(m, MobEffects.MINING_FATIGUE, 0x4A4217);
         put(m, MobEffects.STRENGTH, 0x932423);
         put(m, MobEffects.INSTANT_HEALTH, 0xF82423);
         put(m, MobEffects.INSTANT_DAMAGE, 0x430A09);
         put(m, MobEffects.JUMP_BOOST, 0x22FF4C);
         put(m, MobEffects.NAUSEA, 0x551D4A);
         put(m, MobEffects.REGENERATION, 0xCD5CAB);
         put(m, MobEffects.RESISTANCE, 0x99453A);
         put(m, MobEffects.FIRE_RESISTANCE, 0xE49A3A);
         put(m, MobEffects.WATER_BREATHING, 0x2E5299);
         put(m, MobEffects.INVISIBILITY, 0x7F8392);
         put(m, MobEffects.BLINDNESS, 0x1F1F23);
         put(m, MobEffects.NIGHT_VISION, 0x1F1FA1);
         put(m, MobEffects.HUNGER, 0x587653);
         put(m, MobEffects.WEAKNESS, 0x484D48);
         put(m, MobEffects.POISON, 0x4E9331);
         put(m, MobEffects.WITHER, 0x352A27);
         put(m, MobEffects.HEALTH_BOOST, 0xF87D23);
         put(m, MobEffects.ABSORPTION, 0x2552A5);
         put(m, MobEffects.SATURATION, 0xF82423);
         put(m, MobEffects.GLOWING, 0x94A061);
         put(m, MobEffects.LEVITATION, 0xCEFFFF);
         put(m, MobEffects.LUCK, 0x339900);
         put(m, MobEffects.UNLUCK, 0xC0A44D);
         put(m, MobEffects.SLOW_FALLING, 0xFFEFD1);
         put(m, MobEffects.CONDUIT_POWER, 0x1DC2D1);
         put(m, MobEffects.DOLPHINS_GRACE, 0x88A3BE);
         put(m, MobEffects.BAD_OMEN, 0x0B6138);
         put(m, MobEffects.HERO_OF_THE_VILLAGE, 0x44FF44);
         put(m, MobEffects.DARKNESS, 0x041D83);
         colours = m;
      }

      return colours;
   }

   /** The old colour of an effect, or null (then the new one stays). */
   public static Integer of(MobEffect effect) {
      return on() ? colours().get(effect) : null;
   }
}
