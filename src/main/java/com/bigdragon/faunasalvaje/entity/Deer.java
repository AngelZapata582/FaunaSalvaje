package com.bigdragon.faunasalvaje.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import com.bigdragon.faunasalvaje.entity.ai.FleeFromPredatorGoal;
import com.bigdragon.faunasalvaje.entity.ai.FollowMotherGoal;
import com.bigdragon.faunasalvaje.entity.ai.GrazeGoal;
import com.bigdragon.faunasalvaje.entity.ai.HerdFollowGoal;
import com.bigdragon.faunasalvaje.entity.ai.HerdPanicGoal;
import com.bigdragon.faunasalvaje.entity.ai.SleepGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModItems;
import com.bigdragon.faunasalvaje.registry.ModSounds;

/**
 * Venado: presa de manada. Pasta, huye de depredadores y de jugadores que no van con sigilo; si uno huye, huye
 * toda la manada. Variante 1 = macho con astas (50 %).
 */
public class Deer extends WildAnimal {
	public static final int FEMALE = 0;
	public static final int MALE = 1;
	/** Velocidad base 0.25; al huir 0.38. */
	private static final double FLEE_SPEED = 0.38 / 0.25;

	public Deer(EntityType<? extends Deer> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 14.0)
				.add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new FleeFromPredatorGoal(this, FLEE_SPEED * 0.9, FLEE_SPEED));
		goalSelector.addGoal(1, new HerdPanicGoal(this, FLEE_SPEED));
		goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
		goalSelector.addGoal(4, new FollowMotherGoal(this, 1.15));
		goalSelector.addGoal(5, new HerdFollowGoal(this, 1.0));
		goalSelector.addGoal(6, new GrazeGoal(this));
		goalSelector.addGoal(7, new SleepGoal(this));
		goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6f));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
	}

	@Override
	public Diet getDiet() {
		return Diet.HERBIVORE;
	}

	@Override
	public Activity getActivity() {
		return Activity.DIURNAL;
	}

	@Override
	protected int pickVariant(RandomSource random) {
		return random.nextBoolean() ? MALE : FEMALE;
	}

	public boolean isMale() {
		return getVariant() == MALE;
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(Items.WHEAT) || stack.is(Items.SWEET_BERRIES);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		// La loot table no sabe de variantes: el asta del macho (10 %) se suelta aquí.
		if (isMale() && !isBaby() && random.nextFloat() < 0.10f) {
			spawnAtLocation(level, new ItemStack(ModItems.ANTLER));
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.DEER_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.DEER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.DEER_DEATH;
	}
}
