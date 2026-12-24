package com.astra.studio.preview;

import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.navigation.ScreenRectangle;

public record ModelPreviewState(
   ModelPreviewState.Kind kind,
   Identifier texture,
   Identifier texture2,
   Identifier skin,
   int tint,
   float time,
   float hover,
   int x0,
   int y0,
   int x1,
   int y1,
   float scale,
   String extra,
   ScreenRectangle scissorArea,
   ScreenRectangle bounds
) implements PictureInPictureRenderState {
   public ModelPreviewState(
      ModelPreviewState.Kind kind,
      Identifier texture,
      Identifier texture2,
      Identifier skin,
      int tint,
      float time,
      float hover,
      int x0,
      int y0,
      int x1,
      int y1,
      float scale,
      ScreenRectangle scissorArea
   ) {
      this(kind, texture, texture2, skin, tint, time, hover, x0, y0, x1, y1, scale, null, scissorArea);
   }

   public ModelPreviewState(
      ModelPreviewState.Kind kind,
      Identifier texture,
      Identifier texture2,
      Identifier skin,
      int tint,
      float time,
      float hover,
      int x0,
      int y0,
      int x1,
      int y1,
      float scale,
      String extra,
      ScreenRectangle scissorArea
   ) {
      this(kind, texture, texture2, skin, tint, time, hover, x0, y0, x1, y1, scale, extra, scissorArea, PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
   }

   public int x0() {
      return this.x0;
   }

   public int y0() {
      return this.y0;
   }

   public int x1() {
      return this.x1;
   }

   public int y1() {
      return this.y1;
   }

   public float scale() {
      return this.scale;
   }

   public ScreenRectangle scissorArea() {
      return this.scissorArea;
   }

   public ScreenRectangle bounds() {
      return this.bounds;
   }

   public static enum Kind {
      CRYSTAL,
      ARMOR,
      GLINT,
      HIT,
      COSMETIC,
      EMOTE;
   }
}
