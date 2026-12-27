package justfatlard.baby_ender_dragon.gametest;

import justfatlard.baby_ender_dragon.Incubation;
import justfatlard.block_tip.api.BlockTipApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.Hud;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static justfatlard.baby_ender_dragon.gametest.Kit.check;

/** An egg says it has started warming, how long it has to go when touched and on its card, when it goes cold and when it hatches. */
public final class EggsSayHowWarm implements FabricClientGameTest {
	private static final int NARROWEST = 320;

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, Kit.MOD_ID, session -> {
			Kit.prepare(session);
			BlockPos egg = Kit.ask(session, server -> {
				ServerLevel level = server.overworld();
				BlockPos at = Kit.floor(session, level, 6, 5).below();
				level.setBlockAndUpdate(at, Blocks.DRAGON_EGG.defaultBlockState());
				return at;
			});
			session.waitTicks(10);
			String card = card(session, egg);
			check(card.contains("lava"), "a cold egg's card says '" + card + "', and nothing of lava");

			Kit.ask(session, server -> server.overworld().setBlockAndUpdate(egg.east(), Blocks.LAVA.defaultBlockState()));
			session.waitTicks(15);
			said(context, "20");
			card = card(session, egg);
			check(card.contains("20 minutes"), "an egg that has just started warming has a card saying '" + card + "'");

			Kit.ask(session, server -> {
				Incubation.of(server.overworld()).setWarmth(egg, Incubation.HATCH_TICKS / 2 + 400);
				var hit = new BlockHitResult(Vec3.atCenterOf(egg).add(0, 0.5, 0), Direction.UP, egg, false);
				session.player().gameMode.useItemOn(session.player(), server.overworld(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
				return null;
			});
			session.waitTicks(3);
			said(context, "10");
			float grown = Kit.ask(session, server -> BlockTipApi.grownFraction(server.overworld(), egg, server.overworld().getBlockState(egg), session.player()));
			check(grown > 0.5F && grown < 0.6F, "the card's bar is at " + grown + " for an egg just over half warm");
			context.takeScreenshot("egg-warming");

			Kit.ask(session, server -> server.overworld().setBlockAndUpdate(egg.east(), Blocks.STONE.defaultBlockState()));
			session.waitTicks(25);
			said(context, "cold");

			Kit.ask(session, server -> server.overworld().setBlockAndUpdate(egg.east(), Blocks.LAVA.defaultBlockState()));
			session.waitTicks(15);
			Kit.ask(session, server -> {
				Incubation.of(server.overworld()).setWarmth(egg, Incubation.HATCH_TICKS - 20);
				return null;
			});
			session.waitTicks(25);
			said(context, "hatched");
		});
		Kit.passed("EggsSayHowWarm");
	}

	private static String card(Smoke.Session session, BlockPos egg) {
		return Kit.ask(session, server -> {
			ServerLevel level = server.overworld();
			return String.join(" ", BlockTipApi.tipsFor(level, egg, level.getBlockState(egg), session.player(), "minecraft:dragon_egg").stream().map(BlockTipApi.Tip::line).toList());
		});
	}

	/** What is above the hotbar holds this, in words rather than a key, and fits the narrowest screen. */
	private static void said(ClientGameTestContext context, String part) {
		String wrong = context.computeOnClient(client -> {
			Component notice;
			try {
				var field = Hud.class.getDeclaredField("overlayMessageString");
				field.setAccessible(true);
				notice = (Component) field.get(client.gui.hud);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
			if (notice == null) return "nothing was said, waiting for '" + part + "'";
			int width = client.font.width(notice);
			if (width > NARROWEST) return width + " across: " + notice.getString();
			return notice.getString().contains(part) && notice.getString().contains("egg ") ? "" : "'" + notice.getString() + "' was said, and nothing of '" + part + "'";
		});
		check(wrong.isEmpty(), wrong);
	}
}
