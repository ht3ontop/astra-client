package com.astra.studio.zoom;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import com.mojang.blaze3d.platform.InputConstants.Type;

public final class Zoom {
   private static KeyMapping key;
   private static float current = 1.0F;
   private static float holdLevel = -1.0F;
   private static long lastNanos;
   private static boolean toggled;
   private static Boolean savedSmoothCamera;
   private static volatile float worldFov;
   private static volatile long worldFovNanos;

   public static void register(Category category) {
      key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astrax.zoom", Type.KEYSYM, com.astra.compat.Keys.NONE, category));
   }

   public static KeyMapping key() {
      return key;
   }

   public static boolean active() {
      Minecraft client = Minecraft.getInstance();
      if (key != null && client.screen == null && client.player != null) {
         ModConfig c = ModConfig.get();
         boolean on = c.zoomToggle ? toggled : key.isDown();
         return on && AccessControl.isAllowed() && c.zoomEnabled;
      } else {
         return false;
      }
   }

   public static void tick(Minecraft client) {
      if (key != null) {
         ModConfig c = ModConfig.get();

         while (com.astra.KeyCombo.consumeClick(key)) {
            if (c.zoomToggle) {
               toggled = !toggled;
            }
         }

         if (!c.zoomToggle || client.player == null) {
            toggled = false;
         }

         boolean cinematic = active() && c.zoomCinematic;
         if (cinematic && savedSmoothCamera == null) {
            savedSmoothCamera = client.options.smoothCamera;
            client.options.smoothCamera = true;
         } else if (!cinematic && savedSmoothCamera != null) {
            client.options.smoothCamera = savedSmoothCamera;
            savedSmoothCamera = null;
         }
      }
   }

   public static float factor() {
      long now = System.nanoTime();
      float dt = lastNanos == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastNanos) / 1.0E9F);
      lastNanos = now;
      boolean on = active();
      if (!on) {
         holdLevel = -1.0F;
      }

      float target = on ? level() : 1.0F;
      if (!ModConfig.get().zoomSmooth) {
         current = target;
      } else {
         current = current + (target - current) * (1.0F - (float)Math.exp(-dt * 14.0F));
      }

      if (Math.abs(current - target) < 0.002F) {
         current = target;
      }

      return current;
   }

   public static float currentFactor() {
      return current;
   }

   public static void noteWorldFov(float fov) {
      worldFov = fov;
      worldFovNanos = System.nanoTime();
   }

   public static float worldFov() {
      return System.nanoTime() - worldFovNanos < 500000000L ? worldFov : 0.0F;
   }

   private static float level() {
      return holdLevel > 0.0F ? holdLevel : ModConfig.get().zoomLevel;
   }

   public static void scroll(double amount) {
      float l = level() * (float)Math.pow(1.12, amount);
      holdLevel = Math.max(1.5F, Math.min(15.0F, l));
   }

   private Zoom() {
   }
}
