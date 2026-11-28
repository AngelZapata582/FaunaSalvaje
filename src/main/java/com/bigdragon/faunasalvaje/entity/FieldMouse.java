package com.bigdragon.faunasalvaje.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import com.bigdragon.faunasalvaje.entity.ai.FleeFromPredatorGoal;
import com.bigdragon.faunasalvaje.entity.ai.FollowMotherGoal;
import com.bigdragon.faunasalvaje.entity.ai.RaidCropsGoal;
import com.bigdragon.faunasalvaje.entity.ai.SleepGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModSounds;

/**
 * Ratón de campo: presa pequeña y plaga. De noche busca cultivos maduros y se come uno de vez en cuando.
 * Huye de todo; los osos (y en la fase 3 gatos, zorros, búhos y serpientes) lo cazan.
 */
public class FieldMouse extends WildAnimal {
	public FieldMouse(EntityType<? extends FieldMouse> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 3.0)
				.add(Attributes.MOVEMENT_SPEED, 0.3);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.6));
		goalSelector.addGoal(1, new FleeFromPredatorGoal(this, 1.4, 1.7));
		goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		goalSelector.addGoal(3, new TemptGoal(this, 1.0, this::isFood, true));
		goalSelector.addGoal(4, new FollowMotherGoal(this, 1.2));
		goalSelector.addGoal(5, new RaidCropsGoal(this, 1.1));
		goalSelector.addGoal(6, new SleepGoal(this));
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
	}

	@Override
	public Diet getDiet() {
		return Diet.HERBIVORE;
	}

	@Override
	public Activity getActivity() {
		return Activity.NOCTURNAL;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.BEETROOT_SEEDS) || stack.is(Items.MELON_SEEDS)
				|| stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.TORCHFLOWER_SEEDS);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isResting() ? null : ModSounds.MOUSE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.MOUSE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.MOUSE_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 0.4f;
	}
}
