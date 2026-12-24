package com.astra.styles;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/** the player outline: a neon glow around you and/or other players, own colour and width. */
public final class PlayerOutline {
   /** While a setting is changed you always see your own outline. */
   public static volatile boolean previewSelf;
   private static final java.util.Map<Integer, long[]> SIGHT = new java.util.HashMap<>();

   private PlayerOutline() {
   }

   /** True when this entity should get the outline. Server glowing stays vanilla. */
   public static boolean outlines(Entity entity) {
      Minecraft client = Minecraft.getInstance();
      if (previewSelf && entity == client.player) {
         return true;
      }

      if (!StyleFx.outline || !(entity instanceof Player p) || entity.isCurrentlyGlowing() || client.player == null) {
         return false;
      }

      if (entity == client.player) {
         return StyleFx.outlineSelf;
      }

      if (entity.isInvisible() && !wearsArmor(p)) {
         return false;
      }

      return StyleFx.outlineOthers && canSee(client, entity);
   }

   /** The line of sight is checked once per tick per player, not every frame. */
   private static boolean canSee(Minecraft client, Entity entity) {
      long tick = client.level == null ? 0 : client.level.getGameTime();
      long[] cached = SIGHT.get(entity.getId());
      if (cached != null && cached[0] == tick) {
         return cached[1] == 1;
      }

      if (SIGHT.size() > 256) {
         SIGHT.clear();
      }

      // From the camera (also in third person) to head, chest and feet: the glow outline is drawn on top of
      // everything, so it is only shown when no block covers any part of the player.
      boolean visible = client.level != null;
      net.minecraft.world.phys.Vec3 cam = client.gameRenderer.getMainCamera().position();
      double[] heights = {entity.getBbHeight() * 0.92, entity.getBbHeight() * 0.55, 0.12};
      for (int i = 0; visible && i < heights.length; i++) {
         net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(entity.getX(), entity.getY() + heights[i], entity.getZ());
         net.minecraft.world.phys.HitResult hit = client.level.clip(new net.minecraft.world.level.ClipContext(
            cam, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, client.player));
         visible = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS;
      }
      SIGHT.put(entity.getId(), new long[]{tick, visible ? 1 : 0});
      return visible;
   }

   private static boolean wearsArmor(Player player) {
      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         if (!player.getItemBySlot(slot).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   /** The "Neon Glow" post effect for the chosen width; with the outline off the vanilla glow stays. */
   public static Identifier postEffect(Identifier vanilla) {
      if (!StyleFx.outline && !previewSelf) {
         return vanilla;
      }

      return Identifier.fromNamespaceAndPath("astra", "neon_" + Math.max(1, Math.min(6, StyleFx.outlineWidth)));
   }

   /** Outline colour as 0xRRGGBB. */
   public static int color() {
      if (StyleFx.outlineRainbow) {
         float hue = (System.currentTimeMillis() % 4000L) / 4000.0F;
         return java.awt.Color.HSBtoRGB(hue, 0.7F, 1.0F) & 0xFFFFFF;
      }

      return StyleFx.outlineColor & 0xFFFFFF;
   }
}
