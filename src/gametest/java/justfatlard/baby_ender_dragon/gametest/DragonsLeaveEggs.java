package justfatlard.baby_ender_dragon.gametest;

import java.lang.reflect.Field;

import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * Every dragon leaves an egg: one killed in the End's fight sets it on the portal even when it is not
 * the first, and one dying anywhere else, outside any fight, leaves it on the ground beneath.
 */
public final class DragonsLeaveEggs implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos ground = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos at = Kit.floor(session, level, 8, 3);
				EnderDragon dragon = EntityTypes.ENDER_DRAGON.create(level, EntitySpawnReason.COMMAND);
				check(dragon != null, "could not create a dragon");
				dragon.snapTo(at.getX() + 0.5, at.getY() + 2, at.getZ() + 0.5, 0F, 0F);
				dragon.setNoAi(true);
				level.addFreshEntity(dragon);
				dragon.setHealth(0F);
				return at;
			});
			session.waitTicks(220);
			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				check(level.getBlockState(ground).is(Blocks.DRAGON_EGG),
					"a dragon outside the fight died and left " + level.getBlockState(ground) + " beneath it");
				level.setBlockAndUpdate(ground, Blocks.AIR.defaultBlockState());
				return null;
			});

			Kit.ask(session, server -> {
				ServerLevel end = server.getLevel(Level.END);
				check(end != null && end.getDragonFight() != null, "there is no End fight to test");
				EnderDragonFight fight = end.getDragonFight();
				BlockPos podium = EnderDragonFight.getPodiumLocation(BlockPos.ZERO);
				for (int kill = 1; kill <= 2; kill++) {
					EnderDragon dragon = EntityTypes.ENDER_DRAGON.create(end, EntitySpawnReason.COMMAND);
					check(dragon != null, "could not create a dragon");
					own(fight, dragon);
					fight.setDragonKilled(dragon);
					BlockPos egg = end.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, podium).below();
					check(end.getBlockState(egg).is(Blocks.DRAGON_EGG),
						"kill " + kill + " left " + end.getBlockState(egg) + " on the portal, not an egg");
					end.setBlockAndUpdate(egg, Blocks.AIR.defaultBlockState());
				}
				check(fight.hasPreviouslyKilledDragon(), "the fight forgot its first kill");
				return null;
			});
			Kit.passed("DragonsLeaveEggs");
		});
	}

	/** The fight keeps whose fight it is to itself; the test makes the dragon its own. */
	private static void own(EnderDragonFight fight, EnderDragon dragon) {
		try {
			Field uuid = EnderDragonFight.class.getDeclaredField("dragonUUID");
			uuid.setAccessible(true);
			uuid.set(fight, dragon.getUUID());
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("could not hand the fight a dragon", e);
		}
	}
}
