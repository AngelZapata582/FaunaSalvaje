package com.bigdragon.faunasalvaje.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import com.bigdragon.faunasalvaje.entity.ai.DigTunnelGoal;
import com.bigdragon.faunasalvaje.entity.ai.SniffOreGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModItems;
import com.bigdragon.faunasalvaje.registry.ModSounds;

/**
 * Topo de cristal: pasivo y ciego, vive en cuevas. Excava túneles cortos comiéndose la piedra; cada
 * {@link #STONE_PER_STAGE} bloques le crece una etapa de cristales en la espalda (0–3). En la etapa 3 se cepilla
 * (cepillo vanilla) para sacar fragmentos de cristal y vuelve a la 0. Se domestica con fragmentos de amatista (33 %):
 * entonces te sigue, deja de excavar por su cuenta y olfatea menas.
 */
public class CrystalMole extends WildAnimal {
	private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(CrystalMole.class, EntityDataSerializers.INT);
	public static final int MAX_STAGE = 3;
	public static final int STONE_PER_STAGE = 4;

	private int stoneEaten;

	public CrystalMole(EntityType<? extends CrystalMole> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 16.0)
				.add(Attributes.MOVEMENT_SPEED, 0.2);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(STAGE, 0);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
		goalSelector.addGoal(2, new TemptGoal(this, 1.1, stack -> stack.is(Items.AMETHYST_SHARD), false));
		goalSelector.addGoal(3, new SniffOreGoal(this));
		goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 6f, 2f));
		goalSelector.addGoal(5, new DigTunnelGoal(this));
		goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
		// Es ciego: no mira a los jugadores, solo "olisquea" alrededor.
		goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	public Diet getDiet() {
		return Diet.of(Diet.Type.INSECTIVORE, java.util.List.of());
	}

	@Override
	public Activity getActivity() {
		return Activity.NOCTURNAL;
	}

	/** Bajo tierra no hay día ni noche: no duerme. */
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

	public int getCrystalStage() {
		return entityData.get(STAGE);
	}

	public void setCrystalStage(int stage) {
		entityData.set(STAGE, Math.clamp(stage, 0, MAX_STAGE));
	}

	/** Llamado al comerse un bloque de piedra. */
	public void ateStone() {
		stoneEaten++;
		eat(5f);
		setCrystalStage(stoneEaten / STONE_PER_STAGE);
		playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 0.8f + random.nextFloat() * 0.4f);
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Items.BRUSH)) {
			if (getCrystalStage() < MAX_STAGE) {
				return InteractionResult.PASS;
			}
			if (level() instanceof ServerLevel level) {
				brush(level);
				stack.hurtAndBreak(16, player, hand);
			}
			return InteractionResult.SUCCESS;
		}
		if (!isTame() && stack.is(Items.AMETHYST_SHARD)) {
			if (!level().isClientSide()) {
				stack.consume(1, player);
				if (random.nextFloat() < 0.33f) {
					tame(player);
					level().broadcastEntityEvent(this, (byte) 7);
				} else {
					level().broadcastEntityEvent(this, (byte) 6);
				}
			}
			return InteractionResult.SUCCESS;
		}
		if (isTame() && isOwnedBy(player) && stack.isEmpty()) {
			if (!level().isClientSide()) {
				setOrderedToSit(!isOrderedToSit());
				setInSittingPose(isOrderedToSit());
				getNavigation().stop();
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/** Etapa 3 cepillada: 2–4 fragmentos y vuelve a la 0. */
	public void brush(ServerLevel level) {
		int shards = 2 + random.nextInt(3);
		spawnAtLocation(level, new ItemStack(ModItems.CRYSTAL_SHARD, shards));
		level.playSound(null, this, SoundEvents.ARMADILLO_BRUSH, SoundSource.NEUTRAL, 1f, 1f);
		level.playSound(null, this, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 1f, 1.2f);
		stoneEaten = 0;
		setCrystalStage(0);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		if (getCrystalStage() > 0) {
			spawnAtLocation(level, new ItemStack(ModItems.CRYSTAL_SHARD, 1 + random.nextInt(2)));
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("StoneEaten", stoneEaten);
		output.putInt("CrystalStage", getCrystalStage());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		stoneEaten = input.getIntOr("StoneEaten", 0);
		setCrystalStage(input.getIntOr("CrystalStage", 0));
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.MOLE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.MOLE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.MOLE_DEATH;
	}
}
