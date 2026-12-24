package com.astra.gui;

import com.astra.HudLayout;
import com.astra.MenuTheme;
import com.astra.compat.AstraBaseScreen;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * HUD editor: the HUD stays visible behind it; drag an element to put it exactly where you want it,
 * the mouse wheel makes it bigger or smaller, right-click opens its module's settings, shift + right-click
 * (or the middle button) puts it back to its corner and size.
 */
public class HudEditorScreen extends AstraBaseScreen {
   private final Screen parent;
   private String dragging;
   private double offX;
   private double offY;

   public HudEditorScreen(Screen parent) {
      super(Component.literal("HUD Editor"));
      this.parent = parent;
   }

   @Override
   protected void init() {
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
         .bounds(this.width / 2 - 50, this.height / 2 + 20, 100, 20).build());
   }

   @Override
   public void onClose() {
      HudLayout.save();
      this.minecraft.setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      // No blur or dim: the HUD behind is what you edit.
      if (com.astra.gui.lab.Lab.on()) {
         // Glass / Graphite: a small window behind the hint and the Done button
         float w = 236.0F;
         float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 260.0F);
         com.astra.gui.lab.Lab.begin(ctx);
         com.astra.gui.lab.Lab.alpha(k);
         LabUi.window(this.width / 2.0F - w / 2.0F, this.height / 2.0F - 34.0F, w, 82.0F);
         com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.HUD, this.width / 2.0F - 88.0F, this.height / 2.0F - 18.0F, 9.0F, com.astra.gui.lab.Lab.d().iconStroke, com.astra.gui.lab.Lab.d().accent);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 8.5F, "Drag the HUD elements where you want them", this.width / 2.0F - 80.0F, this.height / 2.0F - 18.0F, com.astra.gui.lab.Lab.d().text);
         LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 7.0F, "Mouse wheel: bigger / smaller  -  Right-click: settings", this.width / 2.0F, this.height / 2.0F - 3.0F, com.astra.gui.lab.Lab.d().muted);
         com.astra.gui.lab.Lab.end();
      }
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: rounded frames around the elements, a pill with the name over the one under the mouse. */
   private void renderLab(GuiGraphics ctx, int mx, int my) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      com.astra.gui.lab.Lab.begin(ctx);
      for (Map.Entry<String, HudLayout.Box> e : HudLayout.SEEN.entrySet()) {
         HudLayout.Box b = e.getValue();
         boolean hot = e.getKey().equals(this.dragging) || this.dragging == null && b.in(mx, my);
         float hv = com.astra.gui.lab.Lab.anim("hudedit:" + e.getKey(), hot ? 1.0F : 0.0F, 16.0F);
         float g = 2.0F + hv;
         float r = Math.min(6.0F, (Math.min(b.w(), b.h()) + 2.0F * g) / 2.0F);
         com.astra.gui.lab.Lab.rect(b.x() - g, b.y() - g, b.w() + 2.0F * g, b.h() + 2.0F * g, r, com.astra.gui.lab.Lab.fade(0xFFFFFFFF, 0.07F + 0.12F * hv));
         com.astra.gui.lab.Lab.border(b.x() - g, b.y() - g, b.w() + 2.0F * g, b.h() + 2.0F * g, r, 1.0F + hv * 0.5F,
            com.astra.gui.lab.Lab.mix(0x80FFFFFF, d.accent, hv), com.astra.gui.lab.Lab.mix(0x50FFFFFF, d.accent, hv));
      }

      for (Map.Entry<String, HudLayout.Box> e : HudLayout.SEEN.entrySet()) {
         HudLayout.Box b = e.getValue();
         boolean hot = e.getKey().equals(this.dragging) || this.dragging == null && b.in(mx, my);
         if (!hot) {
            continue;
         }

         float sc = HudLayout.scale(e.getKey());
         String name = HudLayout.NAMES.getOrDefault(e.getKey(), e.getKey());
         String extra = Math.round(sc * 100.0F) + "%" + (HudLayout.settingsOf(e.getKey()) != null ? "  -  right-click: settings" : "")
            + (HudLayout.moved(e.getKey()) ? "  -  shift + right-click: reset" : "");
         float nw = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, name);
         float ew = com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 6.8F, extra);
         float pw = nw + ew + 22.0F;
         float px = Math.max(2.0F, Math.min(this.width - pw - 2.0F, b.x() - 2.0F));
         float py = b.y() > 20 ? b.y() - 19.0F : b.y() + b.h() + 5.0F;
         com.astra.gui.lab.Lab.shadow(px, py + 1.0F, pw, 14.0F, 7.0F, 6.0F, d.softShadow, false);
         com.astra.gui.lab.Lab.rect(px, py, pw, 14.0F, 7.0F, d.seeThrough ? 0xE00C1220 : d.window);
         com.astra.gui.lab.Lab.border(px, py, pw, 14.0F, 7.0F, 1.0F, d.windowLine, d.windowLineLow);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 7.5F, name, px + 8.0F, py + 7.0F, d.text);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.8F, extra, px + 14.0F + nw, py + 7.0F, d.muted);
      }

      com.astra.gui.lab.Lab.end();
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my);
         return;
      }

      int accent = 0xFF000000 | MenuTheme.accent();
      for (Map.Entry<String, HudLayout.Box> e : HudLayout.SEEN.entrySet()) {
         HudLayout.Box b = e.getValue();
         boolean hot = e.getKey().equals(this.dragging) || this.dragging == null && b.in(mx, my);
         ctx.fill(b.x() - 2, b.y() - 2, b.x() + b.w() + 2, b.y() + b.h() + 2, hot ? 0x40FFFFFF : 0x18FFFFFF);
         ctx.renderOutline(b.x() - 2, b.y() - 2, b.w() + 4, b.h() + 4, hot ? accent : 0x80FFFFFF);
         if (hot) {
            float sc = HudLayout.scale(e.getKey());
            String name = HudLayout.NAMES.getOrDefault(e.getKey(), e.getKey()) + "  " + Math.round(sc * 100.0F) + "%"
               + (HudLayout.settingsOf(e.getKey()) != null ? "  ·  right-click: settings" : "") + (HudLayout.moved(e.getKey()) ? "  ·  shift + right-click: reset" : "");
            int ty = b.y() > 14 ? b.y() - 13 : b.y() + b.h() + 4;
            ctx.drawString(this.font, name, b.x(), ty, -1, true);
         }
      }

      ctx.drawCenteredString(this.font, Component.literal("Drag the HUD elements where you want them"), this.width / 2, this.height / 2 - 16, -1);
      ctx.drawCenteredString(this.font, Component.literal("Mouse wheel: bigger / smaller  \u00b7  Right-click: settings"), this.width / 2, this.height / 2 - 4, 0xFFB0ACC0);
   }

   @Override
   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      for (Map.Entry<String, HudLayout.Box> e : HudLayout.SEEN.entrySet()) {
         HudLayout.Box b = e.getValue();
         if (b.in(click.x(), click.y())) {
            if (click.button() == 2 || click.button() == 1 && this.minecraft.hasShiftDown()) {
               HudLayout.reset(e.getKey());
            } else if (click.button() == 1) {
               com.astra.Group g = HudLayout.settingsOf(e.getKey());
               if (g != null) {
                  HudLayout.save();
                  AstraScreen menu = new AstraScreen(this);
                  this.minecraft.setScreen(menu);
                  menu.openGroup(g);
               }
            } else {
               this.dragging = e.getKey();
               this.offX = click.x() - b.x();
               this.offY = click.y() - b.y();
            }

            return true;
         }
      }

      return super.onClick(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
      for (Map.Entry<String, HudLayout.Box> e : HudLayout.SEEN.entrySet()) {
         if (e.getValue().in(mx, my)) {
            HudLayout.setScale(e.getKey(), HudLayout.scale(e.getKey()) + (vertical > 0 ? 0.1F : -0.1F));
            HudLayout.save();
            return true;
         }
      }

      return super.mouseScrolled(mx, my, horizontal, vertical);
   }

   /** For the game test: what a right-click on an element opens. */
   public static com.astra.Group settingsForTest(String id) {
      return HudLayout.settingsOf(id);
   }

   @Override
   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      if (this.dragging != null) {
         HudLayout.move(this.dragging, (int)Math.round(click.x() - this.offX), (int)Math.round(click.y() - this.offY), this.width, this.height);
         return true;
      }

      return super.onDrag(click, dx, dy);
   }

   @Override
   protected boolean onRelease(AstraBaseScreen.Ptr click) {
      if (this.dragging != null) {
         this.dragging = null;
         HudLayout.save();
         return true;
      }

      return super.onRelease(click);
   }
}
