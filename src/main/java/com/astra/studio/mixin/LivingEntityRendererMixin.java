package com.astra.studio.mixin;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.emote.Emotes;
import com.astra.studio.emote.Pose;
import com.astra.studio.emote.Seat;
import com.astra.studio.hit.HitColor;
import com.astra.studio.hit.HurtProgress;
import com.astra.studio.online.ModBadge;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.view.DeathGhost;
import com.astra.studio.view.KillShow;
import com.astra.studio.view.RoleSign;
import com.astra.studio.view.ShieldStatus;
import com.astra.studio.view.TikTokTag;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntityRenderer.class})
public abstract class LivingEntityRendererMixin {
   @Inject(
      method = {"extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V"},
      at = {@At("TAIL")}
   )
   private void astra$hurtProgress(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
      float progress = entity.deathTime > 0
         ? 1.0F
         : (entity.hurtDuration > 0 ? Math.max(0.0F, Math.min(1.0F, (entity.hurtTime - tickDelta) / entity.hurtDuration)) : 0.0F);
      ((HurtProgress)state).astra$setHurtProgress(progress);
      Minecraft mc = Minecraft.getInstance();
      ((HurtProgress)state).astra$setSelf(entity == mc.player);
      ((HurtProgress)state).astra$setRemote(entity != mc.player && entity instanceof Player ? OnlineCosmetics.of(entity.getUUID()) : null);
      ((HurtProgress)state).astra$setShieldTint(ShieldStatus.tintFor(entity));
      ((HurtProgress)state).astra$setHidden(false);
      ModConfig cfg = ModConfig.get();
      if (cfg.noDeathAnim && entity.deathTime > 0 && AccessControl.isAllowed() && (entity instanceof Player || cfg.noDeathAnimMobs)) {
         state.deathTime = 0.0F;
         state.hasRedOverlay = true;
         if ((entity.deathTime + tickDelta) / 20.0F > cfg.deathRedSeconds) {
            ((HurtProgress)state).astra$setHidden(true);
            state.shadowRadius = 0.0F;
            state.nameTag = null;
         }
      }

      if (DeathGhost.hides(entity) || KillShow.hides(entity)) {
         state.displayFireAnimation = false;
         ((HurtProgress)state).astra$setHidden(true);
         state.shadowRadius = 0.0F;
         state.nameTag = null;
      }

      boolean ownName = ModConfig.get().ownNametag && AccessControl.isAllowed();
      if (entity == mc.player
         && !(mc.screen instanceof AbstractContainerScreen)
         && (TikTokTag.shownActive() || RoleSign.active() || ownName)
         && state.nameTag == null) {
         state.nameTag = entity.getDisplayName();
         state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(tickDelta));
      }

      if (state.nameTag != null && entity instanceof Player) {
         OnlineCosmetics.Remote other = ((HurtProgress)state).astra$remote();
         ModBadge.Look look = entity == mc.player
            ? (OnlineCosmetics.connected() ? ModBadge.own() : null)
            : (other != null ? OnlineCosmetics.cachedBadge(other.id()) : null);
         if (look != null) {
            state.nameTag = ModBadge.prefix(state.nameTag, look, entity.getScoreboardName());
         }
      }

      Pose.Shot shot = Emotes.shot(entity, tickDelta);
      if (entity instanceof Player rider && Math.max(Seat.mounted(rider, 0), Seat.mounted(rider, 1)) > 0.0F) {
         state.yRot = Mth.clamp(state.yRot, -85.0F, 85.0F);
      }

      ((HurtProgress)state).astra$setEmote(shot);
      if (shot != null && shot.nameDrop != 0.0F && state.nameTagAttachment != null) {
         state.nameTagAttachment = state.nameTagAttachment.add(0.0, -shot.nameDrop, 0.0);
      }
   }

   @Inject(
      method = {"submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$hideDead(LivingEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo ci) {
      if (((HurtProgress)state).astra$hidden()) {
         ci.cancel();
      }
   }

   @Inject(
      method = {"getOverlayCoords"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private static void astra$hitTarget(LivingEntityRenderState state, float whiteOverlayProgress, CallbackInfoReturnable<Integer> cir) {
      cir.setReturnValue(HitColor.bodyOverlay(state, cir.getReturnValueI()));
   }
}
