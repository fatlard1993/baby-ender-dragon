package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Incubation;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A hatchling is whoever's put its egg in the lava, not whoever's is standing nearest when it hatches. */
public final class EggsKnowWhoseTheyAre implements FabricClientGameTest {
	private static final UUID FRIEND = UUID.fromString("5f0c4a4e-6d3a-4c0b-9a55-1f1e6d5f7b11");

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos[] eggs = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos at = Kit.floor(session, level, 6, 6).below();
				Player friend = FakePlayer.get(level, new GameProfile(FRIEND, "Friend"));
				BlockPos[] spots = {at.offset(-4, 0, 0), at, at.offset(4, 0, 0)};
				for (BlockPos spot : spots) {
					level.setBlockAndUpdate(spot.east(), Blocks.LAVA.defaultBlockState());
					level.setBlockAndUpdate(spot, Blocks.AIR.defaultBlockState());
				}
				setDown(level, friend, spots[0]);
				setDown(level, session.player(), spots[1]);
				// Nobody's hand: the nearest player's.
				level.setBlockAndUpdate(spots[2], Blocks.DRAGON_EGG.defaultBlockState());
				return spots;
			});
			session.waitTicks(20);
			Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				Incubation eggsNow = Incubation.of(level);
				var kept = Incubation.CODEC.encodeStart(JsonOps.INSTANCE, eggsNow).getOrThrow();
				Incubation back = Incubation.CODEC.parse(JsonOps.INSTANCE, kept).getOrThrow();
				for (BlockPos egg : eggs) {
					check(eggsNow.warmth(egg) >= 0, "an egg set down beside lava is not warming");
					check(back.warmth(egg) == eggsNow.warmth(egg), "a saved egg forgets how warm it is");
				}
				check(FRIEND.equals(back.owner(eggs[0])), "a saved egg forgets whose it is");
				return null;
			});
			hatch(session, eggs[0], theirs -> check(theirs.isTame() && theirs.getOwnerReference() != null
				&& FRIEND.equals(theirs.getOwnerReference().getUUID()), "a friend's egg hatched a dragon that is not the friend's but " + theirs.getOwnerReference()));
			hatch(session, eggs[1], mine -> check(mine.isOwnedBy(session.player()), "a player's own egg hatched a dragon that is not theirs"));
			hatch(session, eggs[2], nobodys -> check(nobodys.isOwnedBy(session.player()),
				"an egg nobody set down hatched a dragon that did not take to the player by it"));
		});
		Kit.passed("EggsKnowWhoseTheyAre");
	}

	private static void setDown(ServerLevel level, Player by, BlockPos at) {
		ItemStack egg = new ItemStack(Items.DRAGON_EGG);
		var hit = new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false);
		var placed = ((BlockItem) Items.DRAGON_EGG).place(new BlockPlaceContext(by, InteractionHand.MAIN_HAND, egg, hit));
		check(placed.consumesAction() && level.getBlockState(at).is(Blocks.DRAGON_EGG), "the egg could not be set down: " + placed);
	}

	/** One at a time, and each gone before the next: a hatchling walks to its owner, past the other eggs. */
	private static void hatch(Smoke.Session session, BlockPos egg, Consumer<Hatchling> then) {
		Kit.ask(session, server -> {
			Incubation.of(server.overworld()).setWarmth(egg, Incubation.HATCH_TICKS - 20);
			return null;
		});
		session.waitTicks(60);
		Kit.ask(session, server -> {
			List<Hatchling> babies = server.overworld().getEntitiesOfClass(Hatchling.class, new AABB(egg).inflate(12));
			check(babies.size() == 1, "the egg hatched " + babies.size() + " hatchlings");
			then.accept(babies.getFirst());
			babies.getFirst().discard();
			return null;
		});
	}
}
