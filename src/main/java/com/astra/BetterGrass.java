package com.astra;

import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Better Grass: the sides of grass, mycelium, podzol and nylium look like their top where it makes
 * sense. Fancy: only sides where the block next to it, one lower, is the same (slopes look connected).
 * Fast: every side. Snowy grass gets snow sides next to snow. Only how blocks look on your screen.
 */
public final class BetterGrass {
   public static final String[] MODES = {"Fancy", "Fast"};

   private BetterGrass() {
   }

   public static boolean target(Block b) {
      return b == Blocks.GRASS_BLOCK || b == Blocks.MYCELIUM || b == Blocks.PODZOL || b == Blocks.CRIMSON_NYLIUM || b == Blocks.WARPED_NYLIUM;
   }

   public static void register() {
      ModelLoadingPlugin.register(ctx -> ctx.modifyBlockModelAfterBake().register((model, c) -> target(c.state().getBlock()) ? new Model(model) : model));
   }

   /** Rebuild all chunks so a changed setting shows at once. */
   public static void refresh() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.levelRenderer != null && mc.level != null) {
         mc.levelRenderer.allChanged();
      }
   }

   /** Which side of the block at pos gets the top look: 0 = keep, 1 = top texture, 2 = snow. */
   static int side(BlockAndTintGetter view, BlockPos pos, BlockState state, Direction d) {
      BlockPos next = pos.relative(d);
      BlockState nextState = view.getBlockState(next);
      boolean snowy = state.hasProperty(SnowyDirtBlock.SNOWY) && state.getValue(SnowyDirtBlock.SNOWY);
      if (snowy) {
         BlockState below = view.getBlockState(next.below());
         boolean snowNext = nextState.is(Blocks.SNOW) || nextState.is(Blocks.SNOW_BLOCK);
         boolean snowBelow = below.getBlock() == state.getBlock() && below.hasProperty(SnowyDirtBlock.SNOWY) && below.getValue(SnowyDirtBlock.SNOWY);
         return Effects.betterGrassMode == 1 || snowNext || snowBelow ? 2 : 0;
      }

      if (Effects.betterGrassMode == 1) {
         return 1;
      }

      return view.getBlockState(next.below()).getBlock() == state.getBlock() ? 1 : 0;
   }

   static final class Model implements BlockStateModel {
      private final BlockStateModel inner;
      private TextureAtlasSprite top;
      private int topTint = -1;
      private boolean looked;

      Model(BlockStateModel inner) {
         this.inner = inner;
      }

      @Override
      public void collectParts(RandomSource random, List<BlockModelPart> parts) {
         this.inner.collectParts(random, parts);
      }

      @Override
      public TextureAtlasSprite particleIcon() {
         return this.inner.particleIcon();
      }

      private void look() {
         if (this.looked) {
            return;
         }

         this.looked = true;
         for (BlockModelPart part : this.inner.collectParts(RandomSource.create(42L))) {
            for (BakedQuad q : part.getQuads(Direction.UP)) {
               this.top = q.sprite();
               this.topTint = q.tintIndex();
               return;
            }
         }
      }

      @Override
      public void emitQuads(QuadEmitter emitter, BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
         if (!Effects.betterGrass || view == null) {
            this.inner.emitQuads(emitter, view, pos, state, random, cullTest);
            return;
         }

         this.look();
         int[] how = new int[6];
         boolean any = false;
         for (Direction d : Direction.Plane.HORIZONTAL) {
            how[d.get3DDataValue()] = side(view, pos, state, d);
            any |= how[d.get3DDataValue()] != 0;
         }

         if (!any || this.top == null) {
            this.inner.emitQuads(emitter, view, pos, state, random, cullTest);
            return;
         }

         emitter.pushTransform(q -> {
            Direction f = q.nominalFace();
            return f == null || f.getAxis().isVertical() || how[f.get3DDataValue()] == 0;
         });
         try {
            this.inner.emitQuads(emitter, view, pos, state, random, cullTest);
         } finally {
            emitter.popTransform();
         }

         TextureAtlasSprite snow = null;
         for (Direction d : Direction.Plane.HORIZONTAL) {
            int h = how[d.get3DDataValue()];
            if (h == 0 || cullTest.test(d)) {
               continue;
            }

            TextureAtlasSprite sprite = this.top;
            int tint = this.topTint;
            if (h == 2) {
               if (snow == null) {
                  snow = snowSprite();
               }

               sprite = snow;
               tint = -1;
            }

            emitter.square(d, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F);
            emitter.spriteBake(sprite, MutableQuadView.BAKE_LOCK_UV);
            emitter.color(-1, -1, -1, -1);
            emitter.tintIndex(tint);
            emitter.cullFace(d);
            emitter.emit();
         }
      }
   }

   private static TextureAtlasSprite snowSprite() {
      BlockStateModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(Blocks.SNOW_BLOCK.defaultBlockState());
      for (BlockModelPart part : m.collectParts(RandomSource.create(42L))) {
         for (BakedQuad q : part.getQuads(Direction.UP)) {
            return q.sprite();
         }
      }

      return m.particleIcon();
   }
}
