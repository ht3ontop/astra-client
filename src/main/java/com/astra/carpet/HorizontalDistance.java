package com.astra.carpet;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.advancements.criterion.MinMaxBounds;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.world.phys.Vec3;

/**
 * The selector option distanceH=..2: like distance, but only across (x and z), so a player above or
 * below still counts. The position is where the command runs (set by EntitySelector.findEntities).
 */
public final class HorizontalDistance {
   /** Where the selector is evaluated from, while it runs. */
   public static final ThreadLocal<Vec3> ORIGIN = new ThreadLocal<>();

   private HorizontalDistance() {
   }

   public static void parse(EntitySelectorParser parser) throws CommandSyntaxException {
      MinMaxBounds.Doubles bounds = MinMaxBounds.Doubles.fromReader(parser.getReader());
      double min = bounds.min().orElse(0.0);
      double max = bounds.max().orElse(Double.MAX_VALUE);
      parser.addPredicate(entity -> {
         Vec3 origin = ORIGIN.get();
         if (origin == null) {
            return true;
         }

         double dx = entity.getX() - origin.x;
         double dz = entity.getZ() - origin.z;
         double d = dx * dx + dz * dz;
         return d >= min * min && d <= max * max;
      });
   }
}
