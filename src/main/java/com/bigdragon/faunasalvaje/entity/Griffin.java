package com.bigdragon.faunasalvaje.entity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.entity.ai.GriffinCircleGoal;
import com.bigdragon.faunasalvaje.entity.ai.GuardNestGoal;
import com.bigdragon.faunasalvaje.entity.ai.HuntPreyGoal;
import com.bigdragon.faunasalvaje.entity.ai.SleepGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModBlocks;
import com.bigdragon.faunasalvaje.registry.ModItems;
import com.bigdragon.faunasalvaje.registry.ModSounds;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Grifo de risco. Salvaje: depredador territorial de las cumbres; la primera vez se hace un nido de heno y ramas con
 * un huevo, vuela en círculos alto de día, caza presas medianas en picada y ataca a quien se acerque a 10 bloques del
 * nido (o le robe el huevo). Domesticado (solo naciendo de un huevo incubado): crece si lo alimentas con carne, te
 * sigue volando y, con silla, se monta: espacio = subir, agacharse = bajar, con una energía de vuelo
 * ({@code griffinFlightStamina}) que se gasta en el aire y se recupera en el suelo.
 */
public class Griffin extends WildAnimal {
	private static final EntityDataAccessor<Boolean> SADDLED = SynchedEntityData.defineId(Griffin.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> STAMINA = SynchedEntityData.defineId(Griffin.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(Griffin.class, EntityDataSerializers.BOOLEAN);
	private static final Diet DIET = Diet.of(Diet.Type.CARNIVORE, List.of(ModTags.PREY_MEDIUM));
	/** Lo que tarda en crecer la cría (2 días de juego) si come. */
	public static final int GROW_TICKS = 2 * 24000;

	private BlockPos nestPos;

	public Griffin(EntityType<? extends Griffin> type, Level level) {
		super(type, level);
		moveControl = new FlyingMoveControl(this, 20, false);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 50.0)
				.add(Attributes.MOVEMENT_SPEED, 0.3)
				.add(Attributes.FLYING_SPEED, 0.6)
				.add(Attributes.ATTACK_DAMAGE, 8.0)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		return navigation;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(SADDLED, false);
		builder.define(STAMINA, 0);
		builder.define(FLYING, false);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.6, true));
		goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.2, 10f, 3f));
		goalSelector.addGoal(4, new GriffinCircleGoal(this));
		goalSelector.addGoal(5, new SleepGoal(this));
		goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.8));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
		targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
		targetSelector.addGoal(3, new HurtByTargetGoal(this));
		targetSelector.addGoal(4, new GuardNestGoal(this));
		targetSelector.addGoal(5, new HuntPreyGoal(this) {
			@Override
			public boolean canUse() {
				// Los domesticados solo cazan si su dueño no los monta.
				return !isVehicle() && super.canUse();
			}
		});
	}

	@Override
	public Diet getDiet() {
		return DIET;
	}

	@Override
	public Activity getActivity() {
		return Activity.DIURNAL;
	}

	@Override
	public boolean canFallAsleep() {
		return super.canFallAsleep() && !isTame() && !isVehicle();
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	public boolean canFallInLove() {
		return false;
	}

	@Override
	protected boolean canFlyToOwner() {
		return true;
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}

	// ---- Estado ----

	public BlockPos getNestPos() {
		return nestPos;
	}

	public void setNestPos(BlockPos nestPos) {
		this.nestPos = nestPos;
	}

	public boolean isSaddled() {
		return entityData.get(SADDLED);
	}

	public void setSaddled(boolean saddled) {
		entityData.set(SADDLED, saddled);
	}

	public static int maxStamina() {
		return Math.max(20, FaunaConfig.get().griffinFlightStamina);
	}

	public int getStamina() {
		return entityData.get(STAMINA);
	}

	public void setStamina(int stamina) {
		entityData.set(STAMINA, Math.clamp(stamina, 0, maxStamina()));
	}

	public boolean isFlying() {
		return entityData.get(FLYING);
	}

	// ---- Tick del servidor ----

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			boolean grounded = onGround() || !level.noCollision(this, getBoundingBox().move(0, -0.15, 0));
			entityData.set(FLYING, !grounded && !isInWater());
			// Energía de vuelo: se gasta volando con jinete y se recupera en el suelo.
			if (isVehicle() && !grounded) {
				setStamina(getStamina() - 1);
			} else if (grounded || !isVehicle()) {
				setStamina(getStamina() + 2);
			}
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		// La cría solo crece si está bien alimentada: con hambre, el tiempo de crecer no avanza.
		if (isBaby() && isTame() && getHunger() < 40f) {
			setAge(getAge() - 1);
		}
		if (nestPos == null && !isTame() && !isBaby() && onGround() && tickCount > 10) {
			buildNest(level);
		}
	}

	/** Nido simple: anillo de heno con ramas (hojas de abeto) en las esquinas y un huevo en el centro. */
	private void buildNest(ServerLevel level) {
		BlockPos center = blockPosition();
		nestPos = center;
		if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) {
			return;
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos pos = center.offset(dx, 0, dz);
				if ((dx == 0 && dz == 0) || !level.getBlockState(pos).canBeReplaced() || !level.getBlockState(pos.below()).isSolid()) {
					continue;
				}
				boolean corner = dx != 0 && dz != 0;
				level.setBlock(pos, corner ? Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
						: Blocks.HAY_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		if (level.getBlockState(center).canBeReplaced() && level.getBlockState(center.below()).isSolid()) {
			level.setBlock(center, ModBlocks.GRIFFIN_EGG.defaultBlockState(), Block.UPDATE_ALL);
		}
		// Se posa encima del nido.
		snapTo(getX(), center.getY() + 1, getZ(), getYRot(), getXRot());
	}

	// ---- Interacción ----

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!isTame() || !isOwnedBy(player)) {
			return super.mobInteract(player, hand);
		}
		if (stack.is(ItemTags.MEAT)) {
			if (!level().isClientSide()) {
				stack.consume(1, player);
				eat(60f);
				playSound(SoundEvents.GENERIC_EAT.value(), 1f, 0.8f);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(ModItems.GRIFFIN_SADDLE) && !isSaddled() && !isBaby()) {
			if (!level().isClientSide()) {
				stack.consume(1, player);
				setSaddled(true);
				level().playSound(null, this, SoundEvents.HORSE_SADDLE.value(), SoundSource.NEUTRAL, 1f, 1f);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.isEmpty()) {
			if (!level().isClientSide()) {
				if (player.isShiftKeyDown() || !isSaddled() || isBaby()) {
					setOrderedToSit(!isOrderedToSit());
					setInSittingPose(isOrderedToSit());
				} else {
					setOrderedToSit(false);
					setInSittingPose(false);
					setTarget(null);
					getNavigation().stop();
					player.startRiding(this);
				}
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	// ---- Montura ----

	@Override
	public LivingEntity getControllingPassenger() {
		return isSaddled() && getFirstPassenger() instanceof Player player && isOwnedBy(player) ? player : super.getControllingPassenger();
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
		return new Vec3(0, 1.4 * scale, 0.15 * scale);
	}

	/**
	 * Con jinete lo mueve el cliente del jinete (como el caballo o el ghast feliz): adelante/atrás/lados con las
	 * teclas de siempre, espacio sube (si queda energía), agacharse baja. Sin energía planea hacia abajo.
	 */
	@Override
	public void travel(Vec3 input) {
		if (isAlive() && getControllingPassenger() instanceof Player rider) {
			setYRot(rider.getYRot());
			yRotO = getYRot();
			setXRot(rider.getXRot() * 0.5f);
			yBodyRot = getYRot();
			yHeadRot = getYRot();
			boolean up = rider.isJumping() && getStamina() > 0;
			boolean down = rider.isShiftKeyDown();
			if (onGround() && !up) {
				setSpeed((float) getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.8f);
				super.travel(new Vec3(rider.xxa * 0.5f, 0, rider.zza));
				return;
			}
			double speed = getAttributeValue(Attributes.FLYING_SPEED) * (rider.zza < 0 ? 0.4 : 1.0);
			Vec3 forward = Vec3.directionFromRotation(0, getYRot()).scale(rider.zza * speed);
			Vec3 side = Vec3.directionFromRotation(0, getYRot() - 90f).scale(rider.xxa * speed * 0.5);
			double vertical = up ? 0.35 : down ? -0.45 : getStamina() > 0 ? -0.02 : -0.18;
			Vec3 wanted = forward.add(side).add(0, vertical, 0);
			setDeltaMovement(getDeltaMovement().lerp(wanted, 0.15));
			move(MoverType.SELF, getDeltaMovement());
			calculateEntityAnimation(false);
			return;
		}
		super.travel(input);
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		if (isSaddled()) {
			spawnAtLocation(level, new ItemStack(ModItems.GRIFFIN_SADDLE));
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("Saddled", isSaddled());
		output.putInt("Stamina", getStamina());
		output.storeNullable("Nest", BlockPos.CODEC, nestPos);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setSaddled(input.getBooleanOr("Saddled", false));
		setStamina(input.getIntOr("Stamina", maxStamina()));
		nestPos = input.read("Nest", BlockPos.CODEC).orElse(null);
	}

	// ---- Sonidos ----

	@Override
	protected SoundEvent getAmbientSound() {
		return isResting() ? null : ModSounds.GRIFFIN_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.GRIFFIN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.GRIFFIN_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 2f;
	}
}
