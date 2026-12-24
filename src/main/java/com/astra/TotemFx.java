package com.astra;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Custom Totem Particle: which particle a totem pop sprays (Minecraft's own particles), in a blend of
 * your two colours, how many, and which 3D model flies up your screen instead of the totem.
 */
public final class TotemFx {
   public static final String[] STYLES = {"Totem", "Hearts", "Stars", "Snow", "Flames", "Soul flames", "Cherry petals", "Sparks", "Glow"};
   public static final String[] MODELS = {"Totem", "Your head", "Golden apple", "Enchanted apple", "Nether star", "End crystal", "Dragon head", "Heart of the sea"};

   private TotemFx() {
   }

   /** The particle a totem pop sprays instead of the totem one (same particle when "Totem"). */
   public static ParticleOptions particle(ParticleOptions original) {
      if (!Effects.customTotem || original.getType() != ParticleTypes.TOTEM_OF_UNDYING) {
         return original;
      }

      return switch (Effects.totemStyle) {
         case 1 -> ParticleTypes.HEART;
         case 2 -> ParticleTypes.END_ROD;
         case 3 -> ParticleTypes.SNOWFLAKE;
         case 4 -> ParticleTypes.FLAME;
         case 5 -> ParticleTypes.SOUL_FIRE_FLAME;
         case 6 -> ParticleTypes.CHERRY_LEAVES;
         case 7 -> ParticleTypes.ELECTRIC_SPARK;
         case 8 -> ParticleTypes.GLOW;
         default -> original;
      };
   }

   /** Only the totem's own particle and the plain white ones take your colours. */
   public static boolean tinted() {
      return Effects.totemStyle == 0 || Effects.totemStyle == 2 || Effects.totemStyle == 3 || Effects.totemStyle == 7 || Effects.totemStyle == 8;
   }

   /** A random colour between your two totem colours (with a little brightness change, like vanilla). */
   public static int colour() {
      float t = (float)Math.random();
      int a = Effects.totemColor;
      int b = Effects.totemColor2;
      float k = 0.8F + (float)Math.random() * 0.2F;
      int r = Math.round(((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t) * k);
      int g = Math.round(((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t) * k);
      int bl = Math.round(((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t) * k);
      return r << 16 | g << 8 | bl;
   }

   /** How long the burst keeps spraying (vanilla 30 ticks), scaled by the amount. */
   public static int lifetime(int ticks) {
      return Effects.customTotem ? Math.max(4, (int)Math.round(ticks * Effects.totemAmount)) : ticks;
   }

   /** The model that pops up on your screen. */
   public static ItemStack popModel() {
      return switch (Effects.totemModel) {
         case 1 -> {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            var me = Minecraft.getInstance().player;
            if (me != null) {
               head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(me.getGameProfile()));
            }

            yield head;
         }
         case 2 -> new ItemStack(Items.GOLDEN_APPLE);
         case 3 -> new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);
         case 4 -> new ItemStack(Items.NETHER_STAR);
         case 5 -> new ItemStack(Items.END_CRYSTAL);
         case 6 -> new ItemStack(Items.DRAGON_HEAD);
         case 7 -> new ItemStack(Items.HEART_OF_THE_SEA);
         default -> new ItemStack(Items.TOTEM_OF_UNDYING);
      };
   }
}
