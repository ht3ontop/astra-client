package com.astra.gui;

/** Low Memory Mode: frees the pictures of the menu panels in this package. */
public final class GuiMemory {
   private GuiMemory() {
   }

   public static void free() {
      CrystalPreview.freeMemory();
      CustomLooksPanel.freeMemory();
      AccountPanel.freeMemory();
   }
}
