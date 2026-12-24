package com.astra.studio.emote;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.preview.StylePreviews;
import com.astra.studio.ui.Lang;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;

public class EmoteScreen extends ScaledScreen {
   private static final int PER_PAGE = 8;
   private static final long HOLD = 280L;
   private static int page;
   private final long opened = Util.getMillis();
   private List<EmoteMoves.Def> mine = List.of();
   private int picked = -1;
   private boolean moved;
   private boolean released = !keyDown();
   private int startX = -1;
   private int startY = -1;
   private long paged = this.opened;
   private int cx;
   private int cy;
   private float unit;
   private final List<EmoteScreen.Pill> pills = new ArrayList<>();
   private EmoteScreen.Pill over;
   private int testPick = -1;

   public EmoteScreen() {
      super(Component.literal("Astra Emotes"));
   }

   public EmoteScreen showForTest(int p, int pick) {
      page = p;
      this.testPick = pick;
      return this;
   }

   private static boolean keyDown() {
      if (Emotes.key() == null) {
         return false;
      } else {
         Key k = KeyBindingHelper.getBoundKeyOf(Emotes.key());
         return k.getType() == Type.KEYSYM && k.getValue() > 0
            ? InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), k.getValue())
            : false;
      }
   }

   @Override
   protected void initScaled() {
      this.cx = this.vw / 2;
      this.cy = this.vh / 2;
      this.unit = Math.min(1.15F, Math.min(this.vw, this.vh) / 452.0F);
   }

   public void renderBackground(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private int pages() {
      return Math.max(1, (this.mine.size() + 8 - 1) / 8);
   }

   private float[] center(int i, float out) {
      double a = (Math.PI * 2) * i / 8.0 - (Math.PI / 2);
      float r = 166.0F * this.unit * out;
      return new float[]{this.cx + (float)Math.cos(a) * r, this.cy + (float)Math.sin(a) * r};
   }

   @Override
   protected void renderScaled(GuiGraphics ctx, int mx, int my, int realMx, int realMy, float delta) {
      this.mine = Emotes.mine();
      page = Math.floorMod(page, this.pages());
      long now = Util.getMillis();
      float in = Math.min(1.0F, (float)(now - this.opened) / 140.0F);
      in = 1.0F - (1.0F - in) * (1.0F - in);
      ctx.fill(0, 0, this.vw, this.vh, Theme.withAlpha(-16777216, 0.34F * in));
      if (this.startX < 0) {
         this.startX = mx;
         this.startY = my;
      }

      if (Math.abs(mx - this.startX) + Math.abs(my - this.startY) > 3) {
         this.moved = true;
      }

      int count = Math.min(8, this.mine.size() - page * 8);
      int before = this.picked;
      this.picked = -1;
      this.over = null;

      for (EmoteScreen.Pill p : this.pills) {
         if (mx >= p.x1 && mx < p.x2 && my >= p.y1 && my < p.y2) {
            this.over = p;
         }
      }

      double dx = mx - this.cx;
      double dy = my - this.cy;
      if (this.moved && this.over == null && dx * dx + dy * dy > 2116.0F * this.unit * this.unit) {
         int i = Math.floorMod((int)Math.round((Math.atan2(dy, dx) + (Math.PI / 2)) / (Math.PI / 4)), 8);
         if (i < count) {
            this.picked = i;
         }
      }

      if (this.testPick >= 0) {
         this.picked = this.testPick;
      }

      if (this.picked >= 0 && this.picked != before && before != -1 && ModConfig.get().sounds) {
         Compat.playClick();
      }

      float w = 86.0F * this.unit;
      float h = 104.0F * this.unit;

      for (int i = 0; i < 8; i++) {
         float[] c = this.center(i, 0.9F + 0.1F * in);
         boolean on = i == this.picked;
         float grow = on ? 1.07F : 1.0F;
         int x1 = Math.round(c[0] - w * grow / 2.0F);
         int y1 = Math.round(c[1] - h * grow / 2.0F);
         int x2 = Math.round(c[0] + w * grow / 2.0F);
         int y2 = Math.round(c[1] + h * grow / 2.0F);
         if (i >= count) {
            Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(Theme.CARD, 0.35F * in));
         } else {
            EmoteMoves.Def d = this.mine.get(page * 8 + i);
            Theme.round(ctx, x1, y1, x2, y2, Theme.withAlpha(on ? Theme.CARD_HOVER : Theme.CARD, (on ? 0.97F : 0.86F) * in));
            if (on) {
               Theme.accentOutline(ctx, x1, y1, x2, y2, in);
            } else {
               Theme.outline(ctx, x1, y1, x2, y2, Theme.withAlpha(Theme.CARD_EDGE, 0.8F * in));
            }

            int nameH = Math.round(17.0F * this.unit);
            if (in > 0.6F) {
               StylePreviews.emotePreview(ctx, x1 + 2, y1 + 2, x2 - x1 - 4, y2 - y1 - nameH - 2, d.id(), (float)(now - this.paged) / 1000.0F, 0.0F);
            }

            float sc = Math.min(1.0F, 0.92F * this.unit);
            String name = Theme.ellipsize(this.font, d.title(), Math.round((x2 - x1 - 8) / sc));
            Theme.smallText(
               ctx,
               this.font,
               name,
               c[0] - this.font.width(name) * sc / 2.0F,
               y2 - nameH + (nameH - 8.0F * sc) / 2.0F - 1.0F,
               on ? -1 : -920842,
               sc,
               true
            );
         }
      }

      EmoteMoves.Def running = Emotes.playing();
      String title = this.picked >= 0 ? this.mine.get(page * 8 + this.picked).title() : (running != null ? Lang.t("Stop", "Aufhören") : "Emotes");
      float ts = Math.min(1.5F, 116.0F * this.unit / Math.max(1, this.font.width(title)));
      int half = Math.round(Math.max(this.font.width(title) * ts / 2.0F, 26.0F) + 9.0F);
      int top = Math.round(this.cy - 5.0F * ts - 10.0F);
      int low = this.pages() > 1 ? this.cy + 25 : Math.round(this.cy + 4.0F * ts + 4.0F);
      Theme.round(ctx, this.cx - half, top, this.cx + half, low, Theme.withAlpha(-15855594, 0.94F * in));
      Theme.outline(ctx, this.cx - half, top, this.cx + half, low, Theme.withAlpha(Theme.CARD_EDGE, 0.8F * in));
      Theme.smallText(
         ctx,
         this.font,
         title,
         this.cx - this.font.width(title) * ts / 2.0F,
         this.cy - 5.0F * ts - 3.0F,
         running != null && this.picked < 0 ? Theme.ACCENT_SOFT : -920842,
         ts,
         true
      );
      if (this.pages() > 1) {
         String num = page + 1 + " / " + this.pages();
         ctx.drawString(this.font, num, this.cx - this.font.width(num) / 2, this.cy + 11, -920842, true);
      }

      this.renderPills(ctx, mx, my, in);
   }

   private void renderPills(GuiGraphics ctx, int mx, int my, float in) {
      this.pills.clear();
      int x = 10;
      int h = 18;
      int y = this.vh - 10;
      if (DiscordLink.has(16)) {
         boolean on = ModConfig.get().groupEmotes;
         y -= h;
         this.pill(ctx, x, y, h, Lang.t("Group: ", "Gruppe: ") + (on ? Lang.t("On", "An") : Lang.t("Off", "Aus")), on, mx, my, in, () -> {
            ModConfig.get().groupEmotes = !on;
            ModConfig.get().save();
         });
         if (on) {
            y -= 11;
            Theme.smallText(
               ctx, this.font, Lang.t("Everyone near you can join in", "Alle in deiner Nähe können mitmachen"), x + 2, y, -6511697, 0.75F, true
            );
         }

         y -= 8;
      }

      int n = 0;

      for (Emotes.Host host : Emotes.hosts()) {
         if (n++ == 4) {
            break;
         }

         y -= h + 3;
         boolean joined = host.id().equals(Emotes.joined());
         this.pill(
            ctx,
            x,
            y,
            h,
            joined ? "✔ " + host.name() + ": " + host.emote().title() : Lang.t("Join ", "Mitmachen bei ") + host.name() + ": " + host.emote().title(),
            true,
            mx,
            my,
            in,
            () -> {
               this.onClose();
               if (!joined) {
                  Emotes.join(host.id());
               }
            }
         );
      }
   }

   private void pill(GuiGraphics ctx, int x, int y, int h, String label, boolean bright, int mx, int my, float in, Runnable action) {
      int room = Math.max(90, Math.round(this.cx - 212.0F * this.unit) - x);
      int w = Math.min(room, this.font.width(label) + 14);
      boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
      Theme.round(
         ctx,
         x,
         y,
         x + w,
         y + h,
         Theme.withAlpha(bright ? Theme.lerpColor(Theme.ACCENT_A, Theme.ACCENT_B, hover ? 0.6F : 0.0F) : (hover ? Theme.CARD_HOVER : Theme.CARD), 0.95F * in)
      );
      ctx.drawString(this.font, Theme.ellipsize(this.font, label, w - 10), x + 7, y + 5, bright ? -1 : -920842, true);
      this.pills.add(new EmoteScreen.Pill(x, y, x + w, y + h, action));
   }

   private void pick(int i) {
      int at = page * 8 + i;
      if (i >= 0 && at < this.mine.size()) {
         EmoteMoves.Def d = this.mine.get(at);
         this.onClose();
         Emotes.play(d);
      }
   }

   private void turn(int by) {
      if (this.pages() >= 2) {
         page = Math.floorMod(page + by, this.pages());
         this.paged = Util.getMillis();
         if (ModConfig.get().sounds) {
            Compat.playClick();
         }
      }
   }

   @Override
   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      if (Emotes.key() != null && Emotes.key().matchesMouse(click)) {
         this.onClose();
         return true;
      } else if (click.button() != 0) {
         return super.mouseClickedScaled(click, doubled);
      } else {
         if (this.over != null) {
            if (ModConfig.get().sounds) {
               Compat.playClick();
            }

            this.over.action.run();
         } else if (this.picked >= 0) {
            this.pick(this.picked);
         } else {
            double dx = click.x() - this.cx;
            double dy = click.y() - this.cy;
            if (dx * dx + dy * dy < 2116.0F * this.unit * this.unit && Emotes.playing() == null) {
               return true;
            }

            Emotes.stop();
            this.onClose();
         }

         return true;
      }
   }

   @Override
   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      if (vertical != 0.0) {
         this.turn(vertical > 0.0 ? -1 : 1);
      }

      return true;
   }

   public boolean keyPressed(KeyEvent input) {
      int k = input.key();
      if (k >= 49 && k < 57) {
         this.pick(k - 49);
         return true;
      } else if (Emotes.key() != null && Emotes.key().matches(input)) {
         if (this.released) {
            this.onClose();
         }

         return true;
      } else if (k != 263 && k != 262) {
         return super.keyPressed(input);
      } else {
         this.turn(k == 263 ? -1 : 1);
         return true;
      }
   }

   public boolean keyReleased(KeyEvent input) {
      if (Emotes.key() != null && Emotes.key().matches(input) && !this.released) {
         this.released = true;
         if (Util.getMillis() - this.opened > 280L && this.over != null) {
            this.over.action.run();
         } else if (Util.getMillis() - this.opened > 280L && this.picked >= 0) {
            this.pick(this.picked);
         }

         return true;
      } else {
         return super.keyReleased(input);
      }
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(null);
      }
   }

   private record Pill(int x1, int y1, int x2, int y2, Runnable action) {
   }
}
