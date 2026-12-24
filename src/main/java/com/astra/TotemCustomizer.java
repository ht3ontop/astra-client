package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Totem Customizer: the totem in your hand and the pop on your screen, your way - size of the held
 * totem (or a slow breathing between two sizes), no dip when a totem comes into your hand, the pop
 * animation on or off, how long it lasts, how big it is, no spinning, always in the middle and at one
 * fixed size. Saved in config/astra/totem_customizer.json; the first time, settings of the mod it
 * replaces are taken over if that mod's config file is still there.
 */
public final class TotemCustomizer {
   public static boolean enabled;
   public static float heldSize = 1.0F;
   public static boolean sizeWave;
   public static float waveSpeed = 1.0F;
   public static float waveMin = 0.5F;
   public static float waveMax = 1.0F;
   public static boolean noEquipDip;
   public static boolean popOn = true;
   /** How long the pop shows, in ticks (vanilla 40). */
   public static int popTicks = 40;
   public static float popSize = 0.3F;
   public static boolean noSpin;
   public static boolean centred;
   public static boolean fixedSize;
   private static boolean loaded;

   private TotemCustomizer() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("totem_customizer.json");
   }

   private static float f(JsonObject o, String k, float def, float min, float max) {
      return o.has(k) ? Math.max(min, Math.min(max, o.get(k).getAsFloat())) : def;
   }

   private static boolean b(JsonObject o, String k, boolean def) {
      return o.has(k) ? o.get(k).getAsBoolean() : def;
   }

   public static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            enabled = b(o, "enabled", enabled);
            heldSize = f(o, "held_size", heldSize, 0.05F, 3.0F);
            sizeWave = b(o, "size_wave", sizeWave);
            waveSpeed = f(o, "wave_speed", waveSpeed, 0.05F, 10.0F);
            waveMin = f(o, "wave_min", waveMin, 0.05F, 3.0F);
            waveMax = f(o, "wave_max", waveMax, 0.05F, 3.0F);
            noEquipDip = b(o, "no_equip_dip", noEquipDip);
            popOn = b(o, "pop_on", popOn);
            popTicks = Math.round(f(o, "pop_ticks", popTicks, 1.0F, 200.0F));
            popSize = f(o, "pop_size", popSize, 0.05F, 3.0F);
            noSpin = b(o, "no_spin", noSpin);
            centred = b(o, "centred", centred);
            fixedSize = b(o, "fixed_size", fixedSize);
            return;
         }

         // first start: take over what was set in the replaced mod
         Path old = FabricLoader.getInstance().getConfigDir().resolve("totemtweaks.json");
         if (Files.isRegularFile(old)) {
            JsonObject o = JsonParser.parseString(Files.readString(old, StandardCharsets.UTF_8)).getAsJsonObject();
            enabled = true;
            heldSize = f(o, "totemSize", heldSize, 0.05F, 3.0F);
            popSize = f(o, "popSize", popSize, 0.05F, 3.0F);
            noEquipDip = b(o, "disableEquipAnimation", noEquipDip);
            popOn = b(o, "TotemPopAnimation", popOn);
            popTicks = Math.round(f(o, "animationSpeed", popTicks, 1.0F, 200.0F));
            centred = b(o, "lockRotationPosition", centred);
            noSpin = b(o, "disableRotations", noSpin);
            fixedSize = b(o, "staticSize", fixedSize);
            sizeWave = b(o, "enableTotemSizeChange", sizeWave);
            waveSpeed = f(o, "totemSizeChangeSpeed", waveSpeed, 0.05F, 10.0F);
            waveMin = f(o, "minTotemSize", waveMin, 0.05F, 3.0F);
            waveMax = f(o, "maxTotemSize", waveMax, 0.05F, 3.0F);
            save();
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read the totem settings: {}", e.toString());
      }
   }

   public static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("enabled", enabled);
         o.addProperty("held_size", heldSize);
         o.addProperty("size_wave", sizeWave);
         o.addProperty("wave_speed", waveSpeed);
         o.addProperty("wave_min", waveMin);
         o.addProperty("wave_max", waveMax);
         o.addProperty("no_equip_dip", noEquipDip);
         o.addProperty("pop_on", popOn);
         o.addProperty("pop_ticks", popTicks);
         o.addProperty("pop_size", popSize);
         o.addProperty("no_spin", noSpin);
         o.addProperty("centred", centred);
         o.addProperty("fixed_size", fixedSize);
         Files.createDirectories(file().getParent());
         AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save the totem settings: {}", e.toString());
      }
   }

   public static boolean on() {
      load();
      return enabled;
   }

   /** Size of the totem in your hand right now (with the breathing, if switched on). */
   public static float held() {
      if (!sizeWave) {
         return heldSize;
      }

      double t = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 1000.0 * waveSpeed);
      return (float)(waveMin + (waveMax - waveMin) * t);
   }

   /** Plays a totem pop on your screen only (to try the settings). */
   public static void testPop() {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      if (mc.player != null) {
         mc.particleEngine.createTrackingEmitter(mc.player, net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, 30);
         mc.gameRenderer.displayItemActivation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
      }
   }
}
