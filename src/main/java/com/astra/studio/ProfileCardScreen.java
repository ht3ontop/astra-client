package com.astra.studio;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.preview.PreviewTextures;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.ui.FileDialogs;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;
import org.slf4j.LoggerFactory;

public class ProfileCardScreen extends ScaledScreen {
   private static final int HEAD = 46;
   private static final int FOOT = 24;
   private static final int PAD = 14;
   private static final int BAR = 24;
   private final Screen parent;
   private final String title;
   private final String code;
   private final String color;
   private final List<ProfileCardScreen.Part> parts = new ArrayList<>();
   private final List<ProfileCardScreen.Hot> hots = new ArrayList<>();
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int saving;
   private long savingSince;
   private Path saved;
   private String toast;
   private long toastUntil;

   public ProfileCardScreen(Screen parent, int slot) {
      super(Component.literal(Lang.t("Profile card", "Profil-Karte")));
      this.parent = parent;
      ModConfig c = ModConfig.get();
      String name = c.profileName(slot);
      this.title = name.isEmpty() ? Lang.t("Profile ", "Profil ") + slot : name;
      List<String> ids = c.profile(slot);
      this.color = GlintColor.colorIn(ids);

      for (StyleCatalog.Category cat : StyleCatalog.Category.values()) {
         for (StyleCatalog.Style s : StyleCatalog.of(cat)) {
            for (String id : ids) {
               if (id != null && StyleSwitcher.isOurs(id) && StyleSwitcher.packNameOf(id).equals(s.packName())) {
                  this.parts.add(new ProfileCardScreen.Part(cat, s.packName(), Lang.style(s)));
               }
            }
         }
      }

      SetupCode.Exported e = SetupCode.encode(ids);
      this.code = e.styles() == 0 ? "" : e.code();
   }

   @Override
   protected void initScaled() {
      this.ph = this.vh - 16 - 24;
      this.pw = Math.min(this.vw - 16, this.ph * 16 / 9);
      this.ph = Math.min(this.ph, this.pw * 9 / 16);
      this.px = (this.vw - this.pw) / 2;
      this.py = (this.vh - 24 - this.ph) / 2;
   }

   @Override
   protected boolean decoAllowed() {
      return false;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      long now = Util.getMillis();
      this.card(ctx, 1.2F);
      if (this.saving >= 2) {
         this.saving = 3;
      } else {
         int y = this.py + this.ph + 6;
         int x = this.px;
         x = this.button(
            ctx, x, y, this.saving == 1 ? Lang.t("One moment …", "Einen Moment …") : Lang.t("Save picture", "Bild speichern"), true, mx, my, () -> {
               this.saving = 1;
               this.savingSince = Util.getMillis();
            }
         );
         if (this.saved != null) {
            x = this.button(ctx, x, y, Lang.t("Open folder", "Ordner öffnen"), false, mx, my, () -> FileDialogs.openFolder(this.saved.getParent()));
         }

         String back = Lang.t("Back", "Zurück");
         this.button(ctx, this.px + this.pw - this.font.width(back) - 16, y, back, false, mx, my, this::onClose);
         if (this.toast != null && now < this.toastUntil) {
            ctx.drawString(
               this.font,
               Theme.ellipsize(this.font, this.toast, this.px + this.pw - this.font.width(back) - 24 - x),
               x + 4,
               y + 5,
               Theme.ACCENT_SOFT,
               false
            );
         }
      }
   }

   private void card(GuiGraphics ctx, float time) {
      int x2 = this.px + this.pw;
      int y2 = this.py + this.ph;
      ctx.fillGradient(this.px, this.py, x2, y2, -15003600, -16120046);
      Theme.hGradient(ctx, this.px, this.py, x2, this.py + 46 - 6, Theme.withAlpha(Theme.ACCENT_A, 0.34F), Theme.withAlpha(Theme.ACCENT_B, 0.12F));
      Theme.hGradient(ctx, this.px, this.py + 46 - 6, x2, this.py + 46 - 5, Theme.ACCENT_A, Theme.ACCENT_B);
      String brand = "ASTRA STYLES";
      float bs = 1.2F;
      int brandW = Math.round(this.font.width(brand) * bs);
      Theme.smallText(ctx, this.font, brand, x2 - 14 - brandW, this.py + 10, -1, bs, false);
      String count = this.parts.size() + (this.parts.size() == 1 ? " Style" : " Styles");
      int right = x2 - 14;
      Theme.smallText(ctx, this.font, count, right - this.font.width(count) * 0.8F, this.py + 25, Theme.ACCENT_SOFT, 0.8F, false);
      if (this.color != null) {
         String first = this.color.contains("-") ? this.color.substring(0, this.color.indexOf(45)) : this.color;
         Integer rgb = Theme.parseHex(first);
         int dx = right - Math.round(this.font.width(count) * 0.8F) - 14;
         if (rgb != null) {
            Theme.round(ctx, dx, this.py + 24, dx + 9, this.py + 33, 0xFF000000 | rgb);
         }
      }

      float ts = 2.0F;
      String t = Theme.ellipsize(this.font, this.title, Math.round((this.pw - 42 - brandW) / ts));
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(this.px + 14, this.py + 12);
      m.scale(ts, ts);
      ctx.drawString(this.font, t, 0, 0, -1, false);
      m.popMatrix();
      int gx = this.px + 14;
      int gy = this.py + 46 + 4;
      int gw = this.pw - 28;
      int gh = this.ph - 46 - 4 - 24;
      int n = Math.max(1, this.parts.size());
      int gap = n > 24 ? 4 : 6;
      int cols = 1;
      float best = 0.0F;

      for (int c = 1; c <= n; c++) {
         int rows = (n + c - 1) / c;
         float w = (gw - gap * (c - 1.0F)) / c;
         float h = (gh - gap * (rows - 1.0F)) / rows;
         float size = Math.min(w, (h - 16.0F) * 1.25F);
         if (size > best) {
            best = size;
            cols = c;
         }
      }

      int rows = (n + cols - 1) / cols;
      float w = (gw - gap * (cols - 1.0F)) / cols;
      float h = Math.min((gh - gap * (rows - 1.0F)) / rows, w * 1.1F);
      float top = gy + (gh - rows * h - (rows - 1) * gap) / 2.0F;

      for (int i = 0; i < this.parts.size(); i++) {
         int row = i / cols;
         int inRow = row == rows - 1 ? this.parts.size() - row * cols : cols;
         float left = gx + (gw - inRow * w - (inRow - 1) * gap) / 2.0F;
         this.tile(ctx, this.parts.get(i), Math.round(left + i % cols * (w + gap)), Math.round(top + row * (h + gap)), Math.round(w), Math.round(h), time);
      }

      if (this.parts.isEmpty()) {
         String none = Lang.t("This profile is empty", "Dieses Profil ist leer");
         ctx.drawString(this.font, none, this.px + (this.pw - this.font.width(none)) / 2, this.py + this.ph / 2, -10525067, false);
      }

      if (!this.code.isEmpty()) {
         String label = Lang.t("Code: ", "Code: ") + this.code;
         float cs = Math.min(0.75F, (this.pw - 28.0F) / Math.max(1, this.font.width(label)));
         if (cs >= 0.4F) {
            Theme.smallText(
               ctx,
               this.font,
               label,
               this.px + (this.pw - this.font.width(label) * cs) / 2.0F,
               y2 - 24 + (24.0F - 8.0F * cs) / 2.0F + 1.0F,
               -4609832,
               cs,
               false
            );
         }
      }
   }

   private void tile(GuiGraphics ctx, ProfileCardScreen.Part p, int x, int y, int w, int h, float time) {
      Theme.round(ctx, x, y, x + w, y + h, -14017723);
      ctx.fillGradient(x + 1, y + 1, x + w - 1, y + h - 15, -15068884, -14345667);
      ctx.enableScissor(x + 1, y + 1, x + w - 1, y + h - 15);

      int in = switch (p.cat()) {
         case NETHERITE_ARMOR, DIAMOND_ARMOR, ARMOR, GLINT, CRYSTAL -> Math.round((h - 16) * 0.09F);
         default -> 0;
      };
      StylePreviews.draw(
         ctx, p.cat(), p.pack(), x + 1 + in, y + 1 + in, w - 2 - 2 * in, h - 16 - 2 * in, p.cat() == StyleCatalog.Category.CRYSTAL ? 1.65F : time, 0.4F
      );
      ctx.disableScissor();
      this.line(ctx, Lang.category(p.cat()), x, y + h - 13, w, 0.55F, -4609832);
      this.line(ctx, p.name(), x, y + h - 7, w, 0.65F, -1);
   }

   private void line(GuiGraphics ctx, String text, int x, int y, int w, float s, int color) {
      String t = Theme.ellipsize(this.font, text, Math.round((w - 4) / s));
      Theme.smallText(ctx, this.font, t, x + (w - this.font.width(t) * s) / 2.0F, y, color, s, false);
   }

   private int button(GuiGraphics ctx, int x, int y, String label, boolean primary, int mx, int my, Runnable action) {
      int w = this.font.width(label) + 16;
      boolean hover = inside(mx, my, x, y, x + w, y + 18);
      Theme.round(
         ctx, x, y, x + w, y + 18, primary ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 1.0F : 0.4F) : (hover ? Theme.CARD_HOVER : Theme.CARD)
      );
      ctx.drawString(this.font, label, x + 8, y + 5, primary ? -1 : -920842, false);
      this.hots.add(new ProfileCardScreen.Hot(x, y, x + w, y + 18, action));
      return x + w + 5;
   }

   public void tick() {
      super.tick();
      long wait = Util.getMillis() - this.savingSince;
      if (this.saving != 1 || wait <= 150L || PreviewTextures.loadingForTest() != 0 && wait <= 8000L) {
         if (this.saving == 3) {
            this.saving = 0;
            this.take();
         }
      } else {
         this.saving = 2;
      }
   }

   private void take() {
      Minecraft mc = Minecraft.getInstance();
      Path dir = mc.gameDirectory.toPath().resolve("screenshots");
      String safe = this.title.replaceAll("[^\\p{L}\\p{N}_-]+", "_");
      Path file = dir.resolve(
         "Astra_" + (safe.isBlank() ? "Profil" : safe) + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss")) + ".png"
      );
      float f = this.realPerVirtual();
      int x = Math.round(this.px * f);
      int y = Math.round(this.py * f);
      int w = Math.round(this.pw * f);
      int h = Math.round(this.ph * f);
      Screenshot.takeScreenshot(
         mc.getMainRenderTarget(),
         full -> Util.ioPool()
            .execute(
               () -> {
                  boolean ok = false;

                  try {
                     NativeImage twrVar0$ = full;

                     try {
                        int cw = Math.min(w, full.getWidth() - x);
                        int ch = Math.min(h, full.getHeight() - y);
                        NativeImage out = new NativeImage(cw, ch, false);

                        try {
                           for (int iy = 0; iy < ch; iy++) {
                              for (int ix = 0; ix < cw; ix++) {
                                 out.setPixel(ix, iy, 0xFF000000 | full.getPixel(x + ix, y + iy));
                              }
                           }

                           Files.createDirectories(dir);
                           out.writeToFile(file);
                           ok = true;
                        } catch (Throwable var18) {
                           try {
                              out.close();
                           } catch (Throwable var17) {
                              var18.addSuppressed(var17);
                           }

                           throw var18;
                        }

                        out.close();
                     } catch (Throwable var19) {
                        if (full != null) {
                           try {
                              twrVar0$.close();
                           } catch (Throwable var16) {
                              var19.addSuppressed(var16);
                           }
                        }

                        throw var19;
                     }

                     if (full != null) {
                        full.close();
                     }
                  } catch (RuntimeException | IOException var20) {
                     LoggerFactory.getLogger("Astra").warn("[Astra] Profil-Karte: {}", var20.toString());
                  }

                  boolean done = ok;
                  mc.execute(
                     () -> {
                        if (done) {
                           this.saved = file;
                        }

                        this.toast = done
                           ? Lang.t("Saved: ", "Gespeichert: ") + file.getFileName()
                           : Lang.t("Could not save the picture", "Bild konnte nicht gespeichert werden");
                        this.toastUntil = Util.getMillis() + 8000L;
                     }
                  );
               }
            )
      );
   }

   void saveForTest() {
      this.saving = 1;
      this.savingSince = Util.getMillis();
   }

   Path savedForTest() {
      return this.saved;
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (ProfileCardScreen.Hot h : List.copyOf(this.hots)) {
            if (inside(click.x(), click.y(), h.x1(), h.y1(), h.x2(), h.y2())) {
               if (ModConfig.get().sounds) {
                  Compat.playClick();
               }

               h.action().run();
               return true;
            }
         }
      }

      return super.mouseClickedScaled(click, doubled);
   }

   public void onClose() {
      Minecraft.getInstance().setScreen(this.parent);
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }

   private record Part(StyleCatalog.Category cat, String pack, String name) {
   }
}
