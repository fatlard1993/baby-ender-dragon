package justfatlard.baby_ender_dragon.mixin;

import justfatlard.baby_ender_dragon.Hatchling;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Chorus is solid to everything but a hatchling. Neither block says anything of its own about
 * collision, so this is an override of what they inherit rather than an injection.
 */
@Mixin({ChorusPlantBlock.class, ChorusFlowerBlock.class})
public abstract class ChorusLetsDragonsByMixin extends Block {
	private ChorusLetsDragonsByMixin(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (context instanceof EntityCollisionContext moving && moving.getEntity() instanceof Hatchling) return Shapes.empty();
		return super.getCollisionShape(state, level, pos, context);
	}
}
