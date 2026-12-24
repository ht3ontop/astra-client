package com.astra.studio.cosmetic;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.model.geom.ModelPart;

public final class PremiumPets {
   public static final String GOLD = "prem_gold_";
   private static final Cosmetics.Mat SCALE = Cosmetics.dye(Cosmetics.m(-868018, -3633110, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat SCALE_DARK = Cosmetics.m(-6659052, -8762868, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat BELLY = Cosmetics.m(-3912, -863622, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat MEMBRANE = Cosmetics.dye(Cosmetics.m(-10124, -2581970, Cosmetics.Pattern.VEINS));
   private static final Cosmetics.Mat RUBY = Cosmetics.glow(-53430, -16184, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat EYE = Cosmetics.glow(-42454, -12144, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat DARK = Cosmetics.m(-14674934, -13425905, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat WHITE = Cosmetics.m(-1, -1, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat FIRE = Cosmetics.dye(Cosmetics.m(-1552358, -4180976, Cosmetics.Pattern.FEATHER));
   private static final Cosmetics.Mat FIRE_LIGHT = Cosmetics.dye(Cosmetics.m(-26066, -1017826, Cosmetics.Pattern.FEATHER));
   private static final Cosmetics.Mat FLAME = Cosmetics.dye(Cosmetics.glow(-18898, -38380, Cosmetics.Pattern.GRADIENT));
   private static final Cosmetics.Mat FLAME_TIP = Cosmetics.dye(Cosmetics.glow(-3936, -16320, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat BEAK = Cosmetics.m(-11718, -2055138, Cosmetics.Pattern.SHINE);

   private PremiumPets() {
   }

   static void register() {
      dragon();
      phoenix();
   }

   private static void dragon() {
      Cosmetics.Builder b = TailsAndPets.pet("prem_pet_dragon", "Golden Dragon", "Gold-Drache")
         .box(-1.6F, -1.1F, -2.1F, 3.2F, 2.8F, 4.5F, SCALE)
         .box(-1.2F, 1.0F, -1.8F, 2.4F, 0.9F, 3.8F, BELLY)
         .box(-0.9F, -2.2F, -3.2F, 1.8F, 2.2F, 1.6F, SCALE)
         .box(-1.55F, -3.9F, -5.0F, 3.1F, 2.5F, 2.9F, SCALE)
         .box(-1.05F, -2.9F, -6.4F, 2.1F, 1.4F, 1.5F, SCALE)
         .box(-0.95F, -1.75F, -6.2F, 1.9F, 0.4F, 1.6F, BELLY)
         .box(-0.75F, -3.02F, -6.35F, 0.45F, 0.2F, 0.4F, DARK)
         .box(0.3F, -3.02F, -6.35F, 0.45F, 0.2F, 0.4F, DARK)
         .box(1.5F, -2.9F, -3.1F, 0.35F, 0.5F, 1.5F, SCALE_DARK)
         .box(-1.85F, -2.9F, -3.1F, 0.35F, 0.5F, 1.5F, SCALE_DARK)
         .box(-1.35F, -4.7F, -3.0F, 0.55F, 1.0F, 0.6F, BELLY)
         .box(-1.35F, -5.2F, -2.5F, 0.45F, 0.9F, 1.3F, BELLY)
         .box(0.8F, -4.7F, -3.0F, 0.55F, 1.0F, 0.6F, BELLY)
         .box(0.9F, -5.2F, -2.5F, 0.45F, 0.9F, 1.3F, BELLY)
         .box(-0.3F, -4.5F, -4.6F, 0.6F, 0.7F, 0.6F, RUBY)
         .box(-1.5F, 1.6F, -1.4F, 0.9F, 0.9F, 1.3F, SCALE)
         .box(0.6F, 1.6F, -1.4F, 0.9F, 0.9F, 1.3F, SCALE)
         .box(-1.5F, 1.6F, 0.9F, 0.9F, 0.9F, 1.3F, SCALE)
         .box(0.6F, 1.6F, 0.9F, 0.9F, 0.9F, 1.3F, SCALE);

      for (int i = 0; i < 4; i++) {
         b.box(-0.2F, -1.75F + i * 0.08F, -1.7F + i * 1.05F, 0.4F, 0.8F, 0.6F, SCALE_DARK);
      }

      b.child("eyes", "pet", 0.0F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.45F, -0.6F, -5.07F, 1.0F, 1.05F, 0.2F, DARK)
         .box(0.45F, -0.6F, -5.07F, 1.0F, 1.05F, 0.2F, DARK)
         .box(-1.35F, -0.48F, -5.12F, 0.8F, 0.82F, 0.2F, EYE)
         .box(0.55F, -0.48F, -5.12F, 0.8F, 0.82F, 0.2F, EYE)
         .box(-1.1F, -0.48F, -5.16F, 0.32F, 0.82F, 0.1F, DARK)
         .box(0.8F, -0.48F, -5.16F, 0.32F, 0.82F, 0.1F, DARK)
         .box(-1.28F, -0.42F, -5.2F, 0.26F, 0.26F, 0.1F, WHITE)
         .box(0.62F, -0.42F, -5.2F, 0.26F, 0.26F, 0.1F, WHITE);

      for (int side = -1; side <= 1; side += 2) {
         b.child(side > 0 ? "wingL" : "wingR", "pet", side * 1.5F, -0.9F, -0.5F, 0.0F, 0.0F, 0.0F)
            .box(x(0.0F, 5.6F, side), -0.28F, -1.8F, 5.6F, 0.5F, 0.5F, SCALE)
            .box(x(0.0F, 2.0F, side), -0.12F, -1.4F, 2.0F, 0.2F, 4.2F, MEMBRANE)
            .box(x(2.0F, 1.9F, side), -0.12F, -1.4F, 1.9F, 0.2F, 3.4F, MEMBRANE)
            .box(x(3.9F, 1.7F, side), -0.12F, -1.4F, 1.7F, 0.2F, 2.3F, MEMBRANE)
            .box(x(1.85F, 0.25F, side), -0.2F, -1.4F, 0.25F, 0.35F, 4.5F, SCALE)
            .box(x(3.75F, 0.25F, side), -0.2F, -1.4F, 0.25F, 0.35F, 3.6F, SCALE)
            .box(x(5.4F, 0.5F, side), -0.3F, -2.3F, 0.5F, 0.5F, 1.0F, BELLY);
      }

      b.child("tail0", "pet", 0.0F, 0.0F, 2.3F, 0.0F, 0.0F, 0.0F)
         .box(-0.7F, -0.5F, 0.0F, 1.4F, 1.3F, 2.0F, SCALE)
         .box(-0.15F, -1.0F, 0.5F, 0.3F, 0.6F, 0.6F, SCALE_DARK)
         .child("tail1", "tail0", 0.0F, 0.1F, 1.9F, 0.0F, 0.0F, 0.0F)
         .box(-0.5F, -0.4F, 0.0F, 1.0F, 0.9F, 1.9F, SCALE)
         .box(-0.15F, -0.85F, 0.5F, 0.3F, 0.5F, 0.6F, SCALE_DARK)
         .child("tail2", "tail1", 0.0F, 0.05F, 1.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.3F, -0.25F, 0.0F, 0.6F, 0.6F, 1.6F, SCALE)
         .box(-0.9F, -0.1F, 1.3F, 1.8F, 0.3F, 0.9F, SCALE_DARK)
         .box(-0.5F, -0.1F, 2.1F, 1.0F, 0.3F, 0.7F, RUBY);
      Cosmetics.Animator fly = ClimbingPets.flyer(2);
      TailsAndPets.snore(b, -5.4F).anim((p, age, walk) -> {
         fly.pose(p, age, walk);

         for (int i = 0; i < 3; i++) {
            ModelPart t = p.get("tail" + i);
            t.yRot = 0.28F * (float)Math.sin(age * 0.16F - i * 0.8F);
            t.xRot = 0.1F + 0.14F * (float)Math.sin(age * 0.11F - i * 0.7F);
         }
      }).done();
   }

   private static void phoenix() {
      Cosmetics.Builder b = TailsAndPets.pet("prem_pet_phoenix", "Little Phoenix", "Mini-Phönix")
         .box(-1.5F, -1.2F, -1.9F, 3.0F, 2.9F, 3.9F, FIRE)
         .box(-1.15F, -0.5F, -2.25F, 2.3F, 2.2F, 0.6F, FIRE_LIGHT)
         .box(-1.1F, 1.5F, -1.5F, 2.2F, 0.4F, 3.0F, FIRE_LIGHT)
         .box(-0.9F, -2.2F, -2.6F, 1.8F, 1.6F, 1.6F, FIRE)
         .box(-1.35F, -4.2F, -3.6F, 2.7F, 2.4F, 2.7F, FIRE)
         .box(-1.1F, -2.6F, -3.75F, 2.2F, 0.9F, 0.4F, FIRE_LIGHT)
         .box(-0.45F, -3.2F, -4.7F, 0.9F, 0.7F, 1.2F, BEAK)
         .box(-0.3F, -2.65F, -4.75F, 0.6F, 0.45F, 0.4F, BEAK)
         .box(-0.95F, 1.8F, -0.9F, 0.35F, 0.9F, 0.35F, BEAK)
         .box(0.6F, 1.8F, -0.9F, 0.35F, 0.9F, 0.35F, BEAK)
         .box(-1.15F, 2.55F, -1.4F, 0.75F, 0.2F, 0.9F, BEAK)
         .box(0.4F, 2.55F, -1.4F, 0.75F, 0.2F, 0.9F, BEAK)
         .child("eyes", "pet", 0.0F, -3.2F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.42F, -0.6F, -3.68F, 0.85F, 1.1F, 1.1F, DARK)
         .box(0.57F, -0.6F, -3.68F, 0.85F, 1.1F, 1.1F, DARK)
         .box(-1.46F, -0.05F, -3.72F, 0.75F, 0.45F, 0.95F, FLAME_TIP)
         .box(0.71F, -0.05F, -3.72F, 0.75F, 0.45F, 0.95F, FLAME_TIP)
         .box(-1.48F, -0.5F, -3.74F, 0.4F, 0.42F, 0.4F, WHITE)
         .box(1.08F, -0.5F, -3.74F, 0.4F, 0.42F, 0.4F, WHITE)
         .child("crest", "pet", 0.0F, -4.1F, -2.2F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, -1.6F, -0.9F, 0.7F, 1.8F, 0.7F, FLAME)
         .box(-0.3F, -2.1F, -0.1F, 0.6F, 2.2F, 0.7F, FLAME)
         .box(-0.25F, -1.7F, 0.7F, 0.5F, 1.8F, 0.6F, FLAME)
         .box(-0.2F, -2.5F, 0.0F, 0.4F, 0.5F, 0.45F, FLAME_TIP)
         .box(-0.2F, -2.0F, -0.8F, 0.4F, 0.5F, 0.45F, FLAME_TIP);

      for (int side = -1; side <= 1; side += 2) {
         b.child(side > 0 ? "wingL" : "wingR", "pet", side * 1.4F, -0.8F, -0.4F, 0.0F, 0.0F, 0.0F)
            .box(x(0.0F, 2.4F, side), -0.2F, -1.5F, 2.4F, 0.4F, 3.4F, FIRE)
            .box(x(2.4F, 1.6F, side), -0.17F, -1.4F, 1.6F, 0.34F, 3.0F, FIRE_LIGHT)
            .box(x(0.2F, 0.7F, side), -0.12F, 1.8F, 0.7F, 0.24F, 1.2F, FLAME)
            .box(x(1.1F, 0.7F, side), -0.12F, 1.8F, 0.7F, 0.24F, 1.6F, FLAME)
            .box(x(2.1F, 0.7F, side), -0.12F, 1.6F, 0.7F, 0.24F, 1.7F, FLAME)
            .box(x(3.1F, 0.8F, side), -0.12F, 1.4F, 0.8F, 0.24F, 1.5F, FLAME)
            .box(x(4.0F, 1.3F, side), -0.12F, -1.2F, 1.3F, 0.24F, 0.7F, FLAME)
            .box(x(4.0F, 1.7F, side), -0.12F, -0.4F, 1.7F, 0.24F, 0.7F, FLAME)
            .box(x(4.0F, 1.2F, side), -0.12F, 0.4F, 1.2F, 0.24F, 0.7F, FLAME)
            .box(x(5.6F, 0.5F, side), -0.1F, -0.35F, 0.5F, 0.2F, 0.6F, FLAME_TIP);
      }

      for (int i = 0; i < 3; i++) {
         float yaw = (i - 1) * 0.38F;
         float len = i == 1 ? 3.6F : 2.8F;
         b.child("f" + i, "pet", (i - 1) * 0.5F, 0.2F, 1.9F, 0.0F, yaw, 0.0F)
            .box(-0.35F, -0.12F, 0.0F, 0.7F, 0.25F, len, FIRE_LIGHT)
            .child("g" + i, "f" + i, 0.0F, 0.0F, len - 0.1F, 0.0F, 0.0F, 0.0F)
            .box(-0.4F, -0.12F, 0.0F, 0.8F, 0.25F, 2.2F, FLAME)
            .box(-0.75F, -0.16F, 1.9F, 1.5F, 0.32F, 1.5F, FLAME)
            .box(-0.35F, -0.22F, 2.3F, 0.7F, 0.44F, 0.7F, FLAME_TIP);
      }

      Cosmetics.Animator fly = ClimbingPets.flyer(2);
      TailsAndPets.snore(b, -6.4F).anim((p, age, walk) -> {
         fly.pose(p, age, walk);

         for (int i = 0; i < 3; i++) {
            ModelPart f = p.get("f" + i);
            ModelPart g = p.get("g" + i);
            f.resetPose();
            f.xRot = -0.12F + 0.16F * (float)Math.sin(age * 0.14F + i * 0.7F);
            g.xRot = -0.1F + 0.28F * (float)Math.sin(age * 0.14F + i * 0.7F - 1.1F);
            g.yRot = 0.15F * (float)Math.sin(age * 0.09F + i);
         }

         ModelPart crest = p.get("crest");
         crest.yScale = 1.0F + 0.12F * (float)Math.sin(age * 0.7F) + 0.07F * (float)Math.sin(age * 1.9F);
         crest.zRot = 0.08F * (float)Math.sin(age * 0.5F);
      }).done();
   }

   private static float x(float from, float w, int side) {
      return side > 0 ? from : -(from + w);
   }

   static void registerGold() {
      for (Cosmetics.Def d : List.copyOf(Cosmetics.ALL)) {
         if (d.slot() == Cosmetics.Slot.PET && !MediaCosmetics.is(d.id())) {
            Cosmetics.hiddenDef(golden(d));
         }
      }
   }

   private static Cosmetics.Def golden(Cosmetics.Def d) {
      Map<Cosmetics.Mat, Cosmetics.Mat> mats = new IdentityHashMap<>();
      List<Cosmetics.Group> groups = new ArrayList<>();

      for (Cosmetics.Group g : d.groups()) {
         boolean keep = g.name().matches("z[123]d?");
         List<Cosmetics.Box> boxes = new ArrayList<>();

         for (Cosmetics.Box b : g.boxes()) {
            boxes.add(keep ? b : new Cosmetics.Box(b.x(), b.y(), b.z(), b.w(), b.h(), b.d(), mats.computeIfAbsent(b.mat(), PremiumPets::golden)));
         }

         groups.add(new Cosmetics.Group(g.name(), g.px(), g.py(), g.pz(), g.rx(), g.ry(), g.rz(), boxes, g.parent()));
      }

      return new Cosmetics.Def("prem_gold_" + d.id(), d.slot(), d.anchor(), d.en() + " (Gold)", d.de() + " (Gold)", List.copyOf(groups), d.anim());
   }

   private static Cosmetics.Mat golden(Cosmetics.Mat m) {
      ArtCapes.Art art = m.art() == null ? null : c -> {
         m.art().paint(c);

         for (int i = 0; i < c.px.length; i++) {
            if (c.px[i] != 0) {
               c.px[i] = gold(c.px[i]);
            }
         }
      };
      Cosmetics.Pattern p = m.pattern() != Cosmetics.Pattern.NOISE && m.pattern() != Cosmetics.Pattern.STITCH ? m.pattern() : Cosmetics.Pattern.SHINE;
      int base = gold(m.base());
      int second = gold(m.second());
      if (p == Cosmetics.Pattern.SHINE && !dark(m.base())) {
         second = ArtCapes.mix(base, -2356, 0.5);
      }

      return new Cosmetics.Mat(base, second, p, m.glow(), false, art);
   }

   private static boolean dark(int c) {
      return Math.max(c >> 16 & 0xFF, Math.max(c >> 8 & 0xFF, c & 0xFF)) < 70;
   }

   static int gold(int c) {
      if (dark(c)) {
         return -14018038;
      } else {
         double l = (0.3 * (c >> 16 & 0xFF) + 0.55 * (c >> 8 & 0xFF) + 0.15 * (c & 0xFF)) / 255.0;
         l = 0.2 + 0.8 * l;
         return l < 0.6 ? ArtCapes.mix(-7711216, -1001154, l / 0.6) : ArtCapes.mix(-1001154, -3132, (l - 0.6) / 0.4);
      }
   }

   public static boolean isGold(String id) {
      return id != null && id.startsWith("prem_gold_");
   }

   public static String withoutGold(String id) {
      return isGold(id) ? id.substring("prem_gold_".length()) : id;
   }

   public static boolean canGold(Cosmetics.Def d) {
      return d != null && d.slot() == Cosmetics.Slot.PET && Cosmetics.byId("prem_gold_" + withoutGold(d.id())) != null;
   }

   public static Cosmetics.Def shown(Cosmetics.Def d) {
      if (d != null && !isGold(d.id()) && ModConfig.get().goldPets.contains(d.id())) {
         Cosmetics.Def g = Cosmetics.byId("prem_gold_" + d.id());
         return g != null && !MediaCosmetics.locked(g) ? g : d;
      } else {
         return d;
      }
   }

   public static Cosmetics.Def toggleGold(Cosmetics.Def d) {
      ModConfig c = ModConfig.get();
      String base = withoutGold(d.id());
      String gold = "prem_gold_" + base;
      Cosmetics.Def target = Cosmetics.byId(gold);
      if (target != null && !MediaCosmetics.locked(target)) {
         boolean on = !c.goldPets.contains(base);
         String from = on ? base : gold;
         String to = on ? gold : base;
         if (on) {
            c.goldPets.add(base);
         } else {
            c.goldPets.remove(base);
         }

         move(c.cosmeticSizes, from, to);
         move(c.cosmeticHeights, from, to);
         move(c.petHats, from, to);
         move(c.petExtras, from, to);
         move(c.petBaby, from, to);
         move(c.petNames, from, to);
         if (from.equals(c.cosmeticPet)) {
            c.cosmeticPet = to;
         }

         if (from.equals(c.cosmeticPet2)) {
            c.cosmeticPet2 = to;
         }

         c.saveCosmeticsOnly();
         return Cosmetics.byId(to);
      } else {
         return d;
      }
   }

   private static <T> void move(Map<String, T> map, String from, String to) {
      T v = map.remove(from);
      if (v != null) {
         map.put(to, v);
      } else {
         map.remove(to);
      }
   }
}
