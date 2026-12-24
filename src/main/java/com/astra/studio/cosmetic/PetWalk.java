package com.astra.studio.cosmetic;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import com.astra.studio.config.ModConfig;
import com.astra.studio.emote.Seat;
import com.astra.studio.online.OnlineCosmetics;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;

public final class PetWalk {
   private static final float[][] SPOTS = new float[][]{{-13.0F, 2.0F}, {13.0F, 2.0F}, {0.0F, 15.0F}};
   private static final float NEAR = 10.0F;
   private static final float ROAM_MIN = 14.0F;
   private static final float ROAM_MAX = 34.0F;
   private static final float FALL_BEHIND = 42.0F;
   private static final Random RANDOM = new Random();
   private static final double CELL = 4.0;
   private static final double CELL_MARGIN = 0.3;
   private static final double PAST = 2.0;
   private static final double BLOCKS_PER_PX = 0.05859375;
   private static final float GRAVITY = 0.08F;
   private boolean big;
   private Player last;
   private boolean valid;
   private boolean playerWasGround = true;
   private int idle;
   private double px;
   private double pz;
   private double pxO;
   private double pzO;
   private double gx;
   private double gz;
   private int cellX;
   private int cellZ;
   private int cellPicks;
   private boolean pickSoon;
   private boolean hold;
   private double trailX;
   private double trailZ;
   private static final double TRAIL = 1.5;
   private boolean aheadEnding;
   private boolean startPick;
   private float wanderPhase;
   private int aheadTicks;
   private int stuck;
   private double bestDist;
   private float look;
   private double petY;
   private double petYO;
   private float vy;
   private boolean onGround = true;
   private float heading;
   private float headingO;
   private float step;
   private float stepO;
   private float amp;
   private float ampO;
   private float sit;
   private float sitO;
   private float ride;
   private float rideO;
   private float air;
   private float airO;
   private float pant;
   private float pantO;
   private float swim;
   private float swimO;
   private boolean hitWater;
   private float slide;
   private float slideO;
   private float alarm;
   private float alarmO;
   private int alarmT;
   private static final int FREE = 0;
   private static final int AHEAD = 1;
   private static final int SNIFF = 2;
   private int mode = 0;
   private float aheadSide = -1.0F;
   private float turnBack;
   private float turnBackO;
   private int sniffId = -1;
   private int sniffAge;
   private int sniffTicks;
   private float sniff;
   private float sniffO;
   private final Set<Integer> SEEN = new HashSet<>();
   private double faceX = Double.NaN;
   private double faceZ;
   private static final int SHAKE_TICKS = 24;
   private boolean wet;
   private static final int PLAY_WAIT = 100;
   private static final int PLAY_TURN = 80;
   private static final int PLAY_RUN = 160;
   private static final int PLAY_END = 230;
   private static final int PLAY_EVERY = 560;
   private int still;
   private double playX;
   private double playZ;
   private double playBase;
   private int dryTicks;
   private int shakeT = -1;
   public static int shakesForTest;
   private double stateY;
   private boolean crouch;
   private boolean gui;
   private float scale = 1.0F;
   private float stepAside;
   private static final float MELT_HOT = 1.5F;
   private static final float MELT_STEP = 5.5555557E-4F;
   private static final float FREEZE_STEP = 0.0016666667F;
   private float melt;
   private final int index;
   private final UUID owner;
   private PetWalk partner;
   private static final PetWalk[] PETS = pairOf(null);
   private static final Map<UUID, PetWalk[]> REMOTE = new HashMap<>();
   public static final Map<UUID, UUID> SEED_ALIAS_FOR_TEST = new HashMap<>();
   public static List<String> PICK_LOG_FOR_TEST;
   private static PetWalk cur = PETS[0];
   private static int remoteIndex = -1;
   private static float remoteWalk;
   private static boolean remoteCrouch;
   private static PetWalk remoteCur;

   private float near() {
      return this.big ? 19.0F : 10.0F;
   }

   private float spotX(int i) {
      return SPOTS[i][0] * (this.big ? 1.8F : 1.0F);
   }

   private float spotZ(int i) {
      return SPOTS[i][1] * (this.big ? 1.8F : 1.0F);
   }

   static boolean isBig(UUID id, int index) {
      PetWalk[] pair = id == null ? PETS : REMOTE.get(id);
      return pair != null && pair[index].big;
   }

   private void tickOne(Minecraft mc, Player p, Cosmetics.Def def) {
      if (p == null) {
         this.last = null;
         this.valid = false;
      } else {
         this.keep();
         if (!mc.isPaused()) {
            if (def != null && def.anchor() == Cosmetics.Anchor.GROUND) {
               this.big = BigPets.is(def.id());
               Level level = p.level();
               float mounted = this.big && this.valid && p == this.last ? Seat.mounted(p, this.index) : 0.0F;
               if (mounted > 0.0F) {
                  this.carry(p, mounted);
               } else {
                  if (this.stepAside > 0.0F) {
                     this.stepAside = Math.max(0.0F, this.stepAside - 0.12F);
                  }

                  float size = Math.max(0.2F, p.getScale());
                  double k = 0.05859375 * size;
                  double dx = p.getX() - p.xo;
                  double dy = p.getY() - p.yo;
                  double dz = p.getZ() - p.zo;
                  if (dx * dx + dy * dy + dz * dz > 9.0) {
                     dz = 0.0;
                     dy = 0.0;
                     dx = 0.0;
                     this.pickSoon = true;
                     this.trailX = p.getX();
                     this.trailZ = p.getZ();
                  }

                  double farAway = (this.px - p.getX()) * (this.px - p.getX()) + (this.pz - p.getZ()) * (this.pz - p.getZ());
                  if (p != this.last || !this.valid || farAway > 2304.0 || this.stuck > 90) {
                     this.last = p;
                     this.valid = true;
                     float[] s0 = modelToWorld(this.spotX(this.index), this.spotZ(this.index), p.yBodyRot);
                     this.px = this.pxO = this.gx = p.getX() + s0[0] * k;
                     this.pz = this.pzO = this.gz = p.getZ() + s0[1] * k;
                     this.cellX = Mth.floor(p.getX() / 4.0);
                     this.cellZ = Mth.floor(p.getZ() / 4.0);
                     this.cellPicks = 0;
                     this.trailX = p.getX();
                     this.trailZ = p.getZ();
                     this.pickSoon = this.hold = this.aheadEnding = false;
                     this.startPick = true;
                     this.wanderPhase = 1.3F + this.index;
                     this.aheadTicks = 0;
                     this.look = 0.0F;
                     double g = this.surface(level, this.px, this.pz, p.getY() + 1.05, p.getY() - 1.6, p.getY() + 2.05);
                     this.petY = this.petYO = Double.isNaN(g) ? p.getY() : g;
                     this.vy = 0.0F;
                     this.onGround = true;
                     this.heading = this.headingO = (float)Math.toRadians(-p.yBodyRot);
                     this.sit = this.sitO = this.ride = this.rideO = this.air = this.airO = this.pant = this.pantO = this.amp = this.ampO = this.swim = this.swimO = 0.0F;
                     this.mode = 0;
                     this.sniffId = -1;
                     this.sniff = this.sniffO = this.turnBack = this.turnBackO = 0.0F;
                     this.wet = false;
                     this.shakeT = -1;
                     this.idle = 0;
                     this.stuck = 0;
                     this.bestDist = 0.0;
                     this.slide = this.slideO = this.alarm = this.alarmO = 0.0F;
                     this.alarmT = 0;
                     dz = 0.0;
                     dy = 0.0;
                     dx = 0.0;
                  }

                  if (PremiumPets.withoutGold(def.id()).equals("pet_snowman")) {
                     this.meltStep(level);
                  }

                  double tlx = p.getX() - this.trailX;
                  double tlz = p.getZ() - this.trailZ;
                  double tl = Math.sqrt(tlx * tlx + tlz * tlz);
                  if (tl > 1.5) {
                     this.trailX = p.getX() - tlx / tl * 1.5;
                     this.trailZ = p.getZ() - tlz / tl * 1.5;
                  }

                  double runX = p.getX() - this.trailX;
                  double runZ = p.getZ() - this.trailZ;
                  boolean newCell = false;
                  double baseX = p.getX();
                  double baseZ = p.getZ();
                  double x0 = this.cellX * 4.0 - 0.3;
                  double x1 = (this.cellX + 1) * 4.0 + 0.3;
                  double z0 = this.cellZ * 4.0 - 0.3;
                  double z1 = (this.cellZ + 1) * 4.0 + 0.3;
                  if (baseX < x0 || baseX > x1 || baseZ < z0 || baseZ > z1) {
                     newCell = true;
                     double sx = baseX - dx;
                     double sz = baseZ - dz;
                     double f = 1.0;
                     if (dx > 1.0E-9 && baseX > x1) {
                        f = Math.min(f, (x1 - sx) / dx);
                     }

                     if (dx < -1.0E-9 && baseX < x0) {
                        f = Math.min(f, (x0 - sx) / dx);
                     }

                     if (dz > 1.0E-9 && baseZ > z1) {
                        f = Math.min(f, (z1 - sz) / dz);
                     }

                     if (dz < -1.0E-9 && baseZ < z0) {
                        f = Math.min(f, (z0 - sz) / dz);
                     }

                     f = Math.max(0.0, Math.min(1.0, f));
                     baseX = sx + dx * f;
                     baseZ = sz + dz * f;
                     this.cellX = Mth.floor(p.getX() / 4.0);
                     this.cellZ = Mth.floor(p.getZ() / 4.0);
                     this.cellPicks = 0;
                  }

                  boolean playerInWater = p.isInWater();
                  double ref = p.onGround()
                     ? p.getY()
                     : (
                        playerInWater
                           ? waterTop(level, p.getX(), p.getY(), p.getZ())
                           : floorBelow(level, p.getX(), p.getZ(), p.getY(), 3.5)
                     );
                  ModConfig cfg = ModConfig.get();
                  boolean remote = this.owner != null;
                  boolean optShoulder = !remote && cfg.petShoulder && !this.big;
                  boolean optAhead = remote || cfg.petRunAhead;
                  boolean optSniff = remote || cfg.petSniff;
                  boolean optShake = remote || cfg.petShake;
                  boolean mustRide = optShoulder
                     || p.isFallFlying()
                     || p.isPassenger()
                     || p.getAbilities().flying
                     || p.isSleeping()
                     || p.isSpectator()
                     || p.onClimbable()
                     || Double.isNaN(ref);
                  if (this.startPick && !Double.isNaN(ref)) {
                     this.startPick = false;
                     float[] s1 = modelToWorld(this.spotX(this.index), this.spotZ(this.index), p.getYRot());
                     double sx1 = p.getX() + s1[0] * k;
                     double sz1 = p.getZ() + s1[1] * k;
                     double oldX = this.px;
                     double oldZ = this.pz;
                     this.gx = this.gz = Double.NaN;
                     if (this.freeAt(level, sx1, sz1, ref)) {
                        this.gx = sx1;
                        this.gz = sz1;
                     } else if (!this.pickTarget(level, p, p.getX(), p.getZ(), ref, 0.0, 0.0, k, playerInWater)) {
                        this.gx = oldX;
                        this.gz = oldZ;
                     }

                     this.px = this.pxO = this.gx;
                     this.pz = this.pzO = this.gz;
                     double g0 = this.surface(level, this.px, this.pz, ref + 1.05, ref - 1.6, ref + 2.05);
                     this.petY = this.petYO = Double.isNaN(g0) ? p.getY() : g0;
                  }

                  boolean sleeping = !remote && PetMood.sleep(p.tickCount) > 0.0F;
                  boolean playerMoves = dx * dx + dz * dz > 1.0E-4;
                  boolean holdStill = sleeping || this.shakeT >= 0;
                  double ox = (this.px - p.getX()) / k;
                  double oz = (this.pz - p.getZ()) / k;
                  double distPx = Math.sqrt(ox * ox + oz * oz);
                  boolean sprinting = optAhead && p.isSprinting() && playerMoves && !playerInWater && !mustRide && !sleeping;
                  if (mustRide || sleeping) {
                     this.endSniff();
                  }

                  if (sprinting) {
                     if (this.mode != 1) {
                        this.endSniff();
                        this.mode = 1;
                        this.aheadEnding = false;
                        this.aheadTicks = 0;
                        this.aheadSide = ox * -dz + oz * dx < 0.0 ? -1.0F : 1.0F;
                     }

                     this.aheadTicks++;
                  } else if (this.mode == 1) {
                     this.mode = 0;
                     this.aheadEnding = true;
                  }

                  int fresh = optSniff ? this.newItem(level, p) : -1;
                  if (!optSniff) {
                     this.endSniff();
                  }

                  if (fresh >= 0 && this.mode == 0 && !mustRide && !holdStill) {
                     this.mode = 2;
                     this.sniffId = fresh;
                     this.sniffAge = this.sniffTicks = 0;
                  }

                  this.faceX = Double.NaN;
                  boolean sniffing = false;
                  if (!mustRide && this.mode == 1 && !this.aheadSpot(level, p, dx, dz, k, ref)) {
                     this.mode = 0;
                  }

                  if (this.aheadEnding && (mustRide || this.mode != 0 || !playerMoves || !this.aheadSpot(level, p, dx, dz, k, ref))) {
                     this.aheadEnding = false;
                  }

                  if (!mustRide && this.mode == 2) {
                     sniffing = this.sniffStep(level, p, ref, k);
                  }

                  if (!mustRide && this.mode == 0) {
                     boolean due = !this.hold && (newCell || this.pickSoon && playerMoves);
                     boolean blocked = !this.freeAt(level, this.gx, this.gz, ref);
                     if (blocked || !holdStill && due) {
                        boolean soon = !newCell && this.pickSoon && playerMoves;
                        double bx = newCell ? baseX : (soon ? p.getX() - dx : p.getX());
                        double bz = newCell ? baseZ : (soon ? p.getZ() - dz : p.getZ());
                        double rx = playerMoves && !soon ? runX : 0.0;
                        double rz = playerMoves && !soon ? runZ : 0.0;
                        this.pickSoon = false;
                        mustRide |= !this.choose(level, p, bx, bz, ref, rx, rz, k, playerInWater, blocked ? "frei-nicht" : (newCell ? "feld" : "bald"));
                     } else if (newCell && !this.hold) {
                        this.pickSoon = true;
                     }

                     double rr = 42.0 * k;
                     double ax = this.gx - p.getX();
                     double az = this.gz - p.getZ();
                     double dist2 = ax * ax + az * az;
                     double runLen = Math.sqrt(runX * runX + runZ * runZ);
                     double ux = runLen > 0.2 ? runX / runLen : 0.0;
                     double uz = runLen > 0.2 ? runZ / runLen : 0.0;
                     double past = 2.0 * k / 0.05859375;
                     boolean far = dist2 > 4.0 * rr * rr;
                     boolean passed = playerMoves && runLen > 0.2 && -(ax * ux + az * uz) >= past;
                     if (!mustRide && !holdStill && (playerMoves ? passed || far : dist2 > rr * rr)) {
                        double backX = p.getX();
                        double backZ = p.getZ();
                        double dU = dx * ux + dz * uz;
                        if (passed && dU > 1.0E-6) {
                           double sU = (p.getX() - dx - this.gx) * ux + (p.getZ() - dz - this.gz) * uz;
                           double fx = Math.max(0.0, Math.min(1.0, (past - sU) / dU));
                           backX = p.getX() - dx + dx * fx;
                           backZ = p.getZ() - dz + dz * fx;
                        }

                        double rx = playerMoves ? runX : 0.0;
                        double rz = playerMoves ? runZ : 0.0;
                        mustRide |= !this.choose(level, p, backX, backZ, ref, rx, rz, k, playerInWater, "zurueck");
                     }
                  }

                  this.ride = approach(this.ride, mustRide ? 1.0F : 0.0F, 0.1F);
                  this.still = !playerMoves && !(dy * dy > 1.0E-4) && !newCell ? this.still + 1 : 0;
                  int play = this.still < 100 ? -1 : (this.still - 100) % 560;
                  boolean playing = play >= 0
                     && play < 230
                     && !mustRide
                     && !holdStill
                     && this.mode == 0
                     && this.ride < 0.1F
                     && !playerInWater
                     && this.partner != null
                     && this.partner.valid
                     && this.partner.last == p
                     && this.partner.ride < 0.1F;
                  if (playing) {
                     PetWalk lead = this.index == 0 ? this : this.partner;
                     if (play == 0 || Double.isNaN(this.playBase)) {
                        this.playBase = Math.atan2(lead.gz - p.getZ(), lead.gx - p.getX());
                     }

                     double go = 0.1 * (Math.min(play, 80) - Math.max(0, Math.min(play, 160) - 80));
                     double gap = play < 160 ? 0.5 : 0.28;
                     double around = this.playBase + go + (this.index == 0 ? gap : -gap);
                     double r = 25.0 * k;
                     double wantX = p.getX() + Math.cos(around) * r;
                     double wantZ = p.getZ() + Math.sin(around) * r;
                     if (play == 0 || this.freeAt(level, wantX, wantZ, ref)) {
                        this.playX = wantX;
                        this.playZ = wantZ;
                     }

                     if (play >= 178) {
                        this.faceX = this.partner.px;
                        this.faceZ = this.partner.pz;
                        if (this.onGround && play % 18 == this.index * 9) {
                           this.vy = 0.3F;
                           this.onGround = false;
                        }
                     }
                  } else if (this.still == 0) {
                     this.playBase = Double.NaN;
                  }

                  if (this.ride > 0.99F) {
                     float[] s0 = modelToWorld(this.spotX(this.index), this.spotZ(this.index), p.yBodyRot);
                     this.px = this.gx = p.getX() + s0[0] * k;
                     this.pz = this.gz = p.getZ() + s0[1] * k;
                     this.pickSoon = true;
                  } else if (!holdStill) {
                     double tdx = (playing ? this.playX : this.gx) - this.px;
                     double tdz = (playing ? this.playZ : this.gz) - this.pz;
                     double td = Math.sqrt(tdx * tdx + tdz * tdz);
                     if (td > 0.02) {
                        double playerSpeed = Math.sqrt(dx * dx + dz * dz);
                        double sp = this.mode == 1 ? 0.34 : (distPx * k > 8.0 ? 0.45 : (!(distPx > 42.0) && !(td > 2.5) ? (td > 1.0 ? 0.18 : 0.11) : 0.3));
                        if (playing) {
                           sp = td > 0.5 ? 0.22 : 0.16;
                        }

                        if (playerMoves && sp < 0.3) {
                           sp = Math.max(sp, playerSpeed + (td > 1.0 ? 0.1 : 0.05));
                        }

                        sp *= size;
                        sp = Math.min(sp, td);
                        double wander = 0.45 * Math.sin(this.wanderPhase) * Math.min(1.0, td / 1.5);
                        double ang = Math.atan2(tdz, tdx) + wander;
                        double[] tries = new double[]{0.0, 0.6, -0.6, 1.2, -1.2};
                        double nx = this.px;
                        double nz = this.pz;

                        for (double tr : tries) {
                           double cx = this.px + Math.cos(ang + tr) * sp;
                           double cz = this.pz + Math.sin(ang + tr) * sp;
                           double g = this.surface(level, cx, cz, this.petY + 1.1, this.petY - 4.0, this.petY + 1.1);
                           if (!Double.isNaN(g) || tr == tries[tries.length - 1]) {
                              if (!Double.isNaN(g)) {
                                 nx = cx;
                                 nz = cz;
                              }
                              break;
                           }
                        }

                        this.px = nx;
                        this.pz = nz;
                     }
                  }

                  double nox = (this.px - p.getX()) / k;
                  double noz = (this.pz - p.getZ()) / k;
                  double nd = Math.sqrt(nox * nox + noz * noz);
                  double room = this.near() * (1.0F - this.stepAside);
                  if (nd < room && this.ride < 0.99F) {
                     double fx = nd > 0.001 ? room / nd : 1.0;
                     if (nd <= 0.001) {
                        nox = room;
                     }

                     this.px = p.getX() + nox * fx * k;
                     this.pz = p.getZ() + noz * fx * k;
                  }

                  double distBlocks = Math.sqrt(
                     (this.px - p.getX()) * (this.px - p.getX()) + (this.pz - p.getZ()) * (this.pz - p.getZ())
                  );
                  if (!(distBlocks > 4.0) || !(this.ride < 0.5F) || holdStill) {
                     this.bestDist = distBlocks;
                     this.stuck = 0;
                  } else if (distBlocks < this.bestDist - 0.5) {
                     this.bestDist = distBlocks;
                     this.stuck = 0;
                  } else {
                     this.stuck++;
                  }

                  double vx = this.px - this.pxO;
                  double vz = this.pz - this.pzO;
                  float speed = (float)Math.sqrt(vx * vx + vz * vz);
                  double ground = mustRide ? Double.NaN : this.surface(level, this.px, this.pz, this.petY + 1.1, this.petY - 4.0, this.petY + 1.1);
                  boolean petWater = this.hitWater;
                  if (Double.isNaN(ground)) {
                     ground = !mustRide && !Double.isNaN(ref) ? this.petY : p.getY();
                     petWater = playerInWater && !mustRide;
                  }

                  boolean playerJumped = this.playerWasGround && !p.onGround() && dy > 0.2;
                  this.playerWasGround = p.onGround();
                  if (this.ride > 0.99F) {
                     this.petY = Double.isNaN(ref) ? p.getY() : ref;
                     this.vy = 0.0F;
                     this.onGround = true;
                  } else {
                     if (this.onGround) {
                        double h = ground - this.petY;
                        if (h > 0.3) {
                           this.vy = (float)Math.sqrt(0.16F * (h + 0.2));
                           this.onGround = false;
                        } else if (h > 0.0) {
                           this.petY = ground;
                        } else if (h < -0.05) {
                           this.onGround = false;
                           this.vy = 0.0F;
                        }

                        if (this.onGround && playerJumped && !petWater && distPx < 30.0) {
                           this.vy = 0.42F;
                           this.onGround = false;
                        }
                     }

                     if (!this.onGround) {
                        this.vy -= 0.08F;
                        this.petY = this.petY + this.vy;
                        if (this.vy <= 0.0F && this.petY <= ground) {
                           this.petY = ground;
                           this.vy = 0.0F;
                           this.onGround = true;
                        }
                     }

                     if (Math.abs(this.petY - p.getY()) > 6.0 && distBlocks < 3.0) {
                        this.petY = Double.isNaN(ref) ? p.getY() : ref;
                        this.vy = 0.0F;
                        this.onGround = true;
                     }
                  }

                  this.air = approach(this.air, this.onGround ? 0.0F : 1.0F, 0.34F);
                  this.swim = approach(this.swim, petWater && this.ride < 0.5F ? 1.0F : 0.0F, 0.15F);
                  if (this.swim > 0.5F) {
                     this.wet = true;
                     this.dryTicks = 0;
                  } else if (this.wet && this.onGround && !petWater && ++this.dryTicks >= 6) {
                     this.wet = false;
                     if (optShake && this.ride < 0.5F) {
                        this.shakeT = 0;
                        if (!remote) {
                           shakesForTest++;
                        }
                     }
                  }

                  if (this.ride > 0.5F) {
                     this.wet = false;
                     this.shakeT = -1;
                  }

                  if (this.shakeT >= 0) {
                     this.shakeT++;
                     if (this.shakeT >= 3 && this.shakeT <= 20) {
                        this.splash(level, p);
                     }

                     if (this.shakeT > 24) {
                        this.shakeT = -1;
                     }
                  }

                  this.sniff = approach(this.sniff, sniffing ? 1.0F : 0.0F, 0.2F);
                  boolean icy = false;
                  if (this.ride < 0.5F && this.onGround && !petWater) {
                     MutableBlockPos bp = new MutableBlockPos(
                        Mth.floor(this.px), Mth.floor(this.petY - 0.05), Mth.floor(this.pz)
                     );
                     BlockState below = level.getBlockState(bp);
                     BlockState here = level.getBlockState(bp.move(0, 1, 0));
                     icy = below.is(BlockTags.ICE)
                        || below.is(BlockTags.SNOW)
                        || here.is(BlockTags.SNOW);
                  }

                  this.slide = approach(this.slide, icy && speed > 0.04F * size ? 1.0F : 0.0F, 0.2F);
                  if (p.hurtTime > 0) {
                     this.alarmT = 45;
                  } else if (this.alarmT > 0) {
                     this.alarmT--;
                  }

                  this.alarm = approach(this.alarm, this.alarmT > 0 ? 1.0F : 0.0F, this.alarmT > 0 ? 0.35F : 0.06F);
                  this.turnBack = approach(this.turnBack, this.mode == 1 && this.aheadTicks % 50 >= 36 ? 1.0F : 0.0F, 0.15F);
                  float target;
                  if (speed > 0.025F * size) {
                     target = (float)Math.atan2(vx, vz);
                  } else if (!Double.isNaN(this.faceX)) {
                     target = (float)Math.atan2(this.faceX - this.px, this.faceZ - this.pz);
                  } else {
                     target = (float)Math.atan2(p.getX() - this.px, p.getZ() - this.pz) + this.look;
                  }

                  float diff = Mth.wrapDegrees((float)Math.toDegrees(target - this.heading));
                  this.heading = this.heading + Math.max(-0.35F, Math.min(0.35F, (float)Math.toRadians(diff) * 0.3F));
                  this.heading = (float)Math.toRadians(Mth.wrapDegrees((float)Math.toDegrees(this.heading)));
                  float spd = speed / size;
                  this.step = this.step + Math.min(1.8F, spd * 7.0F);
                  if (this.step > 6283.1855F) {
                     this.step -= 6283.1855F;
                     this.stepO -= 6283.1855F;
                  }

                  this.amp = approach(this.amp, spd > 0.01F ? Math.min(1.0F, spd * 6.0F + 0.3F) : 0.0F, 0.35F);
                  this.idle = spd < 0.01F && this.onGround && this.swim < 0.5F && !sniffing && this.shakeT < 0 && this.mode != 2 ? this.idle + 1 : 0;
                  this.sit = approach(this.sit, this.idle > 30 ? 1.0F : 0.0F, this.idle > 30 ? 0.08F : 0.3F);
                  this.pant = Math.max(0.0F, Math.min(1.0F, this.pant + (spd > 0.15F ? 0.02F : -0.004F)));
               }
            } else {
               this.valid = false;
            }
         }
      }
   }

   private void carry(Player p, float w) {
      float go = w * w * (3.0F - 2.0F * w);
      this.px = this.px + (p.getX() - this.px) * go;
      this.pz = this.pz + (p.getZ() - this.pz) * go;
      this.petY = this.petY + (p.getY() - this.petY) * go;
      this.gx = p.getX();
      this.gz = p.getZ();
      this.vy = 0.0F;
      this.onGround = true;
      double vx = p.getX() - p.xo;
      double vz = p.getZ() - p.zo;
      float spd = (float)Math.min(1.5, Math.sqrt(vx * vx + vz * vz)) / Math.max(0.2F, p.getScale());
      float lookDiff = Mth.wrapDegrees(-p.getYRot() - (float)Math.toDegrees(this.heading));
      this.heading = this.heading + Math.max(-0.3F, Math.min(0.3F, (float)Math.toRadians(lookDiff) * 0.35F));
      this.heading = (float)Math.toRadians(Mth.wrapDegrees((float)Math.toDegrees(this.heading)));
      float back = 1.0F;
      if (spd > 0.03F && Math.abs(Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(vx, vz) - this.heading))) > 130.0F) {
         back = -1.0F;
      }

      float petYaw = -((float)Math.toDegrees(this.heading));
      p.yBodyRot = p.yBodyRot + Mth.wrapDegrees(petYaw - p.yBodyRot) * go;
      this.step = this.step + Math.min(1.3F, spd * 3.6F) * back;
      if (this.step > 6283.1855F) {
         this.step -= 6283.1855F;
         this.stepO -= 6283.1855F;
      }

      if (this.step < 0.0F) {
         this.step += 6283.1855F;
         this.stepO += 6283.1855F;
      }

      this.amp = approach(this.amp, spd > 0.01F ? Math.min(1.0F, spd * 5.0F + 0.25F) : 0.0F, 0.12F);
      this.air = approach(this.air, p.onGround() ? 0.0F : 1.0F, 0.34F);
      this.sit = approach(this.sit, 0.0F, 0.3F);
      this.ride = approach(this.ride, 0.0F, 0.2F);
      this.swim = approach(this.swim, 0.0F, 0.15F);
      this.sniff = approach(this.sniff, 0.0F, 0.2F);
      this.turnBack = approach(this.turnBack, 0.0F, 0.15F);
      this.slide = approach(this.slide, 0.0F, 0.2F);
      this.alarm = approach(this.alarm, 0.0F, 0.1F);
      this.pant = Math.max(0.0F, Math.min(1.0F, this.pant + (spd > 0.15F ? 0.02F : -0.004F)));
      this.endSniff();
      this.mode = 0;
      this.shakeT = -1;
      this.wet = false;
      this.idle = this.still = this.stuck = 0;
      this.pickSoon = true;
      this.stepAside = 1.0F;
      this.trailX = p.getX();
      this.trailZ = p.getZ();
      this.playerWasGround = p.onGround();
   }

   static float carrying(Player p) {
      return cur.big ? Seat.mounted(p, cur.index) : 0.0F;
   }

   private void keep() {
      this.pxO = this.px;
      this.pzO = this.pz;
      this.petYO = this.petY;
      this.headingO = this.heading;
      this.stepO = this.step;
      this.ampO = this.amp;
      this.sitO = this.sit;
      this.rideO = this.ride;
      this.airO = this.air;
      this.pantO = this.pant;
      this.swimO = this.swim;
      this.sniffO = this.sniff;
      this.turnBackO = this.turnBack;
      this.slideO = this.slide;
      this.alarmO = this.alarm;
   }

   private void prepareI(AvatarRenderState state) {
      Player p = this.who();
      float t = state.ageInTicks - (float)Math.floor(state.ageInTicks);
      boolean inGui = p != null
         && Math.abs(Mth.wrapDegrees(state.bodyRot - (p.yBodyRotO + Mth.wrapDegrees(p.yBodyRot - p.yBodyRotO) * t))) > 1.0F;
      this.prepareI(state.y, state.isCrouching, state.scale, inGui);
   }

   private void prepareI(double y, boolean crouching, float size, boolean inGui) {
      this.stateY = y;
      this.crouch = crouching;
      this.scale = Math.max(0.2F, size);
      this.gui = inGui;
   }

   private Player who() {
      return (Player)(this.owner != null ? this.last : Minecraft.getInstance().player);
   }

   private PetWalk.Frame frameI(float age) {
      float crouchLift = this.crouch ? 2.1333334F : 0.0F;
      Player p = this.who();
      if (this.valid && p != null) {
         float t = age - (float)Math.floor(age);
         float y = 24.0F - crouchLift;
         if (!this.gui) {
            double py = this.petYO + (this.petY - this.petYO) * t;
            y -= (float)((py - this.stateY) * 16.0 / (0.9375 * this.scale));
         }

         double k = 0.05859375 * this.scale;
         double plx = Mth.lerp(t, p.xOld, p.getX());
         double plz = Mth.lerp(t, p.zOld, p.getZ());
         float ox = (float)((Mth.lerp(t, this.pxO, this.px) - plx) / k);
         float oz = (float)((Mth.lerp(t, this.pzO, this.pz) - plz) / k);
         float yaw = p.yBodyRotO + Mth.wrapDegrees(p.yBodyRot - p.yBodyRotO) * t;
         float[] m = worldToModel(ox, oz, yaw);
         float hw = this.headingO + Mth.wrapDegrees((float)Math.toDegrees(this.heading - this.headingO)) * (float) Math.PI / 180.0F * t;
         float h = -(hw + (float)Math.toRadians(yaw));
         return new PetWalk.Frame(
            m[0],
            y,
            m[1],
            h,
            mix(this.stepO, this.step, t),
            mix(this.ampO, this.amp, t),
            mix(this.sitO, this.sit, t),
            mix(this.rideO, this.ride, t),
            mix(this.airO, this.air, t),
            mix(this.pantO, this.pant, t),
            mix(this.swimO, this.swim, t),
            this.shakeT < 0 ? -1.0F : Math.min(1.0F, Math.max(0.0F, (this.shakeT - 1 + t) / 24.0F)),
            mix(this.sniffO, this.sniff, t),
            mix(this.turnBackO, this.turnBack, t) * (m[0] < 0.0F ? -1.1F : 1.1F),
            mix(this.slideO, this.slide, t),
            mix(this.alarmO, this.alarm, t)
         );
      } else {
         return new PetWalk.Frame(
            this.spotX(this.index), 24.0F - crouchLift, this.spotZ(this.index), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F
         );
      }
   }

   static PetWalk.Frame demo(float age) {
      if (remoteCur != null) {
         return remoteCur.frameI(age);
      } else if (remoteIndex >= 0) {
         float lift = remoteCrouch ? 2.1333334F : 0.0F;
         return new PetWalk.Frame(
            SPOTS[remoteIndex][0],
            24.0F - lift,
            SPOTS[remoteIndex][1],
            0.0F,
            age * 0.9F,
            remoteWalk,
            0.0F,
            0.0F,
            0.0F,
            0.6F,
            0.0F,
            -1.0F,
            0.0F,
            0.0F,
            0.0F,
            0.0F
         );
      } else {
         float c = age % 140.0F;
         float walking = c < 80.0F ? Math.min(1.0F, c / 8.0F) * Math.min(1.0F, (80.0F - c) / 8.0F) : 0.0F;
         float sitting = c >= 80.0F ? Math.min(1.0F, (c - 80.0F) / 12.0F) * Math.min(1.0F, (140.0F - c) / 8.0F) : 0.0F;
         return new PetWalk.Frame(SPOTS[0][0], 24.0F, SPOTS[0][1], 0.0F, age * 0.9F, walking, sitting, 0.0F, 0.0F, 0.6F, 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      }
   }

   private boolean free(Level level, Player p, double offX, double offZ, double ref) {
      return this.freeAt(level, p.getX() + offX, p.getZ() + offZ, ref);
   }

   private boolean freeAt(Level level, double wx, double wz, double ref) {
      return Double.isNaN(ref) ? false : !Double.isNaN(this.surface(level, wx, wz, ref + 1.05, ref - 1.6, ref + 2.05));
   }

   private Random pickRandom(Player p) {
      UUID id = this.owner != null ? this.owner : p.getUUID();
      id = SEED_ALIAS_FOR_TEST.getOrDefault(id, id);
      long h = id.getMostSignificantBits() * -7046029254386353131L ^ id.getLeastSignificantBits();
      h = (h ^ this.index) * -4658895280553007687L + this.cellX;
      h = (h ^ h >>> 31) * -7723592293110705685L + this.cellZ;
      h = (h ^ h >>> 29) * -7046029254386353131L + this.cellPicks++;
      h ^= h >>> 32;
      return new Random(h);
   }

   private static float[] modelToWorld(float mx, float mz, float yaw) {
      double th = Math.toRadians(180.0F - yaw);
      double c = Math.cos(th);
      double s = Math.sin(th);
      double rx = -mx;
      double rz = mz;
      return new float[]{(float)(rx * c + rz * s), (float)(-rx * s + rz * c)};
   }

   private static float[] worldToModel(float ox, float oz, float yaw) {
      double th = Math.toRadians(180.0F - yaw);
      double c = Math.cos(th);
      double s = Math.sin(th);
      double rx = ox * c - oz * s;
      double rz = ox * s + oz * c;
      return new float[]{(float)(-rx), (float)rz};
   }

   private boolean aheadSpot(Level level, Player p, double dx, double dz, double k, double ref) {
      double len = Math.sqrt(dx * dx + dz * dz);
      if (len < 1.0E-6) {
         return false;
      } else {
         double fx = dx / len;
         double fz = dz / len;
         double qx = -fz * this.aheadSide;
         double qz = fx * this.aheadSide;
         double side = 6.0 + 3.0 * Math.sin((p.getX() + p.getZ()) * 0.15);

         for (double d : new double[]{30.0, 18.0}) {
            double ox = (fx * d + qx * side) * k;
            double oz = (fz * d + qz * side) * k;
            if (this.free(level, p, ox, oz, ref)) {
               this.gx = p.getX() + ox;
               this.gz = p.getZ() + oz;
               return true;
            }
         }

         return false;
      }
   }

   private boolean choose(
      Level level, Player p, double baseX, double baseZ, double ref, double dirX, double dirZ, double k, boolean playerInWater, String why
   ) {
      int nr = this.cellPicks;
      boolean ok = true;
      this.aheadEnding = false;
      double len = Math.sqrt(dirX * dirX + dirZ * dirZ);
      double ahead = len < 1.0E-6 ? 0.0 : 12.0 * (p.isInWater() ? 0.12 : (p.isSprinting() ? 0.28 : (p.isCrouching() ? 0.065 : 0.216))) / len;
      if (!this.pickTarget(level, p, baseX, baseZ, ref, dirX * ahead, dirZ * ahead, k, playerInWater)) {
         int found = -1;
         float[][] spots = new float[SPOTS.length][];

         for (int i = 0; i < SPOTS.length; i++) {
            spots[i] = modelToWorld(this.spotX(i), this.spotZ(i), p.yBodyRot);
         }

         for (int i = 0; i < SPOTS.length && found < 0; i++) {
            if (this.free(level, p, spots[i][0] * k, spots[i][1] * k, ref)) {
               found = i;
            }
         }

         if (found < 0) {
            ok = false;
         } else {
            this.gx = p.getX() + spots[found][0] * k;
            this.gz = p.getZ() + spots[found][1] * k;
         }
      }

      if (PICK_LOG_FOR_TEST != null) {
         PICK_LOG_FOR_TEST.add(
            String.format(
               Locale.ROOT,
               "%s#%d %s feld=%d/%d nr=%d du=%.3f/%.3f ab=%.3f/%.3f vor=%.3f/%.3f -> ziel=%.3f/%.3f",
               this.owner == null ? "ich" : "andere",
               this.index,
               why,
               this.cellX,
               this.cellZ,
               nr,
               p.getX(),
               p.getZ(),
               baseX,
               baseZ,
               dirX * ahead,
               dirZ * ahead,
               this.gx,
               this.gz
            )
         );
      }

      return ok;
   }

   private boolean pickTarget(
      Level level, Player p, double baseX, double baseZ, double ref, double aheadX, double aheadZ, double k, boolean playerInWater
   ) {
      Random rnd = this.pickRandom(p);

      for (int i = 0; i < 10; i++) {
         double a = rnd.nextDouble() * Math.PI * 2.0;
         double r = 14.0F + (this.big ? 8.0F : 0.0F) + rnd.nextDouble() * 20.0;
         double offX = aheadX + Math.cos(a) * r * k;
         double offZ = aheadZ + Math.sin(a) * r * k;
         if (!(offX * offX + offZ * offZ < (this.near() + 2.0F) * (this.near() + 2.0F) * k * k)) {
            double ngx = baseX + offX;
            double ngz = baseZ + offZ;
            if ((i >= 8 || !((ngx - this.gx) * (ngx - this.gx) + (ngz - this.gz) * (ngz - this.gz) < 100.0 * k * k))
               && this.freeAt(level, ngx, ngz, ref)
               && (!this.hitWater || playerInWater || i >= 7)
               && (
                  !this.partner.valid
                     || i >= 9
                     || !((ngx - this.partner.gx) * (ngx - this.partner.gx) + (ngz - this.partner.gz) * (ngz - this.partner.gz) < 196.0 * k * k)
               )) {
               this.gx = ngx;
               this.gz = ngz;
               this.look = (rnd.nextFloat() - 0.5F) * 1.4F;
               this.wanderPhase = rnd.nextFloat() * (float) (Math.PI * 2);
               return true;
            }
         }
      }

      return false;
   }

   private int newItem(Level level, Player p) {
      List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4.5, 3.0, 4.5));
      Set<Integer> now = new HashSet<>();
      int fresh = -1;

      for (ItemEntity it : items) {
         now.add(it.getId());
         if (!this.SEEN.contains(it.getId()) && it.tickCount < 40) {
            fresh = it.getId();
         }
      }

      this.SEEN.clear();
      this.SEEN.addAll(now);
      return fresh;
   }

   private boolean sniffStep(Level level, Player p, double ref, double k) {
      Entity e = level.getEntity(this.sniffId);
      this.sniffAge++;
      if (e instanceof ItemEntity it && !it.isRemoved() && !(it.distanceToSqr(p) > 36.0) && this.sniffAge <= 160) {
         this.faceX = it.getX();
         this.faceZ = it.getZ();
         if (!it.onGround() && !it.isInWater()) {
            return false;
         } else {
            double ddx = this.px - it.getX();
            double ddz = this.pz - it.getZ();
            double d = Math.sqrt(ddx * ddx + ddz * ddz);
            double nx = d > 0.001 ? it.getX() + ddx / d * 5.0 * k : it.getX() + 5.0 * k;
            double nz = d > 0.001 ? it.getZ() + ddz / d * 5.0 * k : it.getZ();
            double offX = nx - p.getX();
            double offZ = nz - p.getZ();
            if (!(offX * offX + offZ * offZ < (this.near() + 1.0F) * (this.near() + 1.0F) * k * k) && this.free(level, p, offX, offZ, ref)) {
               this.gx = nx;
               this.gz = nz;
               if ((this.gx - this.px) * (this.gx - this.px) + (this.gz - this.pz) * (this.gz - this.pz) > 0.012) {
                  return false;
               } else if (++this.sniffTicks > 50) {
                  this.endSniff();
                  this.gx = this.px;
                  this.gz = this.pz;
                  return false;
               } else {
                  return true;
               }
            } else {
               this.endSniff();
               return false;
            }
         }
      } else {
         this.endSniff();
         return false;
      }
   }

   private void endSniff() {
      if (this.mode == 2) {
         this.mode = 0;
         this.pickSoon = true;
      }

      this.sniffId = -1;
   }

   private void meltStep(Level level) {
      boolean hot = ((Biome)level.getBiome(BlockPos.containing(this.px, this.petY + 0.2, this.pz)).value()).getBaseTemperature() >= 1.5F;
      this.melt = hot ? Math.min(1.0F, this.melt + 5.5555557E-4F) : Math.max(0.0F, this.melt - 0.0016666667F);
      if (!(this.ride > 0.3F) && (hot || !(this.melt <= 0.0F)) && RANDOM.nextInt(hot ? 12 : 6) == 0) {
         double r = 0.12 + RANDOM.nextDouble() * 0.12;
         double a = RANDOM.nextDouble() * Math.PI * 2.0;
         double h = 0.12 + 0.45 * (1.0F - this.melt) * RANDOM.nextDouble();
         level.addParticle(
            hot ? ParticleTypes.FALLING_WATER : ParticleTypes.SNOWFLAKE,
            this.px + Math.cos(a) * r,
            this.petY + h + (hot ? 0.0 : 0.3),
            this.pz + Math.sin(a) * r,
            0.0,
            hot ? 0.0 : -0.02,
            0.0
         );
      }
   }

   static float melt(boolean own) {
      return own ? cur.melt : (remoteCur != null ? remoteCur.melt : 0.0F);
   }

   public static float meltForTest(float v) {
      float old = PETS[0].melt;
      if (v >= 0.0F) {
         PETS[0].melt = v;
      }

      return old;
   }

   private void splash(Level level, Player p) {
      double wy = this.petY + 0.25 * Math.max(0.2F, p.getScale());

      for (int i = 0; i < 3; i++) {
         double a = RANDOM.nextDouble() * Math.PI * 2.0;
         double sp = 0.08 + RANDOM.nextDouble() * 0.08;
         level.addParticle(
            ParticleTypes.SPLASH,
            this.px + Math.cos(a) * 0.15,
            wy + RANDOM.nextDouble() * 0.15,
            this.pz + Math.sin(a) * 0.15,
            Math.cos(a) * sp,
            0.0,
            Math.sin(a) * sp
         );
      }
   }

   private double surface(Level level, double wx, double wz, double top, double bottom, double waterMax) {
      this.hitWater = false;
      MutableBlockPos pos = new MutableBlockPos();
      int bx = Mth.floor(wx);
      int bz = Mth.floor(wz);

      for (int by = Mth.floor(top); by >= Mth.floor(bottom); by--) {
         pos.set(bx, by, bz);
         BlockState st = level.getBlockState(pos);
         FluidState fluid = st.getFluidState();
         if (!fluid.isEmpty()) {
            if (fluid.is(FluidTags.WATER) && !level.getFluidState(pos.above()).is(FluidTags.WATER)) {
               double y = by + fluid.getHeight(level, pos);
               if (!(y > waterMax) && !(y < bottom)) {
                  this.hitWater = true;
                  return y;
               }

               return Double.NaN;
            }

            return Double.NaN;
         }

         VoxelShape shape = st.getCollisionShape(level, pos);
         if (!shape.isEmpty()) {
            double y = by + shape.max(Axis.Y);
            return !(y > top) && !(y < bottom) ? y : Double.NaN;
         }
      }

      return Double.NaN;
   }

   private static double waterTop(Level level, double x, double y, double z) {
      MutableBlockPos pos = new MutableBlockPos();
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);
      int by = Mth.floor(y);
      if (!level.getFluidState(pos.set(bx, by, bz)).is(FluidTags.WATER)) {
         if (!level.getFluidState(pos.set(bx, --by, bz)).is(FluidTags.WATER)) {
            return Double.NaN;
         }
      }

      for (int i = 0; i < 4; i++) {
         if (!level.getFluidState(pos.set(bx, by + 1, bz)).is(FluidTags.WATER)) {
            pos.set(bx, by, bz);
            return by + level.getFluidState(pos).getHeight(level, pos);
         }

         by++;
      }

      return Double.NaN;
   }

   private static double floorBelow(Level level, double x, double z, double from, double depth) {
      MutableBlockPos pos = new MutableBlockPos();
      int bx = Mth.floor(x);
      int bz = Mth.floor(z);

      for (int by = Mth.floor(from); by >= Mth.floor(from - depth); by--) {
         pos.set(bx, by, bz);
         BlockState st = level.getBlockState(pos);
         FluidState fluid = st.getFluidState();
         if (!fluid.isEmpty()) {
            if (!fluid.is(FluidTags.WATER)) {
               return Double.NaN;
            }

            double y = by + fluid.getHeight(level, pos);
            if (y <= from + 0.01) {
               return y;
            }
         } else {
            VoxelShape shape = st.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
               double y = by + shape.max(Axis.Y);
               if (y <= from + 0.01) {
                  return y;
               }
            }
         }
      }

      return Double.NaN;
   }

   private String debugI() {
      LocalPlayer p = Minecraft.getInstance().player;
      double k = 0.05859375 * (p == null ? 1.0F : Math.max(0.2F, p.getScale()));
      double ox = p == null ? 0.0 : (this.px - p.getX()) / k;
      double oz = p == null ? 0.0 : (this.pz - p.getZ()) / k;
      double tox = p == null ? 0.0 : (this.gx - p.getX()) / k;
      double toz = p == null ? 0.0 : (this.gz - p.getZ()) / k;
      return String.format(
         Locale.ROOT,
         "ziel=%.1f/%.1f x=%.1f z=%.1f welt=%.2f/%.2f hoehe=%.2f sitzt=%.2f schulter=%.2f boden=%s schwimmt=%.2f modus=%s schnueffelt=%.2f nass=%s schuetteln=%d/%d rutscht=%.2f schreck=%.2f",
         tox,
         toz,
         ox,
         oz,
         this.px,
         this.pz,
         p == null ? 0.0 : this.petY - p.getY(),
         this.sit,
         this.ride,
         this.onGround,
         this.swim,
         this.mode == 1 ? "vorrennen" : (this.mode == 2 ? "schnueffeln" : "frei"),
         this.sniff,
         this.wet,
         this.shakeT,
         shakesForTest,
         this.slide,
         this.alarm
      );
   }

   private void targetI(float mx, float mz) {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null) {
         float[] w = modelToWorld(mx, mz, p.yBodyRot);
         double k = 0.05859375 * Math.max(0.2F, p.getScale());
         this.gx = p.getX() + w[0] * k;
         this.gz = p.getZ() + w[1] * k;
         this.hold = true;
      }
   }

   private static float approach(float v, float target, float stepSize) {
      return v < target ? Math.min(target, v + stepSize) : Math.max(target, v - stepSize);
   }

   private static float mix(float o, float n, float t) {
      return o + (n - o) * t;
   }

   private PetWalk(int index, UUID owner) {
      this.index = index;
      this.owner = owner;
   }

   private static PetWalk[] pairOf(UUID owner) {
      PetWalk[] w = new PetWalk[]{new PetWalk(0, owner), new PetWalk(1, owner)};
      w[0].partner = w[1];
      w[1].partner = w[0];
      return w;
   }

   static void use(int i) {
      cur = PETS[i];
   }

   static void remote(UUID id, int index, float walk, AvatarRenderState state) {
      PetWalk[] w = id == null ? null : REMOTE.get(id);
      remoteCur = w != null && w[index].valid ? w[index] : null;
      remoteIndex = id == null ? -1 : index;
      remoteWalk = Math.max(0.0F, Math.min(1.0F, walk));
      remoteCrouch = state != null && state.isCrouching;
      if (remoteCur != null) {
         remoteCur.prepareI(state);
      }
   }

   static boolean remoteLive() {
      return remoteCur != null;
   }

   static float shoulderX() {
      return (remoteCur != null ? remoteCur : cur).index == 0 ? -6.0F : 6.0F;
   }

   public static void tick(Minecraft mc) {
      PETS[0].tickOne(mc, mc.player, Cosmetics.selected(Cosmetics.Slot.PET));
      PETS[1].tickOne(mc, mc.player, Cosmetics.selectedSecond());
      tickRemote(mc);
   }

   private static void tickRemote(Minecraft mc) {
      if (mc.level != null && mc.player != null) {
         if (!mc.isPaused()) {
            Set<UUID> seen = new HashSet<>();

            for (AbstractClientPlayer other : mc.level.players()) {
               if (other != mc.player && !other.isRemoved() && !(other.distanceToSqr(mc.player) > 16384.0)) {
                  OnlineCosmetics.Remote look = OnlineCosmetics.look(other.getUUID());
                  if (look != null) {
                     Cosmetics.drawing = look;

                     try {
                        Cosmetics.Def a = Cosmetics.selected(Cosmetics.Slot.PET);
                        Cosmetics.Def b = Cosmetics.selectedSecond();
                        boolean walkA = a != null && a.anchor() == Cosmetics.Anchor.GROUND;
                        boolean walkB = b != null && b.anchor() == Cosmetics.Anchor.GROUND;
                        if (walkA || walkB) {
                           PetWalk[] w = REMOTE.computeIfAbsent(other.getUUID(), PetWalk::pairOf);
                           seen.add(other.getUUID());
                           w[0].tickOne(mc, other, a);
                           w[1].tickOne(mc, other, b);
                        }
                     } finally {
                        Cosmetics.drawing = null;
                     }
                  }
               }
            }

            REMOTE.keySet().retainAll(seen);
         }
      } else {
         REMOTE.clear();
      }
   }

   static Vec3 position(UUID id, int index) {
      PetWalk[] w = id == null ? PETS : REMOTE.get(id);
      return w != null && w[index].valid && !(w[index].ride > 0.3F) ? new Vec3(w[index].px, w[index].petY, w[index].pz) : null;
   }

   public static String rideForTest() {
      PetWalk w = PETS[0];
      return String.format(Locale.ROOT, "tier=%.1f schritt=%.2f amp=%.2f", -Math.toDegrees(w.heading), w.step, w.amp);
   }

   static void prepare(AvatarRenderState state) {
      cur.prepareI(state);
   }

   static void prepare(double y, boolean crouching, float size, boolean inGui) {
      cur.prepareI(y, crouching, size, inGui);
   }

   static boolean inGui() {
      return cur.gui;
   }

   static PetWalk.Frame frame(float age) {
      return cur.frameI(age);
   }

   public static void resetForTest() {
      for (PetWalk w : PETS) {
         w.valid = false;
      }
   }

   public static String debugForTest() {
      return PETS[0].debugI();
   }

   public static String debugSecondForTest() {
      return PETS[1].debugI();
   }

   public static void newTargetForTest() {
      PETS[0].pickSoon = true;
      PETS[0].hold = false;
   }

   public static double[] worldForTest(UUID id, int index) {
      PetWalk[] w = id == null ? PETS : REMOTE.get(id);
      return w != null && w[index].valid ? new double[]{w[index].px, w[index].pz, w[index].gx, w[index].gz, w[index].mode} : null;
   }

   public static void targetForTest(float mx, float mz) {
      PETS[0].targetI(mx, mz);
   }

   public static void shakeForTest() {
      PETS[0].shakeT = 0;
   }

   record Frame(
      float x,
      float y,
      float z,
      float heading,
      float step,
      float amp,
      float sit,
      float ride,
      float air,
      float pant,
      float swim,
      float shake,
      float sniff,
      float look,
      float slide,
      float alarm
   ) {
   }
}
