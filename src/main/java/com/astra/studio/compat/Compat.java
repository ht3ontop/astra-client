package com.astra.studio.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.mixin.RenderTypeAccessor;
import com.astra.studio.ui.ClickSound;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.RenderPipelines;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class Compat {
   private static final Map<Identifier, RenderType> IN_ORDER = new HashMap<>();

   public static void registerPack(Identifier id, ModContainer container, Component name) {
      ResourceLoader.registerBuiltinPack(id, container, name, PackActivationType.NORMAL);
   }

   public static RenderType entityCutoutNoCull(Identifier texture) {
      return RenderTypes.entityCutoutNoCull(texture);
   }

   public static RenderType armorCutoutNoCull(Identifier texture) {
      return RenderTypes.armorCutoutNoCull(texture);
   }

   public static RenderType energySwirl(Identifier texture, float du, float dv) {
      return RenderTypes.energySwirl(texture, du, dv);
   }

   public static RenderType glow(Identifier texture) {
      return RenderTypes.eyes(texture);
   }

   public static RenderType glowInOrder(Identifier texture) {
      return IN_ORDER.computeIfAbsent(
         texture,
         t -> RenderTypeAccessor.astra$create(
            "astrax_sky", RenderSetup.builder(RenderPipelines.EYES).withTexture("Sampler0", t).createRenderSetup()
         )
      );
   }

   public static RenderType shieldCutout(Identifier texture) {
      return RenderTypes.entityCutout(texture);
   }

   public static RenderType translucent(Identifier texture) {
      return RenderTypes.entityTranslucent(texture);
   }

   public static RenderType lyricsText(Identifier texture, boolean throughBlocks) {
      return throughBlocks ? RenderTypes.textSeeThrough(texture) : RenderTypes.text(texture);
   }

   public static AbstractTexture previewTexture(String name, NativeImage image) {
      return new Compat.Sampled(name, image, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
   }

   public static AbstractTexture repeatTexture(String name, NativeImage image) {
      return new Compat.Sampled(name, image, RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR));
   }

   public static AbstractTexture smoothTexture(String name, NativeImage image) {
      return new Compat.Sampled(name, image, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
   }

   public static AbstractTexture clampTexture(String name, NativeImage image) {
      return new Compat.Sampled(name, image, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
   }

   public static void playClick() {
      ClickSound.play();
   }

   private Compat() {
   }

   private static final class Sampled extends DynamicTexture {
      Sampled(String name, NativeImage image, GpuSampler sampler) {
         super(() -> "Astra " + name, image);
         this.sampler = sampler;
      }
   }
}
