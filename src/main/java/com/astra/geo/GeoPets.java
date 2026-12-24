package com.astra.geo;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Astra's own sidekicks and emote props, made with GeckoLib (MIT, bundled): Blockbench models with
 * animations in assets/astra/geckolib (tools/gen_geo_assets.py). Their entity types only exist on the
 * client (like the other sidekicks, nothing is ever sent to a server).
 */
public final class GeoPets {
   /** Own sidekick kind -> entity type. */
   public static final Map<String, EntityType<GeoSidekick>> SIDEKICKS = new LinkedHashMap<>();
   /** Prop name -> entity type. */
   public static final Map<String, EntityType<GeoProp>> PROPS = new LinkedHashMap<>();
   public static final String[] SIDEKICK_KINDS = {"anime_cat", "shiba", "bunny", "slime_blob", "mini_dragon"};
   public static final String[] PROP_KINDS = {"swing", "hammock", "campfire", "marshmallow_stick", "stool", "guitar", "kart", "plushy", "chair", "sakura_bench", "sakura_tree", "candles", "cushion", "speakers", "dj_booth"};

   /** The pat sound (own recording, tools/gen_pat_sound.py). */
   public static final net.minecraft.sounds.SoundEvent PAT_SOUND = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("astra", "sidekick.pat"));

   private GeoPets() {
   }

   private static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("astra", path);
   }

   public static void register() {
      Registry.register(BuiltInRegistries.SOUND_EVENT, PAT_SOUND.location(), PAT_SOUND);
      for (String kind : SIDEKICK_KINDS) {
         ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("sidekick_" + kind));
         EntityType<GeoSidekick> type = EntityType.Builder.<GeoSidekick>of((t, level) -> new GeoSidekick(t, level, kind), MobCategory.MISC)
            .sized(kind.equals("mini_dragon") ? 0.6F : 0.55F, 0.6F).noSave().noSummon().clientTrackingRange(8).build(key);
         Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
         FabricDefaultAttributeRegistry.register(type, Mob.createMobAttributes());
         SIDEKICKS.put(kind, type);
         EntityRendererRegistry.register(type, ctx -> new GeoEntityRenderer<>(ctx, new DefaultedEntityGeoModel<GeoSidekick>(id("sidekick/" + kind), "head")));
      }

      for (String kind : PROP_KINDS) {
         ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("prop_" + kind));
         EntityType<GeoProp> type = EntityType.Builder.<GeoProp>of((t, level) -> new GeoProp(t, level, kind), MobCategory.MISC)
            .sized(1.0F, 1.0F).noSave().noSummon().clientTrackingRange(8).build(key);
         Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
         PROPS.put(kind, type);
         EntityRendererRegistry.register(type, ctx -> new GeoEntityRenderer<>(ctx, new DefaultedEntityGeoModel<GeoProp>(id("prop/" + kind))));
      }
   }
}
