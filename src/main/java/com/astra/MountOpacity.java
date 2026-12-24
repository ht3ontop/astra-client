package com.astra;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** Mount Opacity: the horse, camel, pig or strider you ride is drawn see-through, so it doesn't block your view. */
public final class MountOpacity {
   private static final Set<Object> MINE = Collections.newSetFromMap(new WeakHashMap<>());

   private MountOpacity() {
   }

   public static void mark(Object state, boolean mine) {
      if (mine) {
         MINE.add(state);
      } else if (!MINE.isEmpty()) {
         MINE.remove(state);
      }
   }

   /** True = draw this state with the mount opacity. */
   public static boolean seeThrough(Object state) {
      return Effects.mountOpacity && MINE.contains(state);
   }
}
