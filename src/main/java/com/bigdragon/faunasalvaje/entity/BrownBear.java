package com.bigdragon.faunasalvaje.entity;

import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import com.bigdragon.faunasalvaje.entity.ai.FollowMotherGoal;
import com.bigdragon.faunasalvaje.entity.ai.HuntPreyGoal;
import com.bigdragon.faunasalvaje.entity.ai.ProtectOffspringGoal;
import com.bigdragon.faunasalvaje.entity.ai.SeekSweetsGoal;
import com.bigdragon.faunasalvaje.entity.ai.SleepGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModSounds;
import com.bigdragon.faunasalvaje.registry.ModTags;

/**
 * Oso pardo: depredador neutral. Con hambre caza venados, jabalíes y ratones; le gustan las bayas y la miel.
 * Ataca a quien se acerque a menos de 6 bloques de sus crías. Duerme de noche.
 */
public class BrownBear extends WildAnimal {
	private static final Diet DIET = Diet.of(Diet.Type.OMNIVORE, List.of(ModTags.PREY_SMALL, ModTags.PREY_MEDIUM));

	public BrownBear(EntityType<? extends BrownBear> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.ATTACK_DAMAGE, 7.0)
				.add(Attributes.FOLLOW_RANGE, 20.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.45, true));
		goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, false));
		goalSelector.addGoal(4, new FollowMotherGoal(this, 1.2));
		goalSelector.addGoal(5, new SeekSweetsGoal(this, 1.0));
		goalSelector.addGoal(6, new SleepGoal(this));
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.7));
		goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
		goalSelector.addGoal(9, new RandomLookAroundGoal(this));
		// La madre defiende a la cría golpeada (setAlertOthers avisa a los osos cercanos).
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new ProtectOffspringGoal(this, 6.0, ModSounds.BEAR_WARNING));
		targetSelector.addGoal(3, new HuntPreyGoal(this));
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
	public boolean isFood(ItemStack stack) {
		return stack.is(Items.SALMON) || stack.is(Items.HONEY_BOTTLE);
	}

	/** Aparición natural: a veces una madre con 1–2 crías. */
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData groupData) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, groupData);
		if ((reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) && !isBaby() && random.nextFloat() < 0.35f) {
			int cubs = 1 + random.nextInt(2);
			for (int i = 0; i < cubs; i++) {
				BrownBear cub = (BrownBear) getType().create(level.getLevel(), EntitySpawnReason.NATURAL);
				if (cub == null) {
					continue;
				}
				cub.setBaby(true);
				cub.setMotherId(getUUID());
				cub.snapTo(getX() + random.nextGaussian() * 0.5, getY(), getZ() + random.nextGaussian() * 0.5, random.nextFloat() * 360f, 0f);
				level.addFreshEntityWithPassengers(cub);
			}
		}
		return data;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isResting() ? null : ModSounds.BEAR_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.BEAR_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.BEAR_DEATH;
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, net.minecraft.world.entity.Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit) {
			playSound(ModSounds.BEAR_WARNING, 1f, 1f);
		}
		return hit;
	}
}
