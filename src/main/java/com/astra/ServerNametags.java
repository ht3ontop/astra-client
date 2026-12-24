package com.astra;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Servers with their own nametag rendering (duelprac, centralpvp and many more) hide the vanilla nametag and show the
 * name with text displays or invisible armor stands, riding the player or floating over the head. Astra must not draw
 * a second name there, and its extras (logo, totem line, clan rows, bubbles) go above the server's tag, never through it.
 */
public final class ServerNametags {
   /** Height of one text line of a text display at scale 1, in blocks (vanilla: 9 px of 0.025). */
   private static final double LINE = 0.25;
   private static final Map<UUID, double[]> CACHE = new HashMap<>();
   private static long cacheTick = Long.MIN_VALUE;

   private ServerNametags() {
   }

   private static boolean isTagEntity(Entity e) {
      if (e instanceof Display.TextDisplay t) {
         return !t.getText().getString().isBlank();
      }

      return e instanceof ArmorStand && e.hasCustomName() && e.isCustomNameVisible() && e.isInvisible();
   }

   /** True when the server draws its own nametag above this player (passenger or entity floating over the head). */
   public static boolean hasServerTag(Player p) {
      return top(p) >= 0.0;
   }

   /**
    * How high above the player's feet the top of the server's own nametag is (blocks), or -1 when the server draws none.
    * Computed once per tick per player.
    */
   public static double top(Player p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return -1.0;
      }

      long tick = mc.level.getGameTime();
      if (tick != cacheTick) {
         CACHE.clear();
         cacheTick = tick;
      }

      double[] hit = CACHE.get(p.getUUID());
      if (hit != null) {
         return hit[0];
      }

      double best = -1.0;
      // riding the player (also stacked: a display riding a stand riding the player)
      for (Entity e : p.getIndirectPassengers()) {
         if (isTagEntity(e)) {
            best = Math.max(best, topOf(e, p));
         }
      }

      // floating over the head, moved by the server every tick
      double h = p.getBbHeight();
      AABB over = new AABB(p.getX() - 0.45, p.getY() + h - 0.5, p.getZ() - 0.45, p.getX() + 0.45, p.getY() + h + 1.8, p.getZ() + 0.45);
      for (Entity e : mc.level.getEntities(p, over, ServerNametags::isTagEntity)) {
         best = Math.max(best, topOf(e, p));
      }

      CACHE.put(p.getUUID(), new double[]{best});
      return best;
   }

   private static double topOf(Entity e, Player p) {
      double base = e.getY() - p.getY();
      if (e instanceof Display.TextDisplay t) {
         double up = 0.0;
         double scale = 1.0;
         Display.RenderState rs = t.renderState();
         if (rs != null) {
            com.mojang.math.Transformation tr = rs.transformation().get(1.0F);
            org.joml.Matrix4fc m = tr.getMatrix();
            up = m.getTranslation(new org.joml.Vector3f()).y();
            scale = Math.abs(m.getScale(new org.joml.Vector3f()).y());
         }

         String text = t.getText().getString();
         int lines = 1;
         for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
               lines++;
            }
         }

         return Math.max(0.0, base + up + lines * LINE * scale);
      }

      // an armor stand's name sits a little above its box
      return Math.max(0.0, base + e.getBbHeight() + 0.3);
   }
}
