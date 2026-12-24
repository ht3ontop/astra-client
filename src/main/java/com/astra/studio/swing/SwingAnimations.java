package com.astra.studio.swing;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import com.mojang.math.Axis;

public final class SwingAnimations {
   private static final float PI = (float) Math.PI;

   public static boolean active(HumanoidArm arm) {
      ModConfig c = ModConfig.get();
      if (AccessControl.isAllowed() && c.swingStyle != ModConfig.SwingStyle.DEFAULT) {
         LocalPlayer player = Minecraft.getInstance().player;
         return player == null ? false : appliesTo(player.getItemInHand(arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND));
      } else {
         return false;
      }
   }

   public static boolean appliesTo(ItemStack stack) {
      ModConfig c = ModConfig.get();
      if (stack.is(ItemTags.SWORDS)) {
         return c.swingSwords;
      } else if (stack.is(ItemTags.AXES)) {
         return c.swingAxes;
      } else if (stack.is(Items.MACE)) {
         return c.swingMace;
      } else {
         return !stack.is(ItemTags.PICKAXES) && !stack.is(ItemTags.SHOVELS) && !stack.is(ItemTags.HOES)
            ? c.swingOther
            : c.swingTools;
      }
   }

   public static boolean apply(PoseStack m, HumanoidArm arm, float p) {
      if (!active(arm)) {
         return false;
      } else {
         int i = arm == HumanoidArm.RIGHT ? 1 : -1;
         switch (ModConfig.get().swingStyle) {
            case SMOOTH:
               classic(m, i, p * p * (3.0F - 2.0F * p), 0.85F);
               break;
            case LIGHT:
               classic(m, i, p, 0.45F);
               break;
            case SLASH:
               slash(m, i, p);
               break;
            case STAB:
               stab(m, i, p);
               break;
            case SPIN:
               spin(m, i, p);
               break;
            default:
               classic(m, i, p, 1.0F);
         }

         return true;
      }
   }

   private static void classic(PoseStack m, int i, float p, float amount) {
      float sq = Mth.sqrt(p);
      m.translate(
         i * -0.4F * amount * Mth.sin(sq * (float) Math.PI),
         0.2F * amount * Mth.sin(sq * 2.0F * (float) Math.PI),
         -0.2F * amount * Mth.sin(p * (float) Math.PI)
      );
      float f = Mth.sin(p * p * (float) Math.PI);
      float g = Mth.sin(sq * (float) Math.PI);
      m.mulPose(Axis.YP.rotationDegrees(i * (45.0F + f * -20.0F * amount)));
      m.mulPose(Axis.ZP.rotationDegrees(i * g * -20.0F * amount));
      m.mulPose(Axis.XP.rotationDegrees(g * -80.0F * amount));
      m.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
   }

   private static void slash(PoseStack m, int i, float p) {
      float a = Mth.sin(Mth.sqrt(p) * (float) Math.PI);
      float sweep = p < 0.5F ? p * 2.0F : 1.0F;
      float back = p < 0.5F ? 1.0F : 1.0F - (p - 0.5F) * 2.0F;
      m.translate(i * -0.32F * a, 0.12F * a - 0.18F * sweep * back, -0.18F * a);
      m.mulPose(Axis.YP.rotationDegrees(i * 45.0F));
      m.mulPose(Axis.ZP.rotationDegrees(i * (25.0F - 95.0F * sweep) * back));
      m.mulPose(Axis.XP.rotationDegrees(-55.0F * a));
      m.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
   }

   private static void stab(PoseStack m, int i, float p) {
      float a = Mth.sin(Mth.sqrt(p) * (float) Math.PI);
      m.translate(i * -0.2F * a, 0.1F * a, -0.6F * a);
      m.mulPose(Axis.XP.rotationDegrees(-18.0F * a));
      m.mulPose(Axis.YP.rotationDegrees(i * 12.0F * a));
   }

   private static void spin(PoseStack m, int i, float p) {
      float a = Mth.sin(p * (float) Math.PI);
      float turn = p * p * (3.0F - 2.0F * p);
      m.translate(i * -0.25F * a, 0.15F * a, -0.15F * a);
      m.translate(0.0F, 0.1F, 0.0F);
      m.mulPose(Axis.ZP.rotationDegrees(i * 360.0F * turn));
      m.translate(0.0F, -0.1F, 0.0F);
   }

   private SwingAnimations() {
   }
}
