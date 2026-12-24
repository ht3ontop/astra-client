package com.astra.gui;

import com.astra.Category;
import com.astra.Variant;
import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

/**
 * An end crystal look the way it sits in the world: the bedrock base, two spinning glass cubes and
 * the core, built from that look's entity texture.
 */
final class CrystalPreview {
   private static final Map<String, Identifier> TEXTURES = new ConcurrentHashMap<>();
   private static final Map<String, int[]> SIZES = new ConcurrentHashMap<>();
   private static final java.util.Set<String> LOADING = ConcurrentHashMap.newKeySet();
   private static final java.util.Set<String> FAILED = ConcurrentHashMap.newKeySet();
   /** The crystal pictures themselves (for the still previews) and the stills made from them. */
   private static final Map<String, NativeImage> IMAGES = new ConcurrentHashMap<>();
   private static final Map<String, Identifier> STILLS = new ConcurrentHashMap<>();

   private CrystalPreview() {
   }

   /** Low Memory Mode: lets go of every picture (they load again when needed). Game thread. */
   public static void freeMemory() {
      var tm = net.minecraft.client.Minecraft.getInstance().getTextureManager();
      TEXTURES.values().forEach(tm::release);
      STILLS.values().forEach(tm::release);
      IMAGES.values().forEach(NativeImage::close);
      TEXTURES.clear();
      STILLS.clear();
      IMAGES.clear();
      LOADING.clear();
   }

   private static Identifier texture(Variant v) {
      String key = v.id;
      Identifier have = TEXTURES.get(key);
      if (have != null || FAILED.contains(key) || !LOADING.add(key)) {
         return have;
      }

      Thread t = new Thread(() -> {
         try {
            Category.Target target = Category.END_CRYSTAL.targets.get(0);
            NativeImage img = v.loadImage(target);
            if (img == null) {
               img = new Variant.Vanilla().loadImage(target);
            }

            if (img == null) {
               FAILED.add(key);
               return;
            }

            NativeImage done = img;
            Minecraft.getInstance().execute(() -> {
               Identifier id = Identifier.fromNamespaceAndPath("astra", "crystal_preview/" + Integer.toHexString(key.hashCode()));
               SIZES.put(key, new int[]{done.getWidth(), done.getHeight()});
               NativeImage copy = new NativeImage(done.getWidth(), done.getHeight(), true);
               copy.copyFrom(done);
               IMAGES.put(key, copy);
               Minecraft.getInstance().getTextureManager().register(id, Gui.dynamicTexture("crystal preview", done));
               TEXTURES.put(key, id);
            });
         } catch (Exception e) {
            FAILED.add(key);
         }
      }, "Astra crystal preview");
      t.setDaemon(true);
      t.start();
      return null;
   }

   /** Draws the crystal centred on (cx, cy) about `size` pixels tall; false while its texture loads. */
   static boolean draw(GuiGraphics ctx, Variant v, int cx, int cy, int size, double time) {
      Identifier tex = texture(v);
      int[] wh = SIZES.get(v.id);
      if (tex == null || wh == null) {
         return false;
      }

      // The sheet is 64x32 in vanilla; HD packs scale the same layout up.
      int k = Math.max(1, wh[0] / 64);
      float s = size / 26.0F;
      Box3D r = new Box3D(tex, wh[0] / k, wh[1] / k, 0.35F, (float)(time * 0.6), s, cx, cy + size * 0.42F);
      build(r, time);
      r.draw(ctx);
      return true;
   }

   /**
    * A still crystal (one fixed angle) as a single picture, drawn once and reused: the cards that
    * aren't hovered or picked show this, which is far cheaper than a dozen 3D crystals each frame.
    */
   static boolean drawStill(GuiGraphics ctx, Variant v, int cx, int cy, int size) {
      Identifier tex = texture(v);
      int[] wh = SIZES.get(v.id);
      NativeImage src = IMAGES.get(v.id);
      if (tex == null || wh == null || src == null) {
         return false;
      }

      int px = size * 2 + 16;
      Identifier still = STILLS.computeIfAbsent(v.id + "|" + size, key -> {
         int k = Math.max(1, wh[0] / 64);
         // Twice the size, shown at half: smoother edges.
         NativeImage out = new NativeImage(px, px, true);
         out.fillRect(0, 0, px, px, 0);
         Box3D r = new Box3D(tex, wh[0] / k, wh[1] / k, 0.35F, 0.55F, size * 2 / 26.0F, px / 2.0F, px / 2.0F + size * 2 * 0.42F);
         build(r, 0.9);
         r.raster(out, src, k);
         Identifier id = Identifier.fromNamespaceAndPath("astra", "crystal_still/" + Integer.toHexString(key.hashCode()));
         Minecraft.getInstance().getTextureManager().register(id, Gui.dynamicTexture("crystal still", out));
         return id;
      });
      Gui.texture(ctx, still, cx - px / 4, cy - px / 4, px / 2, px / 2, px / 2, px / 2, -1);
      return true;
   }

   private static void build(Box3D r, double time) {
      float age = (float)(time * 20.0);
      float bob = (float)Math.sin(age * 0.2F) / 2.0F + 0.5F;
      bob = (bob * bob + bob) * 0.4F;
      // Bedrock base.
      r.box(null, -6, 0, -6, 6, 4, 6, 0, 16, 12, 4, 12);
      float spin = (float)Math.toRadians(age * 3.0F);
      float tilt = (float)Math.toRadians(60.0);
      org.joml.Vector3f axis = new org.joml.Vector3f(0.7071F, 0.0F, 0.7071F);
      Matrix4f outer = new Matrix4f().translate(0, 12 + bob * 8, 0).rotateY(spin).rotate(tilt, axis);
      r.box(new Matrix4f(outer).scale(1.0F), -4, -4, -4, 4, 4, 4, 0, 0, 8, 8, 8);
      Matrix4f inner = new Matrix4f(outer).scale(0.875F).rotate(tilt, axis).rotateY(spin);
      r.box(inner, -4, -4, -4, 4, 4, 4, 0, 0, 8, 8, 8);
      Matrix4f core = new Matrix4f(inner).scale(0.875F).rotate(tilt, axis).rotateY(spin);
      r.box(core, -4, -4, -4, 4, 4, 4, 32, 0, 8, 8, 8);
   }
}
