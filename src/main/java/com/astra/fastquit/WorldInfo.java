package com.astra.fastquit;

/** A world that is saving in the background (FastQuit port). */
public class WorldInfo {
   public boolean deleted = false;
   private final long startedSaving = System.currentTimeMillis();

   public String getTimeSaving() {
      long sec = Math.round((double) (System.currentTimeMillis() - this.startedSaving) / 1000.0);
      return sec < 60L ? sec + "s" : sec / 60L + "min " + sec % 60L + "s";
   }
}
