package justfatlard.baby_ender_dragon.gametest;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

import java.util.List;
import justfatlard.baby_ender_dragon.Breed;
import justfatlard.baby_ender_dragon.Hatchling;
import justfatlard.baby_ender_dragon.Stage;
import justfatlard.block_tip.Sighted;
import justfatlard.block_tip.api.BlockTipApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Looking at a hatchling of any age, or of another mod's breed, shows its egg for a picture and a meat that mends it. */
public final class HatchlingsOnTheCard implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			for (Stage stage : Stage.values()) {
				look(context, session, stage, Breed.ENDER.id(), "minecraft:dragon_egg");
				look(context, session, stage, GravelDragons.ID, "minecraft:gravel");
			}
		});
		Kit.passed("HatchlingsOnTheCard");
	}

	private static void look(ClientGameTestContext context, Smoke.Session session, Stage stage, Identifier breed, String egg) {
		String what = stage + " of " + breed;
		BlockPos at = Kit.ask(session, server -> {
			BlockPos floor = Kit.floor(session, server.overworld(), 6, 9);
			session.player().teleportTo(floor.getX() - 1.5, floor.getY(), floor.getZ() + 0.5);
			return floor;
		});
		Kit.command(session, "summon baby-ender-dragon-justfatlard:" + stage.id + " " + (at.getX() + 0.5) + " " + at.getY() + " " + (at.getZ() + 0.5) + " {NoAI:1b,breed:\"" + breed + "\"}");
		session.waitTicks(10);
		if (breed.equals(Breed.ENDER.id())) {
			context.waitTicks(10);
			Kit.ask(session, server -> face(session.player()));
			context.waitTicks(10);
			context.takeScreenshot("card-" + stage.id);
		}
		Kit.ask(session, server -> {
			ServerPlayer player = session.player();
			Hatchling dragon = face(player);
			check(dragon.breed().equals(breed), what + " came out as " + dragon.breed());
			Sighted card = Sighted.inFrontOf(player);
			check(card.nameKey().contains(stage.id), "looking at " + what + " names " + card.nameKey());
			check(card.itemId().equals(egg), what + " is drawn as '" + card.itemId() + "', not its egg, " + egg);
			List<BlockTipApi.Tip> foods = card.details();
			check(!foods.isEmpty(), what + "'s card shows nothing it eats");
			Item food = BuiltInRegistries.ITEM.getValue(Identifier.parse(foods.getFirst().icon()));
			check(new ItemStack(food).is(ItemTags.MEAT), what + "'s card shows it eating " + foods.getFirst().icon());
			dragon.discard();
			return null;
		});
		session.waitTicks(3);
	}

	private static Hatchling face(ServerPlayer player) {
		Hatchling dragon = player.level().getEntitiesOfClass(Hatchling.class, player.getBoundingBox().inflate(8)).getFirst();
		player.lookAt(EntityAnchorArgument.Anchor.EYES, dragon.getBoundingBox().getCenter());
		return dragon;
	}
}
