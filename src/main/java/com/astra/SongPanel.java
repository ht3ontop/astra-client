package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The Spotify card under a VIP's nametag, drawn like the Spotify HUD overlay: album cover, title,
 * artist, a progress bar and the time — a little frame in the world that always faces you.
 * Also moves the nametag above it and applies the VIP nametag animation.
 */
public final class SongPanel {
   /** World size of one panel pixel (vanilla nametags use 0.025). */
   private static final float PX = 0.0095F;
   private static final int W = 128;
   private static final int H = 24;
   private static final Map<String, Object> COVERS = new ConcurrentHashMap<>();
   private static final Object LOADING = new Object();
   private static final Object NONE = new Object();
   private static Identifier white;

   private SongPanel() {
   }

   /** World height the panel takes (the nametag goes above it), or 0 when there's no song. */
   public static float height(UUID owner) {
      return owner != null && Extras.song(owner) != null ? H * PX + 0.04F : 0.0F;
   }

   /** The song under the nametag: small, no background — cover, title, artist, a thin bar. */
   public static void draw(AvatarRenderState state, UUID owner, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
      Extras.Song song = Extras.song(owner);
      if (song == null || state.nameTagAttachment == null) {
         return;
      }

      Vec3 a = state.nameTagAttachment;
      int light = 0xF000F0;
      matrices.pushPose();
      // Where the nametag normally sits (well above the head); the name moves up above it.
      matrices.translate(a.x, a.y + 0.29 + H * PX / 2.0, a.z);
      matrices.mulPose(camera.orientation);
      matrices.scale(PX, -PX, PX);
      Font font = Minecraft.getInstance().font;
      Identifier cover = cover(song.artist(), song.title());
      int coverW = cover != null ? 22 : 0;
      String title = fit(font, song.title(), W - coverW - 4);
      String artist = fit(font, song.artist(), W - coverW - 4);
      int textW = Math.max(font.width(title), font.width(artist));
      int total = coverW + Math.max(textW, 50);
      int x0 = -total / 2;
      int y0 = -H / 2;
      int textX = x0 + coverW;
      int barW = Math.max(textW, 50);
      double f = song.len() > 0 ? Math.max(0.0, Math.min(1.0, song.pos() / song.len())) : 0.0;
      Identifier tex = white();
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(tex), (entry, vc) -> {
         Matrix4f m = entry.pose();
         quad(m, entry, vc, textX, y0 + 20, barW, 2, -0.2F, 0x90000000, light);
         quad(m, entry, vc, textX, y0 + 20, (int)Math.round(barW * f), 2, -0.1F, 0xFF1DB954, light);
      });
      if (cover != null) {
         queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(cover), (entry, vc) -> texQuad(entry.pose(), entry, vc, x0, y0 + 1, 20, 20, -0.1F, light));
      }

      shadowText(queue, matrices, Component.literal(title).setStyle(Style.EMPTY.withBold(true)), textX, y0 + 1, song.playing() ? 0xFFFFFFFF : 0xFFBBBBBB, light);
      shadowText(queue, matrices, Component.literal(artist), textX, y0 + 10, 0xFF1DB954, light);
      matrices.popPose();
   }

   private static void shadowText(SubmitNodeCollector queue, PoseStack matrices, Component text, int x, int y, int color, int light) {
      queue.submitText(matrices, (float)x, (float)y, text.getVisualOrderText(), true, net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, light, color, 0, 0);
   }

   /**
    * The nametag drawn by astra when it's animated (VIP): the background box stays still at its normal
    * size, only the text grows, shrinks, bounces or moves inside it. Same placement as vanilla.
    */
   /** True when the text is ordinary: default font only, no private-use or supplementary glyphs. */
   public static boolean plainText(Component c) {
      boolean[] ok = {true};
      c.visit((st, text) -> {
         if (!net.minecraft.network.chat.FontDescription.DEFAULT.equals(st.getFont())) {
            ok[0] = false;
         }

         for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isSurrogate(ch) || ch >= 0xE000 && ch <= 0xF8FF) {
               ok[0] = false;
            }
         }

         return java.util.Optional.empty();
      }, net.minecraft.network.chat.Style.EMPTY);
      return ok[0];
   }

   public static void drawName(String anim, AvatarRenderState state, Component name, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
      Vec3 a = state.nameTagAttachment;
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      matrices.pushPose();
      matrices.translate(a.x, a.y + 0.5, a.z);
      matrices.mulPose(camera.orientation);
      matrices.scale(0.025F, -0.025F, 0.025F);
      int w = font.width(name);
      float x = -w / 2.0F;
      int y = state.showExtraEars ? -10 : 0;
      int bg = (int)(mc.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
      int light = state.lightCoords;
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(white()), (entry, vc) -> quad(entry.pose(), entry, vc, (int)Math.floor(x) - 1, y - 1, w + 2, 10, -0.05F, bg, 0xF000F0));
      double t = System.currentTimeMillis() / 1000.0 + (state.id % 100) * 0.37;
      matrices.pushPose();
      matrices.translate(0.0F, y + 4.0F, 0.0F);
      switch (anim) {
         case "pulse" -> {
            float sc = 1.0F + 0.16F * (float)Math.sin(t * 4.0);
            matrices.scale(sc, sc, 1.0F);
         }
         case "heartbeat" -> {
            double p = t % 1.1;
            float sc = 1.0F + 0.22F * (float)(Math.exp(-Math.pow((p - 0.1) * 14, 2)) + 0.7 * Math.exp(-Math.pow((p - 0.32) * 14, 2)));
            matrices.scale(sc, sc, 1.0F);
         }
         case "bounce" -> matrices.translate(0.0F, -(float)Math.abs(Math.sin(t * 4.0)) * 2.5F, 0.0F);
         case "float" -> matrices.translate(0.0F, (float)Math.sin(t * 1.6) * 1.8F, 0.0F);
         case "shake" -> {
            java.util.Random r = new java.util.Random((long)(t * 30.0));
            matrices.translate((r.nextFloat() - 0.5F) * 1.6F, (r.nextFloat() - 0.5F) * 1.2F, 0.0F);
         }
         case "sway" -> matrices.mulPose(new org.joml.Quaternionf().rotateZ((float)Math.sin(t * 2.0) * 0.12F));
         case "spin" -> matrices.scale((float)Math.cos(t * 2.5), 1.0F, 1.0F);
         default -> {
         }
      }

      matrices.translate(0.0F, -(y + 4.0F), 0.0F);
      boolean seeThrough = !state.isDiscrete;
      if ("wave".equals(anim)) {
         // every letter on its own wave
         java.util.List<net.minecraft.network.chat.Component> letters = new java.util.ArrayList<>();
         name.visit((st, text) -> {
            text.codePoints().forEach(cp -> letters.add(net.minecraft.network.chat.Component.literal(new String(Character.toChars(cp))).setStyle(st)));

            return java.util.Optional.empty();
         }, net.minecraft.network.chat.Style.EMPTY);
         float lx = x;
         for (int k = 0; k < letters.size(); k++) {
            matrices.pushPose();
            matrices.translate(0.0F, (float)Math.sin(t * 5.0 - k * 0.7) * 2.6F, 0.0F);
            if (seeThrough) {
               queue.submitText(matrices, lx, (float)y, letters.get(k).getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, light, 0x80FFFFFF, 0, 0);
            }

            queue.submitText(matrices, lx, (float)y, letters.get(k).getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, light, seeThrough ? -1 : 0x80FFFFFF, 0, 0);
            matrices.popPose();
            lx += font.width(letters.get(k));
         }

         matrices.popPose();
         matrices.popPose();
         return;
      }

      if (seeThrough) {
         queue.submitText(matrices, x, (float)y, name.getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, light, 0x80FFFFFF, 0, 0);
      }

      queue.submitText(matrices, x, (float)y, name.getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, light, seeThrough ? -1 : 0x80FFFFFF, 0, 0);
      matrices.popPose();
      matrices.popPose();
   }

   /** The hologram text: glowing letters (no background) that float, shimmer and flicker slightly, `lines` name-heights above the attachment. */
   public static void drawHolo(AvatarRenderState state, String text, float lift, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
      Vec3 a = state.nameTagAttachment;
      if (a == null || text.isEmpty()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      double t = System.currentTimeMillis() / 1000.0 + (state.id % 100) * 0.37;
      matrices.pushPose();
      matrices.translate(a.x, a.y + 0.5 + lift + Math.sin(t * 1.8) * 0.02, a.z);
      matrices.mulPose(camera.orientation);
      matrices.scale(0.025F, -0.025F, 0.025F);
      float flicker = (float)(0.82 + 0.18 * Math.sin(t * 17.0) * Math.sin(t * 5.3));
      int alpha = Math.max(40, Math.min(255, (int)(255 * flicker)));
      int w = font.width(text);
      float lx = -w / 2.0F;
      for (int i = 0; i < text.length(); i++) {
         String ch = String.valueOf(text.charAt(i));
         float sh = (float)(0.5 + 0.5 * Math.sin(t * 2.4 - i * 0.45));
         int r = (int)(70 + 60 * sh);
         int g = (int)(200 + 55 * sh);
         int col = alpha << 24 | r << 16 | g << 8 | 0xFF;
         net.minecraft.network.chat.Component c = net.minecraft.network.chat.Component.literal(ch);
         queue.submitText(matrices, lx, 0.0F, c.getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, 0xF000F0, col, 0, 0);
         queue.submitText(matrices, lx, 0.0F, c.getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, 0xF000F0, col, 0, 0);
         lx += font.width(ch);
      }

      matrices.popPose();
   }

   private static void text(SubmitNodeCollector queue, PoseStack matrices, Component text, int x, int y, int color, int light) {
      queue.submitText(matrices, (float)x, (float)y, text.getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.POLYGON_OFFSET, light, color, 0, 0);
   }

   private static String fit(Font font, String s, int w) {
      if (font.width(s) <= w) {
         return s;
      }

      while (s.length() > 1 && font.width(s + "…") > w) {
         s = s.substring(0, s.length() - 1);
      }

      return s + "…";
   }

   static void quad(Matrix4f m, PoseStack.Pose entry, VertexConsumer vc, int x, int y, int w, int h, float z, int argb, int light) {
      if (w <= 0 || h <= 0) {
         return;
      }

      float r = (argb >> 16 & 255) / 255.0F;
      float g = (argb >> 8 & 255) / 255.0F;
      float b = (argb & 255) / 255.0F;
      float al = (argb >>> 24) / 255.0F;
      float[][] c = {{x, y}, {x, y + h}, {x + w, y + h}, {x + w, y}};
      for (int pass = 0; pass < 2; pass++) {
         for (int k = 0; k < 4; k++) {
            float[] p = c[pass == 0 ? k : 3 - k];
            vc.addVertex(m, p[0], p[1], z).setColor(r, g, b, al).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
               .setNormal(entry, 0.0F, 0.0F, pass == 0 ? -1.0F : 1.0F);
         }
      }
   }

   private static void texQuad(Matrix4f m, PoseStack.Pose entry, VertexConsumer vc, int x, int y, int w, int h, float z, int light) {
      float[][] c = {{x, y, 0, 0}, {x, y + h, 0, 1}, {x + w, y + h, 1, 1}, {x + w, y, 1, 0}};
      for (int pass = 0; pass < 2; pass++) {
         for (int k = 0; k < 4; k++) {
            float[] p = c[pass == 0 ? k : 3 - k];
            vc.addVertex(m, p[0], p[1], z).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(p[2], p[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
               .setNormal(entry, 0.0F, 0.0F, pass == 0 ? -1.0F : 1.0F);
         }
      }
   }

   public static Identifier white() {
      if (white == null) {
         NativeImage img = new NativeImage(4, 4, true);
         for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
               com.astra.compat.Gui.setPx(img, x, y, -1);
            }
         }

         white = Identifier.fromNamespaceAndPath("astra", "song_panel_white");
         Minecraft.getInstance().getTextureManager().register(white, com.astra.compat.Gui.dynamicTexture("Astra white", img));
      }

      return white;
   }

   /** The album cover from the iTunes search (looked up once per song), or null while loading / none. */
   private static Identifier cover(String artist, String title) {
      String key = (artist + "|" + title).toLowerCase();
      Object have = COVERS.get(key);
      if (have instanceof Identifier id) {
         return id;
      }

      if (have != null) {
         return null;
      }

      COVERS.put(key, LOADING);
      Thread t = new Thread(() -> {
         try {
            String q = URLEncoder.encode(artist + " " + title, StandardCharsets.UTF_8);
            String body = Stats.HTTP.send(HttpRequest.newBuilder(URI.create("https://itunes.apple.com/search?media=music&entity=song&limit=1&term=" + q)).timeout(Duration.ofSeconds(8L)).build(), BodyHandlers.ofString()).body();
            JsonArray results = JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("results");
            if (results == null || results.isEmpty()) {
               COVERS.put(key, NONE);
               return;
            }

            String url = results.get(0).getAsJsonObject().get("artworkUrl100").getAsString();
            byte[] jpg = Stats.HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8L)).build(), BodyHandlers.ofByteArray()).body();
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(jpg));
            if (img == null) {
               COVERS.put(key, NONE);
               return;
            }

            ByteArrayOutputStream png = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(img, "png", png);
            byte[] bytes = png.toByteArray();
            Minecraft.getInstance().execute(() -> {
               try {
                  Identifier id = Identifier.fromNamespaceAndPath("astra", "song_cover/" + Integer.toHexString(key.hashCode()));
                  Minecraft.getInstance().getTextureManager().register(id, com.astra.compat.Gui.dynamicTexture("song cover", NativeImage.read(bytes)));
                  COVERS.put(key, id);
               } catch (Exception e) {
                  COVERS.put(key, NONE);
               }
            });
         } catch (Exception e) {
            COVERS.put(key, NONE);
         }
      }, "Astra song cover");
      t.setDaemon(true);
      t.start();
      return null;
   }
}
