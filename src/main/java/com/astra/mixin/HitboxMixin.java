package com.astra.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.astra.Effects;
import com.astra.HitboxSettings;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hitboxes (F3+B): line thickness, the general colours, and per entity type (HitboxSettings) whether
 * it shows, its own colour and its size. The eye box and the facing line can be switched off.
 */
@Mixin(EntityHitboxDebugRenderer.class)
public class HitboxMixin {
   private static final String STROKE = "Lnet/minecraft/gizmos/GizmoStyle;stroke(I)Lnet/minecraft/gizmos/GizmoStyle;";
   private static final String CUBOID = "Lnet/minecraft/gizmos/Gizmos;cuboid(Lnet/minecraft/world/phys/AABB;Lnet/minecraft/gizmos/GizmoStyle;)Lnet/minecraft/gizmos/GizmoProperties;";
   private static final String ARROW = "Lnet/minecraft/gizmos/Gizmos;arrow(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;I)Lnet/minecraft/gizmos/GizmoProperties;";

   /** The entity whose hitbox is being drawn right now. */
   @Unique
   private static HitboxSettings.Entry astra$entry = HitboxSettings.Entry.DEFAULT;

   /** For the game test: how many hitboxes were drawn. */
   @Unique
   private static int astra$drawn;

   /** The entity being drawn was just hit (can't take damage yet) / is the one you aim at. */
   @Unique
   private static boolean astra$hurt;
   @Unique
   private static boolean astra$aimed;

   @Unique
   private static int astra$drawn() {
      return astra$drawn;
   }

   @Inject(method = "showHitboxes", at = @At("HEAD"), cancellable = true)
   private void astra$which(Entity entity, float partialTick, boolean server, CallbackInfo ci) {
      astra$drawn++;
      com.astra.HitboxSettings.drawn = astra$drawn;
      astra$entry = HitboxSettings.get(entity.getType());
      astra$hurt = entity instanceof net.minecraft.world.entity.LivingEntity le && le.hurtTime > 0;
      astra$aimed = entity == net.minecraft.client.Minecraft.getInstance().crosshairPickEntity;
      if (!astra$entry.shown()) {
         ci.cancel();
      }
   }

   @Unique
   private static GizmoStyle astra$thick(GizmoStyle s) {
      return Effects.hitboxWidth == 100 ? s : new GizmoStyle(s.stroke(), s.strokeWidth() * Effects.hitboxWidth / 100.0F, s.fill());
   }

   // The hitbox itself: the entity's own colour, else the general one (or Minecraft's white).
   @WrapOperation(method = "showHitboxes", at = @At(value = "INVOKE", target = STROKE, ordinal = 0))
   private GizmoStyle astra$box(int color, Operation<GizmoStyle> original) {
      int c = astra$entry.color() >= 0 ? 0xFF000000 | astra$entry.color() : Effects.hitboxColours ? 0xFF000000 | Effects.hitboxColor : color;
      if (Effects.hitboxHurtColour && astra$hurt) {
         c = 0xFF000000 | Effects.hitboxHurtColor;
      } else if (Effects.hitboxAimColour && astra$aimed) {
         c = 0xFF000000 | Effects.hitboxAimColor;
      }

      return astra$thick(original.call(c));
   }

   // The small box where a passenger sits.
   @WrapOperation(method = "showHitboxes", at = @At(value = "INVOKE", target = STROKE, ordinal = 1))
   private GizmoStyle astra$seat(int color, Operation<GizmoStyle> original) {
      return astra$thick(original.call(color));
   }

   // The red line at eye height.
   @WrapOperation(method = "showHitboxes", at = @At(value = "INVOKE", target = STROKE, ordinal = 2))
   private GizmoStyle astra$eyeLine(int color, Operation<GizmoStyle> original) {
      return astra$thick(original.call(Effects.hitboxColours ? 0xFF000000 | Effects.eyeColor : color));
   }

   // The ender dragon's parts.
   @WrapOperation(method = "showHitboxes", at = @At(value = "INVOKE", target = STROKE, ordinal = 3))
   private GizmoStyle astra$parts(int color, Operation<GizmoStyle> original) {
      return astra$thick(original.call(color));
   }

   // Size: the box grows or shrinks from the feet up, keeping its middle.
   @WrapOperation(method = "showHitboxes", at = @At(value = "INVOKE", target = CUBOID, ordinal = 0))
   private GizmoProperties astra$size(AABB box, GizmoStyle style, Operation<GizmoProperties> original) {
      int size = astra$entry.size();
      if (size != 100) {
         double f = size / 100.0;
         double cx = (box.minX + box.maxX) / 2.0;
         double cz = (box.minZ + box.maxZ) / 2.0;
         double hw = (box.maxX - box.minX) * f / 2.0;
         double hd = (box.maxZ - box.minZ) * f / 2.0;
         box = new AABB(cx - hw, box.minY, cz - hd, cx + hw, box.minY + (box.maxY - box.minY) * f, cz + hd);
      }

      return original.call(box, style);
   }

   // The red box at eye height ("headbox"): can be switched off.
   @WrapOperation(method = "showHitboxes", at = @At(value = "INVOKE", target = CUBOID, ordinal = 2))
   private GizmoProperties astra$eyeBox(AABB box, GizmoStyle style, Operation<GizmoProperties> original) {
      return Effects.hitboxEye ? original.call(box, style) : null;
   }

   // The blue line showing where they look ("facing"): can be switched off, own colour.
   @WrapOperation(method = "showHitboxes", at = @At(value = "INVOKE", target = ARROW, ordinal = 0))
   private GizmoProperties astra$lookLine(Vec3 from, Vec3 to, int color, Operation<GizmoProperties> original) {
      return Effects.hitboxLook ? original.call(from, to, Effects.hitboxColours ? 0xFF000000 | Effects.lookColor : color) : null;
   }
}
