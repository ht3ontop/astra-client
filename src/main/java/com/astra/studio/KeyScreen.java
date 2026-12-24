package com.astra.studio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.BanCheck;
import com.astra.studio.ui.Backgrounds;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

public class KeyScreen extends ScaledScreen {
   private static final int OK_COLOR = -8592501;
   private final Screen parent;
   private boolean restart;
   private int px;
   private int py;
   private int pw;
   private int ph;
   private final List<KeyScreen.Hot> hots = new ArrayList<>();

   public KeyScreen(Screen parent) {
      super(Component.literal(Lang.t("Astra - Unlock", "Astra - Freischalten")));
      this.parent = parent;
   }

   @Override
   protected void initScaled() {
      this.pw = Math.min(this.vw - 10, 310);
      this.ph = 178;
      this.px = (this.vw - this.pw) / 2;
      this.py = (this.vh - this.ph) / 2;
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.hots.clear();
      Theme.windowShadow(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Backgrounds.drawInPanel(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph);
      Theme.window(ctx, this.px, this.py, this.px + this.pw, this.py + this.ph, 28);
      Theme.gradientText(
         ctx, this.font, Lang.t("Unlock Astra", "Astra freischalten"), this.px + 16, this.py + 11, Theme.ACCENT_SOFT, Theme.ACCENT_B
      );
      String name = this.minecraft != null && this.minecraft.getUser() != null ? this.minecraft.getUser().getName() : "?";
      if (AccessControl.isBanned()) {
         ctx.drawString(
            this.font, Lang.t("Astra has banned your account.", "Astra hat dein Konto gesperrt."), this.px + 14, this.py + 36, -1096636, false
         );
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("The mod stays off until Astra lifts the ban: ", "Die Mod bleibt aus, bis Astra die Sperre aufhebt: ") + name,
            this.px + 14,
            this.py + 49,
            -10525067,
            0.75F,
            false
         );
      } else if (this.restart) {
         String done = Lang.t("✔ Unlocked! Please restart Minecraft once.", "✔ Freigeschaltet! Starte Minecraft einmal neu.");
         ctx.drawString(this.font, done, this.px + (this.pw - this.font.width(done)) / 2, this.py + 80, -8592501, false);
      } else {
         BanCheck.shown();
         this.renderSteps(ctx, name, mx, my);
      }

      int fy = this.py + this.ph - 22;
      ctx.fill(this.px + 8, fy - 4, this.px + this.pw - 8, fy - 3, Theme.withAlpha(-1, 0.06F));
      if (!AccessControl.isBanned() && !this.restart) {
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("After that it also works 7 days without internet.", "Danach geht die Mod auch 7 Tage ohne Internet."),
            this.px + 14,
            fy + 5,
            -10525067,
            0.75F,
            false
         );
      }

      String closeLabel = Lang.t("Close", "Schließen");
      int closeW = this.font.width(closeLabel) + 16;
      this.button(ctx, this.px + this.pw - 10 - closeW, fy, closeW, 16, closeLabel, false, mx, my, this::onClose);
      this.renderWidgets(ctx, mx, my, delta);
   }

   private void renderSteps(GuiGraphics ctx, String name, int mx, int my) {
      ctx.drawString(
         this.font,
         Lang.t("Connect your Discord once - then the mod opens.", "Verbinde einmal dein Discord - dann geht die Mod auf."),
         this.px + 14,
         this.py + 34,
         -6511697,
         false
      );
      Theme.smallText(
         ctx,
         this.font,
         Theme.ellipsize(
            this.font,
            Lang.t("You need the Mod Access role on the Astra Discord.", "Du brauchst die Rolle Mod Access auf dem Astra-Discord."),
            (int)((this.pw - 28) / 0.75F)
         ),
         this.px + 14,
         this.py + 46,
         -10525067,
         0.75F,
         false
      );
      Theme.smallText(
         ctx,
         this.font,
         Theme.ellipsize(
            this.font,
            Lang.t("One Discord account unlocks only one Minecraft account: ", "Ein Discord-Konto gilt nur für ein Minecraft-Konto: ") + name,
            (int)((this.pw - 28) / 0.75F)
         ),
         this.px + 14,
         this.py + 55,
         -10525067,
         0.75F,
         false
      );
      BanCheck.State s = BanCheck.state();
      String code = s != BanCheck.State.NO_KEY && s != BanCheck.State.OFFLINE ? BanCheck.code() : "";
      ctx.drawString(
         this.font, Lang.t("Type this on the Astra Discord:", "Schreib das auf dem Astra-Discord:"), this.px + 14, this.py + 68, -920842, false
      );
      int bx1 = this.px + 14;
      int by1 = this.py + 80;
      int bx2 = this.px + this.pw - 14;
      int by2 = by1 + 30;
      Theme.round(ctx, bx1, by1, bx2, by2, Theme.FIELD);
      if (code.isEmpty()) {
         String wait = s != BanCheck.State.NO_KEY && s != BanCheck.State.OFFLINE ? Lang.t("One moment ...", "Einen Moment ...") : "-";
         ctx.drawString(this.font, wait, bx1 + (bx2 - bx1 - this.font.width(wait)) / 2, by1 + 11, -10525067, false);
      } else {
         String cmd = "/link code:";
         float big = 2.0F;
         int w = this.font.width(cmd) + (int)(this.font.width(code) * big) + 4;
         int x = bx1 + (bx2 - bx1 - w) / 2;
         ctx.drawString(this.font, cmd, x, by1 + 12, -6511697, false);
         Matrix3x2fStack m = ctx.pose();
         m.pushMatrix();
         m.translate(x + this.font.width(cmd) + 4, by1 + 8);
         m.scale(big, big);
         ctx.drawString(this.font, code, 0, 0, -1, false);
         m.popMatrix();
         String copy = Lang.t("Copy code", "Code kopieren");
         int cw = this.font.width(copy) + 16;
         this.button(ctx, bx1, by2 + 5, cw, 16, copy, true, mx, my, () -> {
            if (this.minecraft != null) {
               this.minecraft.keyboardHandler.setClipboard(code);
            }
         });
         int left = BanCheck.codeSeconds();
         String time = String.format(Locale.ROOT, "%d:%02d", left / 60, left % 60);
         Theme.smallText(
            ctx,
            this.font,
            Lang.t("Valid for " + time + " - this window notices it by itself.", "Noch " + time + " gültig - das Fenster merkt es von selbst."),
            bx1 + cw + 8,
            by2 + 10,
            -10525067,
            0.75F,
            false
         );
      }

      String status;
      int color;
      switch (s) {
         case NEED_ROLE:
            status = Lang.t("Connected! You still need the Mod Access role.", "Verbunden! Dir fehlt noch die Rolle Mod Access.");
            color = -680437;
            break;
         case NO_ROLE_ON_SERVER:
            status = Lang.t(
               "There is no Mod Access role on the Discord right now - tell Astra.",
               "Die Rolle Mod Access gibt es gerade nicht auf dem Discord - sag Astra Bescheid."
            );
            color = -680437;
            break;
         case NO_KEY:
            status = Lang.t("Only works with a real (bought) Minecraft account.", "Geht nur mit einem echten (gekauften) Minecraft-Konto.");
            color = -1096636;
            break;
         case OFFLINE:
            status = Lang.t("No connection to the Astra server - check your internet.", "Keine Verbindung zum Astra-Server - prüf dein Internet.");
            color = -1096636;
            break;
         default:
            status = Lang.t("Waiting for /link - the mod then opens by itself.", "Warte auf /link - die Mod geht dann von selbst auf.");
            color = -10525067;
      }

      String shown = Theme.ellipsize(this.font, status, this.pw - 28);
      ctx.drawString(this.font, shown, this.px + (this.pw - this.font.width(shown)) / 2, this.py + 136, color, false);
   }

   public void unlocked(boolean ready) {
      if (this.minecraft != null) {
         if (!ready) {
            this.restart = true;
         } else {
            StylesScreen menu = new StylesScreen(this.parent);
            this.minecraft.setScreen((Screen)(ModConfig.get().tourDone ? menu : new TourScreen(menu)));
         }
      }
   }

   private void button(GuiGraphics ctx, int x, int y, int w, int h, String label, boolean primary, int mx, int my, Runnable action) {
      boolean hover = inside(mx, my, x, y, x + w, y + h);
      int bg = primary ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 1.0F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD);
      Theme.round(ctx, x, y, x + w, y + h, bg);
      ctx.drawString(
         this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, primary ? -1 : (hover ? -920842 : -6511697), primary
      );
      this.hots.add(new KeyScreen.Hot(x, y, x + w, y + h, action));
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (click.button() == 0) {
         for (KeyScreen.Hot h : this.hots) {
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
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   private static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
      return mx >= x1 && mx < x2 && my >= y1 && my < y2;
   }

   private record Hot(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
