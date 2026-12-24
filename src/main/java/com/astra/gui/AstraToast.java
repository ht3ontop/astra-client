package com.astra.gui;

import com.astra.gui.lab.Design;
import com.astra.gui.lab.Lab;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;

/**
 * Astra's own notification in the Glass / Graphite look: a rounded card with the Astra mark, a title, one or two
 * lines of text and a thin bar that runs down while it shows. Used instead of the plain system toast when the
 * menu look is Glass or Graphite (Classic keeps the system toast).
 */
public class AstraToast implements Toast {
   private static final long SHOW = 5000L;
   private final Object token;
   private String title;
   private String text;
   private long start = -1L;
   private long shownFor;
   private Visibility visibility = Visibility.SHOW;

   public AstraToast(Object token, String title, String text) {
      this.token = token == null ? NO_TOKEN : token;
      this.title = title;
      this.text = text;
   }

   /** Shows a toast; with a token a newer one replaces the shown one instead of piling up. */
   public static void show(Object token, String title, String text) {
      ToastManager m = Minecraft.getInstance().getToastManager();
      if (token != null) {
         AstraToast old = m.getToast(AstraToast.class, token);
         if (old != null) {
            old.title = title;
            old.text = text;
            old.start = -1L;
            return;
         }
      }

      m.addToast(new AstraToast(token, title, text));
   }

   @Override
   public Object getToken() {
      return this.token;
   }

   @Override
   public Visibility getWantedVisibility() {
      return this.visibility;
   }

   @Override
   public void update(ToastManager manager, long fullyVisibleFor) {
      if (this.start < 0L) {
         this.start = fullyVisibleFor;
      }

      this.shownFor = fullyVisibleFor - this.start;
      if (this.shownFor >= SHOW) {
         this.visibility = Visibility.HIDE;
      }
   }

   @Override
   public int width() {
      return 190;
   }

   private java.util.List<String> lines;
   private String linesFor;

   /** The text cut into at most three lines that fit the card. */
   private java.util.List<String> lines() {
      if (this.lines == null || !this.text.equals(this.linesFor)) {
         java.util.List<String> all = LabUi.wrap(Lab.MEDIUM, 7.0F, this.text, this.width() - 43.0F);
         if (all.size() > 3) {
            all = new java.util.ArrayList<>(all.subList(0, 3));
            all.set(2, all.get(2) + "...");
         }

         this.lines = all;
         this.linesFor = this.text;
      }

      return this.lines;
   }

   @Override
   public int height() {
      return 34 + 9 * Math.max(0, this.lines().size() - 1);
   }

   @Override
   public void render(GuiGraphics ctx, Font font, long fullyVisibleFor) {
      if (Lab.drawing()) {
         return;
      }

      Design d = Lab.d();
      float w = this.width();
      float h = this.height();
      float r = Math.min(d.panelRadius * 0.5F, h / 2.0F);
      Lab.begin(ctx);
      Lab.shadow(0.0F, d.seeThrough ? 0.0F : 2.0F, w, h, r, 10.0F, d.shadow, d.seeThrough);
      Lab.rect(0.0F, 0.0F, w, h, r, d.window, d.windowLow);
      Lab.border(0.0F, 0.0F, w, h, r, 1.0F, d.windowLine, d.windowLineLow);
      Lab.rect(6.0F, 6.0F, 22.0F, 22.0F, 7.0F, d.wellOn);
      Lab.border(6.0F, 6.0F, 22.0F, 22.0F, 7.0F, 1.0F, d.wellLine, d.wellLine);
      Lab.logo(17.0F, 17.0F, 11.0F, d.accent);
      java.util.List<String> ls = this.lines();
      float tx = 35.0F;
      float room = w - tx - 8.0F;
      Lab.text(Lab.SEMIBOLD, 8.0F, Lab.fit(Lab.SEMIBOLD, 8.0F, this.title, room), tx, 11.5F, d.text);
      for (int i = 0; i < ls.size(); i++) {
         Lab.text(Lab.MEDIUM, 7.0F, Lab.fit(Lab.MEDIUM, 7.0F, ls.get(i), room), tx, 22.0F + 9.0F * i, d.muted);
      }
      float left = 1.0F - Math.min(1.0F, this.shownFor / (float)SHOW);
      float bw = w - 2.0F * r;
      Lab.rect(r, h - 3.5F, bw, 1.5F, 0.75F, Lab.fade(d.trackOff, 0.7F));
      if (left > 0.0F) {
         Lab.rect(r, h - 3.5F, Math.max(1.5F, bw * left), 1.5F, 0.75F, Lab.fade(d.accent, 0.9F));
      }

      Lab.end();
   }
}
