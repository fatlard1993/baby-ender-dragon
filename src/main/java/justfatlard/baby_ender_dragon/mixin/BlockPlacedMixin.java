package justfatlard.baby_ender_dragon.mixin;

import justfatlard.baby_ender_dragon.Breed;
import justfatlard.baby_ender_dragon.Incubation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The one moment that says whose an egg is: a player sets it down. */
@Mixin(Block.class)
abstract class BlockPlacedMixin {
	@Inject(method = "setPlacedBy", at = @At("HEAD"))
	private void babyEnderDragon$whoseEgg(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack, CallbackInfo ci) {
		if (by instanceof Player player && level instanceof ServerLevel server && Breed.ofEgg(state) != null) Incubation.of(server).placed(server, pos, player);
	}
}
