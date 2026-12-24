package com.astra.studio;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public class CreditsScreen extends ScaledScreen {
   private static final int ROW_H = 24;
   private final Screen parent;
   private final List<CreditsScreen.Credit> credits = load();
   private final List<CreditsScreen.Hot> hots = new ArrayList<>();
   private int px;
   private int py;
   private int pw;
   private int ph;
   private int visibleRows;
   private int scroll;
   private final com.astra.gui.Glide glide = new com.astra.gui.Glide();


   public CreditsScreen(Screen parent) {
      super(Component.literal("Astra - Credits"));
      this.parent = parent;
   }

   private static List<CreditsScreen.Credit> load() {
      List<CreditsScreen.Credit> out = new ArrayList<>();

      try {
         Optional<Path> p = ((ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow()).findPath("assets/astrax/credits.txt");
         if (p.isEmpty()) {
            return out;
         }

         for (String line : Files.readAllLines(p.get(), StandardCharsets.UTF_8)) {
            String l = line.replace("\ufeff", "").trim();
            if (!l.isEmpty() && !l.startsWith("#")) {
               int bar = l.indexOf(124);
               out.add(bar < 0 ? new CreditsScreen.Credit(l, "") : new CreditsScreen.Credit(l.substring(0, bar).trim(), l.substring(bar + 1).trim()));
            }
         }
      } catch (Exception var6) {
      }

      return out;
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 280);
      int maxRows = Math.max(1, (this.vh - 10 - 96) / 24);
      this.visibleRows = Math.max(1, Math.min(this.credits.size(), maxRows));
      this.ph = 62 + this.visibleRows * 24 + 34;
      this.px = (this.vw - this.pw) / 2;
      this.py = (this.vh - this.ph) / 2;
      this.scroll = Math.min(this.scroll, Math.max(0, this.credits.size() - this.visibleRows));
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      Theme.gradientText(ctx, this.font, "Credits", this.px + 16, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B);
      Theme.smallText(
         ctx,
         this.font,
         Lang.t("Thanks to the creators of the texture packs!", "Danke an die Ersteller der Texturepacks!"),
         this.px + 14,
         this.py + 38,
         -10525067,
         0.75F,
         false
      );
      int ly = this.py + 54;
      if (this.credits.isEmpty()) {
         ctx.drawString(this.font, Lang.t("No credits yet.", "Noch keine Credits."), this.px + 14, ly + 7, -6511697, false);
      }

      // Smooth scrolling: the rows glide, cut off at the list's edges.
      int drawn = this.glide.follow(this.scroll * 24);
      ctx.enableScissor(this.px + 8, ly, this.px + this.pw - 8, ly + this.visibleRows * 24);
      for (int i = drawn / 24; i <= drawn / 24 + this.visibleRows && i < this.credits.size(); i++) {
         CreditsScreen.Credit c = this.credits.get(i);
         int y1 = ly + i * 24 - drawn;
         int y2 = y1 + 24 - 4;
         Theme.round(ctx, this.px + 12, y1, this.px + this.pw - 12, y2, Theme.CARD);
         ctx.fill(this.px + 12, y1 + 4, this.px + 14, y2 - 4, Theme.ACCENT_A);
         ctx.drawString(this.font, Theme.ellipsize(this.font, c.name(), this.pw / 2 - 20), this.px + 20, y1 + 6, -920842, false);
         String note = c.note().isEmpty() ? Lang.t("Texture packs", "Texturepacks") : c.note();
         note = Theme.ellipsize(this.font, note, this.pw / 2 - 20);
         Theme.smallText(ctx, this.font, note, this.px + this.pw - 20 - this.font.width(note) * 0.75F, y1 + 7, -10525067, 0.75F, false);
      }

      ctx.disableScissor();
      if (this.credits.size() > this.visibleRows) {
         Theme.smallText(
            ctx,
            this.font,
            this.scroll + 1 + "-" + Math.min(this.credits.size(), this.scroll + this.visibleRows) + " / " + this.credits.size(),
            this.px + 14,
            this.py + this.ph - 17,
            -10525067,
            0.75F,
            false
         );
      }

      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      String backLabel = Lang.t("Back", "Zurück");
      int backW = this.font.width(backLabel) + 16;
      this.button(ctx, this.px + this.pw - 10 - backW, fy, backW, 16, backLabel, mx, my, this::onClose);
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      Theme.round(ctx, x, y, x + w, y + h, hover ? Theme.CARD_HOVER : Theme.CARD);
      ctx.drawString(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, hover ? -920842 : -6511697, false);
      this.hots.add(new CreditsScreen.Hot(x, y, x + w, y + h, action));
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (CreditsScreen.Hot h : this.hots) {
            if (click.x() >= h.x1() && click.x() < h.x2() && click.y() >= h.y1() && click.y() < h.y2()) {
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

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      int max = Math.max(0, this.credits.size() - this.visibleRows);
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)Math.signum(vertical)));
      return true;
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   private record Credit(String name, String note) {
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
