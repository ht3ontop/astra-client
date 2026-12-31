package com.astra.mixin;

import com.astra.Cosmetics;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class HatMixin {
   @Shadow
   @Final
   protected ItemModelResolver itemModelResolver;

   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
   private void astra$hat(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
      // fields on the render state (AstraRenderState) instead of WeakHashMaps keyed by a new state every frame
      com.astra.AstraRenderState st = (com.astra.AstraRenderState)state;
      st.astra$setHatScale(Float.NaN);
      st.astra$setWings(null);
      st.astra$setWingPose(null);
      if (entity instanceof Player p0) {
         st.astra$setOwner(p0.getUUID());
         Cosmetics.markPreview(state, p0.getUUID());
      }

      if (entity instanceof Player player && !entity.isInvisible()) {
         Cosmetics.Cosmetic wings = Cosmetics.worn(player.getUUID(), "wings");
         if (wings != null) {
            st.astra$setWings(wings);
            st.astra$setWingPose(com.astra.WingMotion.update(player, Cosmetics.wingSpeed(wings), com.astra.WingsFeature.insect(wings)));
         }

         Cosmetics.Cosmetic hat = Cosmetics.worn(player.getUUID(), "hat");
         if (hat != null && !com.astra.Hats3D.has(hat) && !com.astra.geo.GeoCosmetics.has(hat) && state.headItem.isEmpty() && state.wornHeadType == null) {
            this.itemModelResolver.updateForLiving(state.headItem, Cosmetics.hatStack(hat), ItemDisplayContext.HEAD, entity);
            float scale = Cosmetics.hatScale(hat) * (entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 1.0F : 1.15F);
            if (scale != 1.0F) {
               st.astra$setHatScale(scale);
            }
         }
      }
   }
}
