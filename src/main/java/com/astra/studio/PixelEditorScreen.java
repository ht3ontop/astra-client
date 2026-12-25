package com.astra.studio;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.OwnCape;
import com.astra.studio.cosmetic.OwnFx;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.online.OwnCapes;
import com.astra.studio.preview.PreviewTextures;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.ItemIcons;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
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

public class PixelEditorScreen extends ScaledScreen {
   public static final List<PixelEditorScreen.Target> TARGETS = List.of(
      item(StyleCatalog.Category.TOTEM, Items.TOTEM_OF_UNDYING, "totem_of_undying"),
      entity(StyleCatalog.Category.CRYSTAL, Items.END_CRYSTAL, "end_crystal/end_crystal"),
      new PixelEditorScreen.Target(
         StyleCatalog.Category.ANCHOR,
         Items.RESPAWN_ANCHOR,
         null,
         "assets/minecraft/textures/block/respawn_anchor_side4.png",
         List.of(
            "assets/minecraft/textures/block/respawn_anchor_side0.png",
            "assets/minecraft/textures/block/respawn_anchor_side1.png",
            "assets/minecraft/textures/block/respawn_anchor_side2.png",
            "assets/minecraft/textures/block/respawn_anchor_side3.png"
         )
      ),
      item(StyleCatalog.Category.PEARL, Items.ENDER_PEARL, "ender_pearl"),
      item(StyleCatalog.Category.GAPPLE, Items.GOLDEN_APPLE, "golden_apple"),
      item(StyleCatalog.Category.EGAPPLE, Items.ENCHANTED_GOLDEN_APPLE, "enchanted_golden_apple"),
      item(StyleCatalog.Category.XPBOTTLE, Items.EXPERIENCE_BOTTLE, "experience_bottle"),
      item(StyleCatalog.Category.WINDCHARGE, Items.WIND_CHARGE, "wind_charge"),
      item(StyleCatalog.Category.NETHERITE_SWORD, Items.NETHERITE_SWORD, "netherite_sword"),
      item(StyleCatalog.Category.DIAMOND_SWORD, Items.DIAMOND_SWORD, "diamond_sword"),
      item(StyleCatalog.Category.NETHERITE_AXE, Items.NETHERITE_AXE, "netherite_axe"),
      item(StyleCatalog.Category.DIAMOND_AXE, Items.DIAMOND_AXE, "diamond_axe"),
      item(StyleCatalog.Category.NETHERITE_PICKAXE, Items.NETHERITE_PICKAXE, "netherite_pickaxe"),
      item(StyleCatalog.Category.DIAMOND_PICKAXE, Items.DIAMOND_PICKAXE, "diamond_pickaxe"),
      item(StyleCatalog.Category.NETHERITE_SHOVEL, Items.NETHERITE_SHOVEL, "netherite_shovel"),
      item(StyleCatalog.Category.DIAMOND_SHOVEL, Items.DIAMOND_SHOVEL, "diamond_shovel"),
      item(StyleCatalog.Category.MACE, Items.MACE, "mace"),
      item(StyleCatalog.Category.TRIDENT, Items.TRIDENT, "trident"),
      item(StyleCatalog.Category.BOW, Items.BOW, "bow"),
      item(StyleCatalog.Category.FIREWORK, Items.FIREWORK_ROCKET, "firework_rocket"),
      entity(StyleCatalog.Category.NETHERITE_ARMOR, Items.NETHERITE_CHESTPLATE, "equipment/humanoid/netherite"),
      entity(StyleCatalog.Category.ELYTRA, Items.ELYTRA, "equipment/wings/elytra"),
      entity(StyleCatalog.Category.SHIELD, Items.SHIELD, "shield_base_nopattern"),
      block(StyleCatalog.Category.OBSIDIAN, Items.OBSIDIAN, "obsidian"),
      block(StyleCatalog.Category.GLOWSTONE, Items.GLOWSTONE, "glowstone"),
      block(StyleCatalog.Category.COBWEB, Items.COBWEB, "cobweb"),
      block(StyleCatalog.Category.STONE, Items.STONE, "stone")
   );
   private static final int HEADER = 28;
   private static final Identifier CANVAS_TEX = Identifier.fromNamespaceAndPath("astrax", "pixel_editor");
   private static final int[] PALETTE = new int[]{
      -16777216,
      -12961222,
      -8750470,
      -4342339,
      -1,
      -10864094,
      -6266066,
      -1525366,
      -4776932,
      -1754827,
      -34244,
      -14020,
      -3722,
      -13730510,
      -10044566,
      -5046439,
      -16743537,
      -13641240,
      -14796150,
      -12877066,
      -6566913,
      -9823334,
      -5745161,
      -1292135
   };
   private final Screen parent;
   private final List<PixelEditorScreen.Hot> hots = new ArrayList<>();
   private PixelEditorScreen.Target target = TARGETS.get(0);
   private int w = 16;
   private int h = 16;
   private int[] pixels = new int[256];
   private int[] original = new int[256];
   private final Deque<int[]> undo = new ArrayDeque<>();
   private final Deque<int[]> redo = new ArrayDeque<>();
   private PixelEditorScreen.Tool tool = PixelEditorScreen.Tool.PEN;
   private boolean mirror;
   private boolean grid = true;
   private boolean filledShapes;
   private int brush = 1;
   private int color = -1754827;
   private int color2 = -12877066;
   private int alpha = 255;
   private float hue = 0.0F;
   private float sat = 0.75F;
   private float val = 0.9F;
   private final List<Integer> recent = new ArrayList<>();
   private DynamicTexture texture;
   private boolean dirtyTex = true;
   private EditBox nameBox;
   private String message;
   private boolean messageError;
   private long messageUntil;
   private float listScroll;
   private final com.astra.gui.Glide listGlide = new com.astra.gui.Glide();

   private int[] shapeBase;
   private int shapeX0;
   private int shapeY0;
   private boolean recoloring;
   private int[] recolorBase;
   private float rcHue;
   private float rcSat;
   private float rcVal;
   private int dragSlider = -1;
   private int rcBarX1;
   private int rcBarX2;
   private final int[] rcBarY = new int[3];
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int lx1;
   private int lx2;
   private int cx1;
   private int cy1;
   private int cell;
   private int rx1;
   private int rx2;
   private int areaX1;
   private int areaX2;
   private int areaY1;
   private int areaY2;
   private int svX;
   private int svY;
   private int svW;
   private int svH;
   private int hueY;
   private int alphaY;
   private boolean painting;
   private boolean draggingSv;
   private boolean draggingHue;
   private boolean draggingAlpha;
   private int lastPx = -1;
   private int lastPy = -1;
   private boolean started;
   private final boolean cape;
   private static final Identifier CHECKER_TEX = Identifier.fromNamespaceAndPath("astrax", "pixel_editor_checker");
   private static boolean checkerReady;
   private String toolTip;
   private PackImporter.Imported lastSaved;

   private static PixelEditorScreen.Target item(StyleCatalog.Category c, Item icon, String name) {
      return new PixelEditorScreen.Target(c, icon, name, "assets/minecraft/textures/item/" + name + ".png", List.of());
   }

   private static PixelEditorScreen.Target block(StyleCatalog.Category c, Item icon, String name) {
      return new PixelEditorScreen.Target(c, icon, null, "assets/minecraft/textures/block/" + name + ".png", List.of());
   }

   private static PixelEditorScreen.Target entity(StyleCatalog.Category c, Item icon, String name) {
      return new PixelEditorScreen.Target(c, icon, null, "assets/minecraft/textures/entity/" + name + ".png", List.of());
   }

   public PixelEditorScreen(Screen parent) {
      this(parent, false);
   }

   private PixelEditorScreen(Screen parent, boolean cape) {
      super(Component.literal("Astra - Pixel Editor"));
      this.parent = parent;
      this.cape = cape;
   }

   public static PixelEditorScreen cape(Screen parent) {
      return new PixelEditorScreen(parent, true);
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 780);
      this.ph = Math.min(this.vh - 10, 420);
      int[] pos = this.windowPos("pixeleditor", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      this.lx1 = this.px + 10;
      this.lx2 = this.lx1 + 118;
      this.rx2 = this.px + this.pw - 10;
      this.rx1 = this.rx2 - 170;
      this.areaX1 = this.lx2 + 10;
      this.areaX2 = this.rx1 - 10;
      int rows = this.layoutTools(null, this.py + 28 + 7, -1, -1);
      this.areaY1 = this.py + 28 + 7 + rows * 19 + 4;
      this.areaY2 = this.py + this.ph - 54;
      this.cell = Math.max(2, Math.min((this.areaX2 - this.areaX1) / Math.max(this.w, 1), (this.areaY2 - this.areaY1) / Math.max(this.h, 1)));
      this.cx1 = this.areaX1 + (this.areaX2 - this.areaX1 - this.cell * this.w) / 2;
      this.cy1 = this.areaY1 + (this.areaY2 - this.areaY1 - this.cell * this.h) / 2;
      String old = this.nameBox == null ? Lang.t("My ", "Mein ") + Lang.category(this.target.category()) : this.nameBox.getValue();
      this.nameBox = new EditBox(this.font, this.rx1 + 8, this.py + this.ph - 72, this.rx2 - this.rx1 - 16, 12, Component.literal("Name"));
      this.nameBox.setMaxLength(32);
      this.nameBox.setValue(old);
      if (!this.cape) {
         this.addRenderableWidget(this.nameBox);
      }

      if (!this.started) {
         this.started = true;
         if (this.cape) {
            this.loadCape();
         } else {
            this.load(true);
         }
      }
   }

   private void load(boolean fromActive) {
      this.cancelRecolor();
      String pack = fromActive ? this.activePack(this.target.category()) : null;
      String path = this.target.path();
      if (pack != null && this.target.itemId() != null) {
         String resolved = PreviewTextures.itemTexturePath(pack, this.target.itemId());
         if (resolved != null) {
            path = resolved;
         }
      }

      BufferedImage img = PreviewTextures.readImage(pack, path);
      if (img == null) {
         img = PreviewTextures.readImage(null, this.target.path());
      }

      if (img == null && this.target.path().contains("entity/shield_base")) {
         img = PreviewTextures.readImage(pack, this.target.path().replace("entity/shield_base", "entity/shield/shield_base"));
         if (img == null) {
            img = PreviewTextures.readImage(null, this.target.path().replace("entity/shield_base", "entity/shield/shield_base"));
         }
      }

      if (img == null && this.target.category() == StyleCatalog.Category.EGAPPLE) {
         img = PreviewTextures.readImage(null, "assets/minecraft/textures/item/golden_apple.png");
      }

      if (img == null) {
         this.setSize(16, 16);
         this.show(Lang.t("Could not read the texture - empty canvas", "Textur nicht lesbar - leere Fläche"), true);
      } else {
         int iw = img.getWidth();
         int ih = img.getHeight();
         int nw = Math.min(iw, 64);
         int nh = this.target.entity() ? Math.max(1, Math.min(64, Math.round((float)(ih * nw) / iw))) : nw;
         this.setSize(nw, nh);

         for (int y = 0; y < this.h; y++) {
            for (int x = 0; x < this.w; x++) {
               int sx = x * iw / this.w;
               int sy = this.target.entity() ? y * ih / this.h : y * iw / this.w;
               this.pixels[y * this.w + x] = sy < ih ? img.getRGB(sx, sy) : 0;
            }
         }
      }

      this.original = (int[])this.pixels.clone();
      this.undo.clear();
      this.redo.clear();
      this.dirtyTex = true;
      if (this.nameBox != null) {
         this.nameBox.setValue(Lang.t("My ", "Mein ") + Lang.category(this.target.category()));
      }

      this.rebuildWidgets();
   }

   private void loadCape() {
      this.setSize(20, 32);
      this.pixels = OwnCape.mine();
      this.original = (int[])this.pixels.clone();
      this.undo.clear();
      this.redo.clear();
      this.dirtyTex = true;
      this.rebuildWidgets();
   }

   void saveCapeForTest() {
      this.saveCape();
   }

   private void saveCape() {
      this.applyRecolorNow();
      ModConfig c = ModConfig.get();
      c.ownCape = OwnCape.write(this.pixels);
      c.saveCosmeticsOnly();
      OwnCape.refresh();
      if (!"vip_cape_own".equals(Cosmetics.selectedId(Cosmetics.Slot.BACK))) {
         Cosmetics.toggle(Cosmetics.byId("vip_cape_own"));
      }

      this.show(Lang.t("Saved and put on!", "Gespeichert und angezogen!"), false);
   }

   private void setSize(int nw, int nh) {
      this.w = nw;
      this.h = nh;
      this.pixels = new int[this.w * this.h];
      if (this.texture != null) {
         this.minecraft.getTextureManager().release(CANVAS_TEX);
         this.texture = null;
      }
   }

   private void toggleHd() {
      if (this.target.entity()) {
         this.show(Lang.t("HD only works for items and blocks.", "HD geht nur bei Items und Blöcken."), true);
      } else {
         int n = this.w == 32 ? 16 : 32;
         this.cancelRecolor();
         int[] p = scaled(this.pixels, this.w, this.h, n, n);
         int[] o = scaled(this.original, this.w, this.h, n, n);
         this.setSize(n, n);
         this.pixels = p;
         this.original = o;
         this.undo.clear();
         this.redo.clear();
         this.dirtyTex = true;
         this.rebuildWidgets();
         this.show(n == 32 ? Lang.t("HD canvas: 32 × 32", "HD-Fläche: 32 × 32") : Lang.t("Normal canvas: 16 × 16", "Normale Fläche: 16 × 16"), false);
      }
   }

   private static int[] scaled(int[] src, int sw, int sh, int nw, int nh) {
      int[] out = new int[nw * nh];
      if (src.length < sw * sh) {
         return out;
      } else {
         for (int y = 0; y < nh; y++) {
            for (int x = 0; x < nw; x++) {
               out[y * nw + x] = src[y * sh / nh * sw + x * sw / nw];
            }
         }

         return out;
      }
   }

   private void importImage(List<Path> paths) {
      if (paths != null && !paths.isEmpty()) {
         try {
            BufferedImage img = ImageIO.read(paths.get(0).toFile());
            if (img == null) {
               throw new IOException("kein Bild");
            }

            this.cancelRecolor();
            this.snapshot();

            for (int y = 0; y < this.h; y++) {
               for (int x = 0; x < this.w; x++) {
                  this.pixels[y * this.w + x] = img.getRGB(x * img.getWidth() / this.w, y * img.getHeight() / this.h);
               }
            }

            this.dirtyTex = true;
            this.show(Lang.t("Image loaded: ", "Bild geladen: ") + paths.get(0).getFileName(), false);
         } catch (Exception var5) {
            this.show(Lang.t("Only .png or .jpg images work.", "Nur .png- oder .jpg-Bilder gehen."), true);
         }
      }
   }

   public void onFilesDrop(List<Path> paths) {
      this.importImage(paths);
   }

   private String activePack(StyleCatalog.Category c) {
      for (String id : StyleSwitcher.activePackIds(this.minecraft)) {
         String name = StyleSwitcher.packNameOf(id);

         for (StyleCatalog.Style s : StyleCatalog.all()) {
            if (s.category() == c && s.packName().equals(name)) {
               return name;
            }
         }
      }

      return null;
   }

   private void save() {
      this.applyRecolorNow();

      try {
         BufferedImage img = new BufferedImage(this.w, this.h, 2);

         for (int y = 0; y < this.h; y++) {
            for (int x = 0; x < this.w; x++) {
               img.setRGB(x, y, this.pixels[y * this.w + x]);
            }
         }

         ByteArrayOutputStream out = new ByteArrayOutputStream();
         ImageIO.write(img, "png", out);
         byte[] png = out.toByteArray();
         Map<String, byte[]> files = new LinkedHashMap<>();
         files.put(this.target.path(), png);

         for (String e : this.target.extra()) {
            files.put(e, png);
         }

         String name = this.nameBox.getValue().isBlank() ? Lang.t("My pixel art", "Meine Pixel-Art") : this.nameBox.getValue().trim();
         PackImporter.Imported imp = PackImporter.importFiles(this.target.category(), name, files);
         this.lastSaved = imp;
         this.minecraft.getResourcePackRepository().reload();
         StyleSwitcher.applySelection(this.minecraft, Map.of(this.target.category(), PackImporter.packNameOf(imp)));
         this.show(
            Lang.t("Saved and put on! You find it under ", "Gespeichert und angezogen! Du findest es bei ") + Lang.category(this.target.category()), false
         );
      } catch (Exception var7) {
         this.show(Lang.t("Could not save: ", "Konnte nicht speichern: ") + var7.getMessage(), true);
      }
   }

   private void show(String text, boolean error) {
      this.message = text;
      this.messageError = error;
      this.messageUntil = Util.getMillis() + 7000L;
   }

   private void snapshot() {
      this.undo.push((int[])this.pixels.clone());
      if (this.undo.size() > 80) {
         this.undo.removeLast();
      }

      this.redo.clear();
   }

   private void undo() {
      if (!this.recoloring && !this.undo.isEmpty()) {
         this.redo.push((int[])this.pixels.clone());
         this.pixels = this.undo.pop();
         this.dirtyTex = true;
      }
   }

   private void redo() {
      if (!this.recoloring && !this.redo.isEmpty()) {
         this.undo.push((int[])this.pixels.clone());
         this.pixels = this.redo.pop();
         this.dirtyTex = true;
      }
   }

   private int paint() {
      return this.alpha == 0 ? 0 : this.color & 16777215 | this.alpha << 24;
   }

   private void set(int x, int y, int c) {
      if (x >= 0 && y >= 0 && x < this.w && y < this.h) {
         this.pixels[y * this.w + x] = c;
         if (this.mirror) {
            this.pixels[y * this.w + (this.w - 1 - x)] = c;
         }

         this.dirtyTex = true;
      }
   }

   private void stamp(int x, int y, int c) {
      int from = -(this.brush - 1) / 2;
      int to = this.brush / 2;

      for (int dy = from; dy <= to; dy++) {
         for (int dx = from; dx <= to; dx++) {
            this.set(x + dx, y + dy, c);
         }
      }
   }

   private boolean shapeTool() {
      return this.tool == PixelEditorScreen.Tool.LINE
         || this.tool == PixelEditorScreen.Tool.RECT
         || this.tool == PixelEditorScreen.Tool.CIRCLE
         || this.tool == PixelEditorScreen.Tool.GRADIENT;
   }

   private void apply(int x, int y, boolean first) {
      switch (this.tool) {
         case PEN:
         case ERASER:
            int c = this.tool == PixelEditorScreen.Tool.PEN ? this.paint() : 0;
            if (!first && this.lastPx >= 0) {
               this.line(this.lastPx, this.lastPy, x, y, c);
            } else {
               this.stamp(x, y, c);
            }
            break;
         case FILL:
            if (first) {
               this.fill(x, y, this.paint());
            }
            break;
         case PICK:
            this.take(x, y);
            break;
         case REPLACE:
            if (first) {
               this.replace(this.pixels[y * this.w + x], this.paint());
            }
            break;
         case LINE:
         case RECT:
         case CIRCLE:
         case GRADIENT:
            if (first) {
               this.shapeBase = (int[])this.pixels.clone();
               this.shapeX0 = x;
               this.shapeY0 = y;
            }

            this.drawShape(x, y);
      }

      this.lastPx = x;
      this.lastPy = y;
   }

   private void drawShape(int x, int y) {
      if (this.shapeBase != null) {
         this.pixels = (int[])this.shapeBase.clone();
         int c = this.paint();
         switch (this.tool) {
            case LINE:
               this.line(this.shapeX0, this.shapeY0, x, y, c);
               break;
            case RECT:
               this.rect(this.shapeX0, this.shapeY0, x, y, c);
               break;
            case CIRCLE:
               this.ellipse(this.shapeX0, this.shapeY0, x, y, c);
               break;
            case GRADIENT:
               this.gradient(this.shapeX0, this.shapeY0, x, y);
         }

         this.dirtyTex = true;
      }
   }

   private void line(int x0, int y0, int x1, int y1, int c) {
      int dx = Math.abs(x1 - x0);
      int dy = -Math.abs(y1 - y0);
      int sx = x0 < x1 ? 1 : -1;
      int sy = y0 < y1 ? 1 : -1;
      int err = dx + dy;

      while (true) {
         this.stamp(x0, y0, c);
         if (x0 == x1 && y0 == y1) {
            return;
         }

         int e2 = 2 * err;
         if (e2 >= dy) {
            err += dy;
            x0 += sx;
         }

         if (e2 <= dx) {
            err += dx;
            y0 += sy;
         }
      }
   }

   private void rect(int x0, int y0, int x1, int y1, int c) {
      int ax = Math.min(x0, x1);
      int bx = Math.max(x0, x1);
      int ay = Math.min(y0, y1);
      int by = Math.max(y0, y1);
      if (!this.filledShapes) {
         this.line(ax, ay, bx, ay, c);
         this.line(bx, ay, bx, by, c);
         this.line(bx, by, ax, by, c);
         this.line(ax, by, ax, ay, c);
      } else {
         for (int y = ay; y <= by; y++) {
            for (int x = ax; x <= bx; x++) {
               this.set(x, y, c);
            }
         }
      }
   }

   private void ellipse(int x0, int y0, int x1, int y1, int c) {
      int ax = Math.min(x0, x1);
      int bx = Math.max(x0, x1);
      int ay = Math.min(y0, y1);
      int by = Math.max(y0, y1);

      for (int y = ay; y <= by; y++) {
         for (int x = ax; x <= bx; x++) {
            if (inEllipse(x, y, ax, ay, bx, by)) {
               boolean edge = !inEllipse(x - 1, y, ax, ay, bx, by)
                  || !inEllipse(x + 1, y, ax, ay, bx, by)
                  || !inEllipse(x, y - 1, ax, ay, bx, by)
                  || !inEllipse(x, y + 1, ax, ay, bx, by);
               if (this.filledShapes) {
                  this.set(x, y, c);
               } else if (edge) {
                  this.stamp(x, y, c);
               }
            }
         }
      }
   }

   private static boolean inEllipse(int x, int y, int ax, int ay, int bx, int by) {
      if (x >= ax && x <= bx && y >= ay && y <= by) {
         float rx = (bx - ax + 1) / 2.0F;
         float ry = (by - ay + 1) / 2.0F;
         float cx = ax + rx;
         float cy = ay + ry;
         float nx = (x + 0.5F - cx) / rx;
         float ny = (y + 0.5F - cy) / ry;
         return nx * nx + ny * ny <= 1.0001F;
      } else {
         return false;
      }
   }

   private void gradient(int x0, int y0, int x1, int y1) {
      int from = this.pixels[y0 * this.w + x0];
      boolean[] region = new boolean[this.w * this.h];
      Deque<int[]> stack = new ArrayDeque<>();
      stack.push(new int[]{x0, y0});

      while (!stack.isEmpty()) {
         int[] p = stack.pop();
         if (p[0] >= 0 && p[1] >= 0 && p[0] < this.w && p[1] < this.h) {
            int i = p[1] * this.w + p[0];
            if (!region[i] && this.pixels[i] == from) {
               region[i] = true;
               stack.push(new int[]{p[0] + 1, p[1]});
               stack.push(new int[]{p[0] - 1, p[1]});
               stack.push(new int[]{p[0], p[1] + 1});
               stack.push(new int[]{p[0], p[1] - 1});
            }
         }
      }

      int c1 = this.paint();
      int c2 = this.alpha == 0 ? 0 : this.color2 & 16777215 | this.alpha << 24;
      float dx = x1 - x0;
      float dy = y1 - y0;
      float len2 = dx * dx + dy * dy;

      for (int i = 0; i < region.length; i++) {
         if (region[i]) {
            int x = i % this.w;
            int y = i / this.w;
            float t = len2 == 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, ((x - x0) * dx + (y - y0) * dy) / len2));
            this.pixels[i] = mix(c1, c2, t);
         }
      }

      this.dirtyTex = true;
   }

   private static int mix(int a, int b, float t) {
      int r = 0;

      for (int shift = 0; shift <= 24; shift += 8) {
         int ca = a >>> shift & 0xFF;
         int cb = b >>> shift & 0xFF;
         r |= Math.round(ca + (cb - ca) * t) << shift;
      }

      return r;
   }

   private void fill(int x, int y, int c) {
      int from = this.pixels[y * this.w + x];
      if (from != c) {
         Deque<int[]> stack = new ArrayDeque<>();
         stack.push(new int[]{x, y});

         while (!stack.isEmpty()) {
            int[] p = stack.pop();
            if (p[0] >= 0 && p[1] >= 0 && p[0] < this.w && p[1] < this.h && this.pixels[p[1] * this.w + p[0]] == from) {
               this.set(p[0], p[1], c);
               if (!this.mirror || this.pixels[p[1] * this.w + p[0]] == c) {
                  stack.push(new int[]{p[0] + 1, p[1]});
                  stack.push(new int[]{p[0] - 1, p[1]});
                  stack.push(new int[]{p[0], p[1] + 1});
                  stack.push(new int[]{p[0], p[1] - 1});
               }
            }
         }
      }
   }

   private void replace(int from, int to) {
      if (from != to) {
         for (int i = 0; i < this.pixels.length; i++) {
            if (this.pixels[i] == from) {
               this.pixels[i] = to;
            }
         }

         this.dirtyTex = true;
      }
   }

   private void take(int x, int y) {
      int p = this.pixels[y * this.w + x];
      if (p >>> 24 != 0) {
         this.pickColor(p);
         this.alpha = p >>> 24;
         this.remember();
      }
   }

   private void pickColor(int c) {
      this.color = c | 0xFF000000;
      this.hsvFromColor();
      if (this.tool == PixelEditorScreen.Tool.PICK || this.tool == PixelEditorScreen.Tool.ERASER) {
         this.tool = PixelEditorScreen.Tool.PEN;
      }
   }

   private void hsvFromColor() {
      float[] hsb = Color.RGBtoHSB(this.color >> 16 & 0xFF, this.color >> 8 & 0xFF, this.color & 0xFF, null);
      this.hue = hsb[0];
      this.sat = hsb[1];
      this.val = hsb[2];
   }

   private void useColor(int c) {
      this.pickColor(c);
      this.remember();
   }

   private void swapColors() {
      int t = this.color;
      this.color = this.color2 | 0xFF000000;
      this.color2 = t;
      this.hsvFromColor();
   }

   private void remember() {
      this.recent.remove(Integer.valueOf(this.color));
      this.recent.add(0, this.color);

      while (this.recent.size() > 8) {
         this.recent.remove(this.recent.size() - 1);
      }
   }

   private void colorFromHsv() {
      this.color = Color.HSBtoRGB(this.hue, this.sat, this.val) | 0xFF000000;
   }

   private void rotate() {
      if (this.w == this.h) {
         this.snapshot();
         int[] o = (int[])this.pixels.clone();

         for (int y = 0; y < this.h; y++) {
            for (int x = 0; x < this.w; x++) {
               this.pixels[y * this.w + x] = o[(this.h - 1 - x) * this.w + y];
            }
         }

         this.dirtyTex = true;
      }
   }

   private void flip(boolean horizontal) {
      this.snapshot();
      int[] o = (int[])this.pixels.clone();

      for (int y = 0; y < this.h; y++) {
         for (int x = 0; x < this.w; x++) {
            this.pixels[y * this.w + x] = horizontal ? o[y * this.w + (this.w - 1 - x)] : o[(this.h - 1 - y) * this.w + x];
         }
      }

      this.dirtyTex = true;
   }

   private void shift(int dx, int dy) {
      this.snapshot();
      int[] o = (int[])this.pixels.clone();

      for (int y = 0; y < this.h; y++) {
         for (int x = 0; x < this.w; x++) {
            this.pixels[Math.floorMod(y + dy, this.h) * this.w + Math.floorMod(x + dx, this.w)] = o[y * this.w + x];
         }
      }

      this.dirtyTex = true;
   }

   private void outline() {
      this.snapshot();
      int[] o = (int[])this.pixels.clone();
      int c = this.paint() >>> 24 == 0 ? this.color | 0xFF000000 : this.paint();

      for (int y = 0; y < this.h; y++) {
         for (int x = 0; x < this.w; x++) {
            if (o[y * this.w + x] >>> 24 == 0 && (this.solid(o, x - 1, y) || this.solid(o, x + 1, y) || this.solid(o, x, y - 1) || this.solid(o, x, y + 1))) {
               this.pixels[y * this.w + x] = c;
            }
         }
      }

      this.dirtyTex = true;
   }

   private boolean solid(int[] o, int x, int y) {
      return x >= 0 && y >= 0 && x < this.w && y < this.h && o[y * this.w + x] >>> 24 != 0;
   }

   private void startRecolor() {
      if (!this.recoloring) {
         this.snapshot();
         this.recolorBase = (int[])this.pixels.clone();
         this.rcHue = this.rcSat = this.rcVal = 0.0F;
         this.recoloring = true;
      }
   }

   private void recolor() {
      if (this.recolorBase != null) {
         for (int i = 0; i < this.pixels.length; i++) {
            int p = this.recolorBase[i];
            int a = p >>> 24;
            if (a == 0) {
               this.pixels[i] = p;
            } else {
               float[] hsb = Color.RGBtoHSB(p >> 16 & 0xFF, p >> 8 & 0xFF, p & 0xFF, null);
               float nh = hsb[0] + this.rcHue;
               nh -= (float)Math.floor(nh);
               float ns = Math.max(0.0F, Math.min(1.0F, hsb[1] + this.rcSat));
               float nv = Math.max(0.0F, Math.min(1.0F, hsb[2] + this.rcVal));
               this.pixels[i] = Color.HSBtoRGB(nh, ns, nv) & 16777215 | a << 24;
            }
         }

         this.dirtyTex = true;
      }
   }

   private void applyRecolorNow() {
      this.recoloring = false;
      this.recolorBase = null;
      this.dragSlider = -1;
   }

   private void cancelRecolor() {
      if (this.recoloring) {
         this.pixels = this.recolorBase;
         if (!this.undo.isEmpty()) {
            this.undo.pop();
         }

         this.recoloring = false;
         this.recolorBase = null;
         this.dragSlider = -1;
         this.dirtyTex = true;
      }
   }

   private static Identifier checker() {
      if (!checkerReady) {
         NativeImage img = new NativeImage(2, 2, false);
         img.setPixel(0, 0, -14013128);
         img.setPixel(1, 1, -14013128);
         img.setPixel(1, 0, -13289146);
         img.setPixel(0, 1, -13289146);
         Minecraft.getInstance().getTextureManager().register(CHECKER_TEX, Compat.previewTexture("pixel editor checker", img));
         checkerReady = true;
      }

      return CHECKER_TEX;
   }

   private void uploadCanvas() {
      if (this.texture == null) {
         this.texture = (DynamicTexture)Compat.previewTexture("pixel editor", new NativeImage(this.w, this.h, true));
         this.minecraft.getTextureManager().register(CANVAS_TEX, this.texture);
         this.dirtyTex = true;
      }

      if (this.dirtyTex) {
         NativeImage img = this.texture.getPixels();
         if (img != null) {
            for (int y = 0; y < this.h; y++) {
               for (int x = 0; x < this.w; x++) {
                  img.setPixel(x, y, this.pixels[y * this.w + x]);
               }
            }

            this.texture.upload();
            this.dirtyTex = false;
         }
      }
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      this.toolTip = null;
      this.uploadCanvas();
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      int tx = this.px + 10 + 8;
      String title = this.cape ? Lang.t("Own cape", "Eigenes Cape") : Lang.t("+ Pixel Editor", "+ Pixel-Editor");
      Theme.gradientText(ctx, this.font, title, tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String sub = this.cape
         ? Lang.t("Paint your cape pixel by pixel", "Male dein Cape Pixel für Pixel")
         : Lang.t("Paint your own textures pixel by pixel", "Male deine eigenen Texturen Pixel für Pixel");
      int subX = tx + this.font.width(title) + 8;
      if (subX + this.font.width(sub) * 0.75F < this.px + this.pw - 16) {
         Theme.smallText(ctx, this.font, sub, subX, this.py + 12.5F, -10525067, 0.75F, false);
      }

      int amx = this.recoloring ? -1000 : mx;
      int amy = this.recoloring ? -1000 : my;
      if (this.cape) {
         this.renderCapeList(ctx, amx, amy);
      } else {
         this.renderList(ctx, amx, amy);
      }

      this.layoutTools(ctx, this.py + 28 + 7, amx, amy);
      this.renderCanvas(ctx, amx, amy);
      this.renderTransforms(ctx, amx, amy);
      this.renderSide(ctx, amx, amy);
      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      String back = Lang.t("Back", "Zurück");
      int backW = this.font.width(back) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, back, false, amx, amy, this::onClose);
      String info = this.message != null && Util.getMillis() < this.messageUntil
         ? this.message
         : Lang.t(
            "Left click: paint  ·  Right click: take color  ·  Shapes & gradient: drag  ·  Drop an image here  ·  Ctrl+Z / Ctrl+Y",
            "Linksklick: malen  ·  Rechtsklick: Farbe nehmen  ·  Formen & Verlauf: ziehen  ·  Bild hierher ziehen  ·  Strg+Z / Strg+Y"
         );
      boolean msg = this.message != null && Util.getMillis() < this.messageUntil;
      Theme.smallText(
         ctx,
         this.font,
         Theme.ellipsize(this.font, info, (int)((this.pw - backW - 30) / 0.75F)),
         this.px + 12,
         fy + 5,
         msg ? (this.messageError ? -38037 : Theme.ACCENT_SOFT) : -10525067,
         0.75F,
         false
      );
      if (this.recoloring) {
         this.hots.clear();
         this.renderRecolor(ctx, mx, my);
      }

      this.renderWidgets(ctx, mx, my, delta);
      if (this.toolTip != null) {
         ctx.setTooltipForNextFrame(this.font, Component.literal(this.toolTip), realMx, realMy);
      }
   }

   private void renderCapeList(GuiGraphics ctx, int mx, int my) {
      int y1 = this.py + 28 + 7;
      int y2 = this.py + this.ph - 30;
      int rowH = 18;
      Theme.round(ctx, this.lx1, y1, this.lx2, y2, Theme.CARD);
      Theme.label(ctx, this.font, Lang.t("MOVEMENT", "BEWEGUNG"), this.lx1 + 6, y1 + 6, -920842);

      for (int i = 0; i < 7; i++) {
         int fx = i;
         int y = y1 + 20 + i * rowH;
         boolean sel = ModConfig.get().ownCapeFx == i;
         boolean hover = mx >= this.lx1 && mx < this.lx2 && my >= y && my < y + rowH;
         if (sel || hover) {
            Theme.round(ctx, this.lx1 + 3, y, this.lx2 - 3, y + rowH - 1, sel ? Theme.withAlpha(Theme.ACCENT_A, 0.45F) : Theme.CARD_HOVER);
         }

         ctx.drawString(this.font, OwnFx.label(i), this.lx1 + 10, y + 5, sel ? -1 : (hover ? -920842 : -6511697), false);
         this.hots.add(new PixelEditorScreen.Hot(this.lx1, y, this.lx2, y + rowH, () -> {
            ModConfig.get().ownCapeFx = fx;
            ModConfig.get().saveCosmeticsOnly();
            OwnCape.refresh();
         }));
      }

      int by = y2 - 42;
      int bw = this.lx2 - this.lx1 - 8;
      this.button(ctx, this.lx1 + 4, by, bw, 16, Lang.t("Empty canvas", "Leere Fläche"), false, mx, my, () -> {
         this.cancelRecolor();
         this.snapshot();
         Arrays.fill(this.pixels, 0);
         this.dirtyTex = true;
      });
      this.button(
         ctx,
         this.lx1 + 4,
         by + 19,
         bw,
         16,
         Lang.t("Load image…", "Bild laden…"),
         false,
         mx,
         my,
         () -> FileDialogs.chooseImages(Lang.t("Choose image", "Bild wählen"), Lang.t("Images", "Bilder"), this::importImage)
      );
   }

   private void renderCapeButtons(GuiGraphics ctx, int x, int iw, int by, int mx, int my) {
      OwnCapes.refresh();
      boolean same = OwnCape.painted() && OwnCape.write(this.pixels).equals(ModConfig.get().ownCape);
      this.button(ctx, x, by, iw, 18, Lang.t("Save & put on", "Speichern & anziehen"), !same, mx, my, this::saveCape);
      OwnCapes.State state = OwnCapes.state();
      boolean send = same && (state == OwnCapes.State.NOT_SENT || state == OwnCapes.State.UNKNOWN);
      this.button(ctx, x, by - 20, iw, 16, Lang.t("Send to the team", "Ans Team schicken"), send, mx, my, () -> {
         if (!same) {
            this.show(Lang.t("Save it first.", "Speicher ihn zuerst."), true);
         } else if (state != OwnCapes.State.OK && state != OwnCapes.State.WAITING) {
            OwnCapes.submit();
         } else {
            this.show(OwnCapes.text(), false);
         }
      });
      this.button(ctx, x, by - 39, iw / 2 + 14, 16, Lang.t("Reset", "Zurücksetzen"), false, mx, my, () -> {
         this.cancelRecolor();
         this.snapshot();
         this.pixels = (int[])this.original.clone();
         this.dirtyTex = true;
      });
      String text = same ? OwnCapes.text() : Lang.t("Not saved yet.", "Noch nicht gespeichert.");
      List<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();

      for (String word : text.split(" ")) {
         if (!line.isEmpty() && this.font.width(line + " " + word) * 0.75F > iw) {
            lines.add(line.toString());
            line = new StringBuilder();
         }

         line.append(line.isEmpty() ? "" : " ").append(word);
      }

      lines.add(line.toString());

      for (int i = 0; i < lines.size(); i++) {
         Theme.smallText(ctx, this.font, lines.get(i), x, by - 43 - 9 * (lines.size() - i), same ? OwnCapes.color() : -6511697, 0.75F, false);
      }
   }

   private void renderList(GuiGraphics ctx, int mx, int my) {
      int y1 = this.py + 28 + 7;
      int y2 = this.py + this.ph - 30;
      Theme.round(ctx, this.lx1, y1, this.lx2, y2, Theme.CARD);
      Theme.label(ctx, this.font, Lang.t("TEXTURE", "TEXTUR"), this.lx1 + 6, y1 + 6, -920842);
      int listY1 = y1 + 20;
      int listY2 = y2 - 84;
      int rowH = 18;
      float max = Math.max(0, TARGETS.size() * rowH - (listY2 - listY1));
      this.listScroll = Math.max(0.0F, Math.min(max, this.listScroll));
      ctx.enableScissor(this.lx1, listY1, this.lx2, listY2);
      // Smooth scrolling: the rows glide (the click areas are made from the same drawn place).
      int listDrawn = this.listGlide.follow(Math.round(this.listScroll));

      for (int i = 0; i < TARGETS.size(); i++) {
         PixelEditorScreen.Target t = TARGETS.get(i);
         int y = listY1 + i * rowH - listDrawn;
         if (y + rowH >= listY1 && y <= listY2) {
            boolean sel = t == this.target;
            boolean hover = mx >= this.lx1 && mx < this.lx2 && my >= y && my < y + rowH && my >= listY1 && my < listY2;
            if (sel || hover) {
               Theme.round(ctx, this.lx1 + 3, y, this.lx2 - 3, y + rowH - 1, sel ? Theme.withAlpha(Theme.ACCENT_A, 0.45F) : Theme.CARD_HOVER);
            }

            Matrix3x2fStack m = ctx.pose();
            m.pushMatrix();
            m.translate(this.lx1 + 6, y + 1);
            ItemIcons.draw(ctx, t.icon(), 0, 0);
            m.popMatrix();
            String label = Theme.ellipsize(this.font, Lang.category(t.category()), this.lx2 - this.lx1 - 30);
            ctx.drawString(this.font, label, this.lx1 + 25, y + 5, sel ? -1 : (hover ? -920842 : -6511697), false);
            if (hover) {
               this.hots.add(new PixelEditorScreen.Hot(this.lx1, Math.max(listY1, y), this.lx2, Math.min(listY2, y + rowH), () -> {
                  this.target = t;
                  this.load(true);
               }));
            }
         }
      }

      ctx.disableScissor();
      int by = y2 - 80;
      int bw = this.lx2 - this.lx1 - 8;
      this.button(ctx, this.lx1 + 4, by, bw, 16, Lang.t("Load Minecraft", "Minecraft laden"), false, mx, my, () -> this.load(false));
      this.button(ctx, this.lx1 + 4, by + 19, bw, 16, Lang.t("Empty canvas", "Leere Fläche"), false, mx, my, () -> {
         this.cancelRecolor();
         this.snapshot();
         Arrays.fill(this.pixels, 0);
         this.dirtyTex = true;
      });
      this.button(
         ctx,
         this.lx1 + 4,
         by + 38,
         bw,
         16,
         Lang.t("Load image…", "Bild laden…"),
         false,
         mx,
         my,
         () -> FileDialogs.chooseImages(Lang.t("Choose image", "Bild wählen"), Lang.t("Images", "Bilder"), this::importImage)
      );
      boolean hd = !this.target.entity() && this.w == 32;
      String hdLabel = this.target.entity() ? Lang.t("HD: items only", "HD: nur Items") : (hd ? "HD 32 × 32 ✔" : "HD 32 × 32");
      this.button(ctx, this.lx1 + 4, by + 57, bw, 16, hdLabel, hd, mx, my, this::toggleHd);
   }

   private int layoutTools(GuiGraphics ctx, int y0, int mx, int my) {
      List<PixelEditorScreen.Seg> segs = new ArrayList<>();
      Object[][] tools = new Object[][]{
         {PixelEditorScreen.Tool.PEN, Lang.t("✎ Pen", "✎ Stift"), null},
         {PixelEditorScreen.Tool.ERASER, Lang.t("Eraser", "Radierer"), null},
         {PixelEditorScreen.Tool.FILL, Lang.t("Fill", "Füllen"), null},
         {PixelEditorScreen.Tool.PICK, Lang.t("Picker", "Pipette"), null},
         {
               PixelEditorScreen.Tool.REPLACE,
               Lang.t("Replace", "Ersetzen"),
               Lang.t("Click a color: replaced by your color everywhere", "Klick auf eine Farbe: wird überall durch deine Farbe ersetzt")
         },
         null,
         {PixelEditorScreen.Tool.LINE, Lang.t("Line", "Linie"), Lang.t("Drag from start to end", "Vom Anfang zum Ende ziehen")},
         {PixelEditorScreen.Tool.RECT, Lang.t("Rectangle", "Rechteck"), Lang.t("Drag from corner to corner", "Von Ecke zu Ecke ziehen")},
         {PixelEditorScreen.Tool.CIRCLE, Lang.t("Circle", "Kreis"), Lang.t("Drag from corner to corner", "Von Ecke zu Ecke ziehen")},
         {
               PixelEditorScreen.Tool.GRADIENT,
               Lang.t("Gradient", "Verlauf"),
               Lang.t("Drag over an area: from color 1 to color 2", "Über eine Fläche ziehen: von Farbe 1 zu Farbe 2")
         }
      };

      for (Object[] t : tools) {
         if (t == null) {
            segs.add(new PixelEditorScreen.Seg(3, "", false, true, null, null));
         } else {
            PixelEditorScreen.Tool tl = (PixelEditorScreen.Tool)t[0];
            segs.add(
               new PixelEditorScreen.Seg(
                  0,
                  (String)t[1],
                  this.tool == tl,
                  true,
                  (String)t[2],
                  () -> {
                     this.tool = tl;
                     if (tl == PixelEditorScreen.Tool.GRADIENT) {
                        this.show(
                           Lang.t(
                              "Gradient: color 1 at the start, color 2 (small box at the top right) at the end.",
                              "Verlauf: Farbe 1 am Anfang, Farbe 2 (kleines Feld oben rechts) am Ende."
                           ),
                           false
                        );
                     }
                  }
               )
            );
         }
      }

      segs.add(
         new PixelEditorScreen.Seg(
            0,
            Lang.t("Filled", "Gefüllt"),
            this.filledShapes,
            true,
            Lang.t("Rectangle and circle filled", "Rechteck und Kreis ausgefüllt"),
            () -> this.filledShapes = !this.filledShapes
         )
      );
      segs.add(new PixelEditorScreen.Seg(3, "", false, true, null, null));
      segs.add(new PixelEditorScreen.Seg(2, Lang.t("Brush", "Pinsel"), false, true, null, null));

      for (int b = 1; b <= 3; b++) {
         int size = b;
         segs.add(
            new PixelEditorScreen.Seg(1, String.valueOf(b), this.brush == b, true, Lang.t("Brush size: ", "Pinselgröße: ") + b + " px", () -> this.brush = size)
         );
      }

      segs.add(new PixelEditorScreen.Seg(3, "", false, true, null, null));
      segs.add(
         new PixelEditorScreen.Seg(
            0,
            Lang.t("Mirror", "Spiegeln"),
            this.mirror,
            true,
            Lang.t("Paints on both sides at once", "Malt links und rechts gleichzeitig"),
            () -> this.mirror = !this.mirror
         )
      );
      segs.add(new PixelEditorScreen.Seg(0, Lang.t("Grid", "Raster"), this.grid, true, null, () -> this.grid = !this.grid));
      segs.add(new PixelEditorScreen.Seg(3, "", false, true, null, null));
      segs.add(new PixelEditorScreen.Seg(1, "↶", false, !this.undo.isEmpty() && !this.recoloring, Lang.t("Undo (Ctrl+Z)", "Rückgängig (Strg+Z)"), this::undo));
      segs.add(new PixelEditorScreen.Seg(1, "↷", false, !this.redo.isEmpty() && !this.recoloring, Lang.t("Redo (Ctrl+Y)", "Wiederholen (Strg+Y)"), this::redo));
      return this.flow(ctx, segs, this.areaX1, this.areaX2, y0, mx, my);
   }

   private void renderTransforms(GuiGraphics ctx, int mx, int my) {
      List<PixelEditorScreen.Seg> segs = new ArrayList<>();
      segs.add(
         new PixelEditorScreen.Seg(
            0, Lang.t("Rotate 90°", "Drehen 90°"), false, this.w == this.h, Lang.t("Only for square textures", "Nur bei quadratischen Texturen"), this::rotate
         )
      );
      segs.add(new PixelEditorScreen.Seg(1, "↔", false, true, Lang.t("Flip left/right", "Waagerecht kippen"), () -> this.flip(true)));
      segs.add(new PixelEditorScreen.Seg(1, "↕", false, true, Lang.t("Flip up/down", "Senkrecht kippen"), () -> this.flip(false)));
      segs.add(new PixelEditorScreen.Seg(3, "", false, true, null, null));
      String move = Lang.t("Move by 1 pixel", "Um 1 Pixel verschieben");
      segs.add(new PixelEditorScreen.Seg(1, "←", false, true, move, () -> this.shift(-1, 0)));
      segs.add(new PixelEditorScreen.Seg(1, "→", false, true, move, () -> this.shift(1, 0)));
      segs.add(new PixelEditorScreen.Seg(1, "↑", false, true, move, () -> this.shift(0, -1)));
      segs.add(new PixelEditorScreen.Seg(1, "↓", false, true, move, () -> this.shift(0, 1)));
      segs.add(new PixelEditorScreen.Seg(3, "", false, true, null, null));
      segs.add(
         new PixelEditorScreen.Seg(
            0,
            Lang.t("Outline", "Rand"),
            false,
            true,
            Lang.t("Outline in your color around your shape", "Umrandung in deiner Farbe um deine Form"),
            this::outline
         )
      );
      segs.add(
         new PixelEditorScreen.Seg(
            0,
            Lang.t("Recolor", "Umfärben"),
            this.recoloring,
            true,
            Lang.t("Hue, saturation and brightness of the whole texture", "Farbton, Sättigung und Helligkeit der ganzen Textur"),
            this::startRecolor
         )
      );
      int y = this.areaY2 + 4;
      this.flow(ctx, segs, this.areaX1, this.areaX2 - 40, y, mx, my);
      String size = this.w + " × " + this.h;
      Theme.smallText(ctx, this.font, size, this.areaX2 - this.font.width(size) * 0.75F, y + 5, -10525067, 0.75F, false);
   }

   private int flow(GuiGraphics ctx, List<PixelEditorScreen.Seg> segs, int x1, int x2, int y, int mx, int my) {
      int x = x1;
      int rows = 1;

      for (PixelEditorScreen.Seg s : segs) {
         if (s.kind() == 3) {
            if (x > x1) {
               x += 6;
            }
         } else {
            int bw = s.kind() == 1
               ? 20
               : (s.kind() == 2 ? Math.round(this.font.width(s.label()) * 0.75F) + 4 : this.font.width(s.label()) + 12);
            if (x > x1 && x + bw > x2) {
               x = x1;
               y += 19;
               rows++;
            }

            if (ctx != null) {
               if (s.kind() == 2) {
                  Theme.smallText(ctx, this.font, s.label(), x, y + 5, -10525067, 0.75F, false);
               } else if (s.kind() == 1 && s.label().length() == 1 && !Character.isDigit(s.label().charAt(0))) {
                  this.iconSegment(ctx, x, y, s.label(), s.enabled(), s.tip(), mx, my, s.action());
               } else {
                  boolean hover = mx >= x && mx < x + bw && my >= y && my < y + 16;
                  this.segment(ctx, x, y, bw, s.label(), s.active(), s.enabled(), mx, my, s.action());
                  if (hover && s.tip() != null) {
                     this.toolTip = s.tip();
                  }
               }
            }

            x += bw + 2;
         }
      }

      return rows;
   }

   private void iconSegment(GuiGraphics ctx, int x, int y, String glyph, boolean enabled, String tip, int mx, int my, Runnable action) {
      int bw = 20;
      boolean hover = mx >= x && mx < x + bw && my >= y && my < y + 16;
      Theme.round(ctx, x, y, x + bw, y + 16, hover && enabled ? Theme.CARD_HOVER : Theme.CARD);
      float sc = 1.5F;
      int color = !enabled ? -10525067 : (hover ? -920842 : -6511697);
      Theme.smallText(ctx, this.font, glyph, x + (bw - this.font.width(glyph) * sc) / 2.0F, y + 2.0F, color, sc, false);
      if (hover) {
         this.toolTip = tip;
      }

      if (enabled) {
         this.hots.add(new PixelEditorScreen.Hot(x, y, x + bw, y + 16, action));
      }
   }

   private void renderCanvas(GuiGraphics ctx, int mx, int my) {
      int cw = this.cell * this.w;
      int ch = this.cell * this.h;
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(this.cx1, this.cy1);
      m.scale(this.cell, this.cell);
      ctx.blit(RenderPipelines.GUI_TEXTURED, checker(), 0, 0, 0.0F, 0.0F, this.w, this.h, this.w, this.h, 2, 2);
      ctx.blit(RenderPipelines.GUI_TEXTURED, CANVAS_TEX, 0, 0, 0.0F, 0.0F, this.w, this.h, this.w, this.h, this.w, this.h);
      m.popMatrix();
      if (this.grid && this.cell >= 6) {
         int line = Theme.withAlpha(-1, 0.08F);

         for (int x = 1; x < this.w; x++) {
            ctx.fill(this.cx1 + x * this.cell, this.cy1, this.cx1 + x * this.cell + 1, this.cy1 + ch, line);
         }

         for (int y = 1; y < this.h; y++) {
            ctx.fill(this.cx1, this.cy1 + y * this.cell, this.cx1 + cw, this.cy1 + y * this.cell + 1, line);
         }
      }

      if (this.mirror) {
         ctx.fill(this.cx1 + cw / 2, this.cy1 - 3, this.cx1 + cw / 2 + 1, this.cy1 + ch + 3, Theme.withAlpha(Theme.ACCENT_B, 0.8F));
      }

      Theme.outline(ctx, this.cx1 - 1, this.cy1 - 1, this.cx1 + cw + 1, this.cy1 + ch + 1, 1627389951);
      int hx = Math.floorDiv(mx - this.cx1, this.cell);
      int hy = Math.floorDiv(my - this.cy1, this.cell);
      if (hx >= 0 && hy >= 0 && hx < this.w && hy < this.h) {
         int b = this.tool != PixelEditorScreen.Tool.PEN
               && this.tool != PixelEditorScreen.Tool.ERASER
               && this.tool != PixelEditorScreen.Tool.LINE
               && (this.filledShapes || this.tool != PixelEditorScreen.Tool.RECT && this.tool != PixelEditorScreen.Tool.CIRCLE)
            ? 1
            : this.brush;
         int from = -(b - 1) / 2;
         int to = b / 2;
         int ox1 = Math.max(0, hx + from);
         int oy1 = Math.max(0, hy + from);
         int ox2 = Math.min(this.w, hx + to + 1);
         int oy2 = Math.min(this.h, hy + to + 1);
         Theme.outline(
            ctx,
            this.cx1 + ox1 * this.cell,
            this.cy1 + oy1 * this.cell,
            this.cx1 + ox2 * this.cell,
            this.cy1 + oy2 * this.cell,
            this.tool == PixelEditorScreen.Tool.ERASER ? -1 : this.color
         );
      }
   }

   private void renderRecolor(GuiGraphics ctx, int mx, int my) {
      ctx.fill(this.px, this.py + 28, this.px + this.pw, this.py + this.ph, Theme.withAlpha(-16777216, 0.35F));
      int ow = 240;
      int oh = 112;
      int ox1 = (this.areaX1 + this.areaX2) / 2 - ow / 2;
      int oy1 = Math.max(this.py + 28 + 6, (this.areaY1 + this.areaY2) / 2 - oh / 2);
      int ox2 = ox1 + ow;
      int oy2 = oy1 + oh;
      Theme.round(ctx, ox1, oy1, ox2, oy2, Theme.CARD);
      Theme.outline(ctx, ox1, oy1, ox2, oy2, Theme.withAlpha(Theme.ACCENT_B, 0.6F));
      Theme.label(ctx, this.font, Lang.t("RECOLOR", "UMFÄRBEN"), ox1 + 8, oy1 + 6, -920842);
      this.rcBarX1 = ox1 + 8;
      this.rcBarX2 = ox2 - 8;
      String[] names = new String[]{Lang.t("Hue", "Farbton"), Lang.t("Saturation", "Sättigung"), Lang.t("Brightness", "Helligkeit")};
      float[] vals = new float[]{this.rcHue + 0.5F, (this.rcSat + 1.0F) / 2.0F, (this.rcVal + 1.0F) / 2.0F};
      String[] shown = new String[]{
         String.format(Locale.ROOT, "%+d°", Math.round(this.rcHue * 360.0F)),
         String.format(Locale.ROOT, "%+d %%", Math.round(this.rcSat * 100.0F)),
         String.format(Locale.ROOT, "%+d %%", Math.round(this.rcVal * 100.0F))
      };

      for (int i = 0; i < 3; i++) {
         int ty = oy1 + 20 + i * 20;
         Theme.smallText(ctx, this.font, names[i] + ": " + shown[i], this.rcBarX1, ty, -6511697, 0.75F, false);
         int by = ty + 9;
         this.rcBarY[i] = by;
         if (i == 0) {
            int[] hues = new int[]{-65536, -256, -16711936, -16711681, -16776961, -65281, -65536};

            for (int k = 0; k < 6; k++) {
               int hx1 = this.rcBarX1 + k * (this.rcBarX2 - this.rcBarX1) / 6;
               int hx2 = this.rcBarX1 + (k + 1) * (this.rcBarX2 - this.rcBarX1) / 6;
               Theme.hGradient(ctx, hx1, by, hx2, by + 4, hues[k], hues[k + 1]);
            }
         } else {
            Theme.hGradient(ctx, this.rcBarX1, by, this.rcBarX2, by + 4, i == 1 ? -8750470 : -15724528, i == 1 ? -1754827 : -1);
         }

         int kx = this.rcBarX1 + Math.round(vals[i] * (this.rcBarX2 - this.rcBarX1 - 1));
         ctx.fill(kx - 1, by - 3, kx + 2, by + 7, -1);
      }

      int bw = (ow - 22) / 2;
      this.button(ctx, ox1 + 8, oy2 - 22, bw, 16, Lang.t("Apply", "Übernehmen"), true, mx, my, this::applyRecolorNow);
      this.button(ctx, ox1 + 14 + bw, oy2 - 22, bw, 16, Lang.t("Cancel", "Abbrechen"), false, mx, my, this::cancelRecolor);
   }

   private void renderSide(GuiGraphics ctx, int mx, int my) {
      int y1 = this.py + 28 + 7;
      int y2 = this.py + this.ph - 30;
      Theme.round(ctx, this.rx1, y1, this.rx2, y2, Theme.CARD);
      int x = this.rx1 + 8;
      int iw = this.rx2 - this.rx1 - 16;
      Theme.label(ctx, this.font, Lang.t("COLOR", "FARBE"), x, y1 + 6, -920842);
      Theme.round(ctx, this.rx2 - 46, y1 + 4, this.rx2 - 26, y1 + 15, this.paint() == 0 ? 1090519039 : this.paint());
      Theme.round(ctx, this.rx2 - 22, y1 + 6, this.rx2 - 8, y1 + 15, this.color2);
      Theme.outline(ctx, this.rx2 - 22, y1 + 6, this.rx2 - 8, y1 + 15, 1627389951);
      if (mx >= this.rx2 - 22 && mx < this.rx2 - 8 && my >= y1 + 4 && my < y1 + 16) {
         this.toolTip = Lang.t("Color 2 (end of the gradient) - click: swap", "Farbe 2 (Ende vom Verlauf) - Klick: tauschen");
      }

      this.hots.add(new PixelEditorScreen.Hot(this.rx2 - 22, y1 + 4, this.rx2 - 8, y1 + 16, this::swapColors));
      String hex = String.format("#%06X", this.color & 16777215) + (this.alpha < 255 ? "  " + Math.round(this.alpha * 100.0F / 255.0F) + "%" : "");
      Theme.smallText(ctx, this.font, hex, this.rx2 - 50 - this.font.width(hex) * 0.75F, y1 + 7, -6511697, 0.75F, false);
      this.svX = x;
      this.svY = y1 + 20;
      this.svW = iw;
      this.svH = 50;
      int steps = 24;

      for (int i = 0; i < steps; i++) {
         float s = (float)i / (steps - 1);
         int x1 = this.svX + i * this.svW / steps;
         int x2 = this.svX + (i + 1) * this.svW / steps;
         ctx.fillGradient(x1, this.svY, x2, this.svY + this.svH, Color.HSBtoRGB(this.hue, s, 1.0F) | 0xFF000000, -16777216);
      }

      int kx = this.svX + Math.round(this.sat * (this.svW - 1));
      int ky = this.svY + Math.round((1.0F - this.val) * (this.svH - 1));
      Theme.outline(ctx, kx - 2, ky - 2, kx + 3, ky + 3, -1);
      this.hueY = this.svY + this.svH + 4;
      int[] hues = new int[]{-65536, -256, -16711936, -16711681, -16776961, -65281, -65536};

      for (int k = 0; k < 6; k++) {
         int hx1 = this.svX + k * this.svW / 6;
         int hx2 = this.svX + (k + 1) * this.svW / 6;
         Theme.hGradient(ctx, hx1, this.hueY, hx2, this.hueY + 7, hues[k], hues[k + 1]);
      }

      int hk = this.svX + Math.round(this.hue * (this.svW - 1));
      ctx.fill(hk - 1, this.hueY - 1, hk + 2, this.hueY + 8, -1);
      this.alphaY = this.hueY + 11;
      ctx.fill(this.svX, this.alphaY, this.svX + this.svW, this.alphaY + 7, -14013128);
      Theme.hGradient(ctx, this.svX, this.alphaY, this.svX + this.svW, this.alphaY + 7, this.color & 16777215, this.color | 0xFF000000);
      int ak = this.svX + Math.round(this.alpha / 255.0F * (this.svW - 1));
      ctx.fill(ak - 1, this.alphaY - 1, ak + 2, this.alphaY + 8, -1);
      if (mx >= this.svX && mx < this.svX + this.svW && my >= this.alphaY - 2 && my < this.alphaY + 9) {
         this.toolTip = Lang.t("Opacity: ", "Deckkraft: ") + Math.round(this.alpha * 100.0F / 255.0F) + " %";
      }

      int sw = Math.max(8, (iw - 11) / 12);
      int py0 = this.alphaY + 12;

      for (int i = 0; i < PALETTE.length; i++) {
         int c = PALETTE[i];
         int sx = x + i % 12 * (sw + 1);
         int sy = py0 + i / 12 * (sw + 1);
         ctx.fill(sx, sy, sx + sw, sy + sw, c);
         if (c == this.color) {
            Theme.outline(ctx, sx - 1, sy - 1, sx + sw + 1, sy + sw + 1, -1);
         }

         this.hots.add(new PixelEditorScreen.Hot(sx, sy, sx + sw, sy + sw, () -> this.useColor(c)));
      }

      int ry = py0 + 2 * (sw + 1) + 4;
      Theme.smallText(ctx, this.font, Lang.t("Recent", "Zuletzt"), x, ry + 2, -10525067, 0.75F, false);
      int rxs = x + 36;

      for (int i = 0; i < this.recent.size(); i++) {
         int c = this.recent.get(i);
         ctx.fill(rxs + i * (sw + 1), ry, rxs + i * (sw + 1) + sw, ry + sw, c);
         int fx = rxs + i * (sw + 1);
         this.hots.add(new PixelEditorScreen.Hot(fx, ry, fx + sw, ry + sw, () -> this.useColor(c)));
      }

      int pvY = ry + sw + 8;
      Theme.label(ctx, this.font, Lang.t("PREVIEW", "VORSCHAU"), x, pvY, -920842);
      int pyy = pvY + 12;
      int pxx = x;

      for (int scale : this.cape ? new int[]{1, 3} : new int[]{1, 2, 4}) {
         int sizeW = 16 * scale;
         int sizeH = Math.max(1, 16 * scale * this.h / this.w);
         ctx.fillGradient(pxx, pyy, pxx + sizeW + 4, pyy + sizeH + 4, Theme.PREVIEW_TOP, Theme.PREVIEW_BOTTOM);
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(pxx + 2, pyy + 2);
         m.scale((float)sizeW / this.w, (float)sizeH / this.h);
         ctx.blit(RenderPipelines.GUI_TEXTURED, CANVAS_TEX, 0, 0, 0.0F, 0.0F, this.w, this.h, this.w, this.h, this.w, this.h);
         m.popMatrix();
         pxx += sizeW + 8;
      }

      int by = y2 - 24;
      if (this.cape) {
         this.renderCapeButtons(ctx, x, iw, by, mx, my);
      } else {
         Theme.smallText(ctx, this.font, Lang.t("Name", "Name"), x, this.nameBox.getY() - 10, -10525067, 0.75F, false);
         Theme.round(
            ctx,
            this.nameBox.getX() - 3,
            this.nameBox.getY() - 3,
            this.nameBox.getX() + this.nameBox.getWidth() + 3,
            this.nameBox.getY() + 11,
            Theme.FIELD
         );
         this.button(ctx, x, by, iw, 18, Lang.t("Save & put on", "Speichern & anziehen"), true, mx, my, this::save);
         this.button(ctx, x, by - 50, iw / 2 - 2, 16, Lang.t("Reset", "Zurücksetzen"), false, mx, my, () -> {
            this.cancelRecolor();
            this.snapshot();
            this.pixels = (int[])this.original.clone();
            this.dirtyTex = true;
         });
      }
   }

   private void segment(GuiGraphics ctx, int x, int y, int bw, String label, boolean active, boolean enabled, int mx, int my, Runnable action) {
      boolean hover = enabled && mx >= x && mx < x + bw && my >= y && my < y + 16;
      Theme.round(
         ctx, x, y, x + bw, y + 16, active ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD)
      );
      int tc = !enabled ? -10525067 : (active ? -1 : (hover ? -920842 : -6511697));
      ctx.drawString(this.font, label, x + (bw - this.font.width(label)) / 2, y + 4, tc, active);
      if (enabled && action != null) {
         this.hots.add(new PixelEditorScreen.Hot(x, y, x + bw, y + 16, action));
      }
   }

   private void button(GuiGraphics ctx, int x, int y, int bw, int bh, String label, boolean accent, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + bw && my >= y && my < y + bh;
      int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + bw, y + bh, bg);
      String shown = Theme.ellipsize(this.font, label, bw - 6);
      ctx.drawString(
         this.font, shown, x + (bw - this.font.width(shown)) / 2, y + (bh - 8) / 2, accent ? -1 : (hover ? -920842 : -6511697), accent
      );
      this.hots.add(new PixelEditorScreen.Hot(x, y, x + bw, y + bh, action));
   }

   private boolean onCanvas(double mx, double my) {
      return mx >= this.cx1 && my >= this.cy1 && mx < this.cx1 + this.cell * this.w && my < this.cy1 + this.cell * this.h;
   }

   private int canvasX(double mx) {
      return Math.max(0, Math.min(this.w - 1, (int)Math.floor((mx - this.cx1) / this.cell)));
   }

   private int canvasY(double my) {
      return Math.max(0, Math.min(this.h - 1, (int)Math.floor((my - this.cy1) / this.cell)));
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (this.recoloring) {
         if (click.button() == 0) {
            for (int i = 0; i < 3; i++) {
               if (mx >= this.rcBarX1 - 3 && mx < this.rcBarX2 + 3 && my >= this.rcBarY[i] - 5 && my < this.rcBarY[i] + 9) {
                  this.dragSlider = i;
                  this.dragRecolor(mx);
                  return true;
               }
            }

            for (PixelEditorScreen.Hot hh : this.hots) {
               if (mx >= hh.x1() && mx < hh.x2() && my >= hh.y1() && my < hh.y2()) {
                  if (ModConfig.get().sounds) {
                     Compat.playClick();
                  }

                  hh.action().run();
                  return true;
               }
            }
         }

         return true;
      } else {
         if (this.onCanvas(mx, my)) {
            int x = this.canvasX(mx);
            int y = this.canvasY(my);
            if (click.button() == 1) {
               this.take(x, y);
               return true;
            }

            if (click.button() == 0) {
               if (this.tool != PixelEditorScreen.Tool.PICK) {
                  this.snapshot();
               }

               this.painting = true;
               this.apply(x, y, true);
               if (this.tool != PixelEditorScreen.Tool.PICK && this.tool != PixelEditorScreen.Tool.ERASER) {
                  this.remember();
               }

               return true;
            }
         }

         if (click.button() == 0) {
            if (mx >= this.svX && mx < this.svX + this.svW && my >= this.svY && my < this.svY + this.svH) {
               this.draggingSv = true;
               this.dragColor(mx, my);
               return true;
            }

            if (mx >= this.svX && mx < this.svX + this.svW && my >= this.hueY - 2 && my < this.hueY + 9) {
               this.draggingHue = true;
               this.dragColor(mx, my);
               return true;
            }

            if (mx >= this.svX && mx < this.svX + this.svW && my >= this.alphaY - 2 && my < this.alphaY + 9) {
               this.draggingAlpha = true;
               this.dragColor(mx, my);
               return true;
            }

            for (PixelEditorScreen.Hot hhx : this.hots) {
               if (mx >= hhx.x1() && mx < hhx.x2() && my >= hhx.y1() && my < hhx.y2()) {
                  if (ModConfig.get().sounds) {
                     Compat.playClick();
                  }

                  if (this.nameBox.isFocused()) {
                     this.nameBox.setFocused(false);
                     this.setFocused(null);
                  }

                  hhx.action().run();
                  return true;
               }
            }

            if (mx >= this.px && mx < this.px + this.pw && my >= this.py && my < this.py + 28) {
               this.startMove(mx, my);
               return true;
            }
         }

         return super.mouseClickedScaled(click, doubled);
      }
   }

   private void dragRecolor(double mx) {
      float v = (float)Math.max(0.0, Math.min(1.0, (mx - this.rcBarX1) / Math.max(1, this.rcBarX2 - this.rcBarX1 - 1)));
      switch (this.dragSlider) {
         case 0:
            this.rcHue = v - 0.5F;
            break;
         case 1:
            this.rcSat = v * 2.0F - 1.0F;
            break;
         case 2:
            this.rcVal = v * 2.0F - 1.0F;
            break;
         default:
            return;
      }

      this.recolor();
   }

   private void dragColor(double mx, double my) {
      if (this.draggingAlpha) {
         this.alpha = Math.round((float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1))) * 255.0F);
         if (this.tool == PixelEditorScreen.Tool.PICK || this.tool == PixelEditorScreen.Tool.ERASER) {
            this.tool = PixelEditorScreen.Tool.PEN;
         }
      } else {
         if (this.draggingSv) {
            this.sat = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
            this.val = 1.0F - (float)Math.max(0.0, Math.min(1.0, (my - this.svY) / (this.svH - 1)));
         } else if (this.draggingHue) {
            this.hue = (float)Math.max(0.0, Math.min(0.999, (mx - this.svX) / this.svW));
         }

         this.colorFromHsv();
         if (this.tool == PixelEditorScreen.Tool.PICK || this.tool == PixelEditorScreen.Tool.ERASER) {
            this.tool = PixelEditorScreen.Tool.PEN;
         }
      }
   }

   @Override
   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      if (this.recoloring) {
         if (this.dragSlider >= 0) {
            this.dragRecolor(click.x());
         }

         return true;
      } else if (this.draggingSv || this.draggingHue || this.draggingAlpha) {
         this.dragColor(click.x(), click.y());
         return true;
      } else if (this.painting && this.shapeTool()) {
         int x = this.canvasX(click.x());
         int y = this.canvasY(click.y());
         if (x != this.lastPx || y != this.lastPy) {
            this.apply(x, y, false);
         }

         return true;
      } else if (this.painting
         && (this.tool == PixelEditorScreen.Tool.PEN || this.tool == PixelEditorScreen.Tool.ERASER)
         && this.onCanvas(click.x(), click.y())) {
         this.apply(this.canvasX(click.x()), this.canvasY(click.y()), false);
         return true;
      } else {
         return super.mouseDraggedScaled(click, dx, dy);
      }
   }

   @Override
   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      if (this.draggingSv || this.draggingHue) {
         this.remember();
      }

      this.painting = this.draggingSv = this.draggingHue = this.draggingAlpha = false;
      this.dragSlider = -1;
      this.shapeBase = null;
      this.lastPx = this.lastPy = -1;
      return super.mouseReleasedScaled(click);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (mouseX >= this.lx1 && mouseX < this.lx2) {
         this.listScroll -= (float)vertical * 18.0F;
         return true;
      } else {
         return super.mouseScrolledScaled(mouseX, mouseY, horizontal, vertical);
      }
   }

   public boolean keyPressed(KeyEvent input) {
      if (this.recoloring && input.key() == com.astra.compat.Keys.of(256)) {
         this.cancelRecolor();
         return true;
      } else {
         if (!this.nameBox.isFocused() && input.hasControlDown()) {
            if (input.key() == 90) {
               this.undo();
               return true;
            }

            if (input.key() == 89) {
               this.redo();
               return true;
            }
         }

         return super.keyPressed(input);
      }
   }

   public void onClose() {
      if (this.texture != null) {
         this.minecraft.getTextureManager().release(CANVAS_TEX);
      }

      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   void paintForTest() {
      this.snapshot();

      for (int i = 3; i < 13; i++) {
         this.set(i, i, -1292135);
         this.set(i, 15 - i, -5745161);
      }

      this.fill(0, 0, -14796150);
   }

   void saveForTest() {
      this.save();
   }

   String savedForTest() {
      if (this.lastSaved == null) {
         return "nichts gespeichert";
      } else {
         try {
            Path dir = PackImporter.packsDir().resolve(this.lastSaved.folder());

            long pngs;
            try (Stream<Path> s = Files.walk(dir.resolve("assets"))) {
               pngs = s.filter(p -> p.toString().endsWith(".png")).count();
            }

            BufferedImage img = ImageIO.read(dir.resolve(this.target.path()).toFile());
            return "gespeichert " + this.lastSaved.folder() + " bilder " + pngs + " haupt " + (img == null ? "-" : img.getWidth() + "x" + img.getHeight());
         } catch (Exception var9) {
            return "gespeichert FEHLER " + var9;
         }
      }
   }

   String featureForTest(int step) {
      switch (step) {
         case 0:
            this.snapshot();
            Arrays.fill(this.pixels, 0);
            this.tool = PixelEditorScreen.Tool.RECT;
            this.filledShapes = true;
            this.color = -1754827;
            this.drawTestShape(1, 1, 6, 6);
            this.tool = PixelEditorScreen.Tool.CIRCLE;
            this.filledShapes = false;
            this.brush = 2;
            this.color = -12877066;
            this.drawTestShape(7, 7, 14, 14);
            this.tool = PixelEditorScreen.Tool.LINE;
            this.brush = 1;
            this.color = -10044566;
            this.drawTestShape(0, 15, 15, 0);
            return "formen rechteck(3,3)="
               + this.hex(3, 3)
               + " kreisrand(7,10)="
               + this.hex(7, 10)
               + " kreismitte(10,10)="
               + this.hex(10, 10)
               + " linie(15,0)="
               + this.hex(15, 0);
         case 1:
            this.snapshot();
            Arrays.fill(this.pixels, 0);
            this.tool = PixelEditorScreen.Tool.GRADIENT;
            this.color = -1754827;
            this.color2 = -12877066;
            this.drawTestShape(0, 0, 15, 15);
            return "verlauf (0,0)=" + this.hex(0, 0) + " (8,8)=" + this.hex(8, 8) + " (15,15)=" + this.hex(15, 15);
         case 2:
            this.startRecolor();
            this.rcHue = 0.33333334F;
            this.recolor();
            return "umfaerben offen (0,0)=" + this.hex(0, 0) + " (15,15)=" + this.hex(15, 15);
         case 3:
            this.applyRecolorNow();
            this.featureForTest(0);
            int before = this.pixels[3 * this.w + 3];
            this.rotate();
            int rotated = this.pixels[3 * this.w + (this.w - 1 - 3)];
            this.flip(true);
            this.shift(1, 0);
            Arrays.fill(this.pixels, 0);
            this.set(7, 7, -1);
            this.color = -16777216;
            this.alpha = 255;
            this.outline();
            return "drehen ok=" + (before == rotated) + " rand(6,7)=" + this.hex(6, 7) + " rand(7,6)=" + this.hex(7, 6) + " ecke(6,6)=" + this.hex(6, 6);
         case 4:
            this.featureForTest(0);
            this.tool = PixelEditorScreen.Tool.REPLACE;
            this.alpha = 128;
            this.color = -14020;
            this.replace(this.pixels[3 * this.w + 3], this.paint());
            this.alpha = 255;
            return "ersetzen rechteck(3,3)=" + this.hex(3, 3);
         case 5:
            this.toggleHd();
            return "hd " + this.w + "x" + this.h + " (6,6)=" + this.hex(6, 6) + " (7,7)=" + this.hex(7, 7);
         case 6:
            try {
               Path p = this.minecraft.gameDirectory.toPath().resolve("pixel_test.png");
               BufferedImage img = new BufferedImage(4, 4, 2);

               for (int y = 0; y < 4; y++) {
                  for (int x = 0; x < 4; x++) {
                     img.setRGB(x, y, (x + y) % 2 == 0 ? -65281 : -16711681);
                  }
               }

               ImageIO.write(img, "png", p.toFile());
               this.importImage(List.of(p));
               Files.deleteIfExists(p);
            } catch (Exception var6) {
               return "bild FEHLER " + var6;
            }

            return "bild " + this.w + "x" + this.h + " (0,0)=" + this.hex(0, 0) + " (" + this.w / 4 + ",0)=" + this.hex(this.w / 4, 0);
         default:
            return "?";
      }
   }

   String targetForTest(StyleCatalog.Category c) {
      for (PixelEditorScreen.Target t : TARGETS) {
         if (t.category() == c) {
            this.target = t;
            this.load(false);
            return "ziel " + c + " " + this.w + "x" + this.h + " dateien " + (1 + t.extra().size());
         }
      }

      return "ziel " + c + " FEHLT";
   }

   private void drawTestShape(int x0, int y0, int x1, int y1) {
      this.shapeBase = (int[])this.pixels.clone();
      this.shapeX0 = x0;
      this.shapeY0 = y0;
      this.drawShape(x1, y1);
      this.shapeBase = null;
   }

   private String hex(int x, int y) {
      return x >= 0 && y >= 0 && x < this.w && y < this.h ? String.format("%08X", this.pixels[y * this.w + x]) : "-";
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private record Seg(int kind, String label, boolean active, boolean enabled, String tip, Runnable action) {
   }

   public record Target(StyleCatalog.Category category, Item icon, String itemId, String path, List<String> extra) {
      public boolean entity() {
         return this.path.contains("/textures/entity/");
      }
   }

   private static enum Tool {
      PEN,
      ERASER,
      FILL,
      PICK,
      REPLACE,
      LINE,
      RECT,
      CIRCLE,
      GRADIENT;
   }
}
