package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Silver Moment: after your own kill a wave runs out from the body and turns the world silver, with a
 * thin pale light on its front. You and the weapon in your hand keep their colours (the first-person
 * hand is drawn after this effect; in third person a small space round your body is left out). After a
 * moment the colour flows back. A post effect that reads the world's depth, so the wave lies on the
 * ground and on walls. Only you see it.
 */
public final class SilverMoment {
   private static final Identifier CHAIN = Identifier.fromNamespaceAndPath("astra", "silver_moment");
   private static final Identifier PARAMS = Identifier.fromNamespaceAndPath("astra", "textures/effect/silver_moment_params.png");
   private static final int PX = 8;
   private static DynamicTexture params;
   private static Vec3 at;
   private static long start;
   private static boolean warned;
   /** The frame number the effect ran in (before the hand), so the fallback after the world doesn't run twice. */
   private static int ranFrame = -1;
   private static int frame;
   private static boolean ranForTest;
   /** Game tests: show this moment of the draft's 4.5 s timeline; below 0 = real time. */
   public static double testSeconds = -1.0;

   private SilverMoment() {
   }

   /** Full length in seconds (the draft: 1.9 s out, a hold, 1.3 s back). */
   private static float length() {
      return 4.5F * Effects.silverLength / 100.0F;
   }

   /** Your kill: starts the wave at the victim. */
   public static void trigger(Vec3 victim) {
      if (Effects.silverMoment) {
         start(victim);
      }
   }

   /** Starts it no matter the setting (the settings page's test button, game tests). */
   public static void start(Vec3 victim) {
      at = victim.add(0.0, 0.9, 0.0);
      start = System.nanoTime();
   }

   public static boolean running() {
      return at != null && (System.nanoTime() - start) / 1.0E9 < length();
   }

   public static boolean ranForTest() {
      return ranForTest;
   }

   /** Right before the hand is drawn (the world's depth is still there). */
   public static void beforeHand(GraphicsResourceAllocator pool) {
      if (run(pool, false)) {
         ranFrame = frame;
      }
   }

   /** After the world and the hand: only if the early hook didn't run (no depth then, the hand turns silver too). */
   public static void afterLevel(GraphicsResourceAllocator pool) {
      if (ranFrame != frame) {
         run(pool, true);
      }

      frame++;
   }

   private static float clamp(float x) {
      return Math.max(0.0F, Math.min(1.0F, x));
   }

   private static float ease(float x) {
      x = clamp(x);
      return x * x * (3.0F - 2.0F * x);
   }

   private static boolean run(GraphicsResourceAllocator pool, boolean late) {
      Minecraft mc = Minecraft.getInstance();
      if (at == null || mc.level == null || mc.player == null) {
         return false;
      }

      float k = 4.5F / length();
      float h = (testSeconds >= 0.0 ? (float)testSeconds : (float)((System.nanoTime() - start) / 1.0E9) * k) - 0.05F;
      if (h > 4.5F) {
         at = null;
         return false;
      }

      // The wave: out to 64 blocks in about two seconds, then back towards the body.
      float o = ease(h / 1.9F);
      float r = ease((h - 3.2F) / 1.3F);
      float radius = h < 0.0F ? -2.0F : Math.max(-2.0F, (float)Math.pow(o, 1.6) * 64.0F * (1.0F - r) - r * 1.25F);
      float edge = 0.8F * clamp(h / 0.2F) * (1.0F - r) * (o < 1.0F ? 1.0F : 0.0F) + (r > 0.0F && r < 1.0F ? 0.7F : 0.0F);
      try {
         Camera cam = mc.gameRenderer.getMainCamera();
         Vec3 cp = cam.position();
         Vector3fc fw = cam.forwardVector();
         Vector3fc upv = cam.upVector();
         Vector3fc left = cam.leftVector();
         Vector3f victim = view(at, cp, fw, upv, left);
         Vector3f feet = view(mc.player.position(), cp, fw, upv, left);
         Vector3f head = view(mc.player.getEyePosition(), cp, fw, upv, left);
         float tanY = (float)Math.tan(Math.toRadians(mc.options.fov().get().doubleValue()) / 2.0);
         float aspect = mc.getWindow().getWidth() / (float)Math.max(1, mc.getWindow().getHeight());
         float far = Math.max(256.0F, mc.options.getEffectiveRenderDistance() * 64.0F);
         boolean third = !mc.options.getCameraType().isFirstPerson();
         //#if MC >= 26.1
         //$$ boolean reversed = true;
         //#else
         boolean reversed = false;
         //#endif
         if (params == null) {
            params = com.astra.compat.Gui.dynamicTexture("Astra silver moment", new NativeImage(PX, 1, false));
            mc.getTextureManager().register(PARAMS, params);
         }

         NativeImage img = params.getPixels();
         put(img, 0, pos(victim.x), pos(victim.y));
         put(img, 1, pos(victim.z), (radius + 8.0F) / 128.0F);
         put(img, 2, pos(feet.x), pos(feet.y));
         put(img, 3, pos(feet.z), pos(head.x));
         put(img, 4, pos(head.y), pos(head.z));
         put(img, 5, tanY * aspect / 8.0F, tanY / 8.0F);
         put(img, 6, far / 4096.0F, 0.05F);
         int a = (reversed ? 1 : 0) << 7 | (late ? 1 : 0) << 6;
         com.astra.compat.Gui.setPx(img, 7, 0, a << 24 | byteOf(edge) << 16 | (third ? 255 : 0) << 8);
         params.upload();
         PostChain chain = mc.getShaderManager().getPostChain(CHAIN, LevelTargetBundle.MAIN_TARGETS);
         if (chain == null) {
            return false;
         }

         chain.process(mc.getMainRenderTarget(), pool);
         ranForTest = true;
         return true;
      } catch (RuntimeException e) {
         if (!warned) {
            warned = true;
            AstraClient.LOGGER.warn("Silver Moment failed: {}", e.toString());
         }

         return false;
      }
   }

   /** World point to view space: x right, y up, z towards you (the screen looks down -z). */
   private static Vector3f view(Vec3 p, Vec3 cam, Vector3fc fw, Vector3fc up, Vector3fc left) {
      float dx = (float)(p.x - cam.x);
      float dy = (float)(p.y - cam.y);
      float dz = (float)(p.z - cam.z);
      return new Vector3f(-(dx * left.x() + dy * left.y() + dz * left.z()), dx * up.x() + dy * up.y() + dz * up.z(), -(dx * fw.x() + dy * fw.y() + dz * fw.z()));
   }

   /** A position in [-128, 128] blocks as 0..1. */
   private static float pos(float v) {
      return (v + 128.0F) / 256.0F;
   }

   private static int byteOf(float v) {
      return Math.round(clamp(v) * 255.0F);
   }

   /** Two 16-bit values in one pixel: r,g = first, b,a = second. */
   private static void put(NativeImage img, int x, float v1, float v2) {
      int a = Math.round(clamp(v1) * 65535.0F);
      int b = Math.round(clamp(v2) * 65535.0F);
      int argb = (b & 255) << 24 | (a >> 8 & 255) << 16 | (a & 255) << 8 | (b >> 8 & 255);
      com.astra.compat.Gui.setPx(img, x, 0, argb);
   }
}
