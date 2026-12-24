package com.astra.win;

import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * What is playing on this PC, read from Windows' media sessions (the same ones the volume-key popup
 * shows: Spotify, browsers, ...), plus play/pause/next/previous for one of them.
 *
 * Uses Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager directly through WinRT
 * (JNA calls into combase.dll). No helper program, no script, no internet, no login.
 * The vtable slot numbers below are the method order of the Windows.Media.Control interfaces
 * (slots 0-5 are IUnknown / IInspectable).
 */
public final class WinMedia {
   private static final String MANAGER = "Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager";
   private static final String IID_MANAGER_STATICS = "2050c4ee-11a0-57de-aed7-c97c70338245";
   private static final String IID_STREAM = "0000000c-0000-0000-C000-000000000046";
   private static final long TIMEOUT = 3000L;
   /** Windows.Foundation.DateTime counts 100 ns steps from 1601-01-01, Java millis from 1970-01-01. */
   private static final long EPOCH_DIFF_100NS = 116444736000000000L;

   private static Pointer manager;
   private static volatile boolean failed;

   interface Shcore extends Library {
      int CreateStreamOverRandomAccessStream(Pointer randomAccessStream, Pointer iid, PointerByReference stream);
   }

   private static Shcore shcore;

   /** One media session. {@code thumbnail} is null unless asked for. Times in seconds. */
   public record Session(String app, String title, String artist, String album, String status, double position, double duration,
      long lastUpdatedMillis, boolean current, byte[] thumbnail) {
      public boolean playing() {
         return "Playing".equals(this.status);
      }
   }

   private WinMedia() {
   }

   public static boolean supported() {
      return Com.windows() && !failed;
   }

   private static synchronized Pointer manager() {
      if (manager == null && !failed) {
         try {
            Com.init();
            Pointer statics = Com.factory(MANAGER, IID_MANAGER_STATICS);

            try {
               // RequestAsync
               manager = Com.await(Com.get(statics, 6), TIMEOUT);
            } finally {
               Com.release(statics);
            }
         } catch (Throwable e) {
            // older Windows without media sessions (before Windows 10 1809) or no WinRT: just nothing to show
            failed = true;
            com.astra.AstraClient.LOGGER.info("Windows media sessions not available: {}", e.toString());
         }
      }

      return manager;
   }

   /** Every session Windows knows. {@code thumbnailFor} decides per session whether to read its cover picture. */
   public static List<Session> sessions(java.util.function.Predicate<Session> thumbnailFor) {
      List<Session> out = new ArrayList<>();
      if (!Com.windows()) {
         return out;
      }

      Com.init();
      Pointer mgr = manager();
      if (mgr == null) {
         return out;
      }

      String currentApp = "";
      Pointer current = Com.get(mgr, 6);
      if (current != null) {
         currentApp = Com.string(current, 6);
         Com.release(current);
      }

      // GetSessions -> IVectorView<Session>
      Pointer list = Com.get(mgr, 7);
      if (list == null) {
         return out;
      }

      try {
         int size = Com.int32(list, 7);

         for (int i = 0; i < size; i++) {
            PointerByReference ref = new PointerByReference();
            if (Com.call(list, 6, i, ref) < 0 || ref.getValue() == null) {
               continue;
            }

            Pointer s = ref.getValue();

            try {
               Session read = read(s, currentApp, thumbnailFor);
               if (read != null) {
                  out.add(read);
               }
            } catch (Throwable e) {
               // one odd player shouldn't hide the others
            } finally {
               Com.release(s);
            }
         }
      } finally {
         Com.release(list);
      }

      return out;
   }

   private static Session read(Pointer s, String currentApp, java.util.function.Predicate<Session> thumbnailFor) {
      String app = Com.string(s, 6);
      Pointer props = Com.await(Com.get(s, 7), TIMEOUT);
      if (props == null) {
         return null;
      }

      try {
         String title = Com.string(props, 6);
         String artist = Com.string(props, 9);
         String album = Com.string(props, 10);
         double start = 0.0;
         double end = 0.0;
         double pos = 0.0;
         long updated = 0L;
         Pointer tl = Com.get(s, 8);
         if (tl != null) {
            start = Com.int64(tl, 6) / 1.0E7;
            end = Com.int64(tl, 7) / 1.0E7;
            pos = Com.int64(tl, 10) / 1.0E7;
            long ft = Com.int64(tl, 11);
            updated = ft > EPOCH_DIFF_100NS ? (ft - EPOCH_DIFF_100NS) / 10000L : 0L;
            Com.release(tl);
         }

         String status = "Closed";
         Pointer pb = Com.get(s, 9);
         if (pb != null) {
            int st = Com.int32(pb, 7);
            status = switch (st) {
               case 1 -> "Opened";
               case 2 -> "Changing";
               case 3 -> "Stopped";
               case 4 -> "Playing";
               case 5 -> "Paused";
               default -> "Closed";
            };
            Com.release(pb);
         }

         double dur = end - start;
         double position = pos - start;
         // the position Windows has is from the last update; carry it forward to now while playing
         if ("Playing".equals(status) && updated > 0L) {
            position += Math.max(0L, System.currentTimeMillis() - updated) / 1000.0;
         }

         position = dur > 0.0 ? Math.max(0.0, Math.min(dur, position)) : 0.0;
         Session base = new Session(app, title, artist, album, status, position, dur, updated, app.equals(currentApp), null);
         if (thumbnailFor != null && thumbnailFor.test(base)) {
            byte[] thumb = thumbnail(props);
            if (thumb != null) {
               return new Session(app, title, artist, album, status, position, dur, updated, base.current(), thumb);
            }
         }

         return base;
      } finally {
         Com.release(props);
      }
   }

   /** The raw bytes of the session's cover picture (JPEG or PNG), or null. */
   private static byte[] thumbnail(Pointer props) {
      // get_Thumbnail -> IRandomAccessStreamReference
      Pointer ref = Com.get(props, 15);
      if (ref == null) {
         return null;
      }

      Pointer ras = null;
      Pointer stream = null;

      try {
         // OpenReadAsync -> IRandomAccessStreamWithContentType
         ras = Com.await(Com.get(ref, 6), TIMEOUT);
         if (ras == null) {
            return null;
         }

         synchronized (WinMedia.class) {
            if (shcore == null) {
               shcore = Native.load("shcore", Shcore.class);
            }
         }

         // a classic COM IStream over the WinRT stream, read in blocks with ISequentialStream.Read
         PointerByReference out = new PointerByReference();
         if (shcore.CreateStreamOverRandomAccessStream(ras, Com.guid(IID_STREAM), out) < 0) {
            return null;
         }

         stream = out.getValue();
         ByteArrayOutputStream bytes = new ByteArrayOutputStream();
         Memory buf = new Memory(65536L);
         IntByReference read = new IntByReference();

         while (bytes.size() < 16 * 1024 * 1024) {
            int hr = Com.call(stream, 3, buf, (int)buf.size(), read);
            int n = read.getValue();
            if (hr < 0 || n <= 0) {
               break;
            }

            bytes.write(buf.getByteArray(0L, n), 0, n);
         }

         return bytes.size() > 0 ? bytes.toByteArray() : null;
      } catch (Throwable e) {
         return null;
      } finally {
         Com.release(stream);
         Com.release(ras);
         Com.release(ref);
      }
   }

   /**
    * Play/pause ("toggle"), "next" or "prev" for the session of that app (the first session when the app
    * is empty). Returns whether the player took it.
    */
   public static boolean command(String cmd, String app) {
      if (!Com.windows()) {
         return false;
      }

      Com.init();
      Pointer mgr = manager();
      if (mgr == null) {
         return false;
      }

      int slot = switch (cmd) {
         case "toggle" -> 20;
         case "next" -> 16;
         case "prev" -> 17;
         default -> -1;
      };
      if (slot < 0) {
         return false;
      }

      Pointer list = Com.get(mgr, 7);
      if (list == null) {
         return false;
      }

      try {
         int size = Com.int32(list, 7);

         for (int i = 0; i < size; i++) {
            PointerByReference ref = new PointerByReference();
            if (Com.call(list, 6, i, ref) < 0 || ref.getValue() == null) {
               continue;
            }

            Pointer s = ref.getValue();

            try {
               if (app == null || app.isEmpty() || app.equals(Com.string(s, 6))) {
                  return Com.awaitBool(Com.get(s, slot), TIMEOUT);
               }
            } finally {
               Com.release(s);
            }
         }

         return false;
      } finally {
         Com.release(list);
      }
   }
}
