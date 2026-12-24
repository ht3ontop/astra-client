package com.astra.win;

import com.sun.jna.Function;
import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.WString;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import java.util.Locale;

/**
 * Small helpers for calling Windows COM / WinRT objects straight from Java, through the JNA that ships
 * with Minecraft. Nothing is started, written or downloaded: these are plain in-process calls into
 * Windows' own system libraries (combase.dll, ole32.dll).
 *
 * A COM object is a pointer to a table of function pointers; {@link #call} calls entry {@code index}
 * of that table with the object itself as the first argument (the standard COM calling convention).
 */
public final class Com {
   public static final String IID_IASYNC_INFO = "00000036-0000-0000-C000-000000000046";
   private static final ThreadLocal<Boolean> READY = new ThreadLocal<>();

   interface Combase extends Library {
      int RoInitialize(int initType);

      int RoGetActivationFactory(Pointer classId, Pointer iid, PointerByReference factory);

      int WindowsCreateString(WString text, int length, PointerByReference string);

      int WindowsDeleteString(Pointer string);

      Pointer WindowsGetStringRawBuffer(Pointer string, IntByReference length);
   }

   interface Ole32 extends Library {
      int CoCreateInstance(Pointer clsid, Pointer outer, int context, Pointer iid, PointerByReference object);
   }

   private static Combase combase;
   private static Ole32 ole32;

   private Com() {
   }

   public static boolean windows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
   }

   static synchronized Combase combase() {
      if (combase == null) {
         combase = Native.load("combase", Combase.class);
      }

      return combase;
   }

   static synchronized Ole32 ole32() {
      if (ole32 == null) {
         ole32 = Native.load("ole32", Ole32.class);
      }

      return ole32;
   }

   /** Joins this thread to Windows' multi-threaded COM apartment (once per thread). */
   public static void init() {
      if (READY.get() == null) {
         int hr = combase().RoInitialize(1);
         // S_OK, S_FALSE (already) and RPC_E_CHANGED_MODE (already set up differently) are all usable
         if (hr < 0 && hr != 0x80010106) {
            throw new IllegalStateException("RoInitialize failed: " + hex(hr));
         }

         READY.set(Boolean.TRUE);
      }
   }

   public static String hex(int hr) {
      return "0x" + Integer.toHexString(hr).toUpperCase(Locale.ROOT);
   }

   static void check(int hr, String what) {
      if (hr < 0) {
         throw new IllegalStateException(what + " failed: " + hex(hr));
      }
   }

   /** A GUID like "00000036-0000-0000-C000-000000000046" in its 16-byte memory layout. */
   public static Memory guid(String s) {
      String h = s.replace("-", "");
      Memory m = new Memory(16);
      m.setInt(0, (int)Long.parseLong(h.substring(0, 8), 16));
      m.setShort(4, (short)Integer.parseInt(h.substring(8, 12), 16));
      m.setShort(6, (short)Integer.parseInt(h.substring(12, 16), 16));

      for (int i = 0; i < 8; i++) {
         m.setByte(8 + i, (byte)Integer.parseInt(h.substring(16 + i * 2, 18 + i * 2), 16));
      }

      return m;
   }

   /** Calls entry {@code index} of the object's function table; returns the HRESULT. */
   public static int call(Pointer obj, int index, Object... args) {
      Pointer table = obj.getPointer(0L);
      Function f = Function.getFunction(table.getPointer((long)index * Native.POINTER_SIZE));
      Object[] all = new Object[args.length + 1];
      all[0] = obj;
      System.arraycopy(args, 0, all, 1, args.length);
      return f.invokeInt(all);
   }

   /** Calls a method that hands back one object; null when it fails or gives nothing. */
   public static Pointer get(Pointer obj, int index, Object... args) {
      PointerByReference out = new PointerByReference();
      Object[] all = new Object[args.length + 1];
      System.arraycopy(args, 0, all, 0, args.length);
      all[args.length] = out;
      int hr = call(obj, index, all);
      return hr < 0 ? null : out.getValue();
   }

   public static Pointer query(Pointer obj, String iid) {
      return get(obj, 0, guid(iid));
   }

   public static void release(Pointer obj) {
      if (obj != null) {
         call(obj, 2);
      }
   }

   public static Pointer createInstance(String clsid, String iid) {
      PointerByReference out = new PointerByReference();
      // CLSCTX_ALL
      check(ole32().CoCreateInstance(guid(clsid), null, 23, guid(iid), out), "CoCreateInstance");
      return out.getValue();
   }

   public static Pointer hstring(String s) {
      PointerByReference out = new PointerByReference();
      check(combase().WindowsCreateString(new WString(s), s.length(), out), "WindowsCreateString");
      return out.getValue();
   }

   /** Reads a WinRT string and frees it. */
   public static String takeString(Pointer h) {
      if (h == null) {
         return "";
      }

      try {
         IntByReference len = new IntByReference();
         Pointer raw = combase().WindowsGetStringRawBuffer(h, len);
         return raw == null || len.getValue() <= 0 ? "" : new String(raw.getCharArray(0L, len.getValue()));
      } finally {
         combase().WindowsDeleteString(h);
      }
   }

   /** Calls a string property getter (an HSTRING out-parameter). */
   public static String string(Pointer obj, int index) {
      PointerByReference out = new PointerByReference();
      return call(obj, index, out) < 0 ? "" : takeString(out.getValue());
   }

   public static long int64(Pointer obj, int index) {
      Memory m = new Memory(8);
      m.setLong(0L, 0L);
      return call(obj, index, m) < 0 ? 0L : m.getLong(0L);
   }

   public static int int32(Pointer obj, int index) {
      IntByReference out = new IntByReference();
      return call(obj, index, out) < 0 ? -1 : out.getValue();
   }

   public static Pointer factory(String runtimeClass, String iid) {
      Pointer name = hstring(runtimeClass);

      try {
         PointerByReference out = new PointerByReference();
         check(combase().RoGetActivationFactory(name, guid(iid), out), "RoGetActivationFactory " + runtimeClass);
         return out.getValue();
      } finally {
         combase().WindowsDeleteString(name);
      }
   }

   /**
    * Waits for a WinRT IAsyncOperation and returns its result object (null on failure or timeout).
    * Releases the operation.
    */
   public static Pointer await(Pointer op, long timeoutMillis) {
      if (op == null) {
         return null;
      }

      Pointer info = query(op, IID_IASYNC_INFO);

      try {
         if (info == null) {
            return null;
         }

         long end = System.currentTimeMillis() + timeoutMillis;

         while (true) {
            // IAsyncInfo.get_Status: 0 started, 1 completed, 2 canceled, 3 error
            int status = int32(info, 7);
            if (status == 1) {
               // IAsyncOperation<T>.GetResults
               return get(op, 8);
            }

            if (status != 0 || System.currentTimeMillis() > end) {
               if (status == 0) {
                  call(info, 9);
               }

               return null;
            }

            try {
               Thread.sleep(3L);
            } catch (InterruptedException e) {
               Thread.currentThread().interrupt();
               return null;
            }
         }
      } finally {
         release(info);
         release(op);
      }
   }

   /** Like {@link #await} for an IAsyncOperation&lt;bool&gt;: true when it finished and said yes. */
   public static boolean awaitBool(Pointer op, long timeoutMillis) {
      if (op == null) {
         return false;
      }

      Pointer info = query(op, IID_IASYNC_INFO);

      try {
         if (info == null) {
            return false;
         }

         long end = System.currentTimeMillis() + timeoutMillis;

         while (true) {
            int status = int32(info, 7);
            if (status == 1) {
               IntByReference b = new IntByReference();
               return call(op, 8, b) >= 0 && (b.getValue() & 0xFF) != 0;
            }

            if (status != 0 || System.currentTimeMillis() > end) {
               return false;
            }

            try {
               Thread.sleep(3L);
            } catch (InterruptedException e) {
               Thread.currentThread().interrupt();
               return false;
            }
         }
      } finally {
         release(info);
         release(op);
      }
   }
}
