package com.astra;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Finishes file changes that Windows can't do while Minecraft runs, because the game still has the
 * files open: putting a downloaded Astra / add-on update in place of the old jar, or renaming mods to
 * "*.disabled". Started by {@link AfterExit} with the game's own Java; it waits until the game has
 * closed, does the moves / deletes given on its command line, and ends.
 *
 * Only uses java.base (no Minecraft, no other Astra class), so it runs from a copy of this one class
 * file. Arguments: {@code <game pid> (move <from> <to> | delete <file>)...}
 */
public final class FileSwapper {
   private FileSwapper() {
   }

   public static void main(String[] args) throws Exception {
      if (args.length < 1) {
         return;
      }

      long pid = Long.parseLong(args[0]);
      java.util.Optional<ProcessHandle> game = ProcessHandle.of(pid);
      if (game.isPresent()) {
         try {
            game.get().onExit().get();
         } catch (Exception e) {
            return;
         }
      }

      // Windows may still hold the files for a moment after the game ended: each step is tried for 20 s
      for (int i = 1; i + 1 < args.length; ) {
         String op = args[i];
         if ("move".equals(op) && i + 2 < args.length) {
            Path from = Path.of(args[i + 1]);
            Path to = Path.of(args[i + 2]);
            retry(from, to);
            i += 3;
         } else if ("delete".equals(op)) {
            // a file that won't go away stops the rest (an update must not end up next to the old jar)
            if (!retry(Path.of(args[i + 1]), null)) {
               return;
            }

            i += 2;
         } else {
            break;
         }
      }
   }

   private static boolean retry(Path from, Path to) throws InterruptedException {
      for (int attempt = 0; attempt < 40; attempt++) {
         try {
            if (to == null) {
               Files.deleteIfExists(from);
            } else if (Files.exists(from)) {
               Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
            }

            return true;
         } catch (Exception e) {
            Thread.sleep(500L);
         }
      }

      return false;
   }
}
