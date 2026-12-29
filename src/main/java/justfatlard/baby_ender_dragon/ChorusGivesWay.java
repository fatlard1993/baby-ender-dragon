package justfatlard.baby_ender_dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * Chorus is nothing in a hatchling's way: it brushes through and the plant stands. The blocks are
 * made so in {@code ChorusLetsDragonsByMixin}; here it finds its way through them as well.
 */
public final class ChorusGivesWay {
	private ChorusGivesWay() {}

	public static boolean isChorus(BlockState state) {
		return state.getBlock() instanceof ChorusPlantBlock || state.getBlock() instanceof ChorusFlowerBlock;
	}

	static final class Walking extends WalkNodeEvaluator {
		@Override
		public PathType getPathType(PathfindingContext context, int x, int y, int z) {
			return asAir(context, x, y, z, super.getPathType(context, x, y, z));
		}
	}

	static final class Flying extends FlyNodeEvaluator {
		@Override
		public PathType getPathType(PathfindingContext context, int x, int y, int z) {
			return asAir(context, x, y, z, super.getPathType(context, x, y, z));
		}
	}

	/** What the game made of this place, had any chorus in it or under it been air. */
	private static PathType asAir(PathfindingContext context, int x, int y, int z, PathType found) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y - 1, z);
		// Nothing to stand on, though the game takes the top of a plant for a floor.
		if (isChorus(context.getBlockState(pos))) {
			return found == PathType.WALKABLE || isChorus(context.getBlockState(pos.set(x, y, z))) ? PathType.OPEN : found;
		}
		if (!isChorus(context.getBlockState(pos.set(x, y, z)))) return found;
		return switch (context.getPathTypeFromState(x, y - 1, z)) {
			case OPEN, WATER, LAVA, WALKABLE -> PathType.OPEN;
			default -> PathType.WALKABLE;
		};
	}
}
