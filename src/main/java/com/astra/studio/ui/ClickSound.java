package com.astra.studio.ui;

import java.util.Random;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class ClickSound {
   public static final String[][] CHOICES = new String[][]{
      {"pop", "Pop", "Pop"},
      {"bubble", "Bubble", "Blase"},
      {"glass", "Glass", "Glas"},
      {"soft", "Soft tick", "Leiser Tick"},
      {"minecraft", "Minecraft", "Minecraft"},
      {"off", "Off", "Aus"}
   };
   private static final Random RANDOM = new Random();

   public static void play() {
      play(ModConfig.get().clickSound);
   }

   public static void play(String kind) {
      ModConfig c = ModConfig.get();
      if (kind != null && !kind.equals("off")) {
         float volume = Math.max(0.0F, Math.min(1.0F, c.clickVolume));
         if (!(volume <= 0.001F)) {
            float pitch = Math.max(0.5F, Math.min(2.0F, c.clickPitch));
            float jitter = 0.95F + RANDOM.nextFloat() * 0.1F;
            SoundEvent sound;
            float base;
            float loud;
            switch (kind) {
               case "pop":
                  sound = SoundEvents.ITEM_PICKUP;
                  base = 1.7F;
                  loud = 0.35F;
                  break;
               case "bubble":
                  sound = SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
                  base = 1.3F;
                  loud = 0.7F;
                  break;
               case "glass":
                  sound = SoundEvents.AMETHYST_BLOCK_HIT;
                  base = 1.8F;
                  loud = 0.6F;
                  break;
               case "soft":
                  sound = (SoundEvent)SoundEvents.NOTE_BLOCK_HAT.value();
                  base = 1.9F;
                  loud = 0.3F;
                  break;
               default:
                  sound = (SoundEvent)SoundEvents.UI_BUTTON_CLICK.value();
                  base = 1.0F;
                  loud = 0.25F;
                  jitter = 1.0F;
            }

            float finalPitch = Math.max(0.5F, Math.min(2.0F, base * pitch * jitter));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, finalPitch, loud * volume));
         }
      }
   }

   private ClickSound() {
   }
}
