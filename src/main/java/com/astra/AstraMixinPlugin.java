package com.astra;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Astra's built-in Carpet PVP (fake players, /player, knockback...) changes the same spots in Minecraft
 * as Carpet, Carpet PVP and HeroBot. When one of those mods is installed, Astra's Carpet mixins are not
 * applied at all - the other mod does it, and both would crash together.
 */
public final class AstraMixinPlugin implements IMixinConfigPlugin {
   /** A mod that brings fake players itself is installed. */
   public static boolean otherCarpet() {
      FabricLoader fl = FabricLoader.getInstance();
      return fl.isModLoaded("carpet") || fl.isModLoaded("carpet-pvp") || fl.isModLoaded("herobot");
   }

   @Override
   public void onLoad(String mixinPackage) {
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
      return !(simple.startsWith("Carpet") && otherCarpet());
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      return null;
   }

   @Override
   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   @Override
   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
