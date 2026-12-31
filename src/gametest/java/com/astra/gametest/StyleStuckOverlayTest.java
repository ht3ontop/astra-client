package com.astra.gametest;

import com.astra.Category;
import com.astra.Variant;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Overlay;

/**
 * ASTRA_ONLY=stylestuck: another mod leaves an overlay of its own up (not Minecraft's loading screen) for good - a
 * player's log showed Apply then never reached Astra's pack. Here a dummy overlay that never clears stays up while
 * inventory styles A, B and Default are applied; each must be in Astra's pack and on the GPU within a few seconds.
 * Then the overlay goes and the open inventory is screenshot. Result: run/stylestuck_result.txt.
 */
final class StyleStuckOverlayTest {
   private static final Path RUN = Path.of("C:/Users/ht3ontop/Claude/medc/run");

   private StyleStuckOverlayTest() {
   }

   /** Like an overlay some mods put up and never take away: draws nothing, doesn't pause. */
   private static final class StuckOverlay extends Overlay {
      @Override
      public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
      }

      @Override
      public boolean isPauseScreen() {
         return false;
      }
   }

   static void run(ClientGameTestContext context) {
      StringBuilder out = new StringBuilder();
      context.waitFor(c -> c.getOverlay() == null, 20 * 300);
      CompletableFuture<Map<Category, List<Variant>>> scan = CompletableFuture.supplyAsync(com.astra.VariantRegistry::reloadNow);
      context.waitFor(c -> scan.isDone(), 20 * 600);
      Map<Category, List<Variant>> vars = scan.join();
      List<Variant> gui = new ArrayList<>();
      for (Variant v : vars.getOrDefault(Category.GUI, List.of())) {
         if (!v.isVanilla() && gui.size() < 2 && (v instanceof Variant.PackVariant || v instanceof Variant.StyleVariant)) {
            gui.add(v);
         }
      }

      int fails = 0;
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("gamemode survival @a");
         context.waitTicks(10);
         Map<Category, String> sel = new EnumMap<>(Category.class);
         for (Category c : Category.values()) {
            sel.put(c, com.astra.AstraConfig.get(c));
         }

         StuckOverlay stuck = new StuckOverlay();
         context.runOnClient(c -> c.setOverlay(stuck));
         List<Variant> steps = new ArrayList<>(gui);
         steps.add(new Variant.Vanilla());
         for (Variant v : steps) {
            @SuppressWarnings("unchecked")
            CompletableFuture<Integer>[] f = new CompletableFuture[1];
            context.runOnClient(c -> {
               sel.put(Category.GUI, v.id);
               f[0] = com.astra.PackBuilder.applyAsync(sel, vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(),
                  com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
            });
            // Apply has to be through within 10 s (a hidden full reload replaces the stuck overlay; wait for it too).
            for (int t = 0; t < 200 && !f[0].isDone(); t++) {
               context.waitTicks(1);
            }

            boolean done = f[0].isDone();
            context.waitFor(c -> !(c.getOverlay() instanceof net.minecraft.client.gui.screens.LoadingOverlay), 20 * 120);
            context.waitTicks(5);
            Path[] fp = new Path[1];
            context.runOnClient(c -> fp[0] = c.getResourcePackDirectory().resolve("astra/assets/minecraft/textures/gui/container/inventory.png"));
            Path file = fp[0];
            String r;
            if (!done) {
               r = "FAIL Apply never went through (still waiting after 10 s)";
            } else if (v.isVanilla()) {
               r = Files.isRegularFile(file) ? "FAIL Default: Astra's pack still has its inventory picture" : "PASS (Astra's inventory picture gone)";
            } else {
               r = StyleApplyAllTest.check(context, Category.GUI, v);
            }

            fails += r.startsWith("FAIL") ? 1 : 0;
            String line = "inventory " + v.name + " with a stuck overlay: " + r;
            System.out.println("[astra-test] stylestuck: " + line);
            out.append(line).append('\n');
            context.runOnClient(c -> {
               if (c.getOverlay() == null) {
                  c.setOverlay(stuck);
               }
            });
         }

         // The overlay goes: the inventory itself with the last style picked before Default.
         if (!gui.isEmpty()) {
            Variant last = gui.get(gui.size() - 1);
            context.runOnClient(c -> {
               c.setOverlay(null);
               sel.put(Category.GUI, last.id);
               com.astra.PackBuilder.applyAsync(sel, vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(),
                  com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
            });
            context.waitTicks(40);
            context.waitFor(c -> c.getOverlay() == null, 20 * 120);
            context.runOnClient(c -> c.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(c.player)));
            context.waitTicks(10);
            context.takeScreenshot("stylestuck-inventory");
            context.runOnClient(c -> c.setScreen(null));
         }

         // Back to the player's own looks.
         context.runOnClient(c -> {
            c.setOverlay(null);
            com.astra.PackBuilder.applyAsync(com.astra.AstraConfig.all(), vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(),
               com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
         });
         context.waitTicks(40);
         context.waitFor(c -> c.getOverlay() == null, 20 * 120);
      } finally {
         String sum = "STYLESTUCK: " + fails + " failed of " + (gui.size() + 1) + " (inventory styles tested: " + gui.size() + ")";
         System.out.println("[astra-test] stylestuck: " + sum);
         out.append(sum).append('\n');
         try {
            Files.writeString(RUN.resolve("stylestuck_result.txt"), out.toString());
         } catch (Exception ignored) {
         }
      }
   }
}
