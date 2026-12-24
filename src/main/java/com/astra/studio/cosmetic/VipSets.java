package com.astra.studio.cosmetic;

import java.util.List;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.ui.Lang;
import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.ModelPart;

public final class VipSets {
   static final String PREFIX = "vip_";
   public static final List<VipSets.Set> SETS = List.of(
      new VipSets.Set("kaiser", "Emperor", "Kaiser", -868018),
      new VipSets.Set("daemon", "Demon", "Dämon", -46550),
      new VipSets.Set("galaxie", "Galaxy", "Galaxie", -6266625),
      new VipSets.Set("eis", "Ice", "Eis", -8596225)
   );
   private static final Cosmetics.Mat GOLD = Cosmetics.dye(Cosmetics.m(-868018, -5728, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat GOLD_DARK = Cosmetics.m(-5211618, -7710188, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat VELVET = Cosmetics.m(-5237722, -7730148, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat ERMINE = Cosmetics.m(-263952, -1909554, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat ERMINE_TAIL = Cosmetics.m(-14804970, -13884384, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat RUBY = Cosmetics.glow(-2092705, -19505, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat SAPPHIRE = Cosmetics.glow(-13669377, -4797185, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat PEARL = Cosmetics.m(-1812, -1, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat OBSIDIAN = Cosmetics.m(-14477799, -13361121, Cosmetics.Pattern.VEINS);
   private static final Cosmetics.Mat HORN = Cosmetics.m(-12969444, -10607068, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat HORN_TIP = Cosmetics.m(-7591386, -4177872, Cosmetics.Pattern.GRADIENT);
   private static final Cosmetics.Mat EMBER = Cosmetics.dye(Cosmetics.glow(-46562, -16288, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat NEBULA = Cosmetics.dye(Cosmetics.m(-12967024, -8764200, Cosmetics.Pattern.GALAXY));
   private static final Cosmetics.Mat ORBIT = Cosmetics.dye(Cosmetics.glow(-6262529, -1517313, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat STAR = Cosmetics.glow(-3392, -1, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat PLANET_A = Cosmetics.m(-2061734, -4695492, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat PLANET_B = Cosmetics.m(-11884304, -3084033, Cosmetics.Pattern.WAVES);
   private static final Cosmetics.Mat PLANET_C = Cosmetics.m(-1525520, -4161312, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat PLANET_RING = Cosmetics.m(-6464, -2576256, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat ICE = Cosmetics.dye(Cosmetics.glow(-7546625, -1, Cosmetics.Pattern.GRADIENT));
   private static final Cosmetics.Mat ICE_DEEP = Cosmetics.dye(Cosmetics.m(-10701584, -3608321, Cosmetics.Pattern.SHINE));
   private static final Cosmetics.Mat FROST = Cosmetics.m(-721921, -2560776, Cosmetics.Pattern.NOISE);

   private VipSets() {
   }

   static void register() {
      capes();
      wings();
      kaiserCrown();
      daemonCrown();
      galaxieCrown();
      eisCrown();
      Cosmetics.auraDef("vip_kaiser_aura", "Emperor Aura", "Kaiser-Aura");
      Cosmetics.auraDef("vip_daemon_aura", "Demon Aura", "Dämonen-Aura");
      Cosmetics.auraDef("vip_galaxie_aura", "Planet Aura", "Planeten-Aura");
      Cosmetics.auraDef("vip_eis_aura", "Ice Queen Aura", "Eissplitter-Aura");
      Cosmetics.auraDef("vip_aura_dragon", "Light Dragon Aura", "Lichtdrachen-Aura");
      BigPets.register();
   }

   public static Cosmetics.Def part(VipSets.Set set, String part) {
      return Cosmetics.byId("vip_" + set.key() + "_" + part);
   }

   public static boolean worn(VipSets.Set set) {
      String p = "vip_" + set.key() + "_";
      String back = Cosmetics.selectedId(Cosmetics.Slot.BACK);
      return (back.equals(p + "cape") || back.equals(p + "wings"))
         && Cosmetics.selectedId(Cosmetics.Slot.HEAD).equals(p + "crown")
         && Cosmetics.selectedId(Cosmetics.Slot.AURA).equals(p + "aura");
   }

   public static boolean wear(VipSets.Set set) {
      if (!DiscordLink.has(16)) {
         return false;
      } else {
         ModConfig c = ModConfig.get();
         String p = "vip_" + set.key() + "_";
         boolean wingsNext = worn(set) && c.cosmeticBack.equals(p + "cape");
         c.cosmeticHead = p + "crown";
         c.cosmeticAura = p + "aura";
         c.cosmeticBack = p + (wingsNext ? "wings" : "cape");
         c.cosmeticsOn = true;
         c.saveCosmeticsOnly();
         return true;
      }
   }

   public static void takeOff(VipSets.Set set) {
      ModConfig c = ModConfig.get();
      String p = "vip_" + set.key() + "_";
      if (c.cosmeticHead.startsWith(p)) {
         c.cosmeticHead = "";
      }

      if (c.cosmeticBack.startsWith(p)) {
         c.cosmeticBack = "";
      }

      if (c.cosmeticAura.startsWith(p)) {
         c.cosmeticAura = "";
      }

      c.saveCosmeticsOnly();
   }

   private static void capes() {
      Cosmetics.artCape("vip_kaiser_cape", "Emperor Cape", "Kaiser-Cape", -4710348, c -> CapeArt.kaiser(c, false), true);
      CapeFx.add("vip_kaiser_cape", -4710348, new int[]{-16310, -3400}, List.of(new CapeFx.Layer(c -> CapeArt.kaiser(c, true), false, (u, v, t, p, uv) -> {
         float s = CapeFx.sweep(u * 0.6F + v * 0.4F, t, 4.0F, 1.7F, 0.1F);
         return Auras.lit(Auras.mix(p[0], p[1], s), 0.12F + 0.08F * Mth.sin(t * 1.4F - v * 4.0F) + 0.9F * s);
      })), CapeFx.twinkle(16, 101, 1.15F, 0.1F, 0.9F, 1), CapeFx.drift(10, 102, 0.36F, 0.08F, 0.03F, 0, 1, 0.6F));
      Cosmetics.artCape("vip_daemon_cape", "Demon Cape", "Dämonen-Cape", -3659750, c -> CapeArt.daemon(c, false), true);
      CapeFx.add(
         "vip_daemon_cape",
         -3659750,
         new int[]{-54768, -30176, -8080},
         List.of(new CapeFx.Layer(c -> CapeArt.daemon(c, true), false, (u, v, t, p, uv) -> {
            float b = CapeFx.blob(u * 0.7F, v, t * 1.3F);
            float beat = Math.max(0.0F, Mth.sin(t * 2.1F));
            return Auras.lit(Auras.mix(p[0], p[2], 0.25F + 0.5F * b * beat), 0.3F + 0.35F * b + 0.35F * beat * beat);
         })),
         new CapeFx.Dust(
            false,
            (t, p, out) -> {
               for (int i = 0; i < 30; i++) {
                  float life = 0.8F + 0.7F * Auras.hash(i, 1, 111);
                  float pr = t / life + Auras.hash(i, 2, 111) * 5.0F;
                  float f = CapeFx.frac(pr);
                  int round = (int)Math.floor(pr);
                  float u = 0.07F + 0.86F * Auras.hash(i, round, 112) + 0.03F * Mth.sin(t * 5.0F + i);
                  float r = (1.7F - 1.25F * f) * (0.7F + 0.5F * Auras.hash(i, 3, 111));
                  int c = f < 0.4F ? Auras.mix(p[2], p[1], f / 0.4F) : Auras.mix(p[1], p[0], (f - 0.4F) / 0.6F);
                  out.put(
                     Mth.clamp(u, 0.06F, 0.94F),
                     0.97F - f * (0.16F + 0.22F * Auras.hash(i, round, 113)),
                     r * 0.75F,
                     r * 1.25F,
                     0.0F,
                     Auras.lit(c, 0.6F * (1.0F - f) * Math.min(1.0F, f * 6.0F))
                  );
               }
            }
         ),
         CapeFx.drift(14, 114, 0.35F, 0.2F, 0.05F, 2, 0, 0.9F)
      );
      Cosmetics.artCape("vip_galaxie_cape", "Black Hole Cape", "Schwarzes-Loch-Cape", -9811752, CapeArt::hole, true);
      float hx = 40.0F;
      float hy = 52.0F;
      float hr = 9.0F;
      float tilt = -0.35F;
      CapeFx.add("vip_galaxie_cape", -9811752, new int[]{-2856, -22966, -2602358, -1}, List.of(new CapeFx.Layer(CapeArt::disk, true, (u, v, t, p, uv) -> {
         float dx = u * 80.0F - hx;
         float dy = v * 128.0F - hy;
         float c = Mth.cos(-tilt);
         float s = Mth.sin(-tilt);
         float ax = dx * c - dy * s;
         float ay = dx * s + dy * c;
         float by = ay / 0.35F;
         float r = Mth.sqrt(ax * ax + by * by);
         PremiumWave.turn(ax, by, t * 0.8F, 0.7692308F, uv);
         if (!(r > 31.0F) && (!(ay < 0.6F) || !(dx * dx + dy * dy < hr * hr))) {
            float f = Mth.clamp((r - 9.0F) / 20.0F, 0.0F, 1.0F);
            float side = 0.8F - 0.3F * ax / 30.0F;
            return Auras.lit(f < 0.45F ? Auras.mix(p[0], p[1], f / 0.45F) : Auras.mix(p[1], p[2], (f - 0.45F) / 0.55F), side);
         } else {
            return Auras.lit(0, 0.0F);
         }
      })), CapeFx.twinkle(20, 121, 0.9F, 0.0F, 1.0F, 3), CapeFx.shooting(6.5F, 3));
      Cosmetics.artCape("vip_eis_cape", "Northern Lights Cape", "Polarlicht-Cape", -11885344, CapeArt::frost, true);
      CapeFx.Shade one = (u, v, t, p, uv) -> {
         uv[0] = 0.08F + 0.84F * u + 0.07F * Mth.sin(v * 7.0F + t * 0.7F) * (1.0F - v);
         uv[1] = v + 0.16F + 0.045F * Mth.sin(u * 6.5F + t * 0.9F) + 0.02F * Mth.sin(u * 14.0F - t * 1.3F);
         return uv[1] > 0.99F
            ? Auras.lit(0, 0.0F)
            : Auras.lit(
               Auras.mix(p[0], p[2], Mth.clamp((0.36F - v) / 0.3F, 0.0F, 1.0F)), 0.75F + 0.2F * Mth.sin(t * 1.1F + u * 8.0F)
            );
      };
      CapeFx.Shade two = (u, v, t, p, uv) -> {
         uv[0] = 0.92F - 0.84F * u + 0.06F * Mth.sin(v * 5.0F - t * 0.6F) * (1.0F - v);
         uv[1] = v + 0.28F + 0.05F * Mth.sin(u * 5.0F - t * 0.7F + 2.0F);
         return uv[1] > 0.99F
            ? Auras.lit(0, 0.0F)
            : Auras.lit(
               Auras.mix(p[1], p[2], Mth.clamp((0.3F - v) / 0.25F, 0.0F, 1.0F)), 0.5F + 0.2F * Mth.sin(t * 0.8F - u * 6.0F)
            );
      };
      CapeFx.add(
         "vip_eis_cape",
         -11885344,
         new int[]{-13893712, -13575937, -6660865, -721921},
         List.of(new CapeFx.Layer(CapeArt::aurora, false, one), new CapeFx.Layer(CapeArt::aurora, false, two)),
         CapeFx.drift(34, 131, 0.36F, -0.08F, 0.04F, 3, 3, 0.85F),
         CapeFx.twinkle(12, 132, 1.0F, 0.5F, 1.0F, 3)
      );
   }

   private static void wings() {
      Cosmetics.artWings("vip_kaiser_wings", "Emperor Wings", "Kaiser-Flügel", -993120, CapeArt::kaiserWing, false, 0.36F, 0.12F, 0.08F);
      CapeFx.add(
         "vip_kaiser_wings",
         -993120,
         new int[]{-14240, -2352},
         List.of(new CapeFx.Layer(CapeFx.bright(CapeArt::kaiserWing, 0.72, 1.8), false, (u, v, t, p, uv) -> {
            float s = CapeFx.sweep(u * 0.5F + (1.0F - v) * 0.5F, t, 3.8F, 1.6F, 0.13F);
            return Auras.lit(Auras.mix(p[0], p[1], s), 0.06F + 0.6F * s);
         }, 2)),
         CapeFx.twinkle(10, 141, 1.15F, 0.05F, 0.8F, 1),
         CapeFx.drift(12, 142, 0.4F, 0.08F, 0.03F, 0, 1, 0.8F)
      );
      Cosmetics.artWings(
         "vip_daemon_wings",
         "Demon Wings",
         "Dämonen-Flügel",
         -3659750,
         c -> CapeArt.dragonWing(c, -14547190, -9825770, -7710128, -42466, 731, false),
         false,
         0.32F,
         0.16F,
         0.075F
      );
      CapeFx.add(
         "vip_daemon_wings",
         -3659750,
         new int[]{-54768, -30176, -8080},
         List.of(new CapeFx.Layer(c -> CapeArt.dragonWing(c, -14547190, -9825770, -7710128, -42466, 731, true), false, (u, v, t, p, uv) -> {
            float b = CapeFx.blob(u * 0.9F, v * 1.4F, t * 1.5F);
            float beat = Math.max(0.0F, Mth.sin(t * 2.1F));
            return Auras.lit(b < 0.55F ? Auras.mix(p[0], p[1], b / 0.55F) : Auras.mix(p[1], p[2], (b - 0.55F) / 0.45F), 0.25F + 0.55F * b + 0.25F * beat);
         })),
         CapeFx.drift(20, 152, 0.45F, 0.16F, 0.05F, 2, 0, 0.95F)
      );
      Cosmetics.artWings("vip_galaxie_wings", "Nebula Wings", "Sternennebel-Flügel", -10853664, c -> CapeArt.nebulaWing(c, false), false, 0.35F, 0.12F, 0.08F);
      CapeFx.add(
         "vip_galaxie_wings",
         -10853664,
         new int[]{-2077953, -11875329, -1},
         List.of(new CapeFx.Layer(c -> CapeArt.nebulaWing(c, true), false, (u, v, t, p, uv) -> {
            float b = CapeFx.blob(u, v, t * 0.8F);
            float s = CapeFx.sweep(u, t, 4.2F, 1.6F, 0.12F);
            return Auras.lit(Auras.mix(Auras.mix(p[0], p[1], b), p[2], s), 0.35F + 0.4F * b + 0.6F * s);
         })),
         CapeFx.twinkle(16, 161, 1.0F, 0.0F, 0.95F, 2),
         CapeFx.shooting(5.0F, 2)
      );
      Cosmetics.artWings("vip_eis_wings", "Ice Crystal Wings", "Eiskristall-Flügel", -8599308, CapeArt::iceWing, false, 0.34F, 0.1F, 0.08F);
      CapeFx.add(
         "vip_eis_wings",
         -8599308,
         new int[]{-9648908, -1508609},
         List.of(new CapeFx.Layer(CapeFx.bright(CapeArt::iceWing, 0.75, 1.8), false, (u, v, t, p, uv) -> {
            float s = CapeFx.sweep(u, t, 3.4F, 1.3F, 0.14F);
            return Auras.lit(Auras.mix(p[0], p[1], s), 0.06F + 0.07F * CapeFx.blob(u, v, t) + 0.5F * s);
         }, 2)),
         CapeFx.drift(18, 171, 0.42F, -0.08F, 0.04F, 1, 1, 0.85F),
         CapeFx.twinkle(12, 172, 1.15F, 0.0F, 1.0F, 1)
      );
   }

   private static void kaiserCrown() {
      Cosmetics.Builder b = Cosmetics.hat("vip_kaiser_crown", "Emperor Crown", "Kaiserkrone");
      b.box(-4.7F, -9.0F, -4.7F, 9.4F, 1.5F, 9.4F, ERMINE);

      for (int i = 0; i < 4; i++) {
         float at = -3.4F + i * 2.1F;
         b.box(at, -8.6F, -4.78F, 0.35F, 0.75F, 0.1F, ERMINE_TAIL)
            .box(at, -8.6F, 4.68F, 0.35F, 0.75F, 0.1F, ERMINE_TAIL)
            .box(-4.78F, -8.6F, at, 0.1F, 0.75F, 0.35F, ERMINE_TAIL)
            .box(4.68F, -8.6F, at, 0.1F, 0.75F, 0.35F, ERMINE_TAIL);
      }

      b.box(-4.4F, -10.8F, -4.4F, 8.8F, 1.8F, 8.8F, GOLD)
         .box(-4.5F, -10.95F, -4.5F, 9.0F, 0.3F, 9.0F, GOLD_DARK)
         .box(-3.5F, -13.2F, -3.5F, 7.0F, 2.6F, 7.0F, VELVET)
         .box(-2.6F, -14.2F, -2.6F, 5.2F, 1.1F, 5.2F, VELVET);

      for (int i = 0; i < 4; i++) {
         float yaw = i * (float) (Math.PI / 2);
         b.group("side" + i, 0.0F, 0.0F, 0.0F, 0.0F, yaw, 0.0F)
            .box(-0.7F, -10.6F, -4.65F, 1.4F, 1.4F, 0.4F, i % 2 == 0 ? RUBY : SAPPHIRE)
            .box(-2.6F, -10.3F, -4.6F, 0.8F, 0.8F, 0.3F, PEARL)
            .box(1.8F, -10.3F, -4.6F, 0.8F, 0.8F, 0.3F, PEARL)
            .box(-0.5F, -13.1F, -4.35F, 1.0F, 2.3F, 0.6F, GOLD)
            .box(-1.2F, -12.3F, -4.3F, 2.4F, 0.7F, 0.5F, GOLD)
            .box(-0.4F, -13.8F, -4.3F, 0.8F, 0.8F, 0.5F, PEARL)
            .child("arch" + i, "side" + i, 0.0F, -13.0F, -4.1F, 0.5F, 0.0F, 0.0F)
            .box(-0.45F, -0.35F, 0.0F, 0.9F, 0.6F, 4.9F, GOLD)
            .box(-0.25F, -0.6F, 0.8F, 0.5F, 0.35F, 0.5F, PEARL)
            .box(-0.25F, -0.6F, 2.0F, 0.5F, 0.35F, 0.5F, PEARL)
            .box(-0.25F, -0.6F, 3.2F, 0.5F, 0.35F, 0.5F, PEARL);
         b.group("corner" + i, 0.0F, 0.0F, 0.0F, 0.0F, yaw + (float) (Math.PI / 4), 0.0F)
            .box(-0.35F, -12.4F, -5.7F, 0.7F, 1.7F, 0.5F, GOLD)
            .box(-0.4F, -13.1F, -5.75F, 0.8F, 0.8F, 0.6F, i % 2 == 0 ? SAPPHIRE : RUBY);
      }

      b.group("orb", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.95F, -17.0F, -0.95F, 1.9F, 1.9F, 1.9F, SAPPHIRE)
         .box(-1.05F, -16.25F, -1.05F, 2.1F, 0.4F, 2.1F, GOLD)
         .box(-0.25F, -19.2F, -0.25F, 0.5F, 2.3F, 0.5F, GOLD)
         .box(-0.85F, -18.6F, -0.25F, 1.7F, 0.5F, 0.5F, GOLD);
      b.done();
   }

   private static void daemonCrown() {
      Cosmetics.Builder b = Cosmetics.hat("vip_daemon_crown", "Demon Crown", "Dämonenkrone")
         .box(-4.5F, -9.6F, -4.5F, 9.0F, 1.9F, 9.0F, OBSIDIAN)
         .box(-4.58F, -8.9F, -4.58F, 9.16F, 0.35F, 9.16F, EMBER);
      float[][] spikes = new float[][]{
         {-3.6F, -4.3F, 1.8F}, {-1.9F, -4.35F, 2.8F}, {1.1F, -4.35F, 2.8F}, {2.8F, -4.3F, 1.8F}, {-3.4F, 3.6F, 1.6F}, {-0.4F, 3.65F, 2.2F}, {2.6F, 3.6F, 1.6F}
      };

      for (float[] s : spikes) {
         b.box(s[0], -9.6F - s[2], s[1], 0.8F, s[2], 0.7F, OBSIDIAN).box(s[0] + 0.2F, -10.3F - s[2], s[1] + 0.15F, 0.4F, 0.8F, 0.4F, EMBER);
      }

      b.group("gem", 0.0F, -10.2F, -4.6F, 0.0F, 0.0F, (float) (Math.PI / 4)).box(-0.9F, -0.9F, -0.35F, 1.8F, 1.8F, 0.6F, EMBER);

      for (int side = -1; side <= 1; side += 2) {
         String n = side > 0 ? "L" : "R";
         b.group("h0" + n, side * 4.1F, -8.8F, -0.4F, -0.15F, 0.0F, side * 1.15F)
            .box(-1.15F, -2.6F, -1.15F, 2.3F, 2.8F, 2.3F, HORN)
            .child("h1" + n, "h0" + n, 0.0F, -2.4F, 0.0F, 0.05F, 0.0F, side * -0.5F)
            .box(-1.0F, -2.6F, -1.0F, 2.0F, 2.8F, 2.0F, HORN)
            .box(-1.08F, -0.4F, -1.08F, 2.16F, 0.35F, 2.16F, EMBER)
            .child("h2" + n, "h1" + n, 0.0F, -2.4F, 0.0F, 0.1F, 0.0F, side * -0.55F)
            .box(-0.8F, -2.5F, -0.8F, 1.6F, 2.7F, 1.6F, HORN)
            .box(-0.88F, -0.4F, -0.88F, 1.76F, 0.3F, 1.76F, EMBER)
            .child("h3" + n, "h2" + n, 0.0F, -2.3F, 0.0F, 0.12F, 0.0F, side * -0.4F)
            .box(-0.6F, -2.2F, -0.6F, 1.2F, 2.4F, 1.2F, HORN_TIP)
            .child("h4" + n, "h3" + n, 0.0F, -2.0F, 0.0F, 0.15F, 0.0F, side * -0.3F)
            .box(-0.35F, -1.9F, -0.35F, 0.7F, 2.1F, 0.7F, HORN_TIP);
      }

      for (int i = 0; i < 3; i++) {
         b.group("fire" + i, (i - 1) * 1.9F, -10.4F, i == 1 ? -0.6F : 0.8F, 0.0F, 0.0F, 0.0F)
            .box(-0.55F, -1.9F, -0.55F, 1.1F, 2.1F, 1.1F, EMBER)
            .box(-0.3F, -2.7F, -0.3F, 0.6F, 0.9F, 0.6F, EMBER);
      }

      b.anim((p, age, walk) -> {
         for (int i = 0; i < 3; i++) {
            ModelPart f = p.get("fire" + i);
            f.yScale = 1.0F + 0.25F * Mth.sin(age * 0.5F + i * 2.0F) + 0.12F * Mth.sin(age * 1.3F + i);
            f.xScale = f.zScale = 1.0F - 0.12F * Mth.sin(age * 0.5F + i * 2.0F);
            f.zRot = 0.12F * Mth.sin(age * 0.35F + i);
         }
      }).done();
   }

   private static void galaxieCrown() {
      Cosmetics.Builder b = Cosmetics.hat("vip_galaxie_crown", "Galaxy Crown", "Galaxiekrone").group("ring", 0.0F, -11.6F, 0.0F, 0.12F, 0.0F, 0.1F);
      int n = 16;

      for (int i = 0; i < n; i++) {
         float a = i * (float) (Math.PI * 2) / n;
         b.child("seg" + i, "ring", Mth.sin(a) * 4.9F, 0.0F, Mth.cos(a) * 4.9F, 0.0F, a, 0.0F)
            .box(-1.02F, -0.55F, -0.4F, 2.04F, 1.1F, 0.8F, NEBULA)
            .box(-1.04F, -0.12F, -0.48F, 2.08F, 0.24F, 0.96F, ORBIT);
         if (i % 2 == 0) {
            b.box(-0.35F, i % 4 == 0 ? -2.3F : -1.6F, -0.3F, 0.7F, i % 4 == 0 ? 1.8F : 1.1F, 0.6F, NEBULA)
               .box(-0.3F, i % 4 == 0 ? -3.0F : -2.2F, -0.3F, 0.6F, 0.6F, 0.6F, STAR);
         }
      }

      b.group("star", 0.0F, -14.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.9F, -0.9F, -0.9F, 1.8F, 1.8F, 1.8F, STAR)
         .child("star2", "star", 0.0F, 0.0F, 0.0F, (float) (Math.PI / 4), 0.0F, (float) (Math.PI / 4))
         .box(-0.9F, -0.9F, -0.9F, 1.8F, 1.8F, 1.8F, STAR);

      for (int ix = 0; ix < 3; ix++) {
         b.group("orbit" + ix, 0.0F, -12.6F - ix * 0.8F, 0.0F, 0.18F - 0.2F * ix, ix * 2.1F, 0.12F * ix);
      }

      b.child("planet0", "orbit0", 7.4F, 0.0F, 0.0F, 0.0F, 0.0F, 0.3F)
         .box(-0.9F, -0.9F, -0.9F, 1.8F, 1.8F, 1.8F, PLANET_A)
         .child("planet1", "orbit1", 8.6F, 0.0F, 0.0F, 0.0F, 0.0F, -0.2F)
         .box(-1.2F, -1.2F, -1.2F, 2.4F, 2.4F, 2.4F, PLANET_B)
         .child("planet2", "orbit2", 6.4F, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F)
         .box(-0.75F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F, PLANET_C)
         .box(-1.5F, -0.1F, -1.5F, 3.0F, 0.2F, 3.0F, PLANET_RING);
      b.anim((p, age, walk) -> {
         ModelPart ring = p.get("ring");
         ring.yRot = age * 0.02F;
         ring.y = -11.6F + 0.4F * Mth.sin(age * 0.06F);
         ModelPart star = p.get("star");
         star.yRot = age * 0.07F;
         star.y = -14.6F + 0.5F * Mth.sin(age * 0.06F + 1.0F);
         star.xScale = star.yScale = star.zScale = 1.0F + 0.12F * Mth.sin(age * 0.2F);

         for (int ix = 0; ix < 3; ix++) {
            p.get("orbit" + ix).yRot = ix * 2.1F + age * (0.06F - 0.014F * ix);
            p.get("planet" + ix).yRot = age * 0.09F;
         }
      }).done();
   }

   private static void eisCrown() {
      Cosmetics.Builder b = Cosmetics.hat("vip_eis_crown", "Ice Crown", "Eiskrone")
         .box(-4.5F, -9.1F, -4.5F, 9.0F, 1.4F, 9.0F, FROST)
         .box(-4.35F, -10.0F, -4.35F, 8.7F, 1.0F, 8.7F, ICE_DEEP);
      int n = 14;

      for (int i = 0; i < n; i++) {
         float a = i * (float) (Math.PI * 2) / n;
         float front = Mth.cos(a);
         float h = (i % 2 == 0 ? 4.4F : 2.5F) + 1.6F * Math.max(0.0F, front) * (i % 2 == 0 ? 1.0F : 0.4F);
         float r = 4.1F;
         b.group("spike" + i, -Mth.sin(a) * r, -9.8F, -Mth.cos(a) * r, 0.0F, a, 0.0F)
            .child("s" + i, "spike" + i, 0.0F, 0.0F, 0.0F, 0.2F, 0.0F, 0.0F)
            .box(-0.65F, -h * 0.62F, -0.5F, 1.3F, h * 0.62F + 0.4F, 1.0F, ICE_DEEP)
            .box(-0.42F, -h, -0.32F, 0.84F, h * 0.5F, 0.64F, ICE)
            .box(-0.2F, -h - 0.8F, -0.15F, 0.4F, 0.9F, 0.3F, ICE);
      }

      b.group("flake", 0.0F, -17.2F, 0.0F, 0.0F, 0.0F, 0.0F);

      for (int i = 0; i < 3; i++) {
         b.child("arm" + i, "flake", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, i * (float) Math.PI / 3.0F)
            .box(-0.18F, -2.1F, -0.18F, 0.36F, 4.2F, 0.36F, ICE)
            .box(-0.7F, -1.5F, -0.14F, 1.4F, 0.28F, 0.28F, ICE)
            .box(-0.7F, 1.2F, -0.14F, 1.4F, 0.28F, 0.28F, ICE);
      }

      b.anim((p, age, walk) -> {
         ModelPart f = p.get("flake");
         f.yRot = age * 0.05F;
         f.y = -17.2F + 0.5F * Mth.sin(age * 0.07F);
      }).done();
   }

   public record Set(String key, String en, String de, int color) {
      public String label() {
         return Lang.t(this.en, this.de);
      }
   }
}
