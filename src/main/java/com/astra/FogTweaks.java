package com.astra;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;

/** Custom Fog: per place (overworld, nether, end, water, lava) your own fog colour and distance. */
public final class FogTweaks {
   public static final String[] PLACES = {"Overworld", "Nether", "End", "Water", "Lava"};

   private FogTweaks() {
   }

   /** Which place the camera is in right now (-1: none of them, e.g. powder snow). */
   public static int place(Camera camera, ClientLevel level) {
      FogType f = camera.getFluidInCamera();
      if (f == FogType.WATER) {
         return 3;
      } else if (f == FogType.LAVA) {
         return 4;
      } else if (f != FogType.NONE || level == null) {
         return -1;
      } else if (level.dimension() == Level.NETHER) {
         return 1;
      } else {
         return level.dimension() == Level.END ? 2 : 0;
      }
   }

   /** -1 = keep the game's colour. */
   public static int colour(Camera camera, ClientLevel level) {
      int i = place(camera, level);
      return Effects.customFog && i >= 0 && Effects.fogOn[i] ? Effects.fogColor[i] : -1;
   }

   /** How much further (above 1) or closer (below 1) the fog starts and ends. */
   public static float distance(Camera camera, ClientLevel level) {
      int i = place(camera, level);
      return Effects.customFog && i >= 0 && Effects.fogOn[i] ? (float)Effects.fogDistance[i] : 1.0F;
   }
}
