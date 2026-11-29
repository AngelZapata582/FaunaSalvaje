package com.bigdragon.faunasalvaje.entity;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.block.CaimanEggBlock;
import com.bigdragon.faunasalvaje.entity.ai.AmbushGoal;
import com.bigdragon.faunasalvaje.entity.ai.FollowMotherGoal;
import com.bigdragon.faunasalvaje.entity.ai.ProtectOffspringGoal;
import com.bigdragon.faunasalvaje.entity.ai.ShoreGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Motion;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModBlocks;
import com.bigdragon.faunasalvaje.registry.ModSounds;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Caimán: depredador de emboscada. Espera quieto en agua poco profunda (solo asoman ojos y hocico: el renderer lo
 * hunde); si una presa o un jugador se acerca a menos de 4 bloques, salta y muerde, y lo arrastra hacia el agua 2 s.
 * De día, saciado, toma el sol en la orilla. En tierra es lento. Se reproduce con pescado: pone 1–2 huevos en tierra
 * que eclosionan en 5 minutos.
 */
public class Caiman extends WildAnimal {
	private static final Diet DIET = Diet.of(Diet.Type.CARNIVORE, List.of(ModTags.PREY_SMALL, ModTags.PREY_MEDIUM));
	public static final double AMBUSH_RADIUS = 4.0;
	private static final int DRAG_TICKS = 40;

	private int dragTicks;
	private LivingEntity dragged;
	private int targetTimeout;

	public Caiman(EntityType<? extends Caiman> type, Level level) {
		super(type, level);
		setPathfindingMalus(PathType.WATER, 0f);
		moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.18f, 1.0f, true);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 30.0)
				.add(Attributes.MOVEMENT_SPEED, 0.14)
				.add(Attributes.ATTACK_DAMAGE, 6.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
				.add(Attributes.STEP_HEIGHT, 1.0);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new AmphibiousPathNavigation(this, level);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 2.2, false));
		goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
		goalSelector.addGoal(4, new FollowMotherGoal(this, 1.2));
		goalSelector.addGoal(5, ShoreGoal.bask(this, 1.0, c -> level().isBrightOutside() && c.isSated()));
		goalSelector.addGoal(6, ShoreGoal.ambushSpot(this, 1.0, c -> !(level().isBrightOutside() && c.isSated())));
		goalSelector.addGoal(7, new RandomSwimmingGoal(this, 1.0, 200));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
		targetSelector.addGoal(2, new ProtectOffspringGoal(this, 5.0, ModSounds.CAIMAN_HISS));
		// "A menos de 4 bloques del agua": se mira desde la víctima, hasta 8 bloques del caimán.
		targetSelector.addGoal(3, new AmbushGoal(this, AMBUSH_RADIUS * 2, c -> c.isInWater() && c.getRandom().nextInt(5) == 0,
				e -> (AmbushGoal.vulnerablePlayer(e) || (DIET.isPrey(e) && !isSated())) && nearWater(e), 0.8));
	}

	@Override
	public Diet getDiet() {
		return DIET;
	}

	@Override
	public Activity getActivity() {
		return Activity.DIURNAL;
	}

	/** Duerme poco: solo de noche y fuera del agua no; el caimán caza de noche. */
	@Override
	public boolean canFallAsleep() {
		return false;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(ItemTags.FISHES);
	}

	@Override
	public boolean canBreatheUnderwater() {
		return true;
	}

	@Override
	public boolean isPushedByFluid() {
		return false;
	}

	/** Nadar como el ajolote: el control de movimiento ajusta la velocidad dentro y fuera del agua. */
	@Override
	public void travel(Vec3 input) {
		if (isInWater()) {
			moveRelative(getSpeed(), input);
			move(MoverType.SELF, getDeltaMovement());
			setDeltaMovement(getDeltaMovement().scale(0.9));
			// Flota a ras del agua (si no, se iría al fondo): sube hasta que asoma el lomo.
			if (getFluidHeight(FluidTags.WATER) > getBbHeight() * 0.7) {
				setDeltaMovement(getDeltaMovement().add(0, 0.025, 0));
			}
		} else {
			super.travel(input);
		}
	}

	/** ¿Está a menos de {@link #AMBUSH_RADIUS} bloques de algún agua? */
	private boolean nearWater(LivingEntity entity) {
		BlockPos origin = entity.blockPosition();
		int r = (int) AMBUSH_RADIUS;
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -2, -r), origin.offset(r, 1, r))) {
			if (pos.distSqr(origin) < AMBUSH_RADIUS * AMBUSH_RADIUS && level().getFluidState(pos).is(FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

	/** Quieto en el agua con el cuerpo hundido (para el renderer). */
	public boolean isLurking() {
		return isInWater() && getDeltaMovement().horizontalDistanceSqr() < 0.003;
	}

	// ---- Morder y arrastrar ----

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof LivingEntity living) {
			dragged = living;
			dragTicks = DRAG_TICKS;
			playSound(ModSounds.CAIMAN_BITE, 1f, 1f);
		}
		return hit;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (dragTicks > 0 && dragged != null && dragged.isAlive()) {
			dragTicks--;
			BlockPos water = findWater(level);
			if (water != null) {
				getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 1.6);
			}
			// La víctima va pegada a las fauces.
			Vec3 mouth = position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(1.0));
			Vec3 pull = mouth.subtract(dragged.position());
			Motion.set(dragged, new Vec3(pull.x * 0.35, Math.min(dragged.getDeltaMovement().y, 0.05), pull.z * 0.35));
		} else {
			dragged = null;
			dragTicks = 0;
		}
		// En tierra es lento: si la presa se aleja, la deja.
		LivingEntity target = getTarget();
		if (target != null && (target.distanceToSqr(this) > 10 * 10 || (!isInWater() && ++targetTimeout > 200))) {
			setTarget(null);
			targetTimeout = 0;
		} else if (target == null) {
			targetTimeout = 0;
		}
	}

	private BlockPos findWater(ServerLevel level) {
		BlockPos origin = blockPosition();
		BlockPos best = null;
		for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-6, -2, -6), origin.offset(6, 1, 6))) {
			if (level.getFluidState(pos).is(FluidTags.WATER) && (best == null || pos.distSqr(origin) < best.distSqr(origin))) {
				best = pos.immutable();
			}
		}
		return best;
	}

	public boolean isDragging() {
		return dragTicks > 0;
	}

	// ---- Huevos ----

	/** En vez de una cría, la pareja pone 1–2 huevos en tierra firme cerca. */
	@Override
	public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
		BlockPos spot = findNestSpot(level);
		if (spot == null) {
			super.spawnChildFromBreeding(level, partner);
			return;
		}
		int eggs = 1 + random.nextInt(2);
		level.setBlock(spot, ModBlocks.CAIMAN_EGG.defaultBlockState().setValue(CaimanEggBlock.EGGS, eggs), Block.UPDATE_ALL);
		level.playSound(null, spot, SoundEvents.TURTLE_LAY_EGG, SoundSource.BLOCKS, 0.3f, 0.8f);
		setAge(6000);
		partner.setAge(6000);
		resetLove();
		partner.resetLove();
	}

	private BlockPos findNestSpot(ServerLevel level) {
		BlockPos origin = blockPosition();
		for (int i = 0; i < 40; i++) {
			BlockPos pos = origin.offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
			if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolid()
					&& !level.getFluidState(pos.below()).is(FluidTags.WATER)) {
				return pos;
			}
		}
		return null;
	}

	// ---- Sonidos ----

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.CAIMAN_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.CAIMAN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.CAIMAN_DEATH;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}
}
