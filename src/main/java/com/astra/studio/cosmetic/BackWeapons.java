package com.astra.studio.cosmetic;

import com.astra.studio.config.ModConfig;
import com.astra.studio.perf.FpsSaver;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import com.mojang.math.Axis;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.core.component.DataComponents;

public final class BackWeapons {
   private static final ItemStackRenderState FIRST = new ItemStackRenderState();
   private static final ItemStackRenderState SECOND = new ItemStackRenderState();

   public static ItemStack[] pick(LocalPlayer p) {
      ItemStack sword = null;
      ItemStack other = null;
      int sel = p.getInventory().getSelectedSlot();

      for (int i = 0; i < 9; i++) {
         if (i != sel) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty()) {
               if (sword == null && s.is(ItemTags.SWORDS)) {
                  sword = s;
               } else if (other == null && (s.is(ItemTags.AXES) || s.is(Items.MACE))) {
                  other = s;
               }
            }
         }
      }

      if (!ModConfig.get().backWeaponSecond) {
         other = null;
      }

      return new ItemStack[]{sword, other};
   }

   static void submit(PoseStack m, SubmitNodeCollector collector, int light, AvatarRenderState state, PlayerModel model, boolean cape) {
      ModConfig c = ModConfig.get();
      if (c.backWeaponOn && c.cosmeticsOn && !FpsSaver.off("cosmetics")) {
         if (!state.chestEquipment.has(DataComponents.GLIDER)) {
            cape |= state.showCape && state.skin != null && state.skin.cape() != null;
            if (!cape || c.backWeaponWithCape) {
               Minecraft mc = Minecraft.getInstance();
               LocalPlayer p = mc.player;
               if (p != null) {
                  ItemStack[] w = pick(p);
                  ItemStack first = w[0] != null ? w[0] : w[1];
                  ItemStack second = w[0] != null ? w[1] : null;
                  if (first != null) {
                     float back = 2.25F + (state.chestEquipment.isEmpty() ? 0.0F : 1.1F) + (cape ? 1.15F : 0.0F);
                     draw(m, collector, light, model, mc, p, first, FIRST, back, false);
                     if (second != null) {
                        draw(m, collector, light, model, mc, p, second, SECOND, back + 0.35F, true);
                     }
                  }
               }
            }
         }
      }
   }

   private static void draw(
      PoseStack m,
      SubmitNodeCollector collector,
      int light,
      PlayerModel model,
      Minecraft mc,
      LocalPlayer p,
      ItemStack stack,
      ItemStackRenderState render,
      float back,
      boolean mirrored
   ) {
      mc.getItemModelResolver().updateForLiving(render, stack, ItemDisplayContext.NONE, p);
      if (!render.isEmpty()) {
         m.pushPose();
         model.root().translateAndRotate(m);
         model.body.translateAndRotate(m);
         m.translate(0.0F, 0.3875F, back / 16.0F);
         if (mirrored) {
            m.mulPose(Axis.YP.rotationDegrees(180.0F));
         }

         m.scale(0.82F, 0.82F, 0.82F);
         render.submit(m, collector, light, OverlayTexture.NO_OVERLAY, 0);
         m.popPose();
      }
   }

   private BackWeapons() {
   }
}
