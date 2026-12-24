package com.astra.studio.cosmetic;

import net.minecraft.client.model.geom.ModelPart;

final class BlockGear {
   private static final float Z = -4.95F;
   private static final float PX = 0.5F;
   private static final Cosmetics.Mat WHITE = Cosmetics.m(-592138, -1776412, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat RED = Cosmetics.m(-2740175, -5825250, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat GOLD_DARK = Cosmetics.m(-5736433, -7708920, Cosmetics.Pattern.NOISE);

   private BlockGear() {
   }

   private static Cosmetics.Builder arms(Cosmetics.Builder b, float y, Cosmetics.Mat mat) {
      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -5.05F : 4.65F, y, -4.85F, 0.4F, 0.6F, 6.2F, mat).box(s < 0 ? -5.05F : 4.65F, y + 0.4F, 0.75F, 0.4F, 1.0F, 0.6F, mat);
      }

      return b;
   }

   private static Cosmetics.Mat tinted(int color) {
      return Cosmetics.dye(Cosmetics.m(color, color, Cosmetics.Pattern.SHINE));
   }

   static void sunglasses(Cosmetics.Builder b) {
      BlockWear.pix(
         b,
         -4.75F,
         -5.6F,
         -4.95F,
         0.4F,
         0.5F,
         "fffffffffffffffffff\nfllllllllfllllllllf\n.lwwllll...lwwllll.\n.llwllll...llwllll.\n..lllll.....lllll..",
         "flw",
         Cosmetics.FRAME,
         Cosmetics.LENS_DARK,
         WHITE
      );
      arms(b, -5.6F, Cosmetics.FRAME).done();
   }

   static void glasses3d(Cosmetics.Builder b) {
      BlockWear.pix(
         b,
         -4.75F,
         -5.6F,
         -4.95F,
         0.4F,
         0.5F,
         "wwwwwwwwwwwwwwwwwww\nwrrrrrrrwwwcccccccw\nwrkrrrrrw.wckcccccw\nwrrrrrrrw.wcccccccw\nwwwwwwwww.wwwwwwwww",
         "wrck",
         Cosmetics.FRAME_WHITE,
         Cosmetics.LENS_RED,
         Cosmetics.LENS_CYAN,
         WHITE
      );
      arms(b, -5.6F, Cosmetics.FRAME_WHITE).done();
   }

   static void skiGoggles(Cosmetics.Builder b) {
      BlockWear.band(b, -5.4F, 1.7F, 4.9F, 0.35F, Cosmetics.STRAP_BLUE);
      BlockWear.pix(
         b,
         -4.5F,
         -6.4F,
         -5.7F,
         0.9F,
         0.5F,
         ".ffffffffffffffff.\nffooooooooooooooff\nfooowwooooooooooof\nfoowwoooooooowooof\nfoooooooooooooooof\n.fooooooffoooooof.\n..ffffff..ffffff..",
         "fow",
         Cosmetics.FRAME,
         Cosmetics.LENS_GOLD,
         WHITE
      );
      b.box(-1.2F, -4.6F, 4.75F, 2.4F, 0.9F, 0.35F, Cosmetics.FRAME).done();
   }

   static void monocle(Cosmetics.Builder b) {
      BlockWear.pix(b, 0.5F, -5.9F, -4.95F, 0.4F, 0.5F, "..ggg..\n.g...g.\ng.....g\ng.....g\ng.....g\n.g...g.\n..ggg..", "g", Cosmetics.GOLD);
      b.box(1.2F, -5.2F, -4.83F, 0.5F, 0.5F, 0.15F, WHITE).box(1.7F, -4.7F, -4.83F, 0.4F, 0.4F, 0.15F, WHITE);
      b.group("chain", 3.8F, -3.6F, -4.75F, 0.0F, 0.0F, 0.0F);

      for (int i = 0; i < 6; i++) {
         b.box(i % 2 == 0 ? -0.2F : -0.1F, i * 0.7F, i % 2 == 0 ? -0.1F : -0.2F, i % 2 == 0 ? 0.4F : 0.2F, 0.7F, i % 2 == 0 ? 0.2F : 0.4F, Cosmetics.GOLD);
      }

      b.box(-0.4F, 4.2F, -0.2F, 0.8F, 0.8F, 0.4F, Cosmetics.GOLD)
         .anim((p, age, walk) -> p.get("chain").zRot = -0.05F + (float)Math.sin(age * 0.25F) * (0.03F + walk * 0.2F))
         .done();
   }

   static void eyePatch(Cosmetics.Builder b) {
      BlockWear.band(b, -6.5F, 0.6F, 4.85F, 0.3F, Cosmetics.FRAME);
      BlockWear.pix(
         b, 0.5F, -6.0F, -5.0499997F, 0.5F, 0.5F, "bbbbbbb\nbssssbb\nbsbbbsb\n.bsbbb.\n.bbbbb.\n..bbb..", "bs", Cosmetics.FRAME, Cosmetics.LEATHER_DARK
      );
      b.done();
   }

   static void clownNose(Cosmetics.Builder b) {
      b.box(-1.0F, -4.0F, -6.0F, 2.0F, 2.0F, 2.0F, Cosmetics.NOSE_RED)
         .box(-1.3F, -3.6F, -5.6F, 0.3F, 1.2F, 1.2F, Cosmetics.NOSE_RED)
         .box(1.0F, -3.6F, -5.6F, 0.3F, 1.2F, 1.2F, Cosmetics.NOSE_RED)
         .box(-0.6F, -4.3F, -5.6F, 1.2F, 0.3F, 1.2F, Cosmetics.NOSE_RED)
         .box(-0.6F, -2.0F, -5.6F, 1.2F, 0.3F, 1.2F, Cosmetics.NOSE_RED)
         .box(-0.6F, -3.6F, -6.3F, 1.2F, 1.2F, 0.3F, Cosmetics.NOSE_RED)
         .box(-0.7F, -3.7F, -6.4F, 0.5F, 0.5F, 0.15F, WHITE)
         .done();
   }

   static void mustache(Cosmetics.Builder b) {
      BlockWear.pix(
         b,
         -4.25F,
         -3.5F,
         -5.0499997F,
         0.7F,
         0.5F,
         "m...............m\nm....mmm.mmm....m\nmm.mmmmmmmmmmm.mm\n.mmmmmmmmmmmmmmm.\n..mmmmm...mmmmm..",
         "m",
         Cosmetics.MUSTACHE
      );
      b.done();
   }

   static void ninja(Cosmetics.Builder b) {
      BlockWear.slab(b, -3.9F, 4.2F, 4.65F, Cosmetics.MASK);
      b.box(-4.2F, -3.3F, -4.95F, 8.4F, 0.5F, 0.35F, Cosmetics.MASK).box(-3.4F, -1.9F, -4.9F, 6.8F, 0.5F, 0.3F, Cosmetics.MASK);
      BlockWear.band(b, -7.2F, 1.6F, 4.75F, 0.4F, Cosmetics.MASK);
      b.box(-2.2F, -7.1F, -5.0F, 4.4F, 1.4F, 0.35F, Cosmetics.METAL)
         .box(-1.9F, -6.6F, -5.1F, 0.4F, 0.4F, 0.15F, Cosmetics.FRAME)
         .box(1.5F, -6.6F, -5.1F, 0.4F, 0.4F, 0.15F, Cosmetics.FRAME)
         .box(-0.8F, -6.6F, -5.1F, 1.6F, 0.4F, 0.15F, Cosmetics.FRAME)
         .box(-0.8F, -7.1F, 4.7F, 1.6F, 1.5F, 0.8F, Cosmetics.MASK)
         .group("e1", -0.4F, -6.2F, 5.2F, 0.9F, -0.2F, 0.2F)
         .box(-0.6F, 0.0F, -0.15F, 1.2F, 4.2F, 0.3F, Cosmetics.MASK)
         .group("e2", 0.4F, -6.2F, 5.2F, 0.7F, 0.2F, -0.2F)
         .box(-0.6F, 0.0F, -0.15F, 1.2F, 3.4F, 0.3F, Cosmetics.MASK)
         .anim((p, age, walk) -> {
            p.get("e1").xRot = 0.5F + walk * 0.7F + (float)Math.sin(age * 0.4F) * 0.1F * (0.3F + walk);
            p.get("e2").xRot = 0.35F + walk * 0.7F + (float)Math.sin(age * 0.4F + 1.3F) * 0.1F * (0.3F + walk);
         })
         .done();
   }

   static void hearts(Cosmetics.Builder b) {
      Cosmetics.Mat frame = tinted(-41056);
      Cosmetics.Mat lens = Cosmetics.m(-8775614, -10612944, Cosmetics.Pattern.SHINE);

      for (int s = -1; s <= 1; s += 2) {
         BlockWear.pix(
            b,
            s < 0 ? -4.4F : 0.4F,
            -6.2F,
            -4.95F,
            0.45F,
            0.5F,
            ".ff..ff.\nfllffllf\nflllwllf\nfllllwlf\n.fllllf.\n..fllf..\n...ff...",
            "flw",
            frame,
            lens,
            WHITE
         );
      }

      b.box(-0.4F, -5.3F, -4.8999996F, 0.8F, 0.5F, 0.3F, frame);
      arms(b, -5.5F, frame).done();
   }

   static void stars(Cosmetics.Builder b) {
      Cosmetics.Mat frame = tinted(-15814);
      Cosmetics.Mat lens = Cosmetics.m(-9814264, -11653884, Cosmetics.Pattern.SHINE);

      for (int s = -1; s <= 1; s += 2) {
         BlockWear.pix(
            b,
            s < 0 ? -4.9F : 0.4F,
            -6.9F,
            -4.95F,
            0.45F,
            0.5F,
            "....f....\n...fff...\nffffwffff\n.fllwllf.\n..fllwf..\n.flllllf.\n.fff.fff.\n.f.....f.",
            "flw",
            frame,
            lens,
            WHITE
         );
      }

      b.box(-0.6F, -5.8F, -4.8999996F, 1.2F, 0.5F, 0.3F, frame);
      arms(b, -5.9F, frame).done();
   }

   static void round(Cosmetics.Builder b) {
      Cosmetics.Mat frame = tinted(-2512578);
      Cosmetics.Mat lens = Cosmetics.m(-13734029, -14593193, Cosmetics.Pattern.SHINE);

      for (int s = -1; s <= 1; s += 2) {
         BlockWear.pix(
            b, s < 0 ? -4.2F : 0.7F, -6.0F, -4.95F, 0.4F, 0.5F, "..fff..\n.flllf.\nflwwllf\nflwlllf\nflllllf\n.flllf.\n..fff..", "flw", frame, lens, WHITE
         );
      }

      b.box(-0.7F, -5.0F, -4.8999996F, 1.4F, 0.5F, 0.3F, frame);
      arms(b, -5.0F, frame).done();
   }

   static void shutter(Cosmetics.Builder b) {
      Cosmetics.Mat frame = tinted(-45136);

      for (int s = -1; s <= 1; s += 2) {
         BlockWear.pix(b, s < 0 ? -4.5F : 0.5F, -6.0F, -4.95F, 0.4F, 0.5F, "ffffffff\nf......f\nffffffff\nf......f\nffffffff\nf......f\n.ffffff.", "f", frame);
      }

      b.box(-0.5F, -5.5F, -4.8999996F, 1.0F, 0.5F, 0.3F, frame);
      arms(b, -5.9F, frame).done();
   }

   static void masquerade(Cosmetics.Builder b) {
      Cosmetics.Mat silk = tinted(-7655480);
      Cosmetics.Mat feather = Cosmetics.dye(Cosmetics.m(-4825872, -9822304, Cosmetics.Pattern.FEATHER));
      BlockWear.pix(
         b,
         -5.0F,
         -6.6F,
         -4.95F,
         0.45F,
         0.5F,
         "gg................gg\ngmg......gg......gmg\ngmmggggggggggggggmmg\ngmmmmmmmmmmmmmmmmmmg\ngmm....gmmmmg....mmg\n.gm....gmmmmg....mg.\n.gmggggmmmmmmggggmg.\n..gmmmmmggggmmmmmg..\n...ggggg....ggggg...",
         "gm",
         Cosmetics.GOLD,
         silk
      );
      b.box(-0.6F, -6.2F, -5.1499996F, 1.2F, 1.2F, 0.4F, Cosmetics.GEM_RED);
      float[] turn = new float[]{-0.15F, 0.25F, 0.65F};
      float[] len = new float[]{4.2F, 5.0F, 4.0F};

      for (int i = 0; i < 3; i++) {
         b.group("f" + i, 4.0F, -6.0F, -4.45F + i * 0.35F, 0.0F, 0.0F, turn[i])
            .box(-0.6F, -len[i], -0.12F, 1.2F, len[i], 0.24F, i == 1 ? feather : silk)
            .box(-0.35F, -len[i] - 0.7F, -0.1F, 0.7F, 0.7F, 0.2F, Cosmetics.GOLD);
      }

      b.anim((p, age, walk) -> {
         for (int ix = 0; ix < 3; ix++) {
            p.get("f" + ix).zRot = turn[ix] + (float)Math.sin(age * 0.1F + ix * 0.7F) * (0.03F + walk * 0.08F);
         }
      });
      arms(b.group("arms", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F), -5.4F, Cosmetics.GOLD).done();
   }

   static void cyberVisor(Cosmetics.Builder b) {
      Cosmetics.Mat lit = Cosmetics.dye(Cosmetics.glow(-13639425, -2557185, Cosmetics.Pattern.SHINE));
      Cosmetics.Mat shell = Cosmetics.m(-14998736, -14011066, Cosmetics.Pattern.SHINE);
      b.box(-4.9F, -6.3F, -5.3F, 9.8F, 0.6F, 0.8F, shell)
         .box(-4.4F, -3.5F, -5.2F, 8.8F, 0.5F, 0.7F, shell)
         .box(-4.8F, -5.7F, -5.1F, 9.6F, 2.2F, 0.4F, lit)
         .box(-0.4F, -4.2F, -5.35F, 0.8F, 0.9F, 0.4F, shell);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -5.2F : 4.7F, -6.3F, -4.8F, 0.5F, 0.6F, 5.2F, shell)
            .box(s < 0 ? -5.1F : 4.7F, -5.7F, -4.7F, 0.4F, 1.6F, 2.6F, lit)
            .box(s < 0 ? -5.5F : 4.7F, -6.5F, -0.6F, 0.8F, 2.9F, 2.6F, shell)
            .box(s < 0 ? -5.65F : 5.5F, -5.6F, 0.1F, 0.15F, 1.1F, 1.1F, lit);
      }

      b.done();
   }

   static void vipShades(Cosmetics.Builder b) {
      Cosmetics.Mat gold = tinted(-868018);
      Cosmetics.Mat lens = Cosmetics.m(-15264993, -13884360, Cosmetics.Pattern.SHINE);
      Cosmetics.Mat lit = Cosmetics.dye(Cosmetics.glow(-10125, -2866, Cosmetics.Pattern.SHINE));
      Cosmetics.Mat ice = Cosmetics.glow(-7346433, -1, Cosmetics.Pattern.SHINE);
      BlockWear.pix(
         b,
         -5.0F,
         -6.0F,
         -4.95F,
         0.5F,
         0.5F,
         "gggggggggggggggggggg\ngllllllllggllllllllg\ngllllllllggllllllllg\ngllllllllggllllllllg\n.gllllllg..gllllllg.\n..gggggg....gggggg..",
         "gl",
         gold,
         lens
      );
      BlockWear.pix(b, 0.95F, -5.35F, -5.0499997F, 0.2F, 0.36F, "v.v.v.vv.\nv.v.v.v.v\nv.v.v.vv.\n.v..v.v..", "v", lit);
      b.box(-4.1F, -5.3F, -5.0099998F, 0.5F, 0.5F, 0.1F, WHITE).box(-3.6F, -4.8F, -5.0099998F, 0.5F, 0.5F, 0.1F, WHITE);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s * 4.6F - 0.45F, -6.3F, -5.2F, 0.9F, 0.9F, 0.5F, ice);
      }

      arms(b, -5.9F, gold).done();
   }

   static void backpack(Cosmetics.Builder b) {
      b.box(-3.8F, 1.2F, 2.1F, 7.6F, 8.4F, 3.4F, Cosmetics.CANVAS)
         .box(-3.4F, 0.6F, 2.1F, 6.8F, 0.6F, 3.0F, Cosmetics.CANVAS)
         .box(-4.0F, 0.9F, 2.0F, 8.0F, 3.0F, 3.8F, Cosmetics.CANVAS_DARK)
         .box(-2.8F, 5.2F, 5.4F, 5.6F, 3.8F, 1.2F, Cosmetics.CANVAS)
         .box(-3.0F, 4.9F, 5.4F, 6.0F, 1.3F, 1.4F, Cosmetics.CANVAS_DARK)
         .box(-0.5F, 5.8F, 6.7F, 1.0F, 1.0F, 0.3F, Cosmetics.GOLD)
         .box(-5.0F, 5.2F, 2.6F, 1.3F, 3.8F, 2.4F, Cosmetics.CANVAS_DARK)
         .box(3.7F, 5.2F, 2.6F, 1.3F, 3.8F, 2.4F, Cosmetics.CANVAS_DARK);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s < 0 ? -2.7F : 1.9F, 0.8F, 5.6F, 0.8F, 4.1F, 0.4F, Cosmetics.STRAP)
            .box(s < 0 ? -2.8F : 1.8F, 3.6F, 5.8F, 1.0F, 1.0F, 0.4F, Cosmetics.METAL)
            .box(s < 0 ? -3.2F : 2.0F, 0.0F, -2.4F, 1.2F, 6.4F, 0.4F, Cosmetics.STRAP)
            .box(s < 0 ? -3.2F : 2.0F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, Cosmetics.STRAP);
      }

      b.box(-4.4F, -1.5F, 2.6F, 8.8F, 2.2F, 2.2F, Cosmetics.BAND_RED)
         .box(-4.4F, -1.2F, 2.3F, 8.8F, 1.6F, 2.8F, Cosmetics.BAND_RED)
         .box(-4.6F, -0.9F, 3.2F, 9.2F, 1.0F, 1.0F, Cosmetics.FRAME_WHITE)
         .box(-2.7F, -1.7F, 2.2F, 0.8F, 2.6F, 3.0F, Cosmetics.STRAP)
         .box(1.9F, -1.7F, 2.2F, 0.8F, 2.6F, 3.0F, Cosmetics.STRAP)
         .done();
   }

   static void jetpack(Cosmetics.Builder b) {
      for (int s = -1; s <= 1; s += 2) {
         float x = s * 2.3F;
         b.box(x - 1.9F, 1.6F, 2.6F, 3.8F, 7.0F, 2.8F, Cosmetics.JET_METAL)
            .box(x - 1.4F, 1.6F, 2.1F, 2.8F, 7.0F, 3.8F, Cosmetics.JET_METAL)
            .box(x - 1.5F, 0.6F, 2.5F, 3.0F, 1.0F, 3.0F, RED)
            .box(x - 0.9F, -0.1F, 3.1F, 1.8F, 0.7F, 1.8F, RED)
            .box(x - 2.0F, 3.2F, 2.0F, 4.0F, 0.8F, 4.0F, RED)
            .box(x - 1.4F, 8.6F, 2.6F, 2.8F, 0.8F, 2.8F, Cosmetics.JET_DARK)
            .box(x - 1.8F, 9.4F, 2.2F, 3.6F, 1.0F, 3.6F, Cosmetics.JET_DARK)
            .box(s < 0 ? x - 3.0F : x + 1.9F, 6.2F, 3.6F, 1.1F, 2.6F, 0.8F, RED)
            .box(s < 0 ? x - 3.5F : x + 3.0F, 7.4F, 3.6F, 0.5F, 2.0F, 0.8F, RED)
            .box(s < 0 ? -3.2F : 2.0F, 0.0F, -2.4F, 1.2F, 7.0F, 0.4F, Cosmetics.STRAP)
            .box(s < 0 ? -3.2F : 2.0F, -0.4F, -2.4F, 1.2F, 0.4F, 4.8F, Cosmetics.STRAP);
      }

      b.box(-0.7F, 2.4F, 2.0F, 1.4F, 5.4F, 2.4F, Cosmetics.JET_DARK)
         .box(-0.5F, 4.4F, 4.3F, 1.0F, 1.0F, 0.3F, Cosmetics.LENS_GLASS)
         .box(-0.5F, 6.0F, 4.3F, 1.0F, 0.6F, 0.3F, Cosmetics.HALO)
         .box(-2.0F, 4.6F, -2.5F, 4.0F, 1.0F, 0.4F, Cosmetics.STRAP)
         .box(-0.7F, 4.4F, -2.75F, 1.4F, 1.4F, 0.4F, Cosmetics.METAL)
         .group("flame", 0.0F, 10.4F, 4.0F, 0.0F, 0.0F, 0.0F);
      Cosmetics.Mat core = Cosmetics.glow(-3136, -1, Cosmetics.Pattern.NOISE);
      Cosmetics.Mat hot = Cosmetics.glow(-19712, -30178, Cosmetics.Pattern.GRADIENT);
      Cosmetics.Mat tip = Cosmetics.glow(-43230, -2082288, Cosmetics.Pattern.NOISE);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s * 2.3F - 1.0F, 0.0F, -1.0F, 2.0F, 1.0F, 2.0F, core)
            .box(s * 2.3F - 0.8F, 1.0F, -0.8F, 1.6F, 1.2F, 1.6F, hot)
            .box(s * 2.3F - 0.4F, 2.2F, -0.4F, 0.8F, 1.1F, 0.8F, tip);
      }

      b.anim((p, age, walk) -> {
         ModelPart flame = p.get("flame");
         float boost = Cosmetics.live ? Math.max(CosmeticMotion.flapBoost(age), CosmeticMotion.glide(age) * 0.6F) : 0.0F;
         float flick = (float)Math.abs(Math.sin(age * 0.9F));
         flame.yScale = 0.5F + 0.3F * flick + boost * (1.7F + 0.6F * flick);
         flame.zScale = 0.85F + 0.35F * boost;
      }).done();
   }

   static void quiver(Cosmetics.Builder b) {
      b.group("quiver", 0.4F, 1.0F, 2.1F, 0.0F, 0.0F, 0.5F)
         .box(-1.9F, 0.6F, 0.0F, 3.8F, 9.0F, 3.0F, Cosmetics.LEATHER)
         .box(-1.5F, 9.6F, 0.3F, 3.0F, 0.7F, 2.4F, Cosmetics.LEATHER_DARK)
         .box(-2.2F, 0.0F, -0.2F, 4.4F, 1.2F, 3.5F, Cosmetics.LEATHER_DARK)
         .box(-2.1F, 6.6F, -0.1F, 4.2F, 0.9F, 3.3F, Cosmetics.LEATHER_DARK)
         .box(-0.5F, 6.4F, 3.1F, 1.0F, 1.3F, 0.3F, Cosmetics.GOLD);
      float[][] at = new float[][]{{-1.2F, 0.7F, 3.4F}, {0.1F, 1.6F, 4.2F}, {1.2F, 0.6F, 3.0F}, {-0.5F, 2.3F, 2.6F}};

      for (int i = 0; i < at.length; i++) {
         float x = at[i][0];
         float z = at[i][1];
         float h = at[i][2];
         Cosmetics.Mat f = i % 2 == 0 ? Cosmetics.FUR_WHITE : Cosmetics.BAND_RED;
         b.box(x - 0.2F, -h, z - 0.2F, 0.4F, h, 0.4F, Cosmetics.WOOD)
            .box(x - 0.7F, -h - 0.3F, z - 0.1F, 1.4F, 1.8F, 0.2F, f)
            .box(x - 0.1F, -h - 0.3F, z - 0.7F, 0.2F, 1.8F, 1.4F, f);
      }

      b.box(-3.4F, 0.4F, -4.5F, 1.1F, 1.1F, 6.6F, Cosmetics.STRAP).done();
   }

   static void sword(Cosmetics.Builder b) {
      Cosmetics.Mat edge = Cosmetics.dye(Cosmetics.m(-4654081, -1507329, Cosmetics.Pattern.SHINE));
      Cosmetics.Mat blade = Cosmetics.dye(Cosmetics.m(-11677471, -7673100, Cosmetics.Pattern.SHINE));
      Cosmetics.Mat deep = Cosmetics.dye(Cosmetics.m(-14708829, -15305338, Cosmetics.Pattern.NOISE));
      b.group("sword", 0.0F, 6.0F, 2.6F, 0.0F, 0.0F, 0.7F)
         .box(-0.5F, -11.6F, 0.0F, 1.0F, 13.2F, 0.7F, blade)
         .box(-1.2F, -10.8F, 0.1F, 0.7F, 12.4F, 0.5F, edge)
         .box(0.5F, -10.8F, 0.1F, 0.7F, 12.4F, 0.5F, deep)
         .box(-0.35F, -12.4F, 0.1F, 0.7F, 0.8F, 0.5F, edge)
         .box(-0.2F, -10.4F, -0.06F, 0.4F, 11.4F, 0.82F, deep)
         .box(-3.0F, 1.6F, -0.25F, 6.0F, 1.1F, 1.2F, deep)
         .box(-3.7F, 0.9F, -0.15F, 1.0F, 1.2F, 1.0F, deep)
         .box(2.7F, 0.9F, -0.15F, 1.0F, 1.2F, 1.0F, deep)
         .box(-0.7F, 1.5F, -0.4F, 1.4F, 1.3F, 1.5F, blade)
         .box(-0.5F, 2.7F, 0.0F, 1.0F, 3.6F, 0.7F, Cosmetics.WOOD)
         .box(-0.6F, 3.3F, -0.1F, 1.2F, 0.4F, 0.9F, Cosmetics.LEATHER_DARK)
         .box(-0.6F, 4.3F, -0.1F, 1.2F, 0.4F, 0.9F, Cosmetics.LEATHER_DARK)
         .box(-0.6F, 5.3F, -0.1F, 1.2F, 0.4F, 0.9F, Cosmetics.LEATHER_DARK)
         .box(-0.9F, 6.2F, -0.2F, 1.8F, 1.4F, 1.1F, deep)
         .done();
   }
}
