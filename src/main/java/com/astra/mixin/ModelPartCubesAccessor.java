package com.astra.mixin;

import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The boxes of a model part (pop chams draws their edges as a wireframe). */
@Mixin(ModelPart.class)
public interface ModelPartCubesAccessor {
   @Accessor("cubes")
   List<ModelPart.Cube> astra$cubes();
}
