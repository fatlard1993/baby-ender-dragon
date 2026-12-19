package justfatlard.baby_ender_dragon.mixin;

import justfatlard.baby_ender_dragon.Incubation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The dragon egg is a falling block, and the game ticks one whenever it is placed and whenever a
 * neighbour changes, to see whether it should fall. That is exactly when it might have come to sit
 * in lava, so it is asked then.
 */
@Mixin(FallingBlock.class)
abstract class FallingBlockMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void babyEnderDragon$warm(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		if (state.is(Blocks.DRAGON_EGG)) Incubation.of(level).consider(level, pos);
	}
}
