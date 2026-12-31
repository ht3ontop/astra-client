package com.astra;

import com.astra.compat.Gui;
import com.astra.compat.Paths;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.Mth;

public abstract class Variant {
   public static final String VANILLA_ID = "vanilla";
   public final String id;
   public final String name;
   public final String source;
   public static ExternalPack classicGlintPack;
   public static boolean legacyGlint;

   protected Variant(String id, String name, String source) {
      this.id = id;
      this.name = name;
      this.source = source;
   }

   public abstract NativeImage loadImage(Category.Target var1) throws IOException;

   public byte[] loadMeta(Category.Target target) throws IOException {
      return readVanilla(target.path() + ".mcmeta");
   }

   public byte[] loadModel(String assetPath) throws IOException {
      return null;
   }

   public boolean isVanilla() {
      return false;
   }

   public static boolean legacyGlintAvailable() {
      return LegacyGlint.ready() || classicGlintPack != null;
   }

   public static byte[] readVanilla(String texturePath) throws IOException {
      texturePath = Paths.game(texturePath);
      boolean glint = texturePath.startsWith("misc/enchanted_") && texturePath.endsWith(".png");
      if (legacyGlint && glint) {
         byte[] old = LegacyGlint.get();
         if (old != null) {
            return old;
         }
      }

      if (legacyGlint && classicGlintPack != null && glint) {
         String p = classicGlintPack.find(
            List.of(texturePath, "misc/enchanted_glint_armor.png", "misc/enchanted_glint_item.png", "misc/enchanted_item_glint.png")
         );
         if (p != null) {
            return classicGlintPack.readTexture(p);
         }
      }

      return readVanillaAsset("textures/" + texturePath);
   }

   public static byte[] readVanillaAsset(String assetPath) throws IOException {
      // Astra's own defaults (its fire) replace vanilla's.
      var own = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("astra").flatMap(m -> m.findPath("assets/minecraft/" + assetPath));
      if (own.isPresent() && java.nio.file.Files.isRegularFile(own.get())) {
         return java.nio.file.Files.readAllBytes(own.get());
      }

      IoSupplier<InputStream> in = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, Identifier.withDefaultNamespace(assetPath));
      if (in == null) {
         return null;
      }

      try (InputStream s = in.get()) {
         return s.readAllBytes();
      }
   }

   public static final class DrawnVariant extends Variant {
      public final Category category;
      public final String drawingName;

      public DrawnVariant(Category category, String drawingName) {
         super("drawn:" + drawingName, drawingName, "Your drawing");
         this.category = category;
         this.drawingName = drawingName;
      }

      @Override
      public NativeImage loadImage(Category.Target target) throws IOException {
         if (this.category == Category.END_CRYSTAL) {
            if (target.path().equals("entity/end_crystal/end_crystal.png")) {
               return Drawings.load(this.category, this.drawingName);
            }

            if (target.path().equals("item/end_crystal.png")) {
               try (NativeImage entity = Drawings.load(this.category, this.drawingName)) {
                  return entity == null ? null : CrystalIcon.itemTexture(entity);
               }
            } else {
               return null;
            }
         } else if (this.category == Category.RESPAWN_ANCHOR) {
            return AnchorParts.load(this.drawingName, target.path());
         } else if (DrawnParts.has(this.category)) {
            return DrawnParts.load(this.category, this.drawingName, target.path());
         } else {
            Category.Target worn = this.category.wornTarget();
            if (target == worn) {
               return WornArmour.wornImage(worn, Drawings.loadWorn(this.category, this.drawingName), Drawings.load(this.category, this.drawingName));
            } else {
               return target != this.category.targets.get(0) && this.category != Category.FIRE ? null : Drawings.load(this.category, this.drawingName);
            }
         }
      }

      @Override
      public byte[] loadModel(String assetPath) {
         return this.category == Category.END_CRYSTAL && assetPath.equals("models/item/end_crystal.json")
            ? CrystalIcon.MODEL.getBytes(StandardCharsets.UTF_8)
            : null;
      }

      @Override
      public byte[] loadMeta(Category.Target target) {
         int ticks = target != this.category.targets.get(0) && this.category != Category.FIRE ? 0 : Drawings.frameTime(this.category, this.drawingName);
         return ticks > 0 ? Drawings.animationMeta(ticks) : null;
      }
   }

   public static final class GuiGradientVariant extends Variant {
      public static final String PREFIX = "guigrad:";
      public final int a;
      public final int b;
      public final char dir;

      public GuiGradientVariant(int a, int b, char dir) {
         super("guigrad:" + String.format("%06x:%06x:", a & 16777215, b & 16777215) + dir, "Gradient", "Your two colours, blended across the GUI");
         this.a = a & 16777215;
         this.b = b & 16777215;
         this.dir = dir;
      }

      public static Variant.GuiGradientVariant of(String id) {
         try {
            String[] p = id.substring("guigrad:".length()).split(":");
            char d = p.length > 2 && p[2].length() == 1 && "vhd".contains(p[2]) ? p[2].charAt(0) : 'v';
            return new Variant.GuiGradientVariant(Integer.parseInt(p[0], 16), Integer.parseInt(p[1], 16), d);
         } catch (Exception e) {
            return null;
         }
      }

      @Override
      public NativeImage loadImage(Category.Target target) throws IOException {
         byte[] png = readVanilla(target.path());
         if (png == null) {
            return null;
         }

         NativeImage img = NativeImage.read(png);
         GuiThemes.applyGradient(img, this.a, this.b, this.dir);
         return img;
      }
   }

   public static final class PackVariant extends Variant {
      public final ExternalPack pack;
      private final Map<String, String> resolved = new HashMap<>();
      private ExternalPack iconSource;
      private IntUnaryOperator iconRecolor;
      private boolean crystalIconFromEntity;

      private PackVariant(ExternalPack pack) {
         super(
            "pack:" + pack.fileName,
            pack.displayName,
            pack.bundled ? "Built into the mod" : (pack.userAdded ? "Your uploaded pack" : "From pack: " + pack.fileName)
         );
         this.pack = pack;
      }

      /** Cuts "x,y,w,h" (in a 256-wide sheet, scaled for HD packs) out of a picture. */
      static NativeImage cut(NativeImage sheet, String spec) {
         String[] p = spec.split(",");
         float k = sheet.getWidth() / 256.0F;
         int x = Math.round(Integer.parseInt(p[0].trim()) * k);
         int y = Math.round(Integer.parseInt(p[1].trim()) * k);
         int w = Math.max(1, Math.round(Integer.parseInt(p[2].trim()) * k));
         int h = Math.max(1, Math.round(Integer.parseInt(p[3].trim()) * k));
         NativeImage out = new NativeImage(w, h, true);
         for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
               int sx = Math.min(sheet.getWidth() - 1, x + xx);
               int sy = Math.min(sheet.getHeight() - 1, y + yy);
               Gui.setPx(out, xx, yy, Gui.px(sheet, sx, sy));
            }
         }

         sheet.close();
         return out;
      }

      public static Variant.PackVariant of(ExternalPack pack, Category category) {
         return ofTargets(pack, category.targets);
      }

      /** The pack's look for these textures (Looks › Add Item), or null when it has none of them. */
      public static Variant.PackVariant ofTargets(ExternalPack pack, java.util.List<Category.Target> targets) {
         Variant.PackVariant v = new Variant.PackVariant(pack);

         for (Category.Target t : targets) {
            String found = pack.find(t.allPaths());
            if (found != null) {
               v.resolved.put(t.path(), found);
            }
         }

         return v.resolved.isEmpty() ? null : v;
      }

      public void useIconFrom(ExternalPack source, IntUnaryOperator recolor) {
         this.iconSource = source;
         this.iconRecolor = recolor;
      }

      public void deriveCrystalIcon() {
         this.crystalIconFromEntity = true;
      }

      private boolean isIcon(Category.Target target) {
         return this.iconSource != null && target.path().startsWith("item/");
      }

      @Override
      public NativeImage loadImage(Category.Target target) throws IOException {
         if (this.crystalIconFromEntity && target.path().equals("item/end_crystal.png")) {
            String p = this.resolved.get("entity/end_crystal/end_crystal.png");
            byte[] b = p == null ? null : this.pack.readTexture(p);
            if (b == null) {
               return null;
            }

            try (NativeImage entity = NativeImage.read(b)) {
               return CrystalIcon.itemTexture(entity);
            }
         } else if (!this.isIcon(target)) {
            String p = this.resolved.get(target.path());
            if (p == null) {
               return null;
            }

            byte[] b = this.pack.readTexture(p);
            if (b == null) {
               return null;
            }

            NativeImage img = NativeImage.read(b);
            return p.contains("#") ? cut(img, p.substring(p.indexOf('#') + 1)) : img;
         } else {
            String p = this.iconSource.find(target.allPaths());
            byte[] b = p == null ? null : this.iconSource.readTexture(p);
            if (b == null) {
               return null;
            }

            NativeImage img = NativeImage.read(b);

            for (int y = 0; y < img.getHeight(); y++) {
               for (int x = 0; x < img.getWidth(); x++) {
                  int c = Gui.px(img, x, y);
                  if (c >>> 24 != 0) {
                     Gui.setPx(img, x, y, this.iconRecolor.applyAsInt(c));
                  }
               }
            }

            return img;
         }
      }

      @Override
      public byte[] loadMeta(Category.Target target) throws IOException {
         if (this.isIcon(target)) {
            String p = this.iconSource.find(target.allPaths());
            return p == null ? null : this.iconSource.readTextureMeta(p);
         }

         String p = this.resolved.get(target.path());
         if (p == null) {
            return null;
         }

         byte[] meta = this.pack.readTextureMeta(p);
         return meta != null ? meta : super.loadMeta(target);
      }

      @Override
      public byte[] loadModel(String assetPath) throws IOException {
         return this.crystalIconFromEntity && assetPath.equals("models/item/end_crystal.json")
            ? CrystalIcon.MODEL.getBytes(StandardCharsets.UTF_8)
            : (this.iconSource != null ? this.iconSource : this.pack).readAsset(assetPath);
      }
   }

   public static final class RecolourVariant extends Variant {
      public static final String PREFIX = "recolour:";
      public final int color;

      public RecolourVariant(int color) {
         super("recolour:" + String.format("%06x", color & 16777215), "Custom", "Your colour");
         this.color = color & 16777215;
      }

      public static Variant.RecolourVariant of(String id) {
         try {
            return new Variant.RecolourVariant(Integer.parseInt(id.substring("recolour:".length()), 16));
         } catch (RuntimeException e) {
            return null;
         }
      }

      public static int recolour(int argb, int target) {
         float tr = (target >> 16 & 0xFF) / 255.0F;
         float tg = (target >> 8 & 0xFF) / 255.0F;
         float tb = (target & 0xFF) / 255.0F;
         float tmax = Math.max(tr, Math.max(tg, tb));
         float tmin = Math.min(tr, Math.min(tg, tb));
         float th = 0.0F;
         float ts = tmax == 0.0F ? 0.0F : (tmax - tmin) / tmax;
         if (tmax > tmin) {
            if (tmax == tr) {
               th = (tg - tb) / (tmax - tmin) / 6.0F;
            } else if (tmax == tg) {
               th = ((tb - tr) / (tmax - tmin) + 2.0F) / 6.0F;
            } else {
               th = ((tr - tg) / (tmax - tmin) + 4.0F) / 6.0F;
            }

            if (th < 0.0F) {
               th++;
            }
         }

         float r = (argb >> 16 & 0xFF) / 255.0F;
         float g = (argb >> 8 & 0xFF) / 255.0F;
         float b = (argb & 0xFF) / 255.0F;
         float max = Math.max(r, Math.max(g, b));
         float min = Math.min(r, Math.min(g, b));
         float s = max == 0.0F ? 0.0F : (max - min) / max;
         float ns = ts * (0.35F + 0.65F * s);
         float v = max * (tmax >= 0.5F ? 0.55F + 0.45F * tmax : 0.1F + 1.35F * tmax);
         int rgb = Mth.hsvToRgb(th, Math.min(1.0F, ns), Math.min(1.0F, v));
         return argb & 0xFF000000 | rgb & 16777215;
      }

      @Override
      public NativeImage loadImage(Category.Target target) throws IOException {
         byte[] b = readVanilla(target.path());
         if (b == null) {
            return null;
         }

         NativeImage img = NativeImage.read(b);

         for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
               int c = Gui.px(img, x, y);
               if (c >>> 24 != 0) {
                  Gui.setPx(img, x, y, recolour(c, this.color));
               }
            }
         }

         return img;
      }
   }

   public static final class SizeVariant extends Variant {
      public final float previewScale;
      private final String json;

      public SizeVariant(String id, String name, float scale, float height, float previewScale) {
         super(id, name, "Held totem size • small pop");
         this.previewScale = previewScale;
         String s = String.format(Locale.ROOT, "[%.2f, %.2f, %.2f]", scale, scale, scale);
         String t = String.format(Locale.ROOT, "[1.13, %.2f, 1.13]", height);
         float popScale = 0.3F * Math.max(0.1F, Math.min(1.0F, previewScale));
         String pop = String.format(Locale.ROOT, "[%.2f, %.2f, %.2f]", popScale, popScale, popScale);
         this.json = "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": { \"layer0\": \"minecraft:item/totem_of_undying\" },\n  \"display\": {\n    \"firstperson_righthand\": { \"rotation\": [0, -90, 25], \"translation\": "
            + t
            + ", \"scale\": "
            + s
            // No firstperson_lefthand: like vanilla, the game mirrors the right hand for the offhand.
            // Writing a mirrored one here mirrored it twice (the totem's face flipped in the offhand).
            // "fixed" is the totem pop in the middle of the screen: it gets smaller with the held totem.
            + " },\n    \"fixed\": { \"rotation\": [0, 180, 0], \"translation\": [0, -4, 0], \"scale\": " + pop + " }\n  }\n}\n";
      }

      /** "N % smaller" than the big (vanilla) totem: id size:pct:N. */
      public static Variant.SizeVariant percent(int pct) {
         pct = Math.max(0, Math.min(90, pct));
         float scale = 0.68F * (1.0F - pct / 100.0F);
         float height = Math.max(1.2F, 3.2F - (0.68F - scale) * 4.3F);
         return new Variant.SizeVariant(pct == 0 ? "vanilla" : "size:pct:" + pct, pct + "% smaller", scale, height, 1.0F - pct / 100.0F);
      }

      /** How much smaller (in %) a totem size id is. */
      public static int percentOf(String id) {
         if (id == null || id.equals("vanilla")) {
            return 0;
         } else if (id.equals("size:small")) {
            return 41;
         } else if (id.equals("size:very_small")) {
            return 63;
         } else if (id.startsWith("size:pct:")) {
            try {
               return Integer.parseInt(id.substring(9));
            } catch (NumberFormatException e) {
               return 0;
            }
         }

         return 0;
      }

      public static List<Variant> all() {
         return List.of(
            new Variant.SizeVariant("vanilla", "Big Totem", 0.68F, 3.2F, 1.0F),
            new Variant.SizeVariant("size:small", "Small Totem", 0.4F, 2.0F, 0.62F),
            new Variant.SizeVariant("size:very_small", "Very Small Totem", 0.25F, 1.5F, 0.4F)
         );
      }

      @Override
      public NativeImage loadImage(Category.Target target) {
         return null;
      }

      @Override
      public byte[] loadModel(String assetPath) {
         return this.json.getBytes(StandardCharsets.UTF_8);
      }
   }

   public static final class StyleVariant extends Variant {
      public final Styles.Style style;

      public StyleVariant(Styles.Style style) {
         super("style:" + style.id(), style.name(), "Built-in style");
         this.style = style;
      }

      @Override
      public NativeImage loadImage(Category.Target target) throws IOException {
         byte[] b = readVanilla(target.path());
         if (b == null) {
            return null;
         }

         NativeImage img = NativeImage.read(b);

         for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
               int c = Gui.px(img, x, y);
               if (c >>> 24 != 0) {
                  Gui.setPx(img, x, y, this.style.op().applyAsInt(c));
               }
            }
         }

         return img;
      }
   }

   public static final class Vanilla extends Variant {
      public Vanilla() {
         this("Vanilla");
      }

      public Vanilla(String name) {
         super("vanilla", name, "Default Minecraft");
      }

      @Override
      public NativeImage loadImage(Category.Target target) throws IOException {
         byte[] b = readVanilla(target.path());
         return b == null ? null : NativeImage.read(b);
      }

      @Override
      public boolean isVanilla() {
         return true;
      }
   }
}
