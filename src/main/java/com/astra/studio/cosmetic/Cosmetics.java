package com.astra.studio.cosmetic;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.perf.FpsSaver;
import com.astra.studio.ui.Lang;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class Cosmetics {
   private static final int ART_SCALE = 24;
   private static final int HD_SCALE = 4;
   public static final List<Cosmetics.Dye> DYES = List.of(
      new Cosmetics.Dye(-1754827, "Red", "Rot"),
      new Cosmetics.Dye(-30166, "Orange", "Orange"),
      new Cosmetics.Dye(-14020, "Gold", "Gold"),
      new Cosmetics.Dye(-6560950, "Lime", "Hellgrün"),
      new Cosmetics.Dye(-13715364, "Green", "Grün"),
      new Cosmetics.Dye(-13641240, "Cyan", "Cyan"),
      new Cosmetics.Dye(-10835713, "Light Blue", "Hellblau"),
      new Cosmetics.Dye(-13673504, "Blue", "Blau"),
      new Cosmetics.Dye(-6595329, "Purple", "Lila"),
      new Cosmetics.Dye(-41035, "Pink", "Pink"),
      new Cosmetics.Dye(-723720, "White", "Weiß"),
      new Cosmetics.Dye(-14013904, "Black", "Schwarz")
   );
   public static final List<Cosmetics.Dye> FUR = List.of(
      new Cosmetics.Dye(-13949662, "Black", "Schwarz"),
      new Cosmetics.Dye(-790552, "White", "Weiß"),
      new Cosmetics.Dye(-7435124, "Gray", "Grau"),
      new Cosmetics.Dye(-10732764, "Dark brown", "Dunkelbraun"),
      new Cosmetics.Dye(-1518936, "Cream", "Creme"),
      new Cosmetics.Dye(-3644374, "Ginger", "Rotbraun")
   );
   static final Cosmetics.Mat STRAW = m(-2509750, -4616402, Cosmetics.Pattern.WEAVE);
   static final Cosmetics.Mat STRAW_LIGHT = m(-995478, -2576308, Cosmetics.Pattern.WEAVE);
   static final Cosmetics.Mat STRAW_BRIM = m(-1854902, -3895249, Cosmetics.Pattern.WEAVE);
   static final Cosmetics.Mat STRAW_STRAND = m(-667030, -2512578, Cosmetics.Pattern.FEATHER);
   static final Cosmetics.Mat HAT_BAND_DARK = m(-11912662, -13424612, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat RIBBON_RED = dye(m(-4179669, -7462375, Cosmetics.Pattern.STRIPES));
   static final Cosmetics.Mat SOMBRERO = m(-3168661, -5207984, Cosmetics.Pattern.WEAVE);
   static final Cosmetics.Mat SOMBRERO_EDGE = m(-6658508, -8761818, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SOMBRERO_BAND = dye(m(-2937041, -13730510, Cosmetics.Pattern.ZIGZAG));
   static final Cosmetics.Mat FELT_BLACK = m(-14803418, -13882312, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BAND_RED = dye(m(-5103052, -8514012, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat LEATHER = dye(m(-8761811, -10601952, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat LEATHER_DARK = m(-12703978, -14018291, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat GOLD = m(-1525469, -7558, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat GEM_RED = m(-2092705, -19505, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat GEM_BLUE = m(-13669377, -4797185, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat GEM_GREEN = m(-15485590, -5705525, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat HALO = dye(glow(-3936, -1, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat PARTY = dye(m(-45158, -11549697, Cosmetics.Pattern.DIAGONAL));
   static final Cosmetics.Mat POMPOM = m(-657931, -2434342, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat WIZARD = dye(m(-11851141, -7857, Cosmetics.Pattern.STARS));
   static final Cosmetics.Mat SANTA_RED = m(-3790808, -6414818, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat FUR_WHITE = m(-723724, -2565928, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat CHEF_WHITE = m(-328966, -1907998, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat METAL = m(-6642771, -9472128, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat BONE = m(-1186872, -3556200, Cosmetics.Pattern.GRADIENT);
   static final Cosmetics.Mat FUR_DARK = dye(m(-13948109, -12763833, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat PINK = m(-743495, -1733469, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BUNNY = m(-526345, -2039584, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat DEVIL = dye(m(-4776932, -10614005, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat HP_BLACK = m(-14671834, -13355970, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat HP_ACCENT = dye(m(-7643914, -1292135, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat CAP_BLUE = dye(m(-14395451, -14991473, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat CAP_DARK = dye(m(-15324838, -15852480, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat LENS_DARK = dye(m(-15724520, -10855816, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat FRAME = m(-15658732, -14013904, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat FRAME_WHITE = m(-855310, -3092272, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat LENS_RED = m(-1754827, -30080, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat LENS_CYAN = m(-16728876, -8060929, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat NOSE_RED = m(-1754827, -12846, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat MUSTACHE = m(-12703965, -10665929, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat MASK = dye(m(-15000798, -7643914, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat FEATHER = m(-460545, -3157018, Cosmetics.Pattern.FEATHER);
   static final Cosmetics.Mat CANVAS = dye(m(-11637958, -12823248, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat CANVAS_DARK = dye(m(-13350614, -14140896, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat STRAP = m(-10864094, -12638187, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat JET_METAL = m(-5194043, -8875876, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat JET_DARK = m(-13154481, -14273992, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat FLAME = glow(-19712, -43230, Cosmetics.Pattern.GRADIENT);
   static final Cosmetics.Mat LENS_GOLD = dye(m(-26624, -8014, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat STRAP_BLUE = dye(m(-15374912, -15906911, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat LENS_GLASS = m(-4987396, -1, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat KNIT = dye(m(-13726860, -14522022, Cosmetics.Pattern.STRIPES));
   static final Cosmetics.Mat KNIT_DARK = dye(m(-14786736, -13726860, Cosmetics.Pattern.WEAVE));
   static final Cosmetics.Mat LEAF = m(-11751600, -13730510, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat PETAL_PINK = m(-32597, -11808, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat PETAL_YELLOW = m(-8133, -2659, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat PETAL_BLUE = m(-10177034, -2691841, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat PETAL_WHITE = m(-460552, -3152, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat PROPELLER_CAP = dye(m(-1754827, -10929, Cosmetics.Pattern.DIAGONAL));
   static final Cosmetics.Mat BLADE = m(-14776091, -7288071, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat BLADE_2 = m(-16121, -4941, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat ALIEN = m(-8604862, -11171025, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat ALIEN_GLOW = glow(-5046439, -721023, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat WOOD = m(-7508381, -9614271, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BLADE_DIAMOND = m(-11677471, -2033670, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat FOX = m(-1671646, -3578342, Cosmetics.Pattern.NOISE);
   public static final List<Cosmetics.Def> ALL = new ArrayList<>();
   private static final Map<String, Cosmetics.Def> BY_ID = new LinkedHashMap<>();
   private static float flapPhase;
   private static float flapAmp;
   static boolean live;
   static final String[] CAPE_PARTS = new String[]{"cape", "cape1", "cape2", "cape3"};
   public static OnlineCosmetics.Remote drawing;
   public static final float SIZE_MIN = 1.0F;
   public static final float SIZE_MAX = 1.5F;
   private static final Map<String, Cosmetics.Baked> WORLD = new HashMap<>();
   private static final Map<String, Cosmetics.Baked> PREVIEW = new HashMap<>();
   private static final Map<String, Cosmetics.Baked> REMOTE = new HashMap<>();
   private static final Map<String, Identifier> REMOTE_TEX = new HashMap<>();
   private static final int REMOTE_LIMIT = 400;
   private static boolean remoteFull;
   private static final Map<String, Identifier> TEXTURES = new HashMap<>();
   private static final Map<String, Cosmetics.Layout> LAYOUTS = new HashMap<>();
   private static final Map<String, List<Cosmetics.Walls>> WALLS = new HashMap<>();
   private static final int TOP = 0;
   private static final int BOTTOM = 1;
   private static final int SIDE = 2;
   private static final int FRONT = 3;
   private static final int BACK_FACE = 4;
   private static final String[] DIGIT0 = new String[]{"111", "101", "101", "101", "111"};
   private static final String[] DIGIT2 = new String[]{"111", "001", "111", "100", "111"};

   static Cosmetics.Mat m(int base, int second, Cosmetics.Pattern p) {
      return new Cosmetics.Mat(base, second, p, false, false, null);
   }

   static Cosmetics.Mat glow(int base, int second, Cosmetics.Pattern p) {
      return new Cosmetics.Mat(base, second, p, true, false, null);
   }

   static Cosmetics.Mat dye(Cosmetics.Mat m) {
      return new Cosmetics.Mat(m.base(), m.second(), m.pattern(), m.glow(), true, m.art());
   }

   static Cosmetics.Animator wings(float open, float flap, float speed) {
      return (p, age, walk) -> {
         boolean jump = live && ModConfig.get().wingJump;
         float boost = jump ? CosmeticMotion.flapBoost(age) : 0.0F;
         float spread = jump ? CosmeticMotion.glide(age) : 0.0F;
         float a = jump ? CosmeticMotion.wingAge(age) : age;
         flapPhase = a * speed;
         flapAmp = flap * (1.0F + boost * 2.2F + spread * 0.6F);
         float f = (float)Math.sin(flapPhase) * flapAmp + walk * 0.25F;
         float o = open + spread * 0.35F - boost * 0.12F;
         p.get("left").yRot = -o - f;
         p.get("right").yRot = o + f;
      };
   }

   private static void artCape(String id, String en, String de, int inner, ArtCapes.Art art) {
      artCape(id, en, de, inner, art, false);
   }

   static void artCape(String id, String en, String de, int inner, ArtCapes.Art art, boolean dye) {
      back(id, en, de)
         .group("cape", 0.0F, 0.0F, 2.0F, 0.12F, 0.0F, 0.0F)
         .box(-5.0F, 0.0F, 0.0F, 10.0F, 16.0F, 1.0F, new Cosmetics.Mat(inner, ArtCapes.mix(inner, -16777216, 0.35), Cosmetics.Pattern.NOISE, false, dye, art))
         .anim(cape())
         .done();
   }

   static void artWings(String id, String en, String de, int base, ArtCapes.Art art, boolean glow, float open, float flap, float speed) {
      Cosmetics.Mat left = new Cosmetics.Mat(base, base, Cosmetics.Pattern.FLAT, glow, true, ArtWings.mirrored(art));
      Cosmetics.Mat right = new Cosmetics.Mat(base, base, Cosmetics.Pattern.FLAT, glow, true, art);
      back(id, en, de)
         .group("left", 1.5F, 1.0F, 2.3F, 0.0F, -open, 0.0F)
         .box(0.0F, -10.0F, 0.0F, 14.0F, 20.0F, 1.1F, left)
         .group("right", -1.5F, 1.0F, 2.3F, 0.0F, open, 0.0F)
         .box(-14.0F, -10.0F, 0.0F, 14.0F, 20.0F, 1.1F, right)
         .anim(wings(open, flap, speed))
         .done();
   }

   static Cosmetics.Builder ownWings(String id, String en, String de, int base, ArtCapes.Art art, boolean glow) {
      return back(id, en, de)
         .group("left", 1.5F, 1.0F, 2.3F, 0.0F, -0.33F, 0.0F)
         .box(0.0F, -10.0F, 0.0F, 14.0F, 20.0F, 1.1F, new Cosmetics.Mat(base, base, Cosmetics.Pattern.FLAT, glow, false, ArtWings.mirrored(art)))
         .group("right", -1.5F, 1.0F, 2.3F, 0.0F, 0.33F, 0.0F)
         .box(-14.0F, -10.0F, 0.0F, 14.0F, 20.0F, 1.1F, new Cosmetics.Mat(base, base, Cosmetics.Pattern.FLAT, glow, false, art))
         .anim(wings(0.33F, 0.14F, 0.085F));
   }

   static Cosmetics.Builder ownCape(String id, String en, String de, int inner, ArtCapes.Art art) {
      return back(id, en, de)
         .group("cape", 0.0F, 0.0F, 2.0F, 0.12F, 0.0F, 0.0F)
         .box(-5.0F, 0.0F, 0.0F, 10.0F, 16.0F, 1.0F, new Cosmetics.Mat(inner, ArtCapes.mix(inner, -16777216, 0.35), Cosmetics.Pattern.NOISE, false, false, art))
         .anim(cape());
   }

   static void replace(Cosmetics.Def def) {
      for (int i = 0; i < ALL.size(); i++) {
         if (ALL.get(i).id().equals(def.id())) {
            ALL.set(i, def);
         }
      }

      forget(def.id());
      BY_ID.put(def.id(), def);
   }

   static void forget(String id) {
      BY_ID.remove(id);
      LAYOUTS.remove(id);
      WORLD.remove(id);
      PREVIEW.remove(id);
      WALLS.remove(id);
      CapeFx.forget(id);
      Identifier tex = TEXTURES.remove(id);
      if (tex != null) {
         Minecraft.getInstance().getTextureManager().release(tex);
      }
   }

   private static String slotKey(Cosmetics.Def def) {
      return OwnWings.isRemote(def.id()) ? "vip_wings_own" : (OwnCape.isRemote(def.id()) ? "vip_cape_own" : def.id());
   }

   static void hiddenDef(Cosmetics.Def def) {
      BY_ID.put(def.id(), def);
   }

   static void auraDef(String id, String en, String de) {
      new Cosmetics.Builder(id, Cosmetics.Slot.AURA, Cosmetics.Anchor.BODY, en, de).done();
   }

   static Cosmetics.Animator cape() {
      return (p, age, walk) -> {
         ModConfig c = ModConfig.get();
         if (live && c.capePhysics) {
            float s = c.capePhysicsStrength;
            CosmeticMotion.Cape m = CosmeticMotion.cape(age);
            float side = c.capeSideSway ? m.sway() * s : 0.0F;
            ModelPart top = p.get("cape");
            top.xRot = Math.max(0.0F, 0.12F + (m.lift() - 0.12F) * s + (float)Math.sin(age * 0.07F) * 0.025F);
            top.zRot = side;
            float total = top.xRot;

            for (int i = 1; i < CAPE_PARTS.length; i++) {
               ModelPart part = p.get(CAPE_PARTS[i]);
               if (part != null) {
                  float wave = (float)Math.sin(m.phase() * 0.32F - i * 1.15F) * m.flutter() * (0.5F + i * 0.2F);
                  part.xRot = Math.max(-total, (m.bend() / 3.0F + wave) * s);
                  total += part.xRot;
                  part.zRot = side * 0.25F * i / 3.0F;
               }
            }
         } else {
            p.get("cape").xRot = 0.12F + Math.min(0.9F, walk * 1.1F) + (float)Math.sin(age * 0.07F) * 0.03F;
            p.get("cape").zRot = 0.0F;

            for (int ix = 1; ix < CAPE_PARTS.length; ix++) {
               ModelPart part = p.get(CAPE_PARTS[ix]);
               if (part != null) {
                  part.xRot = part.zRot = 0.0F;
               }
            }
         }
      };
   }

   public static Cosmetics.Def byId(String id) {
      if ("spotify_cover_cape".equals(id)) {
         return CoverCape.def();
      } else {
         return id != null && !id.isEmpty() ? BY_ID.get(id) : null;
      }
   }

   public static String shownId(Cosmetics.Slot slot) {
      return slot == Cosmetics.Slot.BACK && CoverCape.active() ? "spotify_cover_cape" : selectedId(slot);
   }

   static Cosmetics.Def coverCapeDef(String id, int inner, ArtCapes.Art art) {
      return back(id, "Cover Cape", "Cover-Cape")
         .group("cape", 0.0F, 0.0F, 2.0F, 0.12F, 0.0F, 0.0F)
         .box(-5.0F, 0.0F, 0.0F, 10.0F, 16.0F, 1.0F, new Cosmetics.Mat(inner, ArtCapes.mix(inner, -16777216, 0.35), Cosmetics.Pattern.NOISE, false, false, art))
         .anim(cape())
         .build();
   }

   static void retexture(Cosmetics.Def def) {
      LAYOUTS.remove(def.id());
      Identifier tex = TEXTURES.get(def.id());
      if (tex != null && !Sculpt.has(def)) {
         uploadTexture(def, tex);
      }
   }

   public static List<Cosmetics.Def> of(Cosmetics.Slot slot) {
      return ALL.stream().filter(d -> d.slot() == slot).toList();
   }

   public static String selectedId(Cosmetics.Slot slot) {
      return usable(savedId(slot));
   }

   private static String usable(String id) {
      return !MediaCosmetics.locked(id) ? id : (PremiumPets.isGold(id) ? PremiumPets.withoutGold(id) : "");
   }

   private static String savedId(Cosmetics.Slot slot) {
      ModConfig c = ModConfig.get();

      return switch (slot) {
         case HEAD -> c.cosmeticHead;
         case FACE -> c.cosmeticFace;
         case BACK -> c.cosmeticBack;
         case TAIL -> c.cosmeticTail;
         case PET -> c.cosmeticPet;
         case AURA -> c.cosmeticAura;
      };
   }

   public static Cosmetics.Def selected(Cosmetics.Slot slot) {
      if (drawing != null) {
         return remoteDef(drawing.slot(slot.name().toLowerCase(Locale.ROOT)), slot);
      } else {
         return ModConfig.get().cosmeticsOn && !hidden(slot) && !FpsSaver.off("cosmetics") ? byId(shownId(slot)) : null;
      }
   }

   private static Cosmetics.Def remoteDef(String id, Cosmetics.Slot slot) {
      if (FpsSaver.off("cosmetics") || !OnlineCosmetics.sharable(id)) {
         return null;
      } else if (slot == Cosmetics.Slot.BACK && "vip_cape_own".equals(id)) {
         return OwnCape.remote(drawing.vip().cape(), drawing.vip().capeFx());
      } else if (slot == Cosmetics.Slot.BACK && "vip_wings_own".equals(id)) {
         return OwnWings.remote(drawing.vip().wings());
      } else {
         Cosmetics.Def def = byId(id);
         return def != null && def.slot() == slot ? def : null;
      }
   }

   private static float clamp(Float v, float def, float min, float max) {
      return v != null && !v.isNaN() ? Math.max(min, Math.min(max, v)) : def;
   }

   public static String selectedPet2Id() {
      return usable(ModConfig.get().cosmeticPet2);
   }

   public static Cosmetics.Def selectedSecond() {
      if (drawing == null) {
         ModConfig c = ModConfig.get();
         if (c.cosmeticsOn && !hidden(Cosmetics.Slot.PET) && !FpsSaver.off("cosmetics")) {
            Cosmetics.Def second = byId(selectedPet2Id());
            return second != null && second.slot() == Cosmetics.Slot.PET && !second.id().equals(selectedId(Cosmetics.Slot.PET)) ? second : null;
         } else {
            return null;
         }
      } else {
         Cosmetics.Def second = remoteDef(drawing.slot("pet2"), Cosmetics.Slot.PET);
         return second != null && !second.id().equals(drawing.slot("pet")) ? second : null;
      }
   }

   public static void togglePet2(Cosmetics.Def def) {
      ModConfig c = ModConfig.get();
      if (!MediaCosmetics.locked(def)) {
         if (def == null) {
            c.cosmeticPet2 = "";
         } else {
            if (def.id().equals(c.cosmeticPet)) {
               return;
            }

            c.cosmeticPet2 = def.id().equals(c.cosmeticPet2) ? "" : def.id();
         }

         c.saveCosmeticsOnly();
      }
   }

   public static float size(Cosmetics.Def def) {
      if (drawing == null) {
         return Math.max(1.0F, Math.min(1.5F, ModConfig.get().cosmeticSizes.getOrDefault(def.id(), 1.0F)));
      } else {
         boolean baby = def.slot() == Cosmetics.Slot.PET && drawing.wingRight().get(def.id()) != null;
         return clamp(drawing.sizes().get(def.id()), 1.0F, baby ? 0.5F : 1.0F, 1.5F);
      }
   }

   public static void setSize(Cosmetics.Def def, float size) {
      ModConfig c = ModConfig.get();
      float v = Math.round(Math.max(1.0F, Math.min(1.5F, size)) * 10.0F) / 10.0F;
      if (Math.abs(v - 1.0F) < 0.01F) {
         c.cosmeticSizes.remove(def.id());
      } else {
         c.cosmeticSizes.put(def.id(), v);
      }

      c.saveCosmeticsOnly();
   }

   public static boolean hidden(Cosmetics.Slot slot) {
      return ModConfig.get().cosmeticHidden.contains(slot.name());
   }

   public static void setHidden(Cosmetics.Slot slot, boolean hide) {
      ModConfig c = ModConfig.get();
      c.cosmeticHidden.remove(slot.name());
      if (hide) {
         c.cosmeticHidden.add(slot.name());
      }

      c.saveCosmeticsOnly();
   }

   public static void clearAll() {
      ModConfig c = ModConfig.get();
      c.cosmeticHead = c.cosmeticFace = c.cosmeticBack = c.cosmeticTail = c.cosmeticPet = c.cosmeticPet2 = c.cosmeticAura = "";
      c.saveCosmeticsOnly();
   }

   public static void toggle(Cosmetics.Def def) {
      if (!MediaCosmetics.locked(def)) {
         ModConfig c = ModConfig.get();
         String id = def.id().equals(selectedId(def.slot())) ? "" : def.id();
         switch (def.slot()) {
            case HEAD:
               c.cosmeticHead = id;
               break;
            case FACE:
               c.cosmeticFace = id;
               break;
            case BACK:
               c.cosmeticBack = id;
               break;
            case TAIL:
               c.cosmeticTail = id;
               break;
            case PET:
               c.cosmeticPet = id;
               if (id.equals(c.cosmeticPet2)) {
                  c.cosmeticPet2 = "";
               }
               break;
            case AURA:
               c.cosmeticAura = id;
         }

         c.saveCosmeticsOnly();
      }
   }

   public static boolean paintable(Cosmetics.Def def) {
      return def.dyeable() || VipAuras.has(def.id()) || "lightarmor".equals(def.id());
   }

   public static Integer color(Cosmetics.Def def) {
      if (drawing != null) {
         Integer c = drawing.colors().get(def.id());
         return c == null ? null : c | 0xFF000000;
      } else {
         return ModConfig.get().cosmeticColors.get(def.id());
      }
   }

   public static boolean hasBelly(Cosmetics.Def def) {
      return BigPets.hasBelly(PremiumPets.withoutGold(def.id()));
   }

   public static Integer color2(Cosmetics.Def def) {
      if (!hasBelly(def)) {
         return null;
      } else if (drawing != null) {
         Integer c = drawing.colors().get(def.id() + "#2");
         return c == null ? null : c | 0xFF000000;
      } else {
         return ModConfig.get().cosmeticColors.get(def.id() + "#2");
      }
   }

   public static void setColor2(Cosmetics.Def def, Integer color) {
      ModConfig c = ModConfig.get();
      if (color == null) {
         c.cosmeticColors.remove(def.id() + "#2");
      } else {
         c.cosmeticColors.put(def.id() + "#2", color | 0xFF000000);
      }

      c.saveCosmeticsOnly();
      refreshTexture(def);
   }

   public static void setColor(Cosmetics.Def def, Integer color) {
      ModConfig c = ModConfig.get();
      if (color == null) {
         c.cosmeticColors.remove(def.id());
      } else {
         c.cosmeticColors.put(def.id(), color | 0xFF000000);
      }

      c.saveCosmeticsOnly();
      refreshTexture(def);
   }

   public static float height(Cosmetics.Def def) {
      if (def.slot() == Cosmetics.Slot.PET) {
         return 0.0F;
      } else {
         return drawing != null ? clamp(drawing.heights().get(slotKey(def)), 0.0F, -8.0F, 8.0F) : ModConfig.get().cosmeticHeights.getOrDefault(def.id(), 0.0F);
      }
   }

   public static void setHeight(Cosmetics.Def def, float height) {
      ModConfig c = ModConfig.get();
      float v = Math.round(Math.max(-8.0F, Math.min(8.0F, height)) * 4.0F) / 4.0F;
      if (v == 0.0F) {
         c.cosmeticHeights.remove(def.id());
      } else {
         c.cosmeticHeights.put(def.id(), v);
      }

      c.saveCosmeticsOnly();
   }

   public static float wingShift(Cosmetics.Def def, boolean right) {
      if (drawing != null) {
         return clamp((right ? drawing.wingRight() : drawing.wingLeft()).get(slotKey(def)), 0.0F, -8.0F, 8.0F);
      } else {
         ModConfig c = ModConfig.get();
         return (right ? c.wingRight : c.wingLeft).getOrDefault(def.id(), 0.0F);
      }
   }

   public static void setWingShift(Cosmetics.Def def, boolean right, float shift) {
      ModConfig c = ModConfig.get();
      float v = Math.round(Math.max(-8.0F, Math.min(8.0F, shift)) * 4.0F) / 4.0F;
      putShift(right ? c.wingRight : c.wingLeft, def.id(), v);
      if (wingSync(def)) {
         putShift(right ? c.wingLeft : c.wingRight, def.id(), -v);
      }

      c.saveCosmeticsOnly();
   }

   private static void putShift(Map<String, Float> map, String id, float v) {
      if (v == 0.0F) {
         map.remove(id);
      } else {
         map.put(id, v);
      }
   }

   public static boolean wingSync(Cosmetics.Def def) {
      return ModConfig.get().wingSync.contains(def.id());
   }

   public static void setWingSync(Cosmetics.Def def, boolean on) {
      ModConfig c = ModConfig.get();
      c.wingSync.remove(def.id());
      if (on) {
         c.wingSync.add(def.id());
         putShift(c.wingRight, def.id(), -wingShift(def, false));
      }

      c.saveCosmeticsOnly();
   }

   public static void resetWings(Cosmetics.Def def) {
      ModConfig c = ModConfig.get();
      c.wingLeft.remove(def.id());
      c.wingRight.remove(def.id());
      c.saveCosmeticsOnly();
   }

   private static long bakeWindow;
   private static long bakeSpent;

   /**
    * A card preview's model, or null when this frame already spent its baking time (about 4 ms per frame):
    * the card fills in a frame later instead of one frame stalling for every new card (first open of a
    * Wardrobe tab baked a dozen models in one frame, 110-160 ms).
    */
   public static Cosmetics.Baked bakedPreviewSoon(Cosmetics.Def def) {
      Cosmetics.Baked have = PREVIEW.get(def.id());
      if (have != null || drawing != null) {
         return have != null ? have : baked(def, true);
      }

      long now = System.nanoTime();
      // the budget restarts each rendered frame (FrameProbe counts them): ~4 ms of new bakes per frame
      if (com.astra.FrameProbe.frameNo != bakeWindow) {
         bakeWindow = com.astra.FrameProbe.frameNo;
         bakeSpent = 0L;
      }

      if (bakeSpent > 4_000_000L) {
         return null;
      }

      Cosmetics.Baked b = baked(def, true);
      bakeSpent += System.nanoTime() - now;
      return b;
   }

   public static Cosmetics.Baked baked(Cosmetics.Def def, boolean preview) {
      if (drawing != null && !preview) {
         String key = drawing.id() + "|" + def.id() + "|" + colorKey(def);
         Cosmetics.Baked b = REMOTE.get(key);
         if (b == null) {
            if (REMOTE.size() >= 400) {
               remoteFull = true;
            }

            b = bake(def, false);
            REMOTE.put(key, b);
         }

         return b;
      } else {
         Map<String, Cosmetics.Baked> cache = preview ? PREVIEW : WORLD;
         Cosmetics.Baked b = cache.get(def.id());
         if (b == null) {
            b = bake(def, preview);
            cache.put(def.id(), b);
         }

         return b;
      }
   }

   private static String colorKey(Cosmetics.Def def) {
      Integer c = color(def);
      Integer c2 = color2(def);
      return (c == null ? "o" : Integer.toHexString(c & 16777215)) + (c2 == null ? "" : "_" + Integer.toHexString(c2 & 16777215));
   }

   public static boolean remoteFull() {
      return remoteFull;
   }

   public static void clearRemote() {
      remoteFull = false;
      REMOTE.clear();

      for (Identifier tex : REMOTE_TEX.values()) {
         Minecraft.getInstance().getTextureManager().release(tex);
      }

      REMOTE_TEX.clear();
      OwnCape.clearRemote();
      OwnWings.clearRemote();
      PocketPlayer.clearRemote();
   }

   public static String remoteCountForTest() {
      return REMOTE.size() + " Modelle, " + REMOTE_TEX.size() + " Texturen";
   }

   private static boolean segmentedCape(Cosmetics.Group g) {
      if (g.name().equals("cape") && g.boxes().size() == 1) {
         Cosmetics.Box b = g.boxes().get(0);
         return b.h() >= 8.0F && b.h() % CAPE_PARTS.length == 0.0F && b.mat().pattern() != Cosmetics.Pattern.FLAT;
      } else {
         return false;
      }
   }

   public static void animateLive(Cosmetics.Def def, Cosmetics.Baked b, float age, float walk) {
      live = true;

      try {
         animate(def, b, age, walk);
      } finally {
         live = false;
      }
   }

   public static void animate(Cosmetics.Def def, Cosmetics.Baked b, float age, float walk) {
      ModelPart petPart = def.slot() == Cosmetics.Slot.PET ? b.parts.get("pet") : null;
      ModelPart petGlow = def.slot() == Cosmetics.Slot.PET ? b.glowParts.get("pet") : null;

      for (ModelPart part : new ModelPart[]{petPart, petGlow}) {
         if (part != null) {
            part.xScale = part.yScale = part.zScale = 1.0F;
         }
      }

      if (def.slot() == Cosmetics.Slot.PET) {
         PetExtras.poseHead(def, b, true);
      }

      flapAmp = 0.0F;
      if (def.anim() != null) {
         def.anim().pose(b.parts, age, walk);
         b.flapPhase = flapPhase;
         b.flapAmp = flapAmp;
         if (b.glow != null) {
            def.anim().pose(b.glowParts, age, walk);
         }
      }

      if (def.slot() == Cosmetics.Slot.PET) {
         PetExtras.poseHead(def, b, false);
         PetExtras.orbit(def, b, age);
      }

      float size = def.slot() == Cosmetics.Slot.PET ? size(def) * PetExtras.scale(def) : 1.0F;
      if (size != 1.0F) {
         for (ModelPart partx : new ModelPart[]{petPart, petGlow}) {
            if (partx != null) {
               partx.xScale *= size;
               partx.yScale *= size;
               partx.zScale *= size;
            }
         }
      }

      if (def.wings()) {
         float left = def.group("left").px() - wingShift(def, false);
         float right = def.group("right").px() - wingShift(def, true);

         for (Map<String, ModelPart> parts : b.glow != null ? List.of(b.parts, b.glowParts) : List.of(b.parts)) {
            ModelPart l = parts.get("left");
            ModelPart r = parts.get("right");
            if (l != null) {
               l.x = left;
            }

            if (r != null) {
               r.x = right;
            }
         }
      }
   }

   private static Cosmetics.Layout layout(Cosmetics.Def def) {
      return LAYOUTS.computeIfAbsent(def.id(), k -> {
         int x = 0;
         int y = 0;
         int rowH = 0;
         int maxX = 0;
         Map<Cosmetics.Box, int[]> uv = new IdentityHashMap<>();

         for (Cosmetics.Group g : def.groups()) {
            for (Cosmetics.Box b : g.boxes()) {
               int bw = 2 * (ceil(b.d()) + ceil(b.w()));
               int bh = ceil(b.d()) + ceil(b.h());
               if (x + bw > 128 && x > 0) {
                  x = 0;
                  y += rowH;
                  rowH = 0;
               }

               uv.put(b, new int[]{x, y});
               x += bw;
               maxX = Math.max(maxX, x);
               rowH = Math.max(rowH, bh);
            }
         }

         return new Cosmetics.Layout(uv, Math.max(2, maxX), Math.max(2, y + rowH));
      });
   }

   private static Cosmetics.Baked bake(Cosmetics.Def def, boolean preview) {
      Cosmetics.Layout l = layout(def);
      MeshDefinition meshN = new MeshDefinition();
      MeshDefinition meshG = new MeshDefinition();
      PartDefinition rootN = meshN.getRoot();
      PartDefinition rootG = meshG.getRoot();
      Map<String, PartDefinition> defsN = new HashMap<>();
      Map<String, PartDefinition> defsG = new HashMap<>();
      boolean anyGlow = false;

      for (Cosmetics.Group g : def.groups()) {
         if (segmentedCape(g)) {
            Cosmetics.Box b = g.boxes().get(0);
            int[] t = l.uv().get(b);
            int hs = Math.round(b.h() / CAPE_PARTS.length);
            boolean glow = b.mat().glow();
            anyGlow |= glow;
            PartDefinition pn = rootN;
            PartDefinition pg = rootG;

            for (int k = 0; k < CAPE_PARTS.length; k++) {
               CubeListBuilder n = CubeListBuilder.create();
               CubeListBuilder gl = CubeListBuilder.create();
               (glow ? gl : n).texOffs(t[0], t[1] + k * hs).addBox(b.x(), k == 0 ? b.y() : 0.0F, b.z(), b.w(), hs, b.d());
               PartPose pose = k == 0
                  ? PartPose.offsetAndRotation(g.px(), g.py(), g.pz(), g.rx(), g.ry(), g.rz())
                  : PartPose.offset(0.0F, k == 1 ? b.y() + hs : hs, 0.0F);
               pn = pn.addOrReplaceChild(CAPE_PARTS[k], n, pose);
               pg = pg.addOrReplaceChild(CAPE_PARTS[k], gl, pose);
            }
         } else {
            CubeListBuilder n = CubeListBuilder.create();
            CubeListBuilder gl = CubeListBuilder.create();

            for (Cosmetics.Box b : g.boxes()) {
               int[] t = l.uv().get(b);
               CubeListBuilder target = b.mat().glow() ? gl : n;
               anyGlow |= b.mat().glow();
               target.texOffs(t[0], t[1]).addBox(b.x(), b.y(), b.z(), b.w(), b.h(), b.d());
            }

            PartPose pose = PartPose.offsetAndRotation(g.px(), g.py(), g.pz(), g.rx(), g.ry(), g.rz());
            PartDefinition parentN = g.parent() != null ? defsN.getOrDefault(g.parent(), rootN) : rootN;
            PartDefinition parentG = g.parent() != null ? defsG.getOrDefault(g.parent(), rootG) : rootG;
            defsN.put(g.name(), parentN.addOrReplaceChild(g.name(), n, pose));
            defsG.put(g.name(), parentG.addOrReplaceChild(g.name(), gl, pose));
         }
      }

      ModelPart normal = LayerDefinition.create(meshN, l.texW(), l.texH()).bakeRoot();
      ModelPart glowPart = anyGlow ? LayerDefinition.create(meshG, l.texW(), l.texH()).bakeRoot() : null;
      Identifier tex;
      if (drawing != null && !preview) {
         String texKey = def.id() + "_" + colorKey(def);
         tex = REMOTE_TEX.get(texKey);
         if (tex == null) {
            tex = Identifier.fromNamespaceAndPath("astrax", "cosmetic/r/" + texKey);
            REMOTE_TEX.put(texKey, tex);
            if (!Sculpt.has(def)) {
               uploadTexture(def, tex);
            }
         }
      } else {
         tex = TEXTURES.get(def.id());
         if (tex == null) {
            tex = Identifier.fromNamespaceAndPath("astrax", "cosmetic/" + def.id());
            TEXTURES.put(def.id(), tex);
            if (!Sculpt.has(def)) {
               uploadTexture(def, tex);
            }
         }
      }

      Cosmetics.Baked baked = new Cosmetics.Baked(normal, glowPart, tex);

      for (Cosmetics.Group gx : def.groups()) {
         if (segmentedCape(gx)) {
            ModelPart pn = normal;
            ModelPart pg = glowPart;

            for (String name : CAPE_PARTS) {
               pn = pn.getChild(name);
               baked.parts.put(name, pn);
               if (pg != null) {
                  pg = pg.getChild(name);
                  baked.glowParts.put(name, pg);
               }
            }
         } else {
            ModelPart parentN = gx.parent() != null ? baked.parts.getOrDefault(gx.parent(), normal) : normal;
            baked.parts.put(gx.name(), parentN.getChild(gx.name()));
            if (glowPart != null) {
               ModelPart parentG = gx.parent() != null ? baked.glowParts.getOrDefault(gx.parent(), glowPart) : glowPart;
               baked.glowParts.put(gx.name(), parentG.getChild(gx.name()));
            }
         }
      }

      return baked;
   }

   private static void uploadTexture(Cosmetics.Def def, Identifier tex) {
      Cosmetics.Layout l = layout(def);
      if (PetSkin.is(def)) {
         int w = l.texW() * 8;
         int h = l.texH() * 8;
         int[] px = PetSkin.paint(def, l.uv(), l.texW(), l.texH(), color(def), color2(def));
         NativeImage img = new NativeImage(w, h, true);

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               if (px[y * w + x] != 0) {
                  img.setPixel(x, y, px[y * w + x]);
               }
            }
         }

         WALLS.put(def.id(), List.of());
         Minecraft.getInstance().getTextureManager().register(tex, Compat.previewTexture("cosmetic " + def.id(), img));
      } else {
         boolean art = def.groups().stream().anyMatch(gx -> gx.boxes().stream().anyMatch(bx -> bx.mat().art() != null));
         int s = art ? 24 : 4;
         Integer dyeTo = color(def);
         if (art && Minecraft.getInstance().isSameThread()) {
            // Art pictures are painted 24x finer: up to ~200 ms per cosmetic, which stalled a whole frame each time
            // a Wardrobe card first showed one. Painted in the background; see-through until it is done.
            NativeImage none = new NativeImage(1, 1, true);
            Minecraft.getInstance().getTextureManager().register(tex, Compat.previewTexture("cosmetic " + def.id(), none));
            WALLS.put(def.id(), List.of());
            net.minecraft.util.Util.backgroundExecutor().execute(() -> {
               try {
                  NativeImage img = new NativeImage(l.texW() * s, l.texH() * s, true);
                  List<Cosmetics.Walls> walls = new ArrayList<>();
                  for (Cosmetics.Group g : def.groups()) {
                     for (Cosmetics.Box b : g.boxes()) {
                        float[] v = paint(img, l.uv().get(b), b, def.id().hashCode(), s, dyeTo);
                        if (v != null && v.length > 0) {
                           walls.add(new Cosmetics.Walls(g.name(), b.mat().glow(), v));
                        }
                     }
                  }
                  Minecraft.getInstance().execute(() -> {
                     WALLS.put(def.id(), walls);
                     Minecraft.getInstance().getTextureManager().register(tex, Compat.previewTexture("cosmetic " + def.id(), img));
                  });
               } catch (RuntimeException e) {
                  com.astra.AstraClient.LOGGER.warn("Cosmetic picture {} failed: {}", def.id(), e.toString());
               }
            });
            return;
         }

         NativeImage img = new NativeImage(l.texW() * s, l.texH() * s, true);
         List<Cosmetics.Walls> walls = new ArrayList<>();

         for (Cosmetics.Group g : def.groups()) {
            for (Cosmetics.Box b : g.boxes()) {
               float[] v = paint(img, l.uv().get(b), b, def.id().hashCode(), s, dyeTo);
               if (v != null && v.length > 0) {
                  walls.add(new Cosmetics.Walls(g.name(), b.mat().glow(), v));
               }
            }
         }

         WALLS.put(def.id(), walls);
         Minecraft.getInstance().getTextureManager().register(tex, Compat.previewTexture("cosmetic " + def.id(), img));
      }
   }

   public static void drawWalls(Cosmetics.Def def, Cosmetics.Baked b, PoseStack m, int light, Cosmetics.WallSink sink) {
      List<Cosmetics.Walls> list = WALLS.get(def.id());
      if (list != null) {
         for (Cosmetics.Walls w : list) {
            ModelPart part = b.parts.get(w.group());
            if (part != null) {
               int l = w.glow() ? 15728880 : light;
               m.pushPose();
               b.normal.translateAndRotate(m);
               part.translateAndRotate(m);
               sink.draw(
                  m,
                  (pose, vc) -> {
                     float[] v = w.v();

                     for (int i = 0; i < v.length; i += 8) {
                        vc.addVertex(pose, v[i] / 16.0F, v[i + 1] / 16.0F, v[i + 2] / 16.0F)
                           .setColor(-4144960)
                           .setUv(v[i + 3], v[i + 4])
                           .setOverlay(OverlayTexture.NO_OVERLAY)
                           .setLight(l)
                           .setNormal(pose, v[i + 5], v[i + 6], v[i + 7]);
                     }
                  }
               );
               m.popPose();
            }
         }
      }
   }

   private static float[] walls(Cosmetics.Box b, int[] px, int cw, int ch, int ox, int oy, int s, int texW, int texH, boolean top) {
      int k = Math.max(1, s / 8);
      int gw = cw / k;
      int gh = ch / k;
      if (gw >= 2 && gh >= 2) {
         boolean[] solid = new boolean[gw * gh];

         for (int gy = 0; gy < gh; gy++) {
            for (int gx = 0; gx < gw; gx++) {
               solid[gy * gw + gx] = px[(gy * k + k / 2) * cw + gx * k + k / 2] >>> 24 >= 128;
            }
         }

         float cell = (float)k / s;
         float t0 = top ? b.y() : b.z();
         float t1 = top ? b.y() + b.h() : b.z() + b.d();
         List<Float> out = new ArrayList<>();

         for (int pass = 0; pass < 2; pass++) {
            boolean rows = pass == 1;
            int lines = rows ? gh + 1 : gw + 1;
            int len = rows ? gw : gh;

            for (int line = 0; line < lines; line++) {
               int runStart = -1;
               int runDir = 0;

               for (int i = 0; i <= len; i++) {
                  int dir = 0;
                  if (i < len) {
                     boolean before = line > 0 && (rows ? solid[(line - 1) * gw + i] : solid[i * gw + line - 1]);
                     boolean after = line < (rows ? gh : gw) && (rows ? solid[line * gw + i] : solid[i * gw + line]);
                     dir = before == after ? 0 : (before ? 1 : -1);
                  }

                  if (runStart >= 0 && (dir != runDir || i - runStart >= 4)) {
                     int mid = (runStart + i - 1) / 2;
                     int sx = rows ? mid : (runDir > 0 ? line - 1 : line);
                     int sy = rows ? (runDir > 0 ? line - 1 : line) : mid;

                     for (int in = 0; in < 2; in++) {
                        int nx = rows ? sx : sx - runDir;
                        int ny = rows ? sy - runDir : sy;
                        if (nx < 0 || ny < 0 || nx >= gw || ny >= gh || !solid[ny * gw + nx]) {
                           break;
                        }

                        sx = nx;
                        sy = ny;
                     }

                     float u = (ox + sx * k + k / 2 + 0.5F) / texW;
                     float v = (oy + sy * k + k / 2 + 0.5F) / texH;
                     float a0 = rows ? runStart * cell : line * cell;
                     float a1 = rows ? i * cell : line * cell;
                     float c0 = rows ? line * cell : runStart * cell;
                     float c1 = rows ? line * cell : i * cell;
                     float[] n = top
                        ? (rows ? new float[]{0.0F, 0.0F, runDir} : new float[]{runDir, 0.0F, 0.0F})
                        : (rows ? new float[]{0.0F, runDir, 0.0F} : new float[]{-runDir, 0.0F, 0.0F});
                     float[][] corners = new float[][]{{a0, c0, t0}, {a1, c1, t0}, {a1, c1, t1}, {a0, c0, t1}};

                     for (float[] p : corners) {
                        float x = top ? b.x() + p[0] : b.x() + b.w() - p[0];
                        float y = top ? p[2] : b.y() + p[1];
                        float z = top ? b.z() + p[1] : p[2];
                        out.add(x);
                        out.add(y);
                        out.add(z);
                        out.add(u);
                        out.add(v);
                        out.add(n[0]);
                        out.add(n[1]);
                        out.add(n[2]);
                     }

                     runStart = -1;
                  }

                  if (dir != 0 && runStart < 0) {
                     runStart = i;
                     runDir = dir;
                  }
               }
            }
         }

         float[] arr = new float[out.size()];

         for (int i = 0; i < arr.length; i++) {
            arr[i] = out.get(i);
         }

         return arr;
      } else {
         return null;
      }
   }

   private static void refreshTexture(Cosmetics.Def def) {
      Identifier tex = TEXTURES.get(def.id());
      if (tex != null && !Sculpt.has(def)) {
         uploadTexture(def, tex);
      }
   }

   static void rebake(String id) {
      WORLD.remove(id);
      PREVIEW.remove(id);
      TEXTURES.remove(id);
      REMOTE.keySet().removeIf(k -> k.contains("|" + id + "|"));
      REMOTE_TEX.keySet().removeIf(k -> k.startsWith(id + "_"));
   }

   public static void tickModels(Minecraft mc) {
      Sculpt.tick();
   }

   public static void boxesForTest(boolean on) {
      Sculpt.boxesForTest = on;
      clearRemote();
   }

   public static String sculptForTest() {
      return Sculpt.stateForTest();
   }

   public static String perFrameForTest(int maxLevel) {
      Sculpt.maxLevelForTest = maxLevel;
      return Sculpt.perFrameForTest();
   }

   public static void render(Cosmetics.Def def, Cosmetics.Baked b, PoseStack m, int light, boolean preview, Cosmetics.Painter out) {
      if (Sculpt.has(def)) {
         Sculpt.draw(def, b, m, light, preview, out::mesh);
      } else {
         out.part(b.normal, m, b.texture, false);
         if (b.glow != null) {
            out.part(b.glow, m, b.texture, true);
         }

         drawWalls(def, b, m, light, (p, geo) -> out.mesh(p, b.texture, geo));
      }
   }

   static void unregister(String id) {
      Cosmetics.Def def = BY_ID.remove(id);
      if (def != null) {
         ALL.remove(def);
         ModConfig c = ModConfig.get();
         if (id.equals(selectedId(def.slot()))) {
            toggle(def);
         }

         c.cosmeticColors.remove(id);
         c.cosmeticColors.remove(id + "#2");
         c.cosmeticHeights.remove(id);
         LAYOUTS.remove(id);
         WORLD.remove(id);
         PREVIEW.remove(id);
         Identifier tex = TEXTURES.remove(id);
         if (tex != null) {
            Minecraft.getInstance().getTextureManager().release(tex);
         }
      }
   }

   private static int ceil(float f) {
      return (int)Math.ceil(f - 1.0E-4F);
   }

   private static float[] paint(NativeImage img, int[] at, Cosmetics.Box b, int seed, int s, Integer dyeTo) {
      float w = b.w();
      float h = b.h();
      float d = b.d();
      int rw = 2 * (ceil(d) + ceil(w));
      int rh = ceil(d) + ceil(h);
      Cosmetics.Mat mat = b.mat();
      boolean recolor = dyeTo != null && mat.dye();
      if (mat.pattern() == Cosmetics.Pattern.FLAT_TOP) {
         if (mat.art() == null) {
            return null;
         } else {
            int cw = Math.round(w * s);
            int ch = Math.round(d * s);
            ArtCapes.Canvas canvas = new ArtCapes.Canvas(cw, ch);
            mat.art().paint(canvas);
            int tx = Math.round((at[0] + d) * s);
            int bx = Math.round((at[0] + d + w) * s);
            int ty = at[1] * s;

            for (int y = 0; y < ch; y++) {
               for (int x = 0; x < cw; x++) {
                  int p = canvas.px[y * cw + x];
                  if (p != 0) {
                     p |= -16777216;
                     if (recolor) {
                        p = dyePixel(p, mat.base(), dyeTo);
                     }

                     safeSet(img, tx + x, ty + y, p);
                     safeSet(img, bx + x, ty + (ch - 1 - y), p);
                  }
               }
            }

            return walls(b, canvas.px, cw, ch, tx, ty, s, img.getWidth(), img.getHeight(), true);
         }
      } else {
         if (mat.pattern() != Cosmetics.Pattern.FLAT) {
            float px1 = 1.0F / s;

            for (int sy = 0; sy < rh * s; sy++) {
               for (int sx = 0; sx < rw * s; sx++) {
                  float ux = (sx + 0.5F) / s;
                  float uy = (sy + 0.5F) / s;
                  int face;
                  float fx;
                  float fy;
                  float fw;
                  float fh;
                  if (uy < d) {
                     if (ux >= d && ux < d + w) {
                        face = 0;
                        fx = ux - d;
                     } else {
                        if (!(ux >= d + w) || !(ux < d + 2.0F * w)) {
                           continue;
                        }

                        face = 1;
                        fx = ux - d - w;
                     }

                     fw = w;
                     fy = uy;
                     fh = d;
                  } else {
                     if (!(uy < d + h)) {
                        continue;
                     }

                     fy = uy - d;
                     fh = h;
                     if (ux < d) {
                        face = 2;
                        fx = ux;
                        fw = d;
                     } else if (ux < d + w) {
                        face = 3;
                        fx = ux - d;
                        fw = w;
                     } else if (ux < 2.0F * d + w) {
                        face = 2;
                        fx = ux - d - w;
                        fw = d;
                     } else {
                        if (!(ux < 2.0F * d + 2.0F * w)) {
                           continue;
                        }

                        face = 4;
                        fx = ux - 2.0F * d - w;
                        fw = w;
                     }
                  }

                  int c = color(mat, sx * 2 / s, sy * 2 / s, rw * 2, rh * 2, seed);
                  c = shade(c, face == 0 ? 1.05F : (face == 1 ? 0.86F : (face == 2 ? 0.95F : 1.0F)));
                  float e = Math.min(Math.min(fx, fw - fx), Math.min(fy, fh - fy));
                  if (fw >= 0.75F && fh >= 0.75F) {
                     if (e < px1) {
                        c = shade(c, 0.78F);
                     } else if (e < 2.0F * px1) {
                        c = shade(c, !(fx < 2.0F * px1) && !(fy < 2.0F * px1) ? 0.9F : 1.1F);
                     }
                  }

                  if (recolor) {
                     c = dyePixel(c, mat.base(), dyeTo);
                  }

                  safeSet(img, at[0] * s + sx, at[1] * s + sy, c);
               }
            }
         }

         int fxx = Math.round((at[0] + 2.0F * d + w) * s);
         int fyx = Math.round((at[1] + d) * s);
         if (mat.art() != null) {
            int cw = Math.round(w * s);
            int ch = Math.round(h * s);
            int nx = Math.round((at[0] + d) * s);
            ArtCapes.Canvas canvas = mat.pattern() == Cosmetics.Pattern.FLAT ? new ArtCapes.Canvas(cw, ch) : ArtCapes.Canvas.design(cw, ch);
            mat.art().paint(canvas);

            for (int y = 0; y < ch; y++) {
               for (int xx = 0; xx < cw; xx++) {
                  int p = canvas.px[y * cw + xx];
                  if (p != 0) {
                     p |= -16777216;
                     if (recolor) {
                        p = dyePixel(p, mat.base(), dyeTo);
                     }

                     safeSet(img, fxx + xx, fyx + y, p);
                     if (mat.pattern() == Cosmetics.Pattern.FLAT) {
                        safeSet(img, nx + (cw - 1 - xx), fyx + y, p);
                     }
                  }
               }
            }

            if (mat.pattern() == Cosmetics.Pattern.FLAT) {
               return walls(b, canvas.px, cw, ch, fxx, fyx, s, img.getWidth(), img.getHeight(), false);
            }
         } else if (mat.pattern() == Cosmetics.Pattern.LOGO) {
            drawDigits(img, fxx + Math.round((w - 7.0F) / 2.0F * s), fyx + 3 * s, -1, s);
         }

         return null;
      }
   }

   static int dyePixel(int argb, int base, int target) {
      float[] p = Color.RGBtoHSB(argb >> 16 & 0xFF, argb >> 8 & 0xFF, argb & 0xFF, null);
      float[] b0 = Color.RGBtoHSB(base >> 16 & 0xFF, base >> 8 & 0xFF, base & 0xFF, null);
      float[] t = Color.RGBtoHSB(target >> 16 & 0xFF, target >> 8 & 0xFF, target & 0xFF, null);
      boolean grayBase = b0[1] < 0.15F;
      float hue = !grayBase && !(p[1] < 0.08F) ? ((t[0] + (p[0] - b0[0])) % 1.0F + 1.0F) % 1.0F : t[0];
      float sat = grayBase ? t[1] * Math.min(1.0F, 0.55F + p[1]) : Math.min(1.0F, p[1] * t[1] / Math.max(0.05F, b0[1]));
      float val = Math.min(1.0F, p[2] * Math.max(0.12F, t[2]) / Math.max(0.12F, b0[2]));
      return argb & 0xFF000000 | Color.HSBtoRGB(hue, sat, val) & 16777215;
   }

   private static void drawDigits(NativeImage img, int x, int y, int color, int s) {
      for (int r = 0; r < 5; r++) {
         for (int c = 0; c < 3; c++) {
            for (int sy = 0; sy < s; sy++) {
               for (int sx = 0; sx < s; sx++) {
                  if (DIGIT0[r].charAt(c) == '1') {
                     safeSet(img, x + c * s + sx, y + r * s + sy, color);
                  }

                  if (DIGIT2[r].charAt(c) == '1') {
                     safeSet(img, x + (4 + c) * s + sx, y + r * s + sy, color);
                  }
               }
            }
         }
      }
   }

   private static void safeSet(NativeImage img, int x, int y, int color) {
      if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
         img.setPixel(x, y, color);
      }
   }

   static int color(Cosmetics.Mat mat, int x, int y, int w, int h, int seed) {
      float n = noise(x, y, seed);
      int base = mat.base();
      int second = mat.second();

      return switch (mat.pattern()) {
         case NOISE -> shade(base, 0.92F + n * 0.16F);
         case WEAVE -> shade((x / 2 + y / 2) % 2 == 0 ? base : second, 0.94F + n * 0.12F);
         case STRIPES -> shade(y % 3 == 0 ? second : base, 0.95F + n * 0.1F);
         case DIAGONAL -> {
            int band = Math.floorMod((x + y) / 2, 3);
            yield shade(band == 0 ? base : (band == 1 ? second : -7857), 0.95F + n * 0.1F);
         }
         case ZIGZAG -> {
            int zig = Math.abs(x % 4 - 2);
            yield (y + zig) % 3 == 0 ? -10929 : ((y + zig) % 3 == 1 ? base : second);
         }
         case STARS -> n > 0.93F ? second : shade(base, 0.9F + n * 0.15F);
         case FEATHER -> shade(x % 3 == 0 ? second : base, 0.96F + n * 0.06F);
         case VEINS -> (x + y * 2) % 7 != 0 && x % 6 != 0 ? shade(base, 0.9F + n * 0.15F) : second;
         case GRADIENT -> shade(lerp(base, second, h <= 1 ? 0.0F : (float)y / (h - 1)), 0.95F + n * 0.08F);
         case SHINE -> y != 0 && (x + y) % 9 != 0 ? shade(base, 0.9F + n * 0.14F) : lerp(base, second, 0.6F);
         case STITCH -> (x + y) % 4 == 0 && y % 2 == 0 ? shade(second, 1.2F) : shade(base, 0.93F + n * 0.12F);
         case LOGO -> {
            int c = lerp(base, second, h <= 1 ? 0.0F : (float)y / (h - 1));
            yield x != 0 && y != 0 && x != w - 1 && y != h - 1 ? shade(c, 0.95F + n * 0.08F) : shade(c, 0.7F);
         }
         case GALAXY -> {
            if (n > 0.95F) {
               yield -1;
            } else if (n > 0.9F) {
               yield -5005861;
            } else {
               float cloud = noise(x / 3, y / 3, seed + 7);
               yield lerp(base, second, cloud * 0.8F);
            }
         }
         case FLAMES -> {
            float t = h <= 1 ? 0.0F : (float)y / (h - 1);
            float edge = 0.45F + 0.18F * (float)Math.sin(x * 1.3F + seed) + 0.1F * noise(x, 0, seed);
            int c = t > edge ? lerp(-43230, second, (t - edge) / Math.max(0.05F, 1.0F - edge)) : lerp(base, -2604267, t / edge);
            yield shade(c, 0.95F + n * 0.1F);
         }
         case WAVES -> {
            float t = h <= 1 ? 0.0F : (float)y / (h - 1);
            int wave = (int)Math.round(Math.sin(x * 0.9F) * 1.2F);
            yield Math.floorMod(y + wave, 4) == 0 ? lerp(base, -1, 0.55F) : shade(lerp(base, second, t), 0.95F + n * 0.08F);
         }
         case BANDS -> shade(y / 4 % 2 == 0 ? base : second, 0.94F + n * 0.1F);
         case FLAT, FLAT_TOP -> base;
      };
   }

   private static float noise(int x, int y, int seed) {
      int h = x * 73856093 ^ y * 19349663 ^ seed * 83492791;
      h ^= h >>> 13;
      h *= 1540483477;
      h ^= h >>> 15;
      return (h & 65535) / 65535.0F;
   }

   private static int shade(int argb, float k) {
      int r = Math.min(255, Math.round((argb >> 16 & 0xFF) * k));
      int g = Math.min(255, Math.round((argb >> 8 & 0xFF) * k));
      int b = Math.min(255, Math.round((argb & 0xFF) * k));
      return argb & 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static int lerp(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int r = Math.round((a >> 16 & 0xFF) * (1.0F - t) + (b >> 16 & 0xFF) * t);
      int g = Math.round((a >> 8 & 0xFF) * (1.0F - t) + (b >> 8 & 0xFF) * t);
      int bl = Math.round((a & 0xFF) * (1.0F - t) + (b & 0xFF) * t);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   static Cosmetics.Builder hat(String id, String en, String de) {
      return new Cosmetics.Builder(id, Cosmetics.Slot.HEAD, Cosmetics.Anchor.HEAD, en, de);
   }

   static Cosmetics.Builder face(String id, String en, String de) {
      return new Cosmetics.Builder(id, Cosmetics.Slot.FACE, Cosmetics.Anchor.HEAD, en, de);
   }

   static Cosmetics.Builder back(String id, String en, String de) {
      return new Cosmetics.Builder(id, Cosmetics.Slot.BACK, Cosmetics.Anchor.BODY, en, de);
   }

   static Cosmetics.Builder tail(String id, String en, String de) {
      return new Cosmetics.Builder(id, Cosmetics.Slot.TAIL, Cosmetics.Anchor.BODY, en, de);
   }

   static Cosmetics.Builder pet(String id, String en, String de) {
      return new Cosmetics.Builder(id, Cosmetics.Slot.PET, Cosmetics.Anchor.BODY, en, de);
   }

   static Cosmetics.Builder walker(String id, String en, String de) {
      return new Cosmetics.Builder(id, Cosmetics.Slot.PET, Cosmetics.Anchor.GROUND, en, de);
   }

   private Cosmetics() {
   }

   static {
      hat("straw_hat", "Straw Hat", "Strohhut")
         .box(-9.0F, -6.5F, -9.0F, 18.0F, 0.75F, 18.0F, STRAW_BRIM)
         .box(-4.75F, -10.0F, -4.75F, 9.5F, 3.5F, 9.5F, STRAW_LIGHT)
         .box(-4.0F, -10.4F, -4.0F, 8.0F, 0.4F, 8.0F, STRAW_LIGHT)
         .box(-5.0F, -7.4F, -5.0F, 10.0F, 0.9F, 10.0F, HAT_BAND_DARK)
         .fray(9.0F, -6.5F, -5.75F, STRAW_STRAND, 7)
         .done();
      BlockWear.sombrero(hat("sombrero", "Sombrero", "Sombrero"));
      BlockWear.topHat(hat("top_hat", "Top Hat", "Zylinder"));
      BlockWear.cowboy(hat("cowboy_hat", "Cowboy Hat", "Cowboyhut"));
      BlockWear.cap(hat("cap", "Baseball Cap", "Basecap"));
      BlockWear.crown(hat("crown", "Crown", "Krone"));
      BlockWear.halo(new Cosmetics.Builder("halo", Cosmetics.Slot.HEAD, Cosmetics.Anchor.BODY, "Halo", "Heiligenschein"));
      BlockWear.partyHat(hat("party_hat", "Party Hat", "Partyhut"));
      BlockWear.wizardHat(hat("wizard_hat", "Wizard Hat", "Zauberhut"));
      BlockWear.santaHat(hat("santa_hat", "Santa Hat", "Weihnachtsmütze"));
      BlockWear.chefHat(hat("chef_hat", "Chef Hat", "Kochmütze"));
      BlockWear.viking(hat("viking_helmet", "Viking Helmet", "Wikingerhelm"));
      PixelWear.catEars(hat("cat_ears", "Cat Ears", "Katzenohren"));
      PixelWear.bunnyEars(hat("bunny_ears", "Bunny Ears", "Hasenohren")).anim((p, age, walk) -> {
         float wobble = (float)Math.sin(age * 0.1F) * 0.05F + walk * 0.25F;
         p.get("left").xRot = wobble;
         p.get("right").xRot = wobble * 0.8F;
      }).done();
      BlockWear.devilHorns(hat("devil_horns", "Devil Horns", "Teufelshörner"));
      BlockWear.headphones(hat("headphones", "Headphones", "Kopfhörer"));
      BlockWear.beanie(hat("beanie", "Beanie", "Wollmütze"));
      hat("flower_crown", "Flower Crown", "Blumenkranz")
         .box(-4.75F, -7.5F, -4.75F, 9.5F, 0.9F, 0.6F, LEAF)
         .box(-4.75F, -7.5F, 4.15F, 9.5F, 0.9F, 0.6F, LEAF)
         .box(-4.75F, -7.5F, -4.15F, 0.6F, 0.9F, 8.3F, LEAF)
         .box(4.15F, -7.5F, -4.15F, 0.6F, 0.9F, 8.3F, LEAF)
         .box(-3.5F, -8.2F, -5.1F, 1.5F, 1.5F, 1.0F, PETAL_PINK)
         .box(-0.75F, -8.4F, -5.1F, 1.5F, 1.5F, 1.0F, PETAL_YELLOW)
         .box(2.0F, -8.2F, -5.1F, 1.5F, 1.5F, 1.0F, PETAL_BLUE)
         .box(-5.1F, -8.2F, -1.5F, 1.0F, 1.5F, 1.5F, PETAL_WHITE)
         .box(4.1F, -8.2F, 0.0F, 1.0F, 1.5F, 1.5F, PETAL_PINK)
         .box(-2.0F, -8.2F, 4.1F, 1.5F, 1.5F, 1.0F, PETAL_YELLOW)
         .box(1.0F, -8.2F, 4.1F, 1.5F, 1.5F, 1.0F, PETAL_WHITE)
         .box(-5.1F, -8.2F, 2.5F, 1.0F, 1.5F, 1.5F, PETAL_BLUE)
         .done();
      BlockWear.pirate(hat("pirate_hat", "Pirate Hat", "Piratenhut"));
      BlockWear.graduation(hat("graduation_cap", "Graduation Cap", "Doktorhut"));
      BlockWear.propeller(hat("propeller_cap", "Propeller Cap", "Propellermütze"));
      BlockWear.antennae(hat("antennae", "Alien Antennae", "Alien-Fühler"));
      BlockGear.sunglasses(face("sunglasses", "Sunglasses", "Sonnenbrille"));
      BlockGear.glasses3d(face("glasses_3d", "3D Glasses", "3D-Brille"));
      BlockGear.skiGoggles(face("ski_goggles", "Ski Goggles", "Skibrille"));
      BlockGear.monocle(face("monocle", "Monocle", "Monokel"));
      BlockGear.eyePatch(face("eye_patch", "Eye Patch", "Augenklappe"));
      BlockGear.clownNose(face("clown_nose", "Clown Nose", "Clownsnase"));
      BlockGear.mustache(face("mustache", "Mustache", "Schnurrbart"));
      BlockGear.ninja(face("ninja_mask", "Ninja Mask", "Ninja-Maske"));
      artWings("angel_wings", "Angel Wings", "Engelsflügel", -723460, c -> ArtWings.spreadFeathers(c, -723460, -7432780, -1), false, 0.3F, 0.12F, 0.12F);
      artWings(
         "dragon_wings", "Dragon Wings", "Drachenflügel", -9822288, c -> ArtWings.dragon(c, -9822288, -4952848, -12971936, false, 0), false, 0.35F, 0.2F, 0.07F
      );
      BlockGear.backpack(back("backpack", "Backpack", "Rucksack"));
      BlockGear.jetpack(back("jetpack", "Jetpack", "Jetpack"));
      artCape("cape_galaxy", "Galaxy Cape", "Galaxie-Cape", -16119260, ArtCapes::galaxy, true);
      artCape("cape_full_moon", "Full Moon Cape", "Vollmond-Cape", -15461354, ArtCapes::fullMoon);
      artCape("cape_purple_night", "Purple Night Cape", "Lila-Nacht-Cape", -14413761, ArtCapes::purpleNight);
      artCape("cape_green_moon", "Green Moon Cape", "Grüner-Mond-Cape", -16375793, ArtCapes::greenMoon);
      artCape("cape_cherry", "Cherry Blossom Cape", "Kirschblüten-Cape", -1456426, ArtCapes::cherryBlossom);
      artCape("cape_blood_moon", "Blood Moon Cape", "Blutmond-Cape", -14023930, ArtCapes::bloodMoon);
      artCape("cape_lightning", "Lightning Cape", "Blitz-Cape", -14021038, ArtCapes::lightning);
      artCape("cape_crown", "Crown Cape", "Kronen-Cape", -16119286, ArtCapes::crown);
      artCape("cape_black_rose", "Black Rose Cape", "Schwarze-Rose-Cape", -15724528, ArtCapes::blackRose);
      artCape("cape_dark_heart", "Dark Heart Cape", "Dunkles-Herz-Cape", -15066598, ArtCapes::darkHeart);
      artCape("cape_katana", "Katana Cape", "Katana-Cape", -4342339, ArtCapes::katana);
      artCape("cape_mace", "Mace Cape", "Mace-Cape", -15722456, ArtCapes::mace);
      artCape("cape_code", "Code Cape", "Code-Cape", -14544822, ArtCapes::code);
      artCape("cape_money", "Money Cape", "Geld-Cape", -13661653, ArtCapes::money);
      artCape("cape_jesus_king", "Jesus Is King Cape", "Jesus-Is-King-Cape", -16250872, ArtCapes::jesusKing);
      artCape("cape_winged_cross", "Winged Cross Cape", "Flügel-Kreuz-Cape", -15066598, ArtCapes::wingedCross);
      artCape("cape_balloon", "Balloon Cape", "Luftballon-Cape", -1513240, ArtCapes::balloon);
      artWings(
         "butterfly_wings",
         "Butterfly Wings",
         "Schmetterlingsflügel",
         -20434,
         c -> ArtWings.butterfly(c, -20434, -2072550, -15066598, -1, 0),
         false,
         0.25F,
         0.35F,
         0.25F
      );
      BlockGear.quiver(back("quiver", "Quiver", "Köcher"));
      BlockGear.sword(back("sword", "Sword on Back", "Schwert am Rücken"));
      TailsAndPets.foxTail();
      MoreCosmetics.register();
      NewCosmetics.register();
      FreshCosmetics.register();
      SeasonCosmetics.register();
      TailsAndPets.register();
      Auras.register();
      LightArmor.register();
      MediaCosmetics.register();
      PremiumPets.registerGold();
      CustomCapes.registerAll();
   }

   public static enum Anchor {
      HEAD,
      BODY,
      GROUND;
   }

   interface Animator {
      void pose(Map<String, ModelPart> var1, float var2, float var3);
   }

   public static final class Baked {
      public final ModelPart normal;
      public final ModelPart glow;
      public final Identifier texture;
      final Map<String, ModelPart> parts = new HashMap<>();
      final Map<String, ModelPart> glowParts = new HashMap<>();
      float flapPhase;
      float flapAmp;
      int level;

      Baked(ModelPart normal, ModelPart glow, Identifier texture) {
         this.normal = normal;
         this.glow = glow;
         this.texture = texture;
      }
   }

   record Box(float x, float y, float z, float w, float h, float d, Cosmetics.Mat mat) {
   }

   static final class Builder {
      private final String id;
      private final String en;
      private final String de;
      private final Cosmetics.Slot slot;
      private final Cosmetics.Anchor anchor;
      private final List<Cosmetics.Group> groups = new ArrayList<>();
      private List<Cosmetics.Box> current;
      private Cosmetics.Animator anim;

      Builder(String id, Cosmetics.Slot slot, Cosmetics.Anchor anchor, String en, String de) {
         this.id = id;
         this.slot = slot;
         this.anchor = anchor;
         this.en = en;
         this.de = de;
         this.group("main", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      }

      Cosmetics.Builder group(String name, float px, float py, float pz, float rx, float ry, float rz) {
         this.current = new ArrayList<>();
         this.groups.add(new Cosmetics.Group(name, px, py, pz, rx, ry, rz, this.current, null));
         return this;
      }

      Cosmetics.Builder child(String name, String parent, float px, float py, float pz, float rx, float ry, float rz) {
         this.current = new ArrayList<>();
         this.groups.add(new Cosmetics.Group(name, px, py, pz, rx, ry, rz, this.current, parent));
         return this;
      }

      Cosmetics.Builder box(float x, float y, float z, float w, float h, float d, Cosmetics.Mat mat) {
         this.current.add(new Cosmetics.Box(x, y, z, w, h, d, mat));
         return this;
      }

      Cosmetics.Builder fray(float half, float yTop, float yBottom, Cosmetics.Mat mat, int seed) {
         int i = 0;

         for (int side = 0; side < 4; side++) {
            for (float t = -half + 0.4F; t < half - 0.4F; i++) {
               float r = Cosmetics.noise(i, side, seed);
               float len = 0.8F + r * 2.4F;
               float out = 0.4F + Cosmetics.noise(side, i, seed + 3) * 1.1F;
               boolean hang = i % 2 == 0;
               float w = 0.5F;
               float h = hang ? len : 0.45F;
               float d = hang ? 0.5F : out;
               float y = hang ? yBottom - 0.15F : yTop + 0.1F;
               float edge = hang ? half - 0.35F : half;
               switch (side) {
                  case 0:
                     this.box(t, y, -edge - d, w, h, d, mat);
                     break;
                  case 1:
                     this.box(t, y, edge, w, h, d, mat);
                     break;
                  case 2:
                     this.box(-edge - d, y, t, d, h, w, mat);
                     break;
                  default:
                     this.box(edge, y, t, d, h, w, mat);
               }

               t++;
            }
         }

         return this;
      }

      Cosmetics.Builder anim(Cosmetics.Animator a) {
         this.anim = a;
         return this;
      }

      void done() {
         Cosmetics.Def def = this.build();
         Cosmetics.ALL.add(def);
         Cosmetics.BY_ID.put(this.id, def);
      }

      Cosmetics.Def build() {
         return new Cosmetics.Def(this.id, this.slot, this.anchor, this.en, this.de, List.copyOf(this.groups), this.anim);
      }
   }

   public record Def(String id, Cosmetics.Slot slot, Cosmetics.Anchor anchor, String en, String de, List<Cosmetics.Group> groups, Cosmetics.Animator anim) {
      public String label() {
         return Lang.t(this.en, this.de);
      }

      public boolean dyeable() {
         return this.groups.stream().anyMatch(g -> g.boxes().stream().anyMatch(b -> b.mat().dye()));
      }

      public boolean wings() {
         return this.slot == Cosmetics.Slot.BACK && this.group("left") != null && this.group("right") != null;
      }

      Cosmetics.Group group(String name) {
         for (Cosmetics.Group g : this.groups) {
            if (g.name().equals(name)) {
               return g;
            }
         }

         return null;
      }
   }

   public record Dye(int color, String en, String de) {
      public String label() {
         return Lang.t(this.en, this.de);
      }
   }

   record Group(String name, float px, float py, float pz, float rx, float ry, float rz, List<Cosmetics.Box> boxes, String parent) {
   }

   private record Layout(Map<Cosmetics.Box, int[]> uv, int texW, int texH) {
   }

   public record Mat(int base, int second, Cosmetics.Pattern pattern, boolean glow, boolean dye, ArtCapes.Art art) {
   }

   public interface Painter {
      void part(ModelPart var1, PoseStack var2, Identifier var3, boolean var4);

      void mesh(PoseStack var1, Identifier var2, BiConsumer<Pose, VertexConsumer> var3);
   }

   public static enum Pattern {
      NOISE,
      WEAVE,
      STRIPES,
      DIAGONAL,
      ZIGZAG,
      STARS,
      FEATHER,
      VEINS,
      GRADIENT,
      SHINE,
      STITCH,
      LOGO,
      GALAXY,
      FLAMES,
      WAVES,
      BANDS,
      FLAT,
      FLAT_TOP;
   }

   public static enum Slot {
      HEAD("Head", "Kopf"),
      FACE("Face", "Gesicht"),
      BACK("Back", "Rücken"),
      TAIL("Tail", "Schwanz"),
      PET("Companion", "Begleiter"),
      AURA("Aura", "Aura");

      public final String en;
      public final String de;

      private Slot(String en, String de) {
         this.en = en;
         this.de = de;
      }

      public String label() {
         return Lang.t(this.en, this.de);
      }
   }

   public interface WallSink {
      void draw(PoseStack var1, BiConsumer<Pose, VertexConsumer> var2);
   }

   record Walls(String group, boolean glow, float[] v) {
   }
}
