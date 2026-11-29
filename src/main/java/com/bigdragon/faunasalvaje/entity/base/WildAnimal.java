package com.bigdragon.faunasalvaje.entity.base;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import com.bigdragon.faunasalvaje.config.FaunaConfig;
import com.bigdragon.faunasalvaje.ecosystem.EcosystemConfig;
import com.bigdragon.faunasalvaje.ecosystem.PopulationTracker;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Base de las criaturas no ambientales: dieta, hambre (0–100, no mata: solo cambia el comportamiento), horario de
 * actividad y sueño, manada, madre y reproducción natural. Todo se decide en el servidor; al cliente solo le llegan
 * los datos sincronizados que necesita para dibujar (variante, si duerme, texto de depuración).
 * Extiende {@code TamableAnimal} para que las domesticables (búho, topo, grifo) compartan dueño y "sentado";
 * en las salvajes esa parte no se usa.
 */
public abstract class WildAnimal extends TamableAnimal implements HerdMember {
	private static final EntityDataAccessor<Boolean> RESTING = SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<String> DEBUG_TEXT = SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.STRING);
	/** Evento de entidad (como la oveja) para la animación de comer pasto en el cliente. */
	public static final byte EAT_EVENT = 10;
	public static final int EAT_ANIMATION_TICKS = 40;

	private float hunger = 80f;
	private long lifeTicks;
	private UUID motherId;
	private int breedCooldown = -1;
	private int huntCooldown;
	private int panicTicks;
	private Vec3 panicFrom = Vec3.ZERO;
	private int wakeLockTicks;
	private WildAnimal leader;
	private boolean debug;
	/** Solo en el cliente. */
	private int eatAnimationTicks;

	protected WildAnimal(EntityType<? extends WildAnimal> type, Level level) {
		super(type, level);
	}

	public abstract Diet getDiet();

	public abstract Activity getActivity();

	/** Variante visual al aparecer (p. ej. venado macho con astas). */
	protected int pickVariant(RandomSource random) {
		return 0;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(RESTING, false);
		builder.define(VARIANT, 0);
		builder.define(DEBUG_TEXT, "");
	}

	// ---- Estado ----

	public float getHunger() {
		return hunger;
	}

	public void setHunger(float hunger) {
		this.hunger = Math.clamp(hunger, 0f, EcosystemConfig.MAX_HUNGER);
	}

	public boolean isHungry() {
		return hunger < EcosystemConfig.HUNGRY && huntCooldown <= 0;
	}

	public boolean isSated() {
		return hunger > EcosystemConfig.SATED;
	}

	public void eat(float amount) {
		setHunger(hunger + amount);
		heal(2f);
	}

	public boolean isResting() {
		return entityData.get(RESTING);
	}

	public void setResting(boolean resting) {
		entityData.set(RESTING, resting);
	}

	/** Tras un golpe no vuelve a dormirse enseguida. */
	public boolean canFallAsleep() {
		return wakeLockTicks <= 0 && !isInWater() && getTarget() == null && panicTicks <= 0;
	}

	public int getVariant() {
		return entityData.get(VARIANT);
	}

	public void setVariant(int variant) {
		entityData.set(VARIANT, variant);
	}

	public long getLifeTicks() {
		return lifeTicks;
	}

	public UUID getMotherId() {
		return motherId;
	}

	public void setMotherId(UUID motherId) {
		this.motherId = motherId;
	}

	public boolean isPanicking() {
		return panicTicks > 0;
	}

	public Vec3 getPanicFrom() {
		return panicFrom;
	}

	public void startHuntCooldown() {
		huntCooldown = EcosystemConfig.HUNT_COOLDOWN_TICKS;
	}

	public boolean isDebugShown() {
		return debug;
	}

	public void setDebugShown(boolean debug) {
		this.debug = debug;
		if (!debug) {
			entityData.set(DEBUG_TEXT, "");
		}
	}

	public String getDebugText() {
		return entityData.get(DEBUG_TEXT);
	}

	// ---- Tick del servidor ----

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		lifeTicks++;
		int hungerTicks = getDiet().isPredator() ? EcosystemConfig.PREDATOR_HUNGER_TICKS : EcosystemConfig.HERBIVORE_HUNGER_TICKS;
		if (!isResting() && tickCount % hungerTicks == 0) {
			setHunger(hunger - 1f);
		}
		if (huntCooldown > 0) {
			huntCooldown--;
		}
		if (panicTicks > 0) {
			panicTicks--;
		}
		if (wakeLockTicks > 0) {
			wakeLockTicks--;
		}
		if (isHerdAnimal() && (tickCount + getId()) % 40 == 0) {
			leader = findHerdLeader(level);
		}
		tickNaturalBreeding(level);
	}

	@Override
	public void tick() {
		super.tick();
		// Aquí y no en customServerAiStep: también se ve en criaturas con NoAI.
		if (debug && !level().isClientSide() && tickCount % 10 == 0) {
			entityData.set(DEBUG_TEXT, debugLine());
		}
	}

	private void tickNaturalBreeding(ServerLevel level) {
		FaunaConfig config = FaunaConfig.get();
		int interval = Math.max(1, config.naturalBreedingIntervalMinutes) * 1200;
		if (breedCooldown < 0) {
			// Primera vez: en un punto al azar del intervalo, para que no se reproduzcan todos a la vez.
			breedCooldown = random.nextInt(interval);
		}
		if (--breedCooldown > 0) {
			return;
		}
		breedCooldown = interval * 3 / 4 + random.nextInt(interval / 2 + 1);
		if (!config.enableNaturalBreeding || isBaby() || !isSated() || isInLove() || getAge() != 0) {
			return;
		}
		List<WildAnimal> partners = level.getEntitiesOfClass(WildAnimal.class, getBoundingBox().inflate(EcosystemConfig.MATE_RADIUS),
				other -> other != this && other.getType() == getType() && !other.isBaby() && other.isSated()
						&& other.getAge() == 0 && !other.isInLove());
		if (partners.isEmpty() || !PopulationTracker.hasRoom(level, getType(), blockPosition())) {
			return;
		}
		// Sin jugador: el BreedGoal vanilla los junta y hace nacer la cría.
		setInLove(null);
		partners.getFirst().setInLove(null);
	}

	private String debugLine() {
		LivingEntity target = getTarget();
		WildAnimal herdLeader = getHerdLeader();
		return "Hambre " + Math.round(hunger)
				+ " | Objetivo: " + (target == null ? "-" : target.getName().getString())
				+ " | Líder: " + (herdLeader == null ? "-" : herdLeader == this ? "él" : herdLeader.getName().getString() + " #" + herdLeader.getId())
				+ " | Duerme: " + (isResting() ? "sí" : "no");
	}

	// ---- Manada ----

	@Override
	public boolean isHerdAnimal() {
		return ModTags.is(this, ModTags.HERD_ANIMAL);
	}

	@Override
	public WildAnimal getHerdLeader() {
		if (leader != null && (!leader.isAlive() || leader.distanceToSqr(this) > HERD_RADIUS * HERD_RADIUS)) {
			leader = null;
		}
		return leader;
	}

	/** El adulto más viejo del grupo cercano (empate: el UUID menor), él incluido. */
	private WildAnimal findHerdLeader(ServerLevel level) {
		if (isBaby()) {
			return null;
		}
		WildAnimal best = this;
		for (WildAnimal other : level.getEntitiesOfClass(WildAnimal.class, getBoundingBox().inflate(HERD_RADIUS),
				o -> o.getType() == getType() && !o.isBaby() && o.isAlive())) {
			if (other.lifeTicks > best.lifeTicks || (other.lifeTicks == best.lifeTicks && other.getUUID().compareTo(best.getUUID()) < 0)) {
				best = other;
			}
		}
		return best;
	}

	@Override
	public void alertHerd(Vec3 from) {
		panic(from);
		if (!isHerdAnimal() || !(level() instanceof ServerLevel level)) {
			return;
		}
		for (WildAnimal other : level.getEntitiesOfClass(WildAnimal.class, getBoundingBox().inflate(PANIC_RADIUS),
				o -> o != this && o.getType() == getType() && !o.isPanicking())) {
			other.panic(from);
		}
	}

	private void panic(Vec3 from) {
		panicTicks = 80;
		panicFrom = from;
		wakeLockTicks = Math.max(wakeLockTicks, 200);
		setResting(false);
	}

	// ---- Combate y comida ----

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		boolean hurt = super.hurtServer(level, source, amount);
		if (hurt) {
			wakeLockTicks = 600;
			setResting(false);
			Entity attacker = source.getEntity();
			if (isHerdAnimal() && !getDiet().hunts()) {
				alertHerd(attacker != null ? attacker.position() : position());
			}
		}
		return hurt;
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
		if (getDiet().isPrey(victim)) {
			eat(EcosystemConfig.PREY_MEAL);
			startHuntCooldown();
			setTarget(null);
		}
		return super.killedEntity(level, victim, source);
	}

	/** Anima la cabeza abajo en los clientes (pastar, comer bayas o un cultivo). */
	public void playEatAnimation() {
		level().broadcastEntityEvent(this, EAT_EVENT);
	}

	@Override
	public void handleEntityEvent(byte event) {
		if (event == EAT_EVENT) {
			eatAnimationTicks = EAT_ANIMATION_TICKS;
		} else {
			super.handleEntityEvent(event);
		}
	}

	@Override
	public void aiStep() {
		if (level().isClientSide() && eatAnimationTicks > 0) {
			eatAnimationTicks--;
		}
		super.aiStep();
	}

	/** 0 a 1 mientras come (solo cliente), para bajar la cabeza. */
	public float getEatAnimation(float partialTick) {
		if (eatAnimationTicks <= 0) {
			return 0f;
		}
		float t = eatAnimationTicks - partialTick;
		// Baja en 4 ticks, se queda y sube en los 4 últimos.
		return Math.clamp(Math.min(EAT_ANIMATION_TICKS - t, t) / 4f, 0f, 1f);
	}

	// ---- Crías y spawn ----

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		Entity child = getType().create(level, EntitySpawnReason.BREEDING);
		if (child instanceof WildAnimal wild) {
			wild.setMotherId(getUUID());
			wild.setVariant(wild.pickVariant(random));
			wild.setHunger(60f);
			return wild;
		}
		return null;
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData groupData) {
		if (reason != EntitySpawnReason.BREEDING) {
			setVariant(pickVariant(random));
			setHunger(60f + random.nextFloat() * 40f);
		}
		return super.finalizeSpawn(level, difficulty, reason, groupData);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putFloat("Hunger", hunger);
		output.putLong("LifeTicks", lifeTicks);
		output.putInt("Variant", getVariant());
		output.putInt("BreedCooldown", breedCooldown);
		output.putInt("HuntCooldown", huntCooldown);
		output.storeNullable("Mother", UUIDUtil.CODEC, motherId);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		hunger = input.getFloatOr("Hunger", 80f);
		lifeTicks = input.getLongOr("LifeTicks", 0L);
		setVariant(input.getIntOr("Variant", 0));
		breedCooldown = input.getIntOr("BreedCooldown", -1);
		huntCooldown = input.getIntOr("HuntCooldown", 0);
		motherId = input.read("Mother", UUIDUtil.CODEC).orElse(null);
	}
}
