package com.astra.compat;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public abstract class AstraBaseScreen extends Screen {
   private MouseButtonEvent click;
   private boolean doubled;
   private KeyEvent keyInput;

   protected AstraBaseScreen(Component title) {
      super(title);
   }

   @Override
   public final boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      this.click = click;
      this.doubled = doubled;
      return this.onClick(new AstraBaseScreen.Ptr(click.x(), click.y(), click.button()), doubled);
   }

   @Override
   public final boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
      this.click = click;
      return this.onDrag(new AstraBaseScreen.Ptr(click.x(), click.y(), click.button()), dx, dy);
   }

   @Override
   public final boolean mouseReleased(MouseButtonEvent click) {
      this.click = click;
      return this.onRelease(new AstraBaseScreen.Ptr(click.x(), click.y(), click.button()));
   }

   @Override
   public final boolean keyPressed(KeyEvent input) {
      this.keyInput = input;
      return this.onKey(new AstraBaseScreen.Key(input.key(), input.scancode(), input.modifiers()));
   }

   @Override
   public final void onFilesDrop(List<Path> paths) {
      this.onFiles(paths);
   }

   protected void onFiles(List<Path> paths) {
   }

   protected boolean onClick(AstraBaseScreen.Ptr click, boolean doubled) {
      return super.mouseClicked(this.click, this.doubled);
   }

   protected boolean onDrag(AstraBaseScreen.Ptr click, double dx, double dy) {
      return super.mouseDragged(this.click, dx, dy);
   }

   protected boolean onRelease(AstraBaseScreen.Ptr click) {
      return super.mouseReleased(this.click);
   }

   protected boolean onKey(AstraBaseScreen.Key key) {
      return super.keyPressed(this.keyInput);
   }

   public record Key(int key, int scancode, int modifiers) {
      public boolean hasCtrl() {
         return (this.modifiers & 2) != 0;
      }

      public boolean isEscape() {
         return this.key == Keys.of(256);
      }

      public com.mojang.blaze3d.platform.InputConstants.Key toInputKey() {
         return InputConstants.getKey(new KeyEvent(this.key, this.scancode, this.modifiers));
      }
   }

   public record Ptr(double x, double y, int button) {
   }
}
