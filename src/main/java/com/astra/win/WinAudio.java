package com.astra.win;

import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import java.util.Locale;

/**
 * The volume of one program in the Windows volume mixer (only that program, not the game), through
 * Windows' Core Audio COM interfaces (JNA, in-process). Used by the music widget's volume wheel.
 */
public final class WinAudio {
   private static final String CLSID_ENUMERATOR = "BCDE0395-E52F-467C-8E3D-C4579291692E";
   private static final String IID_ENUMERATOR = "A95664D2-9614-4F35-A746-DE8DB63617E6";
   private static final String IID_SESSION_MANAGER2 = "77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F";
   private static final String IID_SESSION_CONTROL2 = "bfb7ff88-7239-4fc9-8fa2-07c950be9c6d";
   private static final String IID_SIMPLE_VOLUME = "87CE5498-68D6-44E5-9215-6DA47EF883D8";

   private WinAudio() {
   }

   /** Names from the media app id: "Spotify.exe" -> Spotify, "SpotifyAB.SpotifyMusic_x!Spotify" -> SpotifyAB... / Spotify. */
   static String[] names(String app) {
      String a = app == null ? "" : app;
      String extra = "";
      int bang = a.indexOf('!');
      if (bang >= 0) {
         extra = a.substring(bang + 1);
         a = a.substring(0, bang);
      }

      if (a.toLowerCase(Locale.ROOT).endsWith(".exe")) {
         a = a.substring(0, a.length() - 4);
      }

      return new String[]{a, extra};
   }

   static boolean matches(String process, String[] names) {
      String p = process.toLowerCase(Locale.ROOT);
      for (String n : names) {
         if (n.isEmpty()) {
            continue;
         }

         String l = n.toLowerCase(Locale.ROOT);
         if (l.equals(p) || p.length() >= 4 && l.contains(p)) {
            return true;
         }
      }

      return false;
   }

   private static String processName(int pid) {
      return ProcessHandle.of(pid).flatMap(h -> h.info().command()).map(c -> {
         String f = c.replace('\\', '/');
         f = f.substring(f.lastIndexOf('/') + 1);
         return f.toLowerCase(Locale.ROOT).endsWith(".exe") ? f.substring(0, f.length() - 4) : f;
      }).orElse("");
   }

   /**
    * Changes the volume of every sound session of that app by {@code delta} (in 5 % steps; 0 = just read).
    * Returns the new level 0..1, or -1 when the app makes no sound right now.
    */
   public static float change(String app, float delta) {
      if (!Com.windows()) {
         return -1.0F;
      }

      Com.init();
      String[] names = names(app);
      Pointer en = null;
      Pointer dev = null;
      Pointer mgr = null;
      Pointer sessions = null;
      float result = -1.0F;

      try {
         en = Com.createInstance(CLSID_ENUMERATOR, IID_ENUMERATOR);
         // GetDefaultAudioEndpoint(eRender, eMultimedia)
         dev = Com.get(en, 4, 0, 1);
         if (dev == null) {
            return -1.0F;
         }

         // IMMDevice.Activate(IAudioSessionManager2, CLSCTX_ALL)
         mgr = Com.get(dev, 3, Com.guid(IID_SESSION_MANAGER2), 23, Pointer.NULL);
         if (mgr == null) {
            return -1.0F;
         }

         sessions = Com.get(mgr, 5);
         if (sessions == null) {
            return -1.0F;
         }

         int count = Com.int32(sessions, 3);
         Memory noContext = Com.guid("00000000-0000-0000-0000-000000000000");

         for (int i = 0; i < count; i++) {
            Pointer control = Com.get(sessions, 4, i);
            if (control == null) {
               continue;
            }

            Pointer c2 = Com.query(control, IID_SESSION_CONTROL2);
            Pointer vol = null;

            try {
               if (c2 == null) {
                  continue;
               }

               IntByReference pid = new IntByReference();
               if (Com.call(c2, 14, pid) < 0 || pid.getValue() == 0) {
                  continue;
               }

               if (!matches(processName(pid.getValue()), names)) {
                  continue;
               }

               vol = Com.query(control, IID_SIMPLE_VOLUME);
               if (vol == null) {
                  continue;
               }

               // GetMasterVolume(float*)
               Memory cur = new Memory(4L);
               if (Com.call(vol, 4, cur) < 0) {
                  continue;
               }

               float next = cur.getFloat(0L);
               if (delta != 0.0F) {
                  next = (float)(Math.round((next + delta) * 20.0) / 20.0);
                  next = Math.max(0.0F, Math.min(1.0F, next));
                  // SetMasterVolume(float, LPCGUID)
                  Com.call(vol, 3, next, noContext);
               }

               result = Math.max(result, next);
            } finally {
               Com.release(vol);
               Com.release(c2);
               Com.release(control);
            }
         }
      } catch (Throwable e) {
         com.astra.AstraClient.LOGGER.debug("App volume failed: {}", e.toString());
      } finally {
         Com.release(sessions);
         Com.release(mgr);
         Com.release(dev);
         Com.release(en);
      }

      return result;
   }
}
