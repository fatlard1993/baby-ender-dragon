package justfatlard.baby_ender_dragon.gametest;

import justfatlard.baby_ender_dragon.Incubation;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/** An egg in lava stays where it is when it is touched or hit, and goes on warming; one on dry stone still jumps away. */
public final class EggsStayInLava implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos[] eggs = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos at = Kit.floor(session, level, 6, 5).below();
				BlockPos warm = at.offset(-2, 0, 0);
				level.setBlockAndUpdate(warm.east(), Blocks.LAVA.defaultBlockState());
				level.setBlockAndUpdate(warm, Blocks.DRAGON_EGG.defaultBlockState());
				BlockPos dry = at.offset(2, 0, 2);
				level.setBlockAndUpdate(dry, Blocks.DRAGON_EGG.defaultBlockState());
				return new BlockPos[] {warm, dry};
			});
			session.waitTicks(20);
			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				for (BlockPos egg : eggs) {
					var hit = new BlockHitResult(Vec3.atCenterOf(egg).add(0, 0.5, 0), Direction.UP, egg, false);
					session.player().gameMode.useItemOn(session.player(), level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
				}
				check(level.getBlockState(eggs[0]).is(Blocks.DRAGON_EGG), "an egg in lava jumped away when it was touched");
				check(!level.getBlockState(eggs[1]).is(Blocks.DRAGON_EGG), "an egg on dry stone did not jump away when it was touched");
				level.getBlockState(eggs[0]).attack(level, eggs[0], session.player());
				check(level.getBlockState(eggs[0]).is(Blocks.DRAGON_EGG), "an egg in lava jumped away when it was hit");
				return null;
			});
			session.waitTicks(40);
			Kit.ask(session, server -> {
				check(Incubation.of(server.overworld()).warmth(eggs[0]) >= 40, "an egg in lava stopped warming when it was touched");
				return null;
			});
		});
		Kit.passed("EggsStayInLava");
	}
}
