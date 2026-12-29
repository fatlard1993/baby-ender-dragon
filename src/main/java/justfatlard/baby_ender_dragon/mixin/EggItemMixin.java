package justfatlard.baby_ender_dragon.mixin;

import justfatlard.baby_ender_dragon.Breed;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An egg that hatches in lava is not burned by it, broken out of it included. */
@Mixin(ItemEntity.class)
abstract class EggItemMixin {
	@Inject(method = "fireImmune", at = @At("HEAD"), cancellable = true)
	private void babyEnderDragon$eggsDoNotBurn(CallbackInfoReturnable<Boolean> cir) {
		if (((ItemEntity) (Object) this).getItem().getItem() instanceof BlockItem egg && Breed.ofEgg(egg.getBlock().defaultBlockState()) != null) cir.setReturnValue(true);
	}
}
