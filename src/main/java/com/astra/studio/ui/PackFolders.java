package com.astra.studio.ui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.StyleCatalog;
import com.astra.studio.compat.Compat;
import com.astra.studio.preview.StylePreviews;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.client.gui.screens.packs.PackSelectionModel.Entry;

public final class PackFolders {
   private static final String OURS = "astrax:";
   private static final String FOLDER = "astrafolder:";
   private static final String MAIN = "*";
   private static final String BACK = "<";
   private static final boolean NORISK = FabricLoader.getInstance().isModLoaded("nrcclient");
   private static final Identifier EMPTY = Identifier.fromNamespaceAndPath("astrax", "ui/empty_icon");
   private static Map<String, StyleCatalog.Style> styles;
   private static boolean emptyReady;

   private static StyleCatalog.Style style(String id) {
      if (styles == null) {
         styles = new HashMap<>();

         for (StyleCatalog.Style s : StyleCatalog.ALL) {
            styles.put("astrax:" + s.packName(), s);
         }
      }

      return styles.get(id);
   }

   public static Stream<Entry> show(Stream<Entry> packs, PackFolders.Host host, boolean available) {
      if (NORISK) {
         return packs;
      } else {
         List<Entry> other = new ArrayList<>();
         List<Entry> mine = new ArrayList<>();
         EnumMap<StyleCatalog.Category, List<Entry>> by = new EnumMap<>(StyleCatalog.Category.class);

         for (Entry e : packs.toList()) {
            StyleCatalog.Style s = style(e.getId());
            if (s == null) {
               other.add(e);
               if (!available) {
                  mine.add(e);
               }
            } else {
               Entry shown = new PackFolders.Shown(e);
               mine.add(shown);
               by.computeIfAbsent(s.category(), k -> new ArrayList<>()).add(shown);
            }
         }

         if (!available) {
            return mine.stream();
         } else if (by.isEmpty() && host.astra$folder().isEmpty()) {
            return other.stream();
         } else if (!host.astra$search().isBlank()) {
            List<Entry> out = new ArrayList<>(other);
            out.addAll(mine);
            return out.stream();
         } else {
            String open = host.astra$folder();
            List<Entry> out = new ArrayList<>();
            if (open.isEmpty()) {
               int n = 0;

               for (List<Entry> l : by.values()) {
                  n += l.size();
               }

               out.add(new PackFolders.Folder("*", "Astra", count(n), () -> host.astra$open("*")));
               out.addAll(other);
            } else if (open.equals("*")) {
               out.add(
                  new PackFolders.Folder("<", Lang.t("Back", "Zurück"), Lang.t("to the other packs", "zu den anderen Packs"), () -> host.astra$open(""))
               );
               by.forEach((c, lx) -> out.add(new PackFolders.Folder(c.id, Lang.t(c.label, c.labelDe), count(lx.size()), () -> host.astra$open(c.id))));
            } else {
               out.add(
                  new PackFolders.Folder("<", Lang.t("Back", "Zurück"), Lang.t("to all categories", "zu allen Kategorien"), () -> host.astra$open("*"))
               );
               by.forEach((c, lx) -> {
                  if (c.id.equals(open)) {
                     out.addAll(lx);
                  }
               });
            }

            return out.stream();
         }
      }
   }

   private static String count(int n) {
      return n + (n == 1 ? " Style" : " Styles");
   }

   public static void icon(GuiGraphics ctx, String id, int x, int y) {
      float time = (float)(Util.getMillis() % 600000L) / 1000.0F;
      if (!id.startsWith("astrafolder:")) {
         StyleCatalog.Style s = NORISK ? null : style(id);
         if (s != null) {
            ctx.fill(x, y, x + 32, y + 32, -15000282);
            StylePreviews.draw(ctx, s.category(), s.packName(), x + 1, y + 1, 30, 30, time, 0.0F);
         }
      } else {
         String what = id.substring("astrafolder:".length());
         ctx.fill(x, y, x + 32, y + 32, -15000282);
         if (what.equals("<")) {
            for (int i = 0; i < 8; i++) {
               ctx.fill(x + 7 + i, y + 15 - i, x + 9 + i, y + 17 + i, -1512718);
            }

            ctx.fill(x + 14, y + 14, x + 25, y + 18, -1512718);
         } else if (what.equals("*")) {
            ctx.fill(x + 2, y + 3, x + 14, y + 7, -2053830);
            ctx.fill(x + 2, y + 6, x + 30, y + 29, -868018);
            ctx.fill(x + 4, y + 9, x + 28, y + 27, -15000282);
            small(ctx, StyleCatalog.Category.TOTEM, "totem_max_private_rainbow", x + 5, y + 9, time);
            small(ctx, StyleCatalog.Category.GAPPLE, "gapple_xmas_gingerbread", x + 17, y + 9, time);
            small(ctx, StyleCatalog.Category.MACE, "mace_astra_katana", x + 5, y + 18, time);
            small(ctx, StyleCatalog.Category.PEARL, "pearl_xmas_tree", x + 17, y + 18, time);
         } else {
            for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
               if (c.id.equals(what)) {
                  ctx.fill(x + 1, y + 2, x + 13, y + 5, -2053830);
                  ctx.fill(x + 1, y + 4, x + 31, y + 31, -868018);
                  ctx.fill(x + 3, y + 6, x + 29, y + 29, -15000282);
                  List<StyleCatalog.Style> all = StyleCatalog.of(c);
                  StylePreviews.draw(ctx, c, all.isEmpty() ? null : all.get(0).packName(), x + 4, y + 7, 24, 21, time, 0.0F);
               }
            }
         }
      }
   }

   private static void small(GuiGraphics ctx, StyleCatalog.Category c, String pack, int x, int y, float time) {
      StylePreviews.draw(ctx, c, pack, x, y, 10, 9, time, 0.0F);
   }

   private static Identifier empty() {
      if (!emptyReady) {
         emptyReady = true;
         Minecraft.getInstance().getTextureManager().register(EMPTY, Compat.previewTexture("ui empty icon", new NativeImage(4, 4, true)));
      }

      return EMPTY;
   }

   private PackFolders() {
   }

   private record Folder(String what, String title, String info, Runnable open) implements Entry {
      public Identifier getIconTexture() {
         return PackFolders.empty();
      }

      public PackCompatibility getCompatibility() {
         return PackCompatibility.COMPATIBLE;
      }

      public String getId() {
         return "astrafolder:" + this.what;
      }

      public Component getTitle() {
         return Component.literal(this.title);
      }

      public Component getDescription() {
         return Component.literal(this.info);
      }

      public PackSource getPackSource() {
         return PackSource.DEFAULT;
      }

      public boolean isFixedPosition() {
         return false;
      }

      public boolean isRequired() {
         return false;
      }

      public void select() {
         this.open.run();
      }

      public void unselect() {
      }

      public void moveUp() {
      }

      public void moveDown() {
      }

      public boolean isSelected() {
         return false;
      }

      public boolean canMoveUp() {
         return false;
      }

      public boolean canMoveDown() {
         return false;
      }
   }

   public interface Host {
      TransferableSelectionList astra$available();

      String astra$search();

      String astra$folder();

      void astra$open(String var1);
   }

   private record Shown(Entry of) implements Entry {
      public Identifier getIconTexture() {
         return PackFolders.empty();
      }

      public PackCompatibility getCompatibility() {
         return this.of.getCompatibility();
      }

      public String getId() {
         return this.of.getId();
      }

      public Component getTitle() {
         return this.of.getTitle();
      }

      public Component getDescription() {
         return this.of.getDescription();
      }

      public PackSource getPackSource() {
         return this.of.getPackSource();
      }

      public Component getExtendedDescription() {
         return this.of.getExtendedDescription();
      }

      public boolean isFixedPosition() {
         return this.of.isFixedPosition();
      }

      public boolean isRequired() {
         return this.of.isRequired();
      }

      public void select() {
         this.of.select();
      }

      public void unselect() {
         this.of.unselect();
      }

      public void moveUp() {
         this.of.moveUp();
      }

      public void moveDown() {
         this.of.moveDown();
      }

      public boolean isSelected() {
         return this.of.isSelected();
      }

      public boolean canSelect() {
         return this.of.canSelect();
      }

      public boolean canUnselect() {
         return this.of.canUnselect();
      }

      public boolean canMoveUp() {
         return this.of.canMoveUp();
      }

      public boolean canMoveDown() {
         return this.of.canMoveDown();
      }
   }
}
