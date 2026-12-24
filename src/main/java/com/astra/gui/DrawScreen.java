package com.astra.gui;

import com.astra.AnchorParts;
import com.astra.BlockDrawings;
import com.astra.Category;
import com.astra.Drawings;
import com.astra.ItemTextures;
import com.astra.AstraClient;
import com.astra.Variant;
import com.astra.WornArmour;
import com.astra.compat.AstraBaseScreen;
import com.mojang.blaze3d.platform.NativeImage;
import com.astra.compat.Gui;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

public class DrawScreen extends AstraBaseScreen {
   private static final int[] PALETTE = new int[]{
      -1,
      -3750202,
      -7631989,
      -11908534,
      -15066598,
      -16777216,
      -50373,
      -30177,
      -9925,
      -8519877,
      -13710272,
      -16717313,
      -12867585,
      -13677569,
      -7717889,
      -2540545,
      -37931,
      -7644629,
      -43691,
      -11141291,
      -11141121,
      -171,
      -5635926,
      -22016
   };
   private final AstraScreen parent;
   private final Category category;
   private final ItemTextures.Entry item;
   private final String editing;
   private int w;
   private int h;
   private int[] px;
   private final Category.Target worn;
   private int[] iconPx;
   /** Crosshair editor: true = Transparent (the vanilla see-through look), false = White. */
   private boolean xhairTransparent = com.astra.AstraConfig.get(com.astra.Toggle.INVERT_CROSSHAIR);
   private int[] wornPx;
   private int[] baseWorn;
   private int iw;
   private int ih;
   private int ww;
   private int wh;
   private boolean onWorn;
   private boolean wornTouched;
   private final boolean crystal;
   private int[] cubePx;
   private int[] glassPx;
   private int[] entity;
   private int ew;
   private int eh;
   private int scale;
   private boolean onGlass;
   private int[][] partPx;
   private int[] partW;
   private int[] partH;
   private String[] partKeys;
   private String[] partLabels;
   private boolean[] partTouched;
   private int part;
   private List<WornArmour.Face> wornFaces;
   private int wornFace;
   private int[] faceBox;
   private static final int MAX_FRAMES = 4;
   private final List<int[]> frames = new ArrayList<>();
   private int frame;
   private int frameTime = 4;
   private boolean animatable;
   private final Deque<int[]> undo = new ArrayDeque<>();
   private final List<DrawScreen.Btn> buttons = new ArrayList<>();
   private DrawScreen.Tool tool = DrawScreen.Tool.PENCIL;
   private int color = -1;
   private float hue = 0.0F;
   private float sat = 0.0F;
   private float val = 1.0F;
   private boolean mirror;
   private boolean grid = true;
   private String name;
   private EditBox nameField;
   private Component status = Component.empty();
   private int drag;
   private int cell;
   private int cx;
   private int cy;
   private int panelX;
   private int svX;
   private int svY;
   private int svW;
   private int svH;
   private int hueY;
   private int palY;
   private int prevY;
   private BlockLooksScreen blockPage;
   private static final Identifier CANVAS_ID = Identifier.fromNamespaceAndPath("astra", "draw_canvas");
   private DynamicTexture canvasTex;
   private int texW;
   private int texH;

   public static DrawScreen forCrystal(AstraScreen parent, NativeImage entityTexture, String editing) {
      return new DrawScreen(parent, entityTexture, editing);
   }

   private DrawScreen(AstraScreen parent, NativeImage ent, String editing) {
      super(Component.literal("Draw your own"));
      this.parent = parent;
      this.category = Category.END_CRYSTAL;
      this.item = null;
      this.worn = null;
      this.editing = editing;
      this.name = editing != null ? editing : "";
      this.crystal = true;
      this.ew = ent.getWidth();
      this.eh = ent.getHeight();
      this.scale = Math.max(1, this.ew / 64);
      this.entity = new int[this.ew * this.eh];

      for (int y = 0; y < this.eh; y++) {
         for (int x = 0; x < this.ew; x++) {
            this.entity[y * this.ew + x] = Gui.px(ent, x, y);
         }
      }

      ent.close();
      this.w = this.h = 8 * this.scale;
      this.glassPx = this.face(0, 0);
      this.cubePx = this.face(32 * this.scale, 0);
      this.px = this.cubePx;
   }

   private int[] face(int u, int v) {
      int d = 8 * this.scale;
      int[] f = new int[d * d];

      for (int y = 0; y < d; y++) {
         for (int x = 0; x < d; x++) {
            f[y * d + x] = this.entity[(v + d + y) * this.ew + u + d + x];
         }
      }

      return f;
   }

   private void wrap(int[] out, int u, int v, int[] f) {
      int d = 8 * this.scale;
      int[][] at = new int[][]{{u + d, v}, {u + 2 * d, v}, {u, v + d}, {u + d, v + d}, {u + 2 * d, v + d}, {u + 3 * d, v + d}};

      for (int[] p : at) {
         for (int y = 0; y < d; y++) {
            for (int x = 0; x < d; x++) {
               out[(p[1] + y) * this.ew + p[0] + x] = f[y * d + x];
            }
         }
      }
   }

   private void switchPart(boolean glass) {
      if (glass != this.onGlass) {
         this.onGlass = glass;
         this.px = glass ? this.glassPx : this.cubePx;
         this.undo.clear();
      }
   }

   private void setUpParts(NativeImage[] starts, String[] keys, String[] labels) {
      this.animatable = false;
      int n = keys.length;
      this.partPx = new int[n][];
      this.partW = new int[n];
      this.partH = new int[n];
      this.partKeys = keys;
      this.partLabels = labels;
      this.partTouched = new boolean[n];
      this.partPx[0] = this.iconPx;
      this.partW[0] = this.iw;
      this.partH[0] = this.ih;

      for (int i = 1; i < n; i++) {
         NativeImage img = starts[i];
         this.partW[i] = img != null ? img.getWidth() : 16;
         this.partH[i] = img != null ? img.getHeight() : 16;
         this.partPx[i] = img != null ? WornArmour.pixels(img) : new int[256];
         if (img != null) {
            img.close();
         }
      }
   }

   public static DrawScreen forAnchor(AstraScreen parent, NativeImage[] starts, String editing) {
      DrawScreen s = new DrawScreen(parent, Category.RESPAWN_ANCHOR, starts[0], editing);
      List<String[]> parts = AnchorParts.PARTS;
      s.setUpParts(starts, parts.stream().map(p -> (String)p[1]).toArray(String[]::new), parts.stream().map(p -> (String)p[2]).toArray(String[]::new));
      Arrays.fill(s.partTouched, true);
      return s;
   }

   public static DrawScreen forBlock(AstraScreen parent, Category category, NativeImage start, String editing) {
      return forParts(parent, category, start, editing, new String[]{null, "top", "bottom"}, new String[]{"Sides", "Top", "Bottom"}, new NativeImage[3]);
   }

   public static DrawScreen forParts(
      AstraScreen parent, Category category, NativeImage start, String editing, String[] keys, String[] labels, NativeImage[] fallbacks
   ) {
      DrawScreen s = new DrawScreen(parent, category, start, editing);
      if (s.frames.size() > 1) {
         for (int i = 1; i < fallbacks.length; i++) {
            if (fallbacks[i] != null) {
               fallbacks[i].close();
            }
         }

         return s;
      } else {
         int n = keys.length;
         NativeImage[] starts = new NativeImage[n];
         boolean[] had = new boolean[n];

         for (int i = 1; i < n; i++) {
            try {
               starts[i] = editing == null ? null : Drawings.loadPart(category, editing, keys[i]);
               had[i] = starts[i] != null;
               if (starts[i] == null) {
                  starts[i] = fallbacks[i];
               } else if (fallbacks[i] != null) {
                  fallbacks[i].close();
               }

               if (starts[i] == null) {
                  starts[i] = WornArmour.toImage(s.iconPx, s.iw, s.ih);
               }
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Couldn't load the {} to draw on", keys[i], e);
            }
         }

         s.setUpParts(starts, keys, labels);
         s.partTouched = had;
         return s;
      }
   }

   private void setUpFaces(List<ItemTextures.Face> faces) {
      int n = faces.size();
      NativeImage[] starts = new NativeImage[n];
      String[] keys = new String[n];
      String[] labels = new String[n];
      boolean[] had = new boolean[n];

      for (int i = 0; i < n; i++) {
         ItemTextures.Face f = faces.get(i);
         keys[i] = f.key();
         labels[i] = f.label();
         if (i != 0) {
            try {
               starts[i] = this.blockPage == null
                  ? ItemTextures.loadFace(this.item.id(), f.key())
                  : (this.editing == null ? null : BlockDrawings.loadFace(this.item.id(), this.editing, f.key()));
               had[i] = starts[i] != null;
               if (starts[i] == null && f.texture() != null) {
                  byte[] b = Variant.readVanillaAsset("textures/" + f.texture());
                  if (b != null) {
                     starts[i] = PreviewImages.firstFrame(NativeImage.read(b));
                  }
               }

               if (starts[i] == null) {
                  starts[i] = WornArmour.toImage(this.iconPx, this.iw, this.ih);
               }
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Couldn't load the {} of {} to draw on", new Object[]{f.key(), this.item.id(), e});
            }
         }
      }

      this.setUpParts(starts, keys, labels);
      this.partTouched = had;
   }

   private void showAnchorPart(int i) {
      if (i != this.part) {
         this.part = i;
         this.px = this.partPx[i];
         this.w = this.partW[i];
         this.h = this.partH[i];
         this.undo.clear();
      }
   }

   private void showWorn(boolean show) {
      if (show != this.onWorn) {
         this.onWorn = show;
         if (show) {
            if (!this.wornTouched) {
               this.wornPx = WornArmour.matchColours(this.baseWorn, this.iconPx);
            }

            this.cropWornFace();
         } else {
            this.commitWornFace();
            this.px = this.iconPx;
            this.w = this.iw;
            this.h = this.ih;
         }

         this.undo.clear();
      }
   }

   private void matchWorn() {
      this.commitWornFace();
      this.pushUndo();
      System.arraycopy(WornArmour.matchColours(this.baseWorn, this.iconPx), 0, this.wornPx, 0, this.wornPx.length);
      this.cropWornFace();
   }

   private void showWornFace(int i) {
      if (i != this.wornFace) {
         this.commitWornFace();
         this.wornFace = i;
         this.cropWornFace();
         this.undo.clear();
      }
   }

   private void cropWornFace() {
      int[] box = this.wornFace == 0 ? null : this.wornFaces.get(this.wornFace).box();
      int k = Math.max(1, this.ww / (this.worn.region() != null ? this.worn.region()[2] : 64));
      if (box != null && ((box[0] + box[2]) * k > this.ww || (box[1] + box[3]) * k > this.wh)) {
         box = null;
      }

      if (box == null) {
         this.faceBox = null;
         this.px = this.wornPx;
         this.w = this.ww;
         this.h = this.wh;
      } else {
         this.faceBox = new int[]{box[0] * k, box[1] * k, box[2] * k, box[3] * k};
         this.w = this.faceBox[2];
         this.h = this.faceBox[3];
         this.px = new int[this.w * this.h];

         for (int y = 0; y < this.h; y++) {
            System.arraycopy(this.wornPx, (this.faceBox[1] + y) * this.ww + this.faceBox[0], this.px, y * this.w, this.w);
         }
      }
   }

   private void commitWornFace() {
      if (this.onWorn && this.faceBox != null) {
         for (int y = 0; y < this.h; y++) {
            System.arraycopy(this.px, y * this.w, this.wornPx, (this.faceBox[1] + y) * this.ww + this.faceBox[0], this.w);
         }
      }
   }

   private void showFrame(int i) {
      this.frame = Math.floorMod(i, this.frames.size());
      this.px = this.frames.get(this.frame);
      this.undo.clear();
   }

   private void addFrame() {
      if (this.frames.size() >= 4) {
         this.status = Component.literal("4 frames max").withStyle(ChatFormatting.GOLD);
      } else {
         this.frames.add(this.frame + 1, (int[])this.px.clone());
         this.showFrame(this.frame + 1);
      }
   }

   private void removeFrame() {
      if (this.frames.size() > 1) {
         this.frames.remove(this.frame);
         this.showFrame(Math.min(this.frame, this.frames.size() - 1));
      }
   }

   public DrawScreen(AstraScreen parent, Category category, NativeImage start, String editing) {
      this(parent, category, null, start, editing, category.wornTarget(), null);
   }

   public static DrawScreen forItem(AstraScreen parent, ItemTextures.Entry item, NativeImage start, boolean custom) {
      DrawScreen s = new DrawScreen(parent, null, item, start, custom ? item.id() : null, WornArmour.wornTarget(item.id()), null);
      List<ItemTextures.Face> faces = ItemTextures.faces(item);
      if (faces.size() > 1 && s.frames.size() == 1 && s.worn == null) {
         s.setUpFaces(faces);
      }

      return s;
   }

   public static DrawScreen forBlock(BlockLooksScreen page, AstraScreen parent, ItemTextures.Entry block, NativeImage start, String editing) {
      DrawScreen s = new DrawScreen(parent, null, block, start, editing, null, page);
      if (editing == null) {
         s.name = BlockDrawings.newName(block.id());
      }

      List<ItemTextures.Face> faces = ItemTextures.faces(block);
      if (faces.size() > 1 && s.frames.size() == 1) {
         s.setUpFaces(faces);
      }

      return s;
   }

   private DrawScreen(
      AstraScreen parent,
      Category category,
      ItemTextures.Entry item,
      NativeImage start,
      String editing,
      Category.Target wornTarget,
      BlockLooksScreen blockPage
   ) {
      super(Component.literal("Draw your own"));
      this.parent = parent;
      this.blockPage = blockPage;
      this.category = category;
      this.item = item;
      this.editing = editing;
      this.name = editing == null || item != null && blockPage == null ? "" : editing;
      this.crystal = false;
      if (start != null) {
         this.w = start.getWidth();
         this.h = start.getHeight();
         this.px = WornArmour.pixels(start);
         start.close();
      } else {
         this.w = this.h = 16;
         this.px = new int[this.w * this.h];
      }

      int savedTime = editing == null
         ? 0
         : (
            blockPage != null
               ? BlockDrawings.frameTime(item.id(), editing)
               : (item != null ? ItemTextures.frameTime(item.id()) : Drawings.frameTime(category, editing))
         );
      if (savedTime > 0 && this.h > this.w && this.h % this.w == 0) {
         int n = Math.min(4, this.h / this.w);

         for (int f = 0; f < n; f++) {
            this.frames.add(Arrays.copyOfRange(this.px, f * this.w * this.w, (f + 1) * this.w * this.w));
         }

         this.px = this.frames.get(0);
         this.h = this.w;
         this.frameTime = savedTime;
      } else {
         this.frames.add(this.px);
      }

      this.iconPx = this.px;
      this.iw = this.w;
      this.ih = this.h;
      Category.Target found = null;
      if (wornTarget != null) {
         try (NativeImage base = WornArmour.vanillaPart(wornTarget)) {
            if (base != null) {
               found = wornTarget;
               this.ww = base.getWidth();
               this.wh = base.getHeight();
               this.baseWorn = WornArmour.pixels(base);
               NativeImage saved = editing == null ? null : (item != null ? ItemTextures.loadWorn(item.id()) : Drawings.loadWorn(category, editing));
               if (saved != null) {
                  if (saved.getWidth() == this.ww && saved.getHeight() == this.wh) {
                     this.wornPx = WornArmour.pixels(saved);
                     this.wornTouched = true;
                  }

                  saved.close();
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't load worn armour to draw on", e);
         }
      }

      this.worn = found;
      this.wornFaces = found != null ? WornArmour.faces(found) : List.of();
      this.animatable = found == null;
   }

   @Override
   protected void init() {
      this.buttons.clear();
      int top = 34;
      int bottom = this.height - 10;
      this.panelX = this.width - 206;
      int areaW = this.panelX - 24;
      int areaH = bottom - top - 6;
      if (this.worn != null && this.onWorn) {
         int n = this.wornFaces.size() + 1;
         int perRow = n > 6 ? (n + 1) / 2 : n;
         int rows = (n + perRow - 1) / perRow;
         int qw = Math.min(56, (areaW - 3 * (perRow - 1)) / perRow);
         int rowW = perRow * qw + 3 * (perRow - 1);
         int by0 = bottom - rows * 18 + 2;

         for (int i = 0; i < n; i++) {
            int idx = i;
            int bx = 12 + (areaW - rowW) / 2 + i % perRow * (qw + 3);
            int by = by0 + i / perRow * 18;
            if (i == n - 1) {
               this.buttons.add(new DrawScreen.Btn(bx, by, qw, 15, "Recolour", this::matchWorn, false));
            } else {
               this.buttons.add(new DrawScreen.Btn(bx, by, qw, 15, this.wornFaces.get(i).label(), () -> this.showWornFace(idx), this.wornFace == i));
            }
         }

         areaH -= rows * 18 + 2;
      }

      this.cell = Math.max(1, Math.min(areaW / this.w, areaH / this.h));
      this.cx = 12 + (areaW - this.cell * this.w) / 2;
      this.cy = top + (areaH - this.cell * this.h) / 2;
      int pw = 194;
      int bw = (pw - 9) / 4;
      int y = top;
      if (this.crystal) {
         int hw = (pw - 3) / 2;
         this.buttons.add(new DrawScreen.Btn(this.panelX, y, hw, 16, "Cube (inside)", () -> this.switchPart(false), !this.onGlass));
         this.buttons.add(new DrawScreen.Btn(this.panelX + hw + 3, y, hw, 16, "Glass (frame)", () -> this.switchPart(true), this.onGlass));
         y += 20;
      }

      if (this.partPx != null) {
         int n = this.partLabels.length;
         int perRow = Math.min(n, 4);
         int qw = (pw - 3 * (perRow - 1)) / perRow;

         for (int i = 0; i < n; i++) {
            int idx = i;
            this.buttons
               .add(
                  new DrawScreen.Btn(
                     this.panelX + i % perRow * (qw + 3), y + i / perRow * 20, qw, 16, this.partLabels[i], () -> this.showAnchorPart(idx), this.part == i
                  )
               );
         }

         y += 20 * ((n + perRow - 1) / perRow);
      }

      if (this.worn != null) {
         int hw = (pw - 3) / 2;
         this.buttons.add(new DrawScreen.Btn(this.panelX, y, hw, 16, "Icon (item)", () -> this.showWorn(false), !this.onWorn));
         this.buttons.add(new DrawScreen.Btn(this.panelX + hw + 3, y, hw, 16, "Worn (on body)", () -> this.showWorn(true), this.onWorn));
         y += 20;
      }

      for (int i = 0; i < DrawScreen.Tool.values().length; i++) {
         DrawScreen.Tool t = DrawScreen.Tool.values()[i];
         this.buttons.add(new DrawScreen.Btn(this.panelX + i * (bw + 3), y, bw, 16, t.label, () -> this.tool = t, this.tool == t));
      }

      y += 20;
      this.buttons.add(new DrawScreen.Btn(this.panelX, y, bw, 16, "Mirror", () -> this.mirror = !this.mirror, this.mirror));
      this.buttons.add(new DrawScreen.Btn(this.panelX + bw + 3, y, bw, 16, "Grid", () -> this.grid = !this.grid, this.grid));
      this.buttons.add(new DrawScreen.Btn(this.panelX + 2 * (bw + 3), y, bw, 16, "Undo", this::undo, false));
      this.buttons.add(new DrawScreen.Btn(this.panelX + 3 * (bw + 3), y, bw, 16, "Clear", () -> {
         this.pushUndo();
         Arrays.fill(this.px, 0);
      }, false));
      y += 20;
      this.buttons.add(new DrawScreen.Btn(this.panelX, y, 4 * bw + 9, 16, "📷 Fill with a photo (or drop one here)", () -> com.astra.PhotoFill.choose("Choose a photo", this::usePhoto), false));
      y += 20;
      if (this.category == Category.CROSSHAIR && this.item == null) {
         int hw2 = (4 * bw + 9 - 3) / 2;
         this.buttons.add(new DrawScreen.Btn(this.panelX, y, hw2, 16, "Transparent", () -> this.xhairTransparent = true, this.xhairTransparent));
         this.buttons.add(new DrawScreen.Btn(this.panelX + hw2 + 3, y, hw2, 16, "White", () -> this.xhairTransparent = false, !this.xhairTransparent));
         y += 20;
      }

      if (this.animatable) {
         int nav = 16;
         int lw = pw - 2 * nav - 40 - 46 - 12;
         this.buttons.add(new DrawScreen.Btn(this.panelX, y, nav, 16, "‹", () -> this.showFrame(this.frame - 1), false));
         this.buttons
            .add(
               new DrawScreen.Btn(
                  this.panelX + nav + 3,
                  y,
                  lw,
                  16,
                  "Frame " + (this.frame + 1) + "/" + this.frames.size(),
                  () -> this.showFrame(this.frame + 1),
                  this.frames.size() > 1
               )
            );
         this.buttons.add(new DrawScreen.Btn(this.panelX + nav + lw + 6, y, nav, 16, "›", () -> this.showFrame(this.frame + 1), false));
         this.buttons.add(new DrawScreen.Btn(this.panelX + 2 * nav + lw + 9, y, 40, 16, "+ Add", this::addFrame, false));
         this.buttons.add(new DrawScreen.Btn(this.panelX + 2 * nav + lw + 52, y, 46, 16, "Remove", this::removeFrame, false));
         y += 20;
         if (this.frames.size() > 1) {
            String[] speeds = new String[]{"Slow", "Normal", "Fast"};
            int[] times = new int[]{8, 4, 2};
            int sw3 = (pw - 6) / 3;

            for (int i = 0; i < 3; i++) {
               int t = times[i];
               this.buttons.add(new DrawScreen.Btn(this.panelX + i * (sw3 + 3), y, sw3, 16, speeds[i], () -> this.frameTime = t, this.frameTime == t));
            }

            y += 20;
         }
      }

      y += 2;
      this.svX = this.panelX;
      this.svW = pw;
      this.svY = y + 14;
      this.svH = Math.max(16, Math.min(44, Math.min(this.height - 150, bottom - 86) - this.svY));
      this.hueY = this.svY + this.svH + 4;
      this.palY = this.hueY + 10;
      this.prevY = this.palY + 30 + 4;
      if (this.item == null || this.blockPage != null) {
         this.nameField = new EditBox(this.font, this.panelX + 1, bottom - 40, pw - 2, 14, Component.literal("Name"));
         this.nameField.setMaxLength(24);
         this.nameField.setValue(this.name);
         this.nameField.setResponder(s -> this.name = s);
         this.nameField.setHint(Component.literal("Name your drawing...").withStyle(ChatFormatting.DARK_GRAY));
         if (com.astra.gui.lab.Lab.on()) {
            this.nameField.setBordered(false);
            this.nameField.setX(this.panelX + 5);
            this.nameField.setY(bottom - 37);
            this.nameField.setWidth(pw - 10);
            LabFields.mark(this.nameField);
         }

         this.addWidget(this.nameField);
      }

      int sw = this.editing != null ? (pw - 6) / 3 : (pw - 3) / 2;
      this.buttons.add(new DrawScreen.Btn(this.panelX, bottom - 20, sw, 18, "✔ Save", this::save, true));
      this.buttons.add(new DrawScreen.Btn(this.panelX + sw + 3, bottom - 20, sw, 18, "Cancel", this::onClose, false));
      if (this.editing != null) {
         this.buttons
            .add(
               new DrawScreen.Btn(
                  this.panelX + 2 * (sw + 3), bottom - 20, sw, 18, this.item != null && this.blockPage == null ? "Reset" : "Delete", this::delete, false
               )
            );
      }
   }

   @Override
   protected void onFiles(List<java.nio.file.Path> paths) {
      paths.stream().filter(com.astra.ImageColours::isImage).findFirst().ifPresent(this::usePhoto);
   }

   /** The picture keeps its shape and shading and takes the photo's pixels (an empty canvas becomes the photo). */
   private void usePhoto(java.nio.file.Path file) {
      try {
         com.astra.ImageColours.Pixels photo = com.astra.ImageColours.read(file);
         this.pushUndo();
         int[] filled = com.astra.PhotoFill.fill(this.px, this.w, this.h, photo);
         System.arraycopy(filled, 0, this.px, 0, this.px.length);
         this.status = Component.literal("✔ Photo filled in — save to keep it").withStyle(ChatFormatting.GREEN);
      } catch (Exception e) {
         this.status = Component.literal("Couldn't use that photo: " + e.getMessage()).withStyle(ChatFormatting.RED);
      }
   }

   private void pushUndo() {
      if (this.onWorn) {
         this.wornTouched = true;
      }

      if (this.partTouched != null) {
         this.partTouched[this.part] = true;
      }

      this.undo.push((int[])this.px.clone());

      while (this.undo.size() > 60) {
         this.undo.removeLast();
      }
   }

   private void undo() {
      if (!this.undo.isEmpty()) {
         System.arraycopy(this.undo.pop(), 0, this.px, 0, this.px.length);
      }
   }

   private void set(int x, int y, int c) {
      if (x >= 0 && y >= 0 && x < this.w && y < this.h) {
         this.px[y * this.w + x] = c;
         if (this.mirror) {
            this.px[y * this.w + (this.w - 1 - x)] = c;
         }
      }
   }

   private void fill(int x, int y, int c) {
      int target = this.px[y * this.w + x];
      if (target != c) {
         Deque<int[]> stack = new ArrayDeque<>();
         stack.push(new int[]{x, y});

         while (!stack.isEmpty()) {
            int[] p = stack.pop();
            int qx = p[0];
            int qy = p[1];
            if (qx >= 0 && qy >= 0 && qx < this.w && qy < this.h && this.px[qy * this.w + qx] == target) {
               this.px[qy * this.w + qx] = c;
               stack.push(new int[]{qx + 1, qy});
               stack.push(new int[]{qx - 1, qy});
               stack.push(new int[]{qx, qy + 1});
               stack.push(new int[]{qx, qy - 1});
            }
         }
      }
   }

   private int[] cellAt(double mx, double my) {
      int x = (int)Math.floor((mx - this.cx) / this.cell);
      int y = (int)Math.floor((my - this.cy) / this.cell);
      return x >= 0 && y >= 0 && x < this.w && y < this.h ? new int[]{x, y} : null;
   }

   private void paint(double mx, double my, boolean erase) {
      int[] c = this.cellAt(mx, my);
      if (c != null) {
         if (erase || this.tool == DrawScreen.Tool.ERASER) {
            this.set(c[0], c[1], 0);
         } else if (this.tool == DrawScreen.Tool.PENCIL) {
            this.set(c[0], c[1], this.color);
         }
      }
   }

   private void setColor(int argb) {
      this.color = argb | 0xFF000000;
      float r = (this.color >> 16 & 0xFF) / 255.0F;
      float g = (this.color >> 8 & 0xFF) / 255.0F;
      float b = (this.color & 0xFF) / 255.0F;
      float max = Math.max(r, Math.max(g, b));
      float min = Math.min(r, Math.min(g, b));
      float d = max - min;
      if (d > 0.0F) {
         float hh;
         if (max == r) {
            hh = (g - b) / d % 6.0F / 6.0F;
         } else if (max == g) {
            hh = ((b - r) / d + 2.0F) / 6.0F;
         } else {
            hh = ((r - g) / d + 4.0F) / 6.0F;
         }

         this.hue = hh < 0.0F ? hh + 1.0F : hh;
      }

      this.sat = max == 0.0F ? 0.0F : d / max;
      this.val = max;
   }

   private void save() {
      String n = this.item != null && this.blockPage == null ? this.item.id() : Drawings.cleanName(this.name);
      if (n.isEmpty()) {
         this.status = Component.literal("Give your drawing a name first").withStyle(ChatFormatting.RED);
      } else {
         this.commitWornFace();
         int ow = this.crystal ? this.ew : this.iw;
         int oh = this.crystal ? this.eh : this.ih;
         int[] out = this.iconPx;
         boolean animated = this.animatable && this.frames.size() > 1;
         if (animated) {
            oh = this.ih * this.frames.size();
            out = new int[ow * oh];

            for (int f = 0; f < this.frames.size(); f++) {
               System.arraycopy(this.frames.get(f), 0, out, f * ow * this.ih, ow * this.ih);
            }
         }

         if (this.category == Category.CROSSHAIR && this.item == null) {
            // Transparent and White both start from a plain white shape: Transparent lets the game blend it with
            // the ground (like the vanilla crosshair), White draws it as it is.
            out = out.clone();
            for (int i = 0; i < out.length; i++) {
               out[i] = out[i] >>> 24 << 24 | 0xFFFFFF;
            }

            com.astra.AstraConfig.setToggle(com.astra.Toggle.INVERT_CROSSHAIR, this.xhairTransparent);
            this.parent.syncCrosshairInvert(this.xhairTransparent);
         }

         int savedFrameTime = animated ? this.frameTime : 0;
         if (this.crystal) {
            out = (int[])this.entity.clone();
            this.wrap(out, 0, 0, this.glassPx);
            this.wrap(out, 32 * this.scale, 0, this.cubePx);
         }

         try (
            NativeImage img = WornArmour.toImage(out, ow, oh);
            NativeImage wornImg = this.worn != null && this.wornTouched ? WornArmour.toImage(this.wornPx, this.ww, this.wh) : null;
         ) {
            if (this.blockPage != null) {
               String id = this.item.id();
               BlockDrawings.save(id, n, img, savedFrameTime);
               if (this.partPx != null) {
                  for (int i = 1; i < this.partKeys.length; i++) {
                     if (this.partTouched[i]) {
                        try (NativeImage p = WornArmour.toImage(this.partPx[i], this.partW[i], this.partH[i])) {
                           BlockDrawings.saveFace(id, n, this.partKeys[i], p);
                        }
                     }
                  }
               }

               if (this.editing != null && !this.editing.equals(n)) {
                  boolean wasPicked = this.editing.equals(BlockDrawings.picked(id));
                  BlockDrawings.delete(id, this.editing);
                  if (wasPicked) {
                     BlockDrawings.pick(id, n);
                  }
               }
            } else if (this.item != null) {
               ItemTextures.save(n, img, wornImg);
               ItemTextures.saveFrameTime(n, savedFrameTime);
               if (this.partPx != null) {
                  for (int i = 1; i < this.partKeys.length; i++) {
                     if (this.partTouched[i]) {
                        try (NativeImage p = WornArmour.toImage(this.partPx[i], this.partW[i], this.partH[i])) {
                           ItemTextures.saveFace(n, this.partKeys[i], p);
                        }
                     }
                  }
               }
            } else {
               Drawings.save(this.category, n, img);
               Drawings.saveFrameTime(this.category, n, savedFrameTime);
               if (this.worn != null) {
                  Drawings.saveWorn(this.category, n, wornImg);
               }

               if (this.partPx != null) {
                  for (int i = 1; i < this.partKeys.length; i++) {
                     if (this.partTouched[i]) {
                        try (NativeImage p = WornArmour.toImage(this.partPx[i], this.partW[i], this.partH[i])) {
                           Drawings.savePart(this.category, n, this.partKeys[i], p);
                        }
                     }
                  }
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.error("Couldn't save drawing", e);
            this.status = Component.literal("Couldn't save: " + e.getMessage()).withStyle(ChatFormatting.RED);
            return;
         }

         if (this.blockPage != null) {
            this.blockPage.onSaved(n);
            this.minecraft.setScreen(this.blockPage);
         } else {
            if (this.item != null) {
               this.parent.onItemDrawn(this.item, true);
            } else {
               this.parent.onDrawingSaved(this.category, n);
            }

            this.minecraft.setScreen(this.parent);
         }
      }
   }

   private void delete() {
      try {
         if (this.blockPage != null) {
            BlockDrawings.delete(this.item.id(), this.editing);
         } else if (this.item != null) {
            ItemTextures.delete(this.item.id());
         } else {
            Drawings.delete(this.category, this.editing);
         }
      } catch (Exception e) {
         this.status = Component.literal("Couldn't delete: " + e.getMessage()).withStyle(ChatFormatting.RED);
         return;
      }

      if (this.blockPage != null) {
         this.blockPage.onDeleted(this.editing);
         this.minecraft.setScreen(this.blockPage);
      } else {
         if (this.item != null) {
            this.parent.onItemDrawn(this.item, false);
         } else {
            this.parent.onDrawingDeleted(this.category, this.editing);
         }

         this.minecraft.setScreen(this.parent);
      }
   }

   @Override
   public void removed() {
      if (this.canvasTex != null) {
         this.minecraft.getTextureManager().release(CANVAS_ID);
         this.canvasTex = null;
      }

      super.removed();
   }

   private boolean big() {
      return this.w * this.h > 2304;
   }

   private void drawBigCanvas(GuiGraphics ctx) {
      if (this.canvasTex == null || this.texW != this.w || this.texH != this.h) {
         if (this.canvasTex != null) {
            this.minecraft.getTextureManager().release(CANVAS_ID);
         }

         this.canvasTex = Gui.dynamicTexture("Astra canvas", this.w, this.h);
         this.minecraft.getTextureManager().register(CANVAS_ID, this.canvasTex);
         this.texW = this.w;
         this.texH = this.h;
      }

      NativeImage img = this.canvasTex.getPixels();

      for (int y = 0; y < this.h; y++) {
         for (int x = 0; x < this.w; x++) {
            Gui.setPx(img, x, y, this.px[y * this.w + x]);
         }
      }

      this.canvasTex.upload();
      ctx.fill(this.cx, this.cy, this.cx + this.w * this.cell, this.cy + this.h * this.cell, -14278352);
      Gui.texture(ctx, CANVAS_ID, this.cx, this.cy, this.w * this.cell, this.h * this.cell, this.w, this.h, -1);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.blockPage != null ? this.blockPage : this.parent);
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (click.button() == 0) {
         for (DrawScreen.Btn b : this.buttons) {
            if (b.contains(mx, my)) {
               b.action().run();
               if (this.minecraft.screen == this) {
                  this.rebuildWidgets();
               }

               return true;
            }
         }

         if (mx >= this.svX && mx < this.svX + this.svW && my >= this.svY && my < this.svY + this.svH) {
            this.drag = 3;
            this.pickColor(mx, my);
            return true;
         }

         if (mx >= this.svX && mx < this.svX + this.svW && my >= this.hueY - 2 && my < this.hueY + 8) {
            this.drag = 4;
            this.pickColor(mx, my);
            return true;
         }

         for (int i = 0; i < PALETTE.length; i++) {
            int sx = this.svX + i % 12 * 16;
            int sy = this.palY + i / 12 * 15;
            if (mx >= sx && mx < sx + 14 && my >= sy && my < sy + 13) {
               this.setColor(PALETTE[i]);
               if (this.tool == DrawScreen.Tool.ERASER || this.tool == DrawScreen.Tool.PICK) {
                  this.tool = DrawScreen.Tool.PENCIL;
               }

               this.rebuildWidgets();
               return true;
            }
         }
      }

      int[] c = this.cellAt(mx, my);
      if (c != null && (click.button() == 0 || click.button() == 1)) {
         if (click.button() == 0 && this.tool == DrawScreen.Tool.PICK) {
            if (this.px[c[1] * this.w + c[0]] >>> 24 != 0) {
               this.setColor(this.px[c[1] * this.w + c[0]]);
            }

            this.tool = DrawScreen.Tool.PENCIL;
            this.rebuildWidgets();
            return true;
         } else {
            this.pushUndo();
            if (click.button() == 0 && this.tool == DrawScreen.Tool.FILL) {
               this.fill(c[0], c[1], this.color);
               return true;
            } else {
               this.drag = click.button() == 1 ? 2 : 1;
               this.paint(mx, my, this.drag == 2);
               return true;
            }
         }
      } else {
         return super.onClick(click, doubled);
      }
   }

   @Override
   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      if (this.drag == 1 || this.drag == 2) {
         this.paint(click.x(), click.y(), this.drag == 2);
         return true;
      }

      if (this.drag != 3 && this.drag != 4) {
         return super.onDrag(click, dx, dy);
      }

      this.pickColor(click.x(), click.y());
      return true;
   }

   @Override
   protected boolean onRelease(AstraBaseScreen.Ptr click) {
      this.drag = 0;
      return super.onRelease(click);
   }

   private void pickColor(double mx, double my) {
      if (this.drag == 3) {
         this.sat = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
         this.val = (float)Math.max(0.0, Math.min(1.0, 1.0 - (my - this.svY) / (this.svH - 1)));
      } else {
         this.hue = (float)Math.max(0.0, Math.min(1.0, (mx - this.svX) / (this.svW - 1)));
      }

      this.color = 0xFF000000 | hsv(this.hue, this.sat, this.val);
      if (this.tool == DrawScreen.Tool.ERASER || this.tool == DrawScreen.Tool.PICK) {
         this.tool = DrawScreen.Tool.PENCIL;
      }
   }

   @Override
   protected boolean onKey(AstraBaseScreen.Key input) {
      if (input.hasCtrl() && input.key() == com.astra.compat.Keys.of(90)) {
         this.undo();
         return true;
      } else {
         return super.onKey(input);
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      super.render(ctx, mouseX, mouseY, delta);
      double time = Util.getMillis() / 1000.0;
      boolean lab = com.astra.gui.lab.Lab.on();
      if (lab) {
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.window(6, 6, this.width - 12, this.height - 12);
         com.astra.gui.lab.Lab.end();
      } else {
         AstraScreen.round(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.panel());
         AstraScreen.outline(ctx, 6, 6, this.width - 12, this.height - 12, com.astra.MenuTheme.edge());
      }

      String what = this.crystal
         ? "End Crystal · " + (this.onGlass ? "Glass" : "Cube")
         : (
            this.item != null
               ? new ItemStack(this.item.item()).getHoverName().getString()
               : (
                  this.category.material() != null
                     ? (this.category.material().equals("diamond") ? "Diamond " : "Netherite ") + this.category.displayName
                     : this.category.displayName
               )
         );
      if (this.worn != null) {
         what = what + (this.onWorn ? " · Worn" : " · Icon");
      }

      if (this.partPx != null) {
         what = what + " · " + this.partLabels[this.part];
      }

      if (this.onWorn && this.wornFace > 0) {
         what = what + " · " + this.wornFaces.get(this.wornFace).label();
      }

      Component title = Component.literal("✎ Draw your own ")
         .withStyle(ChatFormatting.BOLD)
         .setStyle(Style.EMPTY.withBold(true).withColor(AstraScreen.accent(time * 0.15) & 16777215))
         .append(
            Component.literal("— " + what + "  (" + this.w + "x" + this.h + ")")
               .setStyle(Style.EMPTY.withBold(false).withColor(13222364))
         );
      if (!lab) {
         ctx.drawString(this.font, title, 14, 14, -1, true);
      }

      Component right = !this.status.getString().isEmpty()
         ? this.status
         : (
            this.onWorn
               ? Component.literal("the armour unfolded: each block is one side of it").withStyle(ChatFormatting.DARK_GRAY)
               : Component.literal("left: draw • right: erase • Ctrl+Z: undo").withStyle(ChatFormatting.DARK_GRAY)
         );
      if (lab) {
         this.labTitle(ctx, what, right.getString());
      } else if (14 + this.font.width(title) + 16 + this.font.width(right) <= this.width - 14) {
         ctx.drawString(this.font, right, this.width - 14 - this.font.width(right), 14, -1, false);
      }

      if (this.big()) {
         this.drawBigCanvas(ctx);
      } else {
         for (int y = 0; y < this.h; y++) {
            for (int x = 0; x < this.w; x++) {
               int x0 = this.cx + x * this.cell;
               int y0 = this.cy + y * this.cell;
               int bg = (x + y & 1) == 0 ? -14015178 : -14541268;
               ctx.fill(x0, y0, x0 + this.cell, y0 + this.cell, bg);
               int c = this.px[y * this.w + x];
               if (c >>> 24 != 0) {
                  ctx.fill(x0, y0, x0 + this.cell, y0 + this.cell, c);
               }
            }
         }
      }

      if (this.grid && this.cell >= 4) {
         for (int x = 0; x <= this.w; x++) {
            ctx.fill(this.cx + x * this.cell, this.cy, this.cx + x * this.cell + 1, this.cy + this.h * this.cell, com.astra.MenuTheme.card());
         }

         for (int y = 0; y <= this.h; y++) {
            ctx.fill(this.cx, this.cy + y * this.cell, this.cx + this.w * this.cell, this.cy + y * this.cell + 1, com.astra.MenuTheme.card());
         }
      }

      if (this.mirror) {
         ctx.fill(this.cx + this.w * this.cell / 2, this.cy - 3, this.cx + this.w * this.cell / 2 + 1, this.cy + this.h * this.cell + 3, -1593873451);
      }

      int[] hover = this.cellAt(mouseX, mouseY);
      if (hover != null) {
         AstraScreen.outline(ctx, this.cx + hover[0] * this.cell, this.cy + hover[1] * this.cell, this.cell + 1, this.cell + 1, -1);
      }

      AstraScreen.outline(ctx, this.cx - 1, this.cy - 1, this.w * this.cell + 2, this.h * this.cell + 2, AstraScreen.accent(time * 0.1));

      if (lab) {
         this.labButtons(ctx, mouseX, mouseY);
      }

      for (DrawScreen.Btn b : lab ? List.<DrawScreen.Btn>of() : this.buttons) {
         boolean hov = b.contains(mouseX, mouseY);
         boolean save = b.label().startsWith("✔");
         if (save) {
            ctx.fillGradient(b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), AstraScreen.accent(time * 0.15), AstraScreen.accent(time * 0.15 + 0.33));
         } else {
            AstraScreen.round(ctx, b.x(), b.y(), b.w(), b.h(), b.selected() ? -12964779 : (hov ? -14542033 : -15264993));
         }

         AstraScreen.outline(ctx, b.x(), b.y(), b.w(), b.h(), b.selected() && !save ? AstraScreen.accent(time * 0.2) : (hov ? -1 : -13884103));
         ctx.drawCenteredString(this.font, b.label(), b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2, -1);
      }

      if (!lab) {
         ctx.fill(this.svX, this.svY - 13, this.svX + 11, this.svY - 2, this.color);
         AstraScreen.outline(ctx, this.svX, this.svY - 13, 11, 11, -1);
         ctx.drawString(this.font, String.format("#%06X", this.color & 16777215), this.svX + 15, this.svY - 11, com.astra.MenuTheme.subtext(), false);
      }

      for (int i = 0; i < this.svW; i++) {
         ctx.fillGradient(this.svX + i, this.svY, this.svX + i + 1, this.svY + this.svH, 0xFF000000 | hsv(this.hue, (float)i / (this.svW - 1), 1.0F), -16777216);
         ctx.fill(this.svX + i, this.hueY, this.svX + i + 1, this.hueY + 6, 0xFF000000 | hsv((float)i / (this.svW - 1), 1.0F, 1.0F));
      }

      int kx = this.svX + Math.round(this.sat * (this.svW - 1));
      int ky = this.svY + Math.round((1.0F - this.val) * (this.svH - 1));
      AstraScreen.outline(ctx, kx - 2, ky - 2, 5, 5, -1);
      int hx = this.svX + Math.round(this.hue * (this.svW - 1));
      AstraScreen.round(ctx, hx - 2, this.hueY - 2, 5, 10, -1);

      for (int i = 0; i < (lab ? 0 : PALETTE.length); i++) {
         int sx = this.svX + i % 12 * 16;
         int sy = this.palY + i / 12 * 15;
         AstraScreen.round(ctx, sx, sy, 14, 13, PALETTE[i]);
         AstraScreen.outline(ctx, sx, sy, 14, 13, PALETTE[i] == this.color ? -1 : com.astra.MenuTheme.cardHover());
      }

      int space = this.height - 52 - this.prevY;
      if (this.crystal && space >= 20) {
         this.labelText(ctx, "Preview", this.svX, this.prevY, -7502429);
         int x = this.svX + 44;

         for (int k : new int[]{1, 2}) {
            int size = this.w * 2 * k;
            if (size > space - 2 || x + size > this.svX + this.svW) {
               break;
            }

            int off = this.w * k / 2;

            for (int y = 0; y < this.h; y++) {
               for (int xx = 0; xx < this.w; xx++) {
                  int c = this.cubePx[y * this.w + xx];
                  if (c >>> 24 != 0) {
                     ctx.fill(x + off + xx * k, this.prevY + off + y * k, x + off + xx * k + k, this.prevY + off + y * k + k, c);
                  }
               }
            }

            for (int y = 0; y < this.h; y++) {
               for (int xx = 0; xx < this.w; xx++) {
                  int c = this.glassPx[y * this.w + xx];
                  if (c >>> 24 != 0) {
                     ctx.fill(x + xx * 2 * k, this.prevY + y * 2 * k, x + xx * 2 * k + 2 * k, this.prevY + y * 2 * k + 2 * k, c);
                  }
               }
            }

            x += size + 8;
         }
      } else if (space >= 20 && !this.big()) {
         this.labelText(ctx, "Preview", this.svX, this.prevY, -7502429);
         int x = this.svX + 44;
         int[] shown = this.frames.size() > 1 && this.animatable
            ? this.frames.get((int)(Util.getMillis() / (this.frameTime * 50L) % this.frames.size()))
            : this.px;

         boolean xhair = this.category == Category.CROSSHAIR && this.item == null;
         for (int s : new int[]{1, 2, 4}) {
            if (this.h * s > space - 2 || x + this.w * s > this.svX + this.svW) {
               break;
            }

            if (xhair) {
               // Two grounds side by side, so you can see how it looks on dark and on light blocks.
               ctx.fill(x, this.prevY, x + this.w * s / 2, this.prevY + this.h * s, 0xFF3B5B2E);
               ctx.fill(x + this.w * s / 2, this.prevY, x + this.w * s, this.prevY + this.h * s, 0xFFD2D2D2);
            }

            for (int y = 0; y < this.h; y++) {
               for (int xx = 0; xx < this.w; xx++) {
                  int c = shown[y * this.w + xx];
                  if (c >>> 24 != 0) {
                     if (xhair) {
                        // White = as is; Transparent = the ground's colours inverted, like the vanilla crosshair.
                        int ground = xx * 2 < this.w ? 0x3B5B2E : 0xD2D2D2;
                        c = this.xhairTransparent ? 0xFF000000 | ~ground & 0xFFFFFF : 0xFFFFFFFF;
                     }

                     ctx.fill(x + xx * s, this.prevY + y * s, x + xx * s + s, this.prevY + y * s + s, c);
                  }
               }
            }

            x += this.w * s + 8;
         }
      }

      if (this.item != null && this.blockPage == null) {
         if (this.palY + 50 <= this.height - 46) {
            this.labelText(ctx, this.worn != null ? "Changes the item and the worn armour" : "Changes this item everywhere", this.panelX, this.height - 46, -7502429);
         }
      } else {
         if (lab) {
            com.astra.gui.lab.Lab.begin(ctx);
            LabUi.field(this.panelX - 1, this.nameField.getY() - 5, this.nameField.getWidth() + 10, 18, this.nameField.isFocused());
            com.astra.gui.lab.Lab.end();
         } else {
            AstraScreen.round(ctx, this.panelX - 1, this.nameField.getY() - 2, 196, 18, -16053999);
            AstraScreen.outline(
               ctx, this.panelX - 1, this.nameField.getY() - 2, 196, 18, this.nameField.isFocused() ? AstraScreen.accent(time * 0.2) : -13884103
            );
         }

         this.nameField.render(ctx, mouseX, mouseY, delta);
      }
   }

   /** A small label: the pixel font in the old look, the new font in Glass / Graphite. */
   private void labelText(GuiGraphics ctx, String s, int x, int y, int color) {
      if (!com.astra.gui.lab.Lab.on()) {
         ctx.drawString(this.font, s, x, y, color, false);
         return;
      }

      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, s, x, y + 4.0F, com.astra.gui.lab.Lab.d().muted);
      com.astra.gui.lab.Lab.end();
   }

   /** Glass / Graphite: the title row in the new font. */
   private void labTitle(GuiGraphics ctx, String what, String hint) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      com.astra.gui.lab.Lab.begin(ctx);
      String head = "Draw your own";
      float x = 16.0F;
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 10.0F, head, x, 18.0F, d.text);
      x += com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 10.0F, head) + 8.0F;
      String sub = what.replace("\u00b7", "-") + "  (" + this.w + "x" + this.h + ")";
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 8.0F, sub, x, 18.0F, d.muted);
      x += com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 8.0F, sub) + 16.0F;
      String h = PanelBase.labText(hint).replace("\u2022", "-");
      float hw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.5F, h);
      if (x + hw <= this.width - 16) {
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, h, this.width - 16 - hw, 18.0F, this.status.getString().isEmpty() ? d.muted : d.text);
      }

      com.astra.gui.lab.Lab.end();
   }

   /** Glass / Graphite: the buttons, the colour chip and the palette as the new shapes. */
   private void labButtons(GuiGraphics ctx, int mx, int my) {
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      com.astra.gui.lab.Lab.begin(ctx);
      for (DrawScreen.Btn b : this.buttons) {
         String label = b.label();
         boolean save = label.startsWith("\u2714");
         com.astra.gui.lab.Icon icon = save ? com.astra.gui.lab.Icon.CHECK : null;
         String t = PanelBase.labText(label);
         if (t.isEmpty() || t.equals(label.strip()) && t.length() <= 2 && t.charAt(0) > 0x2000) {
            t = "";
            icon = PanelBase.labGlyph(label.strip());
         }

         LabUi.button("draw:" + b.x() + ":" + b.y(), t, icon, b.x(), b.y(), b.w(), b.h(), mx, my, save || b.selected());
      }

      com.astra.gui.lab.Lab.rect(this.svX, this.svY - 14, 12, 12, 6.0F, 0xFF000000 | this.color);
      com.astra.gui.lab.Lab.border(this.svX, this.svY - 14, 12, 12, 6.0F, 1.0F, d.cardLine, d.cardLine);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, String.format("#%06X", this.color & 16777215), this.svX + 17, this.svY - 8.0F, d.muted);
      for (int i = 0; i < PALETTE.length; i++) {
         int sx = this.svX + i % 12 * 16;
         int sy = this.palY + i / 12 * 15;
         com.astra.gui.lab.Lab.rect(sx + 0.5F, sy, 13, 13, 6.5F, PALETTE[i]);
         boolean on = PALETTE[i] == this.color;
         com.astra.gui.lab.Lab.border(sx + 0.5F, sy, 13, 13, 6.5F, on ? 2.0F : 1.0F, on ? d.text : d.cardLine, on ? d.text : d.cardLine);
      }

      com.astra.gui.lab.Lab.end();
      // the lone symbols without an icon stay in the game's font on the new button
      for (DrawScreen.Btn b : this.buttons) {
         String l = b.label().strip();
         if (!l.startsWith("\u2714") && PanelBase.labText(l).equals(l) && l.length() <= 2 && !l.isEmpty() && l.charAt(0) > 0x2000 && PanelBase.labGlyph(l) == null) {
            ctx.drawCenteredString(this.font, l, b.x() + b.w() / 2, b.y() + (b.h() - 8) / 2, -1);
         }
      }
   }

   private static int hsv(float h, float s, float v) {
      float hh = h % 1.0F * 6.0F;
      int i = (int)Math.floor(hh);
      float f = hh - i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - s * f);
      float t = v * (1.0F - s * (1.0F - f));
      float r;
      float g;
      float b;
      switch (i) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }

   private record Btn(int x, int y, int w, int h, String label, Runnable action, boolean selected) {
      boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   private enum Tool {
      PENCIL("Pencil"),
      ERASER("Eraser"),
      FILL("Fill"),
      PICK("Pick");

      final String label;

      Tool(String label) {
         this.label = label;
      }
   }
}
