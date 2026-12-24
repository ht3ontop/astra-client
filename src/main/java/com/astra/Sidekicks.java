package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Sidekicks (like in Fortnite): a Minecraft animal that follows you, with its real model and
 * animations. It runs to catch up and slows down smoothly, hops up steps, sits down when you stand
 * still, looks at you, gets hearts when you crouch next to it, and can carry a name everyone with
 * Astra sees. The animal only exists on the clients; the server never knows about it.
 */
public final class Sidekicks {
   public static final String[] KINDS = {"", "fox", "cat", "wolf", "axolotl", "frog", "allay", "bee", "chicken", "rabbit", "parrot", "armadillo", "ocelot", "pig",
      "copper_golem", "ghastling", "panda", "sniffer", "polar_bear", "turtle", "goat", "slime", "strider", "mooshroom", "sheep",
      // Astra's own (GeckoLib models, com.astra.geo)
      "anime_cat", "shiba", "bunny", "slime_blob", "mini_dragon"};
   private static final Map<UUID, Buddy> BUDDIES = new HashMap<>();
   private static int nextId;

   private Sidekicks() {
   }

   private static final class Buddy {
      final String kind;
      final Mob mob;
      Vec3 pos;
      /** Horizontal speed per tick (smooth start / stop). */
      double vx;
      double vz;
      /** Hop up a step: height above the ground and its speed. */
      double hop;
      double hopV;
      /** Flyers: vertical speed of the hover spring. */
      double vy;
      boolean playerWasOnGround = true;
      double playerLastVy;
      int idle;
      String name = "";

      Buddy(String kind, Mob mob, Vec3 pos) {
         this.kind = kind;
         this.mob = mob;
         this.pos = pos;
      }
   }

   public static void register() {
      com.astra.SafeTick.afterEntities(Sidekicks::render);
   }

   /** "polar_bear" -> "Polar Bear", "" -> "None". */
   public static String label(String kind) {
      if (kind.isEmpty()) {
         return "None";
      }

      StringBuilder sb = new StringBuilder();
      for (String w : kind.split("_")) {
         sb.append(sb.length() == 0 ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
      }

      return sb.toString();
   }

   private static EntityType<? extends Mob> type(String kind) {
      return switch (kind) {
         case "fox" -> EntityType.FOX;
         case "cat" -> EntityType.CAT;
         case "wolf" -> EntityType.WOLF;
         case "axolotl" -> EntityType.AXOLOTL;
         case "frog" -> EntityType.FROG;
         case "allay" -> EntityType.ALLAY;
         case "bee" -> EntityType.BEE;
         case "chicken" -> EntityType.CHICKEN;
         case "rabbit" -> EntityType.RABBIT;
         case "parrot" -> EntityType.PARROT;
         case "armadillo" -> EntityType.ARMADILLO;
         case "ocelot" -> EntityType.OCELOT;
         case "pig" -> EntityType.PIG;
         case "copper_golem" -> EntityType.COPPER_GOLEM;
         case "ghastling" -> EntityType.HAPPY_GHAST;
         case "panda" -> EntityType.PANDA;
         case "sniffer" -> EntityType.SNIFFER;
         case "polar_bear" -> EntityType.POLAR_BEAR;
         case "turtle" -> EntityType.TURTLE;
         case "goat" -> EntityType.GOAT;
         case "slime" -> EntityType.SLIME;
         case "strider" -> EntityType.STRIDER;
         case "mooshroom" -> EntityType.MOOSHROOM;
         case "sheep" -> EntityType.SHEEP;
         default -> com.astra.geo.GeoPets.SIDEKICKS.get(kind);
      };
   }

   /** Big animals come as their baby so they fit next to you. */
   private static boolean baby(String kind) {
      return switch (kind) {
         case "ghastling", "panda", "sniffer", "polar_bear", "turtle", "goat", "strider", "mooshroom", "sheep" -> true;
         default -> false;
      };
   }

   /** Flying sidekicks hover at shoulder height instead of walking. */
   private static boolean flies(String kind) {
      return kind.equals("allay") || kind.equals("bee") || kind.equals("parrot") || kind.equals("ghastling") || kind.equals("mini_dragon");
   }

   private static Mob create(String kind, Minecraft mc) {
      EntityType<? extends Mob> type = type(kind);
      Mob mob = type == null ? null : type.create(mc.level, net.minecraft.world.entity.EntitySpawnReason.LOAD);
      if (mob == null) {
         return null;
      }

      // Own ids far away from the server's.
      mob.setId(-700000 - nextId++ % 100000);
      mob.setNoAi(true);
      mob.setSilent(true);
      if (baby(kind) && mob instanceof AgeableMob a) {
         a.setBaby(true);
      }

      if (mob instanceof net.minecraft.world.entity.monster.Slime s) {
         s.setSize(1, false);
      }

      return mob;
   }

   /** Every client tick: each sidekick follows its player smoothly to a spot beside and a little behind them. */
   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         BUDDIES.clear();
         return;
      }

      java.util.Set<UUID> seen = new java.util.HashSet<>();
      for (Player p : mc.level.players()) {
         String kind = Extras.sidekickOf(p.getUUID());
         if (type(kind) == null || p.isSpectator() || mc.player != null && p.distanceToSqr(mc.player) > 64 * 64) {
            continue;
         }

         seen.add(p.getUUID());
         Buddy b = BUDDIES.get(p.getUUID());
         if (b == null || !b.kind.equals(kind) || b.mob.level() != mc.level) {
            Mob mob = create(kind, mc);
            if (mob == null) {
               continue;
            }

            b = new Buddy(kind, mob, spot(p, kind));
            mob.setPos(b.pos);
            mob.setOldPosAndRot();
            BUDDIES.put(p.getUUID(), b);
            poof(mc, b.pos);
         }

         name(b, Extras.sidekickNameOf(p.getUUID()));
         step(mc, p, b);
      }

      BUDDIES.keySet().retainAll(seen);
      petting(mc);
   }

   private static boolean useWasDown;

   /** Sneak + right click (empty hand) on a sidekick pets it: it squishes, a pat sound and hearts. */
   private static void petting(Minecraft mc) {
      boolean use = mc.options.keyUse.isDown();
      boolean pressed = use && !useWasDown;
      useWasDown = use;
      if (!pressed || mc.player == null || mc.screen != null || !mc.player.isShiftKeyDown() || !mc.player.getMainHandItem().isEmpty()) {
         return;
      }

      Vec3 eye = mc.player.getEyePosition();
      Vec3 end = eye.add(mc.player.getViewVector(1.0F).scale(4.0));
      Buddy best = null;
      double bestD = Double.MAX_VALUE;
      for (Buddy b : BUDDIES.values()) {
         var hit = b.mob.getBoundingBox().inflate(0.25).clip(eye, end);
         if (hit.isPresent() && hit.get().distanceToSqr(eye) < bestD) {
            bestD = hit.get().distanceToSqr(eye);
            best = b;
         }
      }

      if (best != null) {
         pat(mc, best);
      }
   }

   private static void pat(Minecraft mc, Buddy b) {
      if (b.mob instanceof com.astra.geo.GeoSidekick g) {
         g.pat();
      }

      b.idle = 0;
      mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
      float pitch = 0.9F + mc.level.random.nextFloat() * 0.3F;
      mc.level.playLocalSound(b.mob.getX(), b.mob.getY(), b.mob.getZ(), com.astra.geo.GeoPets.PAT_SOUND, net.minecraft.sounds.SoundSource.NEUTRAL, 0.9F, pitch, false);
      for (int i = 0; i < 3; i++) {
         mc.level.addParticle(ParticleTypes.HEART, b.mob.getX() + (mc.level.random.nextDouble() - 0.5) * 0.5, b.mob.getY() + b.mob.getBbHeight() + 0.2,
            b.mob.getZ() + (mc.level.random.nextDouble() - 0.5) * 0.5, 0.0, 0.05, 0.0);
      }

      patsForTest++;
   }

   private static int patsForTest;

   /** For the game test: pet a player's sidekick as if they crouched and right-clicked it. */
   public static boolean patForTest(UUID who) {
      Buddy b = BUDDIES.get(who);
      if (b == null) {
         return false;
      }

      pat(Minecraft.getInstance(), b);
      return true;
   }

   public static int patsForTest() {
      return patsForTest;
   }

   /** The name over the sidekick (everyone with Astra sees it). */
   private static void name(Buddy b, String name) {
      if (name.equals(b.name)) {
         return;
      }

      b.name = name;
      if (name.isEmpty()) {
         b.mob.setCustomName(null);
         b.mob.setCustomNameVisible(false);
      } else {
         b.mob.setCustomName(Component.literal(name).setStyle(Style.EMPTY.withColor(MenuTheme.accent() & 0xFFFFFF)));
         b.mob.setCustomNameVisible(true);
      }
   }

   private static void step(Minecraft mc, Player p, Buddy b) {
      Mob mob = b.mob;
      boolean flying = flies(b.kind);
      Vec3 old = b.pos;
      // Last tick's position and turn: Minecraft draws between these and the new ones.
      mob.setOldPosAndRot();
      mob.xOld = old.x;
      mob.yOld = old.y;
      mob.zOld = old.z;
      mob.yBodyRotO = mob.yBodyRot;
      mob.yHeadRotO = mob.yHeadRot;
      mob.xRotO = mob.getXRot();

      Vec3 target = spot(p, b.kind);
      double tx = target.x - old.x;
      double tz = target.z - old.z;
      double far = Math.sqrt(tx * tx + tz * tz);
      if (far > 12.0) {
         // teleported / left behind: appear next to you again
         b.vx = b.vz = 0.0;
         b.pos = target;
         mob.setPos(target);
         poof(mc, target);
         return;
      }

      double fx = old.x - p.getX();
      double fz = old.z - p.getZ();
      double fromPlayer = Math.sqrt(fx * fx + fz * fz);
      boolean content = fromPlayer > 0.8 && fromPlayer < 2.6 && far < 2.4;
      // Steering: accelerate towards the spot (faster the further away), brake smoothly near it.
      double maxSpeed = far > 5.0 ? 0.55 : far > 2.5 ? 0.32 : 0.18;
      double wantX = content ? 0.0 : tx / Math.max(far, 1.0E-4) * Math.min(maxSpeed, far * 0.35);
      double wantZ = content ? 0.0 : tz / Math.max(far, 1.0E-4) * Math.min(maxSpeed, far * 0.35);
      b.vx += (wantX - b.vx) * (content ? 0.35 : 0.22);
      b.vz += (wantZ - b.vz) * (content ? 0.35 : 0.22);
      double nx = old.x + b.vx;
      double nz = old.z + b.vz;
      double ny;
      // The player jumps / lands: walkers hop along, flyers get pushed up and bounce back down.
      boolean jumped = b.playerWasOnGround && !p.onGround() && p.getDeltaMovement().y > 0.2;
      boolean landed = !b.playerWasOnGround && p.onGround() && b.playerLastVy < -0.35;
      b.playerWasOnGround = p.onGround();
      b.playerLastVy = p.getDeltaMovement().y;
      if (flying) {
         // Hovers at shoulder height on a springy cushion: it overshoots when you jump or land, dips
         // when it speeds up and bobs gently the whole time (more when it hangs still).
         if (jumped) {
            b.vy += 0.14;
         }

         if (landed) {
            b.vy -= 0.09;
         }

         double bob = Math.sin(mob.tickCount * 0.12) * (0.1 + 0.05 * (1.0 - Math.min(1.0, Math.sqrt(b.vx * b.vx + b.vz * b.vz) * 6.0)));
         b.vy += (target.y + bob - old.y) * 0.05 - b.vy * 0.16;
         ny = old.y + b.vy;
      } else {
         if (jumped && b.hop <= 0.0) {
            b.hopV = 0.28;
         }

         double ground = ground(p, nx, nz);
         double base = old.y - b.hop;
         if (ground > base + 0.1 && b.hop <= 0.0) {
            // a step up: a little hop instead of sliding up
            b.hopV = 0.32 + Math.min(0.2, (ground - base) * 0.2);
         }

         if (b.hopV != 0.0 || b.hop > 0.0) {
            b.hop += b.hopV;
            b.hopV -= 0.08;
            if (b.hop <= 0.0) {
               b.hop = 0.0;
               b.hopV = 0.0;
            }
         }

         double settled = ground > base ? Math.min(ground, base + 0.5) : Math.max(ground, base - 0.35);
         ny = settled + b.hop;
      }

      Vec3 next = new Vec3(nx, ny, nz);
      mob.setPos(next);
      b.pos = next;
      double moved = Math.sqrt(b.vx * b.vx + b.vz * b.vz);
      // Turns where it walks; standing it looks at you (head) and turns its body slowly.
      double lx = p.getX() - nx;
      double lz = p.getZ() - nz;
      float toPlayer = (float)(Mth.atan2(lz, lx) * (180.0 / Math.PI)) - 90.0F;
      float walkYaw = moved > 0.03 ? (float)(Mth.atan2(b.vz, b.vx) * (180.0 / Math.PI)) - 90.0F : mob.getYRot();
      mob.setYRot(Mth.approachDegrees(mob.getYRot(), moved > 0.03 ? walkYaw : toPlayer, moved > 0.03 ? 18.0F : 4.0F));
      mob.yBodyRot = mob.getYRot();
      // Walking it keeps an eye on you (head turns up to 40 degrees off its heading); standing still it
      // looks at you, with a slow glance to the side now and then.
      float glance = moved > 0.03 ? Mth.clamp(Mth.wrapDegrees(toPlayer - mob.getYRot()), -40.0F, 40.0F) : 0.0F;
      float wander = moved > 0.03 || b.idle < 30 ? 0.0F : 28.0F * (float)Math.sin(mob.tickCount * 0.045) * (float)Math.max(0.0, Math.sin(mob.tickCount * 0.013));
      mob.yHeadRot = Mth.approachDegrees(mob.yHeadRot, moved > 0.03 ? mob.getYRot() + glance : toPlayer + wander, 9.0F);
      double eyeDy = p.getEyeY() - (ny + mob.getEyeHeight());
      float pitch = moved > 0.03 ? (flying ? (float)Math.min(35.0, moved * 90.0) : 0.0F) : (float)(-Mth.atan2(eyeDy, Math.max(0.5, Math.sqrt(lx * lx + lz * lz))) * (180.0 / Math.PI));
      mob.setXRot(Mth.approach(mob.getXRot(), Mth.clamp(pitch, -40.0F, 40.0F), 5.0F));
      mob.setOnGround(!flying && b.hop <= 0.0);
      mob.walkAnimation.update(flying ? 0.0F : (float)Math.min(1.0, moved * 4.5), 0.4F, 1.0F);

      // Idle: after a few seconds of standing it sits down (pets that can), up again when you move.
      b.idle = moved < 0.02 && !flying ? b.idle + 1 : 0;
      boolean sit = b.idle > 80;
      if (mob instanceof com.astra.geo.GeoSidekick g) {
         // Astra's own: the GeckoLib walk / sit / idle animations (the dragon always flaps)
         g.movingNow = moved > 0.02 || g.kind.equals("mini_dragon");
         g.sittingNow = sit;
      }
      if (mob instanceof TamableAnimal t) {
         t.setInSittingPose(sit);
      } else if (mob instanceof net.minecraft.world.entity.animal.fox.Fox f) {
         f.setSitting(sit);
      }

      // Petting: crouch right next to it and it gets hearts.
      if (p.isShiftKeyDown() && fromPlayer < 1.8 && mob.tickCount % 12 == 0 && mc.level != null) {
         mc.level.addParticle(ParticleTypes.HEART, nx, ny + mob.getBbHeight() + 0.3, nz, 0.0, 0.05, 0.0);
      }

      mob.tickCount++;
   }

   private static void poof(Minecraft mc, Vec3 at) {
      if (mc.level == null) {
         return;
      }

      for (int i = 0; i < 8; i++) {
         double a = i / 8.0 * Math.PI * 2.0;
         mc.level.addParticle(ParticleTypes.POOF, at.x + Math.cos(a) * 0.3, at.y + 0.3, at.z + Math.sin(a) * 0.3, Math.cos(a) * 0.03, 0.02, Math.sin(a) * 0.03);
      }
   }

   /**
    * Where a walking sidekick stands at x/z: on the top of the ground below (searched from a bit above
    * the player's feet down a few blocks), so it doesn't jump when you jump.
    */
   private static double ground(Player p, double x, double z) {
      var level = p.level();
      int top = Mth.floor(p.getY() + 1.0);
      for (int y = top; y > top - 6; y--) {
         net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(x, y, z);
         var shape = level.getBlockState(pos).getCollisionShape(level, pos);
         if (!shape.isEmpty()) {
            return pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y);
         }
      }

      return p.getY(); // over a gap: stays level with you
   }

   /** Beside the player's right foot, a little behind; flyers at shoulder height. */
   private static Vec3 spot(Player p, String kind) {
      float yaw = p.yBodyRot * ((float)Math.PI / 180.0F);
      double side = kind.equals("ghastling") ? 1.4 : 1.1;
      double back = 0.5;
      double x = p.getX() - Math.cos(yaw) * side + Math.sin(yaw) * back;
      double z = p.getZ() - Math.sin(yaw) * side - Math.cos(yaw) * back;
      double y = p.getY() + (flies(kind) ? (kind.equals("ghastling") ? 1.6 : 1.3) : 0.0);
      return new Vec3(x, y, z);
   }

   private static void render(WorldRenderContext ctx) {
      if (BUDDIES.isEmpty()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      var camera = ctx.worldState().cameraRenderState;
      Vec3 cam = camera.pos;
      PoseStack ms = ctx.matrices();
      var dispatcher = mc.getEntityRenderDispatcher();
      for (Buddy b : BUDDIES.values()) {
         var state = dispatcher.extractEntity(b.mob, pt);
         state.shadowPieces.clear();
         dispatcher.submit(state, camera, state.x - cam.x, state.y - cam.y, state.z - cam.z, ms, ctx.commandQueue());
      }
   }

   /** For the game test: how far the drawn position is from the real one (it shook when this was big). */
   public static double drawGapForTest() {
      double worst = 0.0;
      for (Buddy b : BUDDIES.values()) {
         var st = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(b.mob, 0.5F);
         worst = Math.max(worst, Math.sqrt(Math.pow(st.x - b.mob.getX(), 2) + Math.pow(st.z - b.mob.getZ(), 2)));
      }

      return worst;
   }

   /** For the game test: how many sidekicks are walking around right now. */
   public static int countForTest() {
      return BUDDIES.size();
   }

   /** For the game test: the name shown over a player's sidekick. */
   public static String nameForTest(UUID who) {
      Buddy b = BUDDIES.get(who);
      return b == null || b.mob.getCustomName() == null ? "" : b.mob.getCustomName().getString();
   }
}
