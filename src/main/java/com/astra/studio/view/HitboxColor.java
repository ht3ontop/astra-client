package com.astra.studio.view;

import java.util.List;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.client.Minecraft;

public final class HitboxColor {
   public static final List<HitboxColor.Kind> KINDS = List.of(
      new HitboxColor.Kind("player", "Players", "Spieler"),
      new HitboxColor.Kind("crystal", "End crystals", "End-Kristalle"),
      new HitboxColor.Kind("monster", "Monsters", "Monster"),
      new HitboxColor.Kind("animal", "Animals & villagers", "Tiere & Dorfbewohner"),
      new HitboxColor.Kind("projectile", "Pearls, arrows, wind charges", "Perlen, Pfeile, Wind Charges"),
      new HitboxColor.Kind("item", "Dropped items & XP", "Items am Boden & XP"),
      new HitboxColor.Kind("other", "Other (boats, TNT, armor stands ...)", "Andere (Boote, TNT, Rüstungsständer ...)")
   );
   private static final int WHITE = -1;
   private static final int RED = -65536;
   private static final int BLUE = -16776961;

   public static String kindOf(Entity e) {
      if (e instanceof Player) {
         return "player";
      } else if (e instanceof EndCrystal) {
         return "crystal";
      } else if (e instanceof Enemy) {
         return "monster";
      } else if (e instanceof Projectile) {
         return "projectile";
      } else if (e instanceof ItemEntity || e instanceof ExperienceOrb) {
         return "item";
      } else {
         return e instanceof LivingEntity && !(e instanceof ArmorStand) ? "animal" : "other";
      }
   }

   public static boolean hidden(Entity e) {
      List<String> off = ModConfig.get().hitboxOff;
      return e != null && !off.isEmpty() && AccessControl.isAllowed() && off.contains(kindOf(e));
   }

   public static boolean active() {
      return ModConfig.get().hitboxColorOn && AccessControl.isAllowed();
   }

   public static int color() {
      ModConfig c = ModConfig.get();
      return c.hitboxRainbow ? HitColor.rainbow((float)Util.getMillis() / 1000.0F) : c.hitboxColor | 0xFF000000;
   }

   public static int box(int original) {
      return active() && original == -1 ? color() : original;
   }

   public static int eye(int original) {
      return active() && !ModConfig.get().hitboxEyeLine && original == -65536 ? 0 : original;
   }

   public static int view(int original) {
      return active() && !ModConfig.get().hitboxViewArrow && original == -16776961 ? 0 : original;
   }

   public static float[] boxRgb(float r, float g, float b) {
      if (!active()) {
         return new float[]{r, g, b, 1.0F};
      } else if (r == 1.0F && g == 1.0F && b == 1.0F) {
         int c = color();
         return new float[]{(c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F, 1.0F};
      } else {
         return r == 1.0F && g == 0.0F && b == 0.0F && !ModConfig.get().hitboxEyeLine ? new float[]{r, g, b, 0.0F} : new float[]{r, g, b, 1.0F};
      }
   }

   public static boolean shown() {
      Minecraft mc = Minecraft.getInstance();
      return mc.debugEntries != null && mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES);
   }

   public static void setShown(boolean on) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.debugEntries != null) {
         mc.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, on ? DebugScreenEntryStatus.ALWAYS_ON : DebugScreenEntryStatus.NEVER);
      }
   }

   private HitboxColor() {
   }

   public record Kind(String key, String en, String de) {
   }
}
