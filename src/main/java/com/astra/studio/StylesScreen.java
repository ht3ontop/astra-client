package com.astra.studio;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Path2D.Double;
import java.awt.image.BufferedImage;
import java.lang.invoke.StringConcatFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Supplier;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.fun.AutoMatch;
import com.astra.studio.fun.StyleColors;
import com.astra.studio.importer.AutoImport;
import com.astra.studio.katana.KatanaTint;
import com.astra.studio.perf.FpsCheck;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.sound.OwnSounds;
import com.astra.studio.sound.SoundCatalog;
import com.astra.studio.sound.SoundStyles;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.HubCards;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.AncientColor;
import com.astra.studio.view.AntiLeak;
import com.astra.studio.view.GlowOres;
import com.astra.studio.view.SkyPacks;
import com.astra.studio.view.SnowColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

public class StylesScreen extends ScaledScreen {
   private static final StyleCatalog.Category[] CATEGORIES = Arrays.stream(StyleCatalog.Category.values())
      .filter(c -> !StyleCatalog.of(c).isEmpty() || c == StyleCatalog.Category.SNOW)
      .toArray(StyleCatalog.Category[]::new);
   private static final List<StylesScreen.Bundle> BUNDLES = List.of(
      new StylesScreen.Bundle(
         "Blocks", "Blöcke", EnumSet.of(StyleCatalog.Category.GRASS, StyleCatalog.Category.STONE, StyleCatalog.Category.DEEPSLATE, StyleCatalog.Category.SNOW)
      ),
      new StylesScreen.Bundle("Golden Apples", "Goldäpfel", EnumSet.of(StyleCatalog.Category.GAPPLE, StyleCatalog.Category.EGAPPLE)),
      new StylesScreen.Bundle("Swords", "Schwerter", EnumSet.of(StyleCatalog.Category.NETHERITE_SWORD, StyleCatalog.Category.DIAMOND_SWORD)),
      new StylesScreen.Bundle("Axes", "Äxte", EnumSet.of(StyleCatalog.Category.NETHERITE_AXE, StyleCatalog.Category.DIAMOND_AXE)),
      new StylesScreen.Bundle("Pickaxes", "Spitzhacken", EnumSet.of(StyleCatalog.Category.NETHERITE_PICKAXE, StyleCatalog.Category.DIAMOND_PICKAXE)),
      new StylesScreen.Bundle("Shovels", "Schaufeln", EnumSet.of(StyleCatalog.Category.NETHERITE_SHOVEL, StyleCatalog.Category.DIAMOND_SHOVEL)),
      new StylesScreen.Bundle("Bows & Crossbows", "Bögen & Armbrüste", EnumSet.of(StyleCatalog.Category.BOW, StyleCatalog.Category.CROSSBOW)),
      new StylesScreen.Bundle(
         "Armor", "Rüstung", EnumSet.of(StyleCatalog.Category.NETHERITE_ARMOR, StyleCatalog.Category.DIAMOND_ARMOR, StyleCatalog.Category.ARMOR)
      ),
      new StylesScreen.Bundle("Elytra & Rockets", "Elytra & Raketen", EnumSet.of(StyleCatalog.Category.ELYTRA, StyleCatalog.Category.FIREWORK)),
      new StylesScreen.Bundle(
         "Textures",
         "Texturen",
         EnumSet.of(
            StyleCatalog.Category.ORE, StyleCatalog.Category.PARTICLE, StyleCatalog.Category.ARROW, StyleCatalog.Category.LIQUID, StyleCatalog.Category.POTION
         )
      )
   );
   private static final StyleCatalog.Category[][] GROUPS = buildGroups();
   private static final int GAP = 6;
   private static final int SECTION_H = 18;
   private static final int HEADER = 30;
   private static final int DOCK_MARGIN = 10;
   private static final int DOCK_SNAP = 6;
   private static final int TITLE_H = 20;
   private static final int TITLE_ARCHIVE_W = 84;
   private static final int TITLE_NAME_MIN = 56;
   private static final int STAR = -14020;
   private static StyleCatalog.Category lastCategory = StyleCatalog.Category.CRYSTAL;
   private static final Map<StyleCatalog.Category, Float> LAST_SCROLL = new EnumMap<>(StyleCatalog.Category.class);
   private final Screen parent;
   private StyleCatalog.Category category;
   private String query;
   private EditBox search;
   private EditBox hubSearch;
   private static String hubQuery = "";
   private final Map<StyleCatalog.Category, String> pending = new EnumMap<>(StyleCatalog.Category.class);
   private final List<StylesScreen.OptionBar> optionBars = new ArrayList<>();
   private final CategoryOptions options = new CategoryOptions();
   private final List<StylesScreen.Card> entries = new ArrayList<>();
   private final List<StylesScreen.Section> sections = new ArrayList<>();
   private int recentY = -1;
   private int recentCount;
   private int hideX1 = -1;
   private int hideX2;
   private int hideY;
   private static final int RECENT_MAX = 5;
   private final List<StyleCatalog.Category> pickedOrder = new ArrayList<>();
   private int contentH;
   private float scroll;
   private float scrollTarget;
   private float dockScroll;
   private float dockScrollTarget;
   private long lastFrame;
   private final Map<String, Float> cardHover = new HashMap<>();
   private final float[] categoryHover = new float[GROUPS.length];
   private static int[] categoryCounts;
   private int[] picker;
   private float doneHover;
   private float prevHover;
   private float nextHover;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int dockX1;
   private int dockY1;
   private int dockX2;
   private int dockY2;
   private int dCell;
   private int dGap;
   private int dItemW;
   private int dItemH;
   private boolean dVertical;
   private boolean dFree;
   private boolean editingDock;
   private boolean draggingDock;
   private double dockGrabX;
   private double dockGrabY;
   private int dockGuideX = -1;
   private int dockGuideY = -1;
   private int editX1;
   private int editY1;
   private int editX2;
   private int editY2;
   private final List<StylesScreen.HubHot> editHots = new ArrayList<>();
   private int titleY;
   private int prevX1;
   private int nextX1;
   private int gx1;
   private int gy1;
   private int gx2;
   private int gy2;
   private int cols;
   private int cardW;
   private int cardH;
   private int searchX;
   private int searchY;
   private int searchW;
   private int doneX1;
   private int doneY1;
   private int doneX2;
   private int doneY2;
   private int setY1;
   private static boolean favorites;
   private static boolean archiveView;
   private int archX1 = -1;
   private int archX2 = -1;
   private int archiveCount;
   private float archHover;
   private int testHoverIndex = -1;
   private int favX1;
   private int favX2;
   private int favW;
   private float favHover;
   private int cosX1;
   private int cosX2;
   private float cosHover;
   private int plusX1;
   private float plusHover;
   private boolean hubOpen;
   private float hubScroll;
   /** Smooth scrolling of the hub: what is drawn glides after hubScroll (clicks are made from the drawn place). */
   private final com.astra.gui.Glide hubGlide = new com.astra.gui.Glide();

   private int hubDrawn() {
      return this.hubGlide.follow(Math.round(this.hubScroll));
   }
   private String hubSection;
   private int hubX1;
   private int hubY1;
   private int hubX2;
   private int hubY2;
   private static final List<String> HUB_ORDER = List.of("Texture Settings", "Cosmetics", "PvP", "Gameplay", "Sounds", "Items", "Minecraft GUI", "Astra Menu");
   private boolean hubMore;
   private final List<StylesScreen.HubHot> hubHots = new ArrayList<>();
   private StylesScreen.Suggest suggest;
   private int suggestReq;
   private final List<StylesScreen.HubHot> suggestHots = new ArrayList<>();
   private static final int SUGGEST_H = 62;
   private int lastMouseX;
   private int lastMouseY;
   private String searchedFor;
   private List<StylesScreen.HubSection> searchResult;
   private static final int SWATCH = 16;
   private static final int SWATCH_GAP = 4;
   private static final int PICKER_COLS = 5;
   private int countLeft;
   private int countRight;
   private static Identifier cosmeticsIcon;
   static boolean drawAllForTest;

   private static StyleCatalog.Category[][] buildGroups() {
      List<StyleCatalog.Category[]> groups = new ArrayList<>();
      Set<StylesScreen.Bundle> added = new HashSet<>();

      for (StyleCatalog.Category c : CATEGORIES) {
         StylesScreen.Bundle b = bundleOf(c);
         if (b == null) {
            groups.add(new StyleCatalog.Category[]{c});
         } else if (added.add(b)) {
            groups.add(Arrays.stream(CATEGORIES).filter(b.cats()::contains).toArray(StyleCatalog.Category[]::new));
         }
      }

      return groups.toArray(new StyleCatalog.Category[0][]);
   }

   private static StylesScreen.Bundle bundleOf(StyleCatalog.Category c) {
      for (StylesScreen.Bundle b : BUNDLES) {
         if (b.cats().contains(c)) {
            return b;
         }
      }

      return null;
   }

   private static int indexOf(StyleCatalog.Category c) {
      for (int i = 0; i < GROUPS.length; i++) {
         for (StyleCatalog.Category g : GROUPS[i]) {
            if (g == c) {
               return i;
            }
         }
      }

      return 0;
   }

   private static StyleCatalog.Category[] groupOf(StyleCatalog.Category c) {
      return GROUPS[indexOf(c)];
   }

   private static String groupName(StyleCatalog.Category[] group) {
      StylesScreen.Bundle b = group.length > 1 ? bundleOf(group[0]) : null;
      return b != null ? Lang.t(b.en(), b.de()) : Lang.category(group[0]);
   }

   private static boolean dTitle() {
      return "title".equals(ModConfig.get().dockMode);
   }

   public StylesScreen(Screen parent) {
      this(parent, lastCategory, "");
   }

   StylesScreen(Screen parent, StyleCatalog.Category category, String query) {
      super(Component.literal("Astra"));
      this.parent = parent;
      this.category = groupOf(category)[0];
      this.query = query;
      this.scroll = this.scrollTarget = LAST_SCROLL.getOrDefault(category, 0.0F);
   }

   @Override
   protected void initScaled() {
      categoryCounts = null;
      this.layout();
      this.search = new EditBox(
         this.font, this.searchX + 15, this.searchY + 4, this.searchW - 19, 10, Component.literal(Lang.t("Search", "Suche"))
      );
      this.search.setBordered(false);
      this.search.setMaxLength(32);
      this.search.setTextColor(-920842);
      this.search.setHint(Component.literal(Lang.t("Search…", "Suchen…")).withColor(-10525067));
      this.search.setValue(this.query);
      this.search.setResponder(text -> {
         this.query = text;
         this.scroll = this.scrollTarget = 0.0F;
         this.rebuildEntries();
      });
      this.search.setVisible(this.searchW > 0);
      this.addRenderableWidget(this.search);
      this.hubSearch = new EditBox(
         this.font,
         this.searchX + 15,
         this.searchY + 4,
         this.searchW - 19,
         10,
         Component.literal(Lang.t("Search settings", "Einstellungen suchen"))
      );
      this.hubSearch.setBordered(false);
      this.hubSearch.setMaxLength(32);
      this.hubSearch.setTextColor(-920842);
      this.hubSearch.setHint(Component.literal(Lang.t("Search settings…", "Einstellungen suchen…")).withColor(-10525067));
      this.hubSearch.setValue(hubQuery);
      this.hubSearch.setResponder(text -> {
         hubQuery = text;
         this.hubScroll = 0.0F;
         this.hubGlide.jump(0);
      });
      this.hubSearch.setVisible(this.searchW > 0 && this.hubOpen);
      this.addRenderableWidget(this.hubSearch);
      this.rebuildEntries();
      this.revealDock(false);
   }

   @Override
   protected void onWindowMoved() {
      this.layout();
      this.picker = null;
      this.placeSearchFields();
   }

   private void placeSearchFields() {
      for (EditBox box : new EditBox[]{this.search, this.hubSearch}) {
         if (box != null) {
            box.setX(this.searchX + 15);
            box.setY(this.searchY + 4);
            box.setWidth(Math.max(1, this.searchW - 19));
         }
      }

      if (this.hubSearch != null) {
         this.hubSearch.setVisible(this.searchW > 0 && this.hubOpen);
      }
   }

   private void layout() {
      this.pw = Math.min(this.vw - 10, 880);
      this.ph = Math.min(this.vh - 10, 450);
      int[] pos = this.windowPos("styles", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      this.plusX1 = this.px + 10 + 6;
      ModConfig dc = ModConfig.get();
      this.dCell = dc.dockSize;
      this.dGap = dc.dockGap;
      this.dFree = "free".equals(dc.dockMode);
      this.dVertical = this.dFree ? dc.dockFreeVertical : "left".equals(dc.dockMode);
      this.dItemW = this.dCell + (this.dVertical && dc.dockNames ? 74 : 0);
      this.dItemH = this.dCell + (!this.dVertical && dc.dockNames ? 8 : 0);
      this.setY1 = this.py + 30 + 7;
      if (this.dFree) {
         int len = this.dockContent();
         int w = this.dVertical ? this.dItemW : Math.min(len, this.vw - 20);
         int h = this.dVertical ? Math.min(len, this.vh - 20) : this.dItemH;
         this.dockX1 = 10 + Math.round(dc.dockFreeX * Math.max(0, this.vw - 20 - w));
         this.dockY1 = 10 + Math.round(dc.dockFreeY * Math.max(0, this.vh - 20 - h));
         this.dockX2 = this.dockX1 + w;
         this.dockY2 = this.dockY1 + h;
         this.titleY = this.setY1;
      } else if (this.dVertical) {
         this.dockX1 = this.px + 12;
         this.dockX2 = this.dockX1 + this.dItemW;
         this.dockY1 = this.setY1 + 2;
         this.dockY2 = this.py + this.ph - 28;
         this.titleY = this.setY1;
      } else if (dTitle()) {
         this.titleY = this.setY1;
         int right = this.px + this.pw - 12 - 16 - 19 - 8 - 84;
         this.dockX2 = right;
         this.dockX1 = Math.max(this.px + 12 + 56, right - this.dockContent());
         this.dockY1 = this.titleY - 2;
         this.dockY2 = this.dockY1 + this.dItemH;
      } else {
         this.dockX1 = this.px + 12;
         this.dockX2 = this.px + this.pw - 12;
         this.dockY1 = this.setY1 + 2;
         this.dockY2 = this.dockY1 + this.dItemH;
         this.titleY = this.setY1 + this.dItemH + 11;
      }

      this.nextX1 = this.px + this.pw - 12 - 16;
      this.prevX1 = this.nextX1 - 19;
      this.gx1 = !this.dFree && this.dVertical ? this.dockX2 + 10 : this.px + 12;
      this.gx2 = this.px + this.pw - 10;
      this.gy1 = this.titleY + 20;
      this.gy2 = this.py + this.ph - 28;
      int usable = this.gx2 - this.gx1 - 6;
      this.cols = Math.max(1, (usable + 6) / 92);
      this.cardW = (usable - (this.cols - 1) * 6) / this.cols;
      this.cardH = Math.max(84, Math.min(124, this.cardW + 14));
      boolean showSearch = shown("search");
      boolean showFav = shown("favorites");
      boolean showCos = shown("cosmetics");
      this.searchW = showSearch ? Math.min(150, this.pw / 3) : 0;
      this.searchX = showSearch ? this.px + this.pw - 12 - this.searchW : this.px + this.pw - 6;
      this.searchY = this.py + 7;
      boolean roomForLabel = this.searchX - (this.px + 34 + 150) > 100;
      this.favW = showFav ? (roomForLabel ? 84 : 20) : 0;
      this.favX2 = this.searchX - 6;
      this.favX1 = this.favX2 - this.favW;
      this.cosX2 = showFav ? this.favX1 - 6 : this.favX2;
      this.cosX1 = showCos ? this.cosX2 - (roomForLabel && this.favX1 - (this.px + 34 + 150) > 100 ? 84 : 20) : this.cosX2;
      this.doneX2 = this.px + this.pw - 12;
      this.doneX1 = this.doneX2 - 64;
      this.doneY1 = this.py + this.ph - 22;
      this.doneY2 = this.doneY1 + 16;
   }

   private void rebuildEntries() {
      this.entries.clear();
      this.sections.clear();
      this.optionBars.clear();
      this.recentY = -1;
      this.recentCount = 0;
      String q = this.query.trim().toLowerCase(Locale.ROOT);
      List<StyleCatalog.Style> flat = new ArrayList<>();
      if (q.isEmpty() && archiveView) {
         for (StyleCatalog.Style s : StyleCatalog.all()) {
            if (StudioClient.isAvailable(s) && StyleArchive.isArchived(s)) {
               flat.add(s);
            }
         }

         this.contentH = this.place(null, flat, 0, false);
      } else if (q.isEmpty() && favorites) {
         List<String> fav = ModConfig.get().favorites;

         for (StyleCatalog.Style sx : StyleCatalog.all()) {
            if (StudioClient.isAvailable(sx) && fav.contains(sx.packName()) && !StyleArchive.isArchived(sx)) {
               flat.add(sx);
            }
         }

         this.contentH = this.place(null, flat, 0, false);
      } else if (q.isEmpty()) {
         StyleCatalog.Category[] group = groupOf(this.category);
         int y = 0;
         List<StyleCatalog.Style> recent = recentStyles(Math.min(5, this.cols), group);
         if (!recent.isEmpty()) {
            this.recentY = 0;
            y = this.place(null, recent, 18, false) + 6 + 8;
            this.recentCount = recent.size();
         }

         for (StyleCatalog.Category c : group) {
            List<StyleCatalog.Style> list = new ArrayList<>();

            for (StyleCatalog.Style sxx : StyleCatalog.of(c)) {
               if (StudioClient.isAvailable(sxx) && !StyleArchive.isArchived(sxx)) {
                  list.add(sxx);
               }
            }

            if (group.length > 1) {
               if (y > 0) {
                  y += 8;
               }

               this.sections.add(new StylesScreen.Section(c, y, list.size()));
               y += 18;
            }

            int barH = shown("options") ? CategoryOptions.height(c) : 0;
            if (barH > 0) {
               this.optionBars.add(new StylesScreen.OptionBar(c, y));
               y += barH + 6;
            }

            y = this.place(c, list, y, true) + 6;
         }

         this.contentH = Math.max(0, y - 6);
      } else {
         for (StyleCatalog.Style sxxx : StyleCatalog.all()) {
            if (StudioClient.isAvailable(sxxx)
               && StyleArchive.isArchived(sxxx) == archiveView
               && (sxxx.label().toLowerCase(Locale.ROOT).contains(q) || Lang.styleDe(sxxx.label()).toLowerCase(Locale.ROOT).contains(q))) {
               flat.add(sxxx);
            }
         }

         this.contentH = this.place(null, flat, 0, false);
      }

      this.archiveCount = StyleArchive.count();
      this.scrollTarget = Math.min(this.scrollTarget, this.maxScroll());
   }

   private int place(StyleCatalog.Category cat, List<StyleCatalog.Style> styles, int y, boolean withDefault) {
      int n = styles.size() + (withDefault ? 1 : 0);

      for (int i = 0; i < n; i++) {
         StyleCatalog.Style s = withDefault ? (i == 0 ? null : styles.get(i - 1)) : styles.get(i);
         this.entries.add(new StylesScreen.Card(s == null ? cat : s.category(), s, i % this.cols * (this.cardW + 6), y + i / this.cols * (this.cardH + 6)));
      }

      int rows = (n + this.cols - 1) / this.cols;
      return rows == 0 ? y : y + rows * (this.cardH + 6) - 6;
   }

   private boolean searching() {
      return !this.query.trim().isEmpty();
   }

   private boolean listMode() {
      return this.searching() || favorites || archiveView;
   }

   private int[] compareRect(int x1, int y1) {
      int[] ar = this.archiveRect(x1, y1);
      return new int[]{ar[0] - 13, ar[1], ar[0] - 2, ar[3]};
   }

   private void openCompare(StyleCatalog.Style style) {
      this.openScreen(new CompareScreen(this, style.category(), style, null, this::chosenFor, this::pick));
   }

   private int[] archiveRect(int x1, int y1) {
      int[] star = this.starRect(x1, y1);
      return new int[]{star[0] - 13, star[1], star[0] - 2, star[3]};
   }

   private void toggleArchive(StyleCatalog.Style style) {
      StyleArchive.toggle(style);
      categoryCounts = null;
      this.rebuildEntries();
   }

   private void setArchiveView(boolean on) {
      this.unfocusSearch();
      archiveView = on;
      if (on) {
         favorites = false;
      }

      if (this.searching()) {
         this.search.setValue("");
      }

      this.scroll = this.scrollTarget = 0.0F;
      this.rebuildEntries();
   }

   private static void drawBox(GuiGraphics ctx, int x, int y, int color) {
      ctx.fill(x, y, x + 9, y + 2, color);
      ctx.fill(x + 1, y + 3, x + 8, y + 8, color);
      ctx.fill(x + 3, y + 4, x + 6, y + 5, -15395042);
   }

   private static void drawRestore(GuiGraphics ctx, int x, int y, int color) {
      for (int i = 0; i < 4; i++) {
         ctx.fill(x + 4 - i, y + i, x + 5 + i, y + i + 1, color);
      }

      ctx.fill(x + 3, y + 4, x + 6, y + 8, color);
   }

   void hoverArchiveForTest(int index) {
      this.testHoverIndex = index;
   }

   void archiveViewForTest(boolean on) {
      this.setArchiveView(on);
   }

   private static List<StyleCatalog.Style> recentStyles(int limit, StyleCatalog.Category[] categories) {
      List<String> names = ModConfig.get().recentStyles;
      if (shown("recent") && !names.isEmpty() && limit > 0) {
         List<StyleCatalog.Category> wanted = List.of(categories);
         Map<String, StyleCatalog.Style> byPack = new HashMap<>();

         for (StyleCatalog.Style s : StyleCatalog.all()) {
            byPack.putIfAbsent(s.packName(), s);
         }

         List<StyleCatalog.Style> out = new ArrayList<>();

         for (String n : names) {
            StyleCatalog.Style s = byPack.get(n);
            if (s != null && wanted.contains(s.category()) && StudioClient.isAvailable(s) && !StyleArchive.isArchived(s)) {
               out.add(s);
            }

            if (out.size() >= limit) {
               break;
            }
         }

         return out;
      } else {
         return List.of();
      }
   }

   private void notePicked(StyleCatalog.Category c) {
      this.pickedOrder.remove(c);
      this.pickedOrder.add(c);
   }

   private void rememberRecent() {
      if (!this.pickedOrder.isEmpty()) {
         List<String> list = ModConfig.get().recentStyles;
         boolean changed = false;

         for (StyleCatalog.Category c : this.pickedOrder) {
            String pack = this.pending.get(c);
            if (pack != null && !pack.isEmpty()) {
               list.remove(pack);
               list.add(0, pack);
               changed = true;
            }
         }

         Map<String, StyleCatalog.Style> byPack = new HashMap<>();

         for (StyleCatalog.Style s : StyleCatalog.all()) {
            byPack.putIfAbsent(s.packName(), s);
         }

         Map<StyleCatalog.Category, Integer> perCategory = new EnumMap<>(StyleCatalog.Category.class);
         list.removeIf(pack -> {
            StyleCatalog.Style sx = byPack.get(pack);
            return sx == null ? false : perCategory.merge(sx.category(), 1, Integer::sum) > 5;
         });

         while (list.size() > 300) {
            list.remove(list.size() - 1);
         }

         this.pickedOrder.clear();
         if (changed) {
            ModConfig.get().save();
         }
      }
   }

   private static boolean isFavorite(StyleCatalog.Style style) {
      return style != null && ModConfig.get().favorites.contains(style.packName());
   }

   private void toggleFavorite(StyleCatalog.Style style) {
      List<String> fav = ModConfig.get().favorites;
      if (!fav.remove(style.packName())) {
         fav.add(style.packName());
      }

      ModConfig.get().save();
      if (favorites && !this.searching()) {
         this.rebuildEntries();
      }
   }

   private int[] starRect(int x1, int y1) {
      int bx2 = x1 + this.cardW - 4;
      int by1 = y1 + 4;
      return new int[]{bx2 - 12, by1 + 1, bx2 - 1, by1 + 12};
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mouseX, int mouseY, int realMx, int realMy, float delta) {
      long now = Util.getMillis();
      float dt = this.lastFrame == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.lastFrame) / 1000.0F);
      this.lastFrame = now;
      if (this.testHoverIndex >= 0 && this.testHoverIndex < this.entries.size()) {
         StylesScreen.Card tc = this.entries.get(this.testHoverIndex);
         int[] ar = this.archiveRect(this.gx1 + tc.x(), this.gy1 + tc.y() - Math.round(this.scroll));
         mouseX = (ar[0] + ar[2]) / 2;
         mouseY = (ar[1] + ar[3]) / 2;
      }

      this.lastMouseX = mouseX;
      this.lastMouseY = mouseY;
      float time = ModConfig.get().animations ? (float)(now % 3600000L) / 1000.0F : 1.2F;
      Set<String> enabled = StyleSwitcher.displaySelection(this.minecraft, this.pending);
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 30);
      this.search.setVisible(this.searchW > 0 && !this.hubOpen);
      this.hubSearch.setVisible(this.searchW > 0 && this.hubOpen);
      if (!this.hubOpen && this.hubSearch.isFocused()) {
         this.hubSearch.setFocused(false);
         this.setFocused(null);
      }

      if (this.hubOpen) {
         this.renderPlusAndSearch(ctx, mouseX, mouseY, dt);
         String hubTip = this.renderHub(ctx, mouseX, mouseY);
         this.renderWidgets(ctx, mouseX, mouseY, delta);
         if (inside(mouseX, mouseY, this.plusX1, this.searchY, this.plusX1 + 16, this.searchY + 16)) {
            ctx.setTooltipForNextFrame(this.font, Component.literal(Lang.t("Back to the styles", "Zurück zu den Styles")), realMx, realMy);
         } else if (this.overCount(mouseX, mouseY)) {
            ctx.setTooltipForNextFrame(this.font, Component.literal(Theme.countTip()), realMx, realMy);
         } else if (hubTip != null) {
            ctx.setTooltipForNextFrame(this.font, Component.literal(hubTip), realMx, realMy);
         }
      } else {
         this.renderHeader(ctx, mouseX, mouseY, dt);
         String dockTip = this.dFree ? null : this.renderDock(ctx, mouseX, mouseY, enabled, dt);
         String tooltip = this.renderGrid(ctx, mouseX, mouseY, enabled, dt, time);
         String suggestTip = !this.hubOpen && this.picker == null ? this.renderSuggest(ctx, mouseX, mouseY, time) : null;
         if (suggestTip != null) {
            tooltip = suggestTip;
         }

         if (dockTip != null) {
            tooltip = dockTip;
         }

         if (inside(mouseX, mouseY, this.plusX1, this.searchY, this.plusX1 + 16, this.searchY + 16)) {
            tooltip = Lang.t("Settings", "Einstellungen");
         }

         if (this.overCount(mouseX, mouseY)) {
            tooltip = Theme.countTip();
         }

         this.renderFooter(ctx, mouseX, mouseY, dt);
         if (this.dFree) {
            ctx.nextStratum();
            String t = this.renderDock(ctx, mouseX, mouseY, enabled, dt);
            if (t != null) {
               tooltip = t;
            }
         }

         this.renderWidgets(ctx, mouseX, mouseY, delta);
         if (this.editingDock) {
            ctx.nextStratum();
            this.renderDockEditor(ctx, mouseX, mouseY);
         } else {
            if (this.picker != null) {
               this.renderColorPicker(ctx, mouseX, mouseY);
            } else if (tooltip != null) {
               ctx.setTooltipForNextFrame(this.font, Component.literal(tooltip), realMx, realMy);
            }
         }
      }
   }

   private StylesScreen.HubItem sw(Item icon, String en, String de, String feature, Supplier<Boolean> on, Consumer<Boolean> set) {
      return new StylesScreen.HubItem(icon, en, de, () -> this.openSettings(feature, false), on, v -> {
         set.accept(v);
         ModConfig.get().save();
      }, feature);
   }

   private StylesScreen.HubItem texturesItem(Item icon, StyleCatalog.Category c) {
      return new StylesScreen.HubItem(icon, c.label, c.labelDe, () -> {
         this.hubOpen = false;
         this.jumpTo(c);
      });
   }

   private void jumpTo(StyleCatalog.Category c) {
      this.switchCategory(c);

      for (StylesScreen.Section s : this.sections) {
         if (s.cat() == c) {
            this.scroll = this.scrollTarget = Math.min(this.maxScroll(), (float)s.y());
            break;
         }
      }
   }

   void jumpToForTest(StyleCatalog.Category c) {
      this.jumpTo(c);
   }

   String chosenFor(StyleCatalog.Category c) {
      String p = this.pending.get(c);
      return p != null ? p : StyleSwitcher.activeIn(Minecraft.getInstance(), c);
   }

   private StylesScreen.HubItem open(Item icon, String en, String de, String feature) {
      return new StylesScreen.HubItem(icon, en, de, () -> this.openSettings(feature, false)).withId(feature);
   }

   private List<StylesScreen.HubSection> hubSections() {
      return !hubQuery.isBlank() ? this.searchSections(hubQuery) : this.allHubSections();
   }

   static String norm(String s) {
      return s.toLowerCase(Locale.ROOT)
         .replace("ä", "a")
         .replace("ö", "o")
         .replace("ü", "u")
         .replace("ae", "a")
         .replace("oe", "o")
         .replace("ue", "u")
         .replace("ß", "ss");
   }

   private List<StylesScreen.HubSection> searchSections(String q) {
      if (q.equals(this.searchedFor) && this.searchResult != null) {
         return this.searchResult;
      } else {
         this.searchedFor = q;
         this.searchResult = this.findSections(q);
         return this.searchResult;
      }
   }

   private List<StylesScreen.HubSection> findSections(String q) {
      String n = norm(q.strip());
      List<StylesScreen.HubItem> found = new ArrayList<>();
      Set<String> names = new HashSet<>();

      for (StylesScreen.HubSection s : this.allHubSections()) {
         for (StylesScreen.HubItem item : s.items()) {
            if ((norm(item.en()).contains(n) || norm(item.de()).contains(n)) && names.add(norm(item.en()))) {
               found.add(item);
            }
         }
      }

      for (SettingsScreen.Found f : SettingsScreen.search(n)) {
         if (names.add(norm(f.en()))) {
            found.add(new StylesScreen.HubItem(f.icon(), f.en(), f.de(), () -> this.openSettings(f.id(), f.sounds())).withId(f.id()));
         }
      }

      if (found.isEmpty()) {
         found.add(new StylesScreen.HubItem(Items.BARRIER, "Nothing found", "Nichts gefunden", () -> {}));
      }

      return List.of(new StylesScreen.HubSection("SEARCH: " + q.strip().toUpperCase(Locale.ROOT), "SUCHE: " + q.strip().toUpperCase(Locale.ROOT), found));
   }

   private List<StylesScreen.HubSection> allHubSections() {
      ModConfig c = ModConfig.get();
      List<StylesScreen.HubSection> all = new ArrayList<>(
         List.of(
            new StylesScreen.HubSection(
               Items.NETHERITE_SWORD,
               "PvP",
               "PvP",
               List.of(
                  this.sw(Items.GLASS, "Clean PvP", "Clean PvP", "cleanpvp", () -> c.cleanPvp, v -> c.cleanPvp = v),
                  this.sw(Items.BLAZE_ROD, "Killstreak styles", "Killstreak-Styles", "killstreak", () -> c.killstreakOn, v -> c.killstreakOn = v),
                  this.sw(Items.WITHER_SKELETON_SKULL, "Kill effects", "Kill-Effekte", "killeffect", () -> c.killEffectOn, v -> c.killEffectOn = v),
                  this.sw(Items.NETHER_STAR, "Crit effects", "Crit-Effekte", "criteffect", () -> c.critEffectOn, v -> c.critEffectOn = v),
                  this.sw(Items.SKELETON_SKULL, "No death animation", "Keine Todes-Animation", "nodeath", () -> c.noDeathAnim, v -> c.noDeathAnim = v),
                  this.sw(Items.SOUL_LANTERN, "Death effect", "Todes-Effekt", "deathghost", () -> c.deathGhostOn, v -> c.deathGhostOn = v),
                  this.sw(Items.SHIELD, "Shield status", "Schild-Status", "shieldstatus", () -> c.shieldTint, v -> c.shieldTint = v),
                  this.open(Items.SCAFFOLDING, "Hitbox color", "Hitbox-Farbe", "hitbox"),
                  this.open(Items.RED_DYE, "Hit Color", "Treffer-Farbe", "hitcolor"),
                  this.open(Items.TOTEM_OF_UNDYING, "Totem Pop", "Totem Pop", "totempop")
               )
            ),
            new StylesScreen.HubSection(
               Items.END_CRYSTAL,
               "Astra Menu",
               "Astra-Menü",
               List.of(
                  new StylesScreen.HubItem(Items.END_CRYSTAL, "Category bar", "Kategorie-Leiste", () -> {
                     this.hubOpen = false;
                     this.editingDock = true;
                  }),
                  new StylesScreen.HubItem(Items.BARREL, "Archive", "Archiv", () -> {
                     this.hubOpen = false;
                     this.setArchiveView(true);
                  }),
                  this.sw(Items.RESPAWN_ANCHOR, "Auto-Match", "Auto-Match", "automatch", () -> c.autoMatchOn, v -> c.autoMatchOn = v),
                  this.open(Items.ENDER_CHEST, "Share settings", "Einstellungen teilen", "share"),
                  this.open(Items.PAINTING, "Background & color", "Hintergrund & Farbe", "background"),
                  this.open(Items.SNOWBALL, "Menu decoration", "Menü-Deko", "deco"),
                  this.open(Items.BRUSH, "Menu design", "Menü-Design", "design"),
                  this.open(Items.WRITABLE_BOOK, "Profiles", "Profile", "profiles"),
                  this.open(Items.CHEST, "Creator setups", "Creator-Setups", "creators"),
                  this.open(Items.LEVER, "Controls", "Steuerung", "controls"),
                  this.open(Items.BOOK, "Language", "Sprache", "language"),
                  this.open(Items.ITEM_FRAME, "HUD & menu", "HUD & Menü", "hudmenu"),
                  this.sw(Items.REDSTONE, "FPS check", "FPS-Check", "fpscheck", () -> c.fpsCheckOn, v -> c.fpsCheckOn = v),
                  this.open(Items.BARRIER, "Reset", "Zurücksetzen", "reset")
               )
            ),
            new StylesScreen.HubSection(Items.NOTE_BLOCK, "Sounds", "Sounds", this.soundItems(c)),
            new StylesScreen.HubSection(
               Items.PAINTING,
               "Texture Settings",
               "Textur-Einstellungen",
               List.of(
                  new StylesScreen.HubItem(Items.ENDER_CHEST, "Open textures", "Texturen öffnen", () -> {
                     this.hubOpen = false;
                     this.jumpTo(StyleCatalog.Category.ORE);
                  }),
                  new StylesScreen.HubItem(Items.CHEST, "Texture packs", "Texturepacks", () -> this.openScreen(new PackImportScreen(this))),
                  new StylesScreen.HubItem(
                     Items.HOPPER,
                     "Auto-import packs",
                     "Packs automatisch rein",
                     () -> this.openScreen(new PackImportScreen(this)),
                     () -> c.autoImportPacks,
                     v -> {
                        c.autoImportPacks = v;
                        c.save();
                        AutoImport.run(this.minecraft);
                     }
                  ),
                  this.sw(Items.END_CRYSTAL, "Crystal Glow", "Crystal-Leuchten", "crystalglow", () -> c.crystalGlowOn, v -> c.crystalGlowOn = v),
                  this.sw(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, "Trim Glow", "Trim-Leuchten", "trimglow", () -> c.trimGlowOn, v -> c.trimGlowOn = v),
                  this.sw(Items.GRASS_BLOCK, "Block overlay", "Block-Overlay", "blockoverlay", () -> c.blockOverlayOn, v -> c.blockOverlayOn = v),
                  this.sw(Items.ANCIENT_DEBRIS, "Ancient Debris", "Ancient Debris", "ancient", () -> c.ancientOn, v -> c.ancientOn = v),
                  this.sw(Items.DIAMOND_ORE, "Anti-Leak", "Anti-Leak", "antileak", () -> c.antiLeak, v -> {
                     c.antiLeak = v;
                     c.save();
                     AntiLeak.sync(this.minecraft);
                  }),
                  this.sw(Items.DEEPSLATE_DIAMOND_ORE, "Glowing ores", "Leuchtende Erze", "glowores", () -> c.glowOres, v -> {
                     c.glowOres = v;
                     c.save();
                     GlowOres.sync(this.minecraft);
                  }),
                  this.sw(Items.COBWEB, "Cobweb frame", "Cobweb-Rahmen", "cobwebframe", () -> c.cobwebFrameOn, v -> c.cobwebFrameOn = v),
                  this.sw(Items.LEATHER_CHESTPLATE, "Hide armor", "Rüstung ausblenden", "hidearmor", () -> c.hideOwnArmor, v -> c.hideOwnArmor = v),
                  this.open(Items.ENCHANTED_BOOK, "Enchant glint", "Verzauberungs-Glint", "glint")
               )
            ),
            new StylesScreen.HubSection(
               Items.ITEM_FRAME,
               "Minecraft GUI",
               "Minecraft-GUI",
               List.of(
                  this.sw(Items.CLOCK, "Smooth hotbar", "Weiche Hotbar", "smoothhotbar", () -> c.smoothHotbar, v -> c.smoothHotbar = v),
                  this.open(Items.TARGET, "Crosshair", "Crosshair", "crosshair"),
                  this.open(Items.MUSIC_DISC_CAT, "Spotify HUD", "Spotify HUD", "spotify"),
                  this.sw(Items.MUSIC_DISC_PIGSTEP, "Music in pause menu", "Musik im ESC-Menü", "pausemusic", () -> c.pauseMusicOn, v -> c.pauseMusicOn = v),
                  this.sw(Items.ARMOR_STAND, "Skin in pause menu", "Skin im ESC-Menü", "pausefigure", () -> c.pauseFigureOn, v -> c.pauseFigureOn = v)
               )
            ),
            new StylesScreen.HubSection(
               Items.GRASS_BLOCK,
               "Gameplay",
               "Gameplay",
               List.of(
                  this.sw(Items.TORCH, "Fullbright", "Fullbright", "fullbright", () -> c.fullbright, v -> c.fullbright = v),
                  this.sw(Items.SPYGLASS, "Zoom", "Zoom", "zoom", () -> c.zoomEnabled, v -> c.zoomEnabled = v),
                  this.sw(
                     Items.GLASS, "No fog, clear water", "NoFog & klares Wasser", "clearview", () -> c.noFog || c.clearWater || c.clearLava, v -> {
                        c.noFog = v;
                        c.clearWater = v;
                        c.clearLava = v;
                     }
                  ),
                  this.open(Items.CLOCK, "Weather & time", "Wetter & Zeit", "world"),
                  this.sw(
                     Items.SUNFLOWER,
                     "Day & night sky, clouds",
                     "Tag- & Nacht-Himmel, Wolken",
                     "skyoptions",
                     () -> c.skyDayNight,
                     v -> c.skyDayNight = v
                  ),
                  this.sw(Items.ENDER_EYE, "Ultra Realistic Sky", "Ultra Realistic Sky", "realsky", () -> c.realSkyOn, v -> c.realSkyOn = v),
                  this.open(Items.PRISMARINE_CRYSTALS, "Northern lights", "Polarlichter", "aurora"),
                  this.open(Items.BLAZE_POWDER, "Particles", "Partikel", "particles"),
                  this.open(Items.FIRE_CHARGE, "Low Fire", "Low Fire", "lowfire"),
                  this.sw(Items.PINK_DYE, "Colors", "Farben", "colors", () -> c.colorGradeOn, v -> c.colorGradeOn = v),
                  this.open(Items.IRON_SWORD, "Swing animation", "Schlag-Animation", "swing"),
                  this.sw(Items.FIREWORK_ROCKET, "FPS booster", "FPS-Booster", "fpsbooster", () -> c.fpsBooster, v -> c.fpsBooster = v),
                  this.sw(Items.FEATHER, "FPS saver", "FPS-Sparmodus", "fpssaver", () -> c.fpsSaver, v -> c.fpsSaver = v),
                  this.sw(Items.WRITABLE_BOOK, "Autotext", "Autotext", "autotext", () -> c.autoTextOn, v -> c.autoTextOn = v)
               )
            ),
            new StylesScreen.HubSection(
               Items.DIAMOND_PICKAXE,
               "Items",
               "Items",
               List.of(
                  this.open(Items.SHIELD, "Item size", "Item-Größe", "itemsize"),
                  this.open(Items.ARMOR_STAND, "Item position", "Item-Position", "itempos"),
                  this.sw(Items.GRAY_DYE, "Item shadows", "Item-Schatten", "itemshadow", () -> c.groundItemShadow, v -> c.groundItemShadow = v),
                  this.open(Items.HOPPER, "Ground items & glow", "Boden-Items & Glow", "grounditems")
               )
            ),
            new StylesScreen.HubSection(
               Items.LEATHER_HELMET,
               "Cosmetics",
               "Cosmetics",
               List.of(
                  new StylesScreen.HubItem(Items.LEATHER_HELMET, "Cosmetics & auras", "Cosmetics & Auras", () -> this.openScreen(new CosmeticsScreen(this))),
                  this.sw(
                     Items.ELYTRA, "Cosmetics settings", "Cosmetics-Einstellungen", "cosmeticsettings", () -> c.cosmeticsOn, v -> c.cosmeticsOn = v
                  ),
                  this.sw(Items.MUSIC_DISC_OTHERSIDE, "Cover cape", "Cover-Cape", "covercape", () -> c.coverCapeOn, v -> c.coverCapeOn = v),
                  this.sw(Items.PLAYER_HEAD, "Pocket player", "Mini-Spieler", "pocketplayer", () -> c.pocketOn, v -> c.pocketOn = v),
                  this.open(Items.PLAYER_HEAD, "Own name", "Eigener Name", "nick"),
                  this.open(Items.NAME_TAG, "Astra sign", "Astra-Zeichen", "badge"),
                  this.open(Items.LAPIS_LAZULI, "Discord", "Discord", "discord"),
                  this.sw(Items.GOLDEN_HELMET, "Role & LIVE", "Rolle & LIVE", "rolesign", () -> c.roleSignOn, v -> c.roleSignOn = v),
                  this.open(Items.AMETHYST_SHARD, "Animated name", "Bewegter Name", "namefx"),
                  this.open(Items.NETHER_STAR, "VIP & Premium", "VIP & Premium", "vipextras"),
                  this.open(Items.JUKEBOX, "Emotes", "Emotes", "emotes"),
                  new StylesScreen.HubItem(Items.WRITABLE_BOOK, "Friends & messages", "Freunde & Nachrichten", () -> this.openScreen(new FriendsScreen(this)))
                     .withId("friends"),
                  this.sw(Items.NAME_TAG, "Text above head", "Text über dem Kopf", "tiktok", () -> c.ttOn, v -> {
                     c.ttOn = v;
                     c.ttShared = true;
                  })
               )
            ),
            new StylesScreen.HubSection(
               Items.CRAFTING_TABLE,
               "CREATE",
               "CREATE",
               List.of(
                  new StylesScreen.HubItem(Items.PAINTING, "Pixel editor", "Pixel-Editor", () -> this.openScreen(new PixelEditorScreen(this))),
                  new StylesScreen.HubItem(Items.END_CRYSTAL, "Crystal builder", "Crystal-Baukasten", () -> this.openScreen(new CrystalBuilderScreen(this))),
                  new StylesScreen.HubItem(Items.TOTEM_OF_UNDYING, "Skin → Totem", "Skin → Totem", () -> this.openScreen(new SkinTotemScreen(this))),
                  new StylesScreen.HubItem(
                        Items.SUNFLOWER,
                        "Own sky (your images)",
                        "Eigener Himmel (deine Bilder)",
                        () -> this.openScreen(new SkyMakerScreen(this, null, List.of()))
                     )
                     .withId("skymaker"),
                  new StylesScreen.HubItem(Items.CLOCK, "Own sun & moon", "Eigene Sonne & Mond", () -> this.openSettings("realsky", false))
                     .withId("ownsun"),
                  new StylesScreen.HubItem(Items.ELYTRA, "Capes (images)", "Capes (Bilder)", () -> this.openScreen(new CapeImportScreen(this))),
                  new StylesScreen.HubItem(
                        Items.FEATHER, "Own cape & wings (VIP)", "Eigenes Cape & Flügel (VIP)", () -> this.openSettings("vipextras", false)
                     )
                     .withId("owncapewings"),
                  new StylesScreen.HubItem(
                        Items.JUKEBOX,
                        "Sound maker (own sounds)",
                        "Sound-Maker (eigene Sounds)",
                        () -> this.openScreen(new SoundMakerScreen(this, null, List.of()))
                     )
                     .withId("soundmaker"),
                  new StylesScreen.HubItem(Items.OAK_BUTTON, "GUI maker", "GUI-Maker", () -> this.openScreen(new ButtonMakerScreen(this)))
                     .withId("buttonmaker")
               )
            )
         )
      );
      return all;
   }

   private List<StylesScreen.HubItem> soundItems(ModConfig c) {
      List<StylesScreen.HubItem> out = new ArrayList<>();
      out.add(
         new StylesScreen.HubItem(Items.NOTE_BLOCK, "Bass Boost", "Bass Boost", () -> this.openSettings("bassboost", true), () -> c.bassBoostOn, v -> {
            c.bassBoostOn = v;
            c.save();
         }, "bassboost")
      );
      out.add(
         new StylesScreen.HubItem(Items.SKELETON_SKULL, "Kill sounds", "Kill-Sounds", () -> this.openSettings("killsound", true), () -> c.killSoundOn, v -> {
            c.killSoundOn = v;
            c.save();
         }, "killsound")
      );
      out.add(
         new StylesScreen.HubItem(Items.BELL, "Mute Minecraft sounds", "Minecraft-Sounds stumm", () -> this.openSettings("mutesounds", true))
            .withId("mutesounds")
      );

      for (SoundCatalog.Category cat : SoundCatalog.Category.values()) {
         if (!SoundStyles.of(cat).isEmpty()) {
            out.add(
               new StylesScreen.HubItem(SettingsScreen.soundIcon(cat), cat.en, cat.de, () -> this.openSettings("sound_" + cat.id, true))
                  .withId("sound_" + cat.id)
            );
         }
      }

      return out;
   }

   private void openScreen(Screen screen) {
      lastCategory = this.category;
      LAST_SCROLL.put(this.category, this.scrollTarget);
      this.minecraft.setScreen(screen);
   }

   private void openSettings(String featureId, boolean sounds) {
      this.openScreen(SettingsScreen.open(this, featureId, sounds));
   }

   private String renderHub(GuiGraphics ctx, int mx, int my) {
      this.hubHots.clear();
      if ("old".equals(ModConfig.get().hubStyle)) {
         return this.renderHubOld(ctx, mx, my);
      } else {
         this.hubX1 = this.px + 10;
         this.hubY1 = this.py + 30 + 4;
         this.hubX2 = this.px + this.pw - 10;
         this.hubY2 = this.py + this.ph - 8;
         List<StylesScreen.HubSection> cats = this.allHubSections();
         boolean searching = !hubQuery.isBlank();
         StylesScreen.HubSection current = null;
         if (this.hubSection != null) {
            for (StylesScreen.HubSection s : cats) {
               if (s.en().equals(this.hubSection)) {
                  current = s;
               }
            }
         }

         StylesScreen.HubSection shown = searching ? this.searchSections(hubQuery).get(0) : current;
         String tip = null;
         int gx1 = this.hubX1 + 2;
         int gx2 = this.hubX2 - 6;
         String title = Lang.t("SETTINGS & MODULES", "EINSTELLUNGEN & MODULE");
         int tx = gx1 + 6;
         if (shown != null) {
            String back = "‹ " + Lang.t("Back", "Zurück");
            int bw = this.font.width(back) + 14;
            int bh = 15;
            int by = this.hubY1 + 2;
            boolean backHover = inside(mx, my, gx1, by, gx1 + bw, by + bh);
            Theme.round(ctx, gx1, by, gx1 + bw, by + bh, HubCards.background(false, backHover));
            Theme.outline(ctx, gx1, by, gx1 + bw, by + bh, HubCards.border(false, backHover));
            Theme.shine(ctx, gx1, by, gx1 + bw, by + bh, backHover);
            ctx.drawString(this.font, back, gx1 + 7, by + 4, backHover ? -1 : -2828065, false);
            this.hubHots.add(new StylesScreen.HubHot(gx1, by, gx1 + bw, by + bh, this::hubBack));
            tx = gx1 + bw + 10;
            title = title + "  ›  " + Lang.t(shown.en(), shown.de()).toUpperCase(Locale.ROOT);
         } else {
            ctx.fill(gx1, this.hubY1 + 5, gx1 + 2, this.hubY1 + 14, ModConfig.get().cardColor | 0xFF000000);
         }

         int switchX = this.hubViewSwitch(ctx, mx, my, gx2, this.hubY1 + 2);
         if (shown != null) {
            String hint = Lang.t("Right-click: settings", "Rechtsklick: Einstellungen");
            int hw = Math.round(this.font.width(hint) * 0.75F);
            int titleW = Math.round(this.font.width(title) * Math.min(1.0F, (float)(switchX - 8 - tx) / this.font.width(title)));
            if (tx + titleW + 16 + hw < switchX - 8) {
               Theme.smallText(ctx, this.font, hint, switchX - 8 - hw, this.hubY1 + 6.5F, -10525067, 0.75F, false);
               switchX -= hw + 10;
            }
         }

         float titleScale = Math.min(1.0F, (float)(switchX - 8 - tx) / this.font.width(title));
         Theme.smallText(ctx, this.font, title, tx, this.hubY1 + 6 + (1.0F - titleScale) * 4.0F, -920842, titleScale, false);
         int gy1 = this.hubY1 + 22;
         int gap = 8;
         int cols = HubCards.columns();
         int colW = (gx2 - gx1 - gap * (cols - 1)) / cols;
         if (shown == null) {
            int rows = (cats.size() + cols - 1) / cols;
            int maxH = new int[]{52, 64, 76}[ModConfig.get().cardSize];
            int cardH = Math.max(40, Math.min(maxH, (this.hubY2 - gy1 - (rows - 1) * gap) / rows));
            int contentH = rows * (cardH + gap) - gap;
            float maxHub = Math.max(0, contentH - (this.hubY2 - gy1));
            this.hubScroll = Math.max(0.0F, Math.min(maxHub, this.hubScroll));
            ctx.enableScissor(gx1 - 1, gy1, gx2 + 1, this.hubY2);
            int top = gy1 - this.hubDrawn();

            for (int i = 0; i < cats.size(); i++) {
               int x = gx1 + i % cols * (colW + gap);
               int y = top + i / cols * (cardH + gap);
               if (y + cardH >= gy1 && y <= this.hubY2) {
                  this.categoryCard(ctx, cats.get(i), x, y, colW, cardH, mx, my, gy1);
               }
            }

            ctx.disableScissor();
            this.hubScrollbar(ctx, gy1, contentH, maxHub);
            return null;
         } else {
            int cardH = HubCards.cardHeight();
            List<StylesScreen.HubItem> items = shown.items();
            boolean split = !searching && items.size() > shown.main() + 1;
            int main = split ? shown.main() : items.size();
            int barH = 17;
            int mainH = (main + cols - 1) / cols * (cardH + gap);
            int contentH = mainH + (split ? barH + gap : 0) + (split && this.hubMore ? (items.size() - main + cols - 1) / cols * (cardH + gap) : 0);
            float maxHub = Math.max(0, contentH - (this.hubY2 - gy1));
            this.hubScroll = Math.max(0.0F, Math.min(maxHub, this.hubScroll));
            ctx.enableScissor(gx1 - 1, gy1, gx2 + 1, this.hubY2);
            int top = gy1 - this.hubDrawn();

            for (int ix = 0; ix < (!this.hubMore && split ? main : items.size()); ix++) {
               int at = ix < main ? ix : ix - main;
               int x = gx1 + at % cols * (colW + gap);
               int y = top + (ix < main ? 0 : mainH + barH + gap) + at / cols * (cardH + gap);
               if (y + cardH >= gy1 && y <= this.hubY2) {
                  String t = this.hubCard(ctx, items.get(ix), x, y, colW, cardH, mx, my, gy1);
                  if (t != null) {
                     tip = t;
                  }
               }
            }

            if (split) {
               this.hubMoreBar(ctx, items.size() - main, gx1, gx2, top + mainH, barH, mx, my, gy1);
            }

            ctx.disableScissor();
            this.hubScrollbar(ctx, gy1, contentH, maxHub);
            return tip;
         }
      }
   }

   private void hubMoreBar(GuiGraphics ctx, int count, int x1, int x2, int y, int h, int mx, int my, int gy1) {
      int cy1 = Math.max(y, gy1);
      int cy2 = Math.min(y + h, this.hubY2);
      if (cy2 > cy1) {
         boolean hover = inside(mx, my, x1, cy1, x2, cy2);
         Theme.round(ctx, x1, y, x2, y + h, HubCards.background(false, hover));
         Theme.outline(ctx, x1, y, x2, y + h, HubCards.border(false, hover));
         String label = this.hubMore ? Lang.t("Show less", "Weniger anzeigen") : Lang.t(count + " more", count + " weitere anzeigen");
         int w = this.font.width(label) + 12;
         int lx = (x1 + x2 - w) / 2;
         int color = hover ? -1 : -4932924;
         ctx.drawString(this.font, label, lx, y + (h - 8) / 2, color, false);

         for (int i = 0; i < 4; i++) {
            int row = y + h / 2 - 2 + (this.hubMore ? 3 - i : i);
            int ax = lx + w - 7 + i;
            ctx.fill(ax, row, ax + 7 - 2 * i, row + 1, color);
         }

         this.hubHots.add(new StylesScreen.HubHot(x1, cy1, x2, cy2, () -> {
            this.hubMore = !this.hubMore;
            this.hubOpen = true;
         }));
      }
   }

   private int hubViewSwitch(GuiGraphics ctx, int mx, int my, int x2, int y) {
      boolean old = "old".equals(ModConfig.get().hubStyle);
      String label = old ? Lang.t("New view", "Neue Ansicht") : Lang.t("Old view", "Alte Ansicht");
      int w = Math.round(this.font.width(label) * 0.75F) + 14;
      int h = 13;
      int x1 = x2 - w;
      if (y + h > this.hubY1 && y < this.hubY2) {
         boolean hover = inside(mx, my, x1, y, x2, y + h);
         Theme.round(ctx, x1, y, x2, y + h, HubCards.background(false, hover));
         Theme.outline(ctx, x1, y, x2, y + h, HubCards.border(false, hover));
         Theme.smallText(ctx, this.font, label, x1 + 7, y + 3.5F, hover ? -1 : -4932924, 0.75F, false);
         if (y >= this.hubY1) {
            this.hubHots.add(new StylesScreen.HubHot(x1, y, x2, y + h, () -> {
               ModConfig.get().hubStyle = old ? "new" : "old";
               ModConfig.get().save();
               this.hubSection = null;
               this.hubScroll = 0.0F;
               this.hubGlide.jump(0);
               this.hubOpen = true;
            }));
         }

         return x1;
      } else {
         return x1;
      }
   }

   private String renderHubOld(GuiGraphics ctx, int mx, int my) {
      this.hubHots.clear();
      List<StylesScreen.HubSection> secs = this.hubSections();
      int gap = 10;
      int rowH = 18;
      int pad = 8;
      this.hubX1 = this.px + 10;
      this.hubY1 = this.py + 30 + 4;
      this.hubX2 = this.px + this.pw - 10;
      this.hubY2 = this.py + this.ph - 8;
      int cols = Math.max(1, Math.min(secs.size(), (this.hubX2 - this.hubX1 - 2 * pad + gap) / (128 + gap)));
      int colW = (this.hubX2 - this.hubX1 - 2 * pad - (cols - 1) * gap) / cols;
      int[] colH = new int[cols];
      int[][] place = new int[secs.size()][2];

      for (int i = 0; i < secs.size(); i++) {
         int c = 0;

         for (int k = 1; k < cols; k++) {
            if (colH[k] < colH[c]) {
               c = k;
            }
         }

         if (secs.get(i).en().equals("TEXTURES") && i > 0) {
            c = place[0][0];
         }

         place[i][0] = c;
         place[i][1] = colH[c];
         colH[c] += 14 + secs.get(i).items().size() * rowH + 8;
      }

      int contentH = 24;
      int tallest = 0;

      for (int h : colH) {
         tallest = Math.max(tallest, h);
      }

      contentH += tallest;
      float maxHub = Math.max(0, contentH - (this.hubY2 - this.hubY1));
      this.hubScroll = Math.max(0.0F, Math.min(maxHub, this.hubScroll));
      Theme.label(
         ctx, this.font, Lang.t("SETTINGS & MODULES", "EINSTELLUNGEN & MODULE"), this.hubX1 + pad, this.hubY1 + 6 - this.hubDrawn(), -920842
      );
      this.hubViewSwitch(ctx, mx, my, this.hubX2 - 6, this.hubY1 + 2 - this.hubDrawn());
      ctx.enableScissor(this.hubX1, this.hubY1, this.hubX2, this.hubY2);
      int top = this.hubY1 + 24 - this.hubDrawn();
      String tip = null;

      for (int i = 0; i < secs.size(); i++) {
         StylesScreen.HubSection s = secs.get(i);
         int x = this.hubX1 + pad + place[i][0] * (colW + gap);
         int y0 = top + place[i][1];
         Theme.smallText(ctx, this.font, Lang.t(s.en(), s.de()), x + 2, y0, Theme.ACCENT_SOFT, 0.75F, false);
         ctx.fill(x, y0 + 8, x + colW, y0 + 9, Theme.withAlpha(-1, 0.08F));
         int y = y0 + 12;

         for (StylesScreen.HubItem item : s.items()) {
            boolean hover = inside(mx, my, x, y, x + colW, y + rowH - 2) && my >= this.hubY1 && my < this.hubY2;
            if (hover) {
               Theme.round(ctx, x, y, x + colW, y + rowH - 2, Theme.CARD_HOVER);
            }

            float isz = Math.min((float)rowH, this.crispSize(12.0F));
            this.crispItem(ctx, item.icon(), x + 2 + isz / 2.0F, y + (rowH - 2) / 2.0F, 12.0F);
            int lx = x + 5 + Math.round(isz);
            int right = x + colW - 2;
            if (item.on() != null) {
               boolean on = item.on().get();
               int sx2 = x + colW - 3;
               int sx1 = sx2 - 18;
               int sy = y + 3;
               Theme.round(ctx, sx1, sy, sx2, sy + 10, on ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, 0.5F) : Theme.FIELD);
               int knob = on ? sx2 - 9 : sx1 + 1;
               Theme.round(ctx, knob, sy + 1, knob + 8, sy + 9, -1);
               this.hubHots.add(new StylesScreen.HubHot(sx1 - 2, y, sx2 + 2, y + rowH - 2, () -> {
                  item.set().accept(!item.on().get());
                  this.hubOpen = true;
               }));
               right = sx1 - 4;
            }

            String full = Lang.t(item.en(), item.de());
            int avail = right - lx;
            int fullW = this.font.width(full);
            int color = hover ? -920842 : -6511697;
            if (fullW <= avail) {
               ctx.drawString(this.font, full, lx, y + 4, color, false);
            } else if (fullW * 0.85F <= avail) {
               float sc = (float)avail / fullW;
               Theme.smallText(ctx, this.font, full, lx, y + 4 + (1.0F - sc) * 4.0F, color, sc, false);
            } else {
               String cut = Theme.ellipsize(this.font, full, Math.round(avail / 0.85F));
               Theme.smallText(ctx, this.font, cut, lx, y + 4 + 0.6F, color, 0.85F, false);
               if (hover) {
                  tip = full;
               }
            }

            if (y + rowH > this.hubY1 && y < this.hubY2) {
               this.hubHots
                  .add(new StylesScreen.HubHot(x, Math.max(y, this.hubY1), x + colW, Math.min(y + rowH - 2, this.hubY2), item.action(), item.action()));
            }

            y += rowH;
         }
      }

      ctx.disableScissor();
      if (maxHub > 0.0F) {
         int trackH = this.hubY2 - this.hubY1;
         int barH = Math.max(20, Math.round(trackH * ((float)trackH / contentH)));
         int barY = this.hubY1 + Math.round((trackH - barH) * (this.hubScroll / maxHub));
         Theme.round(ctx, this.hubX2 - 3, barY, this.hubX2, barY + barH, Theme.withAlpha(-1, 0.25F));
      }

      return tip;
   }

   private void hubScrollbar(GuiGraphics ctx, int gy1, int contentH, float maxHub) {
      if (!(maxHub <= 0.0F)) {
         int trackH = this.hubY2 - gy1;
         int barH = Math.max(20, Math.round(trackH * ((float)trackH / contentH)));
         int barY = gy1 + Math.round((trackH - barH) * (this.hubDrawn() / maxHub));
         Theme.round(ctx, this.hubX2 - 3, barY, this.hubX2, barY + barH, Theme.withAlpha(-1, 0.25F));
      }
   }

   private void hubBack() {
      if (!hubQuery.isBlank()) {
         hubQuery = "";
         if (this.hubSearch != null) {
            this.hubSearch.setValue("");
         }
      } else {
         this.hubSection = null;
      }

      this.hubScroll = 0.0F;
      this.hubOpen = true;
   }

   private void categoryCard(GuiGraphics ctx, StylesScreen.HubSection s, int x, int y, int w, int h, int mx, int my, int gy1) {
      boolean inArea = my >= gy1 && my < this.hubY2;
      boolean hover = inArea && inside(mx, my, x, y, x + w, y + h);
      boolean last = s.en().equals(ModConfig.get().hubCategory);
      Theme.round(ctx, x, y, x + w, y + h, HubCards.background(last, hover));
      Theme.outline(ctx, x, y, x + w, y + h, HubCards.border(last, hover));
      Theme.shine(ctx, x, y, x + w, y + h, hover);
      int iconSize = Math.min(26, h - 18);
      if (s.icon() != null) {
         this.crispItem(ctx, s.icon(), x + 8 + iconSize / 2.0F + 2.0F, y + h / 2.0F + 1.0F, iconSize);
      }

      boolean anyNew = s.items().stream().anyMatch(item -> HubCards.isNew(item.id()));
      if (anyNew) {
         Theme.smallText(ctx, this.font, "NEW", x + 4, y + 3, -10163, 0.7F, true);
      }

      String count = s.items().size() + " " + Lang.t("modules", "Module");
      int countW = Math.round(this.font.width(count) * 0.75F);
      Theme.smallText(ctx, this.font, count, x + w - 18 - countW, y + 9, !hover && !last ? -8419436 : -4403730, 0.75F, false);
      ctx.drawString(this.font, "›", x + w - 11, y + h / 2 - 4, hover ? -1 : -4932924, false);
      int textX = x + 18 + iconSize;
      int textW = x + w - 22 - countW - textX;
      String name = HubCards.title(Lang.t(s.en(), s.de()));
      float scale = Math.max(1.0F, Math.min(1.35F, (float)textW / Math.max(1, this.font.width(name))));
      if (this.font.width(name) * scale > textW) {
         scale = 1.0F;
      }

      String shownName = Theme.ellipsize(this.font, name, Math.round(textW / scale));
      Theme.smallText(ctx, this.font, shownName, textX, y + 7, !hover && !last ? -2828065 : -1, scale, false);
      StringBuilder list = new StringBuilder();

      for (StylesScreen.HubItem item : s.items()) {
         if (!list.isEmpty()) {
            list.append(", ");
         }

         list.append(Lang.t(item.en(), item.de()));
      }

      int descW = x + w - 18 - textX;
      int descY = y + 9 + Math.round(9.0F * scale) + 3;
      int maxLines = ModConfig.get().cardDescriptions ? Math.max(0, Math.min(3, (y + h - 4 - descY) / 9)) : 0;
      List<String> lines = HubCards.wrap(this.font, list.toString(), Math.round(descW / 0.75F), maxLines);

      for (int l = 0; l < lines.size(); l++) {
         Theme.smallText(ctx, this.font, lines.get(l), textX, descY + l * 9, HubCards.descColor(last), 0.75F, false);
      }

      int cy1 = Math.max(y, gy1);
      int cy2 = Math.min(y + h, this.hubY2);
      if (cy2 > cy1) {
         this.hubHots.add(new StylesScreen.HubHot(x, cy1, x + w, cy2, () -> {
            this.hubSection = s.en();
            this.hubMore = false;
            ModConfig.get().hubCategory = s.en();
            ModConfig.get().save();
            this.hubScroll = 0.0F;
            this.hubOpen = true;
         }));
      }
   }

   private String hubCard(GuiGraphics ctx, StylesScreen.HubItem item, int x, int y, int w, int h, int mx, int my, int gy1) {
      boolean toggle = item.on() != null && item.set() != null;
      boolean on = toggle && item.on().get();
      boolean inArea = my >= gy1 && my < this.hubY2;
      boolean hover = inArea && inside(mx, my, x, y, x + w, y + h);
      String full = Lang.t(item.en(), item.de());
      boolean cut = HubCards.drawCard(
         ctx,
         this.font,
         x,
         y,
         w,
         h,
         toggle,
         on,
         hover,
         HubCards.isNew(item.id()),
         full,
         HubCards.describe(item.id(), item.en(), item.de()),
         (cx, cy, size) -> this.crispItem(ctx, item.icon(), cx, cy, size)
      );
      int cy1 = Math.max(y, gy1);
      int cy2 = Math.min(y + h, this.hubY2);
      if (cy2 > cy1) {
         this.hubHots.add(new StylesScreen.HubHot(x, cy1, x + w, cy2, toggle ? () -> {
            item.set().accept(!item.on().get());
            this.hubOpen = true;
         } : item.action(), item.action()));
      }

      return hover && cut ? full : null;
   }

   int[] tourSpot(String id) {
      return switch (id) {
         case "page" -> new int[]{this.gx1 - 3, this.titleY - 4, this.gx2 + 3, this.gy2 + 3};
         case "dock" -> new int[]{this.dockX1 - 3, this.dockY1 - 3, this.dockX2 + 3, this.dockY2 + 3};
         case "grid" -> new int[]{this.gx1 - 3, this.gy1 - 3, this.gx2 + 3, this.gy2 + 3};
         case "title" -> new int[]{this.gx1 - 3, this.titleY - 4, this.gx2 + 3, this.titleY + 20 - 3};
         case "search" -> this.searchW > 0 ? new int[]{this.searchX - 3, this.searchY - 3, this.searchX + this.searchW + 3, this.searchY + 19} : null;
         case "favorites" -> this.favW > 0 ? new int[]{this.favX1 - 3, this.searchY - 3, this.favX2 + 3, this.searchY + 19} : null;
         case "cosmetics" -> this.cosX2 > this.cosX1 ? new int[]{this.cosX1 - 3, this.searchY - 3, this.cosX2 + 3, this.searchY + 19} : null;
         case "plus" -> new int[]{this.plusX1 - 3, this.searchY - 3, this.plusX1 + 19, this.searchY + 19};
         case "done" -> new int[]{this.doneX1 - 3, this.doneY1 - 3, this.doneX2 + 3, this.doneY2 + 3};
         case "hub" -> this.hubX2 > this.hubX1
            ? new int[]{this.hubX1, this.hubY1, this.hubX2, this.hubY2}
            : new int[]{this.px, this.py, this.px + this.pw, this.py + this.ph};
         default -> new int[]{this.px, this.py, this.px + this.pw, this.py + this.ph};
      };
   }

   static List<StyleCatalog.Category> tourCategories() {
      List<StyleCatalog.Category> out = new ArrayList<>();

      for (StyleCatalog.Category[] group : GROUPS) {
         out.add(group[0]);
      }

      return out;
   }

   static String[] tourGroupName(StyleCatalog.Category c) {
      StyleCatalog.Category[] group = groupOf(c);
      StylesScreen.Bundle b = group.length > 1 ? bundleOf(group[0]) : null;
      return b != null ? new String[]{b.en(), b.de()} : new String[]{c.label, c.labelDe};
   }

   void openHubForTest() {
      this.hubOpen = true;
      this.hubSection = null;
   }

   void openHubSectionForTest(String en) {
      this.hubOpen = true;
      this.hubSection = en;
      this.hubMore = false;
      this.hubScroll = 0.0F;
   }

   void hubMoreForTest() {
      this.hubMore = true;
      this.hubScroll = 10000.0F;
   }

   List<String> hubNamesForTest() {
      List<String> out = new ArrayList<>();

      for (StylesScreen.HubSection s : this.allHubSections()) {
         for (StylesScreen.HubItem item : s.items()) {
            out.add(s.en() + "/" + item.en());
         }
      }

      return out;
   }

   void hubSearchForTest(String text) {
      hubQuery = text;
      if (this.hubSearch != null) {
         this.hubSearch.setValue(text);
      }
   }

   private int pickerW() {
      return 108;
   }

   private int pickerH() {
      int rows = (KatanaTint.CHOICES.length + 5 - 1) / 5;
      return 20 + rows * 16 + (rows - 1) * 4 + 6;
   }

   private int swatchAt(double mx, double my) {
      for (int i = 0; i < KatanaTint.CHOICES.length; i++) {
         int sx = this.picker[0] + 6 + i % 5 * 20;
         int sy = this.picker[1] + 20 + i / 5 * 20;
         if (inside(mx, my, sx, sy, sx + 16, sy + 16)) {
            return i;
         }
      }

      return -1;
   }

   private void renderColorPicker(GuiGraphics ctx, int mouseX, int mouseY) {
      int x = this.picker[0];
      int y = this.picker[1];
      int w = this.pickerW();
      int h = this.pickerH();

      for (int i = 3; i >= 1; i--) {
         Theme.round(ctx, x - i, y - i + 2, x + w + i, y + h + i + 2, 805306368);
      }

      Theme.round(ctx, x, y, x + w, y + h, Theme.withAlpha(-15460835, 0.97F));
      Theme.hGradient(ctx, x + 2, y, x + w - 2, y + 1, Theme.ACCENT_A, Theme.ACCENT_B);
      int hovered = this.swatchAt(mouseX, mouseY);
      int current = KatanaTint.color();
      String title = Lang.t("Blade color", "Klingenfarbe");
      if (hovered >= 0) {
         title = Lang.t(KatanaTint.CHOICES[hovered].en(), KatanaTint.CHOICES[hovered].de());
      }

      Theme.smallText(ctx, this.font, title, x + 7, y + 7, -920842, 0.75F, false);

      for (int i = 0; i < KatanaTint.CHOICES.length; i++) {
         int sx = x + 6 + i % 5 * 20;
         int sy = y + 20 + i / 5 * 20;
         int color = KatanaTint.CHOICES[i].color();
         Theme.round(ctx, sx, sy, sx + 16, sy + 16, color);
         if ((color | 0xFF000000) == current) {
            Theme.outline(ctx, sx - 1, sy - 1, sx + 16 + 1, sy + 16 + 1, -1);
         } else if (i == hovered) {
            Theme.outline(ctx, sx - 1, sy - 1, sx + 16 + 1, sy + 16 + 1, -2130706433);
         }
      }
   }

   private static boolean isKatana(StyleCatalog.Style style) {
      return style != null && style.packName().equals("mace_astra_katana");
   }

   static void setFavoritesViewForTest(boolean on) {
      favorites = on;
   }

   void scrollForTest(float amount) {
      this.scroll = this.scrollTarget = Math.min(this.maxScroll(), this.scrollTarget + amount);
   }

   void openColorPickerForTest() {
      for (StylesScreen.Card card : this.entries) {
         if (isKatana(card.style())) {
            this.openColorPicker(this.gx1 + card.x() + this.cardW / 2, this.gy1 + card.y() + this.cardH / 2 - Math.round(this.scroll));
         }
      }
   }

   private void openColorPicker(int mx, int my) {
      int w = this.pickerW();
      int h = this.pickerH();
      this.picker = new int[]{Math.max(this.px + 4, Math.min(this.px + this.pw - w - 4, mx)), Math.max(this.py + 4, Math.min(this.py + this.ph - h - 4, my))};
   }

   static boolean shown(String part) {
      return !ModConfig.get().hiddenMenu.contains(part);
   }

   private void renderHeader(GuiGraphics ctx, int mouseX, int mouseY, float dt) {
      if (this.favW > 0) {
         this.renderFavButton(ctx, mouseX, mouseY, dt);
      }

      if (this.cosX2 > this.cosX1) {
         this.renderCosButton(ctx, mouseX, mouseY, dt);
      }

      this.renderPlusAndSearch(ctx, mouseX, mouseY, dt);
   }

   private void renderFavButton(GuiGraphics ctx, int mouseX, int mouseY, float dt) {
      boolean fHover = inside(mouseX, mouseY, this.favX1, this.searchY, this.favX2, this.searchY + 16);
      this.favHover = approach(this.favHover, fHover ? 1.0F : 0.0F, dt * 12.0F);
      int favBg = favorites ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, this.favHover) : Theme.lerpColor(Theme.FIELD, Theme.CARD_HOVER, this.favHover);
      Theme.round(ctx, this.favX1, this.searchY, this.favX2, this.searchY + 16, favBg);
      int starColor = favorites ? -1 : -14020;
      ctx.drawString(this.font, "★", this.favX1 + 5, this.searchY + 4, starColor, false);
      if (this.favW > 30) {
         ctx.drawString(
            this.font, Lang.t("Favorites", "Favoriten"), this.favX1 + 16, this.searchY + 4, favorites ? -1 : (fHover ? -920842 : -6511697), false
         );
      }
   }

   private void renderCosButton(GuiGraphics ctx, int mouseX, int mouseY, float dt) {
      boolean cHover = inside(mouseX, mouseY, this.cosX1, this.searchY, this.cosX2, this.searchY + 16);
      this.cosHover = approach(this.cosHover, cHover ? 1.0F : 0.0F, dt * 12.0F);
      Theme.round(ctx, this.cosX1, this.searchY, this.cosX2, this.searchY + 16, Theme.lerpColor(Theme.FIELD, Theme.CARD_HOVER, this.cosHover));
      Matrix3x2fStack im = ctx.pose();
      im.pushMatrix();
      im.translate(this.cosX1 + 2.5F, this.searchY + 1.5F);
      im.scale(0.203125F, 0.203125F);
      ctx.blit(RenderPipelines.GUI_TEXTURED, cosmeticsIcon(), 0, 0, 0.0F, 0.0F, 64, 64, 64, 64, 64, 64, cHover ? -1 : -2565916);
      im.popMatrix();
      if (this.cosX2 - this.cosX1 > 30) {
         ctx.drawString(this.font, "Cosmetics", this.cosX1 + 17, this.searchY + 4, cHover ? -920842 : -6511697, false);
      }
   }

   void clickCountForTest() {
      this.mouseClickedScaled(new MouseButtonEvent((this.countLeft + this.countRight) / 2.0, this.py + 18, new MouseButtonInfo(1, 0)), false);
   }

   private boolean overCount(double mx, double my) {
      return !this.editingDock && this.picker == null && Theme.overCount(mx, my, this.countLeft, this.countRight, this.py);
   }

   private void renderPlusAndSearch(GuiGraphics ctx, int mouseX, int mouseY, float dt) {
      boolean pHover = inside(mouseX, mouseY, this.plusX1, this.searchY, this.plusX1 + 16, this.searchY + 16);
      this.plusHover = approach(this.plusHover, pHover ? 1.0F : 0.0F, dt * 12.0F);
      Theme.round(ctx, this.plusX1, this.searchY, this.plusX1 + 16, this.searchY + 16, Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, this.plusHover));
      ctx.fill(this.plusX1 + 4, this.searchY + 7, this.plusX1 + 12, this.searchY + 9, -1);
      if (!this.hubOpen) {
         ctx.fill(this.plusX1 + 7, this.searchY + 4, this.plusX1 + 9, this.searchY + 12, -1);
      }

      String title = "ASTRA";
      int tx = this.plusX1 + 16 + 8;
      Theme.gradientText(ctx, this.font, title, tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      int sep = tx + this.font.width(title) + 6;
      String sub = this.hubOpen
         ? Lang.t("SETTINGS", "EINSTELLUNGEN")
         : "" + Lang.t("TEXTURE STYLES", "TEXTUR-STYLES");
      this.countRight = Theme.logoLabel(ctx, this.font, sub, sep, this.py, this.cosX1 - 6, this.overCount(mouseX, mouseY));
      this.countLeft = sep;
      if (this.searchW > 0) {
         EditBox field = this.hubOpen ? this.hubSearch : this.search;
         Theme.round(ctx, this.searchX, this.searchY, this.searchX + this.searchW, this.searchY + 16, Theme.FIELD);
         if (field.isFocused()) {
            Theme.accentOutline(ctx, this.searchX, this.searchY, this.searchX + this.searchW, this.searchY + 16, 1.0F);
         }

         int lx = this.searchX + 5;
         int ly = this.searchY + 4;
         int lc = field.isFocused() ? Theme.ACCENT_SOFT : -10525067;
         ctx.fill(lx + 1, ly, lx + 5, ly + 1, lc);
         ctx.fill(lx + 1, ly + 5, lx + 5, ly + 6, lc);
         ctx.fill(lx, ly + 1, lx + 1, ly + 5, lc);
         ctx.fill(lx + 5, ly + 1, lx + 6, ly + 5, lc);
         ctx.fill(lx + 5, ly + 6, lx + 6, ly + 7, lc);
         ctx.fill(lx + 6, ly + 7, lx + 7, ly + 8, lc);
      }
   }

   private String renderDock(GuiGraphics ctx, int mouseX, int mouseY, Set<String> enabled, float dt) {
      float max = this.dockMaxScroll();
      this.dockScrollTarget = Math.max(0.0F, Math.min(max, this.dockScrollTarget));
      this.dockScroll = this.dockScroll + (this.dockScrollTarget - this.dockScroll) * (1.0F - (float)Math.exp(-dt * 16.0F));
      if (Math.abs(this.dockScrollTarget - this.dockScroll) < 0.2F) {
         this.dockScroll = this.dockScrollTarget;
      }

      boolean mouseInDock = inside(mouseX, mouseY, this.dockX1, this.dockY1, this.dockX2, this.dockY2);
      ModConfig c = ModConfig.get();
      float op = c.dockOpacity;
      if (this.dFree && !"none".equals(c.dockBackground)) {
         Theme.round(ctx, this.dockX1 - 4, this.dockY1 - 4, this.dockX2 + 4, this.dockY2 + (this.dVertical ? 4 : 6), Theme.withAlpha(-15987438, 0.85F * op));
      }

      String tip = null;
      int step = this.dockStep();
      if (this.dVertical) {
         ctx.enableScissor(this.dockX1 - 2, this.dockY1, this.dockX2 + 4, this.dockY2);
      } else {
         ctx.enableScissor(this.dockX1, this.dockY1 - 2, this.dockX2, this.dockY2 + 4);
      }

      for (int i = 0; i < GROUPS.length; i++) {
         StyleCatalog.Category[] group = GROUPS[i];
         int off = i * step - Math.round(this.dockScroll);
         int x1 = this.dVertical ? this.dockX1 : this.dockX1 + off;
         int y1 = this.dVertical ? this.dockY1 + off : this.dockY1;
         int x2 = x1 + this.dItemW;
         int y2 = y1 + this.dItemH;
         if (this.dVertical ? y2 >= this.dockY1 && y1 <= this.dockY2 : x2 >= this.dockX1 && x1 <= this.dockX2) {
            boolean hovered = mouseInDock && !this.editingDock && inside(mouseX, mouseY, x1, y1, x2, y2);
            boolean selected = indexOf(this.category) == i && !this.listMode();
            this.categoryHover[i] = approach(this.categoryHover[i], hovered ? 1.0F : 0.0F, dt * 12.0F);
            String active = c.dockBackground;
            switch (active) {
               case "dark":
                  Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-15724008, (selected ? 0.95F : 0.7F + 0.2F * this.categoryHover[i]) * op));
                  break;
               case "glass":
                  Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-1, (selected ? 0.24F : 0.1F + 0.08F * this.categoryHover[i]) * op));
                  Theme.outline(ctx, x1, y1, x2, y2, Theme.withAlpha(-1, 0.25F * op));
                  break;
               case "none":
                  if (this.categoryHover[i] > 0.01F) {
                     Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-1, 0.1F * this.categoryHover[i] * op));
                  }
                  break;
               default:
                  int bg = selected ? Theme.ITEM_SELECTED : Theme.lerpColor(Theme.CARD, Theme.CARD_HOVER, this.categoryHover[i]);
                  Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(bg, (bg >>> 24) / 255.0F * op));
            }

            if (selected) {
               Theme.accentOutline(ctx, x1, y1, x2, y2, 0.9F * Math.max(0.5F, op));
               if (this.dVertical) {
                  Theme.round(ctx, x1 - 3, y1 + 3, x1 - 1, y2 - 3, Theme.ACCENT_B);
               } else {
                  Theme.hGradient(ctx, x1 + 3, y2 + 2, x2 - 3, y2 + 4, Theme.ACCENT_A, Theme.ACCENT_B);
               }
            }

            this.crispItem(ctx, icon(group[0]), x1 + this.dCell / 2.0F, y1 + this.dCell / 2.0F, this.dCell * 22.0F / 28.0F);
            active = groupActiveName(group, enabled);
            if (active != null) {
               ctx.fill(x1 + this.dCell - 5, y1 + 2, x1 + this.dCell - 2, y1 + 5, Theme.ACCENT_B);
            }

            int total = 0;

            for (StyleCatalog.Category g : group) {
               total += categoryCount(g);
            }

            if (c.dockCounts) {
               String n = String.valueOf(total);
               float ts = this.dCell >= 32 ? 0.75F : 0.5F;
               Theme.smallText(
                  ctx,
                  this.font,
                  n,
                  Math.round(x1 + this.dCell - 2 - this.font.width(n) * ts),
                  Math.round(y1 + this.dCell - 2 - 8.0F * ts),
                  -1,
                  ts,
                  true
               );
            }

            if (c.dockNames) {
               String name = groupName(group);
               if (this.dVertical) {
                  float ts = 0.75F;
                  String cut = this.font.plainSubstrByWidth(name, Math.round((this.dItemW - this.dCell - 6) / ts));
                  Theme.smallText(
                     ctx, this.font, cut, x1 + this.dCell + 3, Math.round(y1 + this.dCell / 2.0F - 3.0F), selected ? -920842 : -10525067, ts, false
                  );
               } else {
                  float ts = 0.5F;
                  String cut = this.font.plainSubstrByWidth(name, Math.round((this.dCell + this.dGap - 1) / ts));
                  Theme.smallText(
                     ctx,
                     this.font,
                     cut,
                     Math.round(x1 + this.dCell / 2.0F - this.font.width(cut) * ts / 2.0F),
                     y1 + this.dCell + 1,
                     selected ? -920842 : -10525067,
                     ts,
                     false
                  );
               }
            }

            if (hovered) {
               tip = groupName(group) + "  (" + total + ")  ·  " + Lang.t("Right-click: customize bar", "Rechtsklick: Leiste anpassen");
            }
         }
      }

      ctx.disableScissor();
      if (max > 0.0F && !this.dFree) {
         int edge = Theme.withAlpha(Theme.PANEL | 0xFF000000, 0.95F);
         int clear = Theme.PANEL & 16777215;
         if (this.dVertical) {
            if (this.dockScroll > 1.0F) {
               ctx.fillGradient(this.dockX1 - 2, this.dockY1, this.dockX2 + 4, this.dockY1 + 16, edge, clear);
            }

            if (this.dockScroll < max - 1.0F) {
               ctx.fillGradient(this.dockX1 - 2, this.dockY2 - 16, this.dockX2 + 4, this.dockY2, clear, edge);
            }
         } else {
            if (this.dockScroll > 1.0F) {
               Theme.hGradient(ctx, this.dockX1, this.dockY1 - 2, this.dockX1 + 16, this.dockY2 + 4, edge, clear);
            }

            if (this.dockScroll < max - 1.0F) {
               Theme.hGradient(ctx, this.dockX2 - 16, this.dockY1 - 2, this.dockX2, this.dockY2 + 4, clear, edge);
            }
         }
      }

      return tip;
   }

   private int dockStep() {
      return (this.dVertical ? this.dItemH : this.dItemW) + this.dGap;
   }

   private int dockContent() {
      return GROUPS.length * ((this.dVertical ? this.dItemH : this.dItemW) + this.dGap) - this.dGap;
   }

   private void relayoutDock() {
      this.layout();
      this.rebuildEntries();
      this.placeSearchFields();
      this.revealDock(false);
   }

   private void stopEditingDock() {
      this.editingDock = false;
      this.draggingDock = false;
      ModConfig.get().save();
   }

   private void renderDockEditor(GuiGraphics ctx, int mx, int my) {
      this.editHots.clear();
      ModConfig c = ModConfig.get();
      float pulse = 0.65F + 0.35F * (float)Math.sin(Util.getMillis() / 250.0);
      Theme.outline(ctx, this.dockX1 - 5, this.dockY1 - 5, this.dockX2 + 5, this.dockY2 + (this.dVertical ? 5 : 7), Theme.withAlpha(Theme.ACCENT_B, pulse));
      if (this.draggingDock && this.dockGuideX >= 0) {
         ctx.fill(this.dockGuideX, 0, this.dockGuideX + 1, this.vh, Theme.withAlpha(Theme.ACCENT_B, 0.9F));
      }

      if (this.draggingDock && this.dockGuideY >= 0) {
         ctx.fill(0, this.dockGuideY, this.vw, this.dockGuideY + 1, Theme.withAlpha(Theme.ACCENT_B, 0.9F));
      }

      int place = this.placeRowWidth();
      int ew = Math.min(this.vw - 12, Math.max(344, place + 16));
      boolean wrapDir = this.dFree && place + 16 > ew;
      int eh = 150 + (wrapDir ? 18 : 0);
      boolean dockLow = (this.dockY1 + this.dockY2) / 2 > this.vh / 2;
      this.editX1 = Math.max(6, Math.min(this.vw - 6 - ew, this.px + (this.pw - ew) / 2));
      this.editY1 = dockLow ? Math.max(6, this.py + 30 + 8) : Math.min(this.vh - 6 - eh, this.py + this.ph - 30 - eh);
      if (this.editY1 < this.dockY2 + 8 && this.editY1 + eh > this.dockY1 - 8 && this.editX1 < this.dockX2 && this.editX1 + ew > this.dockX1) {
         this.editY1 = dockLow ? Math.max(6, this.dockY1 - 12 - eh) : Math.min(this.vh - 6 - eh, this.dockY2 + 12);
      }

      this.editX2 = this.editX1 + ew;
      this.editY2 = this.editY1 + eh;
      Theme.windowShadow(ctx, this.editX1, this.editY1, this.editX2, this.editY2);
      Theme.window(ctx, this.editX1, this.editY1, this.editX2, this.editY2, 22);
      int x = this.editX1 + 8;
      int y = this.editY1 + 4;
      Theme.label(ctx, this.font, Lang.t("CATEGORY BAR", "KATEGORIE-LEISTE"), x, y + 4, -920842);
      int rx = this.editX2 - 8;
      rx = this.editButtonRight(ctx, rx, y, Lang.t("Done", "Fertig"), true, mx, my, this::stopEditingDock);
      this.editButtonRight(ctx, rx - 4, y, Lang.t("Reset", "Zurücksetzen"), false, mx, my, () -> {
         ModConfig d = new ModConfig();
         c.dockMode = d.dockMode;
         c.dockFreeVertical = d.dockFreeVertical;
         c.dockFreeX = d.dockFreeX;
         c.dockFreeY = d.dockFreeY;
         c.dockSize = d.dockSize;
         c.dockGap = d.dockGap;
         c.dockBackground = d.dockBackground;
         c.dockOpacity = d.dockOpacity;
         c.dockNames = d.dockNames;
         c.dockCounts = d.dockCounts;
      });
      y += 24;
      int lx = this.editLabel(ctx, x, y, Lang.t("Place", "Platz"));
      lx = this.editButton(ctx, lx, y, Lang.t("Title row", "Titelzeile"), dTitle(), mx, my, () -> c.dockMode = "title") + 3;
      lx = this.editButton(ctx, lx, y, Lang.t("Top", "Oben"), "top".equals(c.dockMode), mx, my, () -> c.dockMode = "top") + 3;
      lx = this.editButton(ctx, lx, y, Lang.t("Left", "Links"), "left".equals(c.dockMode), mx, my, () -> c.dockMode = "left") + 3;
      lx = this.editButton(ctx, lx, y, Lang.t("Free", "Frei"), this.dFree, mx, my, () -> c.dockMode = "free") + 10;
      if (wrapDir) {
         y += 18;
         lx = this.editLabel(ctx, x, y, Lang.t("Direction", "Richtung"));
      }

      if (this.dFree) {
         lx = this.editButton(ctx, lx, y, Lang.t("Horizontal", "Waagerecht"), !c.dockFreeVertical, mx, my, () -> c.dockFreeVertical = false) + 3;
         this.editButton(ctx, lx, y, Lang.t("Vertical", "Senkrecht"), c.dockFreeVertical, mx, my, () -> c.dockFreeVertical = true);
      }

      y += 18;
      lx = this.editLabel(ctx, x, y, Lang.t("Size", "Größe"));
      lx = this.editStepper(
         ctx, lx, y, c.dockSize + " px", mx, my, () -> c.dockSize = Math.max(20, c.dockSize - 2), () -> c.dockSize = Math.min(44, c.dockSize + 2)
      );
      lx = this.editLabel(ctx, lx + 12, y, Lang.t("Spacing", "Abstand"));
      this.editStepper(ctx, lx, y, c.dockGap + " px", mx, my, () -> c.dockGap = Math.max(0, c.dockGap - 1), () -> c.dockGap = Math.min(12, c.dockGap + 1));
      y += 18;
      lx = this.editLabel(ctx, x, y, Lang.t("Background", "Hintergrund"));
      String[][] bgs = new String[][]{{"card", "Cards", "Karten"}, {"dark", "Dark", "Dunkel"}, {"glass", "Glass", "Glas"}, {"none", "None", "Keiner"}};

      for (String[] b : bgs) {
         lx = this.editButton(ctx, lx, y, Lang.t(b[1], b[2]), b[0].equals(c.dockBackground), mx, my, () -> c.dockBackground = b[0]) + 3;
      }

      y += 18;
      lx = this.editLabel(ctx, x, y, Lang.t("Opacity", "Deckkraft"));
      this.editStepper(
         ctx,
         lx,
         y,
         Math.round(c.dockOpacity * 100.0F) + "%",
         mx,
         my,
         () -> c.dockOpacity = Math.max(0.1F, Math.round((c.dockOpacity - 0.1F) * 10.0F) / 10.0F),
         () -> c.dockOpacity = Math.min(1.0F, Math.round((c.dockOpacity + 0.1F) * 10.0F) / 10.0F)
      );
      y += 18;
      lx = this.editLabel(ctx, x, y, Lang.t("Show", "Zeigen"));
      lx = this.editButton(ctx, lx, y, Lang.t("Names", "Namen"), c.dockNames, mx, my, () -> c.dockNames = !c.dockNames) + 3;
      this.editButton(ctx, lx, y, Lang.t("Number of styles", "Anzahl Styles"), c.dockCounts, mx, my, () -> c.dockCounts = !c.dockCounts);
      y += 20;
      Theme.smallText(
         ctx,
         this.font,
         Lang.t(
            "Drag the bar = move it freely  ·  Mouse wheel on it = size  ·  Esc = done",
            "Leiste ziehen = frei verschieben  ·  Mausrad darauf = Größe  ·  Esc = fertig"
         ),
         x,
         y,
         -10525067,
         0.75F,
         false
      );
   }

   private int placeRowWidth() {
      int w = Math.max(64, this.font.width(Lang.t("Place", "Platz")) + 6);

      for (String s : new String[]{Lang.t("Title row", "Titelzeile"), Lang.t("Top", "Oben"), Lang.t("Left", "Links"), Lang.t("Free", "Frei")}) {
         w += this.font.width(s) + 10 + 3;
      }

      if (this.dFree) {
         w += 7
            + this.font.width(Lang.t("Horizontal", "Waagerecht"))
            + 10
            + 3
            + this.font.width(Lang.t("Vertical", "Senkrecht"))
            + 10;
      }

      return w;
   }

   private int editLabel(GuiGraphics ctx, int x, int y, String text) {
      ctx.drawString(this.font, text, x, y + 4, -10525067, false);
      return x + Math.max(64, this.font.width(text) + 6);
   }

   private int editButton(GuiGraphics ctx, int x, int y, String text, boolean active, int mx, int my, Runnable action) {
      int w = this.font.width(text) + 10;
      boolean hover = inside(mx, my, x, y, x + w, y + 15);
      int bg = active ? Theme.withAlpha(Theme.ACCENT_A, hover ? 1.0F : 0.85F) : Theme.withAlpha(-1, hover ? 0.16F : 0.07F);
      Theme.round(ctx, x, y, x + w, y + 15, bg);
      ctx.drawString(this.font, text, x + 5, y + 4, active ? -1 : -920842, false);
      this.editHots.add(new StylesScreen.HubHot(x, y, x + w, y + 15, () -> {
         action.run();
         if (this.editingDock) {
            this.relayoutDock();
         }
      }));
      return x + w;
   }

   private int editButtonRight(GuiGraphics ctx, int right, int y, String text, boolean active, int mx, int my, Runnable action) {
      int w = this.font.width(text) + 10;
      this.editButton(ctx, right - w, y, text, active, mx, my, action);
      return right - w;
   }

   private int editStepper(GuiGraphics ctx, int x, int y, String value, int mx, int my, Runnable minus, Runnable plus) {
      x = this.editButton(ctx, x, y, "-", false, mx, my, minus) + 3;
      int w = Math.max(34, this.font.width(value) + 6);
      ctx.drawString(this.font, value, x + (w - this.font.width(value)) / 2, y + 4, -920842, false);
      return this.editButton(ctx, x + w + 3, y, "+", false, mx, my, plus);
   }

   private boolean dockEditorClick(double mx, double my, int button) {
      if (button == 1) {
         this.stopEditingDock();
         return true;
      } else if (button != 0) {
         return true;
      } else {
         for (StylesScreen.HubHot h : List.copyOf(this.editHots)) {
            if (inside(mx, my, h.x1(), h.y1(), h.x2(), h.y2())) {
               this.playClick();
               h.action().run();
               return true;
            }
         }

         if (inside(mx, my, this.editX1, this.editY1, this.editX2, this.editY2)) {
            return true;
         } else {
            if (inside(mx, my, this.dockX1 - 5, this.dockY1 - 5, this.dockX2 + 5, this.dockY2 + 7)) {
               this.draggingDock = true;
               this.dockGrabX = mx - this.dockX1;
               this.dockGrabY = my - this.dockY1;
            }

            return true;
         }
      }
   }

   private void dragDock(double mx, double my) {
      ModConfig c = ModConfig.get();
      if (!this.dFree) {
         c.dockFreeVertical = this.dVertical;
         c.dockMode = "free";
         this.relayoutDock();
      }

      int w = this.dockX2 - this.dockX1;
      int h = this.dockY2 - this.dockY1;
      int x = (int)Math.round(mx - Math.min(this.dockGrabX, (double)(w - 1)));
      int y = (int)Math.round(my - Math.min(this.dockGrabY, (double)(h - 1)));
      this.dockGuideX = -1;
      this.dockGuideY = -1;
      int[][] xs = new int[][]{{10, 10}, {this.vw - 10 - w, this.vw - 10}, {(this.vw - w) / 2, this.vw / 2}};

      for (int[] s : xs) {
         if (Math.abs(x - s[0]) <= 6) {
            x = s[0];
            this.dockGuideX = s[1];
         }
      }

      int[][] ys = new int[][]{{10, 10}, {this.vh - 10 - h, this.vh - 10}, {(this.vh - h) / 2, this.vh / 2}};

      for (int[] sx : ys) {
         if (Math.abs(y - sx[0]) <= 6) {
            y = sx[0];
            this.dockGuideY = sx[1];
         }
      }

      int rangeX = Math.max(0, this.vw - 20 - w);
      int rangeY = Math.max(0, this.vh - 20 - h);
      c.dockFreeX = rangeX == 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float)(x - 10) / rangeX));
      c.dockFreeY = rangeY == 0 ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float)(y - 10) / rangeY));
      this.layout();
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (this.draggingDock) {
         this.dragDock(click.x(), click.y());
         return true;
      } else {
         return this.options.mouseDragged(click.x(), click.y()) ? true : super.mouseDraggedScaled(click, dx, dy);
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      if (this.draggingDock) {
         this.draggingDock = false;
         this.dockGuideX = this.dockGuideY = -1;
         ModConfig.get().save();
         return true;
      } else {
         return this.options.mouseReleased() ? true : super.mouseReleasedScaled(click);
      }
   }

   void editDockForTest(boolean on) {
      this.editingDock = on;
      this.relayoutDock();
   }

   private static int categoryCount(StyleCatalog.Category c) {
      if (categoryCounts == null) {
         categoryCounts = new int[StyleCatalog.Category.values().length];

         for (StyleCatalog.Style s : StyleCatalog.all()) {
            if (StudioClient.isAvailable(s) && !StyleArchive.isArchived(s)) {
               categoryCounts[s.category().ordinal()]++;
            }
         }
      }

      return categoryCounts[c.ordinal()];
   }

   private static String groupActiveName(StyleCatalog.Category[] group, Set<String> enabled) {
      List<String> names = new ArrayList<>();

      for (StyleCatalog.Category g : group) {
         String a = activeName(g, enabled);
         if (a != null) {
            names.add(a);
         }
      }

      return names.isEmpty() ? null : String.join(", ", names);
   }

   private float dockMaxScroll() {
      return Math.max(0, this.dockContent() - (this.dVertical ? this.dockY2 - this.dockY1 : this.dockX2 - this.dockX1));
   }

   private void revealDock(boolean smooth) {
      int left = indexOf(this.category) * this.dockStep();
      int visible = this.dVertical ? this.dockY2 - this.dockY1 : this.dockX2 - this.dockX1;
      int item = this.dVertical ? this.dItemH : this.dItemW;
      float target = this.dockScrollTarget;
      if (left < target) {
         target = left;
      }

      if (left + item > target + visible) {
         target = left + item - visible;
      }

      this.dockScrollTarget = Math.max(0.0F, Math.min(this.dockMaxScroll(), target));
      if (!smooth) {
         this.dockScroll = this.dockScrollTarget;
      }
   }

   private void stepCategory(int dir) {
      int next = Math.floorMod(indexOf(this.category) + dir, GROUPS.length);
      this.switchCategory(GROUPS[next][0]);
      this.revealDock(true);
   }

   private String renderGrid(GuiGraphics ctx, int mouseX, int mouseY, Set<String> enabled, float dt, float time) {
      int hy = this.titleY + 4;
      StyleCatalog.Category[] group = groupOf(this.category);
      String heading = (this.searching()
            ? (archiveView ? Lang.t("Search in archive", "Suche im Archiv") : Lang.t("Search", "Suche"))
            : (archiveView ? Lang.t("Archive", "Archiv") : (favorites ? Lang.t("★ Favorites", "★ Favoriten") : groupName(group))))
         .toUpperCase(Locale.ROOT);
      boolean inRow = dTitle() && !this.dFree && !this.dVertical;
      if (inRow) {
         heading = Theme.ellipsize(this.font, heading, Math.max(20, this.dockX1 - 14 - this.gx1));
      }

      Theme.label(ctx, this.font, heading, this.gx1, hy, -920842);
      int count = this.listMode() ? this.entries.size() : this.entries.size() - group.length - this.recentCount;
      String info = this.searching() ? count + Lang.t(count == 1 ? " result" : " results", " Treffer") : count + " Styles";
      int infoX = this.gx1 + 6 + this.font.width(heading) + 6;
      if (shown("count") && (!inRow || infoX + this.font.width(info) * 0.75F < this.dockX1 - 4)) {
         Theme.smallText(ctx, this.font, info, infoX, hy + 2, -10525067, 0.75F, false);
      }

      int rightEdge = this.gx2;
      if (!this.listMode()) {
         rightEdge = this.prevX1 - 8;
         this.prevHover = approach(
            this.prevHover, inside(mouseX, mouseY, this.prevX1, this.titleY, this.prevX1 + 16, this.titleY + 16) ? 1.0F : 0.0F, dt * 12.0F
         );
         this.nextHover = approach(
            this.nextHover, inside(mouseX, mouseY, this.nextX1, this.titleY, this.nextX1 + 16, this.titleY + 16) ? 1.0F : 0.0F, dt * 12.0F
         );
         this.arrowButton(ctx, this.prevX1, this.titleY, "‹", this.prevHover);
         this.arrowButton(ctx, this.nextX1, this.titleY, "›", this.nextHover);
      }

      this.archX1 = this.archX2 = -1;
      if (shown("archive") && (archiveView || this.archiveCount > 0)) {
         String label = archiveView ? Lang.t("‹ Back", "‹ Zurück") : Lang.t("Archive ", "Archiv ") + this.archiveCount;
         int w = this.font.width(label) + (archiveView ? 10 : 22);
         this.archX2 = this.listMode() ? this.gx2 - 6 : this.prevX1 - 6;
         this.archX1 = this.archX2 - w;
         boolean aHover = inside(mouseX, mouseY, this.archX1, this.titleY, this.archX2, this.titleY + 16);
         this.archHover = approach(this.archHover, aHover ? 1.0F : 0.0F, dt * 12.0F);
         Theme.round(
            ctx,
            this.archX1,
            this.titleY,
            this.archX2,
            this.titleY + 16,
            archiveView ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, this.archHover) : Theme.lerpColor(Theme.FIELD, Theme.CARD_HOVER, this.archHover)
         );
         int tx = this.archX1 + 5;
         int col = !archiveView && !aHover ? -6511697 : -1;
         if (!archiveView) {
            drawBox(ctx, this.archX1 + 5, this.titleY + 4, col);
            tx = this.archX1 + 17;
         }

         ctx.drawString(this.font, label, tx, this.titleY + 4, col, false);
      }

      float max = this.maxScroll();
      this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget));
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * (1.0F - (float)Math.exp(-dt * 16.0F));
      if (Math.abs(this.scrollTarget - this.scroll) < 0.2F) {
         this.scroll = this.scrollTarget;
      }

      String tooltip = null;
      boolean mouseInGrid = inside(mouseX, mouseY, this.gx1, this.gy1, this.gx2, this.gy2);
      ctx.enableScissor(this.gx1, this.gy1, this.gx2, this.gy2);
      this.options.begin();

      for (StylesScreen.OptionBar b : this.optionBars) {
         this.options
            .render(
               ctx,
               this.font,
               b.cat(),
               this.gx1,
               this.gy1 + b.y() - Math.round(this.scroll),
               this.cols * (this.cardW + 6) - 6,
               mouseX,
               mouseY,
               this.gy1,
               this.gy2
            );
      }

      for (StylesScreen.Section s : this.sections) {
         int y = this.gy1 + s.y() - Math.round(this.scroll);
         if (y <= this.gy2 && y + 18 >= this.gy1) {
            String name = Lang.category(s.cat());
            Theme.label(ctx, this.font, name, this.gx1 + 1, y + 2, Theme.ACCENT_SOFT);
            int nameW = this.font.width(name) + 6;
            Theme.smallText(ctx, this.font, s.count() + " Styles", this.gx1 + nameW + 6, y + 4, -10525067, 0.75F, false);
            ctx.fill(this.gx1, y + 13, this.gx2 - 6, y + 14, Theme.withAlpha(-1, 0.12F));
         }
      }

      this.hideX1 = -1;
      if (this.recentY >= 0) {
         int y = this.gy1 + this.recentY - Math.round(this.scroll);
         if (y <= this.gy2 && y + 18 >= this.gy1) {
            String name = Lang.t("Recently used", "Zuletzt benutzt");
            Theme.label(ctx, this.font, name, this.gx1 + 1, y + 2, Theme.ACCENT_SOFT);
            String hide = Lang.t("Hide", "Ausblenden");
            int hw = Math.round(this.font.width(hide) * 0.75F);
            this.hideX2 = this.gx1 + this.cols * (this.cardW + 6) - 6;
            this.hideX1 = this.hideX2 - hw - 4;
            this.hideY = y;
            boolean over = mouseInGrid && inside(mouseX, mouseY, this.hideX1, y, this.hideX2, y + 12);
            Theme.smallText(ctx, this.font, hide, this.hideX1 + 2, y + 4, over ? -1 : -6511697, 0.75F, false);
            ctx.fill(this.gx1, y + 13, this.gx2 - 6, y + 14, Theme.withAlpha(-1, 0.12F));
         }
      }

      for (int ci = 0; ci < this.entries.size(); ci++) {
         StylesScreen.Card card = this.entries.get(ci);
         int x1 = this.gx1 + card.x();
         int y1 = this.gy1 + card.y() - Math.round(this.scroll);
         if (drawAllForTest || y1 <= this.gy2 && y1 + this.cardH >= this.gy1) {
            boolean hovered = mouseInGrid && inside(mouseX, mouseY, x1, y1, x1 + this.cardW, y1 + this.cardH);
            String t = this.renderCard(ctx, card.cat(), card.style(), x1, y1, hovered, enabled, dt, time, ci < this.recentCount ? "recent:" : "");
            if (t != null) {
               tooltip = t;
            }
         }
      }

      ctx.disableScissor();
      int edge = Theme.PANEL;
      int clear = Theme.PANEL & 16777215;
      if (this.scroll > 1.0F) {
         ctx.fillGradient(this.gx1, this.gy1, this.gx2 - 5, this.gy1 + 8, edge, clear);
      }

      if (this.scroll < max - 1.0F) {
         ctx.fillGradient(this.gx1, this.gy2 - 8, this.gx2 - 5, this.gy2, clear, edge);
      }

      if (max > 0.0F) {
         int trackH = this.gy2 - this.gy1;
         float contentH = trackH + max;
         int thumbH = Math.max(14, Math.round(trackH * trackH / contentH));
         int thumbY = this.gy1 + Math.round((trackH - thumbH) * (this.scroll / max));
         ctx.fill(this.gx2 - 3, thumbY, this.gx2 - 1, thumbY + thumbH, mouseInGrid ? -11117456 : -12959920);
      }

      if (this.entries.isEmpty()) {
         String msg = archiveView && !this.searching()
            ? Lang.t("The archive is empty - hover a style and click the box.", "Das Archiv ist leer - fahr über einen Style und klick auf die Kiste.")
            : (
               favorites && !this.searching()
                  ? Lang.t("No favorites yet - click the ☆ on a style.", "Noch keine Favoriten - klick auf den ☆ bei einem Style.")
                  : Lang.t("No styles found", "Keine Styles gefunden")
            );
         ctx.drawString(this.font, msg, (this.gx1 + this.gx2 - this.font.width(msg)) / 2, (this.gy1 + this.gy2) / 2 - 4, -10525067, false);
      }

      return tooltip;
   }

   private String renderCard(
      GuiGraphics ctx,
      StyleCatalog.Category cat,
      StyleCatalog.Style style,
      int x1,
      int y1,
      boolean hovered,
      Set<String> enabled,
      float dt,
      float time,
      String hoverPrefix
   ) {
      String key = hoverPrefix + (style == null ? "standard_" + cat.id : style.packName());
      float hover = approach(this.cardHover.getOrDefault(key, 0.0F), hovered ? 1.0F : 0.0F, dt * 10.0F);
      this.cardHover.put(key, hover);
      boolean active = style == null ? activeName(cat, enabled) == null : enabled.contains(StyleSwitcher.packId(style));
      int x2 = x1 + this.cardW;
      int y2 = y1 + this.cardH;
      Theme.chamfer(ctx, x1, y1, x2, y2, Theme.cut(this.cardW, this.cardH), Theme.lerpColor(Theme.CARD, Theme.CARD_HOVER, hover));
      int bx1 = x1 + 4;
      int by1 = y1 + 4;
      int bx2 = x2 - 4;
      int by2 = y2 - 4;
      // the card preview stage every style and cosmetic card shares (docs/previews.md); the live preview brings its light
      com.astra.studio.preview.CardPreview.stage(ctx, bx1, by1, bx2 - bx1, by2 - by1, hover, active, Theme.ACCENT_A, false);
      ctx.enableScissor(bx1, by1, bx2, by2);
      StylePreviews.draw(ctx, cat, style == null ? null : style.packName(), bx1, by1, bx2 - bx1, by2 - by1, time, hover);
      ctx.disableScissor();
      Theme.glass(ctx, x1, y1, x2, y2, hovered);
      if (active) {
         int r = 17;

         for (int i = 0; i < r; i++) {
            ctx.fill(bx1, by1 + i, bx1 + r - i, by1 + i + 1, Theme.accent((float)i / r));
         }

         Theme.smallText(ctx, this.font, "✔", bx1 + 2, by1 + 1.5F, -1, 0.75F, false);
      }

      if (style != null && shown("stars")) {
         int[] star = this.starRect(x1, y1);
         boolean fav = isFavorite(style);
         if (fav || hovered) {
            boolean overStar = hovered && inside(this.lastMouseX, this.lastMouseY, star[0], star[1], star[2], star[3]);
            int color = fav ? -14020 : (overStar ? -1 : -1325400065);
            ctx.drawString(this.font, fav ? "★" : "☆", star[0] + 2, star[1] + 2, color, true);
         }
      }

      String archTip = null;
      if (style != null && shown("archive") && (hovered || archiveView)) {
         int[] ar = this.archiveRect(x1, y1);
         boolean over = hovered && inside(this.lastMouseX, this.lastMouseY, ar[0], ar[1], ar[2], ar[3]);
         Theme.round(ctx, ar[0], ar[1], ar[2], ar[3], over ? Theme.withAlpha(Theme.ACCENT_A, 0.95F) : -1072688616);
         int col = over ? -1 : -788529153;
         if (archiveView) {
            drawRestore(ctx, ar[0] + 1, ar[1] + 2, col);
         } else {
            drawBox(ctx, ar[0] + 1, ar[1] + 2, col);
         }

         if (over) {
            archTip = archiveView
               ? Lang.t("Take back out of the archive", "Aus dem Archiv zurückholen")
               : Lang.t("Archive (hide from the list, not deleted)", "Archivieren (aus der Liste nehmen, nicht gelöscht)");
         }
      }

      if (style != null && shown("compare") && hovered && !archiveView) {
         int[] cr = this.compareRect(x1, y1);
         boolean overx = inside(this.lastMouseX, this.lastMouseY, cr[0], cr[1], cr[2], cr[3]);
         Theme.round(ctx, cr[0], cr[1], cr[2], cr[3], overx ? Theme.withAlpha(Theme.ACCENT_A, 0.95F) : -1072688616);
         int colx = overx ? -1 : -788529153;
         int ix = cr[0] + 2;
         int iy = cr[1] + 2;
         ctx.fill(ix, iy + 1, ix + 7, iy + 2, colx);
         ctx.fill(ix + 5, iy, ix + 6, iy + 3, colx);
         ctx.fill(ix, iy + 5, ix + 7, iy + 6, colx);
         ctx.fill(ix + 1, iy + 4, ix + 2, iy + 7, colx);
         if (overx) {
            archTip = Lang.t("Compare (two styles side by side)", "Vergleichen (zwei Styles nebeneinander)");
         }
      }

      String fpsTip = null;
      if (style != null && FpsCheck.active() && shown("fps")) {
         FpsCheck.Cost cost = FpsCheck.get(style);
         if (cost != null && (cost.level() != FpsCheck.Level.LIGHT || cat == StyleCatalog.Category.SKY)) {
            float sc = 0.6F;

            String dots = switch (cost.level()) {
               case LIGHT -> "●○○";
               case MEDIUM -> "●●○";
               case HEAVY -> "●●●";
            };
            String tag = "FPS " + dots;
            int tw = Math.round(this.font.width(tag) * sc) + 6;
            int tx1 = bx1 + 19;
            int ty1 = by1 + 3;
            Theme.round(ctx, tx1, ty1, tx1 + tw, ty1 + 9, -1072688616);
            Theme.smallText(ctx, this.font, tag, tx1 + 3, ty1 + 2, cost.color(), sc, false);
            if (hovered && inside(this.lastMouseX, this.lastMouseY, tx1, ty1, tx1 + tw, ty1 + 9)) {
               fpsTip = "FPS: " + cost.label() + " (" + cost.effect() + ") · " + cost.details();
            }
         }
      }

      if (isKatana(style)) {
         Theme.round(ctx, bx2 - 10, by1 + 15, bx2 - 3, by1 + 22, KatanaTint.color());
         if (hovered && this.picker == null) {
            float sc = 0.6F;
            String hint = Lang.t("Right-click: color", "Rechtsklick: Farbe");
            float hw = this.font.width(hint) * sc;
            ctx.fill(bx1, by2 - 9, bx2, by2, -1342177280);
            Theme.smallText(ctx, this.font, hint, bx1 + (bx2 - bx1 - hw) / 2.0F, by2 - 7, -1, sc, false);
         }
      }

      if (style == null || style.imported()) {
         float sc = 0.6F;
         String tag = style == null ? Lang.t("DEFAULT", "STANDARD") : Lang.t("OWN", "EIGENES");
         int tw = Math.round(this.font.width(tag) * sc) + 6;
         Theme.round(ctx, bx1 + 2, by2 - 10, bx1 + 2 + tw, by2 - 2, Theme.withAlpha(Theme.ACCENT_A, 0.9F));
         Theme.smallText(ctx, this.font, tag, bx1 + 5, by2 - 8, -1, sc, false);
      }

      if (this.listMode()) {
         float sc = 0.75F;
         String tag = Lang.category(cat);
         int tw = Math.round(this.font.width(tag) * sc) + 6;
         Theme.round(ctx, bx2 - 2 - tw, by2 - 12, bx2 - 2, by2 - 2, -1072688616);
         Theme.smallText(ctx, this.font, tag, bx2 - tw + 1, by2 - 10, -6511697, sc, false);
      }

      if (active) {
         Theme.accentOutline(ctx, x1, y1, x2, y2, 1.0F);
      }

      return archTip != null ? archTip : fpsTip;
   }

   private static Identifier cosmeticsIcon() {
      if (cosmeticsIcon != null) {
         return cosmeticsIcon;
      } else {
         BufferedImage img = new BufferedImage(64, 64, 2);
         Graphics2D g = img.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

         for (int side = -1; side <= 1; side += 2) {
            Path2D w = new Double();
            w.moveTo(3.0, 30.0);
            w.curveTo(10.0, 14.0, 22.0, 12.0, 30.0, 16.0);
            w.curveTo(29.0, 22.0, 26.0, 26.0, 22.0, 28.0);
            w.curveTo(23.0, 33.0, 19.0, 37.0, 15.0, 37.0);
            w.curveTo(15.0, 42.0, 10.0, 45.0, 5.0, 44.0);
            w.curveTo(3.0, 40.0, 2.0, 35.0, 3.0, 30.0);
            w.closePath();
            AffineTransform at = new AffineTransform();
            at.translate(32.0, 6.0);
            at.scale(side, 1.0);
            Shape s = at.createTransformedShape(w);
            g.setPaint(new GradientPaint(32.0F, 50.0F, new Color(-7643914, true), 32 + side * 28, 18.0F, new Color(-415532, true)));
            g.fill(s);
            g.setColor(new Color(255, 255, 255, 110));
            g.setStroke(new BasicStroke(1.4F, 1, 1));
            g.draw(at.createTransformedShape(new java.awt.geom.Line2D.Double(6.0, 31.0, 24.0, 21.0)));
            g.draw(at.createTransformedShape(new java.awt.geom.Line2D.Double(6.0, 36.0, 18.0, 30.0)));
            g.setColor(new Color(28, 10, 52, 235));
            g.setStroke(new BasicStroke(2.2F, 1, 1));
            g.draw(s);
         }

         g.setColor(new Color(255, 214, 90, 110));
         g.setStroke(new BasicStroke(8.0F));
         g.draw(new java.awt.geom.Ellipse2D.Double(19.0, 3.0, 26.0, 10.0));
         g.setPaint(new GradientPaint(19.0F, 3.0F, new Color(-2366, true), 45.0F, 13.0F, new Color(-675840, true)));
         g.setStroke(new BasicStroke(4.2F));
         g.draw(new java.awt.geom.Ellipse2D.Double(19.0, 3.0, 26.0, 10.0));
         g.dispose();
         NativeImage ni = new NativeImage(64, 64, true);

         for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
               ni.setPixel(x, y, img.getRGB(x, y));
            }
         }

         cosmeticsIcon = Identifier.fromNamespaceAndPath("astrax", "cosmetics_icon");
         Minecraft.getInstance().getTextureManager().register(cosmeticsIcon, Compat.smoothTexture("cosmetics icon", ni));
         return cosmeticsIcon;
      }
   }

   private void arrowButton(GuiGraphics ctx, int x, int y, String arrow, float hover) {
      Theme.round(ctx, x, y, x + 16, y + 16, Theme.lerpColor(Theme.CARD, Theme.CARD_HOVER, hover));
      if (hover > 0.02F) {
         Theme.accentOutline(ctx, x, y, x + 16, y + 16, hover);
      }

      ctx.drawString(this.font, arrow, x + (16 - this.font.width(arrow)) / 2 + 1, y + 4, Theme.lerpColor(-6511697, -920842, hover), false);
   }

   private void renderFooter(GuiGraphics ctx, int mouseX, int mouseY, float dt) {
      boolean waiting = !this.pending.isEmpty();
      String hint = waiting
         ? Lang.t("● New selection loads when you close (Done / Esc)", "● Neue Auswahl wird beim Schließen geladen (Fertig / Esc)")
         : Lang.t(
            "Mouse wheel: scroll  ·  ←→: category  ·  Drag the top bar: move  ·  Esc: close",
            "Mausrad: scrollen  ·  ←→: Kategorie  ·  Oben ziehen: verschieben  ·  Esc: schließen"
         );
      if (!waiting && this.font.width(hint) > (int)((this.doneX1 - this.gx1 - 8) / 0.75F)) {
         hint = Lang.t("Mouse wheel: scroll  ·  ←→: category  ·  Esc: close", "Mausrad: scrollen  ·  ←→: Kategorie  ·  Esc: schließen");
      }

      int maxW = (int)((this.doneX1 - this.gx1 - 8) / 0.75F);
      if (this.font.width(hint) <= maxW && (waiting || shown("hints"))) {
         Theme.smallText(ctx, this.font, hint, this.gx1, this.doneY1 + 5, waiting ? Theme.ACCENT_SOFT : -10525067, 0.75F, false);
      }

      boolean hovered = inside(mouseX, mouseY, this.doneX1, this.doneY1, this.doneX2, this.doneY2);
      this.doneHover = approach(this.doneHover, hovered ? 1.0F : 0.0F, dt * 12.0F);
      Theme.round(ctx, this.doneX1, this.doneY1, this.doneX2, this.doneY2, Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, this.doneHover));
      String label = Lang.t("Done", "Fertig");
      ctx.drawString(this.font, label, (this.doneX1 + this.doneX2 - this.font.width(label)) / 2, this.doneY1 + 4, -1, true);
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (this.editingDock) {
         return this.dockEditorClick(mx, my, click.button());
      } else if (click.button() == 1 && this.overCount(mx, my) && this.minecraft != null) {
         this.unfocusSearch();
         this.playClick();
         this.minecraft.setScreen(new OnlineListScreen(this));
         return true;
      } else if (click.button() == 1 && !this.hubOpen && this.picker == null && this.dockAt(mx, my) >= 0) {
         this.unfocusSearch();
         this.editingDock = true;
         this.playClick();
         return true;
      } else if (this.hubOpen) {
         if (click.button() == 1 && inside(mx, my, this.hubX1, this.hubY1, this.hubX2, this.hubY2)) {
            for (StylesScreen.HubHot h : List.copyOf(this.hubHots)) {
               if (h.right() != null && inside(mx, my, h.x1(), h.y1(), h.x2(), h.y2())) {
                  this.playClick();
                  h.right().run();
                  return true;
               }
            }

            return true;
         } else {
            if (click.button() == 0) {
               if (inside(mx, my, this.plusX1, this.searchY, this.plusX1 + 16, this.searchY + 16)) {
                  this.playClick();
                  this.hubOpen = false;
                  return true;
               }

               if (inside(mx, my, this.hubX1, this.hubY1, this.hubX2, this.hubY2)) {
                  for (StylesScreen.HubHot hx : List.copyOf(this.hubHots)) {
                     if (inside(mx, my, hx.x1(), hx.y1(), hx.x2(), hx.y2())) {
                        this.playClick();
                        hx.action().run();
                        return true;
                     }
                  }
               }

               if (this.searchW > 0 && inside(mx, my, this.searchX, this.searchY, this.searchX + this.searchW, this.searchY + 16)) {
                  this.setFocused(this.hubSearch);
                  this.hubSearch.setFocused(true);
                  return true;
               }

               if (this.hubSearch.isFocused()) {
                  this.hubSearch.setFocused(false);
                  this.setFocused(null);
               }

               if (inside(mx, my, this.px, this.py, this.px + this.pw, this.py + 30)) {
                  this.startMove(mx, my);
                  return true;
               }
            }

            return true;
         }
      } else if (this.picker != null) {
         int i = click.button() == 0 ? this.swatchAt(mx, my) : -1;
         if (i >= 0) {
            ModConfig.get().katanaColor = KatanaTint.CHOICES[i].color();
            ModConfig.get().save();
            this.playClick();
         } else if (!inside(mx, my, this.picker[0], this.picker[1], this.picker[0] + this.pickerW(), this.picker[1] + this.pickerH())) {
            this.picker = null;
         }

         return true;
      } else {
         if (click.button() == 1) {
            int entry = this.entryAt(mx, my);
            if (entry >= 0 && isKatana(this.entries.get(entry).style())) {
               this.openColorPicker((int)mx, (int)my);
               this.playClick();
               return true;
            }
         }

         if (click.button() == 0) {
            for (StylesScreen.HubHot hxx : List.copyOf(this.suggestHots)) {
               if (inside(mx, my, hxx.x1(), hxx.y1(), hxx.x2(), hxx.y2())) {
                  this.playClick();
                  hxx.action().run();
                  return true;
               }
            }

            if (this.suggest != null && !this.suggestHots.isEmpty() && inside(mx, my, this.gx1, this.gy2 - 2 - 62, this.gx2 - 6, this.gy2 - 2)) {
               return true;
            }

            if (inside(mx, my, this.favX1, this.searchY, this.favX2, this.searchY + 16)) {
               this.playClick();
               this.unfocusSearch();
               favorites = !favorites;
               archiveView = false;
               if (this.searching()) {
                  this.search.setValue("");
               }

               this.scroll = this.scrollTarget = 0.0F;
               this.rebuildEntries();
               return true;
            }

            if (inside(mx, my, this.cosX1, this.searchY, this.cosX2, this.searchY + 16)) {
               this.playClick();
               this.unfocusSearch();
               lastCategory = this.category;
               LAST_SCROLL.put(this.category, this.scrollTarget);
               this.minecraft.setScreen(new CosmeticsScreen(this));
               return true;
            }

            if (inside(mx, my, this.plusX1, this.searchY, this.plusX1 + 16, this.searchY + 16)) {
               this.playClick();
               this.unfocusSearch();
               this.hubOpen = !this.hubOpen;
               if (this.hubOpen) {
                  this.hubSection = null;
                  this.hubScroll = 0.0F;
               }

               return true;
            }

            int cat = this.dockAt(mx, my);
            if (cat >= 0) {
               this.unfocusSearch();
               favorites = false;
               archiveView = false;
               if (this.searching()) {
                  this.search.setValue("");
               }

               this.switchCategory(GROUPS[cat][0]);
               this.rebuildEntries();
               this.revealDock(true);
               this.playClick();
               return true;
            }

            if (this.archX1 >= 0 && inside(mx, my, this.archX1, this.titleY, this.archX2, this.titleY + 16)) {
               this.playClick();
               this.setArchiveView(!archiveView);
               return true;
            }

            if (!this.listMode()) {
               int dir = inside(mx, my, this.prevX1, this.titleY, this.prevX1 + 16, this.titleY + 16)
                  ? -1
                  : (inside(mx, my, this.nextX1, this.titleY, this.nextX1 + 16, this.titleY + 16) ? 1 : 0);
               if (dir != 0) {
                  this.unfocusSearch();
                  this.stepCategory(dir);
                  this.playClick();
                  return true;
               }
            }

            if (inside(mx, my, this.gx1, this.gy1, this.gx2, this.gy2) && this.options.mouseClicked(mx, my)) {
               this.unfocusSearch();
               this.playClick();
               this.rebuildEntries();
               return true;
            }

            if (this.hideX1 >= 0
               && inside(mx, my, this.gx1, this.gy1, this.gx2, this.gy2)
               && inside(mx, my, this.hideX1, this.hideY, this.hideX2, this.hideY + 12)) {
               if (!ModConfig.get().hiddenMenu.contains("recent")) {
                  ModConfig.get().hiddenMenu.add("recent");
               }

               ModConfig.get().save();
               this.playClick();
               this.rebuildEntries();
               return true;
            }

            int entry = this.entryAt(mx, my);
            if (entry >= 0 && this.entries.get(entry).style() != null) {
               StylesScreen.Card card = this.entries.get(entry);
               int[] cr = this.compareRect(this.gx1 + card.x(), this.gy1 + card.y() - Math.round(this.scroll));
               if (shown("compare") && !archiveView && inside(mx, my, cr[0], cr[1], cr[2], cr[3])) {
                  this.playClick();
                  this.openCompare(card.style());
                  return true;
               }

               int[] ar = this.archiveRect(this.gx1 + card.x(), this.gy1 + card.y() - Math.round(this.scroll));
               if (shown("archive") && inside(mx, my, ar[0], ar[1], ar[2], ar[3])) {
                  this.toggleArchive(card.style());
                  this.playClick();
                  return true;
               }

               int[] star = this.starRect(this.gx1 + card.x(), this.gy1 + card.y() - Math.round(this.scroll));
               if (shown("stars") && inside(mx, my, star[0], star[1], star[2], star[3])) {
                  this.toggleFavorite(card.style());
                  this.playClick();
                  return true;
               }
            }

            if (entry >= 0) {
               this.unfocusSearch();
               StylesScreen.Card cardx = this.entries.get(entry);
               boolean ownSky = cardx.cat() == StyleCatalog.Category.SKY && (cardx.style() == null || !cardx.style().imported());
               if (ownSky && SkyPacks.nightNow()) {
                  SkyPacks.selectNight(cardx.style() == null ? null : cardx.style().packName());
                  this.notePicked(cardx.cat());
                  this.afterPick(cardx.style());
                  this.playClick();
                  return true;
               }

               this.pending.put(cardx.cat(), cardx.style() == null ? "" : cardx.style().packName());
               if (ownSky) {
                  SkyPacks.select(cardx.style() == null ? null : cardx.style().packName());
               }

               this.notePicked(cardx.cat());
               this.afterPick(cardx.style());
               this.playClick();
               return true;
            }

            if (inside(mx, my, this.doneX1, this.doneY1, this.doneX2, this.doneY2)) {
               this.playClick();
               this.onClose();
               return true;
            }

            if (inside(mx, my, this.px, this.py, this.px + this.pw, this.py + 30) && !this.search.isMouseOver(mx, my)) {
               this.unfocusSearch();
               this.startMove(mx, my);
               return true;
            }
         }

         if (!this.search.isMouseOver(mx, my)) {
            this.unfocusSearch();
         }

         return super.mouseClickedScaled(click, doubled);
      }
   }

   public void onFilesDrop(List<Path> paths) {
      if (paths.stream().anyMatch(OwnSounds::isAudio)) {
         this.openScreen(new SoundMakerScreen(this, null, paths));
      } else {
         if (this.category == StyleCatalog.Category.SKY) {
            List<Path> images = paths.stream().filter(px -> px.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)$")).toList();
            if (!images.isEmpty()) {
               this.openScreen(new SkyMakerScreen(this, null, images));
               return;
            }
         }

         for (Path p : paths) {
            if (p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip")) {
               lastCategory = this.category;
               LAST_SCROLL.put(this.category, this.scrollTarget);
               this.minecraft.setScreen(new PackImportScreen(this, p));
               return;
            }
         }

         List<String> added = Backgrounds.importFiles(paths);
         if (!added.isEmpty()) {
            ModConfig.get().background = added.get(added.size() - 1);
            ModConfig.get().saveBackgroundOnly();
         }
      }
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (this.hubOpen) {
         this.hubScroll -= (float)vertical * 30.0F;
         return true;
      } else if (this.editingDock) {
         if (inside(mouseX, mouseY, this.dockX1 - 4, this.dockY1 - 4, this.dockX2 + 4, this.dockY2 + 6)) {
            ModConfig c = ModConfig.get();
            c.dockSize = Math.max(20, Math.min(44, c.dockSize + (vertical > 0.0 ? 2 : -2)));
            this.relayoutDock();
         }

         return true;
      } else if (inside(mouseX, mouseY, this.dockX1, this.dockY1 - 2, this.dockX2, this.dockY2 + 4)) {
         float step = (float)(horizontal != 0.0 ? -horizontal : vertical);
         this.dockScrollTarget = Math.max(0.0F, Math.min(this.dockMaxScroll(), this.dockScrollTarget - step * this.dockStep() * 2.0F));
         return true;
      } else if (inside(mouseX, mouseY, this.px, this.py, this.px + this.pw, this.py + this.ph)) {
         this.scrollTarget = Math.max(0.0F, Math.min(this.maxScroll(), this.scrollTarget - (float)vertical * (this.cardH + 6) * 0.6F));
         return true;
      } else {
         return super.mouseScrolledScaled(mouseX, mouseY, horizontal, vertical);
      }
   }

   public boolean keyPressed(KeyEvent input) {
      if (this.editingDock && input.isEscape()) {
         this.stopEditingDock();
         return true;
      } else if (this.hubOpen && input.isEscape()) {
         if (this.hubSection == null && hubQuery.isBlank()) {
            this.hubOpen = false;
         } else {
            this.hubBack();
         }

         return true;
      } else if (this.picker != null && input.isEscape()) {
         this.picker = null;
         return true;
      } else {
         if (!this.search.isFocused() && !this.hubSearch.isFocused()) {
            if (StudioClient.openMenuKey().matches(input)) {
               this.onClose();
               return true;
            }

            int key = input.key();
            int dir = key == 262 || key == 264 ? 1 : (key != 263 && key != 265 ? 0 : -1);
            if (dir != 0 && !this.listMode()) {
               this.stepCategory(dir);
               return true;
            }
         }

         return super.keyPressed(input);
      }
   }

   public void onClose() {
      lastCategory = this.category;
      LAST_SCROLL.put(this.category, this.scrollTarget);
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
         this.rememberRecent();
         StyleSwitcher.applySelection(this.minecraft, this.pending);
         this.pending.clear();
         if ((SnowColor.needsReload() || AncientColor.needsReload()) && this.minecraft.getOverlay() == null) {
            this.minecraft.reloadResourcePacks();
         }
      }
   }

   public void onImportsChanged() {
      this.rebuildEntries();
   }

   void queuePackIds(List<String> packIds) {
      for (StyleCatalog.Category c : CATEGORIES) {
         String chosen = "";

         for (String id : packIds) {
            String name = StyleSwitcher.packNameOf(id);
            if (name.startsWith(c.id + "_")) {
               chosen = name;
            }
         }

         this.pending.put(c, chosen);
      }
   }

   void pick(StyleCatalog.Category c, String packName) {
      this.pending.put(c, packName);
      if (c == StyleCatalog.Category.SKY) {
         SkyPacks.select(packName);
      }

      this.notePicked(c);
   }

   String selectedGlint() {
      String p = this.pending.get(StyleCatalog.Category.GLINT);
      return p != null ? p : StyleSwitcher.activeIn(this.minecraft, StyleCatalog.Category.GLINT);
   }

   void unpick(String packName) {
      this.pending.values().removeIf(packName::equals);
   }

   List<String> effectivePackIds() {
      List<String> out = new ArrayList<>();

      for (String id : StyleSwitcher.previewSelection(this.minecraft, this.pending)) {
         if (StyleSwitcher.isOurs(id)) {
            out.add(id);
         }
      }

      return out;
   }

   private void switchCategory(StyleCatalog.Category c) {
      if (c != this.category || this.searching()) {
         LAST_SCROLL.put(this.category, this.scrollTarget);
         this.category = c;
         this.scroll = this.scrollTarget = LAST_SCROLL.getOrDefault(c, 0.0F);
         this.rebuildEntries();
      }
   }

   private void unfocusSearch() {
      if (this.search.isFocused()) {
         this.search.setFocused(false);
         this.setFocused(null);
      }
   }

   private int dockAt(double mx, double my) {
      if (!inside(mx, my, this.dockX1, this.dockY1, this.dockX2, this.dockY2)) {
         return -1;
      } else {
         double local = (this.dVertical ? my - this.dockY1 : mx - this.dockX1) + this.dockScroll;
         int i = (int)Math.floor(local / this.dockStep());
         if (i >= 0 && i < GROUPS.length) {
            return local - i * this.dockStep() < (this.dVertical ? this.dItemH : this.dItemW) ? i : -1;
         } else {
            return -1;
         }
      }
   }

   private int entryAt(double mx, double my) {
      if (!inside(mx, my, this.gx1, this.gy1, this.gx2 - 5, this.gy2)) {
         return -1;
      } else {
         double lx = mx - this.gx1;
         double ly = my - this.gy1 + this.scroll;

         for (int i = 0; i < this.entries.size(); i++) {
            StylesScreen.Card c = this.entries.get(i);
            if (lx >= c.x() && lx < c.x() + this.cardW && ly >= c.y() && ly < c.y() + this.cardH) {
               return i;
            }
         }

         return -1;
      }
   }

   private float maxScroll() {
      return Math.max(0, this.contentH - (this.gy2 - this.gy1) + (this.suggest != null ? 66 : 0));
   }

   private void afterPick(StyleCatalog.Style style) {
      if (style != null) {
         int id = ++this.suggestReq;
         if (style.category() == StyleCatalog.Category.CRYSTAL && AutoMatch.active()) {
            AutoMatch.suggest(style).thenAccept(map -> this.minecraft.execute(() -> {
               if (id == this.suggestReq && !map.isEmpty()) {
                  this.suggest = new StylesScreen.Suggest(false, style, map);
               }
            }));
         } else if (FpsCheck.active() && FpsCheck.weakPc()) {
            StyleColors.WORKER.execute(() -> {
               FpsCheck.Cost own = FpsCheck.now(style);
               if (own.level() == FpsCheck.Level.HEAVY) {
                  StyleCatalog.Style alt = FpsCheck.lighterNow(style);
                  if (alt != null) {
                     this.minecraft.execute(() -> {
                        if (id == this.suggestReq) {
                           this.suggest = new StylesScreen.Suggest(true, style, Map.of(alt.category(), alt));
                        }
                     });
                  }
               }
            });
         }
      }
   }

   private String renderSuggest(GuiGraphics ctx, int mx, int my, float time) {
      this.suggestHots.clear();
      if (this.suggest != null && !this.listMode() && this.gx2 - this.gx1 >= 300) {
         ctx.nextStratum();
         int x1 = this.gx1;
         int x2 = this.gx2 - 6;
         int y2 = this.gy2 - 2;
         int y1 = y2 - 62;
         Theme.windowShadow(ctx, x1, y1, x2, y2);
         Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(-15592421, 0.97F));
         Theme.accentOutline(ctx, x1, y1, x2, y2, 0.8F);
         String tooltip = null;
         int tx = x1 + 8;
         int textW = 118;
         String title = this.suggest.lighter() ? "FPS-CHECK" : "AUTO-MATCH";
         Theme.label(ctx, this.font, title, tx, y1 + 7, this.suggest.lighter() ? -340971 : Theme.ACCENT_SOFT);
         String sub = this.suggest.lighter()
            ? Lang.t("Heavy for your PC. Lighter in a similar color:", "Schwer für deinen PC. Leichter in ähnlicher Farbe:")
            : Lang.t("Matches your ", "Passend zu deinem ") + Lang.category(this.suggest.source().category());
         int ly = y1 + 20;

         for (String line : this.wrapSmall(sub, textW)) {
            Theme.smallText(ctx, this.font, line, tx, ly, -6511697, 0.75F, false);
            ly += 8;
         }

         int closeX2 = x2 - 6;
         int closeX1 = closeX2 - 12;
         boolean overClose = inside(mx, my, closeX1, y1 + 5, closeX2, y1 + 17);
         ctx.drawString(this.font, "×", closeX1 + 3, y1 + 7, overClose ? -920842 : -10525067, false);
         this.suggestHots.add(new StylesScreen.HubHot(closeX1, y1 + 5, closeX2, y1 + 17, () -> this.suggest = null));
         String all = this.suggest.lighter() ? Lang.t("Take it", "Nehmen") : Lang.t("Whole set ✔", "Ganzes Set ✔");
         int bw = this.font.width(all) + 16;
         int bx2 = closeX1 - 6;
         int bx1 = bx2 - bw;
         int by1 = y1 + 22;
         boolean overAll = inside(mx, my, bx1, by1, bx2, by1 + 18);
         Theme.round(ctx, bx1, by1, bx2, by1 + 18, Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, overAll ? 0.6F : 0.0F));
         ctx.drawString(this.font, all, bx1 + 8, by1 + 5, -1, true);
         this.suggestHots.add(new StylesScreen.HubHot(bx1, by1, bx2, by1 + 18, () -> {
            for (Entry<StyleCatalog.Category, StyleCatalog.Style> ex : this.suggest.picks().entrySet()) {
               this.pending.put(ex.getKey(), ex.getValue().packName());
               this.notePicked(ex.getKey());
            }

            this.suggest = null;
         }));
         int cx = tx + textW + 8;
         int cw = 72;
         int gap = 4;
         Set<String> enabled = StyleSwitcher.previewSelection(this.minecraft, this.pending);

         for (Entry<StyleCatalog.Category, StyleCatalog.Style> e : this.suggest.picks().entrySet()) {
            if (cx + cw > bx1 - 6) {
               break;
            }

            StyleCatalog.Style s = e.getValue();
            boolean hover = inside(mx, my, cx, y1 + 4, cx + cw, y2 - 4);
            boolean taken = enabled.contains(StyleSwitcher.packId(s));
            Theme.round(ctx, cx, y1 + 4, cx + cw, y2 - 4, hover ? Theme.CARD_HOVER : Theme.CARD);
            ctx.enableScissor(cx + 2, y1 + 6, cx + cw - 2, y2 - 14);
            StylePreviews.draw(ctx, e.getKey(), s.packName(), cx + 2, y1 + 6, cw - 4, 42, time, hover ? 1.0F : 0.0F);
            ctx.disableScissor();
            if (taken) {
               Theme.accentOutline(ctx, cx, y1 + 4, cx + cw, y2 - 4, 1.0F);
            }

            String cat = Theme.ellipsize(this.font, Lang.category(e.getKey()), (int)((cw - 4) / 0.7F));
            Theme.smallText(
               ctx,
               this.font,
               cat,
               cx + (cw - this.font.width(cat) * 0.7F) / 2.0F,
               y2 - 12,
               taken ? Theme.ACCENT_SOFT : -6511697,
               0.7F,
               false
            );
            if (hover) {
               tooltip = Lang.category(e.getKey()) + (taken ? Lang.t(" (chosen)", " (gewählt)") : "");
            }

            this.suggestHots.add(new StylesScreen.HubHot(cx, y1 + 4, cx + cw, y2 - 4, () -> {
               this.pending.put(e.getKey(), s.packName());
               this.notePicked(e.getKey());
            }));
            cx += cw + gap;
         }

         return tooltip;
      } else {
         return null;
      }
   }

   private List<String> wrapSmall(String text, int w) {
      List<String> out = new ArrayList<>();
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         String test = line.isEmpty() ? word : line + " " + word;
         if (this.font.width(test) * 0.75F > w && !line.isEmpty()) {
            out.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(test);
         }
      }

      if (!line.isEmpty()) {
         out.add(line.toString());
      }

      return out.size() > 3 ? out.subList(0, 3) : out;
   }

   void scrollToEndForTest() {
      this.scroll = this.scrollTarget = this.maxScroll();
   }

   void pickForTest(StyleCatalog.Style style) {
      this.pending.put(style.category(), style.packName());
      this.notePicked(style.category());
      this.afterPick(style);
   }

   private static String activeName(StyleCatalog.Category c, Set<String> enabled) {
      boolean any = false;

      for (String id : enabled) {
         if (StyleSwitcher.belongsToCategory(id, c)) {
            any = true;
            break;
         }
      }

      if (!any) {
         return null;
      } else {
         for (StyleCatalog.Style s : StyleCatalog.of(c)) {
            if (enabled.contains(StyleSwitcher.packId(s))) {
               return Lang.style(s);
            }
         }

         return null;
      }
   }

   static Item icon(StyleCatalog.Category c) {
      return switch (c) {
         case CRYSTAL -> Items.END_CRYSTAL;
         case ANCHOR -> Items.RESPAWN_ANCHOR;
         case OBSIDIAN -> Items.OBSIDIAN;
         case GLOWSTONE -> Items.GLOWSTONE;
         case GRASS -> Items.GRASS_BLOCK;
         case STONE -> Items.STONE;
         case DEEPSLATE -> Items.DEEPSLATE;
         case CROSSHAIR -> Items.TARGET;
         case TOTEM -> Items.TOTEM_OF_UNDYING;
         case PEARL -> Items.ENDER_PEARL;
         case XPBOTTLE -> Items.EXPERIENCE_BOTTLE;
         case GAPPLE -> Items.GOLDEN_APPLE;
         case EGAPPLE -> Items.ENCHANTED_GOLDEN_APPLE;
         case NETHERITE_SWORD -> Items.NETHERITE_SWORD;
         case DIAMOND_SWORD -> Items.DIAMOND_SWORD;
         case NETHERITE_AXE -> Items.NETHERITE_AXE;
         case DIAMOND_AXE -> Items.DIAMOND_AXE;
         case MACE -> Items.MACE;
         case TRIDENT -> Items.TRIDENT;
         case NETHERITE_PICKAXE -> Items.NETHERITE_PICKAXE;
         case DIAMOND_PICKAXE -> Items.DIAMOND_PICKAXE;
         case NETHERITE_SHOVEL -> Items.NETHERITE_SHOVEL;
         case DIAMOND_SHOVEL -> Items.DIAMOND_SHOVEL;
         case WINDCHARGE -> Items.WIND_CHARGE;
         case COBWEB -> Items.COBWEB;
         case BLOCKBREAK -> Items.CRACKED_STONE_BRICKS;
         case SNOW -> Items.SNOW_BLOCK;
         case FIRE -> Items.FIRE_CHARGE;
         case ARMOR -> Items.IRON_CHESTPLATE;
         case GLINT -> Items.ENCHANTED_BOOK;
         case INVENTORY -> Items.CHEST;
         case GUI -> Items.OAK_BUTTON;
         case HOTBAR -> Items.ITEM_FRAME;
         case HEARTS -> Items.RED_DYE;
         case HUNGER -> Items.COOKED_CHICKEN;
         case SHIELD -> Items.SHIELD;
         case SKY -> Items.CLOCK;
         case BOW -> Items.BOW;
         case CROSSBOW -> Items.CROSSBOW;
         case NETHERITE_ARMOR -> Items.NETHERITE_CHESTPLATE;
         case DIAMOND_ARMOR -> Items.DIAMOND_CHESTPLATE;
         case ELYTRA -> Items.ELYTRA;
         case FIREWORK -> Items.FIREWORK_ROCKET;
         case FONT -> Items.NAME_TAG;
         case ORE -> Items.DIAMOND_ORE;
         case PARTICLE -> Items.NETHER_STAR;
         case ARROW -> Items.ARROW;
         case LIQUID -> Items.WATER_BUCKET;
         case POTION -> Items.SPLASH_POTION;
         case TNT -> Items.TNT;
         case LEVER -> Items.LEVER;
      };
   }

   private void playClick() {
      if (ModConfig.get().sounds) {
         Compat.playClick();
      }
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   private static float approach(float current, float target, float step) {
      return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
   }

   private record Bundle(String en, String de, EnumSet<StyleCatalog.Category> cats) {
   }

   private record Card(StyleCatalog.Category cat, StyleCatalog.Style style, int x, int y) {
   }

   private record HubHot(int x1, int y1, int x2, int y2, Runnable action, Runnable right) {
      HubHot(int x1, int y1, int x2, int y2, Runnable action) {
         this(x1, y1, x2, y2, action, null);
      }
   }

   private record HubItem(Item icon, String en, String de, Runnable action, Supplier<Boolean> on, Consumer<Boolean> set, String id) {
      HubItem(Item icon, String en, String de, Runnable action) {
         this(icon, en, de, action, null, null, null);
      }

      HubItem(Item icon, String en, String de, Runnable action, Supplier<Boolean> on, Consumer<Boolean> set) {
         this(icon, en, de, action, on, set, null);
      }

      StylesScreen.HubItem withId(String id) {
         return new StylesScreen.HubItem(this.icon, this.en, this.de, this.action, this.on, this.set, id);
      }
   }

   private record HubSection(Item icon, String en, String de, List<StylesScreen.HubItem> items, int main) {
      HubSection(Item icon, String en, String de, List<StylesScreen.HubItem> items) {
         this(icon, en, de, items, items.size());
      }

      HubSection(String en, String de, List<StylesScreen.HubItem> items) {
         this(null, en, de, items);
      }

      StylesScreen.HubSection top(String... names) {
         List<StylesScreen.HubItem> first = new ArrayList<>();
         List<StylesScreen.HubItem> rest = new ArrayList<>(this.items);

         for (String name : names) {
            for (StylesScreen.HubItem item : this.items) {
               if (item.en().equals(name)) {
                  first.add(item);
                  rest.remove(item);
               }
            }
         }

         int main = first.size();
         first.addAll(rest);
         return new StylesScreen.HubSection(this.icon, this.en, this.de, first, main);
      }
   }

   private record OptionBar(StyleCatalog.Category cat, int y) {
   }

   private record Section(StyleCatalog.Category cat, int y, int count) {
   }

   private record Suggest(boolean lighter, StyleCatalog.Style source, Map<StyleCatalog.Category, StyleCatalog.Style> picks) {
   }
}
