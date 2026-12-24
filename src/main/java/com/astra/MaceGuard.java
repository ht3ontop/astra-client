package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Stun Slam Guard (mace PvP): a stun slam is an axe hit that knocks the shield down, then the mace
 * smash straight after while you're still falling. After each try it says how the timing was:
 * perfect (same tick), good, too late, too early (shield still up), too low (no smash) or that the axe
 * hit someone else, with the gap in ticks and milliseconds and from how far away the slam was.
 * The server's shield-break sound confirms that the axe really took the shield down.
 */
public final class MaceGuard {
   /** Vanilla: a mace smashes when you have fallen more than 1.5 blocks (and aren't gliding). */
   private static final double SMASH_FALL = 1.5;
   private static int axeTick = -1000;
   private static long axeMs;
   private static int axeTarget = -1;
   private static boolean axeOnShield;
   /** The entity whose shield the server said broke, and when (ms). */
   private static int brokeId = -1;
   private static long brokeMs;
   private static String message = "";
   private static int colour;
   private static long shownAt;

   private MaceGuard() {
   }

   public static void onAttack(Entity target) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer me = mc.player;
      if (!Effects.maceGuard || me == null || !(target instanceof LivingEntity victim)) {
         return;
      }

      ItemStack held = me.getMainHandItem();
      boolean shield = victim.isBlocking();
      int now = me.tickCount;
      long ms = System.currentTimeMillis();
      if (held.is(net.minecraft.tags.ItemTags.AXES)) {
         axeTick = now;
         axeMs = ms;
         axeTarget = victim.getId();
         axeOnShield = shield;
         return;
      }

      if (!held.is(Items.MACE)) {
         return;
      }

      int d = now - axeTick;
      long gapMs = ms - axeMs;
      boolean recentAxe = d >= 0 && d <= 20;
      // The server's shield-break sound for this target (arrives a moment after the axe hit).
      boolean confirmed = brokeId == victim.getId() && ms - brokeMs < 1500L;
      boolean smash = me.fallDistance > SMASH_FALL && !me.isFallFlying();
      // How far away the slam was: from your eyes to their hitbox, like Minecraft measures reach.
      String reach = String.format(java.util.Locale.ROOT, "  ·  %.2f blocks", reach(me, victim));
      String gap = d == 0 ? "" : String.format(java.util.Locale.ROOT, "  (+%d tick%s, %d ms)", d, d == 1 ? "" : "s", gapMs);
      if (recentAxe && axeTarget != victim.getId()) {
         show("Axe hit someone else — mace " + (shield ? "blocked" : "landed"), 0xFFFF9F2E);
      } else if (recentAxe && (axeOnShield || confirmed)) {
         if (!smash) {
            show("Too low: no smash, fall more than 1.5 blocks" + reach, 0xFFFFE04A);
         } else if (d == 0) {
            show("Perfect stun slam!" + reach, 0xFF55FF7A);
         } else if (d <= 2) {
            show("Good stun slam" + gap + reach, 0xFFB6F25A);
         } else {
            show("Mace too late" + gap + reach, 0xFFFF9F2E);
         }
      } else if (shield) {
         show(recentAxe ? "Axe didn't take the shield down — mace blocked" : "Mace too early: shield still up, axe first", 0xFFFF5555);
      } else if (!smash) {
         show("Too low: fall more than 1.5 blocks before the smash", 0xFFFFE04A);
      }
   }

   /** The server played the shield-break sound at this entity: its shield is down. */
   public static void onShieldBreak(LivingEntity e) {
      brokeId = e.getId();
      brokeMs = System.currentTimeMillis();
   }

   /** Distance from the eyes to the nearest point of the target's hitbox. */
   static double reach(LocalPlayer me, LivingEntity victim) {
      var eye = me.getEyePosition();
      var box = victim.getBoundingBox();
      double x = Math.max(box.minX, Math.min(eye.x, box.maxX));
      double y = Math.max(box.minY, Math.min(eye.y, box.maxY));
      double z = Math.max(box.minZ, Math.min(eye.z, box.maxZ));
      return eye.distanceTo(new net.minecraft.world.phys.Vec3(x, y, z));
   }

   /** For the game test: an axe just took the shield down, now the mace hits this target. */
   public static void slamForTest(Entity target) {
      Minecraft mc = Minecraft.getInstance();
      axeTick = mc.player.tickCount;
      axeMs = System.currentTimeMillis();
      axeTarget = target.getId();
      axeOnShield = true;
      onAttack(target);
   }

   /** For the game test: the last message. */
   public static String lastMessage() {
      return message;
   }

   private static void show(String text, int col) {
      message = text;
      colour = col;
      shownAt = System.currentTimeMillis();
   }

   /** Under the crosshair for a moment after each try. */
   public static void render(GuiGraphics ctx) {
      long age = System.currentTimeMillis() - shownAt;
      if (message.isEmpty() || age > 1800L) {
         return;
      }

      float a = age > 1400L ? (1800L - age) / 400.0F : 1.0F;
      int alpha = Math.max(8, (int)(a * 255)) << 24;
      Minecraft mc = Minecraft.getInstance();
      ctx.drawCenteredString(mc.font, message, ctx.guiWidth() / 2, ctx.guiHeight() / 2 + 22, alpha | colour & 0xFFFFFF);
   }
}
