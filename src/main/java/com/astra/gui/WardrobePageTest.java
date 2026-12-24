package com.astra.gui;

/** For the game test: picks a Wardrobe tab. */
public final class WardrobePageTest {
   private WardrobePageTest() {
   }

   public static void tab(String name) {
      WardrobePage.tabForTest(name);
   }

   public static int scroll(int n) {
      return WardrobePage.scrollForTest(n);
   }

   public static int scrollNow() {
      return WardrobePage.scrollNowForTest();
   }
}
