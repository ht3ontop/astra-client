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
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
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
