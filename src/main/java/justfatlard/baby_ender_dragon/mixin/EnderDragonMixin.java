package justfatlard.baby_ender_dragon.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * What a dragon outside the End's fight (one raised from a hatchling, say) does without a portal. It
 * leaves its egg on the ground beneath it as it goes. And its home is its own: the game keeps where
 * a dragon perches only for as long as it is loaded, and lays the ring it flies between perches
 * around the middle of the world whatever its home is.
 */
@Mixin(EnderDragon.class)
abstract class EnderDragonMixin {
	@Unique private static final String HOME = "baby-ender-dragon:home";

	@Shadow private @Nullable EnderDragonFight dragonFight;
	@Shadow private BlockPos fightOrigin;
	@Shadow @Final private Node[] nodes;

	@Shadow public abstract int findClosestNode(double x, double y, double z);

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void babyEnderDragon$keepHome(ValueOutput output, CallbackInfo ci) {
		if (dragonFight == null && !fightOrigin.equals(BlockPos.ZERO)) output.store(HOME, BlockPos.CODEC, fightOrigin);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void babyEnderDragon$readHome(ValueInput input, CallbackInfo ci) {
		EnderDragon dragon = (EnderDragon) (Object) this;
		// One raised before its home was kept makes one of where it is, short of the middle of the
		// world. The End's own is always in the End, and the fight there says where its home is.
		fightOrigin = input.read(HOME, BlockPos.CODEC)
			.orElseGet(() -> dragon.level().dimension() == Level.END ? fightOrigin : dragon.blockPosition());
	}

	@WrapMethod(method = "findClosestNode()I")
	private int babyEnderDragon$ringHome(Operation<Integer> original) {
		boolean laid = nodes[0] != null;
		int closest = original.call();
		if (laid || dragonFight != null || (fightOrigin.getX() == 0 && fightOrigin.getZ() == 0)) return closest;
		EnderDragon dragon = (EnderDragon) (Object) this;
		for (int i = 0; i < nodes.length; i++) {
			int x = nodes[i].x + fightOrigin.getX();
			int z = nodes[i].z + fightOrigin.getZ();
			// The heights the game gives its own ring: above the ground, the middle ring higher.
			int over = i >= 12 && i < 20 ? 15 : 5;
			int y = Math.max(73, dragon.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z)).getY() + over);
			nodes[i] = new Node(x, y, z);
		}
		return findClosestNode(dragon.getX(), dragon.getY(), dragon.getZ());
	}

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
