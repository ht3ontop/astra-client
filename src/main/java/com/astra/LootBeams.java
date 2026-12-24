package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Loot Beams: a soft light beam rises from items lying on the ground, coloured by how rare the item is
 * (white, yellow, aqua, purple; enchanted gear glows purple too). Only drawn on your screen.
 */
public final class LootBeams {
   private static final Quaternionf NONE = new Quaternionf();
   private static int drawn;

   private LootBeams() {
   }

   public static void register() {
      com.astra.SafeTick.afterEntities(LootBeams::render);
   }

   /** Colour of the beam for this stack (RGB), or -1 = no beam. */
   public static int colour(ItemStack stack) {
      Rarity r = stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
      if (stack.isEnchanted() && r.ordinal() < Rarity.EPIC.ordinal()) {
         r = Rarity.RARE;
      }

      if (Effects.lootBeamsRareOnly && r == Rarity.COMMON) {
         return -1;
      }

      return switch (r) {
         case UNCOMMON -> 0xFFE45C;
         case RARE -> 0x55FFFF;
         case EPIC -> 0xD26CFF;
         default -> 0xFFFFFF;
      };
   }

   private static void render(WorldRenderContext ctx) {
      drawn = 0;
      Minecraft mc = Minecraft.getInstance();
      if (!Effects.lootBeams || mc.level == null || mc.player == null) {
         return;
      }

      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      double range = 48.0;
      float h = Math.max(1, Math.min(12, Effects.lootBeamHeight));
      float t = (mc.level.getGameTime() % 80L + pt) / 80.0F;
      float pulse = 0.85F + 0.15F * (float)Math.sin(t * Math.PI * 2.0);
      PoseStack ms = ctx.matrices();
      for (ItemEntity item : mc.level.getEntitiesOfClass(ItemEntity.class, new AABB(cam, cam).inflate(range))) {
         int rgb = colour(item.getItem());
         if (rgb < 0) {
            continue;
         }

         Vec3 p = item.getPosition(pt);
         ms.pushPose();
         ms.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
         int glow = (int)(0x50 * pulse) << 24 | rgb;
         int core = (int)(0xB0 * pulse) << 24 | rgb;
         ctx.commandQueue().submitCustomGeometry(ms, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> {
            Companions.box(e.pose(), e, vc, NONE, -0.09F, 0.0F, -0.09F, 0.09F, h, 0.09F, glow, Companions.FULL);
            Companions.box(e.pose(), e, vc, NONE, -0.035F, 0.0F, -0.035F, 0.035F, h * 0.92F, 0.035F, core, Companions.FULL);
         });
         ms.popPose();
         drawn++;
      }
   }

   /** Game test: how many beams were drawn last frame. */
   public static int drawnForTest() {
      return drawn;
   }
}
