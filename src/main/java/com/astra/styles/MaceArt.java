package com.astra.styles;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * The second set of mace slam effects.
 * Every effect is built from flat glowing quads in effect space: y up, the hit spot at 0,0,0, 1 unit = 1 block
 * at 100% size. Each effect is drawn twice per frame: once for the few solid parts, once for the glow.
 */
public final class MaceArt {
   /** id, name, main colour, second colour, length in seconds. */
   static final Object[][] LIST = {
      {"twinwave", "Twin Wave", 0xDCE9FF, 0x8FB4FF, 0.95F},
      {"circle", "Glow Circle", 0x3A8DFF, 0xA8D4FF, 1.6F},
      {"firemeteor", "Fire Meteor", 0xFF791E, 0xFFC34A, 1.5F},
      {"thunder", "Thunder Strike", 0x4FA8FF, 0xB9DFFF, 0.75F},
      {"cracks", "Ground Cracks", 0xFF4A12, 0xFFB43C, 2.0F},
      {"runes", "Rune Circle", 0xA64BFF, 0xE0B6FF, 1.9F},
      {"blackhole", "Black Hole", 0x8A3CFF, 0xFF6BD5, 1.7F},
      {"crystals", "Ice Crystals", 0x6FD8FF, 0xE6FBFF, 1.8F},
      {"blades", "Blades", 0xFF3355, 0xFFBDCC, 0.7F},
      {"windburst", "Wind Burst", 0xBFF4E4, 0xFFFFFF, 1.2F},
      {"nova", "Nova", 0xFFD157, 0xFFF2C4, 1.1F}
   };
   /** Astra's default mace colour: while it is set, every effect uses its own colours. */
   static final int DEFAULT_COLOR = 0xFF8A2A;
   private static final float TAU = (float)(Math.PI * 2);
   private static final int WHITE = 0xFFFFFF;

   private MaceArt() {
   }

   static Object[] find(String id) {
      for (Object[] e : LIST) {
         if (e[0].equals(id)) {
            return e;
         }
      }
      return null;
   }

   public static boolean has(String id) {
      return find(id) != null;
   }

   public static long lifeMs(String id) {
      Object[] e = find(id);
      return e == null ? 1700L : (long)((Float)e[4] * 1000.0F);
   }

   /** Draws one effect. The pose is already at the hit spot and scaled; cx/cy/cz = camera in effect space. */
   public static void draw(PoseStack matrices, MultiBufferSource consumers, String id, float sec, int seed, int userColor, float cx, float cy, float cz) {
      Object[] e = find(id);
      if (e == null || sec < 0.0F || sec >= (Float)e[4]) {
         return;
      }
      int main = (Integer)e[2];
      int second = (Integer)e[3];
      if ((userColor & 0xFFFFFF) != DEFAULT_COLOR) {
         main = userColor & 0xFFFFFF;
         second = mix(main, WHITE, 0.55F);
      }
      Matrix4f m = matrices.last().pose();
      new Gen(new Sink(consumers.getBuffer(RenderTypes.debugQuads()), m, true), cx, cy, cz, seed, main, second).run(id, sec);
      new Gen(new Sink(consumers.getBuffer(RenderTypes.lightning()), m, false), cx, cy, cz, seed, main, second).run(id, sec);
   }

   /** Vanilla sounds that go with each effect. */
   public static void sound(String id, Vec3 at) {
      String[] s = switch (id) {
         case "firemeteor" -> new String[]{"entity.generic.explode", "0.7", "0.9", "item.firecharge.use", "0.9", "0.7"};
         case "thunder" -> new String[]{"entity.lightning_bolt.impact", "0.9", "1.3", "item.trident.thunder", "0.4", "1.6"};
         case "cracks" -> new String[]{"entity.generic.explode", "0.5", "0.6", "block.lava.extinguish", "0.5", "0.6"};
         case "runes" -> new String[]{"block.enchantment_table.use", "1.0", "0.8", "block.amethyst_block.resonate", "1.0", "0.9"};
         case "blackhole" -> new String[]{"block.portal.trigger", "0.25", "1.8", "block.beacon.deactivate", "1.0", "0.7"};
         case "crystals" -> new String[]{"block.glass.break", "0.8", "0.8", "block.amethyst_cluster.break", "1.0", "0.9"};
         case "blades" -> new String[]{"entity.player.attack.sweep", "1.0", "0.8", "item.trident.throw", "0.8", "1.5"};
         case "windburst" -> new String[]{"entity.wind_charge.wind_burst", "1.0", "0.9"};
         case "nova" -> new String[]{"entity.firework_rocket.blast", "1.0", "0.8", "block.beacon.activate", "0.8", "1.8"};
         default -> new String[]{"entity.generic.explode", "0.5", "1.5", "block.beacon.deactivate", "0.8", "1.8"};
      };
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }
      for (int i = 0; i + 2 < s.length; i += 3) {
         try {
            SoundEvent ev = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(s[i]));
            if (ev != null) {
               mc.level.playLocalSound(at.x, at.y, at.z, ev, SoundSource.PLAYERS, 0.6F * Float.parseFloat(s[i + 1]), Float.parseFloat(s[i + 2]), false);
            }
         } catch (Throwable ignored) {
         }
      }
   }

   static int mix(int a, int b, float k) {
      int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * k);
      int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * k);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * k);
      return r << 16 | g << 8 | bl;
   }

   /** Writes quads into one buffer: either only the solid ones or only the glowing ones. */
   private record Sink(VertexConsumer vc, Matrix4f m, boolean solidPass) {
      void quad(boolean solid, float x1, float y1, float z1, int c1, float x2, float y2, float z2, int c2,
                float x3, float y3, float z3, int c3, float x4, float y4, float z4, int c4) {
         if (solid != this.solidPass) {
            return;
         }
         if (!solid && (c1 >>> 24) + (c2 >>> 24) + (c3 >>> 24) + (c4 >>> 24) == 0) {
            return;
         }
         this.v(x1, y1, z1, c1);
         this.v(x2, y2, z2, c2);
         this.v(x3, y3, z3, c3);
         this.v(x4, y4, z4, c4);
         this.v(x4, y4, z4, c4);
         this.v(x3, y3, z3, c3);
         this.v(x2, y2, z2, c2);
         this.v(x1, y1, z1, c1);
      }

      private void v(float x, float y, float z, int c) {
         this.vc.addVertex((Matrix4fc)this.m, x, y, z).setColor(c);
      }
   }

   /** Builds the shapes of one effect at one moment. */
   private static final class Gen {
      private final Sink out;
      private final float cx;
      private final float cy;
      private final float cz;
      private final int seed;
      private final int main;
      private final int second;
      private float holeY;
      private float holeR;

      Gen(Sink out, float cx, float cy, float cz, int seed, int main, int second) {
         this.out = out;
         this.cx = cx;
         this.cy = cy;
         this.cz = cz;
         this.seed = seed;
         this.main = main;
         this.second = second;
      }

      void run(String id, float t) {
         switch (id) {
            case "twinwave" -> this.twinWave(t);
            case "circle" -> this.circle(t);
            case "firemeteor" -> this.meteor(t);
            case "thunder" -> this.thunder(t);
            case "cracks" -> this.cracks(t);
            case "runes" -> this.runes(t);
            case "blackhole" -> this.blackHole(t);
            case "crystals" -> this.crystals(t);
            case "blades" -> this.blades(t);
            case "windburst" -> this.wind(t);
            case "nova" -> this.nova(t);
            default -> {
            }
         }
      }

      // ---- maths ----

      private static float clamp(float v) {
         return Math.max(0.0F, Math.min(1.0F, v));
      }

      private static float easeOut(float v) {
         float k = 1.0F - clamp(v);
         return 1.0F - k * k * k;
      }

      private static float overshoot(float v) {
         float k = clamp(v) - 1.0F;
         return 1.0F + 2.7F * k * k * k + 1.7F * k * k;
      }

      private static float ramp(float v, float from, float to) {
         return clamp((v - from) / (to - from));
      }

      private float rnd(int n) {
         int h = (n + this.seed * 7919) * -1640531535;
         h ^= h >>> 15;
         h *= -2048144789;
         h ^= h >>> 13;
         h *= -1028477387;
         h ^= h >>> 16;
         return (h >>> 8) / 1.6777216E7F;
      }

      private static float cos(float a) {
         return (float)Math.cos(a);
      }

      private static float sin(float a) {
         return (float)Math.sin(a);
      }

      private static int col(int rgb, float alpha) {
         return Math.round(clamp(alpha) * 255.0F) << 24 | rgb & 0xFFFFFF;
      }

      private static int segments(float radius) {
         return Math.max(28, Math.min(72, Math.round(radius * 14.0F)));
      }

      // ---- shapes ----

      /** Flat ring on the ground from r1 to r2, alpha a1 inside and a2 outside. */
      private void ring(float y, float r1, float r2, int rgb, float a1, float a2) {
         if (r2 <= r1 || a1 < 0.004F && a2 < 0.004F) {
            return;
         }
         r1 = Math.max(0.0F, r1);
         int n = segments(r2);
         int in = col(rgb, a1);
         int outC = col(rgb, a2);
         float pc = 1.0F;
         float ps = 0.0F;
         for (int i = 1; i <= n; i++) {
            float a = i * TAU / n;
            float c = cos(a);
            float s = sin(a);
            this.out.quad(false, pc * r1, y, ps * r1, in, c * r1, y, s * r1, in, c * r2, y, s * r2, outC, pc * r2, y, ps * r2, outC);
            pc = c;
            ps = s;
         }
      }

      /** Soft band of light at radius r, plus a white core line. */
      private void wave(float r, float width, int rgb, float a) {
         this.ring(0.05F, r - width, r, rgb, 0.0F, a * 0.75F);
         this.ring(0.05F, r, r + 0.12F, rgb, a * 0.75F, 0.0F);
         this.line(0.06F, r, 0.07F, WHITE, a);
      }

      private void line(float y, float r, float half, int rgb, float a) {
         this.ring(y, r - half, r, rgb, 0.0F, a);
         this.ring(y, r, r + half, rgb, a, 0.0F);
      }

      /** Glowing cylinder wall rising from the ground, fading upwards (top can lean out by "lean"). */
      private void wall(float r, float height, float lean, int rgb, float a) {
         if (a < 0.004F || height <= 0.0F || r <= 0.0F) {
            return;
         }
         int n = segments(r);
         int low = col(rgb, a);
         int top = col(rgb, 0.0F);
         float r2 = r + lean;
         float pc = 1.0F;
         float ps = 0.0F;
         for (int i = 1; i <= n; i++) {
            float ang = i * TAU / n;
            float c = cos(ang);
            float s = sin(ang);
            this.out.quad(false, pc * r, 0.03F, ps * r, low, c * r, 0.03F, s * r, low, c * r2, height, s * r2, top, pc * r2, height, ps * r2, top);
            pc = c;
            ps = s;
         }
      }

      /** Filled glow disc on the ground. */
      private void pool(float r, int rgb, float a) {
         this.ring(0.04F, 0.0F, r * 0.45F, rgb, a, a * 0.42F);
         this.ring(0.04F, r * 0.45F, r, rgb, a * 0.42F, 0.0F);
      }

      /** Round glow that always faces the camera. */
      private void orb(float x, float y, float z, float r, int rgb, float a) {
         if (a < 0.004F || r <= 0.0F) {
            return;
         }
         float dx = this.cx - x;
         float dy = this.cy - y;
         float dz = this.cz - z;
         float d = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
         if (d < 0.05F) {
            return;
         }
         float flat = (float)Math.sqrt(dx * dx + dz * dz);
         float rx = flat < 0.001F ? 1.0F : -dz / flat;
         float rz = flat < 0.001F ? 0.0F : dx / flat;
         float ux = dy / d * rz;
         float uy = (dz * rx - dx * rz) / d;
         float uz = -dy / d * rx;
         int n = r > 0.4F ? 20 : 8;
         int core = col(rgb, a);
         int mid = col(rgb, a * 0.36F);
         int edge = col(rgb, 0.0F);
         float k = 0.42F;
         float pc = 1.0F;
         float ps = 0.0F;
         for (int i = 1; i <= n; i++) {
            float ang = i * TAU / n;
            float c = cos(ang);
            float s = sin(ang);
            float ax = (rx * pc + ux * ps) * r;
            float ay = uy * ps * r;
            float az = (rz * pc + uz * ps) * r;
            float bx = (rx * c + ux * s) * r;
            float by = uy * s * r;
            float bz = (rz * c + uz * s) * r;
            this.out.quad(false, x, y, z, core, x + ax * k, y + ay * k, z + az * k, mid, x + bx * k, y + by * k, z + bz * k, mid, x, y, z, core);
            this.out.quad(false, x + ax * k, y + ay * k, z + az * k, mid, x + ax, y + ay, z + az, edge, x + bx, y + by, z + bz, edge, x + bx * k, y + by * k, z + bz * k, mid);
            pc = c;
            ps = s;
         }
      }

      /** Line in 3D that turns its flat side to the camera. Width w1 at the start, w2 at the end. */
      private void beam(float x1, float y1, float z1, float x2, float y2, float z2, float w1, float w2, int rgb, float a1, float a2) {
         if (a1 < 0.004F && a2 < 0.004F) {
            return;
         }
         float dx = x2 - x1;
         float dy = y2 - y1;
         float dz = z2 - z1;
         float vx = this.cx - (x1 + x2) * 0.5F;
         float vy = this.cy - (y1 + y2) * 0.5F;
         float vz = this.cz - (z1 + z2) * 0.5F;
         float nx = dy * vz - dz * vy;
         float ny = dz * vx - dx * vz;
         float nz = dx * vy - dy * vx;
         float len = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
         if (len < 1.0E-5F) {
            return;
         }
         this.strip(x1, y1, z1, x2, y2, z2, nx / len, ny / len, nz / len, w1, w2, rgb, a1, a2);
      }

      /** Line lying flat on the ground at height y. */
      private void groundLine(float x1, float z1, float x2, float z2, float y, float w1, float w2, int rgb, float a1, float a2) {
         float dx = x2 - x1;
         float dz = z2 - z1;
         float len = (float)Math.sqrt(dx * dx + dz * dz);
         if (len < 1.0E-5F || a1 < 0.004F && a2 < 0.004F) {
            return;
         }
         this.strip(x1, y, z1, x2, y, z2, -dz / len, 0.0F, dx / len, w1, w2, rgb, a1, a2);
      }

      private void strip(float x1, float y1, float z1, float x2, float y2, float z2, float nx, float ny, float nz,
                         float w1, float w2, int rgb, float a1, float a2) {
         int c1 = col(rgb, a1);
         int c2 = col(rgb, a2);
         int none = col(rgb, 0.0F);
         for (int side = -1; side <= 1; side += 2) {
            float s1 = w1 * side;
            float s2 = w2 * side;
            this.out.quad(false, x1, y1, z1, c1, x2, y2, z2, c2, x2 + nx * s2, y2 + ny * s2, z2 + nz * s2, none, x1 + nx * s1, y1 + ny * s1, z1 + nz * s1, none);
         }
      }

      /** Bright burst at the hit spot right at the start. */
      private void flash(float t, float size, int rgb, float length) {
         float k = t / length;
         if (k < 1.0F) {
            float a = (1.0F - k) * (1.0F - k);
            this.orb(0.0F, 0.5F, 0.0F, size * (0.6F + 0.4F * easeOut(k * 2.0F)), rgb, a * 0.8F);
            this.orb(0.0F, 0.5F, 0.0F, size * 0.45F, WHITE, a);
         }
      }

      /** Sparks that jump out in a fan and fall back down. */
      private void sparks(float t, int key, int count, float speed, float lift, float life, float size, int rgb) {
         for (int i = 0; i < count; i++) {
            int k = key + i * 5;
            float myLife = life * (0.55F + 0.45F * this.rnd(k));
            float p = t / myLife;
            if (p >= 1.0F) {
               continue;
            }
            float ang = (i + this.rnd(k + 1)) * TAU / count;
            float sp = speed * (0.45F + 0.55F * this.rnd(k + 2));
            float up = lift * (0.45F + 0.55F * this.rnd(k + 3));
            float d = sp * (1.0F - (float)Math.exp(-3.0F * t)) / 3.0F * 1.6F;
            float h = Math.max(0.06F, 0.25F + up * t - 7.0F * t * t);
            float tb = Math.max(0.0F, t - 0.05F);
            float db = sp * (1.0F - (float)Math.exp(-3.0F * tb)) / 3.0F * 1.6F;
            float hb = Math.max(0.06F, 0.25F + up * tb - 7.0F * tb * tb);
            float a = 1.0F - p * p;
            float c = cos(ang);
            float s = sin(ang);
            this.beam(c * db, hb, s * db, c * d, h, s * d, size * 0.3F, size, rgb, 0.0F, a);
            this.orb(c * d, h, s * d, size * 2.6F, rgb, a * 0.75F);
            this.orb(c * d, h, s * d, size * 1.1F, WHITE, a);
         }
      }

      // ---- effects ----

      private void twinWave(float t) {
         this.flash(t, 1.7F, this.second, 0.22F);
         for (int i = 0; i < 2; i++) {
            float k = ramp(t, i * 0.13F, i * 0.13F + 0.8F);
            if (k <= 0.0F || k >= 1.0F) {
               continue;
            }
            float r = 0.35F + (i == 0 ? 5.6F : 3.9F) * easeOut(k);
            float a = (1.0F - k) * (i == 0 ? 1.0F : 0.7F);
            int rgb = i == 0 ? this.second : this.main;
            this.wave(r, 0.5F + 1.3F * (1.0F - k), rgb, a);
            this.wall(r, 0.25F + 1.15F * (1.0F - k), 0.25F, rgb, a * 0.55F);
         }
         this.pool(2.4F, this.second, 0.5F * (1.0F - ramp(t, 0.0F, 0.45F)));
      }

      private void circle(float t) {
         float r = 2.7F * easeOut(t / 0.35F);
         float a = clamp(t / 0.06F) * (1.0F - ramp(t, 1.0F, 1.6F));
         this.flash(t, 1.6F, this.second, 0.18F);
         this.pool(r, this.main, 0.22F * a);
         this.ring(0.05F, r - 0.22F, r, this.main, 0.0F, 0.85F * a);
         this.ring(0.05F, r, r + 0.22F, this.main, 0.85F * a, 0.0F);
         this.ring(0.06F, r - 0.05F, r + 0.05F, this.second, a, a);
         this.ring(0.06F, r * 0.55F - 0.03F, r * 0.55F + 0.03F, this.second, 0.5F * a, 0.5F * a);
         this.wall(r, 0.45F + 0.15F * sin(t * 6.0F), 0.0F, this.main, 0.35F * a);
         float k = ramp(t, 0.05F, 0.9F);
         if (k > 0.0F && k < 1.0F) {
            this.wave(0.4F + 4.4F * easeOut(k), 0.4F + 0.8F * (1.0F - k), this.second, 1.0F - k);
         }
      }

      private void meteor(float t) {
         float dir = this.rnd(1) * TAU;
         float dx = cos(dir) * 0.34F;
         float dz = sin(dir) * 0.34F;
         float tail = 1.0F - ramp(t, 0.05F, 0.55F);
         float head = 7.0F * easeOut(ramp(t, 0.06F, 0.6F));
         if (tail > 0.0F) {
            this.beam(dx * head, head, dz * head, dx * 13.0F, 13.0F, dz * 13.0F, 0.95F * tail, 0.1F, this.main, 0.75F * tail, 0.0F);
            this.beam(dx * head, head, dz * head, dx * 11.0F, 11.0F, dz * 11.0F, 0.42F * tail, 0.04F, this.second, tail, 0.0F);
            this.beam(dx * head, head, dz * head, dx * 8.5F, 8.5F, dz * 8.5F, 0.16F * tail, 0.02F, WHITE, tail, 0.0F);
         }
         this.flash(t, 2.3F, this.main, 0.3F);
         float k = ramp(t, 0.0F, 0.7F);
         if (k < 1.0F) {
            float r = 0.4F + 4.3F * easeOut(k);
            this.wave(r, 1.3F * (1.0F - k) + 0.3F, this.main, 1.0F - k);
            this.wall(r, 1.3F * (1.0F - k) + 0.1F, 0.4F, this.main, 0.6F * (1.0F - k));
         }
         float glow = 1.0F - ramp(t, 0.25F, 1.45F);
         this.pool(2.1F, this.main, 0.75F * glow);
         this.pool(1.0F, this.second, 0.65F * glow * glow);
         this.sparks(t, 40, 22, 5.2F, 5.4F, 1.35F, 0.055F, this.second);
      }

      /** Jagged lightning line from one point to another in "parts" steps. */
      private void bolt(int key, float x0, float y0, float z0, float x1, float y1, float z1, int parts, float jitter, float width, float a) {
         float px = x0;
         float py = y0;
         float pz = z0;
         for (int i = 1; i <= parts; i++) {
            float f = (float)i / parts;
            float j = i == parts ? 0.0F : jitter;
            float nx = x0 + (x1 - x0) * f + (this.rnd(key + i * 3) - 0.5F) * j;
            float ny = y0 + (y1 - y0) * f + (this.rnd(key + i * 3 + 1) - 0.5F) * j * 0.5F;
            float nz = z0 + (z1 - z0) * f + (this.rnd(key + i * 3 + 2) - 0.5F) * j;
            ny = Math.max(0.06F, ny);
            this.beam(px, py, pz, nx, ny, nz, width * 4.5F, width * 4.5F, this.main, a * 0.4F, a * 0.4F);
            this.beam(px, py, pz, nx, ny, nz, width * 1.6F, width * 1.6F, this.second, a, a);
            this.beam(px, py, pz, nx, ny, nz, width * 0.7F, width * 0.7F, WHITE, a, a);
            px = nx;
            py = ny;
            pz = nz;
         }
      }

      private void thunder(float t) {
         int frame = (int)(t / 0.055F);
         float sky = 1.0F - ramp(t, 0.12F, 0.5F);
         this.flash(t, 2.4F, this.main, 0.25F);
         this.pool(3.0F, this.main, 0.8F * (1.0F - ramp(t, 0.05F, 0.7F)));
         if (sky > 0.0F) {
            float flicker = 0.65F + 0.35F * this.rnd(900 + frame);
            this.bolt(1000 + frame * 97, 0.0F, 0.0F, 0.0F, (this.rnd(5) - 0.5F) * 3.0F, 15.0F, (this.rnd(6) - 0.5F) * 3.0F, 13, 1.3F, 0.085F, sky * flicker);
            if (frame % 2 == 0) {
               this.bolt(3000 + frame * 97, 0.0F, 0.0F, 0.0F, (this.rnd(7) - 0.5F) * 6.0F, 13.0F, (this.rnd(8) - 0.5F) * 6.0F, 12, 1.5F, 0.05F, sky * 0.8F);
            }
         }
         float ground = 1.0F - ramp(t, 0.25F, 0.72F);
         for (int i = 0; i < 9; i++) {
            float ang = (i + this.rnd(60 + i) * 0.7F) * TAU / 9.0F;
            float reach = (2.0F + 2.2F * this.rnd(70 + i)) * easeOut(t / 0.16F);
            float h = 0.1F + 0.5F * this.rnd(80 + i + frame * 11);
            this.bolt(5000 + i * 61 + frame * 131, cos(ang) * 0.3F, 0.1F, sin(ang) * 0.3F, cos(ang) * reach, h, sin(ang) * reach,
               6, 0.6F, 0.035F, ground * (0.6F + 0.4F * this.rnd(90 + i + frame * 7)));
         }
         float k = ramp(t, 0.0F, 0.45F);
         if (k < 1.0F) {
            this.wave(0.4F + 4.0F * easeOut(k), 0.9F * (1.0F - k) + 0.2F, this.main, 0.8F * (1.0F - k));
         }
      }

      private void cracks(float t) {
         this.flash(t, 1.9F, this.main, 0.24F);
         float grow = easeOut(t / 0.32F);
         float fade = 1.0F - ramp(t, 1.15F, 2.0F);
         float pulse = 0.82F + 0.18F * sin(t * 9.0F);
         this.pool(1.7F, this.main, 0.8F * fade * pulse);
         for (int i = 0; i < 9; i++) {
            float ang = (i + 0.7F * this.rnd(100 + i)) * TAU / 9.0F;
            this.crack(200 + i * 41, cos(ang) * 0.15F, sin(ang) * 0.15F, ang, 3.0F + 1.9F * this.rnd(110 + i), grow, 0.15F, fade * pulse, t, true);
         }
         float k = ramp(t, 0.0F, 0.5F);
         if (k < 1.0F) {
            this.wave(0.4F + 4.6F * easeOut(k), 1.0F * (1.0F - k) + 0.2F, this.second, 0.65F * (1.0F - k));
         }
         this.sparks(t, 700, 12, 2.6F, 4.4F, 0.95F, 0.05F, this.second);
      }

      private void crack(int key, float x, float z, float ang, float length, float grow, float width, float a, float t, boolean branches) {
         int parts = branches ? 7 : 4;
         float step = length / parts;
         for (int i = 0; i < parts; i++) {
            float f = clamp(grow * parts - i);
            if (f <= 0.0F) {
               return;
            }
            ang += (this.rnd(key + i) - 0.5F) * 1.15F;
            float nx = x + cos(ang) * step * f;
            float nz = z + sin(ang) * step * f;
            float w1 = width * (1.0F - (float)i / parts);
            float w2 = width * (1.0F - (i + f) / parts);
            this.groundLine(x, z, nx, nz, 0.05F, w1 * 3.4F, w2 * 3.4F, this.main, a * 0.55F, a * 0.55F);
            this.groundLine(x, z, nx, nz, 0.055F, w1, w2, this.second, a, a);
            this.groundLine(x, z, nx, nz, 0.06F, w1 * 0.45F, w2 * 0.45F, WHITE, a * 0.9F, a * 0.9F);
            float h = (0.35F + 0.75F * this.rnd(key + 20 + i)) * (1.0F - (float)i / parts) * (0.8F + 0.2F * sin(t * 7.0F + i));
            int low = col(this.main, a * 0.42F);
            int top = col(this.main, 0.0F);
            this.out.quad(false, x, 0.04F, z, low, nx, 0.04F, nz, low, nx, h * 0.85F, nz, top, x, h, z, top);
            if (branches && (i == 2 || i == 4)) {
               this.crack(key + 9 + i * 3, nx, nz, ang + (this.rnd(key + 30 + i) > 0.5F ? 0.9F : -0.9F), length * 0.32F, clamp(grow * 1.6F - 0.6F), w2 * 0.7F, a, t, false);
            }
            x = nx;
            z = nz;
         }
      }

      private void runes(float t) {
         float open = overshoot(t / 0.32F);
         float end = ramp(t, 1.45F, 1.9F);
         float a = clamp(t / 0.1F) * (1.0F - end);
         float r = 3.1F * open * (1.0F + 0.22F * easeOut(end));
         float spin = t * 0.9F + this.rnd(3) * TAU;
         this.flash(t, 1.8F, this.main, 0.22F);
         this.pool(r * 1.1F, this.main, 0.28F * a);
         this.glowLine(r, 0.06F, a);
         this.glowLine(r * 0.88F, 0.035F, a * 0.8F);
         this.glowLine(r * 0.44F, 0.04F, a * 0.9F);
         this.star(r * 0.88F, spin, 3, 1, a);
         this.star(r * 0.88F, spin + (float)(Math.PI / 3), 3, 1, a);
         this.star(r * 0.44F, -spin * 1.7F, 4, 1, a * 0.85F);
         int ticks = 24;
         for (int i = 0; i < ticks; i++) {
            float ang = -spin * 0.6F + i * TAU / ticks;
            boolean big = i % 3 == 0;
            float w = big ? 0.055F : 0.03F;
            float r1 = r * (big ? 0.89F : 0.92F);
            float r2 = r * (big ? 0.99F : 0.96F);
            this.groundLine(cos(ang) * r1, sin(ang) * r1, cos(ang) * r2, sin(ang) * r2, 0.06F, w, w, this.second, a, a);
         }
         for (int i = 0; i < 6; i++) {
            float ang = spin + i * TAU / 6.0F;
            this.orb(cos(ang) * r * 0.88F, 0.12F, sin(ang) * r * 0.88F, 0.3F, this.main, a * 0.9F);
            this.orb(cos(ang) * r * 0.88F, 0.12F, sin(ang) * r * 0.88F, 0.12F, WHITE, a);
         }
         this.wall(r, 0.75F + 0.3F * sin(t * 5.0F), 0.0F, this.main, 0.42F * a);
         for (int i = 0; i < 20; i++) {
            float rise = (t * (0.45F + 0.3F * this.rnd(300 + i)) + this.rnd(320 + i)) % 1.0F;
            float ang = this.rnd(340 + i) * TAU;
            float d = r * (0.25F + 0.7F * this.rnd(360 + i));
            this.orb(cos(ang) * d, 0.1F + rise * 2.3F, sin(ang) * d, 0.11F, this.second, sin(rise * (float)Math.PI) * a);
         }
         if (end > 0.0F && end < 1.0F) {
            this.wave(3.1F + 1.6F * easeOut(end), 0.9F * (1.0F - end) + 0.1F, this.main, 0.9F * (1.0F - end));
         }
      }

      private void glowLine(float r, float half, float a) {
         this.line(0.05F, r, half * 3.2F, this.main, a * 0.55F);
         this.line(0.06F, r, half, this.second, a);
      }

      private void star(float r, float turn, int points, int skip, float a) {
         for (int i = 0; i < points; i++) {
            float a1 = turn + i * TAU / points;
            float a2 = turn + (i + skip) * TAU / points;
            float x1 = cos(a1) * r;
            float z1 = sin(a1) * r;
            float x2 = cos(a2) * r;
            float z2 = sin(a2) * r;
            this.groundLine(x1, z1, x2, z2, 0.055F, 0.15F, 0.15F, this.main, a * 0.5F, a * 0.5F);
            this.groundLine(x1, z1, x2, z2, 0.06F, 0.045F, 0.045F, this.second, a, a);
         }
      }

      private void blackHole(float t) {
         float y = 1.15F;
         float pull = ramp(t, 0.0F, 0.85F);
         float pop = ramp(t, 0.85F, 0.97F);
         if (pop < 1.0F) {
            float r = 0.62F * overshoot(t / 0.3F) * (1.0F - pop);
            float a = clamp(t / 0.08F) * (1.0F - pop * 0.3F);
            this.holeY = y;
            this.holeR = r;
            this.halo(y, r * 0.97F, r * 3.4F, this.main, 0.6F * a);
            this.ball(y, r);
            for (int i = 0; i < 34; i++) {
               float p = (t * (0.95F + 0.6F * this.rnd(400 + i)) + this.rnd(440 + i)) % 1.0F;
               float d = r + (1.0F - p) * (1.0F - p) * 3.4F;
               float pb = Math.max(0.0F, p - 0.07F);
               float db = r + (1.0F - pb) * (1.0F - pb) * 3.4F;
               float ang = this.rnd(480 + i) * TAU + p * p * 5.0F;
               float angB = ang - 0.38F;
               float h = y + (this.rnd(520 + i) - 0.5F) * 2.2F * (1.0F - p);
               float al = Math.min(1.0F, p * 4.0F) * a * (1.0F - pop);
               al *= this.visible(cos(ang) * d, h, sin(ang) * d);
               this.beam(cos(angB) * db, h, sin(angB) * db, cos(ang) * d, h, sin(ang) * d, 0.015F, 0.05F, i % 3 == 0 ? this.second : this.main, 0.0F, al);
            }
            this.disk(y, r * 1.15F, r * 2.7F, t, a * (1.0F - pop));
            this.pool(2.6F * (1.0F - 0.5F * pull), this.main, 0.45F * a * (1.0F - pop));
            float in = t / 0.42F % 1.0F;
            this.line(0.06F, 3.4F * (1.0F - in) + 0.2F, 0.12F, this.main, 0.8F * in * (1.0F - pop));
         }
         float after = t - 0.95F;
         if (after > 0.0F) {
            float k = clamp(after / 0.72F);
            float left = 1.0F - k;
            if (after < 0.25F) {
               float f = 1.0F - after / 0.25F;
               this.orb(0.0F, y, 0.0F, 2.9F, this.main, f * f);
               this.orb(0.0F, y, 0.0F, 1.3F, WHITE, f);
            }
            float r = 0.3F + 5.2F * easeOut(k);
            this.tilted(y, r, 0.35F, -0.25F, 0.16F, this.second, left);
            this.tilted(y, r * 0.8F, -0.6F, 0.4F, 0.12F, this.main, left * 0.8F);
            this.wave(r * 0.9F, 1.1F * left + 0.2F, this.main, 0.9F * left);
            for (int i = 0; i < 18; i++) {
               float ang = i * TAU / 18.0F + this.rnd(600 + i) * 0.3F;
               float pitch = (this.rnd(620 + i) - 0.45F) * 1.5F;
               float d = 4.2F * easeOut(k) * (0.6F + 0.4F * this.rnd(640 + i));
               float cp = cos(pitch);
               this.beam(cos(ang) * cp * d * 0.72F, Math.max(0.1F, y + sin(pitch) * d * 0.72F), sin(ang) * cp * d * 0.72F,
                  cos(ang) * cp * d, Math.max(0.1F, y + sin(pitch) * d), sin(ang) * cp * d, 0.01F, 0.06F, this.second, 0.0F, left);
            }
         }
      }

      /** 0 when the point sits behind the black ball (seen from the camera), 1 when it is free. */
      private float visible(float x, float y, float z) {
         float dx = x - this.cx;
         float dy = y - this.cy;
         float dz = z - this.cz;
         float d = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
         float along = (-this.cx * dx + (this.holeY - this.cy) * dy - this.cz * dz) / d;
         if (along <= 0.0F || along >= d) {
            return 1.0F;
         }
         float px = this.cx + dx / d * along;
         float py = this.cy + dy / d * along - this.holeY;
         float pz = this.cz + dz / d * along;
         return clamp(((float)Math.sqrt(px * px + py * py + pz * pz) / this.holeR - 0.9F) / 0.2F);
      }

      /** Camera-facing glow ring around the ball. */
      private void halo(float y, float r1, float r2, int rgb, float a) {
         float dy = this.cy - y;
         float d = (float)Math.sqrt(this.cx * this.cx + dy * dy + this.cz * this.cz);
         float flat = (float)Math.sqrt(this.cx * this.cx + this.cz * this.cz);
         if (flat < 0.001F || r1 <= 0.0F) {
            return;
         }
         float rx = -this.cz / flat;
         float rz = this.cx / flat;
         float ux = dy / d * rz;
         float uy = (this.cz * rx - this.cx * rz) / d;
         float uz = -dy / d * rx;
         int n = 40;
         float rm = r1 + (r2 - r1) * 0.3F;
         float[] radii = {r1, rm, r2};
         int[] cols = {col(rgb, a), col(rgb, a * 0.35F), col(rgb, 0.0F)};
         for (int i = 0; i < n; i++) {
            float a0 = i * TAU / n;
            float a1 = (i + 1) * TAU / n;
            float x0 = rx * cos(a0) + ux * sin(a0);
            float y0 = uy * sin(a0);
            float z0 = rz * cos(a0) + uz * sin(a0);
            float x1 = rx * cos(a1) + ux * sin(a1);
            float y1 = uy * sin(a1);
            float z1 = rz * cos(a1) + uz * sin(a1);
            for (int j = 0; j < 2; j++) {
               float ra = radii[j];
               float rb = radii[j + 1];
               this.out.quad(false, x0 * ra, y + y0 * ra, z0 * ra, cols[j], x1 * ra, y + y1 * ra, z1 * ra, cols[j],
                  x1 * rb, y + y1 * rb, z1 * rb, cols[j + 1], x0 * rb, y + y0 * rb, z0 * rb, cols[j + 1]);
            }
         }
      }

      /** The black ball itself (solid). */
      private void ball(float y, float r) {
         if (r < 0.02F) {
            return;
         }
         int around = 20;
         int rows = 10;
         int black = 0xFF05010A;
         for (int i = 0; i < rows; i++) {
            float p0 = (float)Math.PI * ((float)i / rows - 0.5F);
            float p1 = (float)Math.PI * ((float)(i + 1) / rows - 0.5F);
            for (int j = 0; j < around; j++) {
               float a0 = j * TAU / around;
               float a1 = (j + 1) * TAU / around;
               this.out.quad(true, cos(a0) * cos(p0) * r, y + sin(p0) * r, sin(a0) * cos(p0) * r, black,
                  cos(a1) * cos(p0) * r, y + sin(p0) * r, sin(a1) * cos(p0) * r, black,
                  cos(a1) * cos(p1) * r, y + sin(p1) * r, sin(a1) * cos(p1) * r, black,
                  cos(a0) * cos(p1) * r, y + sin(p1) * r, sin(a0) * cos(p1) * r, black);
            }
         }
      }

      /** Swirling ring of light around the ball, slightly tipped. */
      private void disk(float y, float r1, float r2, float t, float a) {
         int n = 48;
         float rm = r1 + (r2 - r1) * 0.3F;
         for (int band = 0; band < 2; band++) {
            float ra = band == 0 ? r1 : rm;
            float rb = band == 0 ? rm : r2;
            for (int i = 0; i < n; i++) {
               float a0 = i * TAU / n;
               float a1 = (i + 1) * TAU / n;
               float k0 = a * (0.55F + 0.45F * sin(a0 * 2.0F - t * 11.0F)) * this.visible(cos(a0) * rm, y + sin(a0) * rm * 0.3F, sin(a0) * rm);
               float k1 = a * (0.55F + 0.45F * sin(a1 * 2.0F - t * 11.0F)) * this.visible(cos(a1) * rm, y + sin(a1) * rm * 0.3F, sin(a1) * rm);
               int in0 = band == 0 ? col(WHITE, k0 * 0.2F) : col(this.second, k0);
               int in1 = band == 0 ? col(WHITE, k1 * 0.2F) : col(this.second, k1);
               int out0 = band == 0 ? col(this.second, k0) : col(this.main, 0.0F);
               int out1 = band == 0 ? col(this.second, k1) : col(this.main, 0.0F);
               this.out.quad(false, cos(a0) * ra, y + sin(a0) * ra * 0.3F, sin(a0) * ra, in0,
                  cos(a1) * ra, y + sin(a1) * ra * 0.3F, sin(a1) * ra, in1,
                  cos(a1) * rb, y + sin(a1) * rb * 0.3F, sin(a1) * rb, out1,
                  cos(a0) * rb, y + sin(a0) * rb * 0.3F, sin(a0) * rb, out0);
            }
         }
      }

      /** Thin ring at height y, tipped by tx/tz. */
      private void tilted(float y, float r, float tx, float tz, float width, int rgb, float a) {
         int n = segments(r);
         int none = col(rgb, 0.0F);
         int c = col(rgb, a);
         for (int i = 0; i < n; i++) {
            float a0 = i * TAU / n;
            float a1 = (i + 1) * TAU / n;
            for (int side = -1; side <= 1; side += 2) {
               float r2 = r + width * side;
               this.out.quad(false, cos(a0) * r, y + (cos(a0) * tx + sin(a0) * tz) * r, sin(a0) * r, c,
                  cos(a1) * r, y + (cos(a1) * tx + sin(a1) * tz) * r, sin(a1) * r, c,
                  cos(a1) * r2, y + (cos(a1) * tx + sin(a1) * tz) * r2, sin(a1) * r2, none,
                  cos(a0) * r2, y + (cos(a0) * tx + sin(a0) * tz) * r2, sin(a0) * r2, none);
            }
         }
      }

      private void crystals(float t) {
         this.flash(t, 1.9F, this.main, 0.24F);
         float fade = 1.0F - ramp(t, 1.35F, 1.8F);
         this.pool(3.3F, this.main, 0.55F * fade * clamp(t / 0.12F));
         float k = ramp(t, 0.0F, 0.55F);
         if (k < 1.0F) {
            this.wave(0.4F + 4.4F * easeOut(k), 1.0F * (1.0F - k) + 0.2F, this.second, 0.9F * (1.0F - k));
         }
         for (int i = 0; i < 22; i++) {
            boolean outer = i >= 8;
            int count = outer ? 14 : 8;
            float ang = (i + 0.55F * this.rnd(700 + i)) * TAU / count + (outer ? 0.2F : 0.0F);
            float d = outer ? 2.35F + 0.7F * this.rnd(730 + i) : 1.2F + 0.35F * this.rnd(730 + i);
            float delay = (outer ? 0.12F : 0.03F) + 0.06F * this.rnd(760 + i);
            if (t < delay) {
               continue;
            }
            float g = overshoot(ramp(t, delay, delay + 0.2F));
            float h = (outer ? 1.35F : 0.85F) * (0.65F + 0.6F * this.rnd(790 + i)) * g;
            float w = (outer ? 0.2F : 0.15F) * (0.8F + 0.5F * this.rnd(820 + i)) * Math.min(1.0F, g);
            float lean = 0.42F + 0.25F * this.rnd(850 + i);
            this.shard(cos(ang) * d, sin(ang) * d, ang, h, w, lean, fade);
         }
         for (int i = 0; i < 16; i++) {
            float p = ramp(t, 0.1F + 0.25F * this.rnd(880 + i), 1.1F + 0.6F * this.rnd(880 + i));
            float ang = this.rnd(900 + i) * TAU;
            float d = 0.8F + 2.4F * this.rnd(920 + i);
            this.orb(cos(ang + p) * d, 0.3F + 1.9F * p, sin(ang + p) * d, 0.09F, this.second, sin(p * (float)Math.PI));
         }
      }

      /** One ice crystal: a four-sided spike leaning outwards. */
      private void shard(float x, float z, float ang, float h, float w, float lean, float a) {
         float c = cos(ang);
         float s = sin(ang);
         float mx = x + c * h * lean * 0.6F;
         float mz = z + s * h * lean * 0.6F;
         float tx = x + c * h * lean;
         float tz = z + s * h * lean;
         float my = h * 0.6F;
         for (int i = 0; i < 4; i++) {
            float a0 = ang + i * TAU / 4.0F;
            float a1 = a0 + (float)(Math.PI / 2);
            float shade = i == 0 ? 0.35F : (i == 1 ? 0.62F : (i == 2 ? 0.95F : 0.75F));
            int low = mix(mix(this.main, 0x0A1A38, 0.35F), this.second, shade * 0.3F);
            int mid = mix(this.main, this.second, shade);
            float bw = w * 0.75F;
            this.out.quad(true, x + cos(a0) * bw, 0.0F, z + sin(a0) * bw, col(low, a * 0.9F),
               x + cos(a1) * bw, 0.0F, z + sin(a1) * bw, col(low, a * 0.9F),
               mx + cos(a1) * w, my, mz + sin(a1) * w, col(mid, a * 0.9F),
               mx + cos(a0) * w, my, mz + sin(a0) * w, col(mid, a * 0.9F));
            this.out.quad(true, mx + cos(a0) * w, my, mz + sin(a0) * w, col(mid, a * 0.9F),
               mx + cos(a1) * w, my, mz + sin(a1) * w, col(mid, a * 0.9F),
               tx, h, tz, col(WHITE, a), tx, h, tz, col(WHITE, a));
            this.beam(mx + cos(a0) * w, my, mz + sin(a0) * w, tx, h, tz, 0.03F, 0.02F, this.second, a * 0.7F, a * 0.7F);
         }
         this.orb(tx, h, tz, 0.22F, this.second, a * 0.5F);
      }

      private void blades(float t) {
         this.flash(t, 1.5F, this.main, 0.2F);
         float base = this.rnd(1) * TAU;
         this.slash(t, 0.85F, base, 2.5F, 1.2F);
         this.slash(t - 0.09F, -0.8F, base + 0.5F, 2.6F, 1.2F);
         this.slash(t - 0.18F, 0.12F, base + 2.6F, 3.4F, 0.9F);
         float k = ramp(t, 0.2F, 0.65F);
         if (k > 0.0F && k < 1.0F) {
            this.wave(0.5F + 3.4F * easeOut(k), 0.7F * (1.0F - k) + 0.15F, this.main, 0.75F * (1.0F - k));
         }
         this.sparks(t, 950, 14, 5.5F, 2.8F, 0.6F, 0.04F, this.second);
      }

      /** One curved sword cut: a crescent that sweeps around, tilted by "roll", turned by "yaw". */
      private void slash(float t, float roll, float yaw, float radius, float height) {
         if (t <= 0.0F || t > 0.42F) {
            return;
         }
         float front = easeOut(t / 0.15F);
         float back = easeOut(ramp(t, 0.06F, 0.42F));
         float a = 1.0F - ramp(t, 0.16F, 0.42F);
         float arc = 4.6F;
         int n = 30;
         float from = -arc * 0.5F + arc * back * 0.85F;
         float to = -arc * 0.5F + arc * front;
         float cr = cos(roll);
         float sr = sin(roll);
         float cy = cos(yaw);
         float sy = sin(yaw);
         float[] prev = null;
         for (int i = 0; i <= n; i++) {
            float f = (float)i / n;
            float ang = from + (to - from) * f;
            float thick = (float)Math.pow(sin(f * (float)Math.PI), 0.7) * 1.2F;
            float[] p = new float[9];
            for (int j = 0; j < 3; j++) {
               float r = j == 0 ? radius - thick : (j == 1 ? radius - thick * 0.12F : radius + thick * 0.1F);
               float lx = cos(ang) * r;
               float lz = sin(ang) * r;
               float up = lz * sr;
               float lz2 = lz * cr;
               p[j * 3] = lx * cy - lz2 * sy;
               p[j * 3 + 1] = height + up;
               p[j * 3 + 2] = lx * sy + lz2 * cy;
            }
            if (prev != null) {
               float k = a * (0.35F + 0.65F * f);
               int none = col(this.main, 0.0F);
               int edge = col(mix(this.second, WHITE, 0.6F), k * 1.3F);
               int body = col(this.main, k * 0.85F);
               float m = 0.55F;
               float[] pm = {prev[0] + (prev[3] - prev[0]) * m, prev[1] + (prev[4] - prev[1]) * m, prev[2] + (prev[5] - prev[2]) * m};
               float[] cm = {p[0] + (p[3] - p[0]) * m, p[1] + (p[4] - p[1]) * m, p[2] + (p[5] - p[2]) * m};
               this.out.quad(false, prev[0], prev[1], prev[2], none, p[0], p[1], p[2], none, cm[0], cm[1], cm[2], body, pm[0], pm[1], pm[2], body);
               this.out.quad(false, pm[0], pm[1], pm[2], body, cm[0], cm[1], cm[2], body, p[3], p[4], p[5], edge, prev[3], prev[4], prev[5], edge);
               this.out.quad(false, prev[3], prev[4], prev[5], edge, p[3], p[4], p[5], edge, p[6], p[7], p[8], none, prev[6], prev[7], prev[8], none);
            }
            prev = p;
         }
      }

      private void wind(float t) {
         float fade = 1.0F - ramp(t, 0.6F, 1.2F);
         float k = ramp(t, 0.0F, 0.7F);
         if (k < 1.0F) {
            this.wave(0.4F + 4.6F * easeOut(k), 1.6F * (1.0F - k) + 0.3F, this.main, 0.8F * (1.0F - k));
         }
         this.flash(t, 1.4F, this.second, 0.18F);
         for (int i = 0; i < 6; i++) {
            float start = i * TAU / 6.0F + this.rnd(3) * TAU;
            float grow = easeOut(t / 0.75F) * (1.0F - 0.12F * (i % 3));
            int n = 26;
            float px = 0.0F;
            float py = 0.0F;
            float pz = 0.0F;
            float pw = 0.0F;
            float pa = 0.0F;
            for (int j = 0; j <= n; j++) {
               float f = (float)j / n;
               float g = grow * (0.35F + 0.65F * f);
               float ang = start + g * 5.4F + t * 2.2F;
               float r = 0.7F + 2.3F * g;
               float h = 0.12F + 2.7F * g * g * (0.7F + 0.3F * (i % 2));
               float x = cos(ang) * r;
               float z = sin(ang) * r;
               float w = sin(f * (float)Math.PI) * 0.2F;
               float al = fade * sin(f * (float)Math.PI) * 0.8F;
               if (j > 0) {
                  this.beam(px, py, pz, x, h, z, pw, w, this.main, pa * 0.7F, al * 0.7F);
                  this.beam(px, py, pz, x, h, z, pw * 0.3F, w * 0.3F, WHITE, pa, al);
               }
               px = x;
               py = h;
               pz = z;
               pw = w;
               pa = al;
            }
         }
      }

      private void nova(float t) {
         float k = clamp(t / 1.05F);
         float left = 1.0F - k;
         float y = 0.9F;
         this.flash(t, 2.6F, this.main, 0.35F);
         float r = 0.3F + 4.0F * easeOut(k);
         this.tilted(y, r, 0.45F, 0.2F, 0.13F, this.main, left);
         this.tilted(y, r * 0.86F, -0.5F, 0.35F, 0.1F, this.second, left * 0.8F);
         this.wave(r * 1.15F, 1.2F * left + 0.2F, this.main, left * 0.9F);
         for (int i = 0; i < 16; i++) {
            float ang = i * TAU / 16.0F + this.rnd(2) * TAU;
            boolean flat = i % 2 == 0;
            float pitch = flat ? 0.16F : 0.75F;
            float tip = (flat ? 5.2F : 3.4F) * easeOut(t / 0.4F);
            float tail = (flat ? 4.6F : 3.2F) * easeOut(ramp(t, 0.12F, 0.8F));
            if (tip <= tail) {
               continue;
            }
            float a = 1.0F - ramp(t, 0.25F, 0.8F);
            float cp = cos(pitch);
            float sp = sin(pitch);
            float mid = (tail + tip) * 0.5F;
            for (int j = 0; j < 2; j++) {
               float w = (j == 0 ? 0.17F : 0.05F) * (flat ? 1.0F : 0.7F);
               int rgb = j == 0 ? this.main : WHITE;
               float al = a * (j == 0 ? 0.8F : 1.0F);
               this.beam(cos(ang) * cp * tail, y + sp * tail, sin(ang) * cp * tail, cos(ang) * cp * mid, y + sp * mid, sin(ang) * cp * mid, 0.01F, w, rgb, 0.0F, al);
               this.beam(cos(ang) * cp * mid, y + sp * mid, sin(ang) * cp * mid, cos(ang) * cp * tip, y + sp * tip, sin(ang) * cp * tip, w, 0.0F, rgb, al, 0.0F);
            }
         }
         for (int i = 0; i < 18; i++) {
            float ang = this.rnd(970 + i) * TAU;
            float pitch = this.rnd(990 + i) * 1.3F;
            float d = 4.0F * easeOut(k) * (0.5F + 0.5F * this.rnd(1010 + i));
            float a = left * (0.6F + 0.4F * sin(t * 30.0F + i * 2.0F));
            this.twinkle(cos(ang) * cos(pitch) * d, y + sin(pitch) * d * 0.8F, sin(ang) * cos(pitch) * d, 0.2F, a);
         }
      }

      /** Small four-point star. */
      private void twinkle(float x, float y, float z, float size, float a) {
         float dx = this.cx - x;
         float dz = this.cz - z;
         float d = (float)Math.sqrt(dx * dx + dz * dz);
         if (d < 0.001F) {
            return;
         }
         float sx = -dz / d * size;
         float sz = dx / d * size;
         this.beam(x, y, z, x + sx, y, z + sz, size * 0.2F, 0.0F, this.second, a, 0.0F);
         this.beam(x, y, z, x - sx, y, z - sz, size * 0.2F, 0.0F, this.second, a, 0.0F);
         this.beam(x, y, z, x, y + size, z, size * 0.2F, 0.0F, this.second, a, 0.0F);
         this.beam(x, y, z, x, y - size, z, size * 0.2F, 0.0F, this.second, a, 0.0F);
         this.orb(x, y, z, size * 0.4F, WHITE, a);
      }
   }
}
