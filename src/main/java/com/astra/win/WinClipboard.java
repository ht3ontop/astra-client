package com.astra.win;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Pictures on the Windows clipboard, read and written with the normal Windows clipboard functions
 * (user32 / kernel32 / shell32 through JNA, in-process, no helper program).
 */
public final class WinClipboard {
   private static final int CF_DIB = 8;
   private static final int CF_HDROP = 15;
   private static final int CF_DIBV5 = 17;
   private static final int GMEM_MOVEABLE = 2;

   interface User32 extends Library {
      boolean OpenClipboard(Pointer owner);

      boolean CloseClipboard();

      boolean EmptyClipboard();

      boolean IsClipboardFormatAvailable(int format);

      Pointer GetClipboardData(int format);

      Pointer SetClipboardData(int format, Pointer data);

      int RegisterClipboardFormatW(WString name);
   }

   interface Kernel32 extends Library {
      Pointer GlobalAlloc(int flags, long bytes);

      Pointer GlobalLock(Pointer mem);

      boolean GlobalUnlock(Pointer mem);

      long GlobalSize(Pointer mem);

      Pointer GlobalFree(Pointer mem);
   }

   interface Shell32 extends Library {
      int DragQueryFileW(Pointer drop, int index, char[] name, int size);
   }

   private static User32 user32;
   private static Kernel32 kernel32;
   private static Shell32 shell32;

   /** What was on the clipboard: a picture (PNG bytes) and / or copied files. */
   public record Content(byte[] png, List<String> files) {
   }

   private WinClipboard() {
   }

   private static synchronized void load() {
      if (user32 == null) {
         user32 = Native.load("user32", User32.class);
         kernel32 = Native.load("kernel32", Kernel32.class);
         shell32 = Native.load("shell32", Shell32.class);
      }
   }

   private static boolean open(Pointer owner) throws InterruptedException {
      // another program may hold the clipboard for a moment
      for (int i = 0; i < 20; i++) {
         if (user32.OpenClipboard(owner)) {
            return true;
         }

         Thread.sleep(25L);
      }

      return false;
   }

   private static byte[] bytes(int format) {
      Pointer h = user32.GetClipboardData(format);
      if (h == null) {
         return null;
      }

      Pointer p = kernel32.GlobalLock(h);
      if (p == null) {
         return null;
      }

      try {
         long size = kernel32.GlobalSize(h);
         return size <= 0L || size > 512L * 1024L * 1024L ? null : p.getByteArray(0L, (int)size);
      } finally {
         kernel32.GlobalUnlock(h);
      }
   }

   /** The game window's own Windows handle (asked from GLFW / SDL, which made the window), or null. */
   public static Pointer gameWindow() {
      try {
         long glfw = net.minecraft.client.Minecraft.getInstance().getWindow().handle();
         //#if MC >= 26.3
         //$$ // 26.3 makes its window with SDL: the window's own properties hold its Windows handle.
         //$$ long hwnd = org.lwjgl.sdl.SDLProperties.SDL_GetPointerProperty(org.lwjgl.sdl.SDLVideo.SDL_GetWindowProperties(glfw), org.lwjgl.sdl.SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER, 0L);
         //#else
         long hwnd = org.lwjgl.glfw.GLFWNativeWin32.glfwGetWin32Window(glfw);
         //#endif
         return hwnd == 0L ? null : new Pointer(hwnd);
      } catch (Throwable e) {
         return null;
      }
   }

   /** Reads the clipboard: a picture as PNG bytes (null if none) and the paths of copied files. */
   public static Content read() throws Exception {
      load();
      if (!open(null)) {
         throw new IllegalStateException("the clipboard is busy");
      }

      byte[] png = null;
      List<String> files = new ArrayList<>();

      try {
         int pngFormat = user32.RegisterClipboardFormatW(new WString("PNG"));
         if (pngFormat != 0 && user32.IsClipboardFormatAvailable(pngFormat)) {
            byte[] b = bytes(pngFormat);
            if (b != null && ImageIO.read(new ByteArrayInputStream(b)) != null) {
               png = b;
            }
         }

         if (png == null) {
            for (int format : new int[]{CF_DIBV5, CF_DIB}) {
               if (user32.IsClipboardFormatAvailable(format)) {
                  byte[] dib = bytes(format);
                  BufferedImage img = dib == null ? null : fromDib(dib);
                  if (img != null) {
                     ByteArrayOutputStream out = new ByteArrayOutputStream();
                     ImageIO.write(img, "png", out);
                     png = out.toByteArray();
                     break;
                  }
               }
            }
         }

         if (user32.IsClipboardFormatAvailable(CF_HDROP)) {
            Pointer drop = user32.GetClipboardData(CF_HDROP);
            if (drop != null) {
               int n = shell32.DragQueryFileW(drop, -1, null, 0);

               for (int i = 0; i < Math.min(n, 64); i++) {
                  char[] name = new char[1024];
                  int len = shell32.DragQueryFileW(drop, i, name, name.length);
                  if (len > 0) {
                     files.add(new String(name, 0, Math.min(len, name.length)));
                  }
               }
            }
         }
      } finally {
         user32.CloseClipboard();
      }

      return new Content(png, files);
   }

   /** Puts a picture on the clipboard (as a bitmap for every program, and as PNG for those that take it). */
   public static boolean write(BufferedImage img, byte[] png, Pointer owner) throws Exception {
      load();
      byte[] dib = toDib(img);
      if (!open(owner)) {
         return false;
      }

      try {
         if (!user32.EmptyClipboard()) {
            return false;
         }

         boolean ok = put(CF_DIB, dib);
         int pngFormat = user32.RegisterClipboardFormatW(new WString("PNG"));
         if (png != null && pngFormat != 0) {
            put(pngFormat, png);
         }

         return ok;
      } finally {
         user32.CloseClipboard();
      }
   }

   private static boolean put(int format, byte[] data) {
      Pointer h = kernel32.GlobalAlloc(GMEM_MOVEABLE, data.length);
      if (h == null) {
         return false;
      }

      Pointer p = kernel32.GlobalLock(h);
      if (p == null) {
         kernel32.GlobalFree(h);
         return false;
      }

      p.write(0L, data, 0, data.length);
      kernel32.GlobalUnlock(h);
      if (user32.SetClipboardData(format, h) == null) {
         kernel32.GlobalFree(h);
         return false;
      }

      // the clipboard owns the memory now
      return true;
   }

   /** A 32-bit bottom-up DIB (BITMAPINFOHEADER + BGRA pixels). */
   static byte[] toDib(BufferedImage img) {
      int w = img.getWidth();
      int h = img.getHeight();
      ByteBuffer b = ByteBuffer.allocate(40 + w * h * 4).order(ByteOrder.LITTLE_ENDIAN);
      b.putInt(40).putInt(w).putInt(h).putShort((short)1).putShort((short)32).putInt(0).putInt(w * h * 4).putInt(2835).putInt(2835).putInt(0).putInt(0);

      for (int y = h - 1; y >= 0; y--) {
         for (int x = 0; x < w; x++) {
            int argb = img.getRGB(x, y);
            b.put((byte)argb).put((byte)(argb >> 8)).put((byte)(argb >> 16)).put((byte)(argb >>> 24));
         }
      }

      return b.array();
   }

   /** Reads a packed DIB (24 or 32 bits per pixel, plain or with bit masks). */
   static BufferedImage fromDib(byte[] dib) {
      if (dib.length < 40) {
         return null;
      }

      ByteBuffer b = ByteBuffer.wrap(dib).order(ByteOrder.LITTLE_ENDIAN);
      int headerSize = b.getInt(0);
      int w = b.getInt(4);
      int rawH = b.getInt(8);
      int bits = b.getShort(14) & 0xFFFF;
      int compression = b.getInt(16);
      int colorsUsed = b.getInt(32);
      boolean topDown = rawH < 0;
      int h = Math.abs(rawH);
      if (w <= 0 || h <= 0 || (long)w * h > 100_000_000L || bits != 24 && bits != 32 || compression != 0 && compression != 3 && compression != 6) {
         return null;
      }

      int rMask = 0x00FF0000;
      int gMask = 0x0000FF00;
      int bMask = 0x000000FF;
      int aMask = 0;
      int offset = headerSize;
      if (compression == 3 || compression == 6) {
         if (headerSize == 40) {
            rMask = b.getInt(40);
            gMask = b.getInt(44);
            bMask = b.getInt(48);
            offset += compression == 6 ? 16 : 12;
            if (compression == 6) {
               aMask = b.getInt(52);
            }
         } else {
            rMask = b.getInt(40);
            gMask = b.getInt(44);
            bMask = b.getInt(48);
            aMask = b.getInt(52);
         }
      }

      offset += colorsUsed * 4;
      int stride = (w * bits + 31) / 32 * 4;
      if (offset + (long)stride * h > dib.length) {
         return null;
      }

      BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
      boolean anyAlpha = false;
      int[] row = new int[w];

      for (int y = 0; y < h; y++) {
         int src = offset + (topDown ? y : h - 1 - y) * stride;

         for (int x = 0; x < w; x++) {
            int argb;
            if (bits == 24) {
               int i = src + x * 3;
               argb = 0xFF000000 | (dib[i + 2] & 0xFF) << 16 | (dib[i + 1] & 0xFF) << 8 | dib[i] & 0xFF;
            } else {
               int v = b.getInt(src + x * 4);
               int a = aMask != 0 ? channel(v, aMask) : bits == 32 && compression == 0 ? v >>> 24 : 255;
               if (a != 0) {
                  anyAlpha = true;
               }

               argb = a << 24 | channel(v, rMask) << 16 | channel(v, gMask) << 8 | channel(v, bMask);
            }

            row[x] = argb;
         }

         img.setRGB(0, y, w, 1, row, 0, w);
      }

      if (bits == 32 && !anyAlpha) {
         // many programs leave the alpha byte at 0 for plain pictures: show them opaque
         for (int y = 0; y < h; y++) {
            img.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
               row[x] |= 0xFF000000;
            }

            img.setRGB(0, y, w, 1, row, 0, w);
         }
      }

      return img;
   }

   private static int channel(int v, int mask) {
      if (mask == 0) {
         return 0;
      }

      int shift = Integer.numberOfTrailingZeros(mask);
      int max = mask >>> shift;
      int c = (v & mask) >>> shift;
      return max == 255 ? c : Math.round(c * 255.0F / max);
   }
}
