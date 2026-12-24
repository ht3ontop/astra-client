package com.astra.mixin;

import com.astra.Effects;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hide Armor: skips the chosen armour pieces on players (only on you, or on everyone). */
@Mixin(HumanoidArmorLayer.class)
public class ModuleArmorMixin {
   @Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
   private void astra$hideArmor(PoseStack matrices, SubmitNodeCollector queue, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
      boolean hide = switch (slot) {
         case HEAD -> Effects.hideHelmet;
         case CHEST -> Effects.hideChest;
         case LEGS -> Effects.hideLegs;
         case FEET -> Effects.hideBoots;
         default -> false;
      };
      if (!hide) {
         return;
      }

      java.util.UUID owner = com.astra.Emotes.STATE_OWNER.get(state);
      if (owner == null) {
         return; // not a player (armour stands, zombies keep theirs)
      }

      // "You" = your entity on this server (offline-mode servers give you a different UUID) or your account.
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      if (!Effects.hideArmorOnlyMe || mc.player != null && owner.equals(mc.player.getUUID()) || owner.equals(mc.getUser().getProfileId())) {
         ci.cancel();
      }
   }
}
