package com.astra.studio.katana;

import com.mojang.serialization.MapCodec;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import net.minecraft.client.multiplayer.ClientLevel;

public record KatanaTint() implements ItemTintSource {
   public static final MapCodec<KatanaTint> CODEC = MapCodec.unit(new KatanaTint());
   public static final String PACK = "mace_astra_katana";
   public static final KatanaTint.Choice[] CHOICES = new KatanaTint.Choice[]{
      new KatanaTint.Choice(-12747777, "Blue", "Blau"),
      new KatanaTint.Choice(-1756609, "Red", "Rot"),
      new KatanaTint.Choice(-41035, "Pink", "Pink"),
      new KatanaTint.Choice(-6595329, "Purple", "Lila"),
      new KatanaTint.Choice(-13641240, "Cyan", "Cyan"),
      new KatanaTint.Choice(-13051798, "Green", "Grün"),
      new KatanaTint.Choice(-30166, "Orange", "Orange"),
      new KatanaTint.Choice(-14020, "Gold", "Gold"),
      new KatanaTint.Choice(-855307, "White", "Weiß"),
      new KatanaTint.Choice(-11908523, "Black", "Schwarz")
   };

   public static void register() {
      ItemTintSources.ID_MAPPER.put(Identifier.fromNamespaceAndPath("astrax", "katana_color"), CODEC);
   }

   public static int color() {
      return ModConfig.get().katanaColor | 0xFF000000;
   }

   public int calculate(ItemStack stack, ClientLevel world, LivingEntity user) {
      return color();
   }

   public MapCodec<KatanaTint> type() {
      return CODEC;
   }

   public record Choice(int color, String en, String de) {
   }
}
