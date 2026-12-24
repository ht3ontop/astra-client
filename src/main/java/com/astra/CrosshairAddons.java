package com.astra;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/**
 * Crosshair Addons (port of Walksy's Crosshair Addons, MIT - see licenses/crosshairaddons-MIT.txt;
 * without WalksyLib): small pixel icons around the crosshair - brackets on a chosen entity, a hitmarker
 * when your arrow hits, an elytra mark, a shield mark while your target blocks and an animated one when
 * you break a shield. They grow with GUI Tweaks › Crosshair size.
 */
public final class CrosshairAddons {
   /** One picture: the set pixels of a 15x15 grid. */
   record Grid(int[][] px) {
      static Grid of(int... xy) {
         int[][] p = new int[xy.length / 2][];
         for (int i = 0; i < p.length; i++) {
            p[i] = new int[]{xy[i * 2], xy[i * 2 + 1]};
         }

         return new Grid(p);
      }
   }

   /** A picture (or several, played one after the other) and where it sits under the crosshair. */
   record Icon(Grid[] frames, float dy, int ticksPerFrame) {
      int length() {
         return Math.max(1, this.frames.length * this.ticksPerFrame);
      }
   }

   // The pictures of Crosshair Addons.
   static final Icon INDICATOR = new Icon(new Grid[]{Grid.of(4, 4, 5, 4, 9, 4, 10, 4, 4, 5, 10, 5, 4, 10, 5, 10, 9, 10, 10, 10, 4, 9, 10, 9)}, 0.0F, 6);
   static final Icon ELYTRA = new Icon(new Grid[]{Grid.of(1, 4, 1, 5, 1, 6, 1, 7, 2, 3, 2, 8, 2, 9, 3, 3, 3, 10, 3, 11, 4, 2, 4, 11, 5, 2, 5, 10, 6, 2, 6, 3, 6, 4, 6, 5,
      6, 6, 6, 7, 6, 8, 6, 9, 7, 2, 7, 3, 8, 2, 8, 3, 8, 4, 8, 5, 8, 6, 8, 7, 8, 8, 8, 9, 9, 2, 9, 10, 10, 2, 10, 11, 11, 3, 11, 10, 11, 11, 12, 3, 12, 8, 12, 9,
      13, 4, 13, 5, 13, 6, 13, 7)}, 11.0F, 6);
   static final Icon HITMARKER = new Icon(new Grid[]{Grid.of(3, 3, 11, 3, 4, 4, 10, 4, 5, 5, 9, 5, 5, 9, 9, 9, 4, 10, 10, 10, 3, 11, 11, 11)}, 0.0F, 6);
   static final Icon SHIELD = new Icon(new Grid[]{Grid.of(4, 5, 5, 5, 6, 5, 7, 5, 8, 5, 9, 5, 10, 5, 4, 6, 10, 6, 4, 7, 10, 7, 4, 8, 10, 8, 4, 9, 10, 9,
      4, 10, 10, 10, 5, 11, 9, 11, 6, 12, 7, 12, 8, 12)}, 8.5F, 6);
   static final Icon SHIELD_BREAK = new Icon(new Grid[]{
      Grid.of(4, 5, 5, 5, 6, 5, 7, 5, 8, 5, 9, 5, 10, 5, 4, 6, 10, 6, 4, 7, 10, 7, 4, 8, 10, 8, 4, 9, 10, 9, 4, 10, 10, 10, 5, 11, 9, 11, 6, 12, 7, 12, 8, 12),
      Grid.of(3, 5, 4, 5, 5, 5, 9, 5, 10, 5, 11, 5, 3, 6, 11, 6, 3, 7, 11, 7, 3, 8, 11, 8, 3, 9, 11, 9, 3, 10, 11, 10, 4, 11, 10, 11, 5, 12, 9, 12, 6, 12, 8, 12),
      Grid.of(2, 5, 4, 5, 10, 5, 11, 5, 2, 6, 12, 6, 2, 7, 12, 7, 12, 8, 2, 9, 12, 9, 2, 10, 12, 10, 3, 11, 10, 12),
      Grid.of(1, 5, 3, 5, 11, 5, 1, 7, 13, 7, 1, 9, 13, 9, 13, 10, 2, 11, 10, 12),
      Grid.of(2, 5, 0, 7, 14, 7, 14, 9, 1, 11, 12, 12)}, 8.5F, 2);

   /** Game test: every icon at once (to check they sit on the crosshair). */
   public static boolean showAllForTest;
   /** While you move the Position / Size sliders, all icons show for a moment so you see where they are. */
   public static long previewUntil;
   private static int hitmarkerLeft;
   private static int hitmarkerAge;
   private static int shieldBreakLeft;
   private static int shieldBreakAge;
   private static int hoverAge;
   private static int shieldAge;
   private static int lastAttacked = -1;
   private static long lastAttackTick;

   private CrosshairAddons() {
   }

   public static boolean on() {
      return Effects.xhairAddons && !MiniMods.installed("crosshairaddons");
   }

   private static boolean visible(Minecraft mc) {
      return on() && mc.player != null && mc.level != null && (mc.options.getCameraType().isFirstPerson() || Effects.xhairAddonsThirdPerson);
   }

   // --- events --------------------------------------------------------------------------------------

   /** You hit an entity (melee). */
   public static void onAttack(Entity target) {
      if (!on() || !(target instanceof LivingEntity)) {
         return;
      }

      lastAttacked = target.getId();
      Minecraft mc = Minecraft.getInstance();
      lastAttackTick = mc.level == null ? 0L : mc.level.getGameTime();
      if (target instanceof Player && Effects.xhairHitmarkerOnAttack) {
         hit();
      }
   }

   /** Your arrow hit a player (the server tells "arrow hit player"). */
   public static void onArrowHit() {
      if (on()) {
         hit();
      }
   }

   private static void hit() {
      hitmarkerLeft = Effects.xhairHitmarkerDuration;
      hitmarkerAge = 0;
   }

   /** A shield broke near someone: yours, when it is the one you just hit. */
   public static void onShieldBreak(LivingEntity who) {
      Minecraft mc = Minecraft.getInstance();
      if (on() && mc.level != null && who.getId() == lastAttacked && mc.level.getGameTime() - lastAttackTick < 10L) {
         shieldBreakLeft = Effects.xhairShieldBreakDuration;
         shieldBreakAge = 0;
      }
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (hitmarkerLeft > 0) {
         hitmarkerLeft--;
      }

      if (shieldBreakLeft > 0) {
         shieldBreakLeft--;
      }

      hitmarkerAge++;
      shieldBreakAge++;
      Entity target = mc.crosshairPickEntity;
      hoverAge = target != null ? hoverAge + 1 : 0;
      shieldAge = target instanceof Player p && p.isBlocking() ? shieldAge + 1 : 0;
   }

   // --- which icons -----------------------------------------------------------------------------------

   private static boolean indicator(Minecraft mc) {
      Entity target = mc.crosshairPickEntity;
      if (!Effects.xhairIndicator || target == null) {
         return false;
      }

      if (Effects.xhairIndicatorAll) {
         return true;
      }

      String id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).getPath();
      for (String want : Effects.xhairIndicatorEntities.split(",")) {
         String w = want.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_').replace("minecraft:", "");
         if (!w.isEmpty() && id.contains(w)) {
            return true;
         }
      }

      return false;
   }

   private static boolean showing(Icon icon, int left, int age, boolean stopOnEnd) {
      return stopOnEnd ? age < icon.length() && left > 0 || age < icon.length() && left >= 0 && age == 0 : left > 0;
   }

   // --- drawing ---------------------------------------------------------------------------------------

   /** After the crosshair: every icon that is on, scaled with GUI Tweaks › Crosshair size. */
   public static void render(GuiGraphics ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (!visible(mc) || mc.options.hideGui) {
         return;
      }

      List<Object[]> draw = new ArrayList<>();
      if (indicator(mc)) {
         draw.add(new Object[]{INDICATOR, hoverAge});
      }

      if (Effects.xhairElytra && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
         draw.add(new Object[]{ELYTRA, 0});
      }

      boolean hitStop = Effects.xhairHitmarkerStopOnEnd;
      // Never longer than a second, whatever the duration says.
      if (Effects.xhairHitmarker && hitmarkerAge < 20 && (hitStop ? hitmarkerAge < HITMARKER.length() * 3 && hitmarkerLeft > 0 : hitmarkerLeft > 0)) {
         draw.add(new Object[]{HITMARKER, hitmarkerAge});
      }

      if (Effects.xhairShieldIndicator && shieldAge > 0) {
         draw.add(new Object[]{SHIELD, shieldAge});
      }

      boolean breakStop = Effects.xhairShieldBreakStopOnEnd;
      if (Effects.xhairShieldBreak && (breakStop ? shieldBreakAge < SHIELD_BREAK.length() && shieldBreakLeft > 0 : shieldBreakLeft > 0)) {
         draw.add(new Object[]{SHIELD_BREAK, shieldBreakAge});
      }

      if (showAllForTest || previewUntil > System.currentTimeMillis()) {
         draw.clear();
         draw.add(new Object[]{INDICATOR, 0});
         draw.add(new Object[]{HITMARKER, 0});
         draw.add(new Object[]{SHIELD, 0});
      }

      if (draw.isEmpty()) {
         return;
      }

      // Exactly the crosshair's own place and size (InGameHudMixin): its 15x15 picture starts at
      // ((w - 15) / 2, (h - 15) / 2) and GUI Tweaks › Crosshair size moves and scales it from there.
      int x0 = (ctx.guiWidth() - 15) / 2;
      int y0 = (ctx.guiHeight() - 15) / 2;
      com.astra.compat.Gui.push(ctx);
      int size = AstraConfig.crosshairSize();
      double gui = GuiScales.scaleFor(mc);
      if (size > 0 && gui > 0.0 && size != gui) {
         float s = (float)(size / gui);
         float tx = Math.round(mc.getWindow().getWidth() / 2.0F - 7.5F * size) / (float)gui - s * x0;
         float ty = Math.round(mc.getWindow().getHeight() / 2.0F - 7.5F * size) / (float)gui - s * y0;
         com.astra.compat.Gui.translate(ctx, tx, ty);
         com.astra.compat.Gui.scale(ctx, s, s);
      }

      // your own spot and size for the icons (Crosshair Addons › Position / Size), around the crosshair's middle
      if (Effects.xhairIconX != 0 || Effects.xhairIconY != 0 || Effects.xhairIconScale != 1.0F) {
         float cx = x0 + 7.5F;
         float cy = y0 + 7.5F;
         com.astra.compat.Gui.translate(ctx, cx + Effects.xhairIconX, cy + Effects.xhairIconY);
         com.astra.compat.Gui.scale(ctx, Effects.xhairIconScale, Effects.xhairIconScale);
         com.astra.compat.Gui.translate(ctx, -cx, -cy);
      }

      for (Object[] d : draw) {
         Icon icon = (Icon)d[0];
         int age = (Integer)d[1];
         Grid g = icon.frames()[Math.min(icon.frames().length - 1, age / Math.max(1, icon.ticksPerFrame()))];
         for (int[] p : g.px()) {
            int x = x0 + p[0];
            int y = y0 + p[1] + Math.round(icon.dy());
            if (Effects.xhairBlend) {
               // like the crosshair: readable on light and dark ground
               ctx.fill(x, y + 1, x + 1, y + 2, 0x60000000);
            }

            ctx.fill(x, y, x + 1, y + 1, 0xF0FFFFFF);
         }
      }

      com.astra.compat.Gui.pop(ctx);
   }
}
