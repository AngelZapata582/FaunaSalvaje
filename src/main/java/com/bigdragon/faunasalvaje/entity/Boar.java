package com.bigdragon.faunasalvaje.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import com.bigdragon.faunasalvaje.entity.ai.ChargeGoal;
import com.bigdragon.faunasalvaje.entity.ai.FollowMotherGoal;
import com.bigdragon.faunasalvaje.entity.ai.HerdFollowGoal;
import com.bigdragon.faunasalvaje.entity.ai.ProtectOffspringGoal;
import com.bigdragon.faunasalvaje.entity.ai.RootGoal;
import com.bigdragon.faunasalvaje.entity.ai.SleepGoal;
import com.bigdragon.faunasalvaje.entity.base.Activity;
import com.bigdragon.faunasalvaje.entity.base.Diet;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModItems;
import com.bigdragon.faunasalvaje.registry.ModSounds;

/**
 * Jabalí: neutral. Si lo golpean (o golpean a uno de su grupo) embiste: retrocede, carga y empuja fuerte. Escarba
 * buscando comida. Es presa del oso y del grifo, pero se defiende igual que contra el jugador.
 */
public class Boar extends WildAnimal {
	private static final EntityDataAccessor<Boolean> CHARGING = SynchedEntityData.defineId(Boar.class, EntityDataSerializers.BOOLEAN);

	public Boar(EntityType<? extends Boar> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes()
				.add(Attributes.MAX_HEALTH, 20.0)
				.add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.ATTACK_DAMAGE, 4.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(CHARGING, false);
	}

	public boolean isCharging() {
		return entityData.get(CHARGING);
	}

	public void setCharging(boolean charging) {
		entityData.set(CHARGING, charging);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new ChargeGoal(this));
		goalSelector.addGoal(2, new BreedGoal(this, 1.0));
		goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
		goalSelector.addGoal(4, new FollowMotherGoal(this, 1.15));
		goalSelector.addGoal(5, new HerdFollowGoal(this, 1.0));
		goalSelector.addGoal(6, new RootGoal(this));
		goalSelector.addGoal(7, new SleepGoal(this));
		goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
		goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6f));
		goalSelector.addGoal(10, new RandomLookAroundGoal(this));
		targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
		targetSelector.addGoal(2, new ProtectOffspringGoal(this, 4.0, null));
	}

	@Override
	public Diet getDiet() {
		return Diet.of(Diet.Type.OMNIVORE, java.util.List.of());
	}

	@Override
	public Activity getActivity() {
		return Activity.CREPUSCULAR;
	}

	/** Crepuscular, pero solo duerme de noche cerrada: de día anda (si no, casi nunca se le vería). */
	@Override
	public boolean canFallAsleep() {
		return super.canFallAsleep() && level().isDarkOutside();
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(Items.CARROT) || stack.is(Items.POTATO) || stack.is(ModItems.ACORN);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isResting() ? null : ModSounds.BOAR_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.BOAR_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.BOAR_DEATH;
	}
}
