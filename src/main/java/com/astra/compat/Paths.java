package com.astra.compat;

import java.nio.file.Path;

public final class Paths {
   public static final String BUILD = "";

   private Paths() {
   }

   public static String game(String texturePath) {
      return texturePath;
   }

   public static void relocate(Path textures) {
   }
}
