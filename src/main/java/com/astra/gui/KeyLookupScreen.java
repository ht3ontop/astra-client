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
         for (int i = this.scroll; i < this.found.size() && i < this.scroll + rows; i++) {
            String[] f = this.found.get(i);
            int ry = ly + (i - this.scroll) * rowH;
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

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
