package com.astra.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Key Lookup: press a key (or a mouse button) and see everything that is bound to it, from every mod. */
public final class KeyLookupScreen extends Screen {
   private final Screen parent;
   private InputConstants.Key key;
   private final List<String[]> found = new ArrayList<>();
   private long pickedAt;
   private int scroll;
   private final Glide glide = new Glide();


   public KeyLookupScreen(Screen parent) {
      super(Component.literal("Key Lookup"));
      this.parent = parent;
   }

   /** Game test: look up a key without pressing it. */
   public void lookupForTest(InputConstants.Key k) {
      this.pick(k);
   }

   public int foundForTest() {
      return this.found.size();
   }

   private void pick(InputConstants.Key k) {
      this.key = k;
      this.pickedAt = System.currentTimeMillis();
      this.scroll = 0;
      this.glide.jump(0);

      this.found.clear();
      for (KeyMapping m : Minecraft.getInstance().options.keyMappings) {
         if (m.isUnbound() || !m.saveString().equals(k.getName())) {
            continue;
         }

         String cat;
         try {
            cat = m.getCategory().label().getString();
         } catch (RuntimeException e) {
            cat = "";
         }

         this.found.add(new String[]{Component.translatable(m.getName()).getString(), cat, m.isDefault() ? "default" : "changed"});
      }
   }

   @Override
   public boolean keyPressed(KeyEvent e) {
      if (e.key() == InputConstants.KEY_ESCAPE) {
         this.onClose();
         return true;
      }

      this.pick(InputConstants.getKey(e));
      return true;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
      int bx = this.width / 2 - 40;
      int by = this.height - 34;
      if (e.x() >= bx && e.x() < bx + 80 && e.y() >= by && e.y() < by + 20 && e.button() == 0) {
         this.onClose();
         return true;
      }

      this.pick(InputConstants.Type.MOUSE.getOrCreate(e.button()));
      return true;
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double dx, double dy) {
      this.scroll = Math.max(0, Math.min(Math.max(0, this.found.size() - 1), this.scroll - (int)Math.signum(dy)));
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my);
         return;
      }

      int accent = 0xFF000000 | com.astra.MenuTheme.accent();
      ctx.fillGradient(0, 0, this.width, this.height, 0xE00B0D14, 0xF0141824);
      int w = Math.min(360, this.width - 40);
      int x = (this.width - w) / 2;
      int y = 24;
      ctx.drawCenteredString(this.font, Component.literal("Key Lookup").withStyle(net.minecraft.ChatFormatting.BOLD), this.width / 2, y, 0xFFFFFFFF);
      ctx.drawCenteredString(this.font, "Press any key or mouse button to see what it does", this.width / 2, y + 14, 0xFF9AA0B4);
      // the key itself, in a big cap that pops when picked
      int capY = y + 34;
      String label = this.key == null ? "?" : this.key.getDisplayName().getString();
      float pop = this.key == null ? 0.0F : Math.max(0.0F, 1.0F - (System.currentTimeMillis() - this.pickedAt) / 180.0F);
      int capW = Math.max(40, this.font.width(label) + 24) + Math.round(pop * 6);
      int capH = 30 + Math.round(pop * 2);
      int cx = (this.width - capW) / 2;
      AstraScreen.round(ctx, cx, capY + 3, capW, capH, 0xFF05060A);
      AstraScreen.round(ctx, cx, capY, capW, capH, this.key == null ? 0xFF2A2F3C : accent);
      AstraScreen.round(ctx, cx + 2, capY + 2, capW - 4, capH - 8, this.key == null ? 0xFF353B4A : AstraScreen.withAlpha(0xFFFFFF, 50));
      ctx.drawCenteredString(this.font, label, this.width / 2, capY + capH / 2 - 6, 0xFFFFFFFF);
      int ly = capY + capH + 16;
      if (this.key != null) {
         String head = this.found.isEmpty() ? "Nothing is bound to this key" : this.found.size() == 1 ? "1 control uses this key" : this.found.size() + " controls use this key";
         ctx.drawString(this.font, head, x, ly, this.found.size() > 1 ? 0xFFFFC857 : 0xFFB8C0CC, false);
         if (this.found.size() > 1) {
            ctx.drawString(this.font, "they all react at once", x + w - this.font.width("they all react at once"), ly, 0xFF7C8396, false);
         }

         ly += 14;
         int rowH = 24;
         int rows = Math.max(1, (this.height - 50 - ly) / rowH);
         // Smooth scrolling: the rows glide, cut off at the list's edges.
         int drawn = this.glide.follow(this.scroll * rowH);
         ctx.enableScissor(0, ly, this.width, ly + rows * rowH);
         for (int i = drawn / rowH; i < this.found.size() && i <= drawn / rowH + rows; i++) {
            String[] f = this.found.get(i);
            int ry = ly + i * rowH - drawn;
            float in = Math.min(1.0F, (System.currentTimeMillis() - this.pickedAt - i * 40L) / 160.0F);
            if (in <= 0.0F) {
               continue;
            }

            int ox = Math.round((1.0F - in) * 12);
            AstraScreen.round(ctx, x + ox, ry, w, rowH - 4, AstraScreen.withAlpha(0x1C2130, Math.round(255 * in)));
            ctx.fill(x + ox, ry + 3, x + ox + 2, ry + rowH - 7, accent);
            ctx.drawString(this.font, this.font.plainSubstrByWidth(f[0], w - 120), x + ox + 8, ry + 6, 0xFFFFFFFF, false);
            String cat = this.font.plainSubstrByWidth(f[1], 104);
            ctx.drawString(this.font, cat, x + ox + w - 6 - this.font.width(cat), ry + 6, 0xFF8A91A6, false);
         }

         ctx.disableScissor();
         if (this.found.size() > rows) {
            ctx.drawCenteredString(this.font, "scroll for more", this.width / 2, this.height - 46, 0xFF6C7386);
         }
      }

      int bx = this.width / 2 - 40;
      int by = this.height - 34;
      boolean over = mx >= bx && mx < bx + 80 && my >= by && my < by + 20;
      AstraScreen.round(ctx, bx, by, 80, 20, over ? accent : 0xFF2A2F3C);
      ctx.drawCenteredString(this.font, "Done", this.width / 2, by + 6, 0xFFFFFFFF);
      ctx.drawCenteredString(this.font, "Esc closes", this.width / 2, by + 24, 0xFF5C6376);
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: one window with a big key cap and the controls on it as cards. */
   private void renderLab(GuiGraphics ctx, int mx, int my) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      long now = System.currentTimeMillis();
      float open = LabUi.ease((now - this.openedAt) / 300.0F);
      float w = Math.min(380.0F, this.width - 30.0F);
      float x = (this.width - w) / 2.0F;
      float y = 10.0F + (1.0F - open) * 8.0F;
      float h = this.height - 16.0F;
      com.astra.gui.lab.Lab.begin(ctx);
      LabUi.backdrop(this.width, this.height, open * 0.8F);
      com.astra.gui.lab.Lab.alpha(open);
      LabUi.window(x, y, w, h);
      float hy = y + 23.0F;
      LabUi.well(com.astra.gui.lab.Icon.KEYBOARD, x + 12.0F, hy - 12.0F, 24.0F, false);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.BOLD, 12.0F, "Key Lookup", x + 44.0F, hy - 5.0F, d.text);
      com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, "Press any key or mouse button to see what it does", x + 44.0F, hy + 7.0F, d.muted);
      // the key cap: pops a little when a key is picked
      String label = this.key == null ? "?" : this.key.getDisplayName().getString();
      float pop = this.key == null ? 0.0F : 1.0F - LabUi.ease((now - this.pickedAt) / 260.0F);
      float capW = Math.max(46.0F, com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.BOLD, 11.0F, label) + 28.0F) + pop * 6.0F;
      float capH = 30.0F + pop * 2.0F;
      float capX = (this.width - capW) / 2.0F;
      float capY = y + 46.0F - pop;
      float cr = Math.min(d.cardRadius * 0.5F, capH / 2.0F);
      com.astra.gui.lab.Lab.shadow(capX, capY + 2.0F, capW, capH, cr, 8.0F, this.key == null ? d.softShadow : com.astra.gui.lab.Lab.fade(d.accent, 0.35F), false);
      if (this.key == null) {
         com.astra.gui.lab.Lab.rect(capX, capY, capW, capH, cr, d.card, d.cardLow);
         com.astra.gui.lab.Lab.border(capX, capY, capW, capH, cr, 1.0F, d.cardLine, d.cardLineLow);
      } else {
         com.astra.gui.lab.Lab.rect(capX, capY, capW, capH, cr, d.accent, com.astra.gui.lab.Lab.mix(d.accent, 0xFF000000, 0.18F));
         com.astra.gui.lab.Lab.border(capX, capY, capW, capH, cr, 1.0F, 0x60FFFFFF, 0x10FFFFFF);
      }

      LabUi.centered(com.astra.gui.lab.Lab.BOLD, 11.0F, label, this.width / 2.0F, capY + capH / 2.0F, this.key == null ? d.muted : d.knobOn);
      float ly = capY + capH + 16.0F;
      float lx = x + 14.0F;
      float lw = w - 28.0F;
      float bottomY = this.height - 40.0F;
      if (this.key != null) {
         String head = this.found.isEmpty() ? "Nothing is bound to this key" : this.found.size() == 1 ? "1 control uses this key" : this.found.size() + " controls use this key";
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 8.0F, head, lx, ly, this.found.size() > 1 ? 0xFFFFC857 : d.text);
         if (this.found.size() > 1) {
            String s = "they all react at once";
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, s, lx + lw - com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.0F, s), ly, d.muted);
         }

         ly += 10.0F;
         float rowH = 24.0F;
         int rows = Math.max(1, (int)((bottomY - ly) / rowH));
         // Smooth scrolling: the rows glide, cut off at the list's edges.
         int drawn = this.glide.follow(this.scroll * 24);
         com.astra.gui.lab.Lab.clip(0.0F, ly, this.width, rows * rowH);
         for (int i = drawn / 24; i < this.found.size() && i <= drawn / 24 + rows; i++) {
            String[] f = this.found.get(i);
            float ry = ly + i * rowH - drawn;
            float in = LabUi.ease((now - this.pickedAt - i * 40L) / 220.0F);
            if (in <= 0.0F) {
               continue;
            }

            com.astra.gui.lab.Lab.alpha(open * in);
            float ox = (1.0F - in) * 12.0F;
            LabUi.card(lx + ox, ry, lw, rowH - 4.0F, 0.0F);
            com.astra.gui.lab.Lab.rect(lx + ox + 7.0F, ry + 7.0F, 6.0F, 6.0F, 3.0F, d.accent);
            String cat = com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.0F, f[1], 110.0F);
            float cw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 7.0F, cat);
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 8.0F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 8.0F, f[0], lw - cw - 34.0F), lx + ox + 19.0F, ry + 10.0F, d.text);
            com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.0F, cat, lx + ox + lw - 9.0F - cw, ry + 10.0F, d.muted);
         }

         com.astra.gui.lab.Lab.unclip();
         com.astra.gui.lab.Lab.alpha(open);
         if (this.found.size() > rows) {
            LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 6.8F, "Scroll for more", this.width / 2.0F, bottomY + 1.0F, d.muted);
         }
      }

      LabUi.button("keylookup-done", "Done", null, this.width / 2.0F - 40.0F, this.height - 34.0F, 80.0F, 20.0F, mx, my, false);
      com.astra.gui.lab.Lab.end();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
