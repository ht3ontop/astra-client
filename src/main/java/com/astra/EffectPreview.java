package com.astra;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * "▶ Preview" in the Effects tab: closes the menu for a moment and plays the effect on a stand-in
 * player (with your skin) a few blocks in front of you, then the menu comes back. Only you see it.
 * kill: the stand-in gets hit and dies with the chosen kill effect. mace / heavy: it jumps up and
 * smashes the ground with a mace (heavy = from much higher, with the boom).
 */
public final class EffectPreview {
   private static RemotePlayer dummy;
   private static Screen back;
   private static String kind;
   private static int tick;
   private static Vec3 spot;
   /** How often the live window has looped: the sound only plays the first time (it got annoying). */
   private static int loops;
   /** Walls or blocks are between you and the stand-in: the window shows a stage instead of the world. */
   private static boolean blocked;

   /** Starts the sound again on the next loop (the player picked something new). */
   public static void soundAgain() {
      loops = 0;
   }

   public static boolean blocked() {
      return live() && blocked;
   }

   /**
    * Walls in the way: draws a stage with the stand-in (or you) over the live window, so the preview
    * never shows a wall from up close. Returns true when it drew.
    */
   public static boolean drawBlocked(net.minecraft.client.gui.GuiGraphics ctx, net.minecraft.client.gui.Font font, int x0, int y0, int x1, int y1, int mx, int my) {
      if (!blocked()) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      ctx.fillGradient(x0, y0, x1, y1, 0xFF0B0E1A, 0xFF1A1F30);
      int fy = y0 + (y1 - y0) * 4 / 5;
      ctx.fillGradient(x0, fy, x1, y1, 0x40FFFFFF, 0x08FFFFFF);
      net.minecraft.world.entity.LivingEntity who = dummy != null && dummy.isAlive() ? dummy : mc.player;
      if (who != null) {
         int size = Math.max(20, (int)((y1 - y0) * 0.36));
         try {
            net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(ctx, x0, y0 + 4, x1, fy + 6, size, 0.0625F, mx, my, who);
         } catch (RuntimeException e) {
            // drawing the stand-in in the menu failed: the stage stays empty
         }
      }

      String tip = "Stand somewhere open to see effects";
      ctx.drawString(font, font.plainSubstrByWidth(tip, x1 - x0 - 8), x0 + 4, y1 - 24, 0x90FFFFFF, false);
      return true;
   }
   private static net.minecraft.client.multiplayer.ClientLevel world;
   /** Live preview: the menu stays open and shows the stand-in through a window (MenuShell hole). */
   private static String liveKind;

   /** The kind the live window currently plays (for the preview chips). */
   public static String liveKindForUi() {
      return liveKind;
   }

   private static int[] liveRect;
   private static int liveW;
   private static int liveH;
   private static long liveSeen;

   private EffectPreview() {
   }

   /**
    * Called every frame while the menu shows a live preview window (x0..y1 in GUI pixels of a
    * screen sw x sh): keeps a stand-in looping the effect where that window looks into the world.
    */
   public static void live(String what, int x0, int y0, int x1, int y1, int sw, int sh) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || mc.player == null) {
         return;
      }
      liveRect = new int[]{x0, y0, x1, y1};
      liveW = sw;
      liveH = sh;
      liveSeen = System.currentTimeMillis();
      // ▶ on "Heavy smash" switches the mace window to the heavy smash.
      if (what.equals("mace") && "heavy".equals(liveKind)) {
         what = "heavy";
      }
      aimCamera(mc);
      if (spot != null) {
         // Something solid between your eyes and the stand-in?
         Vec3 eye = mc.player.getEyePosition();
         Vec3 to = spot.add(0.0, 1.0, 0.0);
         var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(eye, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
         blocked = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getLocation().distanceToSqr(eye) < to.distanceToSqr(eye) - 1.0;
      }

      if (!what.equals(liveKind) || dummy == null && back == null) {
         if (!what.equals(liveKind)) {
            loops = 0;
         }

         liveKind = what;
         spawn(mc, what);
         back = null;
      }
   }

   /** A live preview window is on screen (the menu doesn't pause the game then). */
   public static boolean live() {
      return liveKind != null && System.currentTimeMillis() - liveSeen < 500L;
   }

   /** Your pitch before the live window turned the camera (NaN = not turned). */
   private static float savedPitch = Float.NaN;

   /**
    * The live window sits below the middle of the screen, where you'd only see the ground at your
    * feet. While it's open the camera looks up a little so the horizon is in the window.
    */
   private static void aimCamera(Minecraft mc) {
      double tanY = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
      double ny = 1.0 - (liveRect[1] + liveRect[3]) / 2.0 / liveH * 2.0;
      float pitch = (float)Math.toDegrees(Math.atan(ny * tanY)) + 3.0F;
      if (Float.isNaN(savedPitch)) {
         savedPitch = mc.player.getXRot();
      }

      mc.player.setXRot(pitch);
      mc.player.xRotO = pitch;
   }

   private static void restoreCamera() {
      Minecraft mc = Minecraft.getInstance();
      if (!Float.isNaN(savedPitch) && mc.player != null) {
         mc.player.setXRot(savedPitch);
         mc.player.xRotO = savedPitch;
      }

      savedPitch = Float.NaN;
   }

   /**
    * Where the stand-in stands in the live window: on the ground straight ahead, just far enough
    * that all of it (and its jump for the mace) fits between the window's edges.
    */
   private static Vec3 liveSpot(Minecraft mc) {
      boolean kill = "kill".equals(kind) || "render".equals(kind) || "pop".equals(kind);
      // Height that has to fit: the player (+ the kill effect above it) or the mace jump.
      double need = kill ? 3.0 : "heavy".equals(kind) ? 4.2 : 3.4;
      double tanY = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
      // Half the window's height as an angle; the camera looks 3 degrees below its middle.
      double half = Math.atan((liveRect[3] - liveRect[1]) / (double)liveH * tanY) * 0.95;
      double down = Math.toRadians(3.0);
      double eye = mc.player.getEyeHeight();
      double d = Math.max(eye / Math.tan(down + half), (need - eye) / Math.tan(Math.max(0.02, half - down)));
      if ("render".equals(kind)) {
         // Room for the label bar and the switches, so the feet and the head are not covered.
         d *= 1.18;
      }

      d = Math.max(3.5, Math.min(30.0, d));
      Vec3 look = mc.player.getLookAngle();
      double len = Math.max(1.0E-3, Math.hypot(look.x, look.z));
      // The window is not in the middle of the screen: slide the stand-in sideways to where it looks in.
      double nx = (liveRect[0] + liveRect[2]) / 2.0 / liveW * 2.0 - 1.0;
      double lateral = d * nx * tanY * (liveW / (double)liveH);
      double fx = look.x / len;
      double fz = look.z / len;
      return mc.player.position().add(fx * d - fz * lateral, 0.0, fz * d + fx * lateral);
   }

   /** Renders preview: the stand-in wears armour (so the look's shell is seen around it), and turns by itself or by dragging. */
   public static boolean renderArmour = true;
   public static boolean renderSpin = true;

   /** Turns the Renders stand-in by hand (drag in the preview). */
   public static void turn(float degrees) {
      RemotePlayer p = dummy;
      if (p == null) {
         return;
      }

      float yaw = p.getYRot() + degrees;
      p.yRotO = yaw;
      p.yBodyRotO = yaw;
      p.yHeadRotO = yaw;
      p.setYRot(yaw);
      p.setYBodyRot(yaw);
      p.setYHeadRot(yaw);
   }

   private static void dress(RemotePlayer p) {
      boolean on = renderArmour;
      if (p.getItemBySlot(EquipmentSlot.HEAD).isEmpty() != on) {
         return;
      }

      p.setItemSlot(EquipmentSlot.HEAD, on ? new ItemStack(Items.NETHERITE_HELMET) : ItemStack.EMPTY);
      p.setItemSlot(EquipmentSlot.CHEST, on ? new ItemStack(Items.NETHERITE_CHESTPLATE) : ItemStack.EMPTY);
      p.setItemSlot(EquipmentSlot.LEGS, on ? new ItemStack(Items.NETHERITE_LEGGINGS) : ItemStack.EMPTY);
      p.setItemSlot(EquipmentSlot.FEET, on ? new ItemStack(Items.NETHERITE_BOOTS) : ItemStack.EMPTY);
   }

   public static void start(String what) {
      Minecraft mc = Minecraft.getInstance();
      if (live() && mc.level != null) {
         // The live window is open: just play this one in it.
         liveKind = what;
         spawn(mc, what);
         back = null;
         return;
      }

      if (mc.level == null || mc.player == null) {
         Social.toast("Preview", "Join a world to see the preview");
         return;
      }

      spawn(mc, what);
      back = mc.screen;
      mc.setScreen(null);
   }

   private static void spawn(Minecraft mc, String what) {
      stopDummy();
      GameProfile me = mc.player.getGameProfile();
      RemotePlayer p = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), me.name(), me.properties()));
      p.setId(-424242);
      // Ahead of you (level), turned towards you; further away for the mace so the jump stays in view.
      double dist = what.equals("kill") || what.equals("render") || what.equals("pop") ? 4.0 : 6.5;
      Vec3 look = mc.player.getLookAngle();
      double len = Math.max(1.0E-3, Math.hypot(look.x, look.z));
      Vec3 at = mc.player.position().add(look.x / len * dist, 0.0, look.z / len * dist);
      if (liveKind != null && liveRect != null) {
         kind = what;
         at = liveSpot(mc);
      }
      float yaw = mc.player.getYRot() + 180.0F;
      p.snapTo(at.x, at.y, at.z, yaw, 0.0F);
      p.setYHeadRot(yaw);
      p.setYBodyRot(yaw);
      if (!what.equals("kill") && !what.equals("render") && !what.equals("pop")) {
         p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.MACE));
      }

      mc.level.addEntity(p);
      dummy = p;
      world = mc.level;
      spot = at;
      kind = what;
      tick = 0;
   }

   /** Every client tick. */
   public static void tick(Minecraft mc) {
      if (liveKind != null && !live()) {
         liveKind = null;
         stopDummy();
         restoreCamera();
         return;
      }
      RemotePlayer p = dummy;
      if (p == null) {
         return;
      }

      if (mc.level == null || world != mc.level) {
         stop();
         return;
      }

      tick++;
      if (tick < 0) {
         return;
      }
      if (kind.equals("render")) {
         // Render looks: the stand-in just turns slowly so the look shows from all sides.
         dress(p);
         if (!renderSpin) {
            return;
         }

         float yaw = p.getYRot() + 3.0F;
         p.yRotO = p.getYRot();
         p.yBodyRotO = p.yBodyRot;
         p.yHeadRotO = p.yHeadRot;
         p.setYRot(yaw);
         p.setYBodyRot(yaw);
         p.setYHeadRot(yaw);
         return;
      }
      if (kind.equals("pop")) {
         // A totem pop: the ghost stays where it happened, the player steps aside.
         if (tick == 15) {
            p.swing(InteractionHand.MAIN_HAND);
            p.hurtTime = 10;
            if (loops == 0) mc.level.playLocalSound(spot.x, spot.y, spot.z, SoundEvents.TOTEM_USE, net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.0F, false);
            CombatTracker.popChams(p);
         }

         if (tick == 17) {
            double yaw = Math.toRadians(p.getYRot());
            p.setPos(spot.x + Math.cos(yaw) * 1.5, spot.y, spot.z + Math.sin(yaw) * 1.5);
         }

         if (tick >= 15 + (int)(Effects.popChamsLife * Trails.fxLength * 20) + 10) {
            finish(mc);
         }

         return;
      }

      if (kind.equals("kill")) {
         if (tick == 15) {
            // A hit, then down it goes.
            p.swing(InteractionHand.MAIN_HAND);
            p.hurtTime = 10;
            p.setHealth(0.0F);
            if (loops == 0) mc.level.playLocalSound(spot.x, spot.y, spot.z, SoundEvents.PLAYER_HURT, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F, false);
            CombatTracker.killEffect(p);
            if (com.astra.styles.KillEffect.valid(com.astra.styles.StyleFx.killEffect)) {
               com.astra.styles.KillEffect.play(com.astra.styles.StyleFx.killEffect, spot, p.getGameProfile().name(), 1);
            }
         }

         if (tick == 35) {
            p.remove(Entity.RemovalReason.DISCARDED);
         }

         int anim = com.astra.styles.KillEffect.valid(com.astra.styles.StyleFx.killEffect) ? (int)(com.astra.styles.KillEffect.testLength() / 50L) : 0;
         if (tick >= 15 + 20 + Math.max(Math.max(25, anim - 20), (int)(Effects.killEffect.seconds * 20))) {
            finish(mc);
         }
      } else {
         boolean heavy = kind.equals("heavy");
         int up = heavy ? 14 : 10;
         double peak = heavy ? 2.6 : 1.6;
         if (tick <= up * 2) {
            // Up and back down on a parabola, mace raised.
            double f = tick / (double)(up * 2);
            double h = peak * 4.0 * f * (1.0 - f);
            p.setPos(spot.x, spot.y + h, spot.z);
            p.setXRot(tick < up ? -20.0F : 35.0F);
            if (tick == up) {
               p.swing(InteractionHand.MAIN_HAND);
            }
         }

         if (tick == up * 2) {
            if (loops == 0) mc.level.playLocalSound(spot.x, spot.y, spot.z, heavy ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F, false);
            CombatTracker.maceSmash(spot.x, spot.y, spot.z, heavy);
            if (com.astra.styles.MaceEffect.valid(com.astra.styles.StyleFx.maceEffect)) {
               com.astra.styles.MaceEffect.play(com.astra.styles.StyleFx.maceEffect, spot, heavy ? 22.0 : 10.0, 1.8F);
            }
         }

         if (tick >= up * 2 + 45) {
            finish(mc);
         }
      }
   }

   private static void finish(Minecraft mc) {
      if (live()) {
         loops++;
         // Live window: again from the start, a moment later.
         spawn(mc, liveKind);
         tick = -15;
         return;
      }
      Screen s = back;
      stop();
      if (s != null && mc.screen == null) {
         mc.setScreen(s);
      }
   }

   public static void stop() {
      stopDummy();
      back = null;
      liveKind = null;
      restoreCamera();
   }

   private static void stopDummy() {
      if (dummy != null && !dummy.isRemoved()) {
         dummy.remove(Entity.RemovalReason.DISCARDED);
      }

      dummy = null;
   }
}
