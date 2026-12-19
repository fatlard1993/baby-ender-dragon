package justfatlard.baby_ender_dragon.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game sets an egg on the portal for the first dragon only; this sets one for every dragon after,
 * at the same moment: once the exit portal is built, which would otherwise build over it.
 */
@Mixin(EnderDragonFight.class)
abstract class EnderDragonFightMixin {
	@Shadow private ServerLevel level;
	@Shadow private BlockPos origin;
	@Shadow private boolean hasPreviouslyKilledDragon;

	@Inject(method = "setDragonKilled", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/end/EnderDragonFight;spawnNewGateway()V"))
	private void babyEnderDragon$egg(EnderDragon dragon, CallbackInfo ci) {
		if (!hasPreviouslyKilledDragon) return;
		BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, EnderDragonFight.getPodiumLocation(origin));
		level.setBlockAndUpdate(top, Blocks.DRAGON_EGG.defaultBlockState());
	}
}
