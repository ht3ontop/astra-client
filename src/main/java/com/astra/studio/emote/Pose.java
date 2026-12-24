package com.astra.studio.emote;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Pose {
   public final Pose.Limb right = new Pose.Limb();
   public final Pose.Limb left = new Pose.Limb();
   public final Pose.Limb legR = new Pose.Limb();
   public final Pose.Limb legL = new Pose.Limb();
   public float shrugR;
   public float shrugL;
   public float bend;
   public float turn;
   public float lean;
   public float nod;
   public float look;
   public float tilt;
   public float flip;
   public float spin;
   public float roll;
   public float squat;
   public float lift;
   public float side;
   public float ahead;
   public float free;
   public float hip;
   static final int HEAD = 0;
   static final int BODY = 1;
   static final int ARM_R = 2;
   static final int ARM_L = 3;
   static final int LEG_R = 4;
   static final int LEG_L = 5;
   private static final float[][] BOXES = new float[][]{
      {-4.0F, -8.0F, -4.0F, 4.0F, 0.0F, 4.0F},
      {-4.0F, 0.0F, -2.0F, 4.0F, 12.0F, 2.0F},
      {-3.0F, -2.0F, -2.0F, 1.0F, 10.0F, 2.0F},
      {-1.0F, -2.0F, -2.0F, 3.0F, 10.0F, 2.0F},
      {-2.0F, 0.0F, -2.0F, 2.0F, 12.0F, 2.0F},
      {-2.0F, 0.0F, -2.0F, 2.0F, 12.0F, 2.0F}
   };
   private static final Vector3f HIP = new Vector3f(0.0F, 12.0F, 0.0F);
   private static final float GROUND = 24.0F;

   public void mirror() {
      swap(this.right, this.left);
      swap(this.legR, this.legL);
      float s = this.shrugR;
      this.shrugR = this.shrugL;
      this.shrugL = s;
      this.turn = -this.turn;
      this.lean = -this.lean;
      this.look = -this.look;
      this.tilt = -this.tilt;
      this.spin = -this.spin;
      this.roll = -this.roll;
      this.side = -this.side;
   }

   public void towards(Pose o, float f) {
      Pose.Limb[] a = new Pose.Limb[]{this.right, this.left, this.legR, this.legL};
      Pose.Limb[] b = new Pose.Limb[]{o.right, o.left, o.legR, o.legL};

      for (int i = 0; i < 4; i++) {
         a[i].set(to(a[i].fwd, b[i].fwd, f), to(a[i].in, b[i].in, f), to(a[i].out, b[i].out, f));
      }

      this.shrugR = to(this.shrugR, o.shrugR, f);
      this.shrugL = to(this.shrugL, o.shrugL, f);
      this.bend = to(this.bend, o.bend, f);
      this.turn = to(this.turn, o.turn, f);
      this.lean = to(this.lean, o.lean, f);
      this.nod = to(this.nod, o.nod, f);
      this.look = to(this.look, o.look, f);
      this.tilt = to(this.tilt, o.tilt, f);
      this.flip = to(this.flip, o.flip, f);
      this.spin = to(this.spin, o.spin, f);
      this.roll = to(this.roll, o.roll, f);
      this.squat = to(this.squat, o.squat, f);
      this.lift = to(this.lift, o.lift, f);
      this.side = to(this.side, o.side, f);
      this.ahead = to(this.ahead, o.ahead, f);
      this.free = to(this.free, o.free, f);
      this.hip = to(this.hip, o.hip, f);
   }

   private static float to(float a, float b, float f) {
      return a + (b - a) * f;
   }

   private static void swap(Pose.Limb a, Pose.Limb b) {
      float f = a.fwd;
      float i = a.in;
      float o = a.out;
      a.set(b.fwd, b.in, b.out);
      b.set(f, i, o);
   }

   public static final class Limb {
      public float fwd;
      public float in;
      public float out;

      public void set(float fwd, float in, float out) {
         this.fwd = fwd;
         this.in = in;
         this.out = out;
      }
   }

   public static final class Shot {
      final Vector3f[] pos = new Vector3f[6];
      final Quaternionf[] rot = new Quaternionf[6];
      final float legScale;
      final float weight;
      final Pose.Shot under;
      private float raised;
      public final float nameDrop;
      private static final float D = (float) (Math.PI / 180.0);

      Shot(Pose p, float weight, float nameDrop, Pose.Shot under) {
         this.weight = weight;
         this.under = under;
         this.nameDrop = nameDrop * weight + (under == null ? 0.0F : under.nameDrop * (1.0F - weight));
         this.legScale = 1.0F - Math.max(0.0F, Math.min(0.4F, p.squat));
         Quaternionf torso = quat(p.bend, p.turn, p.lean);
         this.place(1, 0.0F, 0.0F, torso, new Quaternionf(torso));
         this.place(0, 0.0F, 0.0F, torso, quat(p.nod, p.look, p.tilt).premul(torso));
         this.place(2, -5.0F, 2.0F - p.shrugR, torso, quat(-p.right.fwd, -p.right.in, p.right.out).premul(torso));
         this.place(3, 5.0F, 2.0F - p.shrugL, torso, quat(-p.left.fwd, p.left.in, -p.left.out).premul(torso));
         this.pos[4] = new Vector3f(-1.9F, 12.0F, 0.0F);
         this.rot[4] = quat(-p.legR.fwd, -p.legR.in, p.legR.out);
         this.pos[5] = new Vector3f(1.9F, 12.0F, 0.0F);
         this.rot[5] = quat(-p.legL.fwd, p.legL.in, -p.legL.out);
         Quaternionf all = quat(p.flip, p.spin, p.roll);
         float low = -100.0F;
         Vector3f corner = new Vector3f();

         for (int i = 0; i < 6; i++) {
            all.transform(this.pos[i].sub(Pose.HIP)).add(Pose.HIP);
            this.rot[i].premul(all);
            float[] b = Pose.BOXES[i];
            float sy = i >= 4 ? this.legScale : 1.0F;

            for (int c = 0; c < 8; c++) {
               corner.set(b[(c & 1) * 3], b[1 + (c >> 1 & 1) * 3] * sy, b[2 + (c >> 2 & 1) * 3]);
               low = Math.max(low, this.rot[i].transform(corner).y + this.pos[i].y);
            }
         }

         float stand = 24.0F - low - p.lift;
         float y = stand + (-p.hip - stand) * p.free;

         for (Vector3f v : this.pos) {
            v.add(p.side, y, -p.ahead);
         }
      }

      private void place(int i, float x, float y, Quaternionf torso, Quaternionf r) {
         this.pos[i] = torso.transform(new Vector3f(x, y, 0.0F).sub(Pose.HIP)).add(Pose.HIP);
         this.rot[i] = r;
      }

      void way(Pose.Shot from, Pose.Shot to) {
         for (int i = 0; i < 6; i++) {
            float same = from == null ? to.rot[i].w : from.rot[i].dot(to.rot[i]);
            if (Math.abs(same) < 0.4F) {
               same = to.rot[i].w;
            }

            if (same < 0.0F) {
               this.rot[i].set(-this.rot[i].x, -this.rot[i].y, -this.rot[i].z, -this.rot[i].w);
            }
         }
      }

      public void apply(HumanoidModel<?> m) {
         ModelPart[] parts = new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
         Vector3f[] at = new Vector3f[6];
         Quaternionf[] q = new Quaternionf[6];
         float[] scale = new float[6];

         for (int i = 0; i < 6; i++) {
            ModelPart p = parts[i];
            at[i] = new Vector3f(p.x, p.y, p.z);
            q[i] = new Quaternionf().rotationZYX(p.zRot, p.yRot, p.xRot);
            if (q[i].w < 0.0F) {
               q[i].set(-q[i].x, -q[i].y, -q[i].z, -q[i].w);
            }

            scale[i] = p.yScale;
            this.lay(i, at[i], q[i]);
            scale[i] = this.stretch(i, scale[i]);
         }

         this.raised = 0.0F;
         float mid = 0.0F;

         for (Pose.Shot s = this; s != null; s = s.under) {
            mid = Math.max(mid, Math.min(s.weight, 1.0F - s.weight));
         }

         if (mid > 0.0F) {
            float low = -100.0F;
            Vector3f corner = new Vector3f();

            for (int i = 0; i < 6; i++) {
               float[] b = Pose.BOXES[i];

               for (int c = 0; c < 8; c++) {
                  corner.set(b[(c & 1) * 3], b[1 + (c >> 1 & 1) * 3] * scale[i], b[2 + (c >> 2 & 1) * 3]);
                  low = Math.max(low, q[i].transform(corner).y + at[i].y);
               }
            }

            if (low > 24.0F) {
               this.raised = (low - 24.0F) * Math.min(1.0F, mid * 6.0F);
            }
         }

         for (int i = 0; i < 6; i++) {
            ModelPart p = parts[i];
            p.x = at[i].x;
            p.y = at[i].y - this.raised;
            p.z = at[i].z;
            p.yScale = scale[i];
            turn(p, q[i]);
         }
      }

      private void lay(int i, Vector3f at, Quaternionf q) {
         if (this.under != null) {
            this.under.lay(i, at, q);
         }

         at.lerp(this.pos[i], this.weight);
         between(q, this.rot[i], this.weight);
      }

      private float stretch(int i, float s) {
         if (this.under != null) {
            s = this.under.stretch(i, s);
         }

         return s + ((i >= 4 ? this.legScale : 1.0F) - s) * this.weight;
      }

      private static void between(Quaternionf q, Quaternionf to, float f) {
         float cos = Math.max(-1.0F, Math.min(1.0F, q.dot(to)));
         float a = 1.0F - f;
         float b = f;
         if (cos < 0.9995F && cos > -0.9995F) {
            double angle = Math.acos(cos);
            double sin = Math.sin(angle);
            a = (float)(Math.sin((1.0F - f) * angle) / sin);
            b = (float)(Math.sin(f * angle) / sin);
         }

         q.set(q.x * a + to.x * b, q.y * a + to.y * b, q.z * a + to.z * b, q.w * a + to.w * b);
         q.normalize();
      }

      public void wing(ModelPart p) {
         Vector3f at = new Vector3f();
         Quaternionf b = new Quaternionf();
         this.lay(1, at, b);
         Vector3f v = b.transform(new Vector3f(p.x, p.y, p.z + 2.0F)).add(at);
         p.x = v.x;
         p.y = v.y - this.raised;
         p.z = v.z - 2.0F;
         turn(p, new Quaternionf().rotationZYX(p.zRot, p.yRot, p.xRot).premul(b));
      }

      private static void turn(ModelPart p, Quaternionf q) {
         Vector3f a = q.normalize().getEulerAnglesZYX(new Vector3f());
         p.xRot = a.x;
         p.yRot = a.y;
         p.zRot = a.z;
      }

      private static Quaternionf quat(float x, float y, float z) {
         return new Quaternionf().rotationZYX(z * (float) (Math.PI / 180.0), y * (float) (Math.PI / 180.0), x * (float) (Math.PI / 180.0));
      }
   }
}
