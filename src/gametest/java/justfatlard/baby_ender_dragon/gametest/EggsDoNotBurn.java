package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.util.List;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** A dragon egg broken where it was warming falls in the lava round it, and is still there to be picked up. */
public final class EggsDoNotBurn implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos egg = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos at = Kit.floor(session, level, 9, 5).below();
				for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) level.setBlockAndUpdate(at.offset(x, 0, z), Blocks.LAVA.defaultBlockState());
				level.setBlockAndUpdate(at, Blocks.DRAGON_EGG.defaultBlockState());
				return at;
			});
			session.waitTicks(20);
			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				check(level.destroyBlock(egg, true, session.player()), "the egg would not break");
				level.setBlockAndUpdate(egg, Blocks.LAVA.defaultBlockState());
				// What does burn, beside it: that the lava is lava.
				Block.popResource(level, egg, new ItemStack(Items.STICK));
				return null;
			});
			session.waitTicks(100);
			Kit.ask(session, server -> {
				List<ItemEntity> left = server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(egg).inflate(4));
				check(left.stream().noneMatch(item -> item.getItem().is(Items.STICK)), "a stick did not burn in the lava, so an egg that did not proves nothing");
				check(left.stream().anyMatch(item -> item.getItem().is(Items.DRAGON_EGG)), "a dragon egg broken out of the lava burned up in it");
				check(left.stream().noneMatch(item -> item.isOnFire()), "a dragon egg in lava is drawn burning");
				return null;
			});
		});
		Kit.passed("EggsDoNotBurn");
	}
}
