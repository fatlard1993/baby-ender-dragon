package justfatlard.baby_ender_dragon.mixin;

import justfatlard.baby_ender_dragon.Incubation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DragonEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An egg in lava stays put when it is touched, where any other jumps away: this one is settling in to hatch. */
@Mixin(DragonEggBlock.class)
abstract class DragonEggMixin {
	@Inject(method = "teleport", at = @At("HEAD"), cancellable = true)
	private void babyEnderDragon$settled(BlockState state, Level level, BlockPos pos, CallbackInfo ci) {
		if (level instanceof ServerLevel server && Incubation.inLava(server, pos)) {
			ci.cancel();
			Incubation.of(server).tellHowWarm(server, pos);
		}
	}
}
