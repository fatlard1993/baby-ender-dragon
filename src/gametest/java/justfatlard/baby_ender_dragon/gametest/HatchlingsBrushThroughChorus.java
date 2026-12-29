package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A thicket of chorus from edge to edge and higher than a dragon: every stage finds its way through
 * on its own, the two that carry a rider go through under them, on foot and flying, and the plants
 * are all still there after. A wall of stone stops one as it ever did, and chorus stops a cow.
 */
public final class HatchlingsBrushThroughChorus implements FabricClientGameTest {
	private static final int HALF = 9;

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos middle = Kit.ask(session, server -> Kit.floor(session, server.overworld(), 6, HALF));
			// The little ones are slow on their feet, so how long chorus takes them is held against how long bare ground does.
			Map<Stage, Integer> open = new EnumMap<>(Stage.class);
			for (Stage stage : Stage.values()) open.put(stage, across(session, middle, stage, 600));
			wall(session, middle, true);
			List<String> stuck = new ArrayList<>();

			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				var cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
				for (int up : new int[] {1, 7}) {
					BlockPos at = middle.above(up);
					check(!level.getBlockState(at).getCollisionShape(level, at, CollisionContext.of(cow)).isEmpty(), "chorus no longer stops a cow");
				}
				return null;
			});

			for (Stage stage : Stage.values()) {
				int bare = open.get(stage);
				check(bare < 600, stage + " does not get across bare ground either");
				int took = across(session, middle, stage, bare * 3 / 2 + 40);
				System.out.printf("[baby-ender-dragon test] %s finding its own way: %d ticks over bare ground, %d through chorus%n", stage, bare, took);
				if (took >= bare * 3 / 2 + 40) stuck.add(stage + " finding its own way");
			}

			for (Stage stage : new Stage[] {Stage.ADOLESCENT, Stage.YOUNG_ADULT}) {
				note(stuck, stage + " ridden", ride(context, session, middle, stage));
			}
			int left = Kit.ask(session, server -> {
				int standing = 0;
				for (BlockPos at : thicket(middle)) if (!server.overworld().getBlockState(at).isAir()) standing++;
				return standing;
			});
			check(stuck.isEmpty(), "stuck in the chorus: " + String.join("; ", stuck));
			check(left == thicket(middle).size(), "only " + left + " of the " + thicket(middle).size() + " chorus blocks were left standing");

			wall(session, middle, false);
			double through = ride(context, session, middle, Stage.YOUNG_ADULT);
			check(through < -2, "a ridden dragon went through stone, to " + through);
		});
		Kit.passed("HatchlingsBrushThroughChorus");
	}

	/** How many ticks one takes from one side to the other, finding its own way, or the most it was given. */
	private static int across(Smoke.Session session, BlockPos middle, Stage stage, int most) {
		Hatchling dragon = Kit.ask(session, server -> {
			Hatchling one = Kit.spawn(server.overworld(), stage, middle, -7, 0);
			one.tame(session.player());
			// Its owner is behind it, and it would turn back to follow.
			one.removeAllGoals(goal -> true);
			return one;
		});
		int took = 0;
		for (double reached = -7; took < most && reached < 3; took++) {
			reached = Kit.ask(session, server -> {
				// Asked again as its own following asks.
				if (dragon.tickCount % 10 == 0) dragon.getNavigation().moveTo(middle.getX() + 6.5, middle.getY(), middle.getZ() + 0.5, 1.2);
				return dragon.getX() - middle.getX() - 0.5;
			});
			session.waitTicks(1);
		}
		Kit.ask(session, server -> { dragon.discard(); return null; });
		return took;
	}

	private static void note(List<String> stuck, String who, double reached) {
		System.out.printf("[baby-ender-dragon test] %s: got to %.1f, past the chorus at 1%n", who, reached);
		if (reached < 3) stuck.add(who + " got to " + reached);
	}

	/** How far east of the middle a saddled one gets with its rider holding forward: over the ground, or through the air if it flies. */
	private static double ride(ClientGameTestContext context, Smoke.Session session, BlockPos middle, Stage stage) {
		Hatchling mount = Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			Hatchling one = Kit.spawn(server.overworld(), stage, middle, -7, 0);
			one.tame(player);
			one.breakIn();
			one.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			check(one.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && player.getVehicle() == one, "it did not take its owner up");
			return one;
		});
		session.waitTicks(5);
		context.runOnClient(client -> {
			client.player.setYRot(-90F);
			client.player.setXRot(0F);
		});
		if (stage.flies()) {
			context.getInput().holdKeyFor(options -> options.keyJump, 4);
			session.waitTicks(2);
			check(Kit.ask(session, server -> mount.isFlying()), "it did not take to the air");
		}
		context.getInput().holdKey(options -> options.keyUp);
		double reached = -7;
		for (int tick = 0; tick < 120 && reached < 4; tick++) {
			session.waitTicks(1);
			reached = Kit.ask(session, server -> mount.getX() - middle.getX() - 0.5);
		}
		context.getInput().releaseKey(options -> options.keyUp);
		Kit.ask(session, server -> {
			session.player().stopRiding();
			mount.discard();
			return null;
		});
		session.waitTicks(3);
		return reached;
	}

	/** Every other stalk, as chorus grows: side by side they would bring each other down, and this leaves no straight way between. */
	private static List<BlockPos> thicket(BlockPos middle) {
		return wallCells(middle).stream().filter(at -> (at.getX() - middle.getX() + at.getZ() - middle.getZ()) % 2 == 0).toList();
	}

	private static List<BlockPos> wallCells(BlockPos middle) {
		List<BlockPos> cells = new ArrayList<>();
		for (int east = -1; east <= 1; east++) {
			for (int south = -HALF; south <= HALF; south++) {
				for (int up = 0; up < 8; up++) cells.add(middle.offset(east, up, south));
			}
		}
		return cells;
	}

	private static void wall(Smoke.Session session, BlockPos middle, boolean chorus) {
		Kit.ask(session, server -> {
			for (BlockPos at : wallCells(middle)) server.overworld().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
			for (BlockPos at : chorus ? thicket(middle) : wallCells(middle)) {
				if (chorus && at.getY() == middle.getY()) server.overworld().setBlockAndUpdate(at.below(), Blocks.END_STONE.defaultBlockState());
				BlockState state = !chorus ? Blocks.STONE.defaultBlockState()
					: at.getY() == middle.getY() + 7 ? Blocks.CHORUS_FLOWER.defaultBlockState().setValue(ChorusFlowerBlock.AGE, 5) : Blocks.CHORUS_PLANT.defaultBlockState();
				server.overworld().setBlockAndUpdate(at, state);
			}
			return null;
		});
	}
}
