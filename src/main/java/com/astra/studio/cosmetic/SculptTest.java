package com.astra.studio.cosmetic;

/** Test hook: the most detail-reduced level Sculpt may use for other players. */
public final class SculptTest {
   private SculptTest() {
   }

   public static void maxLevel(int level) {
      Sculpt.maxLevelForTest = level;
   }
}
