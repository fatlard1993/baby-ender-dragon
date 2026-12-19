package justfatlard.baby_ender_dragon.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Models;
import justfatlard.pandorical.gametest.Pictures;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/**
 * Every stage's model reaches a Pandorical client and is built, and its walk moves its legs and its
 * wings: posed at two points in a stride, each of those parts is turned differently. Pandorical drops
 * a bone its model lacks without a word, so a misnamed one would otherwise leave a limb still and pass
 * (the generator refuses to write one, and this is the check that it held). With -Ppictures, all four
 * stand in a row in the run folder, smallest first, the two that can be ridden saddled, for looking
 * the models and the saddle over.
 */
public final class HatchlingsAreDrawn implements FabricClientGameTest {

	private static final List<String> STRIDING = List.of("left_front_leg", "right_hind_leg", "left_wing", "right_wing");

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			server.waitFor(s -> PandoricalApi.isContentReady(connection.getServerPlayer()));
			server.runCommand("gamemode creative @a");
			Pictures.stage(context, server, Pictures.MORNING);

			BlockPos base = server.computeOnServer(s -> Pictures.ground(s.overworld(),
				connection.getServerPlayer().getBlockX() + 4, connection.getServerPlayer().getBlockZ()));
			int[] ids = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				Pictures.clearAround(level, base, 10, 8);
				int[] made = new int[Stage.values().length];
				double x = -6;
				for (Stage stage : Stage.values()) {
					Hatchling hatchling = Kit.spawn(level, stage, base, x, 0);
					hatchling.setNoAi(true);
					hatchling.snapTo(hatchling.getX(), hatchling.getY(), hatchling.getZ(), 90F, 0F);
					hatchling.setYHeadRot(90F);
					hatchling.setYBodyRot(90F);
					if (stage.rideable()) hatchling.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
					made[stage.ordinal()] = hatchling.getId();
					x += 1.5 + stage.width * 2;
				}
				return made;
			});
			context.waitFor(client -> {
				for (int id : ids) if (client.level.getEntity(id) == null) return false;
				return true;
			});

			Vec3 middle = Vec3.atBottomCenterOf(base).add(0, 1.0, 0);
			Pictures.look(server, middle.add(0, 2.5, 11), middle);
			Pictures.settle(context, connection);
			// A body is built the first time it is drawn after its model has arrived.
			context.waitFor(client -> {
				for (int id : ids) if (Models.posedBody(client.level.getEntity(id), 0F, 0F) == null) return false;
				return true;
			});

			String wrong = context.computeOnClient(client -> {
				List<String> faults = new ArrayList<>();
				for (Stage stage : Stage.values()) {
					Entity hatchling = client.level.getEntity(ids[stage.ordinal()]);
					Map<String, Float> early = turns(Models.posedBody(hatchling, 1F, 0.25F));
					Map<String, Float> late = turns(Models.posedBody(hatchling, 1F, 0.75F));
					for (String part : STRIDING) {
						if (!early.containsKey(part)) faults.add(stage.id + " has no " + part);
						else if (Math.abs(early.get(part) - late.get(part)) < 1.0E-3F) faults.add(stage.id + "'s " + part + " does not move as it walks");
					}
				}
				return String.join("; ", faults);
			});
			check(wrong.isEmpty(), wrong);

			if (Pictures.wanted()) {
				Pictures.frame(context, connection, "hatchlings-side");
				Pictures.look(server, middle.add(-9, 4, 6), middle.add(-2, 0, 0));
				Pictures.settle(context, connection);
				Pictures.frame(context, connection, "hatchlings-quarter");
				Vec3 saddled = server.computeOnServer(s -> s.overworld().getEntity(ids[Stage.YOUNG_ADULT.ordinal()]).position());
				Pictures.look(server, saddled.add(-3, 4.5, 3.5), saddled.add(0, 1.5, 0));
				Pictures.settle(context, connection);
				Pictures.frame(context, connection, "hatchlings-saddle");
			}
		}
		context.waitTicks(10);
		Kit.passed("HatchlingsAreDrawn");
	}

	/** How far each striding part is turned, summed over its three axes; absent if the model lacks it. */
	private static Map<String, Float> turns(ModelPart root) {
		Map<String, Float> turns = new HashMap<>();
		Function<String, ModelPart> parts = root.createPartLookup();
		for (String name : STRIDING) {
			ModelPart part = parts.apply(name);
			if (part != null) turns.put(name, part.xRot + part.yRot + part.zRot);
		}
		return turns;
	}
}
