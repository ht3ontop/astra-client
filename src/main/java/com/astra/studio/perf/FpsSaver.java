package com.astra.studio.perf;

import java.util.List;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping.Category;
import com.mojang.blaze3d.platform.InputConstants.Type;

public final class FpsSaver {
   public static final List<FpsSaver.Part> PARTS = List.of(
      new FpsSaver.Part("sky", "Sky styles", "Himmel-Styles"),
      new FpsSaver.Part("realsky", "Ultra Realistic Sky", "Ultra Realistic Sky"),
      new FpsSaver.Part("aurora", "Northern lights", "Polarlichter"),
      new FpsSaver.Part("glow", "Glow (crystals, trims, items)", "Leuchten (Crystals, Trims, Items)"),
      new FpsSaver.Part("effects", "Kill, crit and totem effects", "Kill-, Crit- und Totem-Effekte"),
      new FpsSaver.Part("cosmetics", "Cosmetics", "Cosmetics")
   );
   private static KeyMapping key;

   public static boolean off(String part) {
      ModConfig c = ModConfig.get();
      return c.fpsSaver && !c.fpsSaverKeep.contains(part);
   }

   public static void register(Category category) {
      key = KeyBindingHelper.registerKeyBinding(
         new KeyMapping("key.astrax.fps_saver", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category)
      );
   }

   public static KeyMapping key() {
      return key;
   }

   public static void tick(Minecraft mc) {
      while (key != null && com.astra.KeyCombo.consumeClick(key)) {
         ModConfig c = ModConfig.get();
         c.fpsSaver = !c.fpsSaver;
         c.save();
         if (mc.player != null) {
            Component text = Component.literal(c.fpsSaver ? Lang.t("FPS saver on", "FPS-Sparmodus an") : Lang.t("FPS saver off", "FPS-Sparmodus aus"));
            mc.player.displayClientMessage(text, true);
         }
      }
   }

   private FpsSaver() {
   }

   public record Part(String key, String en, String de) {
      public String label() {
         return Lang.t(this.en, this.de);
      }
   }
}
