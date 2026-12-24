package com.astra.studio.hit;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.sound.SoundCatalog;
import com.astra.studio.sound.SoundStyles;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class MuteSounds {
   public static boolean muted(Identifier soundId) {
      if (soundId != null && AccessControl.isAllowed()) {
         ModConfig c = ModConfig.get();
         String path = soundId.getPath();
         return c.muteAttackSounds && path.startsWith("entity.player.attack.")
            ? !SoundStyles.hasStyle(SoundCatalog.Category.HIT)
            : c.muteHurtSounds
               && path.startsWith("entity.")
               && (path.endsWith(".hurt") || path.contains(".hurt_"))
               && !SoundStyles.hasStyle(SoundCatalog.Category.HURT);
      } else {
         return false;
      }
   }

   public static boolean muted(SoundInstance sound) {
      Identifier id = sound.getIdentifier();
      return muted(id) || opponentHurtMuted(sound, id);
   }

   private static boolean opponentHurtMuted(SoundInstance sound, Identifier id) {
      if (id != null && AccessControl.isAllowed()) {
         String path = id.getPath();
         if (path.startsWith("entity.") && (path.endsWith(".hurt") || path.contains(".hurt_"))) {
            if (!SoundStyles.hasStyle(SoundCatalog.Category.HIT) || !SoundStyles.muteMinecraft(SoundCatalog.Category.HIT)) {
               return false;
            } else if (path.startsWith("entity.player.hurt") && SoundStyles.hasStyle(SoundCatalog.Category.HURT)) {
               return false;
            } else {
               LocalPlayer p = Minecraft.getInstance().player;
               if (p != null && !sound.isRelative()) {
                  double dx = sound.getX() - p.getX();
                  double dy = sound.getY() - p.getY();
                  double dz = sound.getZ() - p.getZ();
                  return dx * dx + dy * dy + dz * dz > 1.0;
               } else {
                  return false;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private MuteSounds() {
   }
}
