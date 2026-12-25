package com.astra.gametest;

import com.astra.Cosmetics;
import com.astra.PrestigeCosmetics;
import com.astra.gui.AstraScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;

/**
 * ASTRA_ONLY=prestige: the six prestige cosmetics (Eclipse Wings, Gravity Aura, Silk Aura, Void Greatsword, Crown of
 * Blades, Kintsugi Mask) worn in third person from the back, front and side at a few fixed animation times, then
 * their Wardrobe cards.
 */
final class PrestigeTest {
   private PrestigeTest() {
   }

   private static final Object[][] ITEMS = {
      {"wings", 9930, "eclipse", "Wings", "Eclipse", new double[]{0.0, 4.0}},
      {"aura", 9931, "gravity", "Aura", "Gravity", new double[]{3.0, 6.5, 11.0}},
      {"aura", 9932, "silk", "Aura", "Silk", new double[]{3.0, 17.0}},
      {"back", 9933, "sword", "Back", "Void", new double[]{0.5, 3.1}},
      {"hat", 9934, "crown", "Head", "Blades", new double[]{0.0, 2.0}},
      {"face", 9935, "mask", "Face", "Kintsugi", new double[]{0.5, 2.4}}
   };
   private static final String[] KINDS = {"cape", "wings", "aura", "back", "hat", "face"};

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         int fov = context.computeOnClient(client -> client.options.fov().get());
         for (Object[] it : ITEMS) {
            String kind = (String)it[0];
            int id = (Integer)it[1];
            String name = (String)it[2];
            boolean head = kind.equals("hat") || kind.equals("face");
            context.runOnClient(client -> {
               for (String k : KINDS) {
                  Cosmetics.pick(k, 0);
               }

               Cosmetics.pick(kind, id);
               client.options.fov().set(head ? 30 : 55);
               System.out.println("[astra-test] prestige worn " + name + " = " + Cosmetics.mine(kind));
            });
            context.waitTicks(10);
            for (double t : (double[])it[5]) {
               context.runOnClient(client -> PrestigeCosmetics.testTime = t);
               for (String view : new String[]{"back", "front", "side"}) {
                  context.runOnClient(client -> {
                     client.options.setCameraType(view.equals("front") ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
                     client.player.setYBodyRot(client.player.getYRot() - (view.equals("side") ? 80.0F : 0.0F));
                     client.player.yBodyRotO = client.player.yBodyRot;
                  });
                  context.waitTicks(view.equals("side") ? 1 : 6);
                  context.takeScreenshot("prestige-" + name + "-" + view + "-t" + t);
               }
            }
         }

         // with armour and a cape: things move out and must not clip
         context.runOnClient(client -> {
            for (String k : KINDS) {
               Cosmetics.pick(k, 0);
            }

            Cosmetics.pick("cape", 9048);
            Cosmetics.pick("back", 9933);
            Cosmetics.pick("hat", 9934);
            client.options.fov().set(55);
            PrestigeCosmetics.testTime = 2.0;
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET));
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(10);
         context.takeScreenshot("prestige-armour-cape-back");
         context.runOnClient(client -> {
            Cosmetics.pick("back", 0);
            Cosmetics.pick("wings", 9930);
         });
         context.waitTicks(6);
         context.takeScreenshot("prestige-armour-cape-wings");
         context.runOnClient(client -> {
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY);
            for (String k : KINDS) {
               Cosmetics.pick(k, 0);
            }

            client.options.fov().set(fov);
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });

         // the Wardrobe cards, each tab searched for the item's name
         for (Object[] it : ITEMS) {
            String tab = (String)it[3];
            String q = (String)it[4];
            context.runOnClient(client -> {
               PrestigeCosmetics.testTime = -1.0;
               try {
                  java.lang.reflect.Field f = Class.forName("com.astra.gui.WardrobePage").getDeclaredField("query");
                  f.setAccessible(true);
                  f.set(null, q);
               } catch (ReflectiveOperationException e) {
                  System.out.println("[astra-test] prestige: no query field " + e);
               }
            });
            context.setScreen(() -> new AstraScreen(null));
            context.waitForScreen(AstraScreen.class);
            context.runOnClient(client -> {
               com.astra.gui.WardrobePageTest.tab(tab);
               ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
            });
            context.waitTicks(30);
            context.runOnClient(client -> System.out.println("[astra-test] prestige cards " + tab + ": " + com.astra.gui.WardrobePageTest.names()));
            context.takeScreenshot("prestige-card-" + it[2]);
            context.setScreen(() -> null);
         }

         context.runOnClient(client -> {
            try {
               java.lang.reflect.Field f = Class.forName("com.astra.gui.WardrobePage").getDeclaredField("query");
               f.setAccessible(true);
               f.set(null, "");
            } catch (ReflectiveOperationException e) {
               // nothing to reset
            }
         });
      }
   }

   /** ASTRA_ONLY=prestigearmor: netherite armour under Eclipse Wings, Gravity Aura and Silk Aura, from behind, daytime. */
   static void armour(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         sp.getServer().runCommand("time set noon");
         sp.getServer().runCommand("gamerule doDaylightCycle false");
         context.waitTicks(5);
         context.runOnClient(client -> {
            net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
               net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
            net.minecraft.world.item.Item[] items = {net.minecraft.world.item.Items.NETHERITE_HELMET, net.minecraft.world.item.Items.NETHERITE_CHESTPLATE,
               net.minecraft.world.item.Items.NETHERITE_LEGGINGS, net.minecraft.world.item.Items.NETHERITE_BOOTS};
            for (int i = 0; i < 4; i++) {
               client.player.setItemSlot(slots[i], new net.minecraft.world.item.ItemStack(items[i]));
            }

            client.options.fov().set(55);
            PrestigeCosmetics.testTime = 4.0;
         });
         for (Object[] it : new Object[][]{{"wings", 9930, "eclipse"}, {"aura", 9931, "gravity"}, {"aura", 9932, "silk"}}) {
            context.runOnClient(client -> {
               for (String k : KINDS) {
                  Cosmetics.pick(k, 0);
               }

               Cosmetics.pick((String)it[0], (Integer)it[1]);
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.waitTicks(10);
            context.takeScreenshot("prestigearmor-" + it[2] + "-back");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(6);
            context.takeScreenshot("prestigearmor-" + it[2] + "-front");
         }

         // no armour, daytime, same camera: the brightness pair for Eclipse Wings
         context.runOnClient(client -> {
            for (net.minecraft.world.entity.EquipmentSlot sl : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD,
               net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
               client.player.setItemSlot(sl, net.minecraft.world.item.ItemStack.EMPTY);
            }

            for (String k : KINDS) {
               Cosmetics.pick(k, 0);
            }

            Cosmetics.pick("wings", 9930);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(10);
         context.takeScreenshot("prestigearmor-eclipse-day-back");
         context.runOnClient(client -> {
            Cosmetics.pick("wings", 0);
            PrestigeCosmetics.testTime = -1.0;
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
      }
   }
}
