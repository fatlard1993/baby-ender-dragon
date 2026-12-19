package justfatlard.baby_ender_dragon.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A dragon outside the End's fight (one raised from a hatchling, say) has no portal to leave an egg
 * on, so it leaves one on the ground beneath it as it goes.
 */
@Mixin(EnderDragon.class)
abstract class EnderDragonMixin {
	@Shadow private @Nullable EnderDragonFight dragonFight;

	@Inject(method = "tickDeath", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V"))
	private void babyEnderDragon$egg(CallbackInfo ci) {
		EnderDragon dragon = (EnderDragon) (Object) this;
		if (dragonFight != null || !(dragon.level() instanceof ServerLevel level)) return;
		BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, dragon.blockPosition());
		if (level.isInWorldBounds(ground) && level.getBlockState(ground).canBeReplaced()) {
			level.setBlockAndUpdate(ground, Blocks.DRAGON_EGG.defaultBlockState());
		} else {
			dragon.spawnAtLocation(level, new ItemStack(Items.DRAGON_EGG));
		}
	}
}
