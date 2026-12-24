package com.astra.compat;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.platform.NativeImage;
import java.net.URI;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent.OpenUrl;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.network.chat.HoverEvent.ShowText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public final class Gui {
   private static Category keyCategory;

   private Gui() {
   }

   public static void push(GuiGraphics c) {
      c.pose().pushMatrix();
   }

   public static void pop(GuiGraphics c) {
      c.pose().popMatrix();
   }

   public static void translate(GuiGraphics c, float x, float y) {
      c.pose().translate(x, y);
   }

   public static void scale(GuiGraphics c, float sx, float sy) {
      c.pose().scale(sx, sy);
   }

   /** Draws the part (u, v, regionW x regionH) of a texW x texH texture stretched to w x h. */
   public static void region(GuiGraphics c, Identifier id, int x, int y, int w, int h, float u, float v, int regionW, int regionH, int texW, int texH) {
      c.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, regionW, regionH, texW, texH, -1);
   }

   public static void region(GuiGraphics c, Identifier id, int x, int y, int w, int h, float u, float v, int regionW, int regionH, int texW, int texH, int tint) {
      c.blit(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, regionW, regionH, texW, texH, tint);
   }

   public static void texture(GuiGraphics c, Identifier id, int x, int y, int w, int h, int texW, int texH, int tint) {
      c.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, w, h, texW, texH, texW, texH, tint);
   }

   public static int px(NativeImage img, int x, int y) {
      return img.getPixel(x, y);
   }

   public static void setPx(NativeImage img, int x, int y, int argb) {
      img.setPixel(x, y, argb);
   }

   public static Style openUrl(Style s, String url) {
      return s.withClickEvent(new OpenUrl(URI.create(url)));
   }

   public static Style hover(Style s, Component text) {
      return s.withHoverEvent(new ShowText(text));
   }

   public static Style font(Style s, Identifier font) {
      return s.withFont(new Resource(font));
   }

   public static SplashRenderer splash(String text) {
      return new SplashRenderer(Component.literal(text));
   }

   public static DynamicTexture dynamicTexture(String name, NativeImage img) {
      return new DynamicTexture(() -> name, img);
   }

   public static DynamicTexture dynamicTexture(String name, int w, int h) {
      return new DynamicTexture(() -> name, w, h, false);
   }

   public static UUID profileId(PlayerInfo e) {
      return e.getProfile().id();
   }

   public static void clickSound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   public static double[] mouse() {
      Minecraft c = Minecraft.getInstance();
      return new double[]{c.mouseHandler.getScaledXPos(c.getWindow()), c.mouseHandler.getScaledYPos(c.getWindow())};
   }

   public static KeyMapping keyBinding(String translationKey, int defaultKey) {
      if (keyCategory == null) {
         keyCategory = Category.register(Identifier.fromNamespaceAndPath("astra", "main"));
      }

      return new KeyMapping(translationKey, Type.KEYSYM, Keys.of(defaultKey), keyCategory);
   }
}
