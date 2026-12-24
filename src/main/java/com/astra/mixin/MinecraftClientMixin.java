package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public class MinecraftClientMixin {
   /** Other players (through walls, or only when seen); yourself in F5 when switched on. */
   private static boolean astra$glowTarget(Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      if (entity == mc.player) {
         return Effects.glowSelf && !mc.options.getCameraType().isFirstPerson();
      }

      if (com.astra.Looks.skip(entity)) {
         return false;
      }

      return Effects.glowSeeThrough || com.astra.PlayerSight.seen(entity);
   }

   @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
   private boolean astra$crystalOutline(boolean original, Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      if (Effects.glowPlayers && entity instanceof net.minecraft.world.entity.player.Player p && (p != mc.player || Effects.glowSelf)) {
         // Renders overrides the vanilla Glowing effect: only the chosen look shows, never the white/team outline on top.
         return com.astra.Looks.wantsOutline() && astra$glowTarget(entity) || com.astra.api.Addons.glows(entity);
      }

      return original || Effects.crystalOutline && Effects.crystalStyle == 0 && entity instanceof EndCrystal || com.astra.api.Addons.glows(entity)
         || Effects.glowPlayers && entity instanceof net.minecraft.world.entity.player.Player && com.astra.Looks.wantsOutline() && astra$glowTarget(entity);
   }
}
