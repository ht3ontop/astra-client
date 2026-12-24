package com.astra;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * HerosAnchorOptimizer (HerobaneNair, MIT — see licenses/herosanchoroptimizer-MIT.txt), ported:
 * on a server with lag, clicking a charged respawn anchor (outside the Nether, without glowstone,
 * not sneaking) swaps it right away for a see-through ghost anchor on your side, so you don't wait
 * for the server before the anchor is gone — and air-placing against it still works.
 */
public final class AnchorOptimizer {
   public static Block FAKE_ANCHOR;

   private AnchorOptimizer() {
   }

   public static boolean on() {
      return Effects.anchorOptimizer && !MiniMods.installed("herosanchoroptimizer");
   }

   /** Client start: the ghost block (translucent) and the click hook. */
   public static void register() {
      ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("astra", "fake_anchor"));
      FAKE_ANCHOR = Registry.register(BuiltInRegistries.BLOCK, key, new Block(BlockBehaviour.Properties.of()
         .mapColor(MapColor.NONE).noOcclusion().strength(-1.0F).noLootTable().replaceable().sound(SoundType.POWDER_SNOW).setId(key)));
      //#if MC >= 26.1
      //$$ // 26.x takes the chunk layer from the texture itself.
      //#else
      net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(FAKE_ANCHOR, net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT);
      //#endif
      UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
         if (!level.isClientSide() || !on()) {
            return InteractionResult.PASS;
         }

         BlockPos pos = hit.getBlockPos();
         if (!level.getBlockState(pos).is(Blocks.RESPAWN_ANCHOR)) {
            return InteractionResult.PASS;
         }

         Minecraft mc = Minecraft.getInstance();
         boolean singleplayer = mc.hasSingleplayerServer();
         int charge = level.getBlockState(pos).getValue(RespawnAnchorBlock.CHARGE);
         boolean glowstone = player.getItemInHand(hand).is(Items.GLOWSTONE) || player.getOffhandItem().is(Items.GLOWSTONE);
         boolean notNether = level.dimension() != Level.NETHER;
         int ping = 26;
         if (mc.getConnection() != null && mc.player != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null && info.getLatency() > 0) {
               ping = info.getLatency();
            }
         }

         if (ping > 25 && !player.isShiftKeyDown() && !glowstone && !singleplayer && charge >= 1 && charge <= 4 && notNether) {
            level.setBlock(pos, FAKE_ANCHOR.defaultBlockState(), 3);
            return InteractionResult.SUCCESS;
         }

         return InteractionResult.PASS;
      });
   }
}
