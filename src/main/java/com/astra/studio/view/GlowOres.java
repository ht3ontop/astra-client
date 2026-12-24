package com.astra.studio.view;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.imageio.ImageIO;
import com.astra.studio.access.AccessControl;
import com.astra.studio.access.Vault;
import com.astra.studio.config.ModConfig;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GlowOres {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   public static final String PACK_PREFIX = "astra_glowores_";
   private static final String GLOW = "block/glow/";
   public static final List<GlowOres.Kind> KINDS = List.of(
      new GlowOres.Kind("coal", "Coal", "Kohle", "coal_ore", "deepslate_coal_ore"),
      new GlowOres.Kind("copper", "Copper", "Kupfer", "copper_ore", "deepslate_copper_ore"),
      new GlowOres.Kind("iron", "Iron", "Eisen", "iron_ore", "deepslate_iron_ore"),
      new GlowOres.Kind("gold", "Gold", "Gold", "gold_ore", "deepslate_gold_ore"),
      new GlowOres.Kind("redstone", "Redstone", "Redstone", "redstone_ore", "deepslate_redstone_ore"),
      new GlowOres.Kind("lapis", "Lapis", "Lapis", "lapis_ore", "deepslate_lapis_ore"),
      new GlowOres.Kind("diamond", "Diamond", "Diamant", "diamond_ore", "deepslate_diamond_ore"),
      new GlowOres.Kind("emerald", "Emerald", "Smaragd", "emerald_ore", "deepslate_emerald_ore"),
      new GlowOres.Kind("nether_gold", "Nether gold", "Nether-Gold", "nether_gold_ore"),
      new GlowOres.Kind("quartz", "Quartz", "Quarz", "nether_quartz_ore"),
      new GlowOres.Kind("ancient_debris", "Ancient Debris", "Ancient Debris", "ancient_debris_side", "ancient_debris_top")
   );
   public static final String[] LEVEL_NAMES_EN = new String[]{"Weak", "Medium", "Strong", "Max"};
   public static final String[] LEVEL_NAMES_DE = new String[]{"Schwach", "Mittel", "Stark", "Maximal"};
   private static volatile String builtKey;

   public static boolean active() {
      return ModConfig.get().glowOres && AccessControl.isAllowed();
   }

   public static String packId(int level) {
      return "astrax:astra_glowores_" + level;
   }

   public static boolean isGlowPack(String id) {
      return id.startsWith("astrax:astra_glowores_");
   }

   public static Block[] blocks() {
      return new Block[]{
         Blocks.COAL_ORE,
         Blocks.DEEPSLATE_COAL_ORE,
         Blocks.COPPER_ORE,
         Blocks.DEEPSLATE_COPPER_ORE,
         Blocks.IRON_ORE,
         Blocks.DEEPSLATE_IRON_ORE,
         Blocks.GOLD_ORE,
         Blocks.DEEPSLATE_GOLD_ORE,
         Blocks.REDSTONE_ORE,
         Blocks.DEEPSLATE_REDSTONE_ORE,
         Blocks.LAPIS_ORE,
         Blocks.DEEPSLATE_LAPIS_ORE,
         Blocks.DIAMOND_ORE,
         Blocks.DEEPSLATE_DIAMOND_ORE,
         Blocks.EMERALD_ORE,
         Blocks.DEEPSLATE_EMERALD_ORE,
         Blocks.NETHER_GOLD_ORE,
         Blocks.NETHER_QUARTZ_ORE,
         Blocks.ANCIENT_DEBRIS
      };
   }

   public static boolean sync(Minecraft mc) {
      PackRepository repo = mc.getResourcePackRepository();
      String want = active() ? packId(ModConfig.get().glowOreLevel) : null;
      List<String> ids = new ArrayList<>(repo.getSelectedIds());
      List<String> on = ids.stream().filter(GlowOres::isGlowPack).toList();
      if (want == null ? !on.isEmpty() : !on.equals(List.of(want))) {
         if (want != null && !repo.getAvailableIds().contains(want)) {
            return false;
         } else {
            ids.removeIf(GlowOres::isGlowPack);
            if (want != null) {
               ids.add(want);
            }

            repo.setSelected(ids);
            mc.options.updateResourcePacks(repo);
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean apply(Minecraft mc) {
      if (sync(mc)) {
         return true;
      } else if (!needsReload()) {
         return false;
      } else {
         mc.reloadResourcePacks();
         return true;
      }
   }

   public static boolean pending(Minecraft mc) {
      if (!active()) {
         return false;
      } else {
         List<String> on = mc.getResourcePackRepository().getSelectedIds().stream().filter(GlowOres::isGlowPack).toList();
         return !on.equals(List.of(packId(ModConfig.get().glowOreLevel))) || needsReload();
      }
   }

   private static String key() {
      ModConfig c = ModConfig.get();
      if (!active()) {
         return "off";
      } else {
         List<String> off = new ArrayList<>(c.glowOreOff);
         off.sort(null);
         return c.glowOreLevel + "|" + off;
      }
   }

   public static boolean needsReload() {
      String built = builtKey;
      return active() && built != null && !built.equals(key());
   }

   private static GlowOres.Kind kindOf(String texture) {
      for (GlowOres.Kind k : KINDS) {
         if (Arrays.asList(k.textures()).contains(texture)) {
            return k;
         }
      }

      return null;
   }

   private static String baseOf(String texture) {
      if (texture.startsWith("ancient_debris")) {
         return null;
      } else if (texture.startsWith("deepslate_")) {
         return "deepslate";
      } else {
         return texture.startsWith("nether_") ? "netherrack" : "stone";
      }
   }

   public static void onSpriteLoaded(Identifier name, NativeImage image) {
      if (name.getNamespace().equals("astrax") && name.getPath().startsWith("block/glow/")) {
         builtKey = key();
         String texture = name.getPath().substring("block/glow/".length());
         int w = image.getWidth();
         int h = image.getHeight();

         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               image.setPixel(x, y, 0);
            }
         }

         GlowOres.Kind kind = kindOf(texture);
         if (active() && kind != null && !ModConfig.get().glowOreOff.contains(kind.key())) {
            try {
               fill(texture, image);
               if (texture.startsWith("ancient_debris") && AncientColor.active()) {
                  ModConfig c = ModConfig.get();
                  AncientColor.recolor(image, c.ancientColor, c.ancientStrength);
               }
            } catch (Exception var7) {
               LOGGER.warn("Leuchtende Erze: {} nicht berechnet: {}", texture, var7.toString());
            }
         }
      }
   }

   private static void fill(String texture, NativeImage out) throws Exception {
      ResourceManager rm = Minecraft.getInstance().getResourceManager();
      Optional<Resource> res = rm.getResource(Identifier.withDefaultNamespace("textures/block/" + texture + ".png"));
      if (!res.isEmpty()) {
         BufferedImage ore;
         try (InputStream in = res.get().open()) {
            ore = ImageIO.read(in);
         }

         if (ore != null) {
            String baseName = baseOf(texture);
            BufferedImage base = baseName == null ? null : readBase(res.get(), baseName);
            int size = out.getWidth();
            int frame = Math.min(ore.getWidth(), ore.getHeight());
            int[] argb = new int[size * size];

            for (int y = 0; y < size; y++) {
               for (int x = 0; x < size; x++) {
                  argb[y * size + x] = ore.getRGB(x * frame / size, y * frame / size);
               }
            }

            boolean[] glow = new boolean[argb.length];
            if (base == null) {
               for (int i = 0; i < argb.length; i++) {
                  glow[i] = argb[i] >>> 24 >= 26;
               }
            } else {
               int bf = Math.min(base.getWidth(), base.getHeight());
               int count = 0;
               int visible = 0;

               for (int y = 0; y < size; y++) {
                  for (int x = 0; x < size; x++) {
                     int i = y * size + x;
                     if (argb[i] >>> 24 >= 26) {
                        visible++;
                        glow[i] = dist(argb[i], base.getRGB(x * bf / size, y * bf / size)) > 40.0;
                        if (glow[i]) {
                           count++;
                        }
                     }
                  }
               }

               if (visible > 0 && count > visible * 0.5) {
                  byMedian(argb, glow);
               }
            }

            for (int y = 0; y < size; y++) {
               for (int xx = 0; xx < size; xx++) {
                  int i = y * size + xx;
                  out.setPixel(xx, y, glow[i] ? 0xFF000000 | argb[i] & 16777215 : 0);
               }
            }
         }
      }
   }

   private static BufferedImage readBase(Resource oreRes, String baseName) {
      Identifier id = Identifier.withDefaultNamespace("textures/block/" + baseName + ".png");

      try {
         PackResources pack = oreRes.source();
         IoSupplier<InputStream> same = pack == null ? null : pack.getResource(PackType.CLIENT_RESOURCES, id);
         if (same != null) {
            InputStream raw = (InputStream)same.get();

            try (InputStream in = pack.packId().contains("astrax") ? Vault.wrap(raw) : raw) {
               BufferedImage img = ImageIO.read(in);
               if (img != null) {
                  return img;
               }
            }
         }

         Optional<Resource> active = Minecraft.getInstance().getResourceManager().getResource(id);
         if (active.isEmpty()) {
            return null;
         } else {
            BufferedImage var16;
            try (InputStream inx = active.get().open()) {
               var16 = ImageIO.read(inx);
            }

            return var16;
         }
      } catch (Exception var13) {
         return null;
      }
   }

   private static void byMedian(int[] argb, boolean[] glow) {
      List<int[]> rgb = new ArrayList<>();

      for (int p : argb) {
         if (p >>> 24 >= 26) {
            rgb.add(new int[]{p >> 16 & 0xFF, p >> 8 & 0xFF, p & 0xFF});
         }
      }

      int[] median = new int[3];

      for (int ch = 0; ch < 3; ch++) {
         int c = ch;
         int[] v = rgb.stream().mapToInt(a -> a[c]).sorted().toArray();
         median[ch] = v[v.length / 2];
      }

      int m = 0xFF000000 | median[0] << 16 | median[1] << 8 | median[2];
      double[] d = new double[argb.length];
      List<Double> visible = new ArrayList<>();

      for (int i = 0; i < argb.length; i++) {
         if (argb[i] >>> 24 >= 26) {
            d[i] = dist(argb[i], m);
            visible.add(d[i]);
         }
      }

      visible.sort(null);
      double threshold = Math.max(50.0, 2.0 * visible.get(visible.size() / 2));

      for (int ix = 0; ix < argb.length; ix++) {
         glow[ix] = argb[ix] >>> 24 >= 26 && d[ix] > threshold;
      }
   }

   private static double dist(int a, int b) {
      int dr = (a >> 16 & 0xFF) - (b >> 16 & 0xFF);
      int dg = (a >> 8 & 0xFF) - (b >> 8 & 0xFF);
      int db = (a & 0xFF) - (b & 0xFF);
      return Math.sqrt(dr * dr + dg * dg + db * db);
   }

   private GlowOres() {
   }

   public record Kind(String key, String en, String de, String... textures) {
   }
}
