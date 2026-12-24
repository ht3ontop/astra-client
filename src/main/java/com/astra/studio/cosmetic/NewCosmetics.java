package com.astra.studio.cosmetic;

final class NewCosmetics {
   static final Cosmetics.Mat SNAP = Cosmetics.dye(Cosmetics.m(-14538703, -13617601, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat SNAP_BRIM = Cosmetics.dye(Cosmetics.m(-1754827, -4776932, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat SNAP_STRAP = Cosmetics.m(-15658732, -14277076, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat TRAPPER = Cosmetics.dye(Cosmetics.m(-9614283, -10863318, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat TRAPPER_DARK = Cosmetics.m(-11914204, -12965862, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat TRAP_FUR = Cosmetics.m(-1516344, -2964308, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat VELVET = Cosmetics.dye(Cosmetics.m(-7464146, -9825758, Cosmetics.Pattern.NOISE));

   static void register() {
      hats();
      glasses();
   }

   private static void hats() {
      BlockWear.snapback(Cosmetics.hat("snapback_back", "Backwards Snapback", "Snapback (rückwärts)"), SNAP, SNAP_BRIM, SNAP_STRAP);
      BlockWear.trapper(Cosmetics.hat("trapper_hat", "Trapper Hat", "Mütze mit Ohrenklappen"), TRAP_FUR, TRAPPER, TRAPPER_DARK);
      Cosmetics.Builder crown = Cosmetics.hat("jewel_crown", "Royal Crown", "Königskrone")
         .box(-4.2F, -11.2F, -4.2F, 8.4F, 3.6F, 8.4F, VELVET)
         .box(-5.0F, -7.0F, -5.0F, 10.0F, 1.0F, 10.0F, Cosmetics.FUR_WHITE)
         .box(-4.85F, -9.0F, -4.85F, 9.7F, 2.0F, 0.7F, Cosmetics.GOLD)
         .box(-4.85F, -9.0F, 4.15F, 9.7F, 2.0F, 0.7F, Cosmetics.GOLD)
         .box(-4.85F, -9.0F, -4.15F, 0.7F, 2.0F, 8.3F, Cosmetics.GOLD)
         .box(4.15F, -9.0F, -4.15F, 0.7F, 2.0F, 8.3F, Cosmetics.GOLD)
         .box(-0.45F, -12.0F, -4.4F, 0.9F, 0.8F, 8.8F, Cosmetics.GOLD)
         .box(-4.4F, -12.0F, -0.45F, 8.8F, 0.8F, 0.9F, Cosmetics.GOLD)
         .box(-0.8F, -13.4F, -0.8F, 1.6F, 1.4F, 1.6F, Cosmetics.GOLD)
         .box(-0.25F, -15.0F, -0.25F, 0.5F, 1.6F, 0.5F, Cosmetics.GOLD)
         .box(-0.8F, -14.5F, -0.25F, 1.6F, 0.5F, 0.5F, Cosmetics.GOLD)
         .box(-0.8F, -8.6F, -5.0F, 1.6F, 1.3F, 0.2F, Cosmetics.GEM_RED)
         .box(-0.8F, -8.6F, 4.8F, 1.6F, 1.3F, 0.2F, Cosmetics.GEM_RED)
         .box(-3.2F, -8.4F, -5.0F, 1.0F, 0.9F, 0.2F, Cosmetics.GEM_BLUE)
         .box(2.2F, -8.4F, -5.0F, 1.0F, 0.9F, 0.2F, Cosmetics.GEM_BLUE)
         .box(-5.05F, -8.4F, -0.5F, 0.2F, 0.9F, 1.0F, Cosmetics.GEM_GREEN)
         .box(4.85F, -8.4F, -0.5F, 0.2F, 0.9F, 1.0F, Cosmetics.GEM_GREEN);
      float[] pos = new float[]{-4.45F, 0.0F, 4.45F};

      for (float ax : pos) {
         for (float az : pos) {
            if (ax != 0.0F || az != 0.0F) {
               crown.box(ax - 0.4F, -10.2F, az - 0.4F, 0.8F, 1.2F, 0.8F, Cosmetics.GOLD);
            }
         }
      }

      for (float sx = -3.5F; sx <= 3.6F; sx += 2.3F) {
         crown.box(sx - 0.25F, -6.85F, -5.06F, 0.5F, 0.6F, 0.1F, Cosmetics.FELT_BLACK);
      }

      crown.done();
   }

   private static void glasses() {
      Cosmetics.Builder nerd = Cosmetics.face("nerd_glasses", "Nerd Glasses", "Nerd-Brille");

      for (float cx : new float[]{-2.15F, 2.15F}) {
         nerd.box(cx - 1.65F, -5.6F, -4.85F, 3.3F, 0.55F, 0.35F, Cosmetics.FRAME)
            .box(cx - 1.65F, -3.3F, -4.85F, 3.3F, 0.45F, 0.35F, Cosmetics.FRAME)
            .box(cx - 1.65F, -5.05F, -4.85F, 0.45F, 1.75F, 0.35F, Cosmetics.FRAME)
            .box(cx + 1.2F, -5.05F, -4.85F, 0.45F, 1.75F, 0.35F, Cosmetics.FRAME);
      }

      nerd.box(-0.5F, -4.9F, -4.85F, 1.0F, 0.4F, 0.35F, Cosmetics.FRAME)
         .box(-4.9F, -5.4F, -4.6F, 0.3F, 0.4F, 4.6F, Cosmetics.FRAME)
         .box(4.6F, -5.4F, -4.6F, 0.3F, 0.4F, 4.6F, Cosmetics.FRAME)
         .done();
      Cosmetics.Builder aviator = Cosmetics.face("aviator_glasses", "Aviator Glasses", "Pilotenbrille");

      for (float cx : new float[]{-2.15F, 2.15F}) {
         aviator.box(cx - 1.5F, -5.25F, -4.82F, 3.0F, 1.0F, 0.2F, Cosmetics.LENS_DARK)
            .box(cx - 1.3F, -4.25F, -4.82F, 2.6F, 0.7F, 0.2F, Cosmetics.LENS_DARK)
            .box(cx - 0.9F, -3.55F, -4.82F, 1.8F, 0.45F, 0.2F, Cosmetics.LENS_DARK)
            .box(cx - 1.6F, -5.45F, -4.86F, 3.2F, 0.22F, 0.26F, Cosmetics.GOLD);
      }

      aviator.box(-0.55F, -5.0F, -4.86F, 1.1F, 0.2F, 0.26F, Cosmetics.GOLD)
         .box(-4.9F, -5.35F, -4.6F, 0.25F, 0.25F, 4.6F, Cosmetics.GOLD)
         .box(4.65F, -5.35F, -4.6F, 0.25F, 0.25F, 4.6F, Cosmetics.GOLD)
         .done();
      Cosmetics.face("pixel_glasses", "Pixel Glasses", "Pixelbrille")
         .box(-4.6F, -5.2F, -4.85F, 9.2F, 0.6F, 0.35F, Cosmetics.FRAME)
         .box(-3.9F, -4.6F, -4.85F, 3.2F, 1.0F, 0.35F, Cosmetics.FRAME)
         .box(0.7F, -4.6F, -4.85F, 3.2F, 1.0F, 0.35F, Cosmetics.FRAME)
         .box(-3.4F, -3.6F, -4.85F, 2.2F, 0.5F, 0.35F, Cosmetics.FRAME)
         .box(1.2F, -3.6F, -4.85F, 2.2F, 0.5F, 0.35F, Cosmetics.FRAME)
         .box(-3.5F, -4.45F, -4.9F, 0.5F, 0.5F, 0.06F, Cosmetics.FRAME_WHITE)
         .box(-2.9F, -3.95F, -4.9F, 0.4F, 0.4F, 0.06F, Cosmetics.FRAME_WHITE)
         .box(1.1F, -4.45F, -4.9F, 0.5F, 0.5F, 0.06F, Cosmetics.FRAME_WHITE)
         .box(1.7F, -3.95F, -4.9F, 0.4F, 0.4F, 0.06F, Cosmetics.FRAME_WHITE)
         .box(-4.9F, -5.2F, -4.6F, 0.3F, 0.4F, 4.6F, Cosmetics.FRAME)
         .box(4.6F, -5.2F, -4.6F, 0.3F, 0.4F, 4.6F, Cosmetics.FRAME)
         .done();
   }

   private NewCosmetics() {
   }
}
