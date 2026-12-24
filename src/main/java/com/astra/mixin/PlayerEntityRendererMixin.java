package com.astra.mixin;

import com.astra.Badges;
import com.astra.CombatTracker;
import com.astra.Effects;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class PlayerEntityRendererMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
   private void astra$nameExtras(Avatar player, AvatarRenderState state, float tickDelta, CallbackInfo ci) {
      // Emoting: the items in both hands and the cape are put away (client-side, only how it looks).
      if (com.astra.Emotes.runningId(player.getUUID()) != null) {
         if (Effects.emoteHideItems) {
            state.rightHandItemState.clear();
            state.leftHandItemState.clear();
            state.rightHandItemStack = net.minecraft.world.item.ItemStack.EMPTY;
            state.leftHandItemStack = net.minecraft.world.item.ItemStack.EMPTY;
         }
         if (Effects.emoteHideCosmetics) {
            state.showCape = false;
         }
      }

      // "Nametag in F5" (and the gametest hook): show your own nametag, vanilla never does.
      // Only for you, in third person (menu previews clear the name themselves).
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      // Client Side Trims: on you (and your stand-ins in the menu cards).
      if (player == mc.player || com.astra.Cosmetics.standInFor(player.getUUID()) != null) {
         com.astra.ClientTrims.apply(state);
      }

      com.astra.disguise.Disguises.trims(player.getUUID(), state);
      ASTRA$CARRIER.remove(state);
      ASTRA$LIFT.remove(state);
      // Where the server's own nametag (text displays / armor stands) ends above the feet, -1 if it draws none.
      double serverTop = player instanceof net.minecraft.world.entity.player.Player sp && player != mc.player ? com.astra.ServerNametags.top(sp) : -1.0;
      // A server that draws its own nametag (text displays / armor stands): that one stays, Astra adds no second one.
      boolean ownTag = Boolean.getBoolean("astra.ownTag")
         || (Effects.ownNametag || Effects.pingDisplay && Effects.pingF5) && !mc.options.getCameraType().isFirstPerson() && !state.isInvisible
            && !(player instanceof net.minecraft.world.entity.player.Player me && com.astra.ServerNametags.hasServerTag(me));
      if (state.nameTag == null && ownTag && player == mc.player) {
         state.nameTag = player.getDisplayName();
         state.nameTagAttachment = new net.minecraft.world.phys.Vec3(0.0, state.boundingBoxHeight, 0.0);
      }

      if (state.nameTag != null) {
         // VIP: animated nametag style (Cosmetics → Nametag).
         com.astra.Cosmetics.Cosmetic tag = Badges.vip(player.getUUID()) ? com.astra.Cosmetics.worn(player.getUUID(), "nametag") : null;
         if (tag != null && tag.data().has("style")) {
            String name = player.getName().getString();
            int at = com.astra.Extras.findName(state.nameTag.getString(), name);
            // Name not in the tag (a server's own nick / glyph tag): leave it alone, recolouring it would wreck its fonts.
            if (at >= 0) {
               state.nameTag = com.astra.Extras.styleNameIn(state.nameTag, player.getUUID(), at, name.length());
            }
         }

         int pops = Effects.popCounter && Effects.popNametag ? CombatTracker.pops(player.getUUID()) : 0;
         if (pops > 0) {
            state.nameTag = Effects.popLeft
               ? Component.empty().append(Effects.popLabel(pops)).append("  ").append(state.nameTag)
               : state.nameTag.copy().append("  ").append(Effects.popLabel(pops));
         }

         if (player instanceof net.minecraft.world.entity.player.Player pl && player != mc.player) {
            Component totems = com.astra.InvSee.nametagLine(pl);
            if (totems != null) {
               ASTRA$TOTEM_LINE.put(state, totems);
            } else {
               ASTRA$TOTEM_LINE.remove(state);
            }
         }

         if (player == mc.player) {
            state.nameTag = com.astra.Modules.antiAltName(state.nameTag);
            if (Effects.pingDisplay && Effects.pingF5) {
               state.nameTag = com.astra.Modules.ownPing(state.nameTag);
            }
         } else {
            state.nameTag = com.astra.Modules.nametagExtras(state.nameTag, player);
         }

         state.nameTag = Badges.withLogo(player.getUUID(), state.nameTag);
         // The server shows the vanilla name AND its own lines over it: Astra's extra lines go above all of that.
         if (serverTop >= 0.0 && state.nameTagAttachment != null) {
            double nameTop = state.nameTagAttachment.y + 0.5;
            if (serverTop > nameTop) {
               ASTRA$LIFT.put(state, (float)(serverTop - nameTop + 0.05));
            }
         }
      } else if (serverTop >= 0.0 && !state.isInvisible && state.distanceToCameraSq < 4096.0) {
         // The server hides the vanilla nametag and draws its own: Astra's logo and totem line sit right above it.
         // (No server tag at all = the server hides this name on purpose: then Astra shows nothing either.)
         // Many servers hide the vanilla nametag (and draw their own with armor stands); show the icon on its own there.
         Component logo = Badges.logoOnly(player.getUUID());
         // Totem Pop Counter on these servers: next to the logo, over the server's name (it used to vanish there).
         int pops = Effects.popCounter && Effects.popNametag ? CombatTracker.pops(player.getUUID()) : 0;
         if (pops > 0) {
            logo = logo == null ? Effects.popLabel(pops) : Component.empty().append(logo).append("  ").append(Effects.popLabel(pops));
         }

         // Player Totem Counter on servers with their own nametags: the line hangs on the player, not on the vanilla tag.
         Component totems = player instanceof net.minecraft.world.entity.player.Player pl ? com.astra.InvSee.nametagLine(pl) : null;
         if (totems != null) {
            ASTRA$TOTEM_LINE.put(state, totems);
         } else {
            ASTRA$TOTEM_LINE.remove(state);
         }

         // vanilla hangs a name down from 0.5 above its attachment point (one line is 0.225 tall):
         // this puts the line's bottom just over the server's tag
         net.minecraft.world.phys.Vec3 above = new net.minecraft.world.phys.Vec3(0.0, serverTop + 0.04 + 0.225 - 0.5, 0.0);
         state.scoreText = null;
         if (logo != null) {
            state.nameTag = logo;
            state.nameTagAttachment = above;
         } else if (totems != null) {
            // Empty carrier so the nametag pass runs; astra$tagHead draws only the extras and cancels (no empty box).
            state.nameTag = Component.empty();
            state.nameTagAttachment = above;
            ASTRA$CARRIER.add(state);
         }
      }
   }

   @org.spongepowered.asm.mixin.Unique
   private boolean astra$raised;
   /** States whose nametag is only a carrier for the extra lines (the server draws the name itself). */
   @org.spongepowered.asm.mixin.Unique
   private static final java.util.Set<AvatarRenderState> ASTRA$CARRIER = java.util.Collections.newSetFromMap(java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>()));
   /** Player Totem Counter: the line drawn above each player's nametag. */
   /** How far Astra's extra lines go up to clear a server's own lines over the vanilla name. */
   @org.spongepowered.asm.mixin.Unique
   private static final java.util.Map<AvatarRenderState, Float> ASTRA$LIFT = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
   @org.spongepowered.asm.mixin.Unique
   private static final java.util.Map<AvatarRenderState, Component> ASTRA$TOTEM_LINE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

   // The Spotify line under the nametag (VIP); an animated nametag (VIP) is drawn by astra instead.
   @Inject(method = "submitNameTag(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
   private void astra$tagHead(AvatarRenderState state, com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.CameraRenderState camera, CallbackInfo ci) {
      this.astra$raised = false;
      if (ASTRA$CARRIER.contains(state) && state.nameTagAttachment != null) {
         this.astra$extras(state, matrices, queue, camera);
         ci.cancel();
         return;
      }

      java.util.UUID owner = com.astra.Emotes.STATE_OWNER.get(state);
      if (owner == null || state.nameTag == null || state.nameTagAttachment == null) {
         return;
      }

      float up = com.astra.SongPanel.height(owner);
      String anim = Badges.vip(owner) || Boolean.getBoolean("astra.ownTag") ? com.astra.Extras.tagAnimOf(owner) : "none";
      // Tags with custom fonts / glyph tricks (servers, other mods) are left to the vanilla renderer: our own drawing would garble them.
      if (!"none".equals(anim) && !com.astra.SongPanel.plainText(state.nameTag)) {
         anim = "none";
      }

      if (up > 0.0F) {
         com.astra.SongPanel.draw(state, owner, matrices, queue, camera);
      }

      // Beta, Bug Hunter and the rest stay out of the world (1.46) - they are in the Social tab.
      // The clan lines are the exception: they go over the Spotify panel, so the clan reads
      // right above the name.
      // The rows place themselves over the name; "up" stays untouched, otherwise
      // the name itself would travel upwards with them.
      if (com.astra.Tags.rowHeight(state.nameTag, owner) > 0.0F) {
         // A score line under the name (and the totem line over it) lifts the name: the clan rows go over those too.
         float lines = (state.scoreText != null ? 1 : 0) + (ASTRA$TOTEM_LINE.get(state) != null ? 1 : 0);
         com.astra.Tags.draw(state, owner, up + lines * 9.0F * 1.15F * 0.025F + ASTRA$LIFT.getOrDefault(state, 0.0F), matrices, queue, camera);
      }

      if (!"none".equals(anim)) {
         matrices.pushPose();
         matrices.translate(0.0, up, 0.0);
         if (state.scoreText != null) {
            queue.submitNameTag(matrices, state.nameTagAttachment, state.showExtraEars ? -10 : 0, state.scoreText, !state.isDiscrete, state.lightCoords, state.distanceToCameraSq, camera);
            matrices.translate(0.0F, 9.0F * 1.15F * 0.025F, 0.0F);
         }

         com.astra.SongPanel.drawName(anim, state, state.nameTag, matrices, queue, camera);
         // the totem line and chat bubbles belong above an animated name too (the TAIL inject does not run after a cancel)
         this.astra$extras(state, matrices, queue, camera);
         matrices.popPose();
         ci.cancel();
         return;
      }

      if (up > 0.0F) {
         matrices.pushPose();
         matrices.translate(0.0, up, 0.0);
         this.astra$raised = true;
      }
   }

   @Inject(method = "submitNameTag(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At("TAIL"))
   private void astra$tagTail(AvatarRenderState state, com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.CameraRenderState camera, CallbackInfo ci) {
      this.astra$extras(state, matrices, queue, camera);
      if (this.astra$raised) {
         matrices.popPose();
         this.astra$raised = false;
      }
   }

   @org.spongepowered.asm.mixin.Unique
   private void astra$extras(AvatarRenderState state, com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, net.minecraft.client.renderer.state.CameraRenderState camera) {
      if (com.astra.PerfLimits.farTag(state)) {
         return;
      }

      Component totems = state.nameTag != null && state.nameTagAttachment != null ? ASTRA$TOTEM_LINE.get(state) : null;
      boolean carrier = ASTRA$CARRIER.contains(state);
      float raise = ASTRA$LIFT.getOrDefault(state, 0.0F);
      matrices.pushPose();
      matrices.translate(0.0F, raise, 0.0F);
      if (totems != null) {
         // One line above the name (two when the server shows a score under it); right on the spot when the name is the server's.
         matrices.pushPose();
         matrices.translate(0.0F, 9.0F * 1.15F * 0.025F * (carrier ? 0 : state.scoreText != null ? 2 : 1), 0.0F);
         queue.submitNameTag(matrices, state.nameTagAttachment, 0, totems, !state.isDiscrete, state.lightCoords, state.distanceToCameraSq, camera);
         matrices.popPose();
      }

      // Hologram Text (Media and up): a glowing text above everything else on the nametag.
      java.util.UUID holoOwner = state.nameTagAttachment != null ? com.astra.Emotes.STATE_OWNER.get(state) : null;
      if (holoOwner != null && state.distanceToCameraSq < 48.0 * 48.0 && (com.astra.Effects.holoOthers || com.astra.Cosmetics.isMe(holoOwner))) {
         String holo = com.astra.Extras.holoOf(holoOwner);
         if (!holo.isEmpty()) {
            int lines = (state.nameTag != null && !carrier ? 1 : 0) + (state.scoreText != null ? 1 : 0) + (totems != null ? 1 : 0);
            float lift = 9.0F * 1.15F * 0.025F * lines + 0.1F + com.astra.SongPanel.height(holoOwner);
            com.astra.SongPanel.drawHolo(state, holo, lift, matrices, queue, camera);
         }
      }

      // Chat Tools › chat bubbles: the message above the head, highest line on top.
      java.util.UUID bubbleOwner = state.nameTagAttachment != null ? com.astra.Emotes.STATE_OWNER.get(state) : null;
      java.util.List<Component> bubble = bubbleOwner == null || state.distanceToCameraSq > 64.0 * 64.0 ? java.util.List.of() : com.astra.ChatToolsX.bubbleText(bubbleOwner);
      if (!bubble.isEmpty()) {
         int below = (state.nameTag != null && !carrier ? 1 : 0) + (state.scoreText != null ? 1 : 0) + (totems != null ? 1 : 0);
         if (holoOwner != null && !com.astra.Extras.holoOf(holoOwner).isEmpty() && state.distanceToCameraSq < 48.0 * 48.0) {
            below++;
         }

         for (int i = 0; i < bubble.size(); i++) {
            matrices.pushPose();
            matrices.translate(0.0F, 9.0F * 1.15F * 0.025F * (below + bubble.size() - 1 - i) + 0.12F, 0.0F);
            queue.submitNameTag(matrices, state.nameTagAttachment, 0, bubble.get(i), true, state.lightCoords, state.distanceToCameraSq, camera);
            matrices.popPose();
         }
      }

      matrices.popPose();
   }

   // First person: the skin overlay (glint / lightning) on your own hand too.
   @Inject(method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Lnet/minecraft/client/model/geom/ModelPart;Z)V", at = @At("TAIL"))
   private void astra$handOverlay(com.mojang.blaze3d.vertex.PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector queue, int light, net.minecraft.resources.Identifier skin, net.minecraft.client.model.geom.ModelPart arm, boolean sleeve, CallbackInfo ci) {
      com.astra.OverlayFeature.hand(matrices, queue, light, arm);
      com.astra.Modules.handChams(matrices, queue, light, arm);
   }
}
