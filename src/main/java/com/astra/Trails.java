package com.astra;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Trails: a smooth, glowing ribbon behind other players (mostly the one you fight), optionally behind you.
 * Every tick each target's torso position goes into a ring buffer; every frame the ribbon is built through
 * those points with Catmull-Rom smoothing, facing the camera, tapering and fading towards the tail, drawn
 * additively with depth test on and depth write off. All buffers are reused: nothing is allocated per frame.
 */
public final class Trails {
   public static final String[] COLOUR_MODES = {"Static", "Gradient", "Rainbow", "Pulse", "Health-based", "Team / armour"};
   public static final String[] PRESETS = {"White", "Purple", "Red", "Cyan", "Fire", "Ocean", "Sunset", "Rainbow"};
   // colour mode, start, end, start alpha %, end alpha %
   private static final int[][] PRESET_DATA = {
      {0, 0xFFFFFF, 0xFFFFFF, 100, 0},
      {1, 0xB48CFF, 0x5A2BE0, 100, 0},
      {1, 0xFF3B3B, 0x8A0010, 100, 0},
      {1, 0x7DF9FF, 0x1E7BFF, 100, 0},
      {1, 0xFFE45C, 0xFF3A00, 100, 0},
      {1, 0x38E8FF, 0x1030C8, 100, 0},
      {1, 0xFFB347, 0xC040FF, 100, 0},
      {2, 0xFFFFFF, 0xFFFFFF, 100, 0}
   };

   public static boolean on = false;
   /** A trail behind you / behind other players; with target only, just the last player you hit. */
   /** The page tab the Trails menu shows (0 Trail, 1 Kill, 2 Mace, 3 More). */
   public static int panelTab;
   public static boolean selfTrail = false;
   public static boolean playerTrail = true;
   public static boolean targetOnly = false;
   /** The palette colour picked on the Trail tab (index into FX_COLOURS). */
   public static int palette = 0;
   public static int length = 60;
   public static double width = 0.3;
   public static boolean taper = true;
   public static double fade = 1.0;
   public static double glow = 1.0;
   public static double yOffset = 0.0;
   public static int maxDistance = 48;
   /** Blocks per second below which nothing shows (0 = always). */
   public static double minSpeed = 1.0;
   public static int maxTrails = 12;
   public static int colourMode = 1;
   public static int colour1 = 0xB48CFF;
   public static int colour2 = 0x5A2BE0;
   public static int alpha1 = 100;
   public static int alpha2 = 0;
   public static double rainbowSpeed = 1.0;
   public static double rainbowSat = 0.8;
   public static double rainbowBright = 1.0;
   public static double pulseSpeed = 1.0;
   public static int preset = 1;
   public static final String[] STRANDS = {"Ribbon", "Twin strands", "Triple strands"};
   public static int strands = 0;
   public static double opacity = 1.0;
   /** How long the kill and mace effects last (1 = normal). */
   public static double fxLength = 1.0;
   public static final String[] FX_COLOURS = {"Violet", "Pink", "Cyan", "Mint", "Red", "White"};
   private static final int[] FX_RGB = {0x9966EE, 0xFF5CC8, 0x4FD8FF, 0x5CFF9D, 0xFF4D5E, 0xF2F0FF};

   public static int paletteRgb(int i) {
      return FX_RGB[Math.floorMod(i, FX_RGB.length)];
   }

   /** The ribbon in a palette colour, fading to a darker shade of it. */
   public static void applyPalette(int i) {
      palette = Math.floorMod(i, FX_RGB.length);
      int c = FX_RGB[palette];
      colourMode = 1;
      colour1 = c;
      colour2 = ((c >> 16 & 255) * 5 / 10) << 16 | ((c >> 8 & 255) * 5 / 10) << 8 | (c & 255) * 5 / 10;
      alpha1 = 100;
      alpha2 = 0;
      preset = -1;
   }

   /** Everything back to how it was when the module first came. */
   public static void resetTrail() {
      on = true;
      selfTrail = false;
      playerTrail = true;
      targetOnly = false;
      length = 60;
      opacity = 1.0;
      strands = 0;
      applyPalette(0);
   }

   /** Colours the kill effect and the mace smash in one of the palette colours. */
   public static void applyFxColour(int i) {
      if (i >= 0 && i < FX_RGB.length) {
         Effects.killColor = FX_RGB[i];
         Effects.maceColor = FX_RGB[i];
      }
   }

   private static final int MAXP = 320;
   private static final int SUB = 4;
   private static final int MAXS = MAXP * SUB + 8;

   private static final class Trail {
      final float[] x = new float[MAXP];
      final float[] y = new float[MAXP];
      final float[] z = new float[MAXP];
      int head = -1;
      int count;
      Entity ref;
      int id;
      int seen;
      float speed;
      float vis;
      float lenMul = 1.0F;
      float health = 1.0F;
      int teamRgb = 0xFFFFFF;
      double cx, cy, cz;
      float radius;
      double dist;
   }

   private static final Int2ObjectOpenHashMap<Trail> BY_ID = new Int2ObjectOpenHashMap<>();
   private static final ArrayList<Trail> LIST = new ArrayList<>();
   private static final Trail[] SEL = new Trail[64];
   private static int selCount;
   private static int tickNo;
   private static int targetId = -1;

   // Scratch buffers, reused every frame.
   private static final float[] CX = new float[MAXP + 2];
   private static final float[] CY = new float[MAXP + 2];
   private static final float[] CZ = new float[MAXP + 2];
   private static final float[] SX = new float[MAXS];
   private static final float[] SY = new float[MAXS];
   private static final float[] SZ = new float[MAXS];
   private static final float[] NX = new float[MAXS];
   private static final float[] NY = new float[MAXS];
   private static final float[] NZ = new float[MAXS];
   private static final float[] CR = new float[MAXS];
   private static final float[] CG = new float[MAXS];
   private static final float[] CB = new float[MAXS];
   private static final float[] CA = new float[MAXS];
   private static final float[] HW = new float[MAXS];
   private static final float[] FADE_LUT = new float[129];
   private static double lastFade = -1.0;
   private static float outR, outG, outB;
   private static final Vector3f FWD = new Vector3f();

   private static RenderType type;

   private Trails() {
   }

   public static void tryKill() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null) {
         Vec3 look = mc.player.getLookAngle();
         Vec3 at = mc.player.position().add(look.x * 3.5, 0.0, look.z * 3.5);
         KillEffects.play(mc.level, Effects.killEffect == Effects.KillEffect.OFF ? Effects.KillEffect.POPUP : Effects.killEffect, at, 1.8, mc.player.getYRot());
      }
   }

   public static void tryMace() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         Vec3 look = mc.player.getLookAngle();
         boolean was = Effects.maceRing;
         Effects.maceRing = true;
         CombatTracker.maceSmash(mc.player.getX() + look.x * 3.5, mc.player.getY(), mc.player.getZ() + look.z * 3.5, false);
         Effects.maceRing = was;
      }
   }

   // --- settings ----------------------------------------------------------------------------------

   public static void applyPreset(int i) {
      if (i < 0 || i >= PRESET_DATA.length) {
         return;
      }

      preset = i;
      int[] d = PRESET_DATA[i];
      colourMode = d[0];
      colour1 = d[1];
      colour2 = d[2];
      alpha1 = d[3];
      alpha2 = d[4];
   }

   public static void apply(JsonObject o) {
      on = o.has("trails") ? o.get("trails").getAsBoolean() : on;
      if (o.has("trails_mode") && !o.has("trails_self")) {
         // Older versions: 0 everyone, 1 target only, 2 self only, 3 everyone except self.
         int m = o.get("trails_mode").getAsInt();
         selfTrail = m == 0 || m == 2;
         playerTrail = m != 2;
         targetOnly = m == 1;
      }

      selfTrail = o.has("trails_self") ? o.get("trails_self").getAsBoolean() : selfTrail;
      playerTrail = o.has("trails_players") ? o.get("trails_players").getAsBoolean() : playerTrail;
      targetOnly = o.has("trails_target_only") ? o.get("trails_target_only").getAsBoolean() : targetOnly;
      palette = clamp(o, "trails_palette", palette, 0, 5);
      length = clamp(o, "trails_length", length, 10, 200);
      width = dbl(o, "trails_width", width, 0.05, 1.0);
      taper = o.has("trails_taper") ? o.get("trails_taper").getAsBoolean() : taper;
      fade = dbl(o, "trails_fade", fade, 0.2, 3.0);
      glow = dbl(o, "trails_glow", glow, 0.0, 2.0);
      yOffset = dbl(o, "trails_y_offset", yOffset, -1.0, 1.0);
      maxDistance = clamp(o, "trails_max_distance", maxDistance, 8, 128);
      minSpeed = dbl(o, "trails_min_speed", minSpeed, 0.0, 10.0);
      maxTrails = clamp(o, "trails_max", maxTrails, 1, 50);
      colourMode = clamp(o, "trails_colour_mode", colourMode, 0, 5);
      colour1 = o.has("trails_colour_1") ? o.get("trails_colour_1").getAsInt() & 0xFFFFFF : colour1;
      colour2 = o.has("trails_colour_2") ? o.get("trails_colour_2").getAsInt() & 0xFFFFFF : colour2;
      alpha1 = clamp(o, "trails_alpha_1", alpha1, 0, 100);
      alpha2 = clamp(o, "trails_alpha_2", alpha2, 0, 100);
      rainbowSpeed = dbl(o, "trails_rainbow_speed", rainbowSpeed, 0.1, 5.0);
      rainbowSat = dbl(o, "trails_rainbow_sat", rainbowSat, 0.0, 1.0);
      rainbowBright = dbl(o, "trails_rainbow_bright", rainbowBright, 0.2, 1.0);
      pulseSpeed = dbl(o, "trails_pulse_speed", pulseSpeed, 0.1, 5.0);
      preset = clamp(o, "trails_preset", preset, -1, PRESETS.length - 1);
      strands = clamp(o, "trails_strands", strands, 0, 2);
      opacity = dbl(o, "trails_opacity", opacity, 0.1, 1.0);
      fxLength = dbl(o, "trails_fx_length", fxLength, 0.5, 2.0);
   }

   public static void write(JsonObject o) {
      o.addProperty("trails", on);
      o.addProperty("trails_self", selfTrail);
      o.addProperty("trails_players", playerTrail);
      o.addProperty("trails_target_only", targetOnly);
      o.addProperty("trails_palette", palette);
      o.addProperty("trails_length", length);
      o.addProperty("trails_width", width);
      o.addProperty("trails_taper", taper);
      o.addProperty("trails_fade", fade);
      o.addProperty("trails_glow", glow);
      o.addProperty("trails_y_offset", yOffset);
      o.addProperty("trails_max_distance", maxDistance);
      o.addProperty("trails_min_speed", minSpeed);
      o.addProperty("trails_max", maxTrails);
      o.addProperty("trails_colour_mode", colourMode);
      o.addProperty("trails_colour_1", colour1);
      o.addProperty("trails_colour_2", colour2);
      o.addProperty("trails_alpha_1", alpha1);
      o.addProperty("trails_alpha_2", alpha2);
      o.addProperty("trails_rainbow_speed", rainbowSpeed);
      o.addProperty("trails_rainbow_sat", rainbowSat);
      o.addProperty("trails_rainbow_bright", rainbowBright);
      o.addProperty("trails_pulse_speed", pulseSpeed);
      o.addProperty("trails_preset", preset);
      o.addProperty("trails_strands", strands);
      o.addProperty("trails_opacity", opacity);
      o.addProperty("trails_fx_length", fxLength);
   }

   private static int clamp(JsonObject o, String k, int def, int lo, int hi) {
      return o.has(k) ? Math.max(lo, Math.min(hi, o.get(k).getAsInt())) : def;
   }

   private static double dbl(JsonObject o, String k, double def, double lo, double hi) {
      return o.has(k) ? Math.max(lo, Math.min(hi, o.get(k).getAsDouble())) : def;
   }

   // --- tracking (every client tick) --------------------------------------------------------------

   /** The last entity you attacked (for "Target only"). */
   public static void onAttack(Entity e) {
      if (e instanceof LivingEntity) {
         targetId = e.getId();
      }
   }

   public static void tick(Minecraft mc) {
      if (!on || mc.level == null || mc.player == null) {
         if (!LIST.isEmpty()) {
            LIST.clear();
            BY_ID.clear();
         }

         return;
      }

      tickNo++;
      double maxSq = (double)maxDistance * maxDistance;
      if (selfTrail && mc.player.isAlive() && !mc.player.isSpectator()) {
         track(mc.player, mc);
      }

      if (playerTrail) {
         if (targetOnly) {
            Entity t = targetId >= 0 ? mc.level.getEntity(targetId) : null;
            if (t instanceof LivingEntity le && le.isAlive() && t != mc.player && t.distanceToSqr(mc.player) <= maxSq) {
               track(le, mc);
            }
         } else {
            for (Player p : mc.level.players()) {
               if (p == mc.player || !p.isAlive() || p.isSpectator() || p.distanceToSqr(mc.player) > maxSq) {
                  continue;
               }

               track(p, mc);
            }
         }
      }

      for (int i = LIST.size() - 1; i >= 0; i--) {
         Trail t = LIST.get(i);
         if (t.seen != tickNo) {
            LIST.remove(i);
            BY_ID.remove(t.id);
         }
      }
   }

   private static void track(LivingEntity e, Minecraft mc) {
      Trail t = BY_ID.get(e.getId());
      if (t == null) {
         t = new Trail();
         t.id = e.getId();
         BY_ID.put(t.id, t);
         LIST.add(t);
      }

      t.ref = e;
      t.seen = tickNo;
      float px = (float)e.getX();
      float py = (float)(e.getY() + e.getBbHeight() * 0.55);
      float pz = (float)e.getZ();
      double dx = e.getX() - e.xo;
      double dy = e.getY() - e.yo;
      double dz = e.getZ() - e.zo;
      float inst = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (inst > 8.0F) {
         t.count = 0;
         t.head = -1;
         inst = 0.0F;
      }

      t.speed = t.speed * 0.6F + inst * 0.4F;
      boolean moving = t.speed * 20.0F >= minSpeed && inst > 0.001F;
      t.vis += ((moving ? 1.0F : 0.0F) - t.vis) * 0.25F;
      if (moving) {
         t.head = (t.head + 1) % MAXP;
         t.x[t.head] = px;
         t.y[t.head] = py;
         t.z[t.head] = pz;
         t.count = Math.min(MAXP, t.count + 1);
      } else {
         t.count = Math.max(0, t.count - 2);
      }

      // Faster = longer.
      float target = 0.6F + Math.min(1.0F, t.speed / 0.6F) * 0.9F;
      t.lenMul += (target - t.lenMul) * 0.15F;
      int allowed = Math.min(MAXP, (int)(length * t.lenMul) + 1);
      if (t.count > allowed) {
         t.count = allowed;
      }

      t.health = Mth.clamp(e.getHealth() / Math.max(1.0F, e.getMaxHealth()), 0.0F, 1.0F);
      if (tickNo % 10 == 0 || t.teamRgb == 0xFFFFFF && tickNo % 4 == 0) {
         t.teamRgb = teamColour(e);
      }

      // Bounding sphere for culling.
      if (t.count >= 2) {
         float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
         for (int i = 0; i < t.count; i++) {
            int k = (t.head - i + MAXP) % MAXP;
            minX = Math.min(minX, t.x[k]);
            maxX = Math.max(maxX, t.x[k]);
            minY = Math.min(minY, t.y[k]);
            maxY = Math.max(maxY, t.y[k]);
            minZ = Math.min(minZ, t.z[k]);
            maxZ = Math.max(maxZ, t.z[k]);
         }

         t.cx = (minX + maxX) * 0.5;
         t.cy = (minY + maxY) * 0.5;
         t.cz = (minZ + maxZ) * 0.5;
         float hx = (maxX - minX) * 0.5F, hy = (maxY - minY) * 0.5F, hz = (maxZ - minZ) * 0.5F;
         t.radius = (float)Math.sqrt(hx * hx + hy * hy + hz * hz) + 2.0F;
      }
   }

   private static int teamColour(LivingEntity e) {
      if (e instanceof Player p) {
         var team = p.getTeam();
         if (team != null && com.astra.compat.Fmt.teamColor(team) != null) {
            return com.astra.compat.Fmt.teamColor(team);
         }

         ItemStack chest = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
         if (chest.isEmpty()) {
            chest = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
         }

         if (!chest.isEmpty()) {
            String n = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(chest.getItem()).getPath();
            if (n.contains("netherite")) {
               return 0x6B5F6B;
            } else if (n.contains("diamond")) {
               return 0x2EE6D6;
            } else if (n.contains("golden")) {
               return 0xFFD23C;
            } else if (n.contains("iron")) {
               return 0xE6E6E6;
            } else if (n.contains("chainmail")) {
               return 0x9AA2AD;
            } else if (n.contains("copper")) {
               return 0xE0793B;
            } else if (n.contains("turtle")) {
               return 0x3DDB6B;
            } else if (n.contains("leather")) {
               return 0xB06A3B;
            }
         }
      }

      return 0xFFFFFF;
   }

   // --- rendering ---------------------------------------------------------------------------------

   private static RenderType type() {
      if (type == null) {
         RenderPipeline pipe = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation("pipeline/astra_trail")
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withCull(false)
            .withBlend(com.mojang.blaze3d.pipeline.BlendFunction.ADDITIVE)
            .withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .build();
         type = RenderType.create("astra_trail", RenderSetup.builder(pipe).bufferSize(262144).createRenderSetup());
      }

      return type;
   }

   /** Called every frame in the world render. */
   public static void render(WorldRenderContext ctx) {
      if (!on || LIST.isEmpty()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      Vec3 cam = ctx.worldState().cameraRenderState.pos;
      ctx.worldState().cameraRenderState.orientation.transform(0.0F, 0.0F, -1.0F, FWD);
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      select(cam);
      if (selCount == 0) {
         return;
      }

      final float partial = pt;
      final double camX = cam.x, camY = cam.y, camZ = cam.z;
      ctx.commandQueue().submitCustomGeometry(ctx.matrices(), type(), (e, vc) -> {
         for (int i = 0; i < selCount; i++) {
            drawTrail(e, vc, SEL[i], partial, camX, camY, camZ);
         }
      });
   }

   /** Picks the closest visible trails (at most maxTrails), nearest first. */
   private static void select(Vec3 cam) {
      selCount = 0;
      int cap = Math.min(maxTrails, SEL.length);
      double maxSq = (double)maxDistance * maxDistance;
      for (int i = 0; i < LIST.size(); i++) {
         Trail t = LIST.get(i);
         if (t.ref == null || t.ref.isRemoved() || t.count < 2 || t.vis < 0.02F) {
            continue;
         }

         double dx = t.cx - cam.x, dy = t.cy - cam.y, dz = t.cz - cam.z;
         double d2 = dx * dx + dy * dy + dz * dz;
         if (d2 > maxSq + t.radius * t.radius) {
            continue;
         }

         // Completely behind the camera: culled.
         if (dx * FWD.x + dy * FWD.y + dz * FWD.z < -t.radius) {
            continue;
         }

         t.dist = d2;
         int pos = selCount;
         if (selCount == cap) {
            if (d2 >= SEL[cap - 1].dist) {
               continue;
            }

            pos = cap - 1;
         } else {
            selCount++;
         }

         while (pos > 0 && SEL[pos - 1].dist > d2) {
            SEL[pos] = SEL[pos - 1];
            pos--;
         }

         SEL[pos] = t;
      }
   }

   private static void drawTrail(PoseStack.Pose pose, VertexConsumer vc, Trail t, float pt, double camX, double camY, double camZ) {
      int n = Math.min(t.count, Math.min(MAXP, (int)(length * t.lenMul) + 1));
      if (n < 2) {
         return;
      }

      Entity e = t.ref;
      double yo = yOffset;
      // Control points: the interpolated head, then the stored ones (the newest stored one is the head's own tick position).
      CX[0] = (float)(Mth.lerp(pt, e.xo, e.getX()) - camX);
      CY[0] = (float)(Mth.lerp(pt, e.yo, e.getY()) + e.getBbHeight() * 0.55 + yo - camY);
      CZ[0] = (float)(Mth.lerp(pt, e.zo, e.getZ()) - camZ);
      int nc = 1;
      for (int i = 1; i < n; i++) {
         int k = (t.head - i + MAXP) % MAXP;
         CX[nc] = (float)(t.x[k] - camX);
         CY[nc] = (float)(t.y[k] + yo - camY);
         CZ[nc] = (float)(t.z[k] - camZ);
         nc++;
      }

      if (nc < 2) {
         return;
      }

      // Catmull-Rom through the control points, fewer samples further away.
      float dHead = (float)Math.sqrt(CX[0] * CX[0] + CY[0] * CY[0] + CZ[0] * CZ[0]);
      int sub = dHead < 16.0F ? SUB : dHead < 40.0F ? 2 : 1;
      int ns = 0;
      for (int i = 0; i < nc - 1; i++) {
         int i0 = Math.max(i - 1, 0), i3 = Math.min(i + 2, nc - 1);
         for (int s = 0; s < sub; s++) {
            float u = (float)s / sub, u2 = u * u, u3 = u2 * u;
            float b0 = -0.5F * u3 + u2 - 0.5F * u;
            float b1 = 1.5F * u3 - 2.5F * u2 + 1.0F;
            float b2 = -1.5F * u3 + 2.0F * u2 + 0.5F * u;
            float b3 = 0.5F * u3 - 0.5F * u2;
            SX[ns] = b0 * CX[i0] + b1 * CX[i] + b2 * CX[i + 1] + b3 * CX[i3];
            SY[ns] = b0 * CY[i0] + b1 * CY[i] + b2 * CY[i + 1] + b3 * CY[i3];
            SZ[ns] = b0 * CZ[i0] + b1 * CZ[i] + b2 * CZ[i + 1] + b3 * CZ[i3];
            ns++;
         }
      }

      SX[ns] = CX[nc - 1];
      SY[ns] = CY[nc - 1];
      SZ[ns] = CZ[nc - 1];
      ns++;

      if (fade != lastFade) {
         lastFade = fade;
         for (int i = 0; i < FADE_LUT.length; i++) {
            FADE_LUT[i] = (float)Math.pow(1.0 - (double)i / (FADE_LUT.length - 1), fade);
         }
      }

      double time = (System.nanoTime() % 1_000_000_000_000L) / 1.0E9;
      float a1 = alpha1 / 100.0F, a2 = alpha2 / 100.0F;
      float half = (float)width * 0.5F;
      int last = ns - 1;
      float px = 0.0F, py = 1.0F, pz = 0.0F;
      for (int i = 0; i < ns; i++) {
         float u = (float)i / last;
         int a = Math.max(i - 1, 0), b = Math.min(i + 1, last);
         float tx = SX[b] - SX[a], ty = SY[b] - SY[a], tz = SZ[b] - SZ[a];
         // Side = tangent x view direction (the camera sits at the origin).
         float sx = ty * SZ[i] - tz * SY[i];
         float sy = tz * SX[i] - tx * SZ[i];
         float sz = tx * SY[i] - ty * SX[i];
         float sl = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (sl > 1.0E-6F) {
            px = sx / sl;
            py = sy / sl;
            pz = sz / sl;
         }

         NX[i] = px;
         NY[i] = py;
         NZ[i] = pz;
         HW[i] = half * (taper ? 1.0F - u : 1.0F);
         colourAt(t, u, time);
         CR[i] = outR;
         CG[i] = outG;
         CB[i] = outB;
         float near = Mth.clamp((float)Math.sqrt(SX[i] * SX[i] + SY[i] * SY[i] + SZ[i] * SZ[i]) - 0.6F, 0.0F, 1.2F) / 1.2F;
         CA[i] = (float)opacity * (a1 + (a2 - a1) * u) * FADE_LUT[Math.min(128, (int)(u * 128.0F + 0.5F))] * t.vis * near;
      }

      // Soft halo first (wider, fainter), then the bright core.
      if (glow > 0.01) {
         emit(pose, vc, ns, 2.6F, (float)glow * 0.4F, 0.0F);
      }

      if (strands == 0) {
         emit(pose, vc, ns, 1.0F, 1.0F, 0.0F);
      } else if (strands == 1) {
         emit(pose, vc, ns, 0.42F, 1.0F, -0.58F);
         emit(pose, vc, ns, 0.42F, 1.0F, 0.58F);
      } else {
         emit(pose, vc, ns, 0.3F, 1.0F, -0.7F);
         emit(pose, vc, ns, 0.3F, 1.0F, 0.0F);
         emit(pose, vc, ns, 0.3F, 1.0F, 0.7F);
      }
   }

   /** One ribbon pass: lateral = sideways offset in units of the ribbon's half width. */
   private static void emit(PoseStack.Pose pose, VertexConsumer vc, int ns, float widthScale, float alphaScale, float lateral) {
      for (int i = 0; i < ns - 1; i++) {
         int j = i + 1;
         float wi = HW[i] * widthScale, wj = HW[j] * widthScale;
         int ai = alphaByte(CA[i] * alphaScale), aj = alphaByte(CA[j] * alphaScale);
         if (ai == 0 && aj == 0) {
            continue;
         }

         float oi = HW[i] * lateral, oj = HW[j] * lateral;
         float cxi = SX[i] + NX[i] * oi, cyi = SY[i] + NY[i] * oi, czi = SZ[i] + NZ[i] * oi;
         float cxj = SX[j] + NX[j] * oj, cyj = SY[j] + NY[j] * oj, czj = SZ[j] + NZ[j] * oj;
         int ri = byteOf(CR[i]), gi = byteOf(CG[i]), bi = byteOf(CB[i]);
         int rj = byteOf(CR[j]), gj = byteOf(CG[j]), bj = byteOf(CB[j]);
         FastVerts.pos(vc, pose.pose(), cxi - NX[i] * wi, cyi - NY[i] * wi, czi - NZ[i] * wi).setColor(ri, gi, bi, ai);
         FastVerts.pos(vc, pose.pose(), cxi + NX[i] * wi, cyi + NY[i] * wi, czi + NZ[i] * wi).setColor(ri, gi, bi, ai);
         FastVerts.pos(vc, pose.pose(), cxj + NX[j] * wj, cyj + NY[j] * wj, czj + NZ[j] * wj).setColor(rj, gj, bj, aj);
         FastVerts.pos(vc, pose.pose(), cxj - NX[j] * wj, cyj - NY[j] * wj, czj - NZ[j] * wj).setColor(rj, gj, bj, aj);
      }
   }

   private static int alphaByte(float a) {
      return a <= 0.0F ? 0 : a >= 1.0F ? 255 : (int)(a * 255.0F);
   }

   private static int byteOf(float c) {
      return c <= 0.0F ? 0 : c >= 1.0F ? 255 : (int)(c * 255.0F);
   }

   /** Colour at u along the ribbon (0 head, 1 tail) into outR/G/B, 0..1. */
   private static void colourAt(Trail t, float u, double time) {
      switch (colourMode) {
         case 0 -> rgb(colour1);
         case 1 -> mix(colour1, colour2, u);
         case 2 -> {
            float hue = (float)((time * rainbowSpeed * 0.25 + u * 0.8) % 1.0);
            rgb(java.awt.Color.HSBtoRGB(hue, (float)rainbowSat, (float)rainbowBright));
         }
         case 3 -> mix(colour1, colour2, 0.5F + 0.5F * (float)Math.sin(time * pulseSpeed * 2.5));
         case 4 -> {
            // green (full health) -> yellow -> red (empty)
            float h = t.health;
            outR = Mth.clamp(2.0F * (1.0F - h), 0.0F, 1.0F);
            outG = Mth.clamp(2.0F * h, 0.0F, 1.0F) * 0.9F + 0.1F;
            outB = 0.15F;
         }
         default -> rgb(t.teamRgb);
      }
   }

   private static void rgb(int c) {
      outR = (c >> 16 & 255) / 255.0F;
      outG = (c >> 8 & 255) / 255.0F;
      outB = (c & 255) / 255.0F;
   }

   private static void mix(int c1, int c2, float f) {
      float r1 = (c1 >> 16 & 255) / 255.0F, g1 = (c1 >> 8 & 255) / 255.0F, b1 = (c1 & 255) / 255.0F;
      float r2 = (c2 >> 16 & 255) / 255.0F, g2 = (c2 >> 8 & 255) / 255.0F, b2 = (c2 & 255) / 255.0F;
      outR = r1 + (r2 - r1) * f;
      outG = g1 + (g2 - g1) * f;
      outB = b1 + (b2 - b1) * f;
   }
}
