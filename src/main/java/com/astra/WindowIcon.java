package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
//#if MC < 26.3
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
//#endif
import org.lwjgl.system.MemoryUtil;

/**
 * The game window (and taskbar) shows the Astra "A" instead of the grass block - just the letter, see-through
 * (assets/astra/window, tools/logo/make_a_badges.py). Its colour is your rank (Owner, Administrator, Bug Hunter,
 * Media, Astra+ "A+"), gold for a premium account without a rank, else purple. Changes with the account and rank.
 */
public final class WindowIcon {
   private static final int[] SIZES = {16, 32, 48, 64, 128};
   private static String shownFor;

   private WindowIcon() {
   }

   public static void apply() {
      // macOS takes the icon from the app bundle and ignores this call.
      //#if MC >= 26.3
      //$$ if ("macOS".equals(org.lwjgl.sdl.SDLPlatform.SDL_GetPlatform())) {
      //#else
      if (GLFW.glfwGetPlatform() == GLFW.GLFW_PLATFORM_COCOA) {
      //#endif
         return;
      }

      String kind = kind();
      shownFor = key(kind);
      if (!Effects.windowLogo) {
         vanilla();
         return;
      }

      try (InputStream in = WindowIcon.class.getResourceAsStream("/assets/astra/window/" + kind + ".png")) {
         if (in == null) {
            return;
         }

         NativeImage img = NativeImage.read(in);
         //#if MC >= 26.3
         //$$ // 26.3 uses SDL: one surface per size, the biggest is the icon and the others its alternatives.
         //$$ ByteBuffer[] pixels = new ByteBuffer[SIZES.length];
         //$$ org.lwjgl.sdl.SDL_Surface[] surfaces = new org.lwjgl.sdl.SDL_Surface[SIZES.length];
         //$$ try {
         //$$    for (int i = 0; i < SIZES.length; i++) {
         //$$       int s = SIZES[i];
         //$$       pixels[i] = scaled(img, s);
         //$$       // 376840196 = SDL_PIXELFORMAT_ABGR8888 (RGBA bytes), the format Minecraft uses for its icon
         //$$       surfaces[i] = org.lwjgl.sdl.SDLSurface.SDL_CreateSurfaceFrom(s, s, 376840196, pixels[i], s * 4);
         //$$    }
         //$$
         //$$    org.lwjgl.sdl.SDL_Surface main = surfaces[SIZES.length - 1];
         //$$    for (int i = 0; i < SIZES.length - 1; i++) {
         //$$       org.lwjgl.sdl.SDLSurface.SDL_AddSurfaceAlternateImage(main, surfaces[i]);
         //$$    }
         //$$
         //$$    org.lwjgl.sdl.SDLVideo.SDL_SetWindowIcon(Minecraft.getInstance().getWindow().handle(), main);
         //$$ } finally {
         //$$    for (org.lwjgl.sdl.SDL_Surface surface : surfaces) {
         //$$       if (surface != null) {
         //$$          org.lwjgl.sdl.SDLSurface.SDL_DestroySurface(surface);
         //$$       }
         //$$    }
         //$$
         //$$    for (ByteBuffer b : pixels) {
         //$$       if (b != null) {
         //$$          MemoryUtil.memFree(b);
         //$$       }
         //$$    }
         //$$
         //$$    img.close();
         //$$ }
         //#else
         GLFWImage.Buffer icons = GLFWImage.malloc(SIZES.length);
         ByteBuffer[] pixels = new ByteBuffer[SIZES.length];
         try {
            for (int i = 0; i < SIZES.length; i++) {
               int s = SIZES[i];
               pixels[i] = scaled(img, s);
               icons.position(i);
               icons.width(s);
               icons.height(s);
               icons.pixels(pixels[i]);
            }

            icons.position(0);
            GLFW.glfwSetWindowIcon(Minecraft.getInstance().getWindow().handle(), icons);
         } finally {
            icons.free();
            for (ByteBuffer b : pixels) {
               if (b != null) {
                  MemoryUtil.memFree(b);
               }
            }

            img.close();
         }
         //#endif
      } catch (Exception e) {
         AstraClient.LOGGER.info("Couldn't set the window icon: {}", e.toString());
      }
   }

   /**
    * A premium account logs in with a real Microsoft token (a long signed JWT); offline accounts
    * have a dummy token like "0".
    */
   public static boolean premium() {
      String token = Minecraft.getInstance().getUser().getAccessToken();
      return token != null && token.length() > 100 && token.chars().filter(c -> c == '.').count() == 2;
   }

   /** Which icon: the rank wins, then Astra+, then a premium account (gold), else the purple A. */
   public static String kind() {
      if (Vip.owner()) {
         return "owner";
      }

      if (Vip.admin()) {
         return "admin";
      }

      PlayerRanks.Rank rank = PlayerRanks.mine();
      if (rank != null) {
         return switch (rank) {
            case OWNER -> "owner";
            case ADMIN -> "admin";
            case BUG_HUNTER -> "bughunter";
            case MEDIA -> "media";
         };
      }

      if (Vip.active()) {
         return "vip";
      }

      return premium() ? "premium" : "normal";
   }

   private static String key(String kind) {
      return Minecraft.getInstance().getUser().getName() + "|" + (Effects.windowLogo ? kind : "minecraft");
   }

   /** Minecraft's own grass block icon again (Settings › Taskbar icon: Minecraft). */
   private static void vanilla() {
      try {
         Minecraft mc = Minecraft.getInstance();
         mc.getWindow().setIcon(mc.getVanillaPackResources(), net.minecraft.SharedConstants.getCurrentVersion().stable() ? com.mojang.blaze3d.platform.IconSet.RELEASE : com.mojang.blaze3d.platform.IconSet.SNAPSHOT);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't set the Minecraft icon: {}", e.toString());
      }
   }

   /** Game test: what the window shows ("minecraft" or the Astra kind). */
   public static String shownForTest() {
      return shownFor;
   }

   private static int ticks;

   /** Every client tick (checked once a second): a new account or a rank that arrived changes the icon. */
   public static void tick(Minecraft mc) {
      if (shownFor != null && ++ticks % 20 == 0 && !shownFor.equals(key(kind()))) {
         apply();
      }
   }

   /** RGBA pixels at size s, each one the average of the source pixels it covers (smooth when shrinking). */
   private static ByteBuffer scaled(NativeImage img, int s) {
      int w = img.getWidth();
      int h = img.getHeight();
      ByteBuffer buf = MemoryUtil.memAlloc(s * s * 4);
      for (int y = 0; y < s; y++) {
         for (int x = 0; x < s; x++) {
            int x0 = x * w / s;
            int x1 = Math.max(x0 + 1, (x + 1) * w / s);
            int y0 = y * h / s;
            int y1 = Math.max(y0 + 1, (y + 1) * h / s);
            long r = 0;
            long g = 0;
            long b = 0;
            long a = 0;
            int n = 0;
            for (int yy = y0; yy < y1; yy++) {
               for (int xx = x0; xx < x1; xx++) {
                  int c = com.astra.compat.Gui.px(img, xx, yy);
                  int ca = c >>> 24;
                  r += (c >> 16 & 255) * ca;
                  g += (c >> 8 & 255) * ca;
                  b += (c & 255) * ca;
                  a += ca;
                  n++;
               }
            }

            int i = (y * s + x) * 4;
            buf.put(i, (byte)(a == 0 ? 0 : r / a));
            buf.put(i + 1, (byte)(a == 0 ? 0 : g / a));
            buf.put(i + 2, (byte)(a == 0 ? 0 : b / a));
            buf.put(i + 3, (byte)(a / n));
         }
      }

      return buf;
   }
}
