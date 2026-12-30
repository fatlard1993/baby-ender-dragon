package justfatlard.baby_ender_dragon;

import justfatlard.pandorical.MountPolicy;
import justfatlard.pandorical.api.PandoricalApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A young ender dragon, at whichever {@link Stage} its type says.
 *
 * <p>It belongs to whoever was there when it hatched, or failing anyone, the first player to come
 * near it. It follows them, sits when told, and fights whatever fights them. It grows a stage at a
 * time while it is loaded, and a golden dandelion holds it at the stage it is, as it holds a baby
 * animal; a second one lets it grow again. Past the last stage it is the ender dragon, and owns
 * nobody.
 *
 * <p>One of another {@link Breed} is the same in all of this but its skin and what it is at the end.
 *
 * <p><b>Riding.</b> From the adolescent on it takes a saddle. Its rider's game has no class for it
 * (Pandorical draws it from a model), so nothing on the rider's side can move it: the server steers
 * it from the keys the rider holds, which every client sends, and from where the rider looks. That
 * is why it names no controlling passenger: naming one hands the vehicle's position to the rider's
 * client, which here has nothing to simulate it with. See Big Boats, which learned this first.
 */
public class Hatchling extends TamableAnimal {
	/** How long the dandelion's particles show, and its cooldown: the tadpole's. */
	private static final int LOCK_PARTICLE_TICKS = 40;
	private static final int ROOM_CHECK_EVERY = 20;
	/** A wild hatchling takes to the first player this close. */
	private static final double IMPRINT_RANGE = 8.0;
	/** Over the walking speed, holding sprint. */
	private static final double SPRINT = 1.6;
	/** Blocks a tick in the air, at full tilt: a little faster than a horse at a gallop. */
	private static final double FLY_SPEED = 0.7;
	/** How much of the wanted velocity is taken each tick: the dragon's weight in the turn. */
	private static final double FLY_RESPONSE = 0.12;
	/** Degrees a tick on the strafe keys, where those steer: a horse's, from Pandorical's own steering of one. */
	private static final float TURN_RATE = 10.0F;
	/** Slowing down, more of it: let go of, it checks itself in a block or two rather than coasting on. */
	private static final double FLY_BRAKE = 0.25;

	/** Which dragon it is. Kept as an id, so one whose mod is away for a while is still itself when it is back. */
	private Identifier breed = Breed.ENDER.id();
	/** Whether the players watching have been told its skin: they forget it when it unloads. */
	private boolean skinShown;
	/** Ticks lived in this stage. */
	private int grown;
	/** Held at this stage by a golden dandelion. */
	private boolean locked;
	private int lockParticles;
	/** Ridden and in the air. Only a stage that {@link Stage#flies() flies} ever sets it. */
	private boolean flying;
	/** Broken in to the saddle: it carries its owner where they steer rather than throwing them. */
	private boolean broken;
	/** How used to a rider it has grown, out of 100: the chance a wild ride ends with it broken in. */
	private int temper;
	/** Ticks left of a wild ride, while an unbroken hatchling tries to shake its rider. */
	private int bucking;
	private int buckTurn;
	/** Between bites with a rider up: what it takes between them on foot. */
	private static final int BITE_EVERY = 20;
	private int biteIn;
	/** Health back for each point a meal is worth to a player: a wolf's. */
	private static final float HEAL_PER_NUTRITION = 2F;
	/** Ticks a second hand's click may come after the first's and still be the same click. */
	private static final int SAME_CLICK = 3;
	/** The game time it last did something for a click: ate, wore, stayed, came or carried. */
	private long answeredAt = -SAME_CLICK;
	/** What the players watching have been told it wears, or null for nothing: they forget it when it unloads. */
	private @Nullable Identifier wornShown;

	public Hatchling(EntityType<? extends Hatchling> type, Level level) {
		super(type, level);
		// Born in lava: it walks it as a strider does, and fire is nothing to it.
		this.setPathfindingMalus(PathType.LAVA, 0.0F);
		this.setPathfindingMalus(PathType.FIRE_IN_NEIGHBOR, 0.0F);
		this.setPathfindingMalus(PathType.FIRE, 0.0F);
		if (stage().flies()) this.moveControl = new FlyingMoveControl(this, 10, false);
	}

	public static AttributeSupplier.Builder createAttributes(Stage stage) {
		AttributeSupplier.Builder attributes = Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, stage.health)
			.add(Attributes.MOVEMENT_SPEED, stage.speed)
			.add(Attributes.ATTACK_DAMAGE, stage.damage)
			.add(Attributes.FOLLOW_RANGE, 24.0)
			// A saddled one carries its rider up a block, as a horse does.
			.add(Attributes.STEP_HEIGHT, stage.rideable() ? 1.0 : 0.6);
		if (stage.flies()) attributes.add(Attributes.FLYING_SPEED, 0.6);
		return attributes;
	}

	public Stage stage() {
		return Hatchlings.stage(this.getType());
	}

	public Identifier breed() {
		return breed;
	}

	void setBreed(Identifier breed) {
		this.breed = breed;
	}

	public boolean isLocked() {
		return locked;
	}

	public int grown() {
		return grown;
	}

	/** For tests and commands: how far into this stage it is. */
	public void setGrown(int grown) {
		this.grown = grown;
	}

	public boolean isBroken() {
		return broken;
	}

	public int temper() {
		return temper;
	}

	public boolean isBucking() {
		return bucking > 0;
	}

	public void breakIn() {
		broken = true;
	}

	public boolean isFlying() {
		return flying;
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		if (!stage().flies()) {
			return new GroundPathNavigation(this, level) {
				@Override
				protected PathFinder createPathFinder(int maxVisitedNodes) {
					this.nodeEvaluator = new ChorusGivesWay.Walking();
					return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
				}
			};
		}
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level) {
			@Override
			protected PathFinder createPathFinder(int maxVisitedNodes) {
				this.nodeEvaluator = new ChorusGivesWay.Flying();
				return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
			}
		};
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		return navigation;
	}

	@Override
	protected void registerGoals() {
		Stage stage = stage();
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		if (stage.fights()) this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
		this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0, followFrom(stage), near(stage)));
		this.goalSelector.addGoal(6, stage.flies()
			? new WaterAvoidingRandomFlyingGoal(this, 1.0)
			: new WaterAvoidingRandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

		if (!stage.fights()) {
			this.goalSelector.addGoal(3, new PanicGoal(this, 1.4));
			return;
		}
		this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
		this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
	}

	// ---- Following. A pet is taken for wolf-sized: it jumps to its owner from twelve blocks off, and
	// lands two or three from them. One big enough to ride sets out only about there, so it would
	// jump every time, and its neck and wings would land across its owner's face.

	/** How near it comes: a little further off as it grows, so a ravager-sized one is not underfoot. */
	private static float near(Stage stage) {
		return 2.0F + stage.width * 2.0F;
	}

	private static float followFrom(Stage stage) {
		return near(stage) + 6.0F;
	}

	/** Blocks more than it sets out at before a big one jumps though it is getting closer. */
	private static final float LAGGING = 12.0F;
	/** Ticks without getting closer before a big one is taken to be stuck. */
	private static final int STUCK = 100;
	/** Blocks off at which a big one lands wherever it can sooner than be left behind. */
	private static final float LOST = 48.0F;
	private double closest = Double.MAX_VALUE;
	private int closestAt;
	private int askedAt;

	@Override
	public boolean shouldTryTeleportToOwner() {
		boolean far = super.shouldTryTeleportToOwner();
		LivingEntity owner = this.getOwner();
		if (!stage().rideable() || !far || owner == null) return far;
		double off = this.distanceTo(owner);
		// Not asked lately: it was near, or sitting, and has only now set out.
		if (this.tickCount - askedAt > 20 || off < closest - 0.5) {
			closest = off;
			closestAt = this.tickCount;
		}
		askedAt = this.tickCount;
		return off >= followFrom(stage()) + LAGGING || this.tickCount - closestAt >= STUCK;
	}

	@Override
	public void tryToTeleportToOwner() {
		LivingEntity owner = this.getOwner();
		if (!stage().rideable() || owner == null) {
			super.tryToTeleportToOwner();
			return;
		}
		if (landNear(owner)) return;
		if (this.distanceTo(owner) >= LOST) super.tryToTeleportToOwner();
	}

	private static final int[] HEIGHTS = {0, 1, -1, 2, -2};

	/** No nearer than it would have walked, and behind them if there is room for it there. */
	private boolean landNear(LivingEntity owner) {
		for (int tried = 0; tried < 40; tried++) {
			double spread = tried < 20 ? 120 : 360;
			double turn = Math.toRadians(owner.getYRot() + 180 + (this.random.nextDouble() - 0.5) * spread);
			double out = near(stage()) + 1 + this.random.nextDouble() * 3;
			for (int up : HEIGHTS) {
				if (land(owner, BlockPos.containing(owner.getX() - Math.sin(turn) * out, owner.getY() + up, owner.getZ() + Math.cos(turn) * out))) return true;
			}
		}
		return false;
	}

	private boolean land(LivingEntity owner, BlockPos at) {
		PathType there = WalkNodeEvaluator.getPathTypeStatic(this, at);
		boolean airborne = stage().flies() && !owner.onGround() && there == PathType.OPEN;
		if (there != PathType.WALKABLE && !airborne) return false;
		Vec3 spot = Vec3.atBottomCenterOf(at);
		if (!this.level().noCollision(this, this.getBoundingBox().move(spot.subtract(this.position())))) return false;
		this.snapTo(spot.x, spot.y, spot.z, this.getYRot(), this.getXRot());
		this.navigation.stop();
		closest = Double.MAX_VALUE;
		return true;
	}

	/** A wolf's manners: nobody's pet or horse, and nothing that blows up on whoever comes near. */
	@Override
	public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
		if (target instanceof Creeper || target instanceof Ghast || target instanceof ArmorStand) return false;
		if (target instanceof Player struck && owner instanceof Player by && !by.canHarmPlayer(struck)) return false;
		if (target instanceof AbstractHorse horse && horse.isTamed()) return false;
		return !(target instanceof TamableAnimal pet && pet.isTame());
	}

	// ---- Not an animal that breeds: it is a dragon, and it is only ever this one.

	/** What mends a hurt one; block tips show a creature's food by asking this. */
	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(ItemTags.MEAT) && stack.has(DataComponents.FOOD);
	}

	/** The egg it came from, where another creature has a spawn egg. */
	@Override
	public @Nullable ItemStack getPickResult() {
		Breed<?> known = Breed.byId(breed);
		return known == null ? super.getPickResult() : new ItemStack(known.egg());
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return null;
	}

	@Override
	public boolean canFallInLove() {
		return false;
	}

	@Override
	public boolean canStandOnFluid(FluidState fluid) {
		return fluid.is(FluidTags.LAVA);
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		// The wings are for this. Its rider is spared with it, as a vehicle's passengers are.
		return !stage().flies() && super.causeFallDamage(distance, multiplier, source);
	}

	// ---- Its voice is the ender dragon's, higher the smaller it is.

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.ENDER_DRAGON_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENDER_DRAGON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENDER_DRAGON_HURT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 240;
	}

	@Override
	protected float getSoundVolume() {
		return 0.2F + 0.15F * stage().ordinal();
	}

	@Override
	public float getVoicePitch() {
		return stage().pitch + (this.random.nextFloat() - 0.5F) * 0.2F;
	}

	// ---- Saddle

	@Override
	public boolean canUseSlot(EquipmentSlot slot) {
		if (slot == EquipmentSlot.SADDLE) return stage().rideable() && this.isAlive();
		return super.canUseSlot(slot);
	}

	// ---- Hands

	@Override
	public void setOrderedToSit(boolean sit) {
		super.setOrderedToSit(sit);
		answeredAt = this.level().getGameTime();
	}

	/** Horse armour, which only a mod puts on it, and before the click gets here. */
	@Override
	public void setItemSlot(EquipmentSlot slot, ItemStack worn) {
		super.setItemSlot(slot, worn);
		if (slot == EquipmentSlot.BODY) answeredAt = this.level().getGameTime();
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 where) {
		// The player's game does not know this creature answers, so one click arrives twice, once for
		// each hand, and the second would undo the first, here or in a mod that got to it before.
		if (hand == InteractionHand.OFF_HAND && this.level().getGameTime() - answeredAt < SAME_CLICK) return InteractionResult.SUCCESS;
		InteractionResult done = super.interact(player, hand, where);
		if (done.consumesAction()) answeredAt = this.level().getGameTime();
		return done;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);

		if (AgeableMob.canUseGoldenDandelion(held, true, lockParticles, this)) {
			if (this.level() instanceof ServerLevel) {
				AgeableMob.setAgeLocked(this, () -> locked, player, held, mob -> {
					locked = !locked;
					lockParticles = LOCK_PARTICLE_TICKS;
				});
			}
			return InteractionResult.SUCCESS;
		}

		if (!this.isTame() || !this.isOwnedBy(player)) return InteractionResult.PASS;
		Stage stage = stage();

		FoodProperties meal = mealIn(held);
		if (meal != null) {
			if (this.level() instanceof ServerLevel level) {
				held.consume(1, player);
				this.heal(HEAL_PER_NUTRITION * meal.nutrition());
				level.broadcastEntityEvent(this, (byte) 7);
				this.playSound(SoundEvents.GENERIC_EAT.value(), this.getSoundVolume(), stage.pitch);
			}
			return InteractionResult.SUCCESS;
		}

		if (wearable(held)) {
			if (this.level() instanceof ServerLevel) {
				this.setItemSlot(EquipmentSlot.SADDLE, held.consumeAndReturn(1, player));
				this.setGuaranteedDrop(EquipmentSlot.SADDLE);
				this.level().playSound(null, this, SoundEvents.HORSE_SADDLE.value(), SoundSource.NEUTRAL, 0.5F, 1.0F);
			}
			return InteractionResult.SUCCESS;
		}

		boolean mount = stage.rideable() && this.isSaddled() && !this.isVehicle() && !player.isSecondaryUseActive();
		// A click with something it wants in the other hand is for that, not for telling it to stay.
		if (!mount && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive() && wants(player.getOffhandItem())) {
			answeredAt = -SAME_CLICK;
			return InteractionResult.PASS;
		}
		if (this.level() instanceof ServerLevel) {
			if (mount) {
				this.setOrderedToSit(false);
				this.setInSittingPose(false);
				if (player.startRiding(this) && !broken) startBucking();
			} else {
				this.setOrderedToSit(!this.isOrderedToSit());
				this.setInSittingPose(this.isOrderedToSit());
				this.jumping = false;
				this.navigation.stop();
				this.setTarget(null);
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** What a hurt one would eat of this, or null. */
	private FoodProperties mealIn(ItemStack held) {
		return isFood(held) && this.getHealth() < this.getMaxHealth() ? held.get(DataComponents.FOOD) : null;
	}

	private boolean wearable(ItemStack held) {
		return stage().rideable() && held.is(Items.SADDLE) && !this.isSaddled();
	}

	private boolean wants(ItemStack held) {
		return mealIn(held) != null || wearable(held) || held.is(Items.LEAD) || held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)
			|| AgeableMob.canUseGoldenDandelion(held, true, lockParticles, this);
	}

	// ---- Growing

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) return;

		showSkin();
		showWorn();
		if (lockParticles > 0) lockParticles = AgeableMob.makeAgeLockedParticle(level, this, lockParticles, locked);
		// Ridden, it neither takes to anybody nor grows: growing up would throw the rider off. Only
		// something like Follow Me rides one untamed, and its rider is not adopting it.
		if (!this.isTame() && !this.isVehicle() && this.tickCount % 20 == 0) imprint(level);
		if (locked) return;

		// Its time still counts while ridden, and it grows once the rider is off.
		if (grown < stage().growTicks) grown++;
		else if (!this.isVehicle() && this.tickCount % ROOM_CHECK_EVERY == 0 && roomToGrow(level)) growUp(level);
	}

	/** A wild hatchling takes to the first player who comes near it, as a duckling does. */
	private void imprint(ServerLevel level) {
		Player near = level.getNearestPlayer(this, IMPRINT_RANGE);
		if (near != null && !near.isSpectator()) {
			this.tame(near);
			level.broadcastEntityEvent(this, (byte) 7);
		}
	}

	/** The next stage would not stand in a ceiling or a wall. The dragon itself flies through anything. */
	private boolean roomToGrow(ServerLevel level) {
		Stage next = stage().next();
		// Its mod is not installed: there is no dragon for it to be, so it waits rather than become another.
		if (next == null) return Breed.byId(breed) != null;
		AABB grown = Hatchlings.type(next).getDimensions().makeBoundingBox(this.position());
		return level.noCollision(this, grown);
	}

	/** Into the next stage, or past the last into the ender dragon. */
	public void growUp(ServerLevel level) {
		Stage next = stage().next();
		this.ejectPassengers();
		if (next == null) {
			Breed<?> grown = Breed.byId(breed);
			if (grown != null) becomeDragon(level, grown);
			return;
		}
		boolean tame = this.isTame();
		var owner = this.getOwnerReference();
		boolean sitting = this.isOrderedToSit();
		boolean wasBroken = broken;
		int wasTemper = temper;
		if (!next.rideable() && this.isSaddled()) this.spawnAtLocation(level, this.getItemBySlot(EquipmentSlot.SADDLE).copy());
		Hatchling older = this.convertTo(Hatchlings.type(next), ConversionParams.single(this, true, false), grownUp -> {
			if (tame) {
				grownUp.setTame(true, false);
				grownUp.setOwnerReference(owner);
			}
			grownUp.setOrderedToSit(sitting);
			grownUp.setInSittingPose(sitting);
			grownUp.setHealth(grownUp.getMaxHealth());
			grownUp.breed = this.breed;
			grownUp.broken = wasBroken;
			grownUp.temper = wasTemper;
			if (grownUp.isSaddled()) grownUp.setGuaranteedDrop(EquipmentSlot.SADDLE);
		});
		if (older != null) {
			level.playSound(null, older, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.NEUTRAL, older.getSoundVolume(), next.pitch);
			level.broadcastEntityEvent(older, (byte) 7);
		}
	}

	/** Grown: the wild dragon of its breed, every bit of it, owing nobody anything. */
	private <T extends Mob> void becomeDragon(ServerLevel level, Breed<T> breed) {
		if (this.isSaddled()) this.spawnAtLocation(level, this.getItemBySlot(EquipmentSlot.SADDLE).copy());
		this.setItemSlot(EquipmentSlot.SADDLE, ItemStack.EMPTY);
		BlockPos home = this.blockPosition();
		T dragon = this.convertTo(breed.adult(), ConversionParams.single(this, false, false), adult -> {
			breed.settle().accept(adult, home);
			adult.setPersistenceRequired();
		});
		if (dragon != null) {
			level.playSound(null, dragon, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 1.0F);
			Main.LOGGER.info("[{}] A hatchling grew into {} at {}", Main.MOD_ID, breed.id(), home.toShortString());
		}
	}

	// ---- Riding

	private void showSkin() {
		if (skinShown) return;
		skinShown = true;
		Breed<?> known = Breed.byId(breed);
		if (known == null || known == Breed.ENDER) return;
		PandoricalApi.entityModels().set(this, known.shape(stage()), known.skin(), 1.0F);
	}

	/** Its saddle, and a crown of golden dandelions while one holds it at its stage. */
	private void showWorn() {
		Identifier worn = this.isSaddled() ? locked ? Hatchlings.SADDLE_AND_CROWN : Hatchlings.SADDLE : locked ? Hatchlings.CROWN : null;
		if (java.util.Objects.equals(worn, wornShown)) return;
		wornShown = worn;
		if (worn != null) PandoricalApi.entityOverlays().set(this, worn);
		else PandoricalApi.entityOverlays().clear(this);
	}

	/** How far through this stage it is, from 0 to 1. */
	public float grownFraction() {
		return Math.min(1F, grown / (float) stage().growTicks);
	}

	/** Its rider, when the rider is its owner and it is saddled: the only one it will carry. */
	public @Nullable ServerPlayer rider() {
		if (!stage().rideable() || !this.isSaddled()) return null;
		return this.getFirstPassenger() instanceof ServerPlayer player && this.isOwnedBy(player) ? player : null;
	}

	@Override
	protected void updateControlFlags() {
		super.updateControlFlags();
		if (rider() == null) return;
		// Ridden, its own wants stand aside: the rider's keys steer it.
		this.goalSelector.setControlFlag(Goal.Flag.MOVE, false);
		this.goalSelector.setControlFlag(Goal.Flag.JUMP, false);
		this.goalSelector.setControlFlag(Goal.Flag.LOOK, false);
	}

	@Override
	public void travel(Vec3 input) {
		ServerPlayer rider = this.level().isClientSide() ? null : rider();
		if (rider == null) {
			flying = false;
			super.travel(input);
			return;
		}
		this.navigation.stop();
		Input keys = rider.getLastClientInput();
		float forward = (keys.forward() ? 1F : 0F) - (keys.backward() ? 1F : 0F);
		float strafe = (keys.left() ? 1F : 0F) - (keys.right() ? 1F : 0F);
		// Where a server has horses turn with the strafe keys and leave the rider's look alone, so does it.
		boolean reined = MountPolicy.freeLook();
		if (!reined) this.setYRot(rider.getYRot());
		else if (bucking == 0) this.setYRot(this.getYRot() - strafe * TURN_RATE);
		this.yRotO = this.getYRot();
		this.yBodyRot = this.getYRot();
		this.yHeadRot = this.getYRot();
		this.setXRot(reined && !flying ? 0F : rider.getXRot() * 0.5F);

		if (bucking > 0) {
			buck(rider);
			return;
		}

		bite();
		if (reined) strafe = 0F;
		if (stage().flies() && !flying && keys.jump()) takeOff();

		if (flying) fly(rider, keys, forward, strafe);
		else walk(keys, forward, strafe);
	}

	/** Its rider steers, so it goes after nothing, but what it would fight on foot it bites when carried within reach. */
	private void bite() {
		if (biteIn > 0) biteIn--;
		LivingEntity target = this.getTarget();
		if (biteIn > 0 || target == null || !target.isAlive() || !(this.level() instanceof ServerLevel level)) return;
		if (!this.isWithinMeleeAttackRange(target) || !this.getSensing().hasLineOfSight(target)) return;
		biteIn = BITE_EVERY;
		this.swingForAttack(InteractionHand.MAIN_HAND);
		this.doHurtTarget(level, target);
	}

	// ---- Breaking in

	private static final int BUCK_TICKS = 40;
	private static final int TEMPER_PER_THROW = 25;

	private void startBucking() {
		bucking = BUCK_TICKS + this.random.nextInt(BUCK_TICKS);
		buckTurn = 0;
		this.playSound(SoundEvents.ENDER_DRAGON_GROWL, this.getSoundVolume(), stage().pitch);
	}

	/**
	 * Unbroken, it ignores the rider's keys and tears about, turning and leaping, as a wild horse does.
	 * When the ride runs out it either accepts the rider, more likely the more often it has thrown
	 * them, or throws them again.
	 */
	private void buck(ServerPlayer rider) {
		if (--buckTurn <= 0) {
			buckTurn = 6 + this.random.nextInt(10);
			this.setYRot(this.getYRot() + (this.random.nextFloat() - 0.5F) * 180F);
			if (this.random.nextInt(3) == 0) this.playSound(SoundEvents.ENDER_DRAGON_HURT, this.getSoundVolume(), stage().pitch);
		}
		this.yRotO = this.getYRot();
		this.yBodyRot = this.getYRot();
		this.yHeadRot = this.getYRot();
		if (this.onGround() && this.random.nextInt(6) == 0) this.jumpFromGround();
		this.setSpeed((float) this.getAttributeValue(Attributes.MOVEMENT_SPEED));
		super.travel(new Vec3(0, 0, 1));

		if (--bucking > 0 || !(this.level() instanceof ServerLevel level)) return;
		if (this.random.nextInt(100) < temper) {
			broken = true;
			level.broadcastEntityEvent(this, (byte) 7);
			this.playSound(SoundEvents.ENDER_DRAGON_AMBIENT, this.getSoundVolume(), stage().pitch);
			return;
		}
		temper = Math.min(100, temper + TEMPER_PER_THROW);
		rider.stopRiding();
		Vec3 away = this.getLookAngle().scale(-0.6);
		rider.push(away.x, 0.6, away.z);
		rider.needsSync = true;
		level.broadcastEntityEvent(this, (byte) 6);
		this.playSound(SoundEvents.ENDER_DRAGON_GROWL, this.getSoundVolume(), stage().pitch);
	}

	private void walk(Input keys, float forward, float strafe) {
		if (keys.jump() && this.onGround()) this.jumpFromGround();
		double speed = this.getAttributeValue(Attributes.MOVEMENT_SPEED) * (keys.sprint() ? SPRINT : 1.0);
		this.setSpeed((float) speed);
		// Backing up and sidling are slower than going forward, as for a horse.
		super.travel(new Vec3(strafe * 0.5F, 0, forward < 0 ? forward * 0.4F : forward));
	}

	private void takeOff() {
		flying = true;
		Vec3 motion = this.getDeltaMovement();
		this.setDeltaMovement(motion.x, 0.6, motion.z);
		this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.0F, stage().pitch);
	}

	/**
	 * Flies where its rider looks: forward goes along the look, up included, so looking down and
	 * holding forward is how it comes down. Jump climbs. Nothing held, it hangs where it is, beating
	 * its wings.
	 */
	private void fly(ServerPlayer rider, Input keys, float forward, float strafe) {
		double speed = FLY_SPEED * (keys.sprint() ? SPRINT : 1.0);
		// Its own heading, which is the rider's unless it is turned by the keys; the rider's look still climbs and dives.
		Vec3 look = Vec3.directionFromRotation(rider.getXRot(), this.getYRot());
		Vec3 right = new Vec3(-look.z, 0, look.x).normalize();
		Vec3 want = look.scale(forward * speed).add(right.scale(-strafe * speed * 0.5));
		if (keys.jump()) want = want.add(0, speed * 0.6, 0);
		Vec3 motion = this.getDeltaMovement();
		double response = want.lengthSqr() < motion.lengthSqr() ? FLY_BRAKE : FLY_RESPONSE;
		this.setDeltaMovement(motion.add(want.subtract(motion).scale(response)));
		this.move(MoverType.SELF, this.getDeltaMovement());
		this.resetFallDistance();
		if (this.tickCount % 20 == 0 && this.getDeltaMovement().lengthSqr() > 0.01) {
			this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.6F, stage().pitch);
		}
		// Down on the ground and not climbing: it has landed, and walks.
		if (this.onGround() && !keys.jump() && this.getDeltaMovement().y <= 0) flying = false;
	}

	@Override
	protected void removePassenger(net.minecraft.world.entity.Entity passenger) {
		super.removePassenger(passenger);
		flying = false;
		bucking = 0;
	}

	// ---- Saved

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (!breed.equals(Breed.ENDER.id())) output.putString("breed", breed.toString());
		output.putInt("grown", grown);
		output.putBoolean("locked", locked);
		output.putBoolean("broken", broken);
		output.putInt("temper", temper);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		Identifier saved = Identifier.tryParse(input.getStringOr("breed", ""));
		breed = saved == null || saved.getPath().isEmpty() ? Breed.ENDER.id() : saved;
		grown = input.getIntOr("grown", 0);
		locked = input.getBooleanOr("locked", false);
		broken = input.getBooleanOr("broken", false);
		temper = input.getIntOr("temper", 0);
	}
}
