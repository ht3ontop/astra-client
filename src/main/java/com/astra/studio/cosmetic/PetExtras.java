package com.astra.studio.cosmetic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.emote.Seat;
import com.astra.studio.online.OnlineCosmetics;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.RandomSource;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class PetExtras {
   public static final List<String> HATS = List.of(
      "crown",
      "santa_hat",
      "party_hat",
      "top_hat",
      "wizard_hat",
      "witch_hat",
      "cowboy_hat",
      "pirate_hat",
      "chef_hat",
      "propeller_cap",
      "flower_crown",
      "straw_hat",
      "beret",
      "viking_helmet",
      "graduation_cap",
      "jewel_crown",
      "ice_cream_hat",
      "chick_nest",
      "bucket_hat",
      "mushroom_cap",
      "sombrero",
      "bunny_ears",
      "cat_ears",
      "devil_horns",
      "prem_pet_king",
      "prem_pet_cap",
      "prem_pet_shades",
      "prem_pet_scarf",
      "prem_pet_bow",
      "prem_pet_halo"
   );
   public static final List<String> EXTRAS = List.of("prem_pet_shades", "prem_pet_scarf", "prem_pet_bow");
   public static final int GROWN = 300;
   private static final float BABY_SIZE = 0.55F;
   private static final float BABY_HEAD = 1.4F;
   private static final Set<String> FLOATING = Set.of(
      "pet_ghost", "pet_wisp", "pet_bee", "pet_robot", "pet_crystal", "pet_ufo", "pet_egg", "pet_slime", "pet_shark", "media_drone"
   );
   private static final Map<String, PetExtras.Spot> SPOTS = new HashMap<>();
   private static int playTicks;
   private static int petCooldown;
   private static boolean wasDown;
   public static int strokesForTest;
   static boolean second;

   public static Cosmetics.Def hat(Cosmetics.Def pet) {
      if (Cosmetics.drawing != null) {
         Float v = Cosmetics.drawing.wingLeft().get(pet.id());
         int i = v == null ? 0 : Math.round((v + 8.0F) * 2.0F);
         return i >= 1 && i <= HATS.size() ? Cosmetics.byId(HATS.get(i - 1)) : null;
      } else {
         String id = ModConfig.get().petHats.get(pet.id());
         return PetHats.is(id) && !PetHats.mine() ? null : Cosmetics.byId(id);
      }
   }

   public static Cosmetics.Def extra(Cosmetics.Def pet) {
      if (Cosmetics.drawing != null) {
         Float v = Cosmetics.drawing.wingLeft().get(pet.id());
         if (v == null) {
            return null;
         } else {
            float x = (v + 8.0F) * 2.0F;
            int acc = Math.round((x - Math.round(x)) / 0.1F);
            return acc >= 1 && acc <= EXTRAS.size() ? Cosmetics.byId(EXTRAS.get(acc - 1)) : null;
         }
      } else {
         ModConfig c = ModConfig.get();
         if (c.petTwoItems && PetHats.mine()) {
            String id = c.petExtras.get(pet.id());
            return id != null && EXTRAS.contains(id) ? Cosmetics.byId(id) : null;
         } else {
            return null;
         }
      }
   }

   public static void setExtra(Cosmetics.Def pet, String extra) {
      ModConfig c = ModConfig.get();
      if (extra != null && EXTRAS.contains(extra)) {
         c.petExtras.put(pet.id(), extra);
      } else {
         c.petExtras.remove(pet.id());
      }

      c.saveCosmeticsOnly();
   }

   public static void setHat(Cosmetics.Def pet, String hat) {
      ModConfig c = ModConfig.get();
      if (hat == null) {
         c.petHats.remove(pet.id());
      } else if (HATS.contains(hat) && (!PetHats.is(hat) || PetHats.mine())) {
         c.petHats.put(pet.id(), hat);
      }

      c.saveCosmeticsOnly();
   }

   public static boolean hatShown(String hat) {
      return !PetHats.is(hat) || ModConfig.get().petPremiumHats;
   }

   public static boolean hatAllowed(String hat) {
      return !PetHats.is(hat) || PetHats.mine();
   }

   public static void nextHat(Cosmetics.Def pet, int step) {
      ModConfig c = ModConfig.get();
      int i = HATS.indexOf(c.petHats.getOrDefault(pet.id(), "")) + 1;

      do {
         i = Math.floorMod(i + step, HATS.size() + 1);
      } while (i > 0 && PetHats.is(HATS.get(i - 1)) && !PetHats.mine());

      if (i == 0) {
         c.petHats.remove(pet.id());
      } else {
         c.petHats.put(pet.id(), HATS.get(i - 1));
      }

      c.saveCosmeticsOnly();
   }

   public static Float wireHat(String pet) {
      String id = ModConfig.get().petHats.getOrDefault(pet, "");
      int i = HATS.indexOf(id) + 1;
      if (i < 1 || PetHats.is(id) && !PetHats.mine()) {
         i = 0;
      }

      ModConfig c = ModConfig.get();
      int acc = c.petTwoItems && PetHats.mine() ? EXTRAS.indexOf(c.petExtras.getOrDefault(pet, "")) + 1 : 0;
      return i == 0 && acc == 0 ? null : i / 2.0F - 8.0F + acc * 0.05F;
   }

   static PetExtras.Spot spot(Cosmetics.Def pet) {
      return SPOTS.computeIfAbsent(
         pet.id(),
         k -> {
            Cosmetics.Group best = null;
            Cosmetics.Box skull = null;

            for (Cosmetics.Group g : pet.groups()) {
               if (!g.boxes().isEmpty() && (best == null || !best.name().equals("head") || g.name().equals("head"))) {
                  Cosmetics.Box big = null;

                  for (Cosmetics.Box b : g.boxes()) {
                     if (big == null || volume(b) > volume(big)) {
                        big = b;
                     }
                  }

                  if (g.name().equals("head") || skull == null || volume(big) > volume(skull)) {
                     best = g;
                     skull = big;
                  }
               }
            }

            if (best == null) {
               return null;
            } else {
               Cosmetics.Group eyesGroup = pet.group("eyes");
               float[] eye = eyesGroup != null && best.name().equals(eyesGroup.parent()) ? eyePoint(eyesGroup) : null;
               if (eye != null && !near(skull, eye)) {
                  Cosmetics.Box pick = null;

                  for (Cosmetics.Box bx : best.boxes()) {
                     if (near(bx, eye) && (pick == null || volume(bx) > volume(pick))) {
                        pick = bx;
                     }
                  }

                  if (pick != null) {
                     skull = pick;
                  }
               }

               List<String> chain = new ArrayList<>();

               for (Cosmetics.Group gx = best; gx != null; gx = gx.parent() == null ? null : pet.group(gx.parent())) {
                  chain.add(0, gx.name());
               }

               return new PetExtras.Spot(
                  chain,
                  best.name(),
                  skull.x() + skull.w() / 2.0F,
                  skull.y(),
                  skull.z() + skull.d() / 2.0F,
                  skull.w(),
                  skull.d(),
                  skull.h(),
                  eyes(pet, best, skull)
               );
            }
         }
      );
   }

   private static float eyes(Cosmetics.Def pet, Cosmetics.Group head, Cosmetics.Box skull) {
      float mid = skull.x() + skull.w() / 2.0F;
      float found = Float.NaN;
      Cosmetics.Group own = pet.group("eyes");
      if (own != null && (head.name().equals(own.parent()) || own == head)) {
         float big = 0.0F;
         float at = 0.0F;

         for (Cosmetics.Box b : own.boxes()) {
            if (!(b.w() * b.h() <= big) && !(Math.abs(b.x() + b.w() / 2.0F) < 0.3F)) {
               big = b.w() * b.h();
               at = own.py() + b.y() + b.h() / 2.0F;
            }
         }

         if (big > 0.0F) {
            return at;
         }
      }

      for (Cosmetics.Group g : pet.groups()) {
         boolean child = head.name().equals(g.parent());
         if (g == head || child) {
            float ox = child ? g.px() : 0.0F;
            float oy = child ? g.py() : 0.0F;
            float oz = child ? g.pz() : 0.0F;

            for (Cosmetics.Box bx : g.boxes()) {
               float x = ox + bx.x() + bx.w() / 2.0F - mid;
               float y = oy + bx.y() + bx.h() / 2.0F;
               if (!(bx.w() > skull.w() * 0.4F)
                  && !(bx.h() > skull.h() * 0.45F)
                  && !(Math.abs(x) < 0.3F)
                  && !(oz + bx.z() > skull.z() + 0.3F)
                  && !(y < skull.y())
                  && !(y > skull.y() + skull.h() * 0.8F)
                  && (Float.isNaN(found) || y < found)) {
                  found = y;
               }
            }
         }
      }

      return Float.isNaN(found) ? skull.y() + skull.h() * 0.42F : found;
   }

   private static float[] eyePoint(Cosmetics.Group eyes) {
      float x = 0.0F;
      float y = 0.0F;
      float z = 0.0F;
      int n = 0;

      for (Cosmetics.Box b : eyes.boxes()) {
         if (!(Math.abs(b.x() + b.w() / 2.0F) < 0.3F)) {
            x += eyes.px() + b.x() + b.w() / 2.0F;
            y += eyes.py() + b.y() + b.h() / 2.0F;
            z += eyes.pz() + b.z() + b.d() / 2.0F;
            n++;
         }
      }

      return n == 0 ? null : new float[]{x / n, y / n, z / n};
   }

   private static boolean near(Cosmetics.Box b, float[] p) {
      float r = 0.6F;
      return p[0] > b.x() - r && p[0] < b.x() + b.w() + r && p[1] > b.y() - r && p[1] < b.y() + b.h() + r && p[2] > b.z() - r && p[2] < b.z() + b.d() + r;
   }

   public static String spotForTest(Cosmetics.Def pet) {
      PetExtras.Spot s = spot(pet);
      return s == null ? "-" : String.format(Locale.ROOT, "%s x=%.1f top=%.1f z=%.1f w=%.1f d=%.1f", s.head(), s.x(), s.top(), s.z(), s.w(), s.d());
   }

   private static float volume(Cosmetics.Box b) {
      return b.w() * b.h() * b.d();
   }

   public static void drawHat(Cosmetics.Def pet, Cosmetics.Baked baked, PoseStack matrices, float age, float walk, boolean preview, PetExtras.Painter out) {
      drawHatAs(pet, hat(pet), extra(pet), baked, matrices, age, walk, preview, out);
   }

   public static void drawHatAs(
      Cosmetics.Def pet,
      Cosmetics.Def hat,
      Cosmetics.Def extra,
      Cosmetics.Baked baked,
      PoseStack matrices,
      float age,
      float walk,
      boolean preview,
      PetExtras.Painter out
   ) {
      if (hat != null) {
         drawOne(pet, hat, baked, matrices, age, walk, preview, out);
      }

      if (extra != null && (hat == null || !hat.id().equals(extra.id()))) {
         drawOne(pet, extra, baked, matrices, age, walk, preview, out);
      }
   }

   public static float[] headPoint(Cosmetics.Def pet, Cosmetics.Baked baked) {
      PetExtras.Spot s = spot(pet);
      if (s == null) {
         return null;
      } else {
         PoseStack ps = new PoseStack();

         for (String name : s.chain) {
            ModelPart part = baked.parts.get(name);
            if (part != null) {
               part.translateAndRotate(ps);
            }
         }

         Vector4f v = new Vector4f(s.x / 16.0F, (s.top + s.h * 0.15F) / 16.0F, s.z / 16.0F, 1.0F).mul(ps.last().pose());
         float k = ps.last().pose().getScale(new Vector3f()).x;
         return new float[]{v.x, v.y, v.z, Math.max(s.w, s.d) * 2.3F / 16.0F * k};
      }
   }

   private static void drawOne(
      Cosmetics.Def pet, Cosmetics.Def hat, Cosmetics.Baked baked, PoseStack matrices, float age, float walk, boolean preview, PetExtras.Painter out
   ) {
      PetExtras.Spot s = hat == null ? null : spot(pet);
      if (s != null) {
         matrices.pushPose();

         for (String name : s.chain) {
            ModelPart part = baked.parts.get(name);
            if (part != null) {
               if (!part.visible) {
                  matrices.popPose();
                  return;
               }

               part.translateAndRotate(matrices);
            }
         }

         float w = s.w / 8.0F * 1.04F;
         float d = s.d / 8.0F * 1.04F;
         switch (PetHats.place(hat.id())) {
            case EYES:
               matrices.translate(s.x / 16.0F, s.eyes / 16.0F, s.z / 16.0F);
               matrices.scale(w, (w + d) / 2.0F, d);
               break;
            case NECK:
            case THROAT:
               boolean bow = PetHats.place(hat.id()) == PetHats.Place.THROAT;
               float side = Math.min(w, d * 1.15F);
               matrices.translate(s.x / 16.0F, (s.top + s.h + (bow ? 0.5F : 0.1F) * side) / 16.0F, (bow ? s.z - s.d * 0.42F : s.z * 0.6F) / 16.0F);
               matrices.scale(side, side, side);
               break;
            default:
               matrices.translate(s.x / 16.0F, (s.top + 0.02F) / 16.0F, s.z / 16.0F);
               matrices.scale(w, (w + d) / 2.0F, d);
               matrices.translate(0.0F, 0.5F, 0.0F);
         }

         Cosmetics.Baked b = Cosmetics.baked(hat, preview);
         Cosmetics.animate(hat, b, age, walk);
         out.draw(hat, b, matrices);
         matrices.popPose();
      }
   }

   public static float growth(Cosmetics.Def pet) {
      if (Cosmetics.drawing != null) {
         Float v = Cosmetics.drawing.wingRight().get(pet.id());
         return v == null ? 1.0F : Math.max(0.0F, Math.min(1.0F, (v + 8.0F) / 16.0F));
      } else {
         Integer m = ModConfig.get().petBaby.get(pet.id());
         return m == null ? 1.0F : Math.min(1.0F, m.intValue() / 300.0F);
      }
   }

   public static boolean isBaby(Cosmetics.Def pet) {
      return ModConfig.get().petBaby.containsKey(pet.id());
   }

   public static float scale(Cosmetics.Def pet) {
      return Cosmetics.drawing != null ? 1.0F : 0.55F + 0.45F * growth(pet);
   }

   static void poseHead(Cosmetics.Def pet, Cosmetics.Baked baked, boolean reset) {
      PetExtras.Spot s = spot(pet);
      if (s != null && s.head.equals("head")) {
         float v = reset ? 1.0F : 1.0F + 0.39999998F * (1.0F - growth(pet));
         if (reset || v != 1.0F) {
            for (Map<String, ModelPart> parts : List.of(baked.parts, baked.glowParts)) {
               ModelPart head = parts.get("head");
               if (head != null) {
                  if (reset) {
                     head.xScale = head.yScale = head.zScale = 1.0F;
                  } else {
                     head.xScale *= v;
                     head.yScale *= v;
                     head.zScale *= v;
                  }
               }
            }
         }
      }
   }

   public static void setBaby(Cosmetics.Def pet, boolean baby) {
      ModConfig c = ModConfig.get();
      if (baby) {
         c.petBaby.put(pet.id(), 0);
      } else {
         c.petBaby.remove(pet.id());
      }

      c.saveCosmeticsOnly();
   }

   public static Float wireGrowth(String pet) {
      Integer m = ModConfig.get().petBaby.get(pet);
      return m == null ? null : Math.round(Math.min(1.0F, m.intValue() / 300.0F) * 32.0F) / 2.0F - 8.0F;
   }

   public static void tick(Minecraft mc) {
      LocalPlayer p = mc.player;
      if (p != null && mc.level != null && !mc.isPaused() && AccessControl.isAllowed()) {
         if (++playTicks >= 1200) {
            playTicks = 0;
            grow();
         }

         if (petCooldown > 0) {
            petCooldown--;
         }

         boolean down = mc.options.keyUse.isDown() && mc.screen == null;
         boolean click = down && !wasDown;
         wasDown = down;
         if (click && petCooldown == 0 && p.getMainHandItem().isEmpty()) {
            stroke(mc, p);
         }
      }
   }

   public static void grow() {
      ModConfig c = ModConfig.get();
      Set<String> seen = new HashSet<>();
      Cosmetics.Def a = Cosmetics.selected(Cosmetics.Slot.PET);
      Cosmetics.Def b = Cosmetics.selectedSecond();
      if (a != null) {
         seen.add(a.id());
      }

      if (b != null) {
         seen.add(b.id());
      }

      boolean changed = false;

      for (String id : seen) {
         Integer m = c.petBaby.get(id);
         if (m != null) {
            changed = true;
            if (m + 1 >= 300) {
               c.petBaby.remove(id);
            } else {
               c.petBaby.put(id, m + 1);
            }
         }
      }

      if (changed) {
         c.saveCosmeticsOnly();
      }
   }

   private static void stroke(Minecraft mc, LocalPlayer p) {
      Vec3 eye = p.getEyePosition();
      Vec3 look = p.getLookAngle();

      for (int i = 0; i < 2; i++) {
         Vec3 at = PetWalk.position(null, i);
         if (at != null && aimed(eye, look, at, PetWalk.isBig(null, i))) {
            if (PetWalk.isBig(null, i) && !p.isShiftKeyDown() && !Seat.riding() && Seat.toggle()) {
               petCooldown = 8;
               return;
            }

            love(mc, at, true);
            return;
         }
      }

      for (AbstractClientPlayer other : mc.level.players()) {
         if (other != p && OnlineCosmetics.look(other.getUUID()) != null && !(other.distanceToSqr(p) > 100.0)) {
            for (int ix = 0; ix < 2; ix++) {
               Vec3 at = PetWalk.position(other.getUUID(), ix);
               if (at != null && aimed(eye, look, at, PetWalk.isBig(other.getUUID(), ix))) {
                  love(mc, at, false);
                  return;
               }
            }
         }
      }

      if (p.isShiftKeyDown()) {
         for (int ixx = 0; ixx < 2; ixx++) {
            Cosmetics.Def def = ixx == 0 ? Cosmetics.selected(Cosmetics.Slot.PET) : Cosmetics.selectedSecond();
            if (def != null) {
               Vec3 at = PetWalk.position(null, ixx);
               if (at == null) {
                  double yaw = Math.toRadians(p.yBodyRot);
                  double side = ixx == 0 ? -0.65 : 0.65;
                  at = new Vec3(p.getX() + Math.cos(yaw) * side, p.getY() + 1.55, p.getZ() + Math.sin(yaw) * side);
               }

               love(mc, at, true);
            }
         }
      }
   }

   private static boolean aimed(Vec3 eye, Vec3 look, Vec3 at, boolean big) {
      Vec3 to = at.add(0.0, big ? 0.75 : 0.28, 0.0).subtract(eye);
      double along = to.dot(look);
      return along > 0.2 && along < 4.0 && to.subtract(look.scale(along)).length() < (big ? 0.95 : 0.5);
   }

   public static void love(Minecraft mc, Vec3 at, boolean own) {
      petCooldown = 8;
      strokesForTest++;
      RandomSource r = mc.level.getRandom();

      for (int i = 0; i < 5; i++) {
         mc.level
            .addParticle(
               ParticleTypes.HEART,
               at.x + (r.nextDouble() - 0.5) * 0.6,
               at.y + 0.45 + r.nextDouble() * 0.35,
               at.z + (r.nextDouble() - 0.5) * 0.6,
               0.0,
               0.02,
               0.0
            );
      }

      if (own) {
         PetMood.onPet();
      }
   }

   static void orbit(Cosmetics.Def pet, Cosmetics.Baked baked, float age) {
      if (FLOATING.contains(PremiumPets.withoutGold(pet.id())) && (Cosmetics.live || Cosmetics.drawing != null)) {
         if (Cosmetics.selected(Cosmetics.Slot.PET) != null && Cosmetics.selectedSecond() != null) {
            if (!Cosmetics.live || !(PetMood.sleep(age) > 0.0F)) {
               float t = age % 640.0F;
               if (!(t > 110.0F)) {
                  float e = t / 110.0F;
                  e = e * e * (3.0F - 2.0F * e);
                  double ang = e * Math.PI * 4.0 * (second ? -1 : 1);
                  double c = Math.cos(ang);
                  double s = Math.sin(ang);

                  for (Map<String, ModelPart> parts : List.of(baked.parts, baked.glowParts)) {
                     ModelPart part = parts.get("pet");
                     if (part != null) {
                        float x = part.x;
                        float z = part.z;
                        part.x = (float)(x * c + z * s);
                        part.z = (float)(-x * s + z * c);
                        part.yRot += (float)ang;
                        part.y = part.y + (float)Math.sin(t * 0.25F) * 1.5F;
                     }
                  }
               }
            }
         }
      }
   }

   private PetExtras() {
   }

   public interface Painter {
      void draw(Cosmetics.Def var1, Cosmetics.Baked var2, PoseStack var3);
   }

   record Spot(List<String> chain, String head, float x, float top, float z, float w, float d, float h, float eyes) {
   }
}
