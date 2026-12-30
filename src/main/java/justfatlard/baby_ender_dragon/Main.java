package justfatlard.baby_ender_dragon;

import justfatlard.baby_ender_dragon.integration.EggTips;
import justfatlard.baby_ender_dragon.integration.HatchlingTips;
import justfatlard.pandorical.api.PandoricalApi;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The dragon egg hatches in lava. See {@link Incubation} for the egg, {@link Stage} for what it grows
 * through, and {@link Hatchling} for the dragon at each of them.
 */
public class Main implements ModInitializer {
	public static final String MOD_ID = "baby-ender-dragon-justfatlard";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		Hatchlings.register();
		Breed.register();
		// The models and animations, shipped to Pandorical clients with the names.
		PandoricalApi.content().registerModAssets(MOD_ID);
		ServerTickEvents.END_LEVEL_TICK.register(level -> Incubation.of(level).tick(level));

		if (FabricLoader.getInstance().isModLoaded("block-tip")) {
			EggTips.register();
			HatchlingTips.register();
		}

		LOGGER.info("[{}] The dragon egg hatches in lava, in {} minutes", MOD_ID, Incubation.HATCH_TICKS / 1200);
	}
}
