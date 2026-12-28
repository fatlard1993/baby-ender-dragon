package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.util.ArrayList;
import java.util.List;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * With Better Companions and Amethyst Door among the mods, one that has been ridden goes along into
 * its owner's geode and back out, whether they got off first or went straight from its back, and one
 * told to stay does not.
 */
public final class HatchlingsComeAlong implements FabricClientGameTest {
	private static Hatchling dragon;

	private enum How { GOT_OFF, FROM_ITS_BACK, TOLD_TO_STAY }

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!FabricLoader.getInstance().isModLoaded("better-companions-justfatlard") || !FabricLoader.getInstance().isModLoaded("amethyst-door-justfatlard")) return;
		List<String> wrong = new ArrayList<>();
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			for (Stage stage : new Stage[] {Stage.ADOLESCENT, Stage.YOUNG_ADULT}) {
				for (How how : How.values()) trip(session, stage, how, wrong);
			}
		});
		check(wrong.isEmpty(), String.join("; ", wrong));
		Kit.passed("HatchlingsComeAlong");
	}

	private static void trip(Smoke.Session session, Stage stage, How how, List<String> wrong) {
		BlockPos home = Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			player.getInventory().clearContent();
			BlockPos at = Kit.floor(session, server.overworld(), 0, 9);
			player.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
			dragon = Kit.spawn(server.overworld(), stage, at, -3, 0);
			dragon.tame(player);
			dragon.breakIn();
			dragon.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			// A click, as it arrives from a player's game: once for each hand.
			dragon.interact(player, InteractionHand.MAIN_HAND, net.minecraft.world.phys.Vec3.ZERO);
			dragon.interact(player, InteractionHand.OFF_HAND, net.minecraft.world.phys.Vec3.ZERO);
			return at;
		});
		session.waitTicks(10);
		Kit.ask(session, server -> {
			check(session.player().getVehicle() == dragon, stage + " did not take its owner up");
			if (how != How.FROM_ITS_BACK) session.player().stopRiding();
			if (how == How.TOLD_TO_STAY) dragon.setOrderedToSit(true);
			return null;
		});
		session.waitTicks(10);
		Kit.ask(session, server -> {
			try {
				// A geode of their own, as going through an amethyst door once gives a player.
				Class<?> vault = Class.forName("justfatlard.amethyst_door.PocketVault");
				vault.getMethod("plotFor", java.util.UUID.class).invoke(vault.getMethod("get", net.minecraft.server.MinecraftServer.class).invoke(null, server), session.player().getUUID());
				Class.forName("justfatlard.amethyst_door.AmethystDoorBlock").getMethod("visit", ServerPlayer.class).invoke(null, session.player());
			} catch (ReflectiveOperationException e) {
				throw new AssertionError("no way into the geode", e);
			}
			return null;
		});
		session.waitTicks(40);
		Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			check(player.level() != server.overworld(), "the player never reached their geode");
			String seen = found(server.getAllLevels(), player);
			boolean along = seen.equals("along");
			if (along == (how == How.TOLD_TO_STAY)) wrong.add(stage + ", " + how + ": going into the geode it was " + seen);
			player.teleportTo(server.overworld(), home.getX() + 0.5, home.getY(), home.getZ() + 0.5, java.util.Set.of(), 0F, 0F, true);
			return null;
		});
		session.waitTicks(40);
		Kit.ask(session, server -> {
			String seen = found(server.getAllLevels(), session.player());
			if (!seen.equals("along")) wrong.add(stage + ", " + how + ": home again it was " + seen);
			for (ServerLevel level : server.getAllLevels()) if (level.getEntity(dragon.getUUID()) instanceof Entity there) there.discard();
			return null;
		});
		session.waitTicks(5);
	}

	private static String found(Iterable<ServerLevel> levels, ServerPlayer player) {
		for (ServerLevel level : levels) {
			Entity there = level.getEntity(dragon.getUUID());
			if (there == null) continue;
			if (level != player.level()) return "left in " + level.dimension().identifier();
			if (there.distanceTo(player) > 16) return there.distanceTo(player) + " blocks away";
			if (there.isInWall()) return "stuck in a wall";
			return "along";
		}
		return "nowhere";
	}
}
