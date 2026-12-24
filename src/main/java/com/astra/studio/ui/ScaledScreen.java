package com.astra.studio.ui;

import com.astra.studio.config.ModConfig;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;
import org.slf4j.LoggerFactory;

public abstract class ScaledScreen extends Screen {
   protected float scale = 1.0F;
   protected int vw;
   protected int vh;
   private static boolean decoWarned;
   private String windowKey;
   private int windowW;
   private int windowH;
   private boolean moving;
   private double moveStartX;
   private double moveStartY;
   private int moveBaseX;
   private int moveBaseY;

   protected ScaledScreen(Component title) {
      super(title);
   }

   protected final void init() {
      this.scale = menuScale(this.width, this.height);
      this.vw = (int)Math.ceil(this.width / this.scale);
      this.vh = (int)Math.ceil(this.height / this.scale);
      StudioText.enter(this.scale);
      try {
         this.initScaled();
      } finally {
         StudioText.exit();
      }
   }

   public static float menuScale(int width, int height) {
      Window window = Minecraft.getInstance().getWindow();
      float real = window.getHeight() / 540.0F * (0.5F + ModConfig.get().menuSize);
      float s = real / Math.max(1, window.getGuiScale());
      return Math.max(0.25F, Math.min(s, Math.min(width / 340.0F, height / 210.0F)));
   }

   protected abstract void initScaled();

   protected float realPerVirtual() {
      return this.scale * Minecraft.getInstance().getWindow().getGuiScale();
   }

   protected float crispSize(float wantSize) {
      float rpv = this.realPerVirtual();
      int k = Math.max(1, Math.round(wantSize * rpv / 16.0F));
      return 16.0F * k / rpv;
   }

   protected void crispItem(GuiGraphics ctx, Item item, float cx, float cy, float wantSize) {
      float rpv = this.realPerVirtual();
      int k = Math.max(1, Math.round(wantSize * rpv / 16.0F));
      float size = 16.0F * k / rpv;
      float x = Math.round((cx - size / 2.0F) * rpv) / rpv;
      float y = Math.round((cy - size / 2.0F) * rpv) / rpv;
      Matrix3x2fStack m = ctx.pose();
      m.pushMatrix();
      m.translate(x, y);
      m.scale(size / 16.0F, size / 16.0F);
      ItemIcons.draw(ctx, item, 0, 0);
      m.popMatrix();
   }

   public final void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      ctx.pose().pushMatrix();
      ctx.pose().scale(this.scale, this.scale);
      Theme.pushLab();
      StudioText.enter(this.scale);
      try {
         this.renderScaled(ctx, (int)(mouseX / this.scale), (int)(mouseY / this.scale), mouseX, mouseY, delta);
      } finally {
         StudioText.exit();
         Theme.popLab();
      }

      ctx.pose().popMatrix();
      if (this.decoAllowed()) {
         try {
            MenuDeco.render(ctx, this.width, this.height);
         } catch (RuntimeException var6) {
            if (!decoWarned) {
               LoggerFactory.getLogger("Astra").warn("Menue-Deko: {}", var6.toString());
            }

            decoWarned = true;
         }
      }
   }

   protected boolean decoAllowed() {
      return true;
   }

   protected abstract void renderScaled(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6);

   protected void renderWidgets(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
   }

   protected MouseButtonEvent scaled(MouseButtonEvent click) {
      return new MouseButtonEvent(click.x() / this.scale, click.y() / this.scale, click.buttonInfo());
   }

   public final boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      StudioText.enter(this.scale);
      try {
         return this.mouseClickedScaled(this.scaled(click), doubled);
      } finally {
         StudioText.exit();
      }
   }

   protected boolean mouseClickedScaled(MouseButtonEvent click, boolean doubled) {
      return super.mouseClicked(click, doubled);
   }

   protected int[] windowPos(String key, int w, int h) {
      this.windowKey = key;
      this.windowW = w;
      this.windowH = h;
      int[] off = ModConfig.get().windowOffsets.get(key);
      int x = (this.vw - w) / 2 + (off == null ? 0 : off[0]);
      int y = (this.vh - h) / 2 + (off == null ? 0 : off[1]);
      return new int[]{Math.max(0, Math.min(this.vw - w, x)), Math.max(0, Math.min(this.vh - h, y))};
   }

   public int[] tourWindow() {
      if (this.windowKey == null) {
         return null;
      } else {
         int[] pos = this.windowPos(this.windowKey, this.windowW, this.windowH);
         return new int[]{pos[0], pos[1], pos[0] + this.windowW, pos[1] + this.windowH};
      }
   }

   protected void startMove(double mx, double my) {
      if (this.windowKey != null) {
         int[] pos = this.windowPos(this.windowKey, this.windowW, this.windowH);
         this.moving = true;
         this.moveStartX = mx;
         this.moveStartY = my;
         this.moveBaseX = pos[0] - (this.vw - this.windowW) / 2;
         this.moveBaseY = pos[1] - (this.vh - this.windowH) / 2;
      }
   }

   protected void onWindowMoved() {
      this.rebuildWidgets();
   }

   private void moveTo(double mx, double my) {
      int cx = (this.vw - this.windowW) / 2;
      int cy = (this.vh - this.windowH) / 2;
      int x = Math.max(0, Math.min(this.vw - this.windowW, cx + this.moveBaseX + (int)Math.round(mx - this.moveStartX)));
      int y = Math.max(0, Math.min(this.vh - this.windowH, cy + this.moveBaseY + (int)Math.round(my - this.moveStartY)));
      int[] off = new int[]{x - cx, y - cy};
      int[] old = ModConfig.get().windowOffsets.get(this.windowKey);
      if (old == null || old[0] != off[0] || old[1] != off[1]) {
         if (off[0] == 0 && off[1] == 0) {
            ModConfig.get().windowOffsets.remove(this.windowKey);
         } else {
            ModConfig.get().windowOffsets.put(this.windowKey, off);
         }

         this.onWindowMoved();
      }
   }

   public final boolean mouseReleased(MouseButtonEvent click) {
      if (this.moving) {
         this.moving = false;
         ModConfig.get().saveWindowOffsetsOnly();
         return true;
      } else {
         StudioText.enter(this.scale);
         try {
            return this.mouseReleasedScaled(this.scaled(click));
         } finally {
            StudioText.exit();
         }
      }
   }

   protected boolean mouseReleasedScaled(MouseButtonEvent click) {
      return super.mouseReleased(click);
   }

   public final boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
      if (this.moving) {
         this.moveTo(click.x() / this.scale, click.y() / this.scale);
         return true;
      } else {
         StudioText.enter(this.scale);
         try {
            return this.mouseDraggedScaled(this.scaled(click), dx / this.scale, dy / this.scale);
         } finally {
            StudioText.exit();
         }
      }
   }

   protected boolean mouseDraggedScaled(MouseButtonEvent click, double dx, double dy) {
      return super.mouseDragged(click, dx, dy);
   }

   public final boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
      StudioText.enter(this.scale);
      try {
         return this.mouseScrolledScaled(mouseX / this.scale, mouseY / this.scale, horizontal, vertical);
      } finally {
         StudioText.exit();
      }
   }

   protected boolean mouseScrolledScaled(double mouseX, double mouseY, double horizontal, double vertical) {
      return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
   }

   public void mouseMoved(double mouseX, double mouseY) {
      super.mouseMoved(mouseX / this.scale, mouseY / this.scale);
   }

   public boolean isPauseScreen() {
      return ModConfig.get().pauseGame;
   }
}
