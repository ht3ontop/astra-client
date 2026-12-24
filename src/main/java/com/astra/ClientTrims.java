package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;

/**
 * Client Side Trims: armour trims on the armour you wear, only on your screen. The worn pieces in your
 * render state get a copy with the trim you picked (your items themselves stay as they are).
 */
public final class ClientTrims {
   public static final String[] PIECES = {"Helmet", "Chestplate", "Leggings", "Boots"};
   public static final String[] PATTERNS = {
      "", "sentry", "dune", "coast", "wild", "ward", "eye", "vex", "tide", "snout", "rib", "spire",
      "wayfinder", "shaper", "silence", "raiser", "host", "flow", "bolt"
   };
   public static final String[] MATERIALS = {
      "amethyst", "copper", "diamond", "emerald", "gold", "iron", "lapis", "netherite", "quartz", "redstone", "resin"
   };
   /** Last input and result per piece: a copy is only made when the armour or the choice changes. */
   private static final ItemStack[] IN = new ItemStack[4];
   private static final ItemStack[] OUT = new ItemStack[4];
   private static final String[] FOR = new String[4];

   private ClientTrims() {
   }

   /** Called while your render state is filled. */
   public static void apply(HumanoidRenderState state) {
      if (!Effects.clientTrims) {
         return;
      }

      state.headEquipment = trimmed(0, state.headEquipment);
      state.chestEquipment = trimmed(1, state.chestEquipment);
      state.legsEquipment = trimmed(2, state.legsEquipment);
      state.feetEquipment = trimmed(3, state.feetEquipment);
   }

   private static ItemStack trimmed(int piece, ItemStack stack) {
      String pattern = Effects.trimPattern[piece];
      if (stack == null || stack.isEmpty() || pattern.isEmpty() || !stack.has(DataComponents.EQUIPPABLE)) {
         return stack;
      }

      String key = pattern + "/" + Effects.trimMaterial[piece];
      if (IN[piece] == stack && key.equals(FOR[piece])) {
         return OUT[piece];
      }

      ItemStack out = stack;
      var level = Minecraft.getInstance().level;
      if (level != null) {
         var patterns = level.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN);
         var materials = level.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL);
         var p = patterns.get(ResourceKey.create(Registries.TRIM_PATTERN, Identifier.withDefaultNamespace(pattern)));
         var m = materials.get(ResourceKey.create(Registries.TRIM_MATERIAL, Identifier.withDefaultNamespace(Effects.trimMaterial[piece])));
         if (p.isPresent() && m.isPresent()) {
            out = stack.copy();
            out.set(DataComponents.TRIM, new ArmorTrim(m.get(), p.get()));
         }
      }

      IN[piece] = stack;
      FOR[piece] = key;
      OUT[piece] = out;
      return out;
   }

   /** "sentry" -> "Sentry", "" -> "None". */
   public static String label(String id) {
      return id.isEmpty() ? "None" : Character.toUpperCase(id.charAt(0)) + id.substring(1);
   }
}
