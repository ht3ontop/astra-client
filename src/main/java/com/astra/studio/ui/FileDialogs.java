package com.astra.studio.ui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class FileDialogs {
   private static final AtomicBoolean DIALOG_OPEN = new AtomicBoolean();

   public static void openFolder(Path dir) {
      Util.getPlatform().openPath(dir);
   }

   public static void chooseImages(String title, String filterName, Consumer<List<Path>> onChosen) {
      chooseFiles(title, filterName, List.of("png", "jpg", "jpeg"), onChosen);
   }

   public static void chooseFiles(String title, String filterName, List<String> extensions, Consumer<List<Path>> onChosen) {
      Minecraft client = Minecraft.getInstance();
      if (DIALOG_OPEN.compareAndSet(false, true)) {
         Thread t = new Thread(() -> {
            String result;
            try {
               MemoryStack stack = MemoryStack.stackPush();

               try {
                  PointerBuffer filters = stack.mallocPointer(extensions.size());

                  for (String ext : extensions) {
                     filters.put(stack.UTF8("*." + ext));
                  }

                  filters.flip();
                  result = TinyFileDialogs.tinyfd_openFileDialog(title, "", filters, filterName, true);
               } catch (Throwable var15) {
                  if (stack != null) {
                     try {
                        stack.close();
                     } catch (Throwable var14) {
                        var15.addSuppressed(var14);
                     }
                  }

                  throw var15;
               }

               if (stack != null) {
                  stack.close();
               }
            } finally {
               DIALOG_OPEN.set(false);
            }

            if (result != null && !result.isBlank()) {
               List<Path> paths = new ArrayList<>();

               for (String p : result.split("\\|")) {
                  paths.add(Path.of(p));
               }

               client.execute(() -> onChosen.accept(paths));
            }
         }, "Astra file dialog");
         t.setDaemon(true);
         t.start();
      }
   }

   private FileDialogs() {
   }
}
