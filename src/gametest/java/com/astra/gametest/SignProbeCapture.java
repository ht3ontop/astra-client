package com.astra.gametest;

import net.minecraft.client.Minecraft;

/** What the open sign editor holds right now (what goes back to the server when it closes). */
final class SignProbeCapture {
   private SignProbeCapture() {
   }

   static String[] lines(Minecraft client) {
      if (!(client.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen s)) {
         return new String[]{"(no sign editor: " + client.screen + ")"};
      }
      return ((com.astra.mixin.SignEditAccessor)s).astra$messages();
   }
}
