package com.astra.studio.cosmetic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.IntStream;

final class Mold {
   static final int STRIDE = 9;
   private final List<Mold.Quad> quads = new ArrayList<>();
   private final List<Mold.Blob> blobs = new ArrayList<>();
   private String group = "main";
   private Mold.Xf xf = Mold.Xf.NONE;
   private final Integer dye;
   private final Function<Stuff, Stuff> swap;
   int seed = 7;
   private int coarse;
   private static final int BALL = 0;
   private static final int LIMB = 1;
   private static final int BOX = 2;
   private static final int RING = 3;
   static final int ROUND = 0;
   static final int SLIT = 1;
   static final int WIDE = 2;
   static final int DOT = 3;

   Mold coarse(int level) {
      this.coarse = level;
      return this;
   }

   Mold(Integer dye, Function<Stuff, Stuff> swap) {
      this.dye = dye;
      this.swap = swap;
   }

   Integer dye() {
      return this.dye;
   }

   Stuff own(Stuff s) {
      return this.swap == null ? s : this.swap.apply(s);
   }

   Mold group(String name) {
      this.group = name;
      return this;
   }

   String group() {
      return this.group;
   }

   static double[] rot(double rx, double ry, double rz) {
      double a = Math.toRadians(rx);
      double b = Math.toRadians(ry);
      double c = Math.toRadians(rz);
      double ca = Math.cos(a);
      double sa = Math.sin(a);
      double cb = Math.cos(b);
      double sb = Math.sin(b);
      double cc = Math.cos(c);
      double sc = Math.sin(c);
      return new double[]{
         cc * cb, cc * sb * sa - sc * ca, cc * sb * ca + sc * sa, sc * cb, sc * sb * sa + cc * ca, sc * sb * ca - cc * sa, -sb, cb * sa, cb * ca
      };
   }

   Mold at(double x, double y, double z, double rx, double ry, double rz, Runnable r) {
      return this.at(x, y, z, rx, ry, rz, 1.0, 1.0, 1.0, r);
   }

   Mold at(double x, double y, double z, double rx, double ry, double rz, double sx, double sy, double sz, Runnable r) {
      Mold.Xf old = this.xf;
      this.xf = old.then(Mold.Xf.of(x, y, z, rx, ry, rz, sx, sy, sz));
      r.run();
      this.xf = old;
      return this;
   }

   Mold both(Runnable r) {
      r.run();
      return this.at(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, -1.0, 1.0, 1.0, r);
   }

   private void push(Mold.Quad q) {
      for (int i = 0; i < 4; i++) {
         this.xf.point(q.p, i * 3);
         this.xf.normal(q.n, i * 3);
      }

      q.group = this.group;
      this.quads.add(q);
   }

   Mold.Blob blob(Stuff stuff) {
      Mold.Blob b = new Mold.Blob(this.own(stuff));
      this.blobs.add(b);
      return b;
   }

   private static double[][][] thin(double[][][] g) {
      int[] r = every(g.length);
      int[] c = every(g[0].length);
      double[][][] out = new double[r.length][c.length][];

      for (int i = 0; i < r.length; i++) {
         for (int j = 0; j < c.length; j++) {
            out[i][j] = g[r[i]][c[j]];
         }
      }

      return out;
   }

   private static int[] every(int n) {
      if (n < 6) {
         return IntStream.range(0, n).toArray();
      } else {
         int m = (n - 1) / 2;
         int[] r = new int[m + 1];

         for (int i = 0; i <= m; i++) {
            r[i] = (int)Math.round(i * (n - 1.0) / m);
         }

         return r;
      }
   }

   Mold grid(double[][][] g, Stuff stuff, boolean wrap, boolean flip) {
      for (int i = 0; i < this.coarse; i++) {
         g = thin(g);
      }

      Stuff st = this.own(stuff);
      int n = g.length;
      int m = g[0].length;
      double[][][] nor = new double[n][m][];
      double[][] s = new double[n][m];
      double[][] t = new double[n][m];

      for (int i = 0; i < n; i++) {
         for (int j = 0; j < m; j++) {
            double[] a = g[Math.min(n - 1, i + 1)][j];
            double[] b = g[Math.max(0, i - 1)][j];
            double[] c = g[i][j + 1 < m ? j + 1 : (wrap ? 1 : j)];
            double[] d = g[i][j > 0 ? j - 1 : (wrap ? m - 2 : j)];
            double ax = a[0] - b[0];
            double ay = a[1] - b[1];
            double az = a[2] - b[2];
            double bx = c[0] - d[0];
            double by = c[1] - d[1];
            double bz = c[2] - d[2];
            if (Math.abs(bx) + Math.abs(by) + Math.abs(bz) < 1.0E-6) {
               double[][] r = g[i == 0 ? 1 : n - 2];
               c = r[j + 1 < m ? j + 1 : (wrap ? 1 : j)];
               d = r[j > 0 ? j - 1 : (wrap ? m - 2 : j)];
               bx = c[0] - d[0];
               by = c[1] - d[1];
               bz = c[2] - d[2];
            }

            double nx = ay * bz - az * by;
            double ny = az * bx - ax * bz;
            double nz = ax * by - ay * bx;
            double l = Math.max(1.0E-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
            if (flip) {
               l = -l;
            }

            nor[i][j] = new double[]{nx / l, ny / l, nz / l};
            s[i][j] = j == 0 ? 0.0 : s[i][j - 1] + dist(g[i][j], g[i][j - 1]);
            t[i][j] = i == 0 ? 0.0 : t[i - 1][j] + dist(g[i][j], g[i - 1][j]);
         }
      }

      for (int i = 0; i + 1 < n; i++) {
         for (int j = 0; j + 1 < m; j++) {
            Mold.Quad q = new Mold.Quad();
            int[][] o = new int[][]{{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};

            for (int k = 0; k < 4; k++) {
               double[] p = g[o[k][0]][o[k][1]];
               double[] v = nor[o[k][0]][o[k][1]];

               for (int dx = 0; dx < 3; dx++) {
                  q.p[k * 3 + dx] = q.q[k * 3 + dx] = p[dx];
                  q.n[k * 3 + dx] = v[dx];
               }

               q.uv[k * 4] = s[o[k][0]][o[k][1]];
               q.uv[k * 4 + 1] = t[o[k][0]][o[k][1]];
               q.uv[k * 4 + 2] = o[k][1] / (m - 1.0);
               q.uv[k * 4 + 3] = o[k][0] / (n - 1.0);
            }

            if (!(q.side(0, 1) + q.side(2, 3) < 1.0E-6) && !(q.side(1, 2) + q.side(3, 0) < 1.0E-6)) {
               q.surface = px -> st.color(px, this.dye);
               q.glow = st.glow;
               this.push(q);
            }
         }
      }

      return this;
   }

   Mold lathe(Stuff stuff, int seg, double[][] prof, Mold.Bend bend) {
      double[][][] g = new double[prof.length][seg + 1][];

      for (int i = 0; i < prof.length; i++) {
         double e = prof[i].length > 2 ? prof[i][2] : 2.0;

         for (int j = 0; j <= seg; j++) {
            double a = (Math.PI * 2) * j / seg;
            double c = Math.cos(a);
            double s = Math.sin(a);
            double r = prof[i][0];
            if (e != 2.0) {
               r /= Math.pow(Math.pow(Math.abs(c), e) + Math.pow(Math.abs(s), e), 1.0 / e);
            }

            g[i][j] = new double[]{r * c, prof[i][1], r * s};
            if (bend != null) {
               bend.at(g[i][j]);
            }
         }
      }

      return this.grid(g, stuff, true, true);
   }

   Mold lathe(Stuff stuff, int seg, double[][] prof) {
      return this.lathe(stuff, seg, prof, null);
   }

   static double[][] soft(int n, double[]... p) {
      List<double[]> out = new ArrayList<>();

      for (int i = 0; i + 1 < p.length; i++) {
         double[] a = p[Math.max(0, i - 1)];
         double[] b = p[i];
         double[] c = p[i + 1];
         double[] d = p[Math.min(p.length - 1, i + 2)];

         for (int q = 0; q < n; q++) {
            out.add(cubic(a, b, c, d, (double)q / n));
         }
      }

      out.add(p[p.length - 1]);
      return out.toArray(new double[0][]);
   }

   private static double[] cubic(double[] a, double[] b, double[] c, double[] d, double t) {
      double[] r = new double[b.length];
      double u2 = t * t;
      double u3 = u2 * t;

      for (int k = 0; k < r.length; k++) {
         r[k] = 0.5 * (2.0 * b[k] + (c[k] - a[k]) * t + (2.0 * a[k] - 5.0 * b[k] + 4.0 * c[k] - d[k]) * u2 + (3.0 * b[k] - a[k] - 3.0 * c[k] + d[k]) * u3);
      }

      return r;
   }

   Mold tube(Stuff stuff, int seg, int sides, double flat, double[]... line) {
      double[][] c = soft(Math.max(1, seg / (line.length - 1)), line);
      int n = c.length;
      double[][][] g = new double[n + 2][sides + 1][];
      double[] ref = new double[]{0.0, 0.0, 1.0};

      for (int i = 0; i < n; i++) {
         double[] a = c[Math.max(0, i - 1)];
         double[] b = c[Math.min(n - 1, i + 1)];
         double[] d = unit(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
         if (i == 0 && Math.abs(d[2]) > 0.9) {
            ref = new double[]{1.0, 0.0, 0.0};
         }

         double[] u = cross(d, ref);
         u = unit(u[0], u[1], u[2]);
         double[] w = cross(u, d);
         ref = w;

         for (int j = 0; j <= sides; j++) {
            double o = (Math.PI * 2) * j / sides;
            double r = Math.max(0.001, c[i][3]);
            double x = Math.cos(o) * r;
            double y = Math.sin(o) * r * flat;
            g[i + 1][j] = new double[]{c[i][0] + u[0] * x + w[0] * y, c[i][1] + u[1] * x + w[1] * y, c[i][2] + u[2] * x + w[2] * y};
            if (i == 0) {
               g[0][j] = new double[]{c[0][0] - d[0] * r * 0.5, c[0][1] - d[1] * r * 0.5, c[0][2] - d[2] * r * 0.5};
            }

            if (i == n - 1) {
               g[n + 1][j] = new double[]{c[i][0] + d[0] * r * 0.5, c[i][1] + d[1] * r * 0.5, c[i][2] + d[2] * r * 0.5};
            }
         }
      }

      return this.grid(g, stuff, true, false);
   }

   Mold brick(Stuff stuff, double x, double y, double z, double w, double h, double d, double r) {
      Stuff st = this.own(stuff);
      double[] lo = new double[]{x, y, z};
      double[] hi = new double[]{x + w, y + h, z + d};
      double rr = Math.min(r, Math.min(w, Math.min(h, d)) * 0.49);
      BiFunction<int[], Integer, double[]> at = (s, ax) -> {
         double[] p = new double[6];

         for (int ix = 0; ix < 3; ix++) {
            double in = ix == ax ? 0.0 : rr;
            p[ix] = s[ix] > 0 ? hi[ix] - in : lo[ix] + in;
         }

         p[3 + ax] = s[ax];
         return p;
      };

      for (int ax = 0; ax < 3; ax++) {
         int b = (ax + 1) % 3;
         int c = (ax + 2) % 3;

         for (int s = -1; s <= 1; s += 2) {
            double[][] v = new double[4][];
            int[][] o = new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

            for (int i = 0; i < 4; i++) {
               int[] e = new int[3];
               e[ax] = s;
               e[b] = o[i][0];
               e[c] = o[i][1];
               v[i] = at.apply(e, ax);
            }

            this.flat(st, v);

            for (int s2 = -1; s2 <= 1; s2 += 2) {
               int[] e0 = new int[3];
               int[] e1 = new int[3];
               e0[ax] = e1[ax] = s;
               e0[b] = e1[b] = s2;
               e0[c] = -1;
               e1[c] = 1;
               this.flat(st, new double[][]{at.apply(e0, ax), at.apply(e1, ax), at.apply(e1, b), at.apply(e0, b)});
            }
         }
      }

      for (int i = 0; i < 8; i++) {
         int[] e = new int[]{(i & 1) * 2 - 1, (i >> 1 & 1) * 2 - 1, (i >> 2) * 2 - 1};
         double[] a = at.apply(e, 0);
         double[] b = at.apply(e, 1);
         double[] c = at.apply(e, 2);
         this.flat(st, new double[][]{a, b, c, c});
      }

      return this;
   }

   private void flat(Stuff st, double[][] v) {
      Mold.Quad q = new Mold.Quad();

      for (int k = 0; k < 4; k++) {
         for (int d = 0; d < 3; d++) {
            q.p[k * 3 + d] = q.q[k * 3 + d] = v[k][d];
            q.n[k * 3 + d] = v[k][3 + d];
         }

         plane(q, k, v[0][3] + v[2][3], v[0][4] + v[2][4], v[0][5] + v[2][5]);
      }

      q.surface = p -> st.color(p, this.dye);
      q.glow = st.glow;
      this.push(q);
   }

   private static void plane(Mold.Quad q, int k, double nx, double ny, double nz) {
      double x = q.q[k * 3];
      double y = q.q[k * 3 + 1];
      double z = q.q[k * 3 + 2];
      double ax = Math.abs(nx);
      double ay = Math.abs(ny);
      double az = Math.abs(nz);
      q.uv[k * 4] = ay >= ax && ay >= az ? x : (ax > az ? z : x);
      q.uv[k * 4 + 1] = ay >= ax && ay >= az ? z : y;
   }

   Mold slab(Stuff stuff, double cx, double cy, double z0, double z1, double bulge, double[]... o) {
      return this.slab(stuff, stuff, cx, cy, z0, z1, bulge, o);
   }

   Mold slab(Stuff front, Stuff back, double cx, double cy, double z0, double z1, double bulge, double[]... o) {
      Stuff sf = this.own(front);
      Stuff sb = this.own(back);
      int n = o.length;
      double area = 0.0;

      for (int i = 0; i < n; i++) {
         area += o[i][0] * o[(i + 1) % n][1] - o[(i + 1) % n][0] * o[i][1];
      }

      for (int i = 0; i < n; i++) {
         double[] a = o[i];
         double[] b = o[(i + 1) % n];

         for (int s = -1; s <= 1; s += 2) {
            double z = s < 0 ? z0 : z1;
            double zc = z + s * bulge;
            Stuff st = s < 0 ? sf : sb;
            double mx = (a[0] + b[0]) / 2.0;
            double my = (a[1] + b[1]) / 2.0;
            this.flat(
               st,
               new double[][]{
                  {a[0], a[1], z, 0.0, 0.0, s},
                  {b[0], b[1], z, 0.0, 0.0, s},
                  {(b[0] + cx) / 2.0, (b[1] + cy) / 2.0, z + s * bulge * 0.75, 0.0, 0.0, s},
                  {(a[0] + cx) / 2.0, (a[1] + cy) / 2.0, z + s * bulge * 0.75, 0.0, 0.0, s}
               }
            );
            this.flat(
               st,
               new double[][]{
                  {(a[0] + cx) / 2.0, (a[1] + cy) / 2.0, z + s * bulge * 0.75, 0.0, 0.0, s},
                  {(b[0] + cx) / 2.0, (b[1] + cy) / 2.0, z + s * bulge * 0.75, 0.0, 0.0, s},
                  {cx, cy, zc, 0.0, 0.0, s},
                  {cx, cy, zc, 0.0, 0.0, s}
               }
            );
         }

         double nx = b[1] - a[1];
         double ny = a[0] - b[0];
         double l = Math.max(1.0E-9, Math.hypot(nx, ny)) * Math.signum(area);
         nx /= l;
         ny /= l;
         this.flat(
            sf, new double[][]{{a[0], a[1], z0, nx, ny, 0.0}, {b[0], b[1], z0, nx, ny, 0.0}, {b[0], b[1], z1, nx, ny, 0.0}, {a[0], a[1], z1, nx, ny, 0.0}}
         );
      }

      return this;
   }

   Mold gem(Stuff stuff, double x, double y, double z, double dx, double dy, double dz, double len, double radius, int sides, double belly) {
      Stuff st = this.own(stuff);
      double[] d = unit(dx, dy, dz);
      double[] u = cross(d, Math.abs(d[1]) > 0.9 ? new double[]{1.0, 0.0, 0.0} : new double[]{0.0, 1.0, 0.0});
      u = unit(u[0], u[1], u[2]);
      double[] w = cross(d, u);
      double[][] ring = new double[sides + 1][];

      for (int j = 0; j <= sides; j++) {
         double a = (Math.PI * 2) * j / sides;
         double c = Math.cos(a) * radius;
         double s = Math.sin(a) * radius;
         ring[j] = new double[]{
            x + d[0] * len * belly + u[0] * c + w[0] * s, y + d[1] * len * belly + u[1] * c + w[1] * s, z + d[2] * len * belly + u[2] * c + w[2] * s
         };
      }

      double[] a = new double[]{x, y, z};
      double[] b = new double[]{x + d[0] * len, y + d[1] * len, z + d[2] * len};
      double[] mid = new double[]{x + d[0] * len * belly, y + d[1] * len * belly, z + d[2] * len * belly};

      for (int j = 0; j < sides; j++) {
         for (double[] tip : new double[][]{a, b}) {
            if (!(dist(tip, mid) < 1.0E-6)) {
               double[] p = ring[j];
               double[] q = ring[j + 1];
               double[] n = cross(new double[]{q[0] - p[0], q[1] - p[1], q[2] - p[2]}, new double[]{tip[0] - p[0], tip[1] - p[1], tip[2] - p[2]});
               n = unit(n[0], n[1], n[2]);
               if (n[0] * (p[0] + q[0] - 2.0 * mid[0]) + n[1] * (p[1] + q[1] - 2.0 * mid[1]) + n[2] * (p[2] + q[2] - 2.0 * mid[2]) < 0.0) {
                  n = new double[]{-n[0], -n[1], -n[2]};
               }

               Mold.Quad k = new Mold.Quad();
               double[][] v = new double[][]{p, q, tip, tip};

               for (int i = 0; i < 4; i++) {
                  for (int e = 0; e < 3; e++) {
                     k.p[i * 3 + e] = k.q[i * 3 + e] = v[i][e];
                     k.n[i * 3 + e] = n[e];
                  }
               }

               double[] uv = new double[]{0.0, 0.0, 1.0, 0.0, 1.0, 1.0, 0.0, 1.0};
               int nr = j;

               for (int i = 0; i < 4; i++) {
                  k.uv[i * 4] = uv[i * 2] + nr;
                  k.uv[i * 4 + 1] = uv[i * 2 + 1];
                  k.uv[i * 4 + 2] = uv[i * 2];
                  k.uv[i * 4 + 3] = uv[i * 2 + 1];
               }

               k.surface = sx -> st.color(sx, this.dye);
               k.glow = st.glow;
               this.push(k);
            }
         }
      }

      return this;
   }

   Mold eye(double x, double y, double z, double r, double yaw, double pitch, int iris, int pupil) {
      return this.eye(x, y, z, r, yaw, pitch, iris, pupil, -592914, 0.62);
   }

   Mold eye(double x, double y, double z, double r, double yaw, double pitch, int iris, int pupil, int white, double size) {
      int rings = 4;
      int seg = 10;
      double[] m = rot(pitch, -yaw, 0.0);

      for (int i = 0; i < rings; i++) {
         for (int j = 0; j < seg; j++) {
            Mold.Quad q = new Mold.Quad();
            int[][] o = new int[][]{{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};

            for (int k = 0; k < 4; k++) {
               double b = Math.toRadians(98.0) * o[k][0] / rings;
               double a = (Math.PI * 2) * o[k][1] / seg;
               double sx = Math.sin(b) * Math.cos(a);
               double sy = Math.sin(b) * Math.sin(a);
               double sz = -Math.cos(b);
               double nx = m[0] * sx + m[1] * sy + m[2] * sz;
               double ny = m[3] * sx + m[4] * sy + m[5] * sz;
               double nz = m[6] * sx + m[7] * sy + m[8] * sz;
               q.p[k * 3] = x + nx * r;
               q.p[k * 3 + 1] = y + ny * r;
               q.p[k * 3 + 2] = z + nz * r;
               q.n[k * 3] = nx;
               q.n[k * 3 + 1] = ny;
               q.n[k * 3 + 2] = nz;
               q.uv[k * 4 + 2] = Math.cos(a) * o[k][0] / rings * 1.09;
               q.uv[k * 4 + 3] = Math.sin(a) * o[k][0] / rings * 1.09;
            }

            q.fine = Math.max(1.3, 1.5 / r);
            boolean flip = this.xf.m()[0] < 0.0;
            q.surface = p -> iris(flip ? -p.u : p.u, p.v, iris, pupil, white, size);
            this.push(q);
         }
      }

      return this;
   }

   private static int iris(double u, double v, int iris, int pupil, int white, double size) {
      double r = Math.hypot(u, v);
      double k = r / size;
      int c = Stuff.scale(white, 1.0 - 0.25 * Mold.Noise.smooth(0.6, 1.1, r) - 0.15 * Mold.Noise.smooth(0.0, -0.9, v));
      if (k < 1.06) {
         double a = Math.atan2(v, u);
         double fib = Mold.Noise.line(a * 9.0, 5) - 0.5;
         int i = Stuff.tone(iris, 0.8 + 0.55 * Mold.Noise.smooth(-0.2, 0.8, v / size) + 0.35 * fib);
         i = Stuff.mix(i, Stuff.scale(iris, 0.3), Mold.Noise.smooth(0.78, 1.0, k));

         double p = switch (pupil) {
            case 1 -> Math.hypot(u / size / 0.22, v / size / 0.84);
            case 2 -> Math.hypot(u / size / 0.72, v / size / 0.3);
            case 3 -> k / 0.8;
            default -> k / 0.5;
         };
         i = Stuff.mix(i, -16119792, 1.0 - Mold.Noise.smooth(0.88, 1.08, p));
         c = Stuff.mix(c, i, 1.0 - Mold.Noise.smooth(0.98, 1.06, k));
      }

      c = Stuff.scale(c, 1.0 - 0.45 * Mold.Noise.smooth(-0.45, -0.95, v));
      c = Stuff.mix(c, -15594484, Mold.Noise.smooth(0.9, 1.0, r));
      double g = Math.hypot(u + 0.24, v + 0.3);
      double g2 = Math.hypot(u - 0.22, v - 0.26);
      c = Stuff.mix(c, -1, 1.0 - Mold.Noise.smooth(0.15, 0.22, g));
      return Stuff.mix(c, -1, 0.55 * (1.0 - Mold.Noise.smooth(0.06, 0.13, g2)));
   }

   Mold hair(int color, double wide, double x, double y, double z, double x2, double y2, double z2) {
      if (this.coarse > 0) {
         return this;
      } else {
         double[] d = unit(x2 - x, y2 - y, z2 - z);
         double[] u = cross(d, new double[]{0.0, 0.0, 1.0});
         u = unit(u[0], u[1], u[2]);
         double w = wide / 2.0;

         for (int k = 0; k < 2; k++) {
            double[] s = k == 0 ? u : cross(d, u);
            Mold.Quad q = new Mold.Quad();
            double[][] v = new double[][]{
               {x - s[0] * w, y - s[1] * w, z - s[2] * w},
               {x + s[0] * w, y + s[1] * w, z + s[2] * w},
               {x2 + s[0] * w * 0.3, y2 + s[1] * w * 0.3, z2 + s[2] * w * 0.3},
               {x2 - s[0] * w * 0.3, y2 - s[1] * w * 0.3, z2 - s[2] * w * 0.3}
            };

            for (int i = 0; i < 4; i++) {
               for (int e = 0; e < 3; e++) {
                  q.p[i * 3 + e] = q.q[i * 3 + e] = v[i][e];
               }

               q.n[i * 3 + 1] = -1.0;
            }

            q.surface = p -> color;
            q.fine = 0.3;
            this.push(q);
         }

         return this;
      }
   }

   Mold sheet(double[][][] g, boolean glow, double fine, Mold.Surface paint, boolean flip) {
      int from = this.quads.size();
      this.grid(g, Stuff.PLAIN, false, flip);

      for (int i = from; i < this.quads.size(); i++) {
         Mold.Quad q = this.quads.get(i);
         q.surface = paint;
         q.glow = glow;
         q.fine = fine;
      }

      return this;
   }

   private static double dist(double[] a, double[] b) {
      double x = a[0] - b[0];
      double y = a[1] - b[1];
      double z = a[2] - b[2];
      return Math.sqrt(x * x + y * y + z * z);
   }

   static double[] unit(double x, double y, double z) {
      double l = Math.max(1.0E-9, Math.sqrt(x * x + y * y + z * z));
      return new double[]{x / l, y / l, z / l};
   }

   static double[] cross(double[] a, double[] b) {
      return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
   }

   Mold.Model build(int max) {
      for (Mold.Blob b : this.blobs) {
         b.build();
      }

      this.blobs.clear();
      List<Mold.Quad> order = new ArrayList<>(this.quads);
      int size = 128;
      double dens = 20.0;

      while (!place(order, dens, size)) {
         if (size < max) {
            size *= 2;
         } else {
            dens *= 0.93;
         }
      }

      int high = 2;

      for (Mold.Quad q : this.quads) {
         high = Math.max(high, q.ty + q.th);
      }

      int w = size;
      int h = high;
      int[] px = new int[size * high];
      Mold.Spot s = new Mold.Spot();
      s.seed = this.seed;

      for (Mold.Quad q : this.quads) {
         for (int y = 0; y < q.th; y++) {
            for (int x = 0; x < q.tw; x++) {
               double a = (x + 0.5) / q.tw;
               double b = (y + 0.5) / q.th;
               double w0 = (1.0 - a) * (1.0 - b);
               double w1 = a * (1.0 - b);
               double w2 = a * b;
               double w3 = (1.0 - a) * b;
               s.x = q.q[0] * w0 + q.q[3] * w1 + q.q[6] * w2 + q.q[9] * w3;
               s.y = q.q[1] * w0 + q.q[4] * w1 + q.q[7] * w2 + q.q[10] * w3;
               s.z = q.q[2] * w0 + q.q[5] * w1 + q.q[8] * w2 + q.q[11] * w3;
               s.nx = q.n[0] * w0 + q.n[3] * w1 + q.n[6] * w2 + q.n[9] * w3;
               s.ny = q.n[1] * w0 + q.n[4] * w1 + q.n[7] * w2 + q.n[10] * w3;
               s.nz = q.n[2] * w0 + q.n[5] * w1 + q.n[8] * w2 + q.n[11] * w3;
               s.s = q.uv[0] * w0 + q.uv[4] * w1 + q.uv[8] * w2 + q.uv[12] * w3;
               s.t = q.uv[1] * w0 + q.uv[5] * w1 + q.uv[9] * w2 + q.uv[13] * w3;
               s.u = q.uv[2] * w0 + q.uv[6] * w1 + q.uv[10] * w2 + q.uv[14] * w3;
               s.v = q.uv[3] * w0 + q.uv[7] * w1 + q.uv[11] * w2 + q.uv[15] * w3;
               if (q.surface instanceof Mold.Blob) {
                  double ax = Math.abs(s.nx);
                  double ay = Math.abs(s.ny);
                  double az = Math.abs(s.nz);
                  s.s = ay >= ax && ay >= az ? s.x : (ax > az ? s.z : s.x);
                  s.t = ay >= ax && ay >= az ? s.z : s.y;
               }

               int c = q.surface.color(s);
               px[(q.ty + y) * w + q.tx + x] = c == 0 ? 0 : c | 0xFF000000;
            }
         }
      }

      Map<String, List<Mold.Quad>> parts = new LinkedHashMap<>();

      for (Mold.Quad q : this.quads) {
         parts.computeIfAbsent((q.glow ? "1" : "0") + (q.hair ? "1" : "0") + (q.closed ? "1" : "0") + q.group, kx -> new ArrayList<>()).add(q);
      }

      List<Mold.Part> out = new ArrayList<>();

      for (Entry<String, List<Mold.Quad>> e : parts.entrySet()) {
         float[] v = new float[e.getValue().size() * 4 * 9];
         int i = 0;

         for (Mold.Quad q : e.getValue()) {
            double in = 0.04;
            double[] u = new double[]{q.tx + in, q.tx + q.tw - in, q.tx + q.tw - in, q.tx + in};
            double[] t = new double[]{q.ty + in, q.ty + in, q.ty + q.th - in, q.ty + q.th - in};

            for (int k = 0; k < 4; k++) {
               for (int d = 0; d < 3; d++) {
                  v[i++] = (float)q.p[k * 3 + d];
               }

               v[i++] = (float)(u[k] / w);
               v[i++] = (float)(t[k] / h);

               for (int d = 0; d < 3; d++) {
                  v[i++] = (float)q.n[k * 3 + d];
               }

               v[i++] = 0.0F;
            }
         }

         out.add(new Mold.Part(e.getKey().substring(3), e.getKey().charAt(0) == '1', e.getKey().charAt(1) == '1', e.getKey().charAt(2) == '1', v));
      }

      return new Mold.Model(w, h, px, out);
   }

   int quadCount() {
      return this.quads.size();
   }

   private static boolean place(List<Mold.Quad> order, double dens, int size) {
      for (Mold.Quad q : order) {
         double d = dens * q.fine;
         q.tw = Math.max(2, Math.min(size / 2, (int)Math.round(Math.max(q.side(0, 1), q.side(2, 3)) * d)));
         q.th = Math.max(2, Math.min(size / 2, (int)Math.round(Math.max(q.side(1, 2), q.side(3, 0)) * d)));
      }

      order.sort((a, b) -> a.th != b.th ? b.th - a.th : b.tw - a.tw);
      int x = 0;
      int y = 0;
      int row = 0;

      for (Mold.Quad q : order) {
         if (x + q.tw > size) {
            x = 0;
            y += row;
            row = 0;
         }

         if (y + q.th > size) {
            return false;
         }

         q.tx = x;
         q.ty = y;
         x += q.tw;
         row = Math.max(row, q.th);
      }

      return true;
   }

   interface Bend {
      void at(double[] var1);
   }

   final class Blob implements Mold.Surface {
      private final Stuff base;
      private Stuff now;
      private final List<Mold.Prim> prims = new ArrayList<>();
      private Mold.Prim last;
      private double k = 0.9;
      private double cell = 0.0;
      private double fx = 0.0;
      private double fy = 0.45;
      private double fz = 1.0;
      private double soft;
      private double tuft = 1.0;
      private double fine = 1.0;
      private int op;
      private Mold.Tint tint;
      private final Mold.Xf where = Mold.this.xf;
      private final String grp = Mold.this.group;

      Blob(Stuff s) {
         this.base = this.now = s;
      }

      private Mold.Blob put(Mold.Prim p) {
         p.k = this.k;
         p.op = this.op;
         p.soft = this.soft;
         p.stuff = this.now;
         this.prims.add(this.last = p);
         return this;
      }

      Mold.Blob ball(double x, double y, double z, double rx, double ry, double rz) {
         Mold.Prim p = new Mold.Prim();
         p.kind = 0;
         p.x = x;
         p.y = y;
         p.z = z;
         p.a = rx;
         p.b = ry;
         p.c = rz;
         return this.put(p);
      }

      Mold.Blob limb(double x, double y, double z, double ra, double x2, double y2, double z2, double rb) {
         Mold.Prim p = new Mold.Prim();
         p.kind = 1;
         p.x = x;
         p.y = y;
         p.z = z;
         p.r = ra;
         p.x2 = x2;
         p.y2 = y2;
         p.z2 = z2;
         p.r2 = rb;
         return this.put(p);
      }

      Mold.Blob box(double x, double y, double z, double hx, double hy, double hz, double r) {
         Mold.Prim p = new Mold.Prim();
         p.kind = 2;
         p.x = x;
         p.y = y;
         p.z = z;
         p.a = hx;
         p.b = hy;
         p.c = hz;
         p.r = Math.min(r, Math.min(hx, Math.min(hy, hz)));
         return this.put(p);
      }

      Mold.Blob ring(double x, double y, double z, double R, double r) {
         Mold.Prim p = new Mold.Prim();
         p.kind = 3;
         p.x = x;
         p.y = y;
         p.z = z;
         p.a = R;
         p.r = r;
         return this.put(p);
      }

      Mold.Blob turn(double rx, double ry, double rz) {
         this.last.m = Mold.rot(rx, ry, rz);
         return this;
      }

      Mold.Blob k(double v) {
         this.k = v;
         return this;
      }

      Mold.Blob of(Stuff s) {
         this.now = Mold.this.own(s);
         this.op = 0;
         return this;
      }

      Mold.Blob cut() {
         this.op = 1;
         return this;
      }

      Mold.Blob add() {
         this.op = 0;
         this.now = this.base;
         return this;
      }

      Mold.Blob paint(Stuff s, double soft) {
         this.now = Mold.this.own(s);
         this.op = 2;
         this.soft = soft;
         return this;
      }

      Mold.Blob tint(Mold.Tint t) {
         Mold.Tint old = this.tint;
         this.tint = old == null ? t : (p, c) -> t.at(p, old.at(p, c));
         return this;
      }

      Mold.Blob flow(double x, double y, double z) {
         double l = Math.sqrt(x * x + y * y + z * z);
         this.fx = x / l;
         this.fy = y / l;
         this.fz = z / l;
         return this;
      }

      Mold.Blob cell(double c) {
         this.cell = c;
         return this;
      }

      Mold.Blob tuft(double t) {
         this.tuft = t;
         return this;
      }

      Mold.Blob fine(double f) {
         this.fine = f;
         return this;
      }

      double d(double x, double y, double z) {
         double r = 1.0E9;

         for (Mold.Prim p : this.prims) {
            if (p.op != 2) {
               double d = p.d(x, y, z);
               if (p.op == 0) {
                  if (r > 1.0E8) {
                     r = d;
                  } else {
                     double h = Math.max(p.k - Math.abs(r - d), 0.0) / p.k;
                     r = Math.min(r, d) - h * h * p.k * 0.25;
                  }
               } else {
                  double kk = Math.min(p.k, 0.5);
                  double h = Math.max(kk - Math.abs(r + d), 0.0) / kk;
                  r = Math.max(r, -d) + h * h * kk * 0.25;
               }
            }
         }

         return r;
      }

      private void normal(double x, double y, double z, double[] out, int i) {
         double e = 0.03;
         double nx = this.d(x + e, y, z) - this.d(x - e, y, z);
         double ny = this.d(x, y + e, z) - this.d(x, y - e, z);
         double nz = this.d(x, y, z + e) - this.d(x, y, z - e);
         double l = Math.max(1.0E-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
         out[i] = nx / l;
         out[i + 1] = ny / l;
         out[i + 2] = nz / l;
      }

      @Override
      public int color(Mold.Spot p) {
         p.fx = this.fx;
         p.fy = this.fy;
         p.fz = this.fz;
         double wob = Mold.Noise.fur(p, 5.5) - 0.5;
         Stuff a = this.base;
         Stuff b = null;
         double da = 1.0E9;
         double db = 1.0E9;

         for (Mold.Prim q : this.prims) {
            if (q.op == 0) {
               double d = q.d(p.x, p.y, p.z);
               if (d < da) {
                  if (a != q.stuff) {
                     b = a;
                     db = da;
                  }

                  a = q.stuff;
                  da = d;
               } else if (d < db && q.stuff != a) {
                  b = q.stuff;
                  db = d;
               }
            }
         }

         int c = a.color(p, Mold.this.dye);
         if (b != null && db < 1.0E8) {
            double w = 0.5 - 0.5 * Mold.Noise.smooth(0.0, 0.35, db - da + 0.35 * wob);
            if (w > 0.01) {
               c = Stuff.mix(c, b.color(p, Mold.this.dye), w);
            }
         }

         for (Mold.Prim qx : this.prims) {
            if (qx.op == 2) {
               double w = Mold.Noise.smooth(qx.soft, -qx.soft, qx.d(p.x, p.y, p.z) + wob * qx.soft * 1.6);
               if (w > 0.01) {
                  c = Stuff.mix(c, qx.stuff.color(p, Mold.this.dye), w);
               }
            }
         }

         if (this.tint != null) {
            c = this.tint.at(p, c);
         }

         double ao = 1.0;

         for (int i = 1; i <= 3; i++) {
            double h = 0.32 * i * i * 0.6 + 0.15;
            ao -= Math.max(0.0, h - this.d(p.x + p.nx * h, p.y + p.ny * h, p.z + p.nz * h)) / h * (0.3 / i);
         }

         return Stuff.scale(c, Math.max(0.45, ao) * (1.0 - 0.1 * Math.max(0.0, p.ny)));
      }

      private Stuff nearest(double x, double y, double z) {
         Stuff s = this.base;
         double best = 1.0E9;

         for (Mold.Prim q : this.prims) {
            if (q.op != 1) {
               double d = q.d(x, y, z) - (q.op == 2 ? 100 : 0);
               if ((q.op != 2 || !(d > -100.0)) && d < best) {
                  best = d;
                  s = q.stuff;
               }
            }
         }

         return s;
      }

      private void build() {
         double x0 = 1.0E9;
         double y0 = 1.0E9;
         double z0 = 1.0E9;
         double x1 = -1.0E9;
         double y1 = -1.0E9;
         double z1 = -1.0E9;
         double thin = 1.0E9;

         for (Mold.Prim p : this.prims) {
            if (p.op == 0) {
               double r = p.reach() + p.k * 0.3 + 0.1;
               x0 = Math.min(x0, p.x - r);
               y0 = Math.min(y0, p.y - r);
               z0 = Math.min(z0, p.z - r);
               x1 = Math.max(x1, p.x + r);
               y1 = Math.max(y1, p.y + r);
               z1 = Math.max(z1, p.z + r);
               if (p.kind == 1) {
                  x0 = Math.min(x0, p.x2 - r);
                  y0 = Math.min(y0, p.y2 - r);
                  z0 = Math.min(z0, p.z2 - r);
                  x1 = Math.max(x1, p.x2 + r);
                  y1 = Math.max(y1, p.y2 + r);
                  z1 = Math.max(z1, p.z2 + r);
               }

               thin = Math.min(thin, p.kind == 1 ? Math.max(p.r, p.r2) : (p.kind == 3 ? p.r : Math.min(p.a, Math.min(p.b, p.c))));
            }
         }

         double c = (this.cell > 0.0 ? this.cell : Math.max(0.24, Math.min(0.62, thin * 0.62)))
            * (Mold.this.coarse == 0 ? 1.0 : (Mold.this.coarse == 1 ? 1.75 : (Mold.this.coarse == 2 ? 2.7 : 4.2)));
         x0 -= c;
         y0 -= c;
         z0 -= c;
         int nx = (int)Math.ceil((x1 - x0) / c) + 2;
         int ny = (int)Math.ceil((y1 - y0) / c) + 2;
         int nz = (int)Math.ceil((z1 - z0) / c) + 2;
         float[] f = new float[nx * ny * nz];
         int i = 0;

         for (int o = 0; i < nx; i++) {
            for (int j = 0; j < ny; j++) {
               for (int l = 0; l < nz; l++) {
                  f[o++] = (float)this.d(x0 + i * c, y0 + j * c, z0 + l * c);
               }
            }
         }

         int[] id = new int[f.length];
         Arrays.fill(id, -1);
         List<double[]> pos = new ArrayList<>();
         int sy = nz;
         int sx = ny * nz;

         for (int ix = 0; ix + 1 < nx; ix++) {
            for (int j = 0; j + 1 < ny; j++) {
               for (int l = 0; l + 1 < nz; l++) {
                  int o = ix * sx + j * sy + l;
                  int mask = 0;

                  for (int q = 0; q < 8; q++) {
                     if (f[o + (q & 1) * sx + (q >> 1 & 1) * sy + (q >> 2 & 1)] < 0.0F) {
                        mask |= 1 << q;
                     }
                  }

                  if (mask != 0 && mask != 255) {
                     double px = 0.0;
                     double py = 0.0;
                     double pz = 0.0;
                     int n = 0;

                     for (int qx = 0; qx < 8; qx++) {
                        for (int ax = 0; ax < 3; ax++) {
                           int w = qx | 1 << ax;
                           if (w != qx && (mask >> qx & 1) != (mask >> w & 1)) {
                              float a = f[o + (qx & 1) * sx + (qx >> 1 & 1) * sy + (qx >> 2 & 1)];
                              float b = f[o + (w & 1) * sx + (w >> 1 & 1) * sy + (w >> 2 & 1)];
                              double t = a / (a - b);
                              px += (qx & 1) + (ax == 0 ? t : 0.0);
                              py += (qx >> 1 & 1) + (ax == 1 ? t : 0.0);
                              pz += (qx >> 2 & 1) + (ax == 2 ? t : 0.0);
                              n++;
                           }
                        }
                     }

                     double[] v = new double[]{x0 + (ix + px / n) * c, y0 + (j + py / n) * c, z0 + (l + pz / n) * c, 0.0, 0.0, 0.0};

                     for (int it = 0; it < 2; it++) {
                        this.normal(v[0], v[1], v[2], v, 3);
                        double d = Math.max(-c * 0.5, Math.min(c * 0.5, this.d(v[0], v[1], v[2])));

                        for (int qx = 0; qx < 3; qx++) {
                           v[qx] -= v[3 + qx] * d;
                        }
                     }

                     this.normal(v[0], v[1], v[2], v, 3);
                     id[o] = pos.size();
                     pos.add(v);
                  }
               }
            }
         }

         Mold.Xf old = Mold.this.xf;
         String oldGroup = Mold.this.group;
         Mold.this.xf = this.where;
         Mold.this.group = this.grp;
         List<double[]> hair = new ArrayList<>();

         for (int ix = 1; ix + 1 < nx; ix++) {
            for (int j = 1; j + 1 < ny; j++) {
               for (int l = 1; l + 1 < nz; l++) {
                  int o = ix * sx + j * sy + l;
                  boolean in = f[o] < 0.0F;
                  if (in != f[o + sx] < 0.0F) {
                     this.face(pos, id[o], id[o - sy], id[o - sy - 1], id[o - 1], hair);
                  }

                  if (in != f[o + sy] < 0.0F) {
                     this.face(pos, id[o], id[o - sx], id[o - sx - 1], id[o - 1], hair);
                  }

                  if (in != f[o + 1] < 0.0F) {
                     this.face(pos, id[o], id[o - sx], id[o - sx - sy], id[o - sy], hair);
                  }
               }
            }
         }

         if (this.tuft > 0.0) {
            this.tufts(hair, c);
         }

         Mold.this.xf = old;
         Mold.this.group = oldGroup;
      }

      private void face(List<double[]> pos, int a, int b, int c, int d, List<double[]> hair) {
         if (a >= 0 && b >= 0 && c >= 0 && d >= 0) {
            Mold.Quad q = new Mold.Quad();
            int[] v = new int[]{a, b, c, d};
            double mx = 0.0;
            double my = 0.0;
            double mz = 0.0;

            for (int i = 0; i < 4; i++) {
               double[] e = pos.get(v[i]);

               for (int s = 0; s < 3; s++) {
                  q.p[i * 3 + s] = q.q[i * 3 + s] = e[s];
                  q.n[i * 3 + s] = e[3 + s];
               }

               mx += e[0] / 4.0;
               my += e[1] / 4.0;
               mz += e[2] / 4.0;
            }

            q.surface = this;
            q.fine = this.fine;
            q.glow = this.base.glow;
            q.closed = true;
            Mold.this.push(q);
            double[] e = pos.get(a);
            hair.add(new double[]{mx, my, mz, e[3], e[4], e[5]});
         }
      }

      private void tufts(List<double[]> spots, double c) {
         if (Mold.this.coarse <= 0) {
            int i = 0;

            for (double[] h : spots) {
               i++;
               Stuff s = this.nearest(h[0], h[1], h[2]);
               if (!(s.tuft <= 0.0)) {
                  double want = 0.62 * this.tuft * c * c / (s.tuft * s.tuft * 0.55);
                  if (!(Mold.Noise.hash(i, 3, 41) > want)) {
                     double len = s.tuft * (0.75 + 0.5 * Mold.Noise.hash(i, 4, 41));
                     double wide = len * 0.85;
                     double nx = h[3];
                     double ny = h[4];
                     double nz = h[5];
                     double dot = this.fx * nx + this.fy * ny + this.fz * nz;
                     double tx = this.fx - nx * dot;
                     double ty = this.fy - ny * dot;
                     double tz = this.fz - nz * dot;
                     double l = Math.sqrt(tx * tx + ty * ty + tz * tz);
                     if (!(l < 0.15)) {
                        double side = (Mold.Noise.hash(i, 5, 41) - 0.5) * 0.7;
                        tx /= l;
                        ty /= l;
                        tz /= l;
                        double bx = ny * tz - nz * ty;
                        double by = nz * tx - nx * tz;
                        double bz = nx * ty - ny * tx;
                        tx += bx * side;
                        ty += by * side;
                        tz += bz * side;
                        double lift = 0.42 + 0.25 * Mold.Noise.hash(i, 6, 41);
                        double ex = tx + nx * lift;
                        double ey = ty + ny * lift;
                        double ez = tz + nz * lift;
                        l = len / Math.sqrt(ex * ex + ey * ey + ez * ez);
                        ex *= l;
                        ey *= l;
                        ez *= l;
                        double rx = h[0] - nx * 0.06;
                        double ry = h[1] - ny * 0.06;
                        double rz = h[2] - nz * 0.06;
                        double w = wide / 2.0;
                        Mold.Quad q = new Mold.Quad();
                        double[][] v = new double[][]{
                           {rx - bx * w, ry - by * w, rz - bz * w},
                           {rx + bx * w, ry + by * w, rz + bz * w},
                           {rx + bx * w * 0.9 + ex, ry + by * w * 0.9 + ey, rz + bz * w * 0.9 + ez},
                           {rx - bx * w * 0.9 + ex, ry - by * w * 0.9 + ey, rz - bz * w * 0.9 + ez}
                        };
                        double[] uv = new double[]{0.0, 0.0, 1.0, 0.0, 1.0, 1.0, 0.0, 1.0};

                        for (int k = 0; k < 4; k++) {
                           for (int d = 0; d < 3; d++) {
                              q.p[k * 3 + d] = v[k][d];
                           }

                           q.q[k * 3] = h[0];
                           q.q[k * 3 + 1] = h[1];
                           q.q[k * 3 + 2] = h[2];
                           q.n[k * 3] = nx;
                           q.n[k * 3 + 1] = ny;
                           q.n[k * 3 + 2] = nz;
                           q.uv[k * 4 + 2] = uv[k * 2];
                           q.uv[k * 4 + 3] = uv[k * 2 + 1];
                        }

                        int[] root = new int[]{0};
                        final int iFinal = i;
                        q.surface = p -> {
                           double u = p.u * 4.2;
                           double f = u - Math.floor(u) - 0.5;
                           double high = 0.5 + 0.5 * Mold.Noise.hash((int)Math.floor(u), iFinal, 43);
                           if (!(p.v > high) && !(Math.abs(f) > 0.52 * (1.0 - 0.8 * p.v / high))) {
                              if (root[0] == 0) {
                                 root[0] = this.color(p);
                              }

                              return Stuff.tone(root[0], 0.9 + 0.24 * p.v + 0.16 * (Mold.Noise.hash((int)Math.floor(u), iFinal, 44) - 0.5));
                           } else {
                              return 0;
                           }
                        };
                        q.fine = 0.9;
                        q.hair = true;
                        Mold.this.push(q);
                     }
                  }
               }
            }
         }
      }
   }

   record Model(int w, int h, int[] px, List<Mold.Part> parts) {
   }

   static final class Noise {
      static double hash(int a, int b, int c) {
         int h = a * 73856093 ^ b * 19349663 ^ c * 83492791;
         h ^= h >>> 13;
         h *= 1540483477;
         h ^= h >>> 15;
         h *= 625341585;
         h ^= h >>> 14;
         return (h & 16777215) / 1.6777215E7;
      }

      static double smooth(double a, double b, double x) {
         double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
         return t * t * (3.0 - 2.0 * t);
      }

      static double line(double x, int seed) {
         int i = (int)Math.floor(x);
         double f = x - i;
         double a = hash(i, 5, seed);
         double b = hash(i + 1, 5, seed);
         return a + (b - a) * f * f * (3.0 - 2.0 * f);
      }

      static double at(double x, double y, double z, int seed) {
         int i = (int)Math.floor(x);
         int j = (int)Math.floor(y);
         int k = (int)Math.floor(z);
         double fx = x - i;
         double fy = y - j;
         double fz = z - k;
         fx = fx * fx * (3.0 - 2.0 * fx);
         fy = fy * fy * (3.0 - 2.0 * fy);
         fz = fz * fz * (3.0 - 2.0 * fz);
         double r = 0.0;

         for (int q = 0; q < 8; q++) {
            int a = q & 1;
            int b = q >> 1 & 1;
            int c = q >> 2;
            r += (a == 1 ? fx : 1.0 - fx) * (b == 1 ? fy : 1.0 - fy) * (c == 1 ? fz : 1.0 - fz) * hash(i + a, (j + b) * 31 + k + c, seed);
         }

         return r;
      }

      static double fbm(double x, double y, double z, int seed) {
         return 0.55 * at(x, y, z, seed) + 0.29 * at(x * 2.1, y * 2.1, z * 2.1, seed + 1) + 0.16 * at(x * 4.3, y * 4.3, z * 4.3, seed + 2);
      }

      static double fur(Mold.Spot p, double freq) {
         double d = (p.x * p.fx + p.y * p.fy + p.z * p.fz) * 0.86;
         double wx = 0.16 * (at(p.x * 1.3, p.y * 1.3, p.z * 1.3, 71) - 0.5);
         double wy = 0.16 * (at(p.x * 1.3 + 9.0, p.y * 1.3, p.z * 1.3, 72) - 0.5);
         return at((p.x - p.fx * d + wx) * freq, (p.y - p.fy * d + wy) * freq, (p.z - p.fz * d + wx) * freq, 73);
      }

      static double[] cells(double x, double y, double z, int seed) {
         int i = (int)Math.floor(x);
         int j = (int)Math.floor(y);
         int k = (int)Math.floor(z);
         double a = 9.0;
         double b = 9.0;
         double id = 0.0;

         for (int q = 0; q < 27; q++) {
            int ci = i + q % 3 - 1;
            int cj = j + q / 3 % 3 - 1;
            int ck = k + q / 9 - 1;
            int h = cj * 31 + ck;
            double px = ci + 0.15 + 0.7 * hash(ci, h, seed) - x;
            double py = cj + 0.15 + 0.7 * hash(ci, h, seed + 1) - y;
            double pz = ck + 0.15 + 0.7 * hash(ci, h, seed + 2) - z;
            double d = Math.sqrt(px * px + py * py + pz * pz);
            if (d < a) {
               b = a;
               a = d;
               id = hash(ci, h, seed + 3);
            } else if (d < b) {
               b = d;
            }
         }

         return new double[]{a, b - a, id};
      }
   }

   record Part(String group, boolean glow, boolean hair, boolean closed, float[] v) {
   }

   private static final class Prim {
      int kind;
      int op;
      double x;
      double y;
      double z;
      double a;
      double b;
      double c;
      double r;
      double x2;
      double y2;
      double z2;
      double r2;
      double k;
      double soft;
      double[] m;
      Stuff stuff;

      double d(double px, double py, double pz) {
         px -= this.x;
         py -= this.y;
         pz -= this.z;
         if (this.m != null) {
            double qx = this.m[0] * px + this.m[3] * py + this.m[6] * pz;
            double qy = this.m[1] * px + this.m[4] * py + this.m[7] * pz;
            double qz = this.m[2] * px + this.m[5] * py + this.m[8] * pz;
            px = qx;
            py = qy;
            pz = qz;
         }

         switch (this.kind) {
            case 0:
               double ux = px / this.a;
               double uy = py / this.b;
               double uz = pz / this.c;
               double k0 = Math.sqrt(ux * ux + uy * uy + uz * uz);
               if (k0 < 1.0E-6) {
                  return -Math.min(this.a, Math.min(this.b, this.c));
               }

               double vx = ux / this.a;
               double vy = uy / this.b;
               double vz = uz / this.c;
               double k1 = Math.sqrt(vx * vx + vy * vy + vz * vz);
               return k0 * (k0 - 1.0) / k1;
            case 1:
               double dx = this.x2 - this.x;
               double dy = this.y2 - this.y;
               double dz = this.z2 - this.z;
               double h = Math.max(0.0, Math.min(1.0, (px * dx + py * dy + pz * dz) / Math.max(1.0E-9, dx * dx + dy * dy + dz * dz)));
               double ex = px - dx * h;
               double ey = py - dy * h;
               double ez = pz - dz * h;
               return Math.sqrt(ex * ex + ey * ey + ez * ez) - (this.r + (this.r2 - this.r) * h);
            case 2:
               double qx = Math.abs(px) - this.a + this.r;
               double qy = Math.abs(py) - this.b + this.r;
               double qz = Math.abs(pz) - this.c + this.r;
               double ox = Math.max(0.0, qx);
               double oy = Math.max(0.0, qy);
               double oz = Math.max(0.0, qz);
               return Math.sqrt(ox * ox + oy * oy + oz * oz) + Math.min(0.0, Math.max(qx, Math.max(qy, qz))) - this.r;
            default:
               double q = Math.sqrt(px * px + pz * pz) - this.a;
               return Math.sqrt(q * q + py * py) - this.r;
         }
      }

      double reach() {
         return switch (this.kind) {
            case 0 -> Math.max(this.a, Math.max(this.b, this.c));
            case 1 -> Math.max(this.r, this.r2);
            case 2 -> Math.sqrt(this.a * this.a + this.b * this.b + this.c * this.c);
            default -> this.a + this.r;
         };
      }
   }

   private static final class Quad {
      final double[] p = new double[12];
      final double[] n = new double[12];
      final double[] q = new double[12];
      final double[] uv = new double[16];
      Mold.Surface surface;
      String group;
      boolean glow;
      boolean hair;
      boolean closed;
      double fine = 1.0;
      int tx;
      int ty;
      int tw;
      int th;

      double side(int a, int b) {
         double x = this.p[a * 3] - this.p[b * 3];
         double y = this.p[a * 3 + 1] - this.p[b * 3 + 1];
         double z = this.p[a * 3 + 2] - this.p[b * 3 + 2];
         return Math.sqrt(x * x + y * y + z * z);
      }
   }

   static final class Spot {
      double x;
      double y;
      double z;
      double nx;
      double ny;
      double nz;
      double fx;
      double fy = 0.4;
      double fz = 1.0;
      double s;
      double t;
      double u;
      double v;
      int seed;
   }

   interface Surface {
      int color(Mold.Spot var1);
   }

   interface Tint {
      int at(Mold.Spot var1, int var2);
   }

   record Xf(double[] m, double tx, double ty, double tz) {
      static final Mold.Xf NONE = new Mold.Xf(new double[]{1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0}, 0.0, 0.0, 0.0);

      static Mold.Xf of(double x, double y, double z, double rx, double ry, double rz, double sx, double sy, double sz) {
         double[] r = Mold.rot(rx, ry, rz);

         for (int i = 0; i < 3; i++) {
            r[i * 3] = r[i * 3] * sx;
            r[i * 3 + 1] = r[i * 3 + 1] * sy;
            r[i * 3 + 2] = r[i * 3 + 2] * sz;
         }

         return new Mold.Xf(r, x, y, z);
      }

      Mold.Xf then(Mold.Xf in) {
         double[] r = new double[9];

         for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
               r[i * 3 + j] = this.m[i * 3] * in.m[j] + this.m[i * 3 + 1] * in.m[3 + j] + this.m[i * 3 + 2] * in.m[6 + j];
            }
         }

         return new Mold.Xf(
            r,
            this.m[0] * in.tx + this.m[1] * in.ty + this.m[2] * in.tz + this.tx,
            this.m[3] * in.tx + this.m[4] * in.ty + this.m[5] * in.tz + this.ty,
            this.m[6] * in.tx + this.m[7] * in.ty + this.m[8] * in.tz + this.tz
         );
      }

      void point(double[] a, int i) {
         double x = a[i];
         double y = a[i + 1];
         double z = a[i + 2];
         a[i] = this.m[0] * x + this.m[1] * y + this.m[2] * z + this.tx;
         a[i + 1] = this.m[3] * x + this.m[4] * y + this.m[5] * z + this.ty;
         a[i + 2] = this.m[6] * x + this.m[7] * y + this.m[8] * z + this.tz;
      }

      void normal(double[] a, int i) {
         double x = a[i];
         double y = a[i + 1];
         double z = a[i + 2];
         double c0 = this.m[0] * this.m[0] + this.m[3] * this.m[3] + this.m[6] * this.m[6];
         double c1 = this.m[1] * this.m[1] + this.m[4] * this.m[4] + this.m[7] * this.m[7];
         double c2 = this.m[2] * this.m[2] + this.m[5] * this.m[5] + this.m[8] * this.m[8];
         x /= c0;
         y /= c1;
         z /= c2;
         double nx = this.m[0] * x + this.m[1] * y + this.m[2] * z;
         double ny = this.m[3] * x + this.m[4] * y + this.m[5] * z;
         double nz = this.m[6] * x + this.m[7] * y + this.m[8] * z;
         double l = Math.max(1.0E-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
         a[i] = nx / l;
         a[i + 1] = ny / l;
         a[i + 2] = nz / l;
      }
   }
}
