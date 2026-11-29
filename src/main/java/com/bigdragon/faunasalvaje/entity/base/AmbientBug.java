package com.bigdragon.faunasalvaje.entity.base;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Bichos ambientales voladores (mariposa, farolillo): vuelo a saltos como el murciélago, sin goals ni pathfinding,
 * y posados en el suelo fuera de su horario. No heredan de {@code WildAnimal} (el spec los deja fuera del ecosistema
 * de hambre y manadas), pero sí son presa ({@code prey_small}).
 */
public abstract class AmbientBug extends AmbientCreature {
	private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(AmbientBug.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(AmbientBug.class, EntityDataSerializers.INT);

	protected BlockPos flightTarget;

	protected AmbientBug(EntityType<? extends AmbientBug> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createBugAttributes(double health) {
		return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, health);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(RESTING, false);
		builder.define(VARIANT, 0);
	}

	/** Fuera de su horario: se posa. */
	protected abstract boolean wantsToRest();

	/** Siguiente punto de vuelo; por defecto, al azar cerca y no muy alto sobre el suelo. */
	protected BlockPos chooseFlightTarget() {
		BlockPos here = blockPosition();
		BlockPos random = here.offset(this.random.nextInt(11) - 5, this.random.nextInt(5) - 2, this.random.nextInt(11) - 5);
		int ground = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, random.getX(), random.getZ());
		int y = Mth.clamp(random.getY(), ground + 1, ground + 4);
		return new BlockPos(random.getX(), y, random.getZ());
	}

	protected double flightSpeed() {
		return 0.08;
	}

	public boolean isResting() {
		return entityData.get(RESTING);
	}

	public void setResting(boolean resting) {
		entityData.set(RESTING, resting);
	}

	public int getVariant() {
		return entityData.get(VARIANT);
	}

	public void setVariant(int variant) {
		entityData.set(VARIANT, variant);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	protected void pushEntities() {
	}

	@Override
	public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
	}

	@Override
	public void tick() {
		super.tick();
		if (isResting()) {
			setDeltaMovement(getDeltaMovement().multiply(0.6, 1.0, 0.6));
		} else {
			setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		boolean rest = wantsToRest() && !isInWater();
		if (rest != isResting()) {
			setResting(rest);
			setNoGravity(!rest);
			flightTarget = null;
		}
		if (rest) {
			return;
		}
		setNoGravity(true);
		if (flightTarget == null || random.nextInt(40) == 0 || flightTarget.closerToCenterThan(position(), 1.0)
				|| !level.isEmptyBlock(flightTarget)) {
			flightTarget = chooseFlightTarget();
		}
		Vec3 target = Vec3.atCenterOf(flightTarget);
		Vec3 diff = target.subtract(position());
		Vec3 motion = getDeltaMovement();
		double speed = flightSpeed();
		Vec3 next = motion.add((Math.signum(diff.x) * speed * 4 - motion.x) * 0.1, (Math.signum(diff.y) * speed * 5 - motion.y) * 0.1,
				(Math.signum(diff.z) * speed * 4 - motion.z) * 0.1);
		setDeltaMovement(next);
		float yaw = (float) (Mth.atan2(next.z, next.x) * Mth.RAD_TO_DEG) - 90f;
		setYRot(getYRot() + Mth.wrapDegrees(yaw - getYRot()) * 0.3f);
		yBodyRot = getYRot();
		zza = 0.5f;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Variant", getVariant());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setVariant(input.getIntOr("Variant", 0));
	}
}
