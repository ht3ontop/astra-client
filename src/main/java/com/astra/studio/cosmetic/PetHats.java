package com.astra.studio.cosmetic;

import com.astra.studio.config.ModConfig;
import com.astra.studio.online.DiscordLink;

final class PetHats {
   static final String PREFIX = "prem_pet_";
   private static final Cosmetics.Mat VELVET = Cosmetics.m(-6415566, -9564126, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat RUBY = Cosmetics.glow(-50340, -15668, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat CAP = Cosmetics.m(-15000282, -13947333, Cosmetics.Pattern.STITCH);
   private static final Cosmetics.Mat CAP_RED = Cosmetics.m(-2611140, -5760469, Cosmetics.Pattern.STITCH);
   private static final Cosmetics.Mat WHITE = Cosmetics.m(-592138, -2434342, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat RIM = Cosmetics.m(-15724524, -14277074, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat GLASS = Cosmetics.m(-15329761, -11908506, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat WOOL = Cosmetics.m(-2737606, -792878, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat WOOL_DARK = Cosmetics.m(-5100500, -7462880, Cosmetics.Pattern.WEAVE);
   private static final Cosmetics.Mat SILK = Cosmetics.m(-14734756, -12759138, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat LIGHT = Cosmetics.glow(-6246, -1, Cosmetics.Pattern.SHINE);

   private PetHats() {
   }

   static boolean is(String id) {
      return id != null && id.startsWith("prem_pet_");
   }

   static boolean mine() {
      return ModConfig.get().petPremiumHats && DiscordLink.has(32);
   }

   static PetHats.Place place(String id) {
      return switch (id) {
         case "prem_pet_shades" -> PetHats.Place.EYES;
         case "prem_pet_scarf" -> PetHats.Place.NECK;
         case "prem_pet_bow" -> PetHats.Place.THROAT;
         default -> PetHats.Place.TOP;
      };
   }

   static void register() {
      Cosmetics.Builder king = Cosmetics.hat("prem_pet_king", "Big Royal Crown", "Große Königskrone")
         .box(-4.5F, -9.6F, -4.5F, 9.0F, 2.2F, 0.9F, Cosmetics.GOLD)
         .box(-4.5F, -9.6F, 3.6F, 9.0F, 2.2F, 0.9F, Cosmetics.GOLD)
         .box(-4.5F, -9.6F, -3.6F, 0.9F, 2.2F, 7.2F, Cosmetics.GOLD)
         .box(3.6F, -9.6F, -3.6F, 0.9F, 2.2F, 7.2F, Cosmetics.GOLD)
         .box(-3.5F, -11.2F, -3.5F, 7.0F, 3.4F, 7.0F, VELVET)
         .box(-1.0F, -9.3F, -4.9F, 2.0F, 1.6F, 0.5F, RUBY)
         .box(-0.7F, -13.6F, -0.7F, 1.4F, 2.6F, 1.4F, Cosmetics.GOLD)
         .box(-1.5F, -13.0F, -0.4F, 3.0F, 0.9F, 0.8F, Cosmetics.GOLD);

      for (int i = 0; i < 8; i++) {
         int x = i < 3 ? -1 : (i < 5 ? 0 : 1);
         int z = i != 0 && i != 3 && i != 5 ? (i != 1 && i != 6 ? 1 : 0) : -1;
         king.box(x * 4.05F - 0.5F, -11.6F, z * 4.05F - 0.5F, 1.0F, 2.2F, 1.0F, Cosmetics.GOLD)
            .box(x * 4.05F - 0.7F, -12.8F, z * 4.05F - 0.7F, 1.4F, 1.3F, 1.4F, i % 2 == 0 ? Cosmetics.GOLD : RUBY);
      }

      Cosmetics.hiddenDef(king.build());
      Cosmetics.hiddenDef(
         Cosmetics.hat("prem_pet_cap", "Cap", "Cap")
            .box(-4.5F, -10.2F, -4.5F, 9.0F, 2.8F, 9.0F, CAP)
            .box(-3.9F, -11.4F, -3.9F, 7.8F, 1.2F, 7.8F, CAP)
            .box(-0.6F, -11.9F, -0.6F, 1.2F, 0.5F, 1.2F, CAP_RED)
            .box(-2.0F, -10.6F, -4.75F, 4.0F, 2.2F, 0.3F, WHITE)
            .box(-0.8F, -10.1F, -4.95F, 1.6F, 1.2F, 0.3F, CAP_RED)
            .group("brim", 0.0F, -7.9F, -4.3F, 0.12F, 0.0F, 0.0F)
            .box(-4.1F, -0.4F, -4.2F, 8.2F, 0.7F, 4.4F, CAP_RED)
            .build()
      );
      Cosmetics.hiddenDef(
         Cosmetics.hat("prem_pet_shades", "Sunglasses", "Sonnenbrille")
            .box(-4.3F, -1.5F, -4.75F, 8.6F, 0.6F, 0.6F, RIM)
            .box(-3.9F, -1.1F, -4.7F, 3.4F, 2.4F, 0.5F, GLASS)
            .box(0.5F, -1.1F, -4.7F, 3.4F, 2.4F, 0.5F, GLASS)
            .box(-3.4F, -0.8F, -4.8F, 0.9F, 0.5F, 0.2F, WHITE)
            .box(1.0F, -0.8F, -4.8F, 0.9F, 0.5F, 0.2F, WHITE)
            .box(-4.5F, -1.4F, -4.6F, 0.5F, 0.7F, 6.6F, RIM)
            .box(4.0F, -1.4F, -4.6F, 0.5F, 0.7F, 6.6F, RIM)
            .build()
      );
      Cosmetics.hiddenDef(
         Cosmetics.hat("prem_pet_scarf", "Scarf", "Schal")
            .box(-4.0F, -1.3F, -4.0F, 8.0F, 2.6F, 1.4F, WOOL)
            .box(-4.0F, -1.3F, 2.6F, 8.0F, 2.6F, 1.4F, WOOL)
            .box(-4.0F, -1.3F, -2.6F, 1.4F, 2.6F, 5.2F, WOOL)
            .box(2.6F, -1.3F, -2.6F, 1.4F, 2.6F, 5.2F, WOOL)
            .box(0.7F, -1.5F, -4.6F, 2.4F, 3.0F, 1.2F, WOOL_DARK)
            .group("end", 1.9F, 1.2F, -4.0F, 0.0F, 0.0F, -0.12F)
            .box(-1.0F, 0.0F, -0.45F, 2.0F, 4.4F, 0.8F, WOOL)
            .box(-1.0F, 4.4F, -0.45F, 2.0F, 0.8F, 0.8F, WOOL_DARK)
            .anim((p, age, walk) -> {
               p.get("end").xRot = -0.1F - walk * 0.5F + (float)Math.sin(age * 0.1F) * 0.06F;
               p.get("end").zRot = -0.12F + (float)Math.sin(age * 0.07F + 1.0F) * 0.07F;
            })
            .build()
      );
      Cosmetics.hiddenDef(
         Cosmetics.hat("prem_pet_bow", "Bow Tie", "Fliege")
            .group("left", -0.6F, 0.0F, 0.0F, 0.0F, 0.15F, 0.0F)
            .box(-1.5F, -0.9F, -0.5F, 1.6F, 1.8F, 1.0F, SILK)
            .box(-3.1F, -1.5F, -0.6F, 1.7F, 3.0F, 1.2F, SILK)
            .group("right", 0.6F, 0.0F, 0.0F, 0.0F, -0.15F, 0.0F)
            .box(-0.1F, -0.9F, -0.5F, 1.6F, 1.8F, 1.0F, SILK)
            .box(1.4F, -1.5F, -0.6F, 1.7F, 3.0F, 1.2F, SILK)
            .group("knot", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
            .box(-0.8F, -0.8F, -0.9F, 1.6F, 1.6F, 1.6F, Cosmetics.GOLD)
            .build()
      );
      Cosmetics.Builder halo = Cosmetics.hat("prem_pet_halo", "Halo", "Heiligenschein").group("ring", 0.0F, -11.5F, 0.0F, 0.12F, 0.0F, 0.0F);

      for (int i = 0; i < 12; i++) {
         double a = (Math.PI * 2) * i / 12.0;
         float x = (float)Math.cos(a) * 3.6F;
         float z = (float)Math.sin(a) * 3.6F;
         halo.box(x - 0.9F, -0.45F, z - 0.9F, 1.8F, 0.9F, 1.8F, LIGHT);
      }

      Cosmetics.hiddenDef(halo.anim((p, age, walk) -> p.get("ring").y = -11.5F + (float)Math.sin(age * 0.09F) * 0.5F).build());
   }

   static enum Place {
      TOP,
      EYES,
      NECK,
      THROAT;
   }
}
