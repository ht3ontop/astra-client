package com.astra.looks;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.resources.Identifier;

public record ModelPreviewState(Kind kind, Identifier texture, Identifier texture2, Identifier skin, int tint, float time, float hover, int x0, int y0, int x1, int y1, float scale, String extra, ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {
    public ModelPreviewState(Kind kind, Identifier texture, Identifier texture2, Identifier skin, int tint, float time, float hover, int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
        this(kind, texture, texture2, skin, tint, time, hover, x0, y0, x1, y1, scale, null, scissorArea);
    }

    public ModelPreviewState(Kind kind, Identifier texture, Identifier texture2, Identifier skin, int tint, float time, float hover, int x0, int y0, int x1, int y1, float scale, String extra, ScreenRectangle scissorArea) {
        this(kind, texture, texture2, skin, tint, time, hover, x0, y0, x1, y1, scale, extra, scissorArea, PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
    }

    public static enum Kind {
        CRYSTAL,
        ARMOR,
        GLINT,
        HIT,
        COSMETIC,
        EMOTE,
        /** Visuals > Armor Glint: diamond armour with the Blast Prot (tint 1) or Prot (tint 2) glint, as worn. */
        ARMOR_GLINT;

    }
}
