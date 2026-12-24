package com.astra.studio;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class PackImportScreen extends ScaledScreen {
   private static final int HEADER = 28;
   private static final int ROW = 16;
   private final Screen parent;
   private final List<PackImportScreen.Hot> hots = new ArrayList<>();
   private PackImportScreen.Step step = PackImportScreen.Step.CHOOSE;
   private List<Path> zips = List.of();
   private Path current;
   private String packName = "";
   private List<PackImporter.Found> found = List.of();
   private final Set<StyleCatalog.Category> chosen = new HashSet<>();
   private String message;
   private boolean messageError;
   private long messageUntil;
   private String confirmDelete;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int lx1;
   private int lx2;
   private int rx1;
   private int rx2;
   private int by1;
   private int by2;
   private float leftScroll;
   private float rightScroll;
   private final com.astra.gui.Glide leftGlide = new com.astra.gui.Glide();
   private final com.astra.gui.Glide rightGlide = new com.astra.gui.Glide();

   private int leftContent;
   private int rightContent;
   private int listY1;

   public PackImportScreen(Screen parent) {
      this(parent, null);
   }

   public PackImportScreen(Screen parent, Path zip) {
      super(Component.literal("Astra - Import"));
      this.parent = parent;
      if (zip != null) {
         this.analyze(zip);
      }
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 600);
      this.ph = Math.min(this.vh - 10, 340);
      int[] pos = this.windowPos("import", this.pw, this.ph);
      this.px = pos[0];
      this.py = pos[1];
      this.lx1 = this.px + 12;
      this.lx2 = this.px + Math.round(this.pw * 0.56F) - 6;
      this.rx1 = this.lx2 + 12;
      this.rx2 = this.px + this.pw - 12;
      this.by1 = this.py + 28 + 8;
      this.by2 = this.py + this.ph - 30;
      this.scanZips();
   }

   @Override
   protected void onWindowMoved() {
      int[] pos = this.windowPos("import", this.pw, this.ph);
      int dx = pos[0] - this.px;
      int dy = pos[1] - this.py;
      this.px += dx;
      this.py += dy;
      this.lx1 += dx;
      this.lx2 += dx;
      this.rx1 += dx;
      this.rx2 += dx;
      this.by1 += dy;
      this.by2 += dy;
   }

   private void scanZips() {
      Path dir = PackImporter.zipsDir();
      if (!Files.isDirectory(dir)) {
         this.zips = List.of();
      } else {
         try (Stream<Path> s = Files.list(dir)) {
            this.zips = s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip")).sorted((a, b) -> {
               try {
                  return Files.getLastModifiedTime(b).compareTo(Files.getLastModifiedTime(a));
               } catch (Exception var3) {
                  return 0;
               }
            }).toList();
         } catch (Exception var7) {
            this.zips = List.of();
         }
      }
   }

   private void analyze(Path zip) {
      this.current = zip;
      this.packName = PackImporter.displayName(zip);
      this.step = PackImportScreen.Step.LOADING;
      this.found = List.of();
      this.chosen.clear();
      this.leftScroll = 0.0F;
      this.leftGlide.jump(0);
      Thread t = new Thread(() -> {

         String error = null;

         List<PackImporter.Found> result;
         try {
            result = PackImporter.analyze(zip);
         } catch (Exception var6) {
            result = List.of();
            error = var6.toString();
         }

         List<PackImporter.Found> r = result;
         String err = error;
         Minecraft.getInstance().execute(() -> {
            if (this.current == zip) {
               if (err != null) {
                  this.show(Lang.t("Could not read this file (is it a .zip?)", "Datei konnte nicht gelesen werden (ist es eine .zip?)"), true);
                  this.step = PackImportScreen.Step.CHOOSE;
               } else if (r.isEmpty()) {
                  this.show(Lang.t("No matching textures in this pack.", "In diesem Pack sind keine passenden Texturen."), true);
                  this.step = PackImportScreen.Step.CHOOSE;
               } else {
                  this.found = r;

                  for (PackImporter.Found f : r) {
                     this.chosen.add(f.category());
                  }

                  this.step = PackImportScreen.Step.PICK;
               }
            }
         });
      }, "Astra pack import");
      t.setDaemon(true);
      t.start();
   }

   private void doImport() {
      List<PackImporter.Found> list = this.found.stream().filter(f -> this.chosen.contains(f.category())).toList();
      if (!list.isEmpty()) {
         Path zip = this.current;
         String name = this.packName;
         this.step = PackImportScreen.Step.IMPORTING;
         Thread t = new Thread(
            () -> {
               String error = null;
               int count = 0;

               try {
                  count = PackImporter.importPack(zip, name, list).size();
               } catch (Exception var8) {
                  error = var8.toString();
               }

               String err = error;
               int n = count;
               Minecraft.getInstance()
                  .execute(
                     () -> {
                        this.step = PackImportScreen.Step.CHOOSE;
                        this.current = null;
                        if (err != null) {
                           this.show(Lang.t("Import failed: ", "Import fehlgeschlagen: ") + err, true);
                        } else {
                           this.minecraft.getResourcePackRepository().reload();
                           this.show(
                              Lang.t(
                                 n + " style(s) imported - find them in their categories.",
                                 n + (n == 1 ? " Style" : " Styles") + " importiert - du findest sie in ihren Kategorien."
                              ),
                              false
                           );
                        }
                     }
                  );
            },
            "Astra pack import"
         );
         t.setDaemon(true);
         t.start();
      }
   }

   private void delete(PackImporter.Imported imp) {
      try {
         String id = "file/astra_" + imp.folder().substring("astra_".length());
         if (this.minecraft.getResourcePackRepository().getSelectedIds().contains(id)) {
            List<String> keep = new ArrayList<>(StyleSwitcher.activePackIds(this.minecraft));
            keep.remove(id);
            StyleSwitcher.applyPackIds(this.minecraft, keep);
         }

         PackImporter.delete(imp.folder());
         this.minecraft.getResourcePackRepository().reload();
         this.show(Lang.t("Deleted: ", "Gelöscht: ") + imp.name(), false);
      } catch (Exception var4) {
         this.show(Lang.t("Could not delete: ", "Konnte nicht löschen: ") + var4, true);
      }
   }

   private void show(String text, boolean error) {
      this.message = text;
      this.messageError = error;
      this.messageUntil = Util.getMillis() + 6000L;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      int tx = this.px + 10 + 8;
      Theme.gradientText(ctx, this.font, Lang.t("+ Pack Import", "+ Pack-Import"), tx, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      String sub = Lang.t("Your own texture packs as styles", "Eigene Texturepacks als Styles");
      int subX = tx + this.font.width(Lang.t("+ Pack Import", "+ Pack-Import")) + 8;
      if (subX + this.font.width(sub) * 0.75F < this.px + this.pw - 16) {
         Theme.smallText(ctx, this.font, sub, subX, this.py + 12.5F, -10525067, 0.75F, false);
      }

      switch (this.step) {
         case CHOOSE:
            this.renderChoose(ctx, mx, my);
            break;
         case LOADING:
         case IMPORTING:
            this.renderBusy(ctx);
            break;
         case PICK:
            this.renderPick(ctx, mx, my);
      }

      this.renderImported(ctx, mx, my);
      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      String backLabel = Lang.t("Back", "Zurück");
      int backW = this.font.width(backLabel) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, backLabel, false, mx, my, this::onClose);
      if (this.message != null && Util.getMillis() < this.messageUntil) {
         String m = Theme.ellipsize(this.font, this.message, (int)((this.px + this.pw - 20 - backW - (this.px + 12)) / 0.75F));
         Theme.smallText(ctx, this.font, m, this.px + 12, fy + 5, this.messageError ? -38037 : Theme.ACCENT_SOFT, 0.75F, false);
      }
   }

   private void renderChoose(GuiGraphics ctx, int mx, int my) {
      int zy2 = this.by1 + 74;
      float t = (float)(Util.getMillis() % 2000L) / 2000.0F;
      Theme.round(ctx, this.lx1, this.by1, this.lx2, zy2, Theme.withAlpha(-15855594, 0.75F));
      this.dashedOutline(ctx, this.lx1, this.by1, this.lx2, zy2, t);
      int cx = (this.lx1 + this.lx2) / 2;
      int ay = this.by1 + 12 + Math.round((float)Math.sin(t * Math.PI * 2.0) * 2.0F);
      ctx.fill(cx - 2, ay, cx + 2, ay + 12, Theme.ACCENT_SOFT);

      for (int i = 0; i < 6; i++) {
         ctx.fill(cx - 6 + i, ay + 8 + i, cx + 6 - i, ay + 9 + i, Theme.ACCENT_SOFT);
      }

      ctx.fill(cx - 12, this.by1 + 32, cx + 12, this.by1 + 34, -6511697);
      ctx.fill(cx - 12, this.by1 + 28, cx - 10, this.by1 + 34, -6511697);
      ctx.fill(cx + 10, this.by1 + 28, cx + 12, this.by1 + 34, -6511697);
      String drop = Lang.t("Drag your .zip packs in here", "Zieh deine .zip-Packs hier rein");
      ctx.drawString(this.font, drop, cx - this.font.width(drop) / 2, this.by1 + 42, -920842, false);
      String or = Lang.t("or", "oder");
      String pick = Lang.t("Choose file…", "Datei auswählen…");
      int pickW = this.font.width(pick) + 16;
      float orW = this.font.width(or) * 0.75F;
      int rowX = Math.round(cx - (orW + 6.0F + pickW) / 2.0F);
      Theme.smallText(ctx, this.font, or, rowX, this.by1 + 58.5F, -10525067, 0.75F, false);
      this.button(
         ctx,
         Math.round(rowX + orW + 6.0F),
         this.by1 + 54,
         pickW,
         14,
         pick,
         true,
         mx,
         my,
         () -> FileDialogs.chooseFiles(
            Lang.t("Choose texture pack", "Texturepack wählen"), "Resourcepacks (*.zip)", List.of("zip"), paths -> this.analyze(paths.get(0))
         )
      );
      int ly = zy2 + 10;
      Theme.label(ctx, this.font, Lang.t("YOUR PACKS", "DEINE PACKS"), this.lx1, ly, -920842);
      String open = Lang.t("Open folder", "Ordner öffnen");
      int openW = Math.round(this.font.width(open) * 0.75F) + 12;
      this.smallButton(ctx, this.lx2 - openW, ly - 2, openW, 12, open, mx, my, () -> FileDialogs.openFolder(PackImporter.zipsDir()));
      this.listY1 = ly + 14;
      int listH = this.by2 - this.listY1;
      this.leftContent = this.zips.size() * 18;
      this.leftScroll = clamp(this.leftScroll, this.leftContent - listH);
      if (this.zips.isEmpty()) {
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("No .zip packs in your resourcepacks folder.", "Keine .zip-Packs im resourcepacks-Ordner."),
            this.lx1 + 2,
            this.listY1 + 4,
            -10525067,
            0.75F,
            false
         );
      } else {
         ctx.enableScissor(this.lx1, this.listY1, this.lx2, this.by2);
         // Smooth scrolling: the rows glide (the click areas are made from the same drawn place).
         int leftDrawn = this.leftGlide.follow(Math.round(this.leftScroll));

         for (int i = 0; i < this.zips.size(); i++) {
            int y = this.listY1 + i * 18 - leftDrawn;
            if (y + 16 >= this.listY1 && y <= this.by2) {
               Path zip = this.zips.get(i);
               boolean hover = inside(mx, my, this.lx1, Math.max(y, this.listY1), this.lx2, Math.min(y + 16, this.by2));
               Theme.round(ctx, this.lx1, y, this.lx2 - 5, y + 16, hover ? Theme.CARD_HOVER : Theme.CARD);
               String name = Theme.ellipsize(this.font, PackImporter.displayName(zip), this.lx2 - this.lx1 - 60);
               ctx.drawString(this.font, name, this.lx1 + 6, y + 4, hover ? -920842 : -6511697, false);
               String size = sizeText(zip);
               Theme.smallText(ctx, this.font, size, this.lx2 - 9 - this.font.width(size) * 0.75F, y + 5, -10525067, 0.75F, false);
               if (y >= this.listY1 - 16 && y <= this.by2) {
                  this.hots
                     .add(new PackImportScreen.Hot(this.lx1, Math.max(y, this.listY1), this.lx2 - 5, Math.min(y + 16, this.by2), () -> this.analyze(zip)));
               }
            }
         }

         ctx.disableScissor();
         this.scrollbar(ctx, this.lx2 - 3, this.listY1, this.by2, leftDrawn, this.leftContent, mx, my);
      }
   }

   private void renderBusy(GuiGraphics ctx) {
      int cx = (this.lx1 + this.lx2) / 2;
      int cy = (this.by1 + this.by2) / 2;
      long now = Util.getMillis();

      for (int i = 0; i < 3; i++) {
         float ph = ((float)now / 300.0F + i * 0.35F) % 1.0F;
         int lift = Math.round((float)Math.sin(ph * Math.PI) * 4.0F);
         Theme.round(ctx, cx - 14 + i * 10, cy - 14 - lift, cx - 8 + i * 10, cy - 8 - lift, Theme.accent(i / 2.0F));
      }

      String text = this.step == PackImportScreen.Step.IMPORTING
         ? Lang.t("Importing…", "Wird importiert…")
         : Lang.t("Looking at the pack…", "Pack wird angesehen…");
      ctx.drawString(this.font, text, cx - this.font.width(text) / 2, cy + 2, -920842, false);
      String name = Theme.ellipsize(this.font, this.packName, this.lx2 - this.lx1 - 10);
      Theme.smallText(ctx, this.font, name, cx - this.font.width(name) * 0.75F / 2.0F, cy + 14, -10525067, 0.75F, false);
   }

   private void renderPick(GuiGraphics ctx, int mx, int my) {
      Theme.label(
         ctx,
         this.font,
         Theme.ellipsize(this.font, this.packName.toUpperCase(Locale.ROOT), this.lx2 - this.lx1 - 70),
         this.lx1,
         this.by1,
         -920842
      );
      String cancel = Lang.t("Cancel", "Abbrechen");
      int cancelW = Math.round(this.font.width(cancel) * 0.75F) + 12;
      this.smallButton(ctx, this.lx2 - cancelW, this.by1 - 2, cancelW, 12, cancel, mx, my, () -> {
         this.step = PackImportScreen.Step.CHOOSE;
         this.current = null;
      });
      String info = Lang.t(
         "This pack changes " + this.found.size() + (this.found.size() == 1 ? " category" : " categories") + " - tick what you want:",
         "Das Pack ändert " + this.found.size() + (this.found.size() == 1 ? " Kategorie" : " Kategorien") + " - kreuz an, was du willst:"
      );
      Theme.smallText(
         ctx, this.font, Theme.ellipsize(this.font, info, (int)((this.lx2 - this.lx1) / 0.75F)), this.lx1, this.by1 + 13, -10525067, 0.75F, false
      );
      int ay = this.by1 + 24;
      String all = Lang.t("All", "Alle");
      String none = Lang.t("None", "Keine");
      int allW = Math.round(this.font.width(all) * 0.75F) + 12;
      int noneW = Math.round(this.font.width(none) * 0.75F) + 12;
      this.smallButton(ctx, this.lx1, ay, allW, 12, all, mx, my, () -> this.found.forEach(f -> this.chosen.add(f.category())));
      this.smallButton(ctx, this.lx1 + allW + 4, ay, noneW, 12, none, mx, my, this.chosen::clear);
      this.listY1 = ay + 16;
      int listY2 = this.by2 - 22;
      int listH = listY2 - this.listY1;
      int half = (this.lx2 - this.lx1 - 4) / 2;
      int rows = (this.found.size() + 1) / 2;
      this.leftContent = rows * 18;
      this.leftScroll = clamp(this.leftScroll, this.leftContent - listH);
      ctx.enableScissor(this.lx1, this.listY1, this.lx2, listY2);
      // Smooth scrolling: the rows glide (the click areas are made from the same drawn place).
      int leftDrawn = this.leftGlide.follow(Math.round(this.leftScroll));

      for (int i = 0; i < this.found.size(); i++) {
         PackImporter.Found f = this.found.get(i);
         int x1 = this.lx1 + i % 2 * (half + 4);
         int x2 = x1 + half - (i % 2 == 1 ? 5 : 0);
         int y = this.listY1 + i / 2 * 18 - leftDrawn;
         if (y + 16 >= this.listY1 && y <= listY2) {
            boolean on = this.chosen.contains(f.category());
            boolean hover = inside(mx, my, x1, Math.max(y, this.listY1), x2, Math.min(y + 16, listY2));
            Theme.round(ctx, x1, y, x2, y + 16, on ? Theme.ITEM_SELECTED : (hover ? Theme.CARD_HOVER : Theme.CARD));
            int bx = x1 + 4;
            int byy = y + 4;
            Theme.round(ctx, bx, byy, bx + 8, byy + 8, on ? Theme.ACCENT_A : Theme.FIELD);
            if (on) {
               Theme.smallText(ctx, this.font, "✔", bx + 1.2F, byy + 1.0F, -1, 0.75F, false);
            }

            float isz = Math.min(16.0F, this.crispSize(12.0F));
            this.crispItem(ctx, StylesScreen.icon(f.category()), x1 + 15 + isz / 2.0F, y + 8.0F, 12.0F);
            int nx = x1 + 18 + Math.round(isz);
            String name = Theme.ellipsize(this.font, Lang.category(f.category()), x2 - nx - 22);
            ctx.drawString(this.font, name, nx, y + 4, !on && !hover ? -6511697 : -920842, false);
            String n = String.valueOf(f.images());
            Theme.smallText(ctx, this.font, n, x2 - 5 - this.font.width(n) * 0.75F, y + 5, -10525067, 0.75F, false);
            StyleCatalog.Category c = f.category();
            this.hots.add(new PackImportScreen.Hot(x1, Math.max(y, this.listY1), x2, Math.min(y + 16, listY2), () -> {
               if (!this.chosen.remove(c)) {
                  this.chosen.add(c);
               }
            }));
         }
      }

      ctx.disableScissor();
      this.scrollbar(ctx, this.lx2 - 3, this.listY1, listY2, leftDrawn, this.leftContent, mx, my);
      int count = this.chosen.size();
      String label = count == 0
         ? Lang.t("Tick at least one", "Mindestens eins ankreuzen")
         : Lang.t("Import " + count + (count == 1 ? " style" : " styles"), count + (count == 1 ? " Style" : " Styles") + " importieren");
      int iy = this.by2 - 16;
      boolean hover = count > 0 && inside(mx, my, this.lx1, iy, this.lx2, iy + 16);
      Theme.round(ctx, this.lx1, iy, this.lx2, iy + 16, count == 0 ? Theme.FIELD : Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F));
      ctx.drawString(this.font, label, (this.lx1 + this.lx2 - this.font.width(label)) / 2, iy + 4, count == 0 ? -10525067 : -1, count > 0);
      if (count > 0) {
         this.hots.add(new PackImportScreen.Hot(this.lx1, iy, this.lx2, iy + 16, this::doImport));
      }
   }

   private void renderImported(GuiGraphics ctx, int mx, int my) {
      ctx.fill(this.rx1 - 7, this.by1, this.rx1 - 6, this.by2, Theme.withAlpha(-1, 0.08F));
      List<PackImporter.Imported> list = PackImporter.list();
      Theme.label(ctx, this.font, Lang.t("IMPORTED", "IMPORTIERT"), this.rx1, this.by1, -920842);
      Theme.smallText(
         ctx,
         this.font,
         String.valueOf(list.size()),
         this.rx1 + this.font.width(Lang.t("IMPORTED", "IMPORTIERT")) + 12,
         this.by1 + 2,
         -10525067,
         0.75F,
         false
      );
      int y1 = this.by1 + 14;
      this.rightContent = list.size() * 20;
      this.rightScroll = clamp(this.rightScroll, this.rightContent - (this.by2 - y1));
      if (list.isEmpty()) {
         String[] lines = new String[]{
            Lang.t("Nothing imported yet.", "Noch nichts importiert."),
            Lang.t("Imported styles show up in", "Importierte Styles erscheinen"),
            Lang.t("their category in the menu.", "in ihrer Kategorie im Menü.")
         };

         for (int i = 0; i < lines.length; i++) {
            Theme.smallText(ctx, this.font, lines[i], this.rx1 + 2, y1 + 4 + i * 9, i == 0 ? -6511697 : -10525067, 0.75F, false);
         }
      } else {
         ctx.enableScissor(this.rx1, y1, this.rx2, this.by2);
         // Smooth scrolling: the rows glide (the click areas are made from the same drawn place).
         int rightDrawn = this.rightGlide.follow(Math.round(this.rightScroll));

         for (int i = 0; i < list.size(); i++) {
            PackImporter.Imported imp = list.get(i);
            int y = y1 + i * 20 - rightDrawn;
            if (y + 16 >= y1 && y <= this.by2) {
               boolean hover = inside(mx, my, this.rx1, Math.max(y, y1), this.rx2, Math.min(y + 16 + 2, this.by2));
               Theme.round(ctx, this.rx1, y, this.rx2 - 5, y + 16 + 2, hover ? Theme.CARD_HOVER : Theme.CARD);
               StyleCatalog.Category cat = categoryOf(imp.category());
               String catName = cat == null ? imp.category() : Lang.category(cat);
               boolean asking = imp.folder().equals(this.confirmDelete);
               int delW = asking ? Math.round(this.font.width(Lang.t("Delete?", "Löschen?")) * 0.75F) + 10 : 14;
               int delX = this.rx2 - 5 - 3 - delW;
               float isz = Math.min(18.0F, this.crispSize(14.0F));
               if (cat != null) {
                  this.crispItem(ctx, StylesScreen.icon(cat), this.rx1 + 3 + isz / 2.0F, y + 9.0F, 14.0F);
               }

               int nx = this.rx1 + 6 + Math.round(isz);
               String name = Theme.ellipsize(this.font, imp.name(), delX - nx - 4);
               ctx.drawString(this.font, name, nx, y + 1, -920842, false);
               Theme.smallText(
                  ctx,
                  this.font,
                  Theme.ellipsize(this.font, catName, (int)((delX - nx - 4) / 0.65F)),
                  nx,
                  y + 10.5F,
                  Theme.ACCENT_SOFT,
                  0.65F,
                  false
               );
               boolean overDel = inside(mx, my, delX, y + 2, delX + delW, y + 16);
               int delBg = asking ? (overDel ? -2078648 : -4705742) : (overDel ? -9753034 : Theme.FIELD);
               Theme.round(ctx, delX, y + 2, delX + delW, y + 16, delBg);
               if (asking) {
                  Theme.smallText(ctx, this.font, Lang.t("Delete?", "Löschen?"), delX + 5, y + 6, -1, 0.75F, false);
               } else {
                  ctx.drawString(this.font, "×", delX + 4, y + 5, overDel ? -1 : -6511697, false);
               }

               if (y >= y1 - 16) {
                  this.hots.add(new PackImportScreen.Hot(delX, Math.max(y + 2, y1), delX + delW, Math.min(y + 16, this.by2), () -> {
                     if (asking) {
                        this.confirmDelete = null;
                        this.delete(imp);
                     } else {
                        this.confirmDelete = imp.folder();
                     }
                  }));
               }
            }
         }

         ctx.disableScissor();
         this.scrollbar(ctx, this.rx2 - 3, y1, this.by2, rightDrawn, this.rightContent, mx, my);
      }
   }

   private static StyleCatalog.Category categoryOf(String id) {
      for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
         if (c.id.equals(id)) {
            return c;
         }
      }

      return null;
   }

   private static String sizeText(Path p) {
      try {
         long b = Files.size(p);
         return b >= 1048576L ? String.format(Locale.ROOT, "%.1f MB", (float)b / 1048576.0F) : Math.max(1L, b / 1024L) + " KB";
      } catch (Exception var3) {
         return "";
      }
   }

   private void dashedOutline(GuiGraphics ctx, int x1, int y1, int x2, int y2, float t) {
      int dash = 6;
      int gap = 4;
      int step = dash + gap;
      int shift = Math.round(t * step);

      for (int x = x1 - step + shift; x < x2; x += step) {
         int a = Math.max(x1, x);
         int b = Math.min(x2, x + dash);
         if (b > a) {
            ctx.fill(a, y1, b, y1 + 1, Theme.accent((float)(a - x1) / (x2 - x1)));
            ctx.fill(x2 - (b - x1) + x1 - x1, y2 - 1, x2 - (a - x1) + x1 - x1, y2, Theme.accent(1.0F - (float)(a - x1) / (x2 - x1)));
         }
      }

      for (int y = y1 - step + shift; y < y2; y += step) {
         int a = Math.max(y1, y);
         int b = Math.min(y2, y + dash);
         if (b > a) {
            ctx.fill(x2 - 1, a, x2, b, Theme.ACCENT_B);
            ctx.fill(x1, y2 - (b - y1), x1 + 1, y2 - (a - y1), Theme.ACCENT_A);
         }
      }
   }

   private void scrollbar(GuiGraphics ctx, int x, int y1, int y2, float scroll, int content, int mx, int my) {
      int track = y2 - y1;
      float max = content - track;
      if (!(max <= 0.0F)) {
         int thumb = Math.max(12, Math.round((float)(track * track) / content));
         int ty = y1 + Math.round((track - thumb) * (scroll / max));
         ctx.fill(x, ty, x + 2, ty + thumb, inside(mx, my, x - 200, y1, x + 3, y2) ? -11117456 : -12959920);
      }
   }

   private static float clamp(float v, float max) {
      return Math.max(0.0F, Math.min(Math.max(0.0F, max), v));
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean accent, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h);
      int bg = accent ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      ctx.drawString(
         this.font,
         label,
         x + (w - this.font.width(label)) / 2,
         y + (h - 8) / 2 + (h < 16 ? 0 : 0),
         accent ? -1 : (hover ? -920842 : -6511697),
         accent
      );
      this.hots.add(new PackImportScreen.Hot(x, y, x + w, y + h, action));
   }

   private void smallButton(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h);
      Theme.round(ctx, x, y, x + w, y + h, hover ? Theme.CARD_HOVER : Theme.FIELD);
      float lw = this.font.width(label) * 0.75F;
      Theme.smallText(ctx, this.font, label, x + (w - lw) / 2.0F, y + (h - 6) / 2.0F, hover ? -920842 : -6511697, 0.75F, false);
      this.hots.add(new PackImportScreen.Hot(x, y, x + w, y + h, action));
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (PackImportScreen.Hot h : this.hots) {
            if (inside(click.x(), click.y(), h.x1(), h.y1(), h.x2(), h.y2())) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }

         this.confirmDelete = null;
         if (inside(click.x(), click.y(), this.px, this.py, this.px + this.pw, this.py + 28)) {
            this.startMove(click.x(), click.y());
            return true;
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      float step = (float)vertical * 18.0F * 2.0F;
      if (inside(mouseX, mouseY, this.lx1, this.by1, this.lx2, this.by2)) {
         this.leftScroll -= step;
      } else if (inside(mouseX, mouseY, this.rx1, this.by1, this.rx2, this.by2)) {
         this.rightScroll -= step;
      }

      return true;
   }

   public void onFilesDrop(List<Path> paths) {
      for (Path p : paths) {
         if (p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip")) {
            this.analyze(p);
            return;
         }
      }

      this.show(Lang.t("Only .zip texture packs can be imported.", "Nur .zip-Texturepacks können importiert werden."), true);
   }

   public void onClose() {
      if (this.step == PackImportScreen.Step.PICK) {
         this.step = PackImportScreen.Step.CHOOSE;
         this.current = null;
      } else {
         if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
         }
      }
   }

   void analyzeForTest(Path zip) {
      this.analyze(zip);
   }

   void importForTest() {
      if (this.step == PackImportScreen.Step.PICK) {
         this.doImport();
      }
   }

   boolean busyForTest() {
      return this.step == PackImportScreen.Step.LOADING || this.step == PackImportScreen.Step.IMPORTING;
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private static enum Step {
      CHOOSE,
      LOADING,
      PICK,
      IMPORTING;
   }
}
