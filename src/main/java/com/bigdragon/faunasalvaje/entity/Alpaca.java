package com.bigdragon.faunasalvaje.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import com.bigdragon.faunasalvaje.registry.ModEntities;
import com.bigdragon.faunasalvaje.registry.ModSounds;

/**
 * Alpaca de granja. Extiende la llama vanilla para heredar el cofre (con 15 casillas, como el burro), la caravana, el
 * escupitajo y la pantalla de inventario. Lo propio: se domestica dándole trigo o heno, se trasquila (lana del color
 * de su variante o del tinte que le pongas), escupe a los monstruos cercanos cuando está domesticada y sigue a quien
 * lleve trigo. No es {@code WildAnimal}: su manada es la caravana vanilla.
 */
public class Alpaca extends Llama implements Shearable {
	public enum Variant {
		WHITE(DyeColor.WHITE), BROWN(DyeColor.BROWN), BLACK(DyeColor.BLACK), GRAY(DyeColor.GRAY), CREAM(DyeColor.WHITE);

		public final DyeColor wool;

		Variant(DyeColor wool) {
			this.wool = wool;
		}

		public static Variant byId(int id) {
			Variant[] values = values();
			return values[Math.floorMod(id, values.length)];
		}
	}

	private static final EntityDataAccessor<Integer> ALPACA_VARIANT = SynchedEntityData.defineId(Alpaca.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> SHEARED = SynchedEntityData.defineId(Alpaca.class, EntityDataSerializers.BOOLEAN);
	/** -1 = lana de su color natural; si no, el id del tinte. */
	private static final EntityDataAccessor<Integer> DYE = SynchedEntityData.defineId(Alpaca.class, EntityDataSerializers.INT);
	private static final int REGROW_TICKS = 6000;

	private int regrowTimer;

	public Alpaca(EntityType<? extends Alpaca> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Llama.createAttributes().add(Attributes.MAX_HEALTH, 18.0);
	}

	@Override
	protected void randomizeAttributes(RandomSource random) {
		super.randomizeAttributes(random);
		getAttribute(Attributes.MAX_HEALTH).setBaseValue(18.0);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(ALPACA_VARIANT, 0);
		builder.define(SHEARED, false);
		builder.define(DYE, -1);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(4, new TemptGoal(this, 1.2, stack -> stack.is(Items.WHEAT) || stack.is(Items.HAY_BLOCK), false));
		// Domesticada: escupe a los monstruos cercanos (no a los creepers, que explotarían junto a ella).
		targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false,
				(target, level) -> isTamed() && target instanceof Enemy && !(target instanceof Creeper)));
	}

	// ---- Variante, lana y tinte ----

	public Variant getAlpacaVariant() {
		return Variant.byId(entityData.get(ALPACA_VARIANT));
	}

	public void setAlpacaVariant(Variant variant) {
		entityData.set(ALPACA_VARIANT, variant.ordinal());
	}

	public boolean isSheared() {
		return entityData.get(SHEARED);
	}

	public void setSheared(boolean sheared) {
		entityData.set(SHEARED, sheared);
	}

	/** Tinte aplicado, o null si conserva su color natural. */
	public DyeColor getDye() {
		int id = entityData.get(DYE);
		return id < 0 ? null : DyeColor.byId(id);
	}

	public DyeColor getWoolColor() {
		DyeColor dye = getDye();
		return dye != null ? dye : getAlpacaVariant().wool;
	}

	@Override
	public boolean readyForShearing() {
		return isAlive() && !isSheared() && !isBaby();
	}

	@Override
	public void shear(ServerLevel level, SoundSource source, ItemStack tool) {
		level.playSound(null, this, SoundEvents.SHEEP_SHEAR, source, 1f, 1f);
		setSheared(true);
		regrowTimer = REGROW_TICKS;
		int count = 1 + random.nextInt(3);
		for (int i = 0; i < count; i++) {
			var item = spawnAtLocation(level, new ItemStack(Blocks.WOOL.pick(getWoolColor())), 1f);
			if (item != null) {
				item.setDeltaMovement(item.getDeltaMovement().add((random.nextFloat() - random.nextFloat()) * 0.1f,
						random.nextFloat() * 0.05f, (random.nextFloat() - random.nextFloat()) * 0.1f));
			}
		}
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Items.SHEARS) && readyForShearing()) {
			if (level() instanceof ServerLevel level) {
				shear(level, SoundSource.PLAYERS, stack);
				stack.hurtAndBreak(1, player, hand);
			}
			return InteractionResult.SUCCESS;
		}
		DyeColor dye = stack.get(DataComponents.DYE);
		if (dye != null && !isSheared() && getWoolColor() != dye) {
			if (!level().isClientSide()) {
				entityData.set(DYE, dye.getId());
				stack.consume(1, player);
				level().playSound(null, this, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1f, 1f);
			}
			return InteractionResult.SUCCESS;
		}
		// Domesticar con trigo (30 %) o heno (60 %) en vez de montarla hasta que se deje.
		if (!isTamed() && !isBaby() && (stack.is(Items.WHEAT) || stack.is(Items.HAY_BLOCK))) {
			if (!level().isClientSide()) {
				stack.consume(1, player);
				float chance = stack.is(Items.HAY_BLOCK) ? 0.6f : 0.3f;
				if (random.nextFloat() < chance) {
					tameWithName(player);
					level().broadcastEntityEvent(this, (byte) 7);
				} else {
					level().broadcastEntityEvent(this, (byte) 6);
				}
				playSound(getEatingSound(), 1f, 1f);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!level().isClientSide() && isSheared() && --regrowTimer <= 0) {
			setSheared(false);
		}
	}

	/** 15 casillas con cofre, sin depender de la "fuerza" de la llama. */
	@Override
	public int getInventoryColumns() {
		return hasChest() ? 5 : 0;
	}

	// ---- Crías y aparición ----

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData groupData) {
		setAlpacaVariant(Variant.values()[random.nextInt(Variant.values().length)]);
		return super.finalizeSpawn(level, difficulty, reason, groupData);
	}

	@Override
	protected Llama makeNewLlama() {
		return ModEntities.ALPACA.create(level(), EntitySpawnReason.BREEDING);
	}

	@Override
	public Llama getBreedOffspring(ServerLevel level, AgeableMob partner) {
		Llama child = super.getBreedOffspring(level, partner);
		if (child instanceof Alpaca baby) {
			Variant mine = getAlpacaVariant();
			baby.setAlpacaVariant(partner instanceof Alpaca other && random.nextBoolean() ? other.getAlpacaVariant() : mine);
		}
		return child;
	}

	@Override
	public boolean canMate(net.minecraft.world.entity.animal.Animal partner) {
		return partner instanceof Alpaca && super.canMate(partner);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("AlpacaVariant", getAlpacaVariant().ordinal());
		output.putBoolean("Sheared", isSheared());
		output.putInt("Dye", entityData.get(DYE));
		output.putInt("Regrow", regrowTimer);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		setAlpacaVariant(Variant.byId(input.getIntOr("AlpacaVariant", 0)));
		setSheared(input.getBooleanOr("Sheared", false));
		entityData.set(DYE, input.getIntOr("Dye", -1));
		regrowTimer = input.getIntOr("Regrow", 0);
	}

	// ---- Sonidos ----

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.ALPACA_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.ALPACA_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.ALPACA_DEATH;
	}
}
