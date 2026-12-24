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

   public static void filter(int f) {
      WardrobePage.filterForTest(f);
   }

   public static String click(int n) {
      return WardrobePage.clickForTest(n);
   }

   public static java.util.List<String> names() {
      return WardrobePage.namesForTest();
   }

   /** Where the menu is: its nav and whether a module's / slot's own page is open. */
   public static String navState() {
      return MenuShell.nav + (MenuShell.detail ? " detail" : "");
   }
}
