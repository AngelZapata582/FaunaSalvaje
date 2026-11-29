package com.bigdragon.faunasalvaje.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.ecosystem.SpawnRules;
import com.bigdragon.faunasalvaje.entity.ai.AmbushGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModSounds;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Serpiente de dunas: se entierra en la arena (solo se ve la arena moverse) y siente las vibraciones: si un jugador
 * corre o salta cerca, sale y ataca; agachado no la despiertas. Caza presas pequeñas. De noche es hostil (configurable),
 * de día neutral. Muerde con veneno II 4 s. Su cuerpo de 8 segmentos sigue el rastro de la cabeza: el rastro se
 * guarda en el cliente ({@link #trail}) y lo dibuja el modelo, sin entidades multiparte.
 */
public class DuneSerpent extends WildAnimal {
	private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(DuneSerpent.class, EntityDataSerializers.BOOLEAN);
	private static final Diet DIET = Diet.of(Diet.Type.CARNIVORE, List.of(ModTags.PREY_SMALL));
	public static final double VIBRATION_RADIUS = 8.0;
	public static final int SEGMENTS = 8;
	/** Separación entre segmentos, en bloques (8 × 0,3 + cabeza ≈ 3 bloques). */
	public static final double SEGMENT_SPACING = 0.3;

	private int calmTicks;
	/** Solo cliente: posiciones recientes de la cabeza, la más nueva primero. */
	private final List<Vec3> trail = new ArrayList<>();

	public DuneSerpent(EntityType<? extends DuneSerpent> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.ATTACK_DAMAGE, 4.0)
				.add(Attributes.FOLLOW_RANGE, 16.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BURIED, false);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7) {
			@Override
			public boolean canUse() {
				return !isBuried() && super.canUse();
			}
		});
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new AmbushGoal(this, VIBRATION_RADIUS, s -> ((DuneSerpent) s).isBuried(), this::feelsVibration, 0.5));
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
				(target, level) -> isHostileNow() && !target.isCrouching()));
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
	public boolean canFallAsleep() {
		return false;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return false;
	}

	@Override
	public boolean canFallInLove() {
		return false;
	}

	public boolean isHostileNow() {
		return FaunaConfig.get().duneSerpentHostileAtNight && level().isDarkOutside();
	}

	/** Lo que "siente" enterrada: jugadores que corren o saltan (no agachados) y presas que pasan, si tiene hambre. */
	private boolean feelsVibration(LivingEntity entity) {
		if (entity instanceof Player player) {
			if (!AmbushGoal.vulnerablePlayer(player) || player.isCrouching()) {
				return false;
			}
			boolean jumping = !player.onGround() && player.getDeltaMovement().y > 0.05;
			return player.isSprinting() || jumping || isHostileNow() && player.distanceToSqr(this) < 4 * 4;
		}
		return !isSated() && DIET.isPrey(entity) && entity.distanceToSqr(this) < 6 * 6;
	}

	public boolean isBuried() {
		return entityData.get(BURIED);
	}

	public void setBuried(boolean buried) {
		entityData.set(BURIED, buried);
	}

	private boolean onSand() {
		return level().getBlockState(blockPosition().below()).is(SpawnRules.DUNE_SERPENT_SPAWNABLE_ON);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (getTarget() != null) {
			if (isBuried()) {
				setBuried(false);
				playSound(SoundEvents.SAND_BREAK, 1f, 0.8f);
			}
			calmTicks = 0;
		} else if (!isBuried() && onSand() && ++calmTicks > 100) {
			setBuried(true);
			getNavigation().stop();
			playSound(SoundEvents.SAND_PLACE, 1f, 0.8f);
		}
		if (isBuried()) {
			getNavigation().stop();
			setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			updateTrail();
			if (isBuried() && random.nextInt(3) == 0) {
				BlockState sand = level().getBlockState(blockPosition().below());
				level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, sand), getX() + (random.nextDouble() - 0.5) * 0.8,
						getY() + 0.1, getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.05, 0);
			}
		}
	}

	private void updateTrail() {
		Vec3 head = position();
		if (trail.isEmpty() || trail.getFirst().distanceToSqr(head) > 0.01) {
			trail.addFirst(head);
			if (trail.size() > 96) {
				trail.removeLast();
			}
		}
	}

	/** Solo cliente: el rastro de la cabeza (no copiar ni modificar). */
	public List<Vec3> getTrail() {
		return trail;
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), this);
		}
		return hit;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			setBuried(false);
			calmTicks = 0;
		}
		return hurt;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("Buried", isBuried());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setBuried(input.getBooleanOr("Buried", false));
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isBuried() ? null : ModSounds.SERPENT_HISS;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.SERPENT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.SERPENT_DEATH;
	}
}
