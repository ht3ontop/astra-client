package com.astra.studio.glow;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import com.astra.studio.StyleCatalog;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.mixin.RenderTypeAccessor;
import com.astra.studio.preview.PreviewTextures;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.component.DataComponents;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import net.minecraft.client.renderer.rendertype.RenderSetup.RenderSetupBuilder;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BlastGlint {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   public static final String VANILLA = "vanilla";
   public static final int NONE = 0;
   public static final int BLAST = 1;
   public static final int PROT = 2;
   private static final int KINDS = 3;
   private static final String[] NAME = new String[]{"", "blast", "prot"};
   private static final Identifier[] ARMOR = new Identifier[3];
   private static final Identifier[] ITEM = new Identifier[3];
   private static final Identifier GLINT_ARMOR;
   private static final Identifier GLINT_ITEM;
   private static final Pattern BLUR;
   private static final String[] loaded;
   private static final boolean[] ready;
   private static final Map<RenderType, RenderType>[] COPIES;
   private static boolean failed;
   public static int submitting;
   /** Set while an item's model is resolved / an armour piece is drawn: the kind of own glint it gets (compat mixins read it). */
   public static int resolving;
   public static int wearing;
   public static int drawing;
   private static final Set<int[]>[] MARKED;
   private static Field fixedField;
   private static boolean fixedFailed;

   public static boolean active() {
      return ready[1] || ready[2];
   }

   private static String setting(int kind) {
      // A glint style picked in the studio (Astra+) wins; else Visuals > Armor Glint: Minecraft's glint in your colour.
      ModConfig c = ModConfig.get();
      String v = AccessControl.isAllowed() ? (kind == 1 ? c.blastGlint : c.protGlint) : null;
      if (v != null && !v.isEmpty()) {
         return v;
      }

      boolean on = kind == 1 ? com.astra.Effects.armorGlintBlast : com.astra.Effects.armorGlintProt;
      int rgb = (kind == 1 ? com.astra.Effects.armorGlintBlastColor : com.astra.Effects.armorGlintProtColor) & 0xFFFFFF;
      return on ? "vanilla#" + String.format(java.util.Locale.ROOT, "%06x", rgb) : "";
   }

   public static void tick(Minecraft client) {
      for (int k = 1; k < 3; k++) {
         load(client, k, setting(k));
      }
   }

   /** Visuals > Armor Glint > Steady Blast Protection glow: worn Blast Prot armour glows evenly in its colour, the moving pattern on top. */
   private static boolean steady(int kind, String want) {
      return kind == 1 && !want.isEmpty() && com.astra.Effects.armorGlintBlastSteady;
   }

   /** The steady glow's colour: the colour picked for the style (studio) or the Armor Glint colour; rainbow / none falls back to the Armor Glint colour. */
   private static int steadyColor(String want) {
      String color = GlintColor.colorOf(want);
      if (color != null && !"rainbow".equals(color) && GlintColor.isColor(color)) {
         return GlintColor.rgb(color);
      }
      return com.astra.Effects.armorGlintBlastColor & 0xFFFFFF;
   }

   private static void load(Minecraft client, int kind, String setting) {
      boolean steady = steady(kind, setting);
      String key = steady ? setting + "|steady" + Integer.toHexString(steadyColor(setting)) : setting;
      if (!key.equals(loaded[kind])) {
         String want = setting;
         loaded[kind] = key;
         ready[kind] = false;
         if (kind == 1) {
            steadyTint = 0;
         }
         if (want.isEmpty()) {
            client.getTextureManager().release(ARMOR[kind]);
            client.getTextureManager().release(ITEM[kind]);
         } else {
            String color = GlintColor.colorOf(want);
            String pack = GlintColor.packOf(want);
            if ("vanilla".equals(pack)) {
               pack = null;
            }

            NativeImage armor = read(pack, "enchanted_glint_armor.png");
            NativeImage item = read(pack, "enchanted_glint_item.png");
            boolean armorBlur = blur(pack, "enchanted_glint_armor.png");
            boolean itemBlur = blur(pack, "enchanted_glint_item.png");
            if (armor == null && item == null) {
               LOGGER.warn("[Astra] Glint {} {}: kein Glint-Bild gefunden", NAME[kind], want);
            } else {
               if (armor == null) {
                  armor = copy(item);
                  armorBlur = itemBlur;
               }

               if (item == null) {
                  item = copy(armor);
                  itemBlur = armorBlur;
               }

               if (color != null) {
                  GlintColor.tint(armor, color);
                  GlintColor.tint(item, color);
               }

               if (color != null && pack == null) {
                  // Worn armour shows the glint much fainter than items, icons a bit (and a colour on top of e.g. diamond washes out): brighter.
                  boost(armor, 1.8F);
                  boost(item, 1.4F);
               }

               if (steady) {
                  floor(armor, steadyColor(want));
                  // the menu preview draws plain additive (src), the world's glint blend adds src * src: a squared copy looks the same there
                  NativeImage sq = copy(armor);
                  square(sq);
                  client.getTextureManager().register(PREVIEW_STEADY, armorBlur ? Compat.repeatTexture("steady glint preview", sq) : Compat.previewTexture("steady glint preview", sq));
               }
               if (kind == 1) {
                  previewSteady = steady;
                  steadyTint = steady ? tintOf(steadyColor(want)) : 0;
               }

               client.getTextureManager()
                  .register(
                     ARMOR[kind],
                     armorBlur ? Compat.repeatTexture(NAME[kind] + " glint armor", armor) : Compat.previewTexture(NAME[kind] + " glint armor", armor)
                  );
               client.getTextureManager()
                  .register(
                     ITEM[kind], itemBlur ? Compat.repeatTexture(NAME[kind] + " glint item", item) : Compat.previewTexture(NAME[kind] + " glint item", item)
                  );
               ready[kind] = true;
            }
         }
      }
   }

   private static NativeImage read(String pack, String file) {
      try {
         NativeImage var3;
         try (InputStream in = PreviewTextures.openFile(pack, "assets/minecraft/textures/misc/" + file)) {
            var3 = in == null ? null : NativeImage.read(in);
         }

         return var3;
      } catch (RuntimeException | IOException var7) {
         LOGGER.warn("[Astra] Glint {} {}: {}", new Object[]{pack, file, var7.toString()});
         return null;
      }
   }

   private static boolean blur(String pack, String file) {
      if (pack == null) {
         return true;
      } else {
         try {
            boolean var3;
            try (InputStream in = PreviewTextures.openFile(pack, "assets/minecraft/textures/misc/" + file + ".mcmeta")) {
               var3 = in != null && BLUR.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8)).find();
            }

            return var3;
         } catch (RuntimeException | IOException var7) {
            return false;
         }
      }
   }

   private static void boost(NativeImage image, float f) {
      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            int p = image.getPixel(x, y);
            int r = Math.min(255, Math.round((p >> 16 & 0xFF) * f));
            int g = Math.min(255, Math.round((p >> 8 & 0xFF) * f));
            int b = Math.min(255, Math.round((p & 0xFF) * f));
            image.setPixel(x, y, p & 0xFF000000 | r << 16 | g << 8 | b);
         }
      }
   }

   /**
    * Every pixel of the worn glint at least this colour (at STEADY strength): the glint is drawn additively over the
    * armour (src * src), so this floor adds about half of the colour everywhere, all the time, wherever the moving
    * pattern is. The armour itself is coloured toward the same colour (armorColor), trims keep theirs.
    */
   private static final float STEADY = 0.72F;

   private static final Identifier PREVIEW_STEADY = Identifier.fromNamespaceAndPath("astrax", "textures/blast_glint_armor_steady_preview.png");
   private static boolean previewSteady;

   /**
    * How far worn steady Blast Prot armour is coloured toward the glint colour (multiplied into the armour's own colour, so
    * light armour like diamond or iron turns that colour instead of only getting brighter). 1 = the pure colour.
    */
   private static final float TINT = 0.9F;
   /** The tinted armour a bit darker, so the glow added on top doesn't wash bright armour (iron, gold) out to one flat colour. */
   private static final float TINT_BRIGHTNESS = 0.8F;
   /** The steady glow's armour multiplier (RGB, 0 = off): applied to the armour's base layers, not to trims. */
   private static int steadyTint;

   private static int tintOf(int rgb) {
      int r = Math.round((255.0F + ((rgb >> 16 & 0xFF) - 255.0F) * TINT) * TINT_BRIGHTNESS);
      int g = Math.round((255.0F + ((rgb >> 8 & 0xFF) - 255.0F) * TINT) * TINT_BRIGHTNESS);
      int b = Math.round((255.0F + ((rgb & 0xFF) - 255.0F) * TINT) * TINT_BRIGHTNESS);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static int multiply(int argb, int tint) {
      int r = (argb >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255;
      int g = (argb >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255;
      int b = (argb & 0xFF) * (tint & 0xFF) / 255;
      return argb & 0xFF000000 | r << 16 | g << 8 | b;
   }

   /**
    * Worn armour: the colour a base layer of this piece is drawn with (Minecraft's own colour: white, or the leather dye).
    * Steady Blast Prot pieces are coloured toward the Blast Prot colour; 0 (a layer that is skipped) stays 0.
    */
   public static int armorColor(int color, ItemStack stack) {
      if (steadyTint == 0 || color == 0 || !ready[1]) {
         return color;
      }
      return kind(stack) == 1 ? multiply(color, steadyTint) : color;
   }

   /** Previews: the colour a piece of this kind (1 Blast Prot, 2 Prot) is drawn with, -1 (white) unless the steady glow tints it. */
   public static int previewArmorColor(int kind) {
      return kind == 1 && ready[1] && previewSteady && steadyTint != 0 ? steadyTint : -1;
   }

   private static void square(NativeImage image) {
      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            int p = image.getPixel(x, y);
            int r = (p >> 16 & 0xFF) * (p >> 16 & 0xFF) / 255;
            int g = (p >> 8 & 0xFF) * (p >> 8 & 0xFF) / 255;
            int b = (p & 0xFF) * (p & 0xFF) / 255;
            image.setPixel(x, y, p & 0xFF000000 | r << 16 | g << 8 | b);
         }
      }
   }

   private static void floor(NativeImage image, int rgb) {
      int fr = Math.round((rgb >> 16 & 0xFF) * STEADY);
      int fg = Math.round((rgb >> 8 & 0xFF) * STEADY);
      int fb = Math.round((rgb & 0xFF) * STEADY);
      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            int p = image.getPixel(x, y);
            int r = Math.max(p >> 16 & 0xFF, fr);
            int g = Math.max(p >> 8 & 0xFF, fg);
            int b = Math.max(p & 0xFF, fb);
            image.setPixel(x, y, 0xFF000000 | r << 16 | g << 8 | b);
         }
      }
   }

   private static NativeImage copy(NativeImage src) {
      NativeImage out = new NativeImage(src.getWidth(), src.getHeight(), true);
      out.copyFrom(src);
      return out;
   }

   public static int kind(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return 0;
      } else if (ready[1] && has(stack, Enchantments.BLAST_PROTECTION)) {
         return 1;
      } else {
         return ready[2] && has(stack, Enchantments.PROTECTION) ? 2 : 0;
      }
   }

   private static boolean has(ItemStack stack, ResourceKey<Enchantment> key) {
      return has(stack.getEnchantments(), key) || has((ItemEnchantments)stack.get(DataComponents.STORED_ENCHANTMENTS), key);
   }

   private static boolean has(ItemEnchantments enchantments, ResourceKey<Enchantment> key) {
      if (enchantments == null) {
         return false;
      } else {
         for (Holder<Enchantment> e : enchantments.keySet()) {
            if (e.is(key)) {
               return true;
            }
         }

         return false;
      }
   }

   public static RenderType armor(RenderType original, ItemStack stack) {
      int kind = kind(stack);
      return kind != 0 ? swap(original, kind) : original;
   }

   /** Previews: the worn-armour glint texture a piece of this kind gets (1 Blast Prot, 2 Prot), Minecraft's glint when that kind is off. */
   public static Identifier previewArmorTexture(int kind) {
      if (kind == 1 && ready[1] && previewSteady) {
         return PREVIEW_STEADY;
      }
      if (kind >= 1 && kind < KINDS && ready[kind]) {
         return ARMOR[kind];
      }
      if (!previewVanillaTried) {
         // Minecraft's own armour glint as a repeating texture (the original one has no repeat of its own outside its render type).
         previewVanillaTried = true;
         NativeImage img = read(null, "enchanted_glint_armor.png");
         if (img != null) {
            Identifier id = Identifier.fromNamespaceAndPath("astrax", "textures/preview_glint_armor.png");
            Minecraft.getInstance().getTextureManager().register(id, Compat.repeatTexture("preview glint armor", img));
            previewVanilla = id;
         }
      }
      return previewVanilla;
   }

   private static Identifier previewVanilla;
   private static boolean previewVanillaTried;

   /** Previews: does this kind (1 Blast Prot, 2 Prot) have its own glint loaded right now? */
   public static boolean previewReady(int kind) {
      return kind >= 1 && kind < KINDS && ready[kind];
   }

   public static RenderType item(RenderType original) {
      int kind = drawing;
      return kind != 0 && ready[kind] ? swap(original, kind) : original;
   }

   public static RenderType itemBuffer(MultiBufferSource source, RenderType type) {
      RenderType swapped = item(type);
      if (swapped != type) {
         fixed(source, swapped);
      }

      return swapped;
   }

   private static void fixed(MultiBufferSource source, RenderType type) {
      if (!fixedFailed && source instanceof BufferSource) {
         try {
            if (fixedField == null) {
               for (Field f : BufferSource.class.getDeclaredFields()) {
                  if (SequencedMap.class.isAssignableFrom(f.getType())) {
                     f.setAccessible(true);
                     fixedField = f;
                  }
               }

               if (fixedField == null) {
                  throw new NoSuchFieldException("fixedBuffers");
               }
            }

            Map<RenderType, ByteBufferBuilder> buffers = (Map<RenderType, ByteBufferBuilder>)fixedField.get(source);
            if (!buffers.containsKey(type)) {
               buffers.put(type, new ByteBufferBuilder(1536));
            }
         } catch (RuntimeException | ReflectiveOperationException var6) {
            LOGGER.warn("[Astra] Eigener Glint: eigener Puffer nicht moeglich: {}", var6.toString());
            fixedFailed = true;
         }
      }
   }

   public static int[] mark(int[] tints, int kind) {
      int[] copy = tints == null ? new int[0] : (int[])tints.clone();
      MARKED[kind].add(copy);
      return copy;
   }

   public static int marked(int[] tints) {
      if (tints == null) {
         return 0;
      } else {
         for (int k = 1; k < 3; k++) {
            if (!MARKED[k].isEmpty() && MARKED[k].contains(tints)) {
               return k;
            }
         }

         return 0;
      }
   }

   public static Object key(int kind) {
      return List.of("astrax_glint", NAME[kind], loaded[kind]);
   }

   public static String label(String value) {
      if (value != null && !value.isEmpty()) {
         String pack = GlintColor.packOf(value);
         if ("vanilla".equals(pack)) {
            return "Minecraft";
         } else {
            for (StyleCatalog.Style s : StyleCatalog.of(StyleCatalog.Category.GLINT)) {
               if (s.packName().equals(pack)) {
                  return s.label();
               }
            }

            return pack;
         }
      } else {
         return null;
      }
   }

   public static List<String> copiesForTest() {
      List<String> out = new ArrayList<>();

      for (int k = 1; k < 3; k++) {
         for (Entry<RenderType, RenderType> e : COPIES[k].entrySet()) {
            if (e.getKey() != e.getValue()) {
               out.add(NAME[k] + ":" + String.valueOf(e.getKey()).replaceAll("\\s+", " ").replaceAll("^(.{0,50}).*", "$1"));
            }
         }
      }

      return out;
   }

   private static RenderType swap(RenderType original, int kind) {
      if (original != null && !failed) {
         RenderType copy = COPIES[kind].get(original);
         if (copy == null) {
            copy = make(original, kind);
            COPIES[kind].put(original, copy);
         }

         return copy;
      } else {
         return original;
      }
   }

   private static RenderType make(RenderType original, int kind) {
      try {
         RenderSetup src = (RenderSetup)fieldOfType(RenderType.class, RenderSetup.class).get(original);
         Field texturesField = fieldOfType(RenderSetup.class, Map.class);
         Map<String, ?> textures = (Map<String, ?>)texturesField.get(src);
         //#if MC >= 26.4
         //$$ // 26.4 keeps a pipeline per OIT stage (a Function), not one RenderPipeline. The space before
         //$$ // .builder keeps the port's RenderSetup.builder -> nonOitBuilder rename away from this line.
         //$$ RenderSetupBuilder builder = RenderSetup .builder((java.util.function.Function<net.minecraft.client.renderer.oit.OitStage, RenderPipeline>)fieldOfType(RenderSetup.class, java.util.function.Function.class).get(src));
         //#else
         RenderSetupBuilder builder = RenderSetup.builder((RenderPipeline)fieldOfType(RenderSetup.class, RenderPipeline.class).get(src));
         //#endif
         boolean swapped = false;

         for (Entry<String, ?> e : textures.entrySet()) {
            Identifier location = (Identifier)valueOfType(e.getValue(), Identifier.class);
            Supplier<GpuSampler> sampler = (Supplier<GpuSampler>)valueOfType(e.getValue(), Supplier.class);
            Identifier to = GLINT_ARMOR.equals(location)
               ? ARMOR[kind]
               : (GLINT_ITEM.equals(location) ? ITEM[kind] : (foreignGlint(location) ? (location.getPath().contains("armor") || location.getPath().contains("entity") ? ARMOR[kind] : ITEM[kind]) : location));
            swapped |= to != location;
            if (sampler == null) {
               builder.withTexture(e.getKey(), to);
            } else {
               builder.withTexture(e.getKey(), to, sampler);
            }
         }

         if (!swapped) {
            return original;
         } else {
            RenderSetup copy = builder.createRenderSetup();

            for (Field f : RenderSetup.class.getDeclaredFields()) {
               if (!Modifier.isStatic(f.getModifiers()) && !f.equals(texturesField)) {
                  f.setAccessible(true);
                  Object want = f.get(src);
                  if (!java.util.Objects.equals(want, f.get(copy))) {
                     f.set(copy, want);
                  }
               }
            }

            return RenderTypeAccessor.astra$create("astrax_" + NAME[kind] + "_glint", copy);
         }
      } catch (RuntimeException | ReflectiveOperationException var12) {
         LOGGER.warn("[Astra] Eigener Glint nicht moeglich, bleibt beim normalen Glint: {}", var12.toString());
         failed = true;
         return original;
      }
   }

   /** A glint texture of another mod (OneClient / its animation mods use their own copies): swapped like the normal one. */
   private static boolean foreignGlint(Identifier location) {
      return location != null && location.getPath().contains("glint") && !location.getNamespace().equals("astrax");
   }

   private static Field fieldOfType(Class<?> owner, Class<?> type) throws NoSuchFieldException {
      for (Field f : owner.getDeclaredFields()) {
         if (!Modifier.isStatic(f.getModifiers()) && type.isAssignableFrom(f.getType())) {
            f.setAccessible(true);
            return f;
         }
      }

      throw new NoSuchFieldException(owner.getSimpleName() + " " + type.getSimpleName());
   }

   private static Object valueOfType(Object owner, Class<?> type) throws ReflectiveOperationException {
      for (Field f : owner.getClass().getDeclaredFields()) {
         if (!Modifier.isStatic(f.getModifiers()) && type.isAssignableFrom(f.getType())) {
            f.setAccessible(true);
            return f.get(owner);
         }
      }

      return null;
   }

   private BlastGlint() {
   }

   static {
      for (int k = 1; k < 3; k++) {
         ARMOR[k] = Identifier.fromNamespaceAndPath("astrax", "textures/" + NAME[k] + "_glint_armor.png");
         ITEM[k] = Identifier.fromNamespaceAndPath("astrax", "textures/" + NAME[k] + "_glint_item.png");
      }

      GLINT_ARMOR = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_armor.png");
      GLINT_ITEM = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_item.png");
      BLUR = Pattern.compile("\"blur\"\\s*:\\s*true");
      loaded = new String[]{"", "", ""};
      ready = new boolean[3];
      COPIES = new Map[]{null, new IdentityHashMap(), new IdentityHashMap()};
      MARKED = new Set[]{null, Collections.newSetFromMap(new WeakHashMap()), Collections.newSetFromMap(new WeakHashMap())};
   }

   public interface Marked {
      int astra$glintKind();

      void astra$setGlintKind(int var1);
   }
}
