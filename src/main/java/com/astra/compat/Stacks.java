package com.astra.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * Item stacks for menu icons. In Minecraft 26.x items only get their data (components) once you
 * join a world, and making a stack before that crashes, so on the title screen this gives an empty
 * stack (no icon) instead. The 26.x ports use this for every "new ItemStack(...)" (ports/renames-26.txt).
 */
public final class Stacks {
   private Stacks() {
   }

   public static ItemStack of(ItemLike item) {
      //#if MC >= 26.1
      //$$ if (!item.asItem().builtInRegistryHolder().areComponentsBound()) {
      //$$    return ItemStack.EMPTY;
      //$$ }
      //#endif
      return new net.minecraft.world.item.ItemStack(item);
   }

   public static ItemStack of(ItemLike item, int count) {
      ItemStack s = of(item);
      if (!s.isEmpty()) {
         s.setCount(count);
      }
      return s;
   }

   /** The spawn egg of an entity type, or an empty stack when it has none. */
   public static ItemStack egg(net.minecraft.world.entity.EntityType<?> type) {
      //#if MC >= 26.1
      //$$ return net.minecraft.world.item.SpawnEggItem.byId(type).map(h -> of(h.value())).orElse(ItemStack.EMPTY);
      //#else
      net.minecraft.world.item.SpawnEggItem egg = net.minecraft.world.item.SpawnEggItem.byId(type);
      return egg == null ? ItemStack.EMPTY : of(egg);
      //#endif
   }
}
