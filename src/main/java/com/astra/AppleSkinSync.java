package com.astra;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * AppleSkin's server sync: servers with AppleSkin (the mod on the server, or the AppleSkinSpigot
 * plugin, MIT) send your saturation and exhaustion on the channels appleskin:saturation /
 * appleskin:exhaustion (a float each) and whether health regenerates on appleskin:natural_regeneration
 * (one byte). Astra listens on the same channels, so exhaustion works there too, not just in singleplayer.
 * Not registered when the real AppleSkin mod is installed (it owns these channels then).
 */
public final class AppleSkinSync {
   public record Saturation(float value) implements CustomPacketPayload {
      public static final Type<Saturation> TYPE = new Type<>(Identifier.fromNamespaceAndPath("appleskin", "saturation"));
      public static final StreamCodec<FriendlyByteBuf, Saturation> CODEC = StreamCodec.of((buf, p) -> buf.writeFloat(p.value()), buf -> new Saturation(buf.readFloat()));

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record Exhaustion(float value) implements CustomPacketPayload {
      public static final Type<Exhaustion> TYPE = new Type<>(Identifier.fromNamespaceAndPath("appleskin", "exhaustion"));
      public static final StreamCodec<FriendlyByteBuf, Exhaustion> CODEC = StreamCodec.of((buf, p) -> buf.writeFloat(p.value()), buf -> new Exhaustion(buf.readFloat()));

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public record NaturalRegen(boolean on) implements CustomPacketPayload {
      public static final Type<NaturalRegen> TYPE = new Type<>(Identifier.fromNamespaceAndPath("appleskin", "natural_regeneration"));
      public static final StreamCodec<FriendlyByteBuf, NaturalRegen> CODEC = StreamCodec.of((buf, p) -> buf.writeBoolean(p.on()), buf -> new NaturalRegen(buf.readBoolean()));

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** Last values the server sent (exhaustion -1 = never sent). */
   private static volatile float exhaustion = -1.0F;
   private static volatile boolean naturalRegen = true;

   private AppleSkinSync() {
   }

   public static void register() {
      if (MiniMods.installed("appleskin")) {
         return;
      }

      try {
         PayloadTypeRegistry.playS2C().register(Saturation.TYPE, Saturation.CODEC);
         PayloadTypeRegistry.playS2C().register(Exhaustion.TYPE, Exhaustion.CODEC);
         PayloadTypeRegistry.playS2C().register(NaturalRegen.TYPE, NaturalRegen.CODEC);
         ClientPlayNetworking.registerGlobalReceiver(Saturation.TYPE, (p, ctx) -> ctx.client().execute(() -> {
            if (ctx.client().player != null) {
               ctx.client().player.getFoodData().setSaturation(p.value());
            }
         }));
         ClientPlayNetworking.registerGlobalReceiver(Exhaustion.TYPE, (p, ctx) -> exhaustion = p.value());
         ClientPlayNetworking.registerGlobalReceiver(NaturalRegen.TYPE, (p, ctx) -> naturalRegen = p.on());
         com.astra.SafeTick.disconnect((h, c) -> {
            exhaustion = -1.0F;
            naturalRegen = true;
         });
      } catch (RuntimeException e) {
         AstraClient.LOGGER.warn("AppleSkin sync not available: {}", e.toString());
      }
   }

   /** Exhaustion from the server, or -1 when it doesn't send it. */
   public static float exhaustion() {
      return exhaustion;
   }

   /** Does health regenerate (game rule) — false = no health estimate. */
   public static boolean naturalRegen() {
      return naturalRegen;
   }
}
