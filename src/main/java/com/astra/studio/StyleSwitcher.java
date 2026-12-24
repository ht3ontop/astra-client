package com.astra.studio;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import com.astra.studio.config.ModConfig;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.view.GlowOres;
import com.astra.studio.view.SkyPacks;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import org.slf4j.LoggerFactory;

public final class StyleSwitcher {
   private static final Map<StyleCatalog.Category, String[]> MARKERS = new EnumMap<>(StyleCatalog.Category.class);
   private static final Set<StyleCatalog.Category> TOUCHED;

   public static String packId(StyleCatalog.Style style) {
      return style.imported() ? "file/astra_" + style.packName() : "astrax:" + style.packName();
   }

   public static String idFor(String packName) {
      return PackImporter.isImported(packName) ? "file/astra_" + packName : "astrax:" + packName;
   }

   public static String packNameOf(String id) {
      return id.startsWith("file/astra_") ? id.substring("file/astra_".length()) : id.substring(id.indexOf(58) + 1);
   }

   public static boolean isOurs(String id) {
      if (id.equals("astrax:astra_antileak")) {
         return false;
      } else {
         return GlowOres.isGlowPack(id) ? false : id.startsWith("astrax:") || id.startsWith("file/astra_");
      }
   }

   public static boolean isActive(Minecraft client, StyleCatalog.Style style) {
      if (AstraBridge.isAstra(style)) {
         return AstraBridge.isActive(style);
      }

      if (builtInSky(style)) {
         return style.packName().equals(SkyPacks.selected());
      } else {
         PackRepository manager = client.getResourcePackRepository();
         String wanted = packId(style);

         for (String id : manager.getSelectedIds()) {
            if (id.equals(wanted) || !style.imported() && id.endsWith(":" + style.packName())) {
               return true;
            }
         }

         return false;
      }
   }

   static boolean belongsToCategory(String id, StyleCatalog.Category category) {
      String[] m = MARKERS.get(category);
      return id.contains("astrax") && id.contains(m[0]) || id.startsWith(m[1]);
   }

   private static void reloadIfUnknown(PackRepository manager, Iterable<String> wanted) {
      for (String id : wanted) {
         if (!manager.getAvailableIds().contains(id)) {
            manager.reload();
            return;
         }
      }
   }

   private static boolean builtInSky(StyleCatalog.Style style) {
      return SkyPacks.ENABLED && style.category() == StyleCatalog.Category.SKY && !style.imported();
   }

   static StyleCatalog.Category categoryOf(String id) {
      for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
         if (belongsToCategory(id, c)) {
            return c;
         }
      }

      return null;
   }

   public static String activeIn(Minecraft client, StyleCatalog.Category category) {
      if (category == StyleCatalog.Category.SKY && SkyPacks.ENABLED) {
         String sky = SkyPacks.selected();
         if (sky != null && !sky.isEmpty()) {
            return sky;
         }
      }

      String found = "";

      for (String id : client.getResourcePackRepository().getSelectedIds()) {
         if (belongsToCategory(id, category)) {
            found = packNameOf(id);
         }
      }

      return found.isEmpty() ? AstraBridge.activeIn(category) : found;
   }

   public static void select(Minecraft client, StyleCatalog.Category category, StyleCatalog.Style style) {
      TOUCHED.add(category);
      PackRepository manager = client.getResourcePackRepository();
      if (category == StyleCatalog.Category.SKY && SkyPacks.ENABLED) {
         boolean ownSky = style == null || !style.imported();
         SkyPacks.select(ownSky && style != null ? style.packName() : null);
         if (ownSky) {
            List<String> ids = new ArrayList<>(manager.getSelectedIds());
            if (ids.removeIf(id -> belongsToCategory(id, category))) {
               manager.setSelected(ids);
               client.options.updateResourcePacks(manager);
            }

            remember(client);
            return;
         }
      }

      if (AstraBridge.isAstra(style) || !AstraBridge.activeIn(category).isEmpty()) {
         AstraBridge.apply(java.util.Map.of(category, style == null ? "" : style.packName()));
      }

      if (AstraBridge.isAstra(style)) {
         List<String> keep = new ArrayList<>(manager.getSelectedIds());
         if (keep.removeIf(id -> belongsToCategory(id, category))) {
            manager.setSelected(keep);
            client.options.updateResourcePacks(manager);
         }

         remember(client);
         return;
      }

      reloadIfUnknown(manager, style == null ? List.of() : List.of(packId(style)));
      List<String> ids = new ArrayList<>(manager.getSelectedIds());
      ids.removeIf(id -> belongsToCategory(id, category));
      if (style != null) {
         ids.add(packId(style));
      }

      manager.setSelected(ids);
      client.options.updateResourcePacks(manager);
      remember(client);
   }

   public static void applySelection(Minecraft client, Map<StyleCatalog.Category, String> selection) {
      selection = AstraBridge.applyAndRemove(selection);
      if (!selection.isEmpty()) {
         TOUCHED.addAll(selection.keySet());
         String sky = SkyPacks.ENABLED ? selection.get(StyleCatalog.Category.SKY) : null;
         if (sky != null && !PackImporter.isImported(sky)) {
            SkyPacks.select(sky);
            selection = new EnumMap<>(selection);
            selection.put(StyleCatalog.Category.SKY, "");
         } else if (sky != null) {
            SkyPacks.select(null);
         }

         PackRepository manager = client.getResourcePackRepository();
         List<String> wanted = new ArrayList<>();

         for (String name : selection.values()) {
            if (!name.isEmpty()) {
               wanted.add(idFor(name));
            }
         }

         reloadIfUnknown(manager, wanted);
         List<String> ids = new ArrayList<>(manager.getSelectedIds());

         for (Entry<StyleCatalog.Category, String> e : selection.entrySet()) {
            ids.removeIf(id -> belongsToCategory(id, e.getKey()));
            if (!e.getValue().isEmpty()) {
               ids.add(idFor(e.getValue()));
            }
         }

         ids.removeIf(id -> isOurs(id) && !manager.getAvailableIds().contains(id));
         manager.setSelected(ids);
         client.options.updateResourcePacks(manager);
         remember(client);
      }
   }

   public static Set<String> previewSelection(Minecraft client, Map<StyleCatalog.Category, String> selection) {
      Set<String> ids = new HashSet<>(client.getResourcePackRepository().getSelectedIds());
      if (SkyPacks.packId() != null) {
         ids.add(SkyPacks.packId());
      }

      for (Entry<StyleCatalog.Category, String> e : selection.entrySet()) {
         ids.removeIf(id -> belongsToCategory(id, e.getKey()));
         if (!e.getValue().isEmpty()) {
            ids.add(idFor(e.getValue()));
         }
      }

      return ids;
   }

   public static Set<String> displaySelection(Minecraft client, Map<StyleCatalog.Category, String> selection) {
      Set<String> ids = previewSelection(client, selection);
      if (SkyPacks.nightNow()) {
         ids.removeIf(SkyPacks::isBuiltIn);
         String night = SkyPacks.choiceNow();
         if (night != null) {
            ids.add("astrax:" + night);
         }
      }

      return ids;
   }

   public static List<String> activePackIds(Minecraft client) {
      List<String> out = activeResourcePackIds(client);
      if (SkyPacks.packId() != null) {
         out.add(SkyPacks.packId());
      }

      return out;
   }

   private static List<String> activeResourcePackIds(Minecraft client) {
      List<String> out = new ArrayList<>();

      for (String id : client.getResourcePackRepository().getSelectedIds()) {
         if (isOurs(id)) {
            out.add(id);
         }
      }

      return out;
   }

   public static void applyPackIds(Minecraft client, List<String> packIds) {
      TOUCHED.addAll(EnumSet.allOf(StyleCatalog.Category.class));
      applyPackIdsQuiet(client, packIds);
   }

   public static void switchOffForBan(Minecraft client) {
      SkyPacks.select(null);
      PackRepository manager = client.getResourcePackRepository();
      List<String> ids = new ArrayList<>(manager.getSelectedIds());
      if (ids.removeIf(StyleSwitcher::isOurs)) {
         manager.setSelected(ids);
         client.options.updateResourcePacks(manager);
      }
   }

   private static void applyPackIdsQuiet(Minecraft client, List<String> packIds) {
      String sky = null;

      for (String id : packIds) {
         if (SkyPacks.isBuiltIn(id)) {
            sky = packNameOf(id);
         }
      }

      SkyPacks.select(sky);
      packIds = packIds.stream().filter(idx -> !SkyPacks.isBuiltIn(idx)).toList();
      PackRepository manager = client.getResourcePackRepository();
      reloadIfUnknown(manager, packIds);
      List<String> ids = new ArrayList<>(manager.getSelectedIds());
      ids.removeIf(StyleSwitcher::isOurs);

      for (String idx : packIds) {
         if (manager.getAvailableIds().contains(idx)) {
            ids.add(idx);
         }
      }

      manager.setSelected(ids);
      client.options.updateResourcePacks(manager);
      remember(client);
   }

   private static void remember(Minecraft client) {
      List<String> active = activePackIds(client);
      if (ModConfig.get().shareSettings) {
         active = keepForeign(client, active);
      }

      if (!active.equals(ModConfig.get().activeStyles)) {
         ModConfig.get().saveActiveStylesOnly(active);
      }
   }

   private static List<String> keepForeign(Minecraft client, List<String> active) {
      Set<String> available = new HashSet<>(client.getResourcePackRepository().getAvailableIds());
      List<String> out = new ArrayList<>(active);

      for (String id : ModConfig.get().activeStyles) {
         if (!out.contains(id) && !SkyPacks.isBuiltIn(id) && !available.contains(id)) {
            StyleCatalog.Category cat = categoryOf(id);
            if (cat != null && !TOUCHED.contains(cat) && !out.stream().anyMatch(a -> belongsToCategory(a, cat))) {
               out.add(id);
            }
         }
      }

      return out;
   }

   public static void restoreRemembered(Minecraft client) {
      String glint = GlintColor.takeUpgraded();
      restoreSaved(client);
      if (glint != null && !glint.equals("vanilla") && activeIn(client, StyleCatalog.Category.GLINT).isEmpty()) {
         List<String> ids = activePackIds(client);
         ids.add(idFor(glint));
         applyPackIdsQuiet(client, ids);
      }

      if (!ModConfig.get().appleSplitDone) {
         migrateAppleSplit(client);
      }
   }

   private static void migrateAppleSplit(Minecraft client) {
      List<String> active = activePackIds(client);
      List<String> withEnchanted = withEnchantedApple(active);
      if (!withEnchanted.equals(active)) {
         LoggerFactory.getLogger("Astra").info("Goldaepfel geteilt: verzauberter Apfel bekommt {}", withEnchanted);
         applyPackIdsQuiet(client, withEnchanted);
      }

      ModConfig.get().profiles.replaceAll((slot, ids) -> withEnchantedApple((List<String>)ids));
      ModConfig.get().saveAppleSplitDone();
   }

   static List<String> withEnchantedApple(List<String> ids) {
      String prefix = "astrax:";
      if (ids.stream().anyMatch(idx -> belongsToCategory(idx, StyleCatalog.Category.EGAPPLE))) {
         return ids;
      } else {
         List<String> out = new ArrayList<>(ids);

         for (int i = 0; i < out.size(); i++) {
            String id = out.get(i);
            if (id.startsWith(prefix + StyleCatalog.Category.GAPPLE.id + "_")) {
               String styleId = id.substring((prefix + StyleCatalog.Category.GAPPLE.id + "_").length());

               for (StyleCatalog.Style s : StyleCatalog.of(StyleCatalog.Category.EGAPPLE)) {
                  if (!s.imported() && s.id().equals(styleId)) {
                     out.add(i + 1, packId(s));
                     return out;
                  }
               }
            }
         }

         return ids;
      }
   }

   private static void restoreSaved(Minecraft client) {
      List<String> saved = ModConfig.get().activeStyles;
      if (SkyPacks.selected() == null) {
         for (String id : saved) {
            if (SkyPacks.isBuiltIn(id)) {
               SkyPacks.select(packNameOf(id));
            }
         }
      }

      if (ModConfig.get().shareSettings && !sameAsSaved(client, saved)) {
         LoggerFactory.getLogger("Astra").info("Geteilte Einstellungen: Styles aus dem anderen Launcher werden eingeschaltet");
         applyPackIdsQuiet(client, new ArrayList<>(saved));
      } else {
         boolean savedPacks = saved.stream().anyMatch(idx -> !SkyPacks.isBuiltIn(idx));
         if (activeResourcePackIds(client).isEmpty() && savedPacks) {
            applyPackIdsQuiet(client, new ArrayList<>(saved));
         } else {
            remember(client);
         }
      }
   }

   private static boolean sameAsSaved(Minecraft client, List<String> saved) {
      Set<String> available = new HashSet<>(client.getResourcePackRepository().getAvailableIds());
      Set<String> wanted = new HashSet<>();

      for (String id : saved) {
         if (SkyPacks.isBuiltIn(id) || available.contains(id)) {
            wanted.add(id);
         }
      }

      return wanted.equals(new HashSet<>(activePackIds(client)));
   }

   public static void applySaved(Minecraft client) {
      if (!sameAsSaved(client, ModConfig.get().activeStyles)) {
         applyPackIdsQuiet(client, new ArrayList<>(ModConfig.get().activeStyles));
      }
   }

   private StyleSwitcher() {
   }

   static {
      for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
         MARKERS.put(c, new String[]{":" + c.id + "_", "file/astra_" + c.id + "_"});
      }

      TOUCHED = EnumSet.noneOf(StyleCatalog.Category.class);
   }
}
