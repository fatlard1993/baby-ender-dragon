package justfatlard.baby_ender_dragon;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.PowerParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/**
 * Dragon eggs warming in lava, and how warm each has got.
 *
 * <p>An egg with lava against any of its faces warms; one that has been warm for {@link #HATCH_TICKS}
 * hatches a baby dragon where it sat. Like a dried ghast in water, it counts only while somebody is
 * near enough for its chunk to tick, and it shows its progress: wisps of the End rise off it, thicker
 * as it warms, and it cracks at each quarter, and whoever is by is told how long it has to go. Take it out of the lava, or the lava away from it, and it
 * goes cold and starts again.
 *
 * <p>The vanilla egg is untouched, and another {@link Breed}'s is its own mod's block; an egg is noticed when the game ticks it as a falling
 * block, which it does whenever it is placed and whenever anything beside it changes, lava flowing in
 * included. Saved per level, because twenty minutes outlasts many a session.
 */
public final class Incubation extends SavedData {
	private static final String STORAGE_KEY = "baby-ender-dragon:incubation";

	/** Twenty minutes, as long as a dried ghast takes to come round in water. */
	public static final int HATCH_TICKS = 20 * 60 * 20;
	private static final int TICK_EVERY = 20;
	/** Whoever is this close when it hatches is who it belongs to. */
	private static final double OWNER_RANGE = 16.0;

	private record Saved(long pos, int warmth) {
		static final Codec<Saved> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.LONG.fieldOf("pos").forGetter(Saved::pos),
			Codec.INT.fieldOf("warmth").forGetter(Saved::warmth)
		).apply(instance, Saved::new));
	}

	public static final Codec<Incubation> CODEC = Saved.CODEC.listOf()
		.xmap(Incubation::fromSaved, Incubation::toSaved);

	private static final SavedDataType<Incubation> TYPE = new SavedDataType<>(
		Identifier.parse(STORAGE_KEY), Incubation::new, CODEC, DataFixTypes.LEVEL);

	/** Egg position to ticks spent warm. */
	private final Long2IntOpenHashMap warming = new Long2IntOpenHashMap();

	public static Incubation of(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	private static Incubation fromSaved(List<Saved> saved) {
		Incubation incubation = new Incubation();
		for (Saved egg : saved) incubation.warming.put(egg.pos(), egg.warmth());
		return incubation;
	}

	private List<Saved> toSaved() {
		return warming.long2IntEntrySet().stream().map(e -> new Saved(e.getLongKey(), e.getIntValue())).toList();
	}

	/** Ticks this egg has been warm, or -1 if it is not warming. */
	public int warmth(BlockPos pos) {
		return warming.getOrDefault(pos.asLong(), -1);
	}

	/** For tests: as warm as this, already. */
	public void setWarmth(BlockPos pos, int warmth) {
		warming.put(pos.asLong(), warmth);
		setDirty();
	}

	public static boolean inLava(ServerLevel level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (level.getFluidState(pos.relative(side)).is(FluidTags.LAVA)) return true;
		}
		return false;
	}

	/** The game has ticked the egg at {@code pos}: if it sits in lava, it starts warming. */
	public void consider(ServerLevel level, BlockPos pos) {
		if (warming.containsKey(pos.asLong()) || !inLava(level, pos)) return;
		warming.put(pos.asLong(), 0);
		setDirty();
		level.playSound(null, pos, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 0.6F);
		tell(level, pos, Component.translatable("baby-ender-dragon-justfatlard.egg.warming", minutesLeft(0)));
	}

	/** Whole minutes until an egg this warm hatches, never none. */
	public static int minutesLeft(int warmth) {
		return Math.max(1, Math.ceilDiv(HATCH_TICKS - warmth, 1200));
	}

	/** To whoever is by this egg: how long it has to go. */
	public void tellHowWarm(ServerLevel level, BlockPos pos) {
		int warmth = warmth(pos);
		if (warmth >= 0) tell(level, pos, Component.translatable("baby-ender-dragon-justfatlard.egg.left", minutesLeft(warmth)));
	}

	/** Above the hotbar of everybody near enough to be who it hatches for. */
	private static void tell(ServerLevel level, BlockPos pos, Component said) {
		for (ServerPlayer player : level.players()) {
			if (player.position().closerThan(Vec3.atCenterOf(pos), OWNER_RANGE)) player.sendOverlayMessage(said);
		}
	}

	public void tick(ServerLevel level) {
		if (warming.isEmpty() || level.getGameTime() % TICK_EVERY != 0) return;
		ObjectIterator<Long2IntMap.Entry> eggs = warming.long2IntEntrySet().fastIterator();
		while (eggs.hasNext()) {
			Long2IntMap.Entry egg = eggs.next();
			BlockPos pos = BlockPos.of(egg.getLongKey());
			if (!level.isPositionEntityTicking(pos)) continue;
			BlockState state = level.getBlockState(pos);
			Breed<?> breed = Breed.ofEgg(state);
			if (breed == null || !inLava(level, pos)) {
				eggs.remove();
				setDirty();
				if (breed != null) tell(level, pos, Component.translatable("baby-ender-dragon-justfatlard.egg.cold"));
				continue;
			}
			int before = egg.getIntValue();
			int warmth = before + TICK_EVERY;
			if (warmth >= HATCH_TICKS) {
				eggs.remove();
				setDirty();
				hatch(level, pos, state, breed);
				continue;
			}
			egg.setValue(warmth);
			setDirty();
			stir(level, pos, before, warmth);
		}
	}

	/** Wisps of the End off the shell, more as it warms, and a crack at each quarter. */
	private static void stir(ServerLevel level, BlockPos pos, int before, int warmth) {
		float progress = warmth / (float) HATCH_TICKS;
		int wisps = 6 + (int) (progress * 14);
		level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
			wisps, 0.25, 0.3, 0.25, 0.4);
		if (level.getRandom().nextFloat() < 0.3F + progress) {
			level.sendParticles(PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.0F), pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5,
				1, 0.15, 0.1, 0.15, 0.01);
		}
		int quarter = HATCH_TICKS / 4;
		if (before / quarter != warmth / quarter) {
			level.playSound(null, pos, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.BLOCKS, 1.0F, 0.7F);
			tell(level, pos, Component.translatable("baby-ender-dragon-justfatlard.egg.cracks", minutesLeft(warmth)));
		}
	}

	/** The shell breaks, and a baby dragon stands in the lava where it was. */
	private static void hatch(ServerLevel level, BlockPos pos, BlockState egg, Breed<?> breed) {
		level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(egg));
		level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		level.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 1.0F, 0.8F);

		Hatchling baby = Hatchlings.type(Stage.BABY).create(level, EntitySpawnReason.TRIGGERED);
		if (baby == null) return;
		baby.setBreed(breed.id());
		baby.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360F, 0F);
		baby.setPersistenceRequired();
		Player near = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, OWNER_RANGE, false);
		if (near != null) baby.tame(near);
		level.addFreshEntity(baby);
		tell(level, pos, Component.translatable("baby-ender-dragon-justfatlard.egg.hatched"));
		level.playSound(null, pos, SoundEvents.ENDER_DRAGON_AMBIENT, SoundSource.NEUTRAL, 0.4F, Stage.BABY.pitch);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
			40, 0.4, 0.4, 0.4, 0.1);
	}
}
