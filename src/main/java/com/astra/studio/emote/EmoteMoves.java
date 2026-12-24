package com.astra.studio.emote;

import java.util.ArrayList;
import java.util.List;
import com.astra.studio.ui.Lang;

public final class EmoteMoves {
   public static final List<EmoteMoves.Def> ALL = List.of(
      new EmoteMoves.Def("wave", "Wave", "Winken", 2.6F, 0.0F, 0.8F, EmoteMoves::wave),
      new EmoteMoves.Def("sit", "Sit", "Sitzen", 0.0F, 0.56F, 1.0F, EmoteMoves::sit),
      new EmoteMoves.Def("lie", "Lie down", "Hinlegen", 0.0F, 1.35F, 0.0F, EmoteMoves::lie),
      new EmoteMoves.Def("clap", "Clap", "Klatschen", 2.6F, 0.0F, 0.8F, EmoteMoves::clap),
      new EmoteMoves.Def("cheer", "Cheer", "Jubeln", 2.6F, 0.0F, 0.5F, EmoteMoves::cheer),
      new EmoteMoves.Def("dab", "Dab", "Dab", 1.7F, 0.0F, 0.0F, EmoteMoves::dab),
      new EmoteMoves.Def("salute", "Salute", "Salutieren", 2.2F, 0.0F, 0.6F, EmoteMoves::salute),
      new EmoteMoves.Def("bow", "Bow", "Verbeugen", 2.4F, 0.0F, 0.0F, EmoteMoves::bow),
      new EmoteMoves.Def("nod", "Yes", "Ja", 1.6F, 0.0F, 1.0F, EmoteMoves::nod),
      new EmoteMoves.Def("no", "No", "Nein", 1.7F, 0.0F, 1.0F, EmoteMoves::no),
      new EmoteMoves.Def("point", "Point", "Zeigen", 2.6F, 0.0F, 1.0F, EmoteMoves::point),
      new EmoteMoves.Def("come", "Come here", "Komm her", 2.4F, 0.0F, 0.8F, EmoteMoves::come),
      new EmoteMoves.Def("shrug", "No idea", "Keine Ahnung", 2.0F, 0.0F, 0.8F, EmoteMoves::shrug),
      new EmoteMoves.Def("facepalm", "Facepalm", "Facepalm", 2.8F, 0.0F, 0.0F, EmoteMoves::facepalm),
      new EmoteMoves.Def("think", "Think", "Nachdenken", 0.0F, 0.0F, 0.5F, EmoteMoves::think),
      new EmoteMoves.Def("cross", "Arms crossed", "Arme verschränkt", 0.0F, 0.0F, 0.8F, EmoteMoves::cross),
      new EmoteMoves.Def("loser", "Loser", "Loser", 3.2F, 0.0F, 0.4F, EmoteMoves::loser),
      new EmoteMoves.Def("laugh", "Laugh", "Lachen", 2.8F, 0.0F, 0.3F, EmoteMoves::laugh),
      new EmoteMoves.Def("thumbs", "Thumbs up", "Daumen hoch", 2.2F, 0.0F, 0.8F, EmoteMoves::thumbs),
      new EmoteMoves.Def("heart", "Heart", "Herz", 2.8F, 0.0F, 0.6F, EmoteMoves::heart),
      new EmoteMoves.Def("flex", "Flex", "Muskeln", 2.6F, 0.0F, 0.4F, EmoteMoves::flex),
      new EmoteMoves.Def("cry", "Cry", "Weinen", 3.0F, 0.0F, 0.0F, EmoteMoves::cry),
      new EmoteMoves.Def("v_throne", "Throne", "Thron", 0.0F, 0.07F, 0.7F, EmoteMoves::throne),
      new EmoteMoves.Def("v_money", "Money rain", "Geldregen", 0.0F, 0.0F, 0.2F, EmoteMoves::money),
      new EmoteMoves.Def("v_bow", "Royal bow", "Königliche Verbeugung", 4.6F, 0.0F, 0.0F, EmoteMoves::royalBow),
      new EmoteMoves.Def("v_float", "Levitate", "Schweben", 0.0F, -0.15F, 0.0F, EmoteMoves::levitate),
      new EmoteMoves.Def("v_crown", "Put on crown", "Krone aufsetzen", 4.6F, 0.0F, 0.0F, EmoteMoves::crown),
      new EmoteMoves.Def("d_bounce", "Bounce", "Bounce", 0.0F, 0.0F, 0.3F, EmoteMoves::bounce),
      new EmoteMoves.Def("d_robot", "Robot", "Roboter", 0.0F, 0.0F, 0.0F, EmoteMoves::robot),
      new EmoteMoves.Def("d_wave", "Arm wave", "Armwelle", 0.0F, 0.0F, 0.2F, EmoteMoves::armWave),
      new EmoteMoves.Def("d_spin", "Spinning top", "Kreisel", 0.0F, 0.0F, 0.0F, EmoteMoves::spin),
      new EmoteMoves.Def("d_disco", "Disco", "Disco", 0.0F, 0.0F, 0.2F, EmoteMoves::disco),
      new EmoteMoves.Def("d_shuffle", "Shuffle", "Shuffle", 0.0F, 0.0F, 0.3F, EmoteMoves::shuffle),
      new EmoteMoves.Def("d_kick", "High kicks", "Hohe Beine", 0.0F, 0.0F, 0.3F, EmoteMoves::kick),
      new EmoteMoves.Def("d_flip", "Backflip", "Salto", 0.0F, 0.0F, 0.0F, EmoteMoves::flip),
      new EmoteMoves.Def("d_heli", "Propeller", "Propeller", 0.0F, 0.2F, 0.0F, EmoteMoves::heli),
      new EmoteMoves.Def("d_chicken", "Chicken", "Hühnchen", 0.0F, 0.0F, 0.2F, EmoteMoves::chicken),
      new EmoteMoves.Def("d_guitar", "Air guitar", "Luftgitarre", 0.0F, 0.0F, 0.0F, EmoteMoves::guitar),
      new EmoteMoves.Def("d_dj", "DJ", "DJ", 0.0F, 0.0F, 0.0F, EmoteMoves::dj),
      new EmoteMoves.Def("d_zombie", "Zombie groove", "Zombie-Groove", 0.0F, 0.0F, 0.0F, EmoteMoves::zombie),
      new EmoteMoves.Def("d_twist", "Twist", "Twist", 0.0F, 0.0F, 0.2F, EmoteMoves::twist),
      new EmoteMoves.Def("d_swim", "Swimmer", "Schwimmer", 0.0F, 0.0F, 0.2F, EmoteMoves::swim),
      new EmoteMoves.Def("d_jacks", "Jumping jack", "Hampelmann", 0.0F, 0.0F, 0.4F, EmoteMoves::jacks),
      new EmoteMoves.Def("d_floss", "Floss", "Floss", 0.0F, 0.0F, 0.2F, EmoteMoves::floss),
      new EmoteMoves.Def("d_running", "Running man", "Running Man", 0.0F, 0.0F, 0.3F, EmoteMoves::running),
      new EmoteMoves.Def("d_pump", "Hype", "Hype", 0.0F, 0.0F, 0.3F, EmoteMoves::pump),
      new EmoteMoves.Def("d_sway", "Lighters up", "Feuerzeug-Welle", 0.0F, 0.0F, 0.2F, EmoteMoves::sway),
      new EmoteMoves.Def("d_lshow", "L Show", "L-Show", 0.0F, 0.0F, 0.3F, EmoteMoves::lshow),
      new EmoteMoves.Def("d_buddy", "Buddy Skip", "Kumpel-Hüpfer", 0.0F, 0.0F, 0.4F, EmoteMoves::buddy),
      new EmoteMoves.Def("d_kickstep", "Kick Step", "Kick-Schritt", 0.0F, 0.0F, 0.3F, EmoteMoves::kickstep),
      new EmoteMoves.Def("d_wobble", "Jelly Wobble", "Wackelpudding", 0.0F, 0.0F, 0.2F, EmoteMoves::wobble),
      new EmoteMoves.Def("d_moonwalk", "Moonwalk", "Moonwalk", 0.0F, 0.0F, 0.0F, EmoteMoves::moonwalk),
      new EmoteMoves.Def("d_crab", "Crab Dance", "Krabben-Tanz", 0.0F, 0.0F, 0.1F, EmoteMoves::crab)
   );
   public static final List<EmoteMoves.Def> SHOWN = shown();
   private static final float[][] ROBOT = new float[][]{
      {90.0F, 0.0F, 0.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F},
      {90.0F, 0.0F, 90.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F},
      {0.0F, 90.0F, 90.0F, 0.0F, -24.0F, 0.0F, 24.0F, 0.0F},
      {0.0F, 90.0F, 0.0F, 90.0F, 0.0F, 0.0F, 0.0F, 14.0F},
      {0.0F, 90.0F, 0.0F, 90.0F, 24.0F, 0.0F, -24.0F, -14.0F},
      {90.0F, 0.0F, 0.0F, 90.0F, 24.0F, 0.0F, 0.0F, 0.0F},
      {90.0F, 0.0F, 0.0F, 10.0F, 0.0F, 24.0F, 0.0F, 0.0F},
      {0.0F, 10.0F, 0.0F, 10.0F, 0.0F, 34.0F, -30.0F, 0.0F}
   };

   private static List<EmoteMoves.Def> shown() {
      List<EmoteMoves.Def> out = new ArrayList<>();

      for (EmoteMoves.Def d : ALL) {
         if (!d.media() && !d.premium()) {
            out.add(d);
         }
      }

      out.addAll(EmoteGames.MENU);

      for (EmoteMoves.Def dx : ALL) {
         if (dx.premium()) {
            out.add(dx);
         }
      }

      for (EmoteMoves.Def dxx : ALL) {
         if (dxx.media()) {
            out.add(dxx);
         }
      }

      return List.copyOf(out);
   }

   public static EmoteMoves.Def byId(String id) {
      for (EmoteMoves.Def d : ALL) {
         if (d.id().equals(id)) {
            return d;
         }
      }

      return EmoteGames.byId(id);
   }

   private static float sin(float turns) {
      return (float)Math.sin(turns * Math.PI * 2.0);
   }

   private static float bump(float turns) {
      return 0.5F - 0.5F * (float)Math.cos(turns * Math.PI * 2.0);
   }

   private static float snap(float turns) {
      return (float)(Math.tanh(3.2 * sin(turns)) / Math.tanh(3.2));
   }

   private static float ease(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private static float frac(float x) {
      return x - (float)Math.floor(x);
   }

   private static float mix(float a, float b, float f) {
      return a + (b - a) * f;
   }

   private static float key(float t, float... k) {
      if (t <= k[0]) {
         return k[1];
      } else {
         for (int i = 2; i < k.length; i += 2) {
            if (t < k[i]) {
               return mix(k[i - 1], k[i + 1], ease((t - k[i - 2]) / (k[i] - k[i - 2])));
            }
         }

         return k[k.length - 1];
      }
   }

   private static void stand(Pose p, float t) {
      p.right.set(0.0F, 0.0F, 4.0F + sin(t * 0.3F));
      p.left.set(0.0F, 0.0F, 4.0F + sin(t * 0.3F));
      p.legR.out = p.legL.out = 2.0F;
   }

   private static void wave(Pose p, float t) {
      stand(p, t);
      p.right.set(12.0F, 0.0F, 152.0F + 20.0F * sin(t * 2.1F));
      p.lean = -4.0F;
      p.tilt = 7.0F + 2.0F * sin(t * 1.05F);
      p.shrugR = 1.0F;
   }

   private static void sit(Pose p, float t) {
      float b = sin(t * 0.22F);
      p.legR.set(86.0F, -15.0F, 4.0F);
      p.legL.set(86.0F, -15.0F, 4.0F);
      p.bend = -6.0F + b;
      p.right.set(-24.0F - b, 0.0F, 14.0F);
      p.left.set(-24.0F - b, 0.0F, 14.0F);
   }

   private static void lie(Pose p, float t) {
      float b = sin(t * 0.2F);
      p.flip = -90.0F;
      p.right.set(172.0F, 0.0F, -18.0F);
      p.left.set(172.0F, 0.0F, -18.0F);
      p.nod = 14.0F + b;
      p.legR.set(4.0F, 0.0F, 3.0F);
      p.legL.set(16.0F + 5.0F * sin(t * 0.9F), 8.0F, -8.0F);
   }

   private static void clap(Pose p, float t) {
      stand(p, t);
      float c = (float)Math.pow(Math.abs(sin(t * 1.6F)), 0.6);
      p.right.set(72.0F, 26.0F - 34.0F * c, 0.0F);
      p.left.set(72.0F, 26.0F - 34.0F * c, 0.0F);
      p.bend = 3.0F;
      p.nod = -4.0F;
      p.tilt = 3.0F * sin(t * 0.8F);
   }

   private static void cheer(Pose p, float t) {
      float j = Math.abs(sin(t * 1.15F));
      p.lift = 4.5F * j;
      p.squat = 0.12F * (1.0F - j);
      p.right.set(0.0F, 0.0F, 150.0F + 18.0F * sin(t * 2.3F));
      p.left.set(0.0F, 0.0F, 150.0F + 18.0F * sin(t * 2.3F));
      p.legR.out = p.legL.out = 5.0F + 6.0F * j;
      p.nod = -14.0F;
      p.bend = -4.0F;
   }

   private static void dab(Pose p, float t) {
      float in = key(t, 0.0F, 0.0F, 0.2F, -0.25F, 0.42F, 1.08F, 0.6F, 1.0F);
      p.right.set(96.0F * in, 62.0F * in, 0.0F);
      p.left.set(0.0F, 0.0F, 4.0F + 112.0F * in);
      p.bend = 16.0F * in;
      p.lean = 10.0F * in;
      p.turn = 8.0F * in;
      p.nod = 30.0F * in;
      p.look = 34.0F * in;
      p.legR.out = p.legL.out = 2.0F + 8.0F * in;
      p.squat = 0.06F * in;
   }

   private static void salute(Pose p, float t) {
      stand(p, t);
      float up = key(t, 0.0F, 0.0F, 0.3F, 1.05F, 0.42F, 1.0F, 1.75F, 1.0F, 2.1F, 0.0F);
      p.right.set(132.0F * up, 30.0F * up, 4.0F);
      p.left.out = 1.0F;
      p.legR.out = p.legL.out = 0.0F;
      p.bend = -4.0F * up;
      p.nod = -2.0F * up;
   }

   private static void bow(Pose p, float t) {
      float d = key(t, 0.0F, 0.0F, 0.7F, 1.0F, 1.5F, 1.0F, 2.3F, 0.0F);
      p.bend = 58.0F * d;
      p.nod = 12.0F * d;
      p.right.set(58.0F * d, 46.0F * d, 2.0F);
      p.left.set(-34.0F * d, 0.0F, 4.0F + 22.0F * d);
      p.legR.fwd = -12.0F * d;
      p.legL.fwd = 8.0F * d;
   }

   private static void nod(Pose p, float t) {
      stand(p, t);
      p.nod = 22.0F * bump(t * 1.9F) - 4.0F;
      p.bend = 2.0F * bump(t * 1.9F);
   }

   private static void no(Pose p, float t) {
      stand(p, t);
      p.look = 30.0F * sin(t * 1.8F);
      p.turn = 4.0F * sin(t * 1.8F);
      p.right.set(78.0F, -8.0F + 12.0F * sin(t * 1.8F + 0.5F), 0.0F);
   }

   private static void point(Pose p, float t) {
      float up = key(t, 0.0F, 0.0F, 0.25F, 1.08F, 0.4F, 1.0F, 2.6F, 1.0F);
      p.right.set(90.0F * up + 2.0F * sin(t * 1.5F), 4.0F, 0.0F);
      p.left.set(-6.0F, 0.0F, 34.0F);
      p.turn = 12.0F * up;
      p.look = -12.0F * up;
      p.legR.set(8.0F, 0.0F, 4.0F);
      p.legL.set(-8.0F, 0.0F, 6.0F);
   }

   private static void come(Pose p, float t) {
      stand(p, t);
      float c = bump(t * 1.7F);
      p.right.set(62.0F + 62.0F * c, 8.0F + 10.0F * c, 0.0F);
      p.bend = 4.0F * c;
      p.tilt = 5.0F;
      p.nod = -4.0F * c;
   }

   private static void shrug(Pose p, float t) {
      float u = key(t, 0.0F, 0.0F, 0.35F, 1.1F, 0.5F, 1.0F, 1.5F, 1.0F, 1.9F, 0.0F);
      p.right.set(34.0F * u, -38.0F * u, 4.0F + 22.0F * u);
      p.left.set(34.0F * u, -38.0F * u, 4.0F + 22.0F * u);
      p.shrugR = p.shrugL = 2.0F * u;
      p.tilt = 12.0F * u;
      p.nod = -4.0F * u;
      p.legR.out = p.legL.out = 2.0F;
   }

   private static void facepalm(Pose p, float t) {
      stand(p, t);
      float u = key(t, 0.0F, 0.0F, 0.35F, 1.06F, 0.5F, 1.0F);
      float s = ease((t - 0.7F) * 2.0F);
      p.right.set(116.0F * u, 33.0F * u, 0.0F);
      p.nod = 26.0F * u;
      p.look = 9.0F * s * sin(t * 1.1F);
      p.bend = 8.0F * u;
   }

   private static void think(Pose p, float t) {
      p.right.set(107.0F, 34.0F, 0.0F);
      p.left.set(56.0F, 52.0F, 0.0F);
      p.nod = 8.0F + 3.0F * sin(t * 0.25F);
      p.tilt = -8.0F + 2.0F * sin(t * 0.4F);
      p.look = -10.0F + 8.0F * snap(t * 0.14F);
      p.legR.set(0.0F, 0.0F, 3.0F);
      p.legL.set(5.0F + 7.0F * bump(Math.max(0.0F, frac(t * 0.25F) * 4.0F - 2.0F) * 2.0F), 0.0F, 5.0F);
      p.lean = -2.0F;
   }

   private static void cross(Pose p, float t) {
      float b = sin(t * 0.22F);
      p.right.set(62.0F + b, 58.0F, 0.0F);
      p.left.set(52.0F + b, 56.0F, 0.0F);
      p.bend = -5.0F + b * 0.6F;
      p.nod = 2.0F;
      p.legR.set(6.0F, 0.0F, 7.0F);
      p.legR.fwd = p.legR.fwd + 9.0F * bump(Math.min(5.0F, frac(t * 0.2F) * 12.5F));
      p.legL.set(-3.0F, 0.0F, 4.0F);
      p.lean = 2.0F;
   }

   private static void throne(Pose p, float t) {
      float b = sin(t * 0.2F);
      float u = key(frac(t / 7.0F) * 7.0F, 3.4F, 0.0F, 4.0F, 1.0F, 5.9F, 1.0F, 6.5F, 0.0F);
      p.legR.set(90.0F, -12.0F, 4.0F);
      p.legL.set(90.0F, -12.0F, 4.0F);
      p.lift = 8.8F;
      p.bend = -5.0F + b;
      p.right.set(mix(40.0F, 8.0F, u), mix(-10.0F, 0.0F, u), mix(10.0F, 138.0F + 10.0F * sin(t * 1.3F), u));
      p.left.set(40.0F, -10.0F, 10.0F);
      p.tilt = 5.0F * u;
      p.nod = -3.0F + b;
   }

   private static void money(Pose p, float t) {
      float c = frac(t * 2.4F);
      float f = c < 0.55F ? ease(c / 0.55F) : 1.0F - ease((c - 0.55F) / 0.45F);
      p.left.set(68.0F, 12.0F, 0.0F);
      p.right.set(74.0F + 22.0F * f, 34.0F - 46.0F * f, 0.0F);
      p.nod = -8.0F + 4.0F * sin(t * 0.6F);
      p.tilt = 5.0F * sin(t * 1.2F);
      p.lean = 4.0F * sin(t * 1.2F);
      p.side = 1.2F * sin(t * 1.2F);
      p.squat = 0.06F * bump(t * 2.4F);
      p.legR.out = p.legL.out = 5.0F;
   }

   private static void royalBow(Pose p, float t) {
      float d = key(t, 0.3F, 0.0F, 1.2F, 1.0F, 3.1F, 1.0F, 4.1F, 0.0F);
      p.right
         .set(
            key(t, 0.0F, 0.0F, 0.5F, 25.0F, 1.2F, 66.0F, 3.1F, 66.0F, 4.0F, 0.0F),
            key(t, 0.0F, 0.0F, 0.5F, -10.0F, 1.2F, 54.0F, 3.1F, 54.0F, 4.0F, 0.0F),
            key(t, 0.0F, 4.0F, 0.5F, 78.0F, 1.2F, 2.0F, 3.1F, 2.0F, 4.0F, 4.0F)
         );
      p.left.set(-26.0F * d, 0.0F, 4.0F + 52.0F * d);
      p.bend = 50.0F * d;
      p.nod = 16.0F * d;
      p.legR.set(-26.0F * d, 0.0F, 2.0F);
      p.legL.set(12.0F * d, 0.0F, 2.0F);
      p.squat = 0.08F * d;
   }

   private static void levitate(Pose p, float t) {
      float b = sin(t * 0.28F);
      p.legR.set(74.0F, 30.0F, 0.0F);
      p.legL.set(80.0F, 30.0F, 0.0F);
      p.lift = 12.0F + 2.2F * b;
      p.right.set(34.0F + 2.0F * b, -24.0F, 14.0F);
      p.left.set(34.0F + 2.0F * b, -24.0F, 14.0F);
      p.nod = 10.0F + 2.0F * b;
      p.lean = 2.5F * sin(t * 0.17F);
      p.bend = 2.0F;
   }

   private static void crown(Pose p, float t) {
      float fwd = key(t, 0.0F, 10.0F, 0.4F, 66.0F, 0.7F, 66.0F, 1.5F, 158.0F, 1.65F, 158.0F, 2.05F, 146.0F, 2.25F, 146.0F, 2.8F, -8.0F);
      float in = key(t, 0.0F, 0.0F, 0.4F, 16.0F, 2.25F, 16.0F, 2.8F, 0.0F);
      float out = key(t, 2.25F, 0.0F, 2.8F, 34.0F, 4.1F, 34.0F, 4.6F, 6.0F);
      float proud = key(t, 2.3F, 0.0F, 2.9F, 1.0F, 4.1F, 1.0F, 4.6F, 0.0F);
      p.right.set(fwd, in, out);
      p.left.set(fwd, in, out);
      p.nod = key(t, 0.0F, 0.0F, 0.5F, 16.0F, 0.8F, 16.0F, 1.5F, 0.0F);
      p.bend = -5.0F * proud;
      p.legR.out = p.legL.out = 2.0F + 5.0F * proud;
   }

   private static void bounce(Pose p, float t) {
      float b = t * 2.0F;
      float d = bump(b);
      float s = snap(b / 4.0F);
      p.squat = 0.2F * d;
      p.lean = 9.0F * s;
      p.side = 2.4F * s;
      p.roll = -3.0F * s;
      p.tilt = -9.0F * s;
      p.nod = 10.0F * d - 4.0F;
      p.right.set(62.0F + 46.0F * sin(b / 2.0F), 14.0F, 6.0F);
      p.left.set(62.0F - 46.0F * sin(b / 2.0F), 14.0F, 6.0F);
      p.turn = 10.0F * sin(b / 2.0F);
      p.legR.out = p.legL.out = 9.0F;
      p.legR.fwd = 4.0F * s;
      p.legL.fwd = -4.0F * s;
   }

   private static void robot(Pose p, float t) {
      float b = t * 2.1F;
      int k = (int)Math.floor(b);
      float f = ease((b - k) / 0.28F);
      float shake = b - k < 0.45F ? 2.5F * sin((b - k) * 9.0F) * (1.0F - (b - k) / 0.45F) : 0.0F;
      float[] from = ROBOT[Math.floorMod(k - 1, ROBOT.length)];
      float[] to = ROBOT[Math.floorMod(k, ROBOT.length)];
      float[] v = new float[8];

      for (int i = 0; i < 8; i++) {
         v[i] = mix(from[i], to[i], f);
      }

      p.right.set(v[0] + shake, 0.0F, v[1] + shake);
      p.left.set(v[2] + shake, 0.0F, v[3] + shake);
      p.turn = v[4];
      p.bend = v[5];
      p.look = v[6];
      p.tilt = v[7];
      float leg = mix(Math.floorMod(k - 1, 4) < 2 ? 1.0F : 0.0F, Math.floorMod(k, 4) < 2 ? 1.0F : 0.0F, f);
      p.legR.set(7.0F * leg, 0.0F, 4.0F);
      p.legL.set(-5.0F * leg, 0.0F, 4.0F);
   }

   private static void armWave(Pose p, float t) {
      float w = t * 0.62F;
      float d = bump(t * 2.0F);
      p.right.set(8.0F * sin(w - 0.25F), 0.0F, 92.0F + 40.0F * sin(w));
      p.left.set(8.0F * sin(w - 0.25F), 0.0F, 92.0F + 40.0F * sin(w - 0.42F));
      p.shrugR = 1.2F * sin(w - 0.12F);
      p.shrugL = 1.2F * sin(w - 0.3F);
      p.lean = 11.0F * sin(w - 0.2F);
      p.tilt = 9.0F * sin(w - 0.08F);
      p.look = 22.0F * sin(w - 0.36F);
      p.side = 2.5F * sin(w - 0.2F);
      p.squat = 0.1F * d;
      p.legR.out = 8.0F;
      p.legL.out = 8.0F;
   }

   private static void spin(Pose p, float t) {
      float b = frac(t * 2.0F / 8.0F) * 8.0F;
      float d = bump(t * 2.0F);
      float turnTime = ease((b - 4.0F) / 2.6F);
      float air = b > 4.0F && b < 6.6F ? sin((b - 4.0F) / 5.2F) : 0.0F;
      float s = snap(b / 4.0F);
      float groove = 1.0F - ease((b - 3.6F) / 0.5F) + ease((b - 7.5F) / 0.5F);
      float end = ease((b - 6.4F) / 0.4F) * (1.0F - ease((b - 7.6F) / 0.4F));
      p.spin = 720.0F * turnTime;
      p.right.set(40.0F * groove * (0.5F + 0.5F * s), 0.0F, 20.0F + 66.0F * air + 120.0F * end);
      p.left.set(40.0F * groove * (0.5F - 0.5F * s), 0.0F, 20.0F + 66.0F * air + 16.0F * end);
      p.legL.set(44.0F * air, 0.0F, 3.0F + 8.0F * end);
      p.legR.set(0.0F, 0.0F, 3.0F + 12.0F * end);
      p.lean = 8.0F * s * groove - 8.0F * end;
      p.squat = 0.14F * d * groove + 0.1F * end;
      p.lift = 1.5F * air;
      p.nod = -8.0F * end;
      p.look = -18.0F * end;
      p.side = 2.0F * s * groove;
   }

   private static void disco(Pose p, float t) {
      float b = t * 1.9F;
      float part = (b + 0.9F) / 8.0F;
      int round = (int)Math.floor(part);
      float over = ease((part - round) * 8.0F / 0.8F);
      discoStep(p, b);
      if (Math.floorMod(round, 2) == 0) {
         over = 1.0F - over;
      }

      if (round != 0 && !(over <= 0.0F)) {
         Pose o = new Pose();
         discoStep(o, b);
         o.mirror();
         p.towards(o, over);
      } else {
         if (round != 0 && Math.floorMod(round, 2) == 1) {
            p.mirror();
         }
      }
   }

   private static void discoStep(Pose p, float b) {
      float u = 0.5F + 0.5F * snap(b / 2.0F);
      float d = bump(b);
      p.right.set(mix(46.0F, 8.0F, u), mix(44.0F, 0.0F, u), mix(0.0F, 146.0F, u));
      p.left.set(-8.0F, 0.0F, 36.0F);
      p.lean = mix(7.0F, -9.0F, u);
      p.turn = mix(16.0F, -10.0F, u);
      p.look = mix(6.0F, -24.0F, u);
      p.nod = mix(14.0F, -16.0F, u);
      p.side = mix(1.8F, -1.8F, u);
      p.squat = 0.12F * d;
      p.legR.set(0.0F, 0.0F, 12.0F);
      p.legL.set(mix(10.0F, 0.0F, u), 0.0F, 8.0F);
   }

   private static void shuffle(Pose p, float t) {
      float b = t * 2.5F;
      float s = sin(b / 2.0F);
      float hop = Math.abs((float)Math.cos(b * Math.PI));
      p.legR.set(40.0F * s, 0.0F, 2.0F);
      p.legL.set(-40.0F * s, 0.0F, 2.0F);
      p.lift = 2.6F * hop;
      p.right.set(18.0F - 52.0F * s, 10.0F, 8.0F);
      p.left.set(18.0F + 52.0F * s, 10.0F, 8.0F);
      p.bend = 12.0F;
      p.nod = -8.0F + 5.0F * hop;
      p.turn = 9.0F * s;
      p.spin = 28.0F * snap(b / 16.0F);
      p.side = 4.0F * sin(b / 16.0F);
   }

   private static void kick(Pose p, float t) {
      float b = t * 1.9F;
      float u = (float)Math.sin(Math.PI * frac(b));
      boolean r = Math.floorMod((int)Math.floor(b), 2) == 0;
      (r ? p.legR : p.legL).set(84.0F * u, 0.0F, 3.0F);
      (r ? p.legL : p.legR).set(-4.0F * u, 0.0F, 3.0F);
      p.bend = -12.0F * u + 3.0F;
      p.lift = 1.6F * u;
      p.squat = 0.12F * (1.0F - u);
      p.right.set(r ? -20.0F * u : 50.0F * u, 0.0F, 62.0F + 14.0F * u);
      p.left.set(r ? 50.0F * u : -20.0F * u, 0.0F, 62.0F + 14.0F * u);
      p.turn = (r ? 14 : -14) * u;
      p.look = (r ? -8 : 8) * u;
      p.nod = 6.0F * (1.0F - u);
   }

   private static void flip(Pose p, float t) {
      float b = frac(t * 2.0F / 8.0F) * 8.0F;
      float groove = 1.0F - ease((b - 3.4F) / 0.6F) + ease((b - 7.5F) / 0.5F);
      float s = snap(b / 2.0F);
      float d = bump(b);
      float wind = ease((b - 3.4F) / 0.8F) * (1.0F - ease((b - 4.4F) / 0.25F));
      float air = Math.max(0.0F, Math.min(1.0F, (b - 4.5F) / 1.7F));
      float up = 4.0F * air * (1.0F - air);
      float land = ease((b - 6.1F) / 0.15F) * (1.0F - ease((b - 6.4F) / 0.5F));
      float win = ease((b - 6.5F) / 0.35F) * (1.0F - ease((b - 7.6F) / 0.4F));
      p.free = ease(Math.min(air, 1.0F - air) * 9.0F);
      p.hip = 19.0F * up;
      p.flip = -360.0F * (mix(air, ease(air), 0.6F) + Math.floorMod((int)Math.floor(t * 2.0F / 8.0F), 2));
      float tuck = (float)Math.sqrt(up);
      p.legR.set(62.0F * tuck, 0.0F, 3.0F + 8.0F * win);
      p.legL.set(62.0F * tuck, 0.0F, 3.0F + 8.0F * win);
      p.squat = 0.24F * wind + 0.26F * land + 0.14F * d * groove;
      p.bend = 26.0F * wind + 18.0F * land + 20.0F * tuck - 6.0F * win;
      p.right.set(-52.0F * wind + 70.0F * tuck + 40.0F * land + 40.0F * groove * (0.5F + 0.5F * s), 0.0F, 6.0F + 148.0F * win);
      p.left.set(-52.0F * wind + 70.0F * tuck + 40.0F * land + 40.0F * groove * (0.5F - 0.5F * s), 0.0F, 6.0F + 148.0F * win);
      p.lean = 7.0F * s * groove;
      p.nod = -10.0F * wind + 10.0F * tuck - 10.0F * win;
   }

   private static void heli(Pose p, float t) {
      float b = t * 2.0F;
      float d = bump(b);
      p.spin = 360.0F * (t * 1.05F + 0.1F * sin(t * 0.25F));
      p.bend = 48.0F + 6.0F * sin(t * 0.5F);
      p.nod = -34.0F;
      p.right.set(0.0F, 0.0F, 90.0F + 10.0F * sin(b / 2.0F));
      p.left.set(0.0F, 0.0F, 90.0F - 10.0F * sin(b / 2.0F));
      p.legR.set(6.0F, 0.0F, 13.0F);
      p.legL.set(-6.0F, 0.0F, 13.0F);
      p.squat = 0.12F * d;
   }

   private static void chicken(Pose p, float t) {
      float b = t * 2.2F;
      float part = frac(b / 8.0F) * 8.0F;
      float d = bump(b);
      float first = 1.0F - ease((part - 3.6F) / 0.7F) + ease((part - 7.3F) / 0.7F);
      float flap = mix(0.15F, 1.0F, first);
      float shake = 1.0F - first;
      p.right.set(0.0F, 0.0F, 34.0F + 46.0F * flap * d);
      p.left.set(0.0F, 0.0F, 34.0F + 46.0F * flap * d);
      p.shrugR = p.shrugL = 1.5F * flap * d;
      p.bend = 24.0F + 8.0F * shake;
      p.nod = -22.0F + 26.0F * bump(b) * flap;
      p.spin = 24.0F * shake * sin(b);
      p.side = 1.5F * shake * sin(b);
      p.squat = 0.14F + 0.08F * d;
      p.legR.set(26.0F * first * Math.max(0.0F, sin(b / 2.0F)), 0.0F, 7.0F);
      p.legL.set(26.0F * first * Math.max(0.0F, -sin(b / 2.0F)), 0.0F, 7.0F);
   }

   private static void guitar(Pose p, float t) {
      float b = t * 2.1F;
      float part = frac(b / 8.0F) * 8.0F;
      float bang = bump(b);
      float jump = part > 6.0F ? (float)Math.sin(Math.PI * Math.min(1.0F, (part - 6.0F) / 1.2F)) : 0.0F;
      p.left.set(58.0F + 5.0F * sin(b / 4.0F), -44.0F, 6.0F);
      p.right.set(44.0F + 13.0F * sin(b * 2.0F), 42.0F, 0.0F);
      p.bend = -14.0F + 8.0F * bang;
      p.nod = -2.0F + 26.0F * bang;
      p.turn = -14.0F;
      p.look = 12.0F;
      p.legR.set(-8.0F - 26.0F * jump, 0.0F, 14.0F);
      p.legL.set(10.0F + 34.0F * jump, 0.0F, 12.0F);
      p.lift = 6.0F * jump;
      p.squat = 0.08F * bang * (1.0F - jump);
      p.spin = 12.0F * sin(b / 16.0F);
   }

   private static void dj(Pose p, float t) {
      float b = t * 2.1F;
      float d = bump(b);
      float part = frac(b / 16.0F) * 16.0F;
      float hands = ease((part - 12.0F) / 0.4F) * (1.0F - ease((part - 15.5F) / 0.5F));
      p.right.set(mix(142.0F, 10.0F, hands), mix(8.0F, 0.0F, hands), mix(0.0F, 158.0F + 14.0F * sin(b / 2.0F), hands));
      p.left.set(60.0F, 8.0F + 20.0F * sin(b * 1.5F) * (part % 4.0F < 2.0F ? 1.0F : 0.2F), 4.0F);
      p.nod = 4.0F + 18.0F * d - 12.0F * hands;
      p.tilt = mix(-12.0F, 0.0F, hands);
      p.bend = 9.0F + 4.0F * d - 8.0F * hands;
      p.lean = 4.0F * sin(b / 4.0F);
      p.turn = 7.0F * sin(b / 4.0F);
      p.side = 1.5F * sin(b / 4.0F);
      p.squat = 0.1F * d;
      p.legR.out = p.legL.out = 8.0F;
   }

   private static void zombie(Pose p, float t) {
      float b = t * 1.8F;
      float s = snap(b / 2.0F);
      float d = bump(b);
      p.right.set(88.0F + 10.0F * s, 18.0F * s, 0.0F);
      p.left.set(88.0F - 10.0F * s, -18.0F * s, 0.0F);
      p.turn = -20.0F * s;
      p.lean = 8.0F * s;
      p.tilt = 16.0F * s;
      p.look = 10.0F * s;
      p.nod = 4.0F + 8.0F * d;
      p.legR.set(16.0F * s, 0.0F, 7.0F);
      p.legL.set(-16.0F * s, 0.0F, 7.0F);
      p.squat = 0.13F * d;
      p.side = 2.0F * s;
   }

   private static void twist(Pose p, float t) {
      float b = t * 2.1F;
      float s = sin(b);
      float low = bump(b / 16.0F);
      p.spin = 34.0F * s;
      p.turn = -62.0F * s;
      p.look = 28.0F * s;
      p.squat = 0.05F + 0.22F * low;
      p.bend = 10.0F * low;
      p.right.set(56.0F + 24.0F * s, 6.0F, 10.0F);
      p.left.set(56.0F - 24.0F * s, 6.0F, 10.0F);
      p.legR.set(8.0F * low, 0.0F, 8.0F);
      p.legL.set(8.0F * low, 0.0F, 8.0F);
      p.side = 1.5F * sin(b / 2.0F);
   }

   private static void swim(Pose p, float t) {
      float b = t * 1.9F;
      float s = sin(b / 2.0F);
      float part = frac(b / 16.0F) * 16.0F;
      float d = bump(b);
      float round = frac(b / 4.0F) * 2.0F;
      p.right.set(360.0F * round, 0.0F, 8.0F);
      p.left.set(360.0F * (round + 0.5F), 0.0F, 8.0F);
      p.turn = 18.0F * s;
      p.look = -10.0F * s;
      p.bend = 16.0F;
      p.nod = -10.0F;
      if (part < 1.0F) {
         part += 16.0F;
      }

      float dive = ease(part - 11.5F) * (1.0F - ease(part - 15.5F));
      if (dive > 0.0F) {
         float down = bump(Math.max(0.0F, Math.min(1.0F, (part - 12.0F) / 4.0F)));
         Pose o = new Pose();
         o.right.set(round > 1.0F ? 836.0F : 116.0F, 30.0F, 0.0F);
         o.left.set(round > 1.0F ? 720.0F : 0.0F, 0.0F, 148.0F);
         o.squat = 0.3F * down;
         o.lean = 6.0F * sin(b);
         o.nod = 6.0F * down;
         p.towards(o, dive);
      }

      p.squat = Math.max(p.squat, 0.12F * d);
      p.side = 2.0F * s;
      p.legR.out = p.legL.out = 8.0F;
   }

   private static void jacks(Pose p, float t) {
      float b = t * 1.7F;
      float a = bump(b);
      float j = Math.abs(sin(b));
      p.right.set(0.0F, 0.0F, 10.0F + 152.0F * a);
      p.left.set(0.0F, 0.0F, 10.0F + 152.0F * a);
      p.legR.out = p.legL.out = 2.0F + 26.0F * a;
      p.lift = 4.0F * j;
      p.squat = 0.12F * (1.0F - j);
      p.nod = -6.0F * a;
   }

   private static void loser(Pose p, float t) {
      float up = key(t, 0.0F, 0.0F, 0.25F, 1.05F, 0.38F, 1.0F, 2.9F, 1.0F, 3.2F, 0.0F);
      float h = t * 2.2F;
      float hop = Math.abs(sin(h / 2.0F));
      float s = snap(h / 4.0F);
      p.right.set(138.0F * up, 30.0F * up, 0.0F);
      p.left.set(84.0F * up, -6.0F * up, 8.0F);
      p.tilt = (-10.0F + 4.0F * s) * up;
      p.nod = -6.0F * up;
      p.lean = 5.0F * s * up;
      p.side = 1.6F * s * up;
      p.lift = 2.2F * hop * up;
      p.squat = 0.08F * (1.0F - hop) * up;
      p.legR.set(10.0F * Math.max(0.0F, s) * up, 0.0F, 4.0F + 10.0F * Math.max(0.0F, s) * up);
      p.legL.set(10.0F * Math.max(0.0F, -s) * up, 0.0F, 4.0F + 10.0F * Math.max(0.0F, -s) * up);
   }

   private static void laugh(Pose p, float t) {
      float in = key(t, 0.0F, 0.0F, 0.3F, 1.0F, 2.5F, 1.0F, 2.8F, 0.0F);
      float k = t * 3.4F;
      float c = bump(k);
      p.right.set(34.0F * in, 44.0F * in, 4.0F);
      p.left.set(34.0F * in, 44.0F * in, 4.0F);
      p.bend = (-8.0F + 18.0F * c) * in;
      p.nod = (-18.0F + 20.0F * c) * in;
      p.shrugR = p.shrugL = 1.2F * c * in;
      p.squat = 0.05F * c * in;
      p.lean = 3.0F * sin(k / 3.0F) * in;
      p.legR.out = p.legL.out = 3.0F;
   }

   private static void thumbs(Pose p, float t) {
      stand(p, t);
      float up = key(t, 0.0F, 0.0F, 0.25F, 1.1F, 0.4F, 1.0F, 1.8F, 1.0F, 2.2F, 0.0F);
      p.right.set((74.0F + 6.0F * bump(t * 2.4F)) * up, 10.0F * up, 6.0F);
      p.nod = (4.0F + 8.0F * bump(t * 1.2F)) * up;
      p.tilt = 6.0F * up;
      p.turn = 6.0F * up;
   }

   private static void heart(Pose p, float t) {
      float up = key(t, 0.0F, 0.0F, 0.35F, 1.04F, 0.5F, 1.0F, 2.4F, 1.0F, 2.8F, 0.0F);
      float s = sin(t * 0.9F);
      p.right.set(150.0F * up, 34.0F * up, 6.0F * up);
      p.left.set(150.0F * up, 34.0F * up, 6.0F * up);
      p.lean = 5.0F * s * up;
      p.tilt = 8.0F * s * up;
      p.nod = -8.0F * up;
      p.legR.out = p.legL.out = 2.0F;
   }

   private static void flex(Pose p, float t) {
      float up = key(t, 0.0F, 0.0F, 0.3F, 1.0F, 2.3F, 1.0F, 2.6F, 0.0F);
      float pump = bump(t * 1.6F);
      p.right.set(-10.0F * up, 0.0F, (100.0F + 22.0F * pump) * up);
      p.left.set(-10.0F * up, 0.0F, (100.0F + 22.0F * (1.0F - pump)) * up);
      p.bend = -7.0F * up;
      p.shrugR = 1.5F * pump * up;
      p.shrugL = 1.5F * (1.0F - pump) * up;
      p.turn = 8.0F * (pump - 0.5F) * up;
      p.nod = -5.0F * up;
      p.legR.out = p.legL.out = 6.0F * up;
      p.squat = 0.05F * up;
   }

   private static void cry(Pose p, float t) {
      float u = key(t, 0.0F, 0.0F, 0.35F, 1.0F, 2.7F, 1.0F, 3.0F, 0.0F);
      float sob = sin(t * 5.5F);
      p.right.set(118.0F * u, 30.0F * u, 0.0F);
      p.left.set(118.0F * u, 30.0F * u, 0.0F);
      p.nod = (22.0F + 2.0F * sob) * u;
      p.bend = 8.0F * u;
      p.shrugR = p.shrugL = (0.6F + 0.6F * sob) * u;
      p.squat = 0.04F * u;
      p.legR.out = p.legL.out = 1.0F;
   }

   private static void hips(Pose p, float left) {
      float a = (float)Math.toDegrees(Math.atan(left / 12.0F));
      p.side = left;
      p.legR.out += a;
      p.legL.out -= a;
      p.lean = -a;
   }

   private static void floss(Pose p, float t) {
      float u = t * 1.25F;
      float x = (float)(Math.tanh(1.7 * Math.cos(u * Math.PI * 2.0)) / Math.tanh(1.7));
      float zr = (float)Math.tanh(2.5 * Math.sin(u * Math.PI));
      float zl = (float)Math.tanh(2.5 * Math.sin((u - 0.5F) * Math.PI));
      p.right.set(zr > 0.0F ? 30.0F * zr : 25.0F * zr, 0.0F, 2.0F + 46.0F * x);
      p.left.set(zl > 0.0F ? 30.0F * zl : 25.0F * zl, 0.0F, 2.0F - 46.0F * x);
      p.legR.out = p.legL.out = 5.0F;
      hips(p, 3.2F * x);
      p.tilt = 9.0F * x;
      p.turn = 5.0F * (zr - zl) * 0.5F;
      p.squat = 0.05F + 0.05F * (1.0F - x * x);
      p.nod = -3.0F;
   }

   private static void running(Pose p, float t) {
      float b = t * 1.8F;
      float s = sin(b);
      float up = Math.max(0.0F, s);
      float dn = Math.max(0.0F, -s);
      float d = bump(b * 2.0F);
      p.legR.set(70.0F * up - 18.0F * dn, 0.0F, 4.0F);
      p.legL.set(70.0F * dn - 18.0F * up, 0.0F, 4.0F);
      p.lift = 1.5F * (1.0F - d);
      p.squat = 0.1F * d;
      p.right.set(40.0F - 40.0F * s, 10.0F, 8.0F);
      p.left.set(40.0F + 40.0F * s, 10.0F, 8.0F);
      p.bend = 8.0F;
      p.nod = -6.0F + 6.0F * d;
      p.turn = 6.0F * s;
   }

   private static void pump(Pose p, float t) {
      float b = t * 2.2F;
      float w = sin(b / 2.0F);
      float r = Math.max(0.0F, w);
      float l = Math.max(0.0F, -w);
      float d = bump(b);
      p.right.set(30.0F * r, 0.0F, 20.0F + 140.0F * r);
      p.left.set(30.0F * l, 0.0F, 20.0F + 140.0F * l);
      p.lift = 3.0F * Math.abs(w);
      p.squat = 0.12F * d;
      p.nod = -10.0F + 12.0F * d;
      p.lean = 4.0F * w;
      p.legR.out = p.legL.out = 5.0F;
   }

   private static void sway(Pose p, float t) {
      float b = t * 0.55F;
      float s = sin(b);
      p.right.set(0.0F, 0.0F, 160.0F + 10.0F * s);
      p.left.set(0.0F, 0.0F, 160.0F - 10.0F * s);
      p.lean = 12.0F * s;
      p.side = 1.8F * s;
      p.roll = -4.0F * s;
      p.tilt = -8.0F * s;
      p.nod = -10.0F;
      p.squat = 0.06F * bump(b * 2.0F);
      p.legR.out = p.legL.out = 6.0F;
   }

   private static void lshow(Pose p, float t) {
      float b = t * 2.0F;
      float part = frac(b / 8.0F) * 8.0F;
      float d = bump(b);
      float s = sin(b / 2.0F + 1.0E-4F);
      float kicks = key(part, 0.0F, 0.0F, 0.3F, 1.0F, 3.8F, 1.0F, 4.2F, 0.0F);
      float laugh = key(part, 3.8F, 0.0F, 4.3F, 1.0F, 5.7F, 1.0F, 6.1F, 0.0F);
      float turn = ease((part - 6.0F) / 1.8F);
      float jump = part > 6.0F ? (float)Math.sin(Math.PI * Math.min(1.0F, (part - 6.0F) / 1.8F)) : 0.0F;
      float r = Math.max(0.0F, s) * kicks;
      float l = Math.max(0.0F, -s) * kicks;
      p.right.set(138.0F, 30.0F, 0.0F);
      p.left.set(88.0F * laugh + 10.0F * jump, -6.0F * laugh, 14.0F + 70.0F * r + 20.0F * l - 10.0F * laugh + 18.0F * laugh * (1.0F - d) + 130.0F * jump);
      p.legR.set(14.0F * r + 10.0F * jump, 0.0F, 4.0F + 46.0F * r);
      p.legL.set(14.0F * l + 30.0F * jump, 0.0F, 4.0F + 46.0F * l);
      p.lean = 13.0F * r - 13.0F * l;
      p.side = 1.5F * (r - l);
      p.tilt = -8.0F * r + 8.0F * l + 10.0F * laugh * sin(b);
      p.bend = -4.0F * kicks + (20.0F + 8.0F * d) * laugh;
      p.nod = -6.0F * kicks + (-22.0F + 10.0F * d) * laugh;
      p.turn = -12.0F * laugh;
      p.lift = 3.0F * (r + l) + 9.0F * jump;
      p.squat = 0.14F * (1.0F - Math.abs(s)) * kicks + (0.06F + 0.08F * d) * laugh;
      p.spin = 360.0F * turn;
   }

   private static void buddy(Pose p, float t) {
      float b = t * 2.4F;
      float s = sin(b / 2.0F);
      float d = bump(b);
      float up = Math.max(0.0F, s);
      float dn = Math.max(0.0F, -s);
      float c = key(frac(b / 4.0F) * 4.0F, 2.5F, 0.0F, 3.1F, 1.0F, 3.5F, 1.0F, 4.0F, 0.0F);
      p.right.set(mix(45.0F * s, 0.0F, c), mix(10.0F, 0.0F, c), mix(8.0F, 168.0F, c));
      p.left.set(mix(-45.0F * s, 0.0F, c), mix(10.0F, 0.0F, c), mix(8.0F, 168.0F, c));
      p.legR.set(55.0F * up * (1.0F - c), 0.0F, 3.0F);
      p.legL.set(55.0F * dn * (1.0F - c), 0.0F, 3.0F);
      p.lift = 2.0F * (1.0F - d) + 2.5F * c;
      p.squat = 0.1F * d * (1.0F - c);
      p.nod = -6.0F + 5.0F * d - 10.0F * c;
      p.turn = 10.0F * s * (1.0F - c);
      p.lean = 3.0F * s;
   }

   private static void kickstep(Pose p, float t) {
      float b = t * 2.0F;
      float s = snap(b / 2.0F);
      float up = Math.max(0.0F, s);
      float dn = Math.max(0.0F, -s);
      float d = bump(b);
      p.legR.set(75.0F * up, 0.0F, 3.0F);
      p.legL.set(75.0F * dn, 0.0F, 3.0F);
      p.right.set(90.0F * dn, 15.0F * dn, 10.0F);
      p.left.set(90.0F * up, 15.0F * up, 10.0F);
      p.bend = -4.0F * d;
      p.turn = -12.0F * s;
      p.lift = 1.2F * (1.0F - d);
      p.nod = -4.0F;
   }

   private static void wobble(Pose p, float t) {
      float b = t * 2.6F;
      float s = sin(b);
      float c = sin(b + 0.25F);
      p.roll = 6.0F * s;
      p.lean = -8.0F * c;
      p.tilt = 10.0F * sin(b + 0.5F);
      p.turn = 8.0F * sin(b * 0.5F);
      p.side = 1.2F * s;
      p.squat = 0.08F + 0.06F * bump(b * 2.0F);
      p.right.set(20.0F + 15.0F * c, 10.0F, 25.0F + 20.0F * s);
      p.left.set(20.0F - 15.0F * c, 10.0F, 25.0F - 20.0F * s);
      p.shrugR = Math.max(0.0F, s);
      p.shrugL = Math.max(0.0F, -s);
      p.legR.out = p.legL.out = 5.0F + 3.0F * s;
      p.nod = -3.0F;
   }

   private static void moonwalk(Pose p, float t) {
      float b = t * 1.75F;
      float part = frac(b / 16.0F) * 16.0F;
      float half = part % 8.0F;
      float dir = part < 8.0F ? 1.0F : -1.0F;
      float go = ease(half / 0.6F) * (1.0F - ease((half - 5.6F) / 0.5F));
      float turn = ease((half - 6.0F) / 1.6F);
      float s = sin(b / 2.0F);
      float d = bump(b);
      p.spin = part < 8.0F ? mix(78.0F, 282.0F, turn) : mix(-78.0F, 78.0F, turn);
      p.side = dir * mix(9.0F, -9.0F, Math.max(0.0F, Math.min(1.0F, half / 6.0F)));
      p.legR.set(24.0F * s * go, 0.0F, 2.0F);
      p.legL.set(-24.0F * s * go, 0.0F, 2.0F);
      p.bend = 9.0F * go + 4.0F * d * (1.0F - go);
      p.right.set(148.0F, 24.0F, 0.0F);
      p.left.set(-28.0F * s * go, 0.0F, 6.0F + 62.0F * (1.0F - go) * bump(Math.min(1.0F, Math.max(0.0F, (half - 5.8F) / 2.1F))));
      p.nod = 12.0F + 5.0F * d * go;
      p.squat = 0.04F + 0.03F * d * go;
      p.lift = 1.5F * (1.0F - go) * bump(turn);
   }

   private static void crab(Pose p, float t) {
      float b = t * 2.1F;
      float part = frac(b / 8.0F) * 8.0F;
      float half = part % 4.0F;
      float dir = part < 4.0F ? 1.0F : -1.0F;
      float walk = 1.0F - key(half, 2.8F, 0.0F, 3.0F, 1.0F, 3.85F, 1.0F, 4.0F, 0.0F);
      float d = bump(b);
      float clack = bump(b * 2.0F);
      float s = sin(b);
      p.side = dir * mix(-8.0F, 8.0F, ease(half / 3.0F));
      p.squat = 0.24F + 0.05F * d;
      p.legR.set(6.0F, 0.0F, 24.0F + 12.0F * s * dir * walk);
      p.legL.set(6.0F, 0.0F, 24.0F - 12.0F * s * dir * walk);
      float pinch = mix(8.0F * d, 34.0F * clack, 1.0F - walk);
      p.right.set(8.0F, 0.0F, 118.0F + pinch + 10.0F * s * walk);
      p.left.set(8.0F, 0.0F, 118.0F + pinch - 10.0F * s * walk);
      p.shrugR = p.shrugL = 1.2F;
      p.roll = -5.0F * dir * walk * Math.abs(s);
      p.lean = 6.0F * s * walk;
      p.tilt = 12.0F * dir * (1.0F - walk) - 5.0F * s * walk;
      p.nod = -8.0F + 6.0F * clack * (1.0F - walk);
      p.bend = 5.0F;
   }

   private EmoteMoves() {
   }

   public record Def(String id, String en, String de, float seconds, float nameDrop, float follow, EmoteMoves.Move move) {
      public boolean media() {
         return this.id.startsWith("d_");
      }

      public boolean premium() {
         return this.id.startsWith("v_");
      }

      public boolean loop() {
         return this.seconds <= 0.0F;
      }

      public String title() {
         return Lang.t(this.en, this.de);
      }
   }

   @FunctionalInterface
   public interface Move {
      void pose(Pose var1, float var2);
   }
}
