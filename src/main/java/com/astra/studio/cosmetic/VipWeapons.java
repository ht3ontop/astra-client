package com.astra.studio.cosmetic;

final class VipWeapons {
   private static final Cosmetics.Mat GOLD = Cosmetics.dye(Cosmetics.m(-868018, -3916, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat GOLD_DARK = Cosmetics.dye(Cosmetics.m(-4686818, -7448048, Cosmetics.Pattern.NOISE));
   private static final Cosmetics.Mat EDGE = Cosmetics.dye(Cosmetics.glow(-5728, -1, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat BLADE = Cosmetics.dye(Cosmetics.m(-868018, -1922758, Cosmetics.Pattern.NOISE));
   private static final Cosmetics.Mat GRIP = Cosmetics.m(-12970976, -10608078, Cosmetics.Pattern.DIAGONAL);
   private static final Cosmetics.Mat RUBY = Cosmetics.glow(-53430, -16184, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat SAPPHIRE = Cosmetics.glow(-12612353, -3152641, Cosmetics.Pattern.SHINE);
   private static final float AXE_TURN = 3.6915927F;

   static void register() {
      swords();
      axe();
      mace();
   }

   private static void swords() {
      Cosmetics.Builder b = Cosmetics.back("vip_back_swords", "Golden Swords", "Gold-Schwerter");

      for (int i = 0; i < 2; i++) {
         float turn = i == 0 ? 0.68F : -0.68F;
         b.group("sword" + i, 0.0F, 5.2F, 2.5F + i * 0.85F, 0.0F, 0.0F, turn)
            .box(-0.95F, -3.4F, 0.1F, 1.9F, 12.4F, 0.5F, GOLD)
            .box(-0.3F, -3.2F, 0.02F, 0.6F, 10.6F, 0.66F, GOLD_DARK)
            .box(-1.2F, -3.4F, 0.22F, 0.3F, 12.0F, 0.26F, EDGE)
            .box(0.9F, -3.4F, 0.22F, 0.3F, 12.0F, 0.26F, EDGE)
            .box(-0.65F, 9.0F, 0.15F, 1.3F, 0.9F, 0.4F, GOLD)
            .box(-0.3F, 9.9F, 0.2F, 0.6F, 0.8F, 0.3F, EDGE)
            .box(-2.9F, -4.4F, -0.1F, 5.8F, 1.0F, 0.9F, GOLD)
            .box(-3.5F, -4.1F, 0.0F, 0.8F, 1.5F, 0.7F, GOLD_DARK)
            .box(2.7F, -4.1F, 0.0F, 0.8F, 1.5F, 0.7F, GOLD_DARK)
            .box(-0.65F, -4.6F, -0.2F, 1.3F, 1.4F, 1.1F, i == 0 ? RUBY : SAPPHIRE)
            .box(-0.5F, -8.0F, 0.05F, 1.0F, 3.6F, 0.6F, GRIP)
            .box(-0.6F, -5.4F, 0.0F, 1.2F, 0.3F, 0.7F, GOLD_DARK)
            .box(-0.6F, -6.7F, 0.0F, 1.2F, 0.3F, 0.7F, GOLD_DARK)
            .box(-0.85F, -9.4F, -0.1F, 1.7F, 1.5F, 0.9F, GOLD)
            .box(-0.45F, -9.05F, -0.18F, 0.9F, 0.8F, 1.06F, i == 0 ? RUBY : SAPPHIRE);
      }

      b.anim((p, age, walk) -> {
         float sway = (float)Math.sin(age * 0.35F) * 0.035F * walk;
         p.get("sword0").zRot = 0.68F + sway;
         p.get("sword1").zRot = -0.68F + sway;
      }).done();
   }

   private static void axe() {
      Cosmetics.Builder b = Cosmetics.back("vip_back_axe", "Golden Battle Axe", "Gold-Streitaxt")
         .group("axe", 0.0F, 4.6F, 2.5F, 0.0F, 0.0F, 3.6915927F)
         .box(-0.5F, -8.0F, 0.0F, 1.0F, 18.0F, 0.8F, GRIP)
         .box(-0.7F, 9.4F, -0.1F, 1.4F, 1.3F, 1.0F, GOLD)
         .box(-0.65F, 4.6F, -0.05F, 1.3F, 0.5F, 0.9F, GOLD_DARK)
         .box(-0.65F, 0.6F, -0.05F, 1.3F, 0.5F, 0.9F, GOLD_DARK)
         .box(-0.9F, -8.2F, -0.15F, 1.8F, 5.0F, 1.1F, GOLD)
         .box(-0.55F, -9.5F, 0.0F, 1.1F, 1.4F, 0.8F, GOLD)
         .box(-0.25F, -10.5F, 0.15F, 0.5F, 1.1F, 0.5F, EDGE)
         .box(-0.65F, -6.4F, -0.25F, 1.3F, 1.4F, 1.3F, RUBY);
      float[] top = new float[]{-6.9F, -7.5F, -8.2F, -8.8F};
      float[] high = new float[]{2.5F, 3.7F, 5.1F, 6.3F};

      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 4; i++) {
            float x = 0.9F + i * 0.9F;
            b.box(side > 0 ? x : -x - 0.9F, top[i], 0.1F + i * 0.05F, 0.9F, high[i], 0.6F - i * 0.1F, i == 1 ? GOLD_DARK : BLADE);
         }

         b.box(side > 0 ? 4.5F : -4.9F, -9.1F, 0.28F, 0.4F, 6.9F, 0.24F, EDGE);
      }

      b.anim((p, age, walk) -> p.get("axe").zRot = 3.6915927F + (float)Math.sin(age * 0.35F) * 0.035F * walk).done();
   }

   private static void mace() {
      Cosmetics.Builder b = Cosmetics.back("vip_back_mace", "Golden Mace", "Gold-Mace")
         .group("mace", 0.0F, 5.5F, 3.6F, 0.0F, 0.0F, -0.6F)
         .box(-0.5F, -4.0F, -0.5F, 1.0F, 13.0F, 1.0F, GRIP)
         .box(-0.7F, 8.6F, -0.7F, 1.4F, 1.3F, 1.4F, GOLD)
         .box(-0.65F, 5.4F, -0.65F, 1.3F, 0.5F, 1.3F, GOLD_DARK)
         .box(-0.65F, 1.4F, -0.65F, 1.3F, 0.5F, 1.3F, GOLD_DARK)
         .box(-0.9F, -4.6F, -0.9F, 1.8F, 0.8F, 1.8F, GOLD_DARK)
         .box(-1.2F, -8.6F, -1.2F, 2.4F, 4.0F, 2.4F, RUBY)
         .box(-1.5F, -9.2F, -1.5F, 3.0F, 0.8F, 3.0F, GOLD)
         .box(-1.5F, -5.0F, -1.5F, 3.0F, 0.7F, 3.0F, GOLD);

      for (int x = -1; x <= 1; x += 2) {
         for (int z = -1; z <= 1; z += 2) {
            b.box(x * 1.4F - 0.35F, -8.6F, z * 1.4F - 0.35F, 0.7F, 3.8F, 0.7F, GOLD_DARK);
            b.box(x * 1.2F - 0.3F, -10.2F, z * 1.2F - 0.3F, 0.6F, 1.1F, 0.6F, EDGE);
         }

         b.box(x > 0 ? 1.1F : -2.3F, -8.1F, -0.3F, 1.2F, 2.8F, 0.6F, GOLD).box(-0.3F, -8.1F, x > 0 ? 1.1F : -2.3F, 0.6F, 2.8F, 1.2F, GOLD);
         b.box(x > 0 ? 2.3F : -2.6F, -7.6F, -0.2F, 0.3F, 1.8F, 0.4F, EDGE).box(-0.2F, -7.6F, x > 0 ? 2.3F : -2.6F, 0.4F, 1.8F, 0.3F, EDGE);
      }

      b.box(-0.35F, -10.6F, -0.35F, 0.7F, 1.5F, 0.7F, RUBY);
      b.anim((p, age, walk) -> p.get("mace").zRot = -0.6F + (float)Math.sin(age * 0.35F) * 0.035F * walk).done();
   }

   private VipWeapons() {
   }
}
