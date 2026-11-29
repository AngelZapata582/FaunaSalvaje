package com.bigdragon.faunasalvaje.entity;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.entity.ai.HuntPreyGoal;
import com.bigdragon.faunasalvaje.entity.ai.PerchGoal;
import com.bigdragon.faunasalvaje.entity.ai.SleepGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModSounds;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Búho: nocturno. De día duerme posado en hojas o troncos; de noche vuela y caza presas pequeñas (ratones,
 * farolillos). Gira mucho la cabeza para mirar al jugador. Se domestica con carne cruda (30 % por intento).
 * Domesticado: clic = sentarse o seguirte; agachado + clic = a tu hombro (se baja cuando te agachas). Ulula y saca una
 * nota sobre la cabeza si hay un monstruo a menos de 16 bloques.
 */
public class Owl extends WildAnimal {
	private static final Diet DIET = Diet.of(Diet.Type.CARNIVORE, List.of(ModTags.PREY_SMALL));
	public static final double WARN_RADIUS = 16.0;

	private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> FLYING =
			net.minecraft.network.syncher.SynchedEntityData.defineId(Owl.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);

	private int warnCooldown;
	private long lastWarnTick = -1;

	public Owl(EntityType<? extends Owl> type, Level level) {
		super(type, level);
		moveControl = new FlyingMoveControl(this, 20, false);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 8.0)
				.add(Attributes.FLYING_SPEED, 0.5)
				.add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.ATTACK_DAMAGE, 2.0)
				.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		return navigation;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.0, 6f, 2f));
		goalSelector.addGoal(4, new PerchGoal(this, 1.0));
		goalSelector.addGoal(5, new SleepGoal(this));
		goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10f));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new HuntPreyGoal(this));
	}

	@Override
	public Diet getDiet() {
		return DIET;
	}

	@Override
	public Activity getActivity() {
		return Activity.NOCTURNAL;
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
	public boolean canFallAsleep() {
		return super.canFallAsleep() && !isOrderedToSit() && !isPassenger();
	}

	/** Gira la cabeza casi del todo, como los búhos de verdad. */
	@Override
	public int getMaxHeadYRot() {
		return 160;
	}

	@Override
	protected boolean canFlyToOwner() {
		return true;
	}

	/** Lo decide el servidor (el cliente no sabe bien si un mob quieto está en el suelo). */
	public boolean isFlying() {
		return entityData.get(FLYING);
	}

	@Override
	protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(FLYING, false);
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}

	// ---- Domesticar y órdenes ----

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!isTame() && stack.is(ItemTags.MEAT)) {
			if (!level().isClientSide()) {
				stack.consume(1, player);
				if (random.nextFloat() < 0.30f) {
					tame(player);
					setOrderedToSit(true);
					level().broadcastEntityEvent(this, (byte) 7);
				} else {
					level().broadcastEntityEvent(this, (byte) 6);
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (isTame() && isOwnedBy(player) && stack.isEmpty()) {
			if (!level().isClientSide()) {
				if (player.isShiftKeyDown()) {
					setOrderedToSit(false);
					startRiding(player, true, false);
				} else {
					setOrderedToSit(!isOrderedToSit());
					setInSittingPose(isOrderedToSit());
				}
				getNavigation().stop();
				setTarget(null);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/** En el hombro derecho del jugador en vez de encima de la cabeza. */
	@Override
	public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
		if (vehicle instanceof Player player) {
			float yaw = player.yBodyRot * ((float) Math.PI / 180f);
			double side = -0.38;
			return new Vec3(-Math.cos(yaw) * side, 0.42, -Math.sin(yaw) * side);
		}
		return super.getVehicleAttachmentPoint(vehicle);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			// Suelo justo debajo (no onGround: un búho quieto o sin IA puede no tenerlo al día).
			boolean grounded = onGround() || !level.noCollision(this, getBoundingBox().move(0, -0.1, 0));
			entityData.set(FLYING, !grounded && !isPassenger() && !isInWater());
			if (getVehicle() instanceof Player player && (player.isShiftKeyDown() || !isOwnedBy(player))) {
				stopRiding();
			}
			if (isTame() && warnCooldown-- <= 0 && tickCount % 10 == 0) {
				warnOfMonsters(level);
			}
		}
	}

	private void warnOfMonsters(ServerLevel level) {
		boolean danger = !level.getEntitiesOfClass(Monster.class, getBoundingBox().inflate(WARN_RADIUS),
				m -> m.isAlive() && m instanceof Enemy && m.distanceToSqr(this) < WARN_RADIUS * WARN_RADIUS).isEmpty();
		if (danger) {
			playSound(ModSounds.OWL_HOOT, 1.6f, 0.9f + random.nextFloat() * 0.1f);
			level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.4, getZ(), 1, 0, 0, 0, 0.5);
			warnCooldown = 100;
			lastWarnTick = level.getGameTime();
		}
	}

	/** Última vez (hora del juego) que avisó de un monstruo, o -1. */
	public long getLastWarnTick() {
		return lastWarnTick;
	}

	// ---- Sonidos ----

	@Override
	protected SoundEvent getAmbientSound() {
		return isResting() ? null : ModSounds.OWL_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.OWL_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.OWL_DEATH;
	}
}
