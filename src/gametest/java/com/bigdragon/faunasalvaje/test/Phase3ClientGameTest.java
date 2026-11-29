package com.bigdragon.faunasalvaje.test;

import java.util.function.Consumer;
import java.util.function.Function;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.bigdragon.faunasalvaje.block.AntlerTrophyBlock;
import com.bigdragon.faunasalvaje.block.BearRugBlock;
import com.bigdragon.faunasalvaje.block.GriffinEggBlock;
import com.bigdragon.faunasalvaje.entity.FieldMouse;
import com.bigdragon.faunasalvaje.entity.Griffin;
import com.bigdragon.faunasalvaje.item.SilentArrowItem;
import com.bigdragon.faunasalvaje.registry.ModBlocks;
import com.bigdragon.faunasalvaje.registry.ModEntities;
import com.bigdragon.faunasalvaje.registry.ModItems;

/**
 * Fase 3 en un mundo real: modelos del grifo (salvaje, en vuelo, cría, con silla) y de los ítems y bloques nuevos
 * (capturas {@code fase3-*}); nido con huevo, territorio y robo del huevo; incubación junto al fuego; crecimiento
 * que necesita comida; vuelo montado con las teclas de verdad (espacio sube, agacharse baja sin desmontar, energía);
 * lobos y gatos que cazan presas del mod, y la flecha silenciosa.
 */
@SuppressWarnings("UnstableApiUsage")
public class Phase3ClientGameTest implements FabricClientGameTest {
	private static final int Y = 150;

	private ClientGameTestContext context;
	private TestServerContext server;
	private BlockPos base;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(state -> state.setSeed("20261130"))
				.create()) {
			this.context = context;
			this.server = singleplayer.getServer();
			context.waitTicks(40);
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("difficulty easy");
			base = server.computeOnServer(s -> new BlockPos(player(s).getBlockX(), Y, player(s).getBlockZ()));
			platform();
			context.waitTicks(20);

			lineup();
			nestAndTerritory();
			incubation();
			babyNeedsFood();
			mountedFlight();
			vanillaHunters();
			silentArrow();
		}
	}

	// ---- Utilidades ----

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static ServerLevel level(MinecraftServer s) {
		return player(s).level();
	}

	private void platform() {
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = -30; x <= 30; x++) {
				for (int z = -30; z <= 30; z++) {
					level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
					for (int y = 0; y < 30; y++) {
						level.setBlockAndUpdate(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
		});
	}

	private void reset() {
		server.runCommand("kill @e[type=!player]");
		server.runCommand("gamemode spectator @a");
		platform();
		server.runCommand("time set noon");
		context.waitTicks(25);
	}

	private <T extends Mob> T spawn(EntityType<T> type, double x, double y, double z, float yaw, Consumer<T> setup) {
		return server.computeOnServer(s -> {
			T mob = type.create(level(s), EntitySpawnReason.COMMAND);
			mob.snapTo(base.getX() + x + 0.5, base.getY() + y, base.getZ() + z + 0.5, yaw, 0);
			mob.setYBodyRot(yaw);
			mob.setYHeadRot(yaw);
			mob.setPersistenceRequired();
			setup.accept(mob);
			level(s).addFreshEntity(mob);
			return mob;
		});
	}

	private void look(double dx, double dy, double dz, double tx, double ty, double tz) {
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.teleportTo(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(base.getX() + tx, base.getY() + ty, base.getZ() + tz));
			player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		});
	}

	private boolean waitFor(int seconds, Function<MinecraftServer, Boolean> check) {
		for (int i = 0; i < seconds; i++) {
			context.waitTicks(20);
			if (server.computeOnServer(check::apply)) {
				return true;
			}
		}
		return false;
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
	}

	private static void log(String message) {
		System.out.println("[fauna-test] " + message);
	}

	// ---- Modelos ----

	private void lineup() {
		spawn(ModEntities.CLIFF_GRIFFIN, -6, 0, 0, 0, g -> g.setNoAi(true));
		spawn(ModEntities.CLIFF_GRIFFIN, -1, 3, 0, 0, g -> {
			g.setNoAi(true);
			g.setNoGravity(true);
		});
		spawn(ModEntities.CLIFF_GRIFFIN, 3, 0, 0, 0, g -> {
			g.setNoAi(true);
			g.setBaby(true);
		});
		spawn(ModEntities.CLIFF_GRIFFIN, 7, 0, 0, 0, g -> {
			g.setNoAi(true);
			g.setSaddled(true);
			g.setResting(true);
		});
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			level.setBlockAndUpdate(base.offset(-4, 0, 5), ModBlocks.BEAR_RUG.defaultBlockState().setValue(BearRugBlock.FACING, Direction.SOUTH));
			level.setBlockAndUpdate(base.offset(-1, 0, 6), ModBlocks.GRIFFIN_EGG.defaultBlockState());
			for (int y = 0; y < 3; y++) {
				level.setBlockAndUpdate(base.offset(1, y, 7), Blocks.SPRUCE_PLANKS.defaultBlockState());
			}
			level.setBlockAndUpdate(base.offset(1, 1, 6), ModBlocks.ANTLER_TROPHY.defaultBlockState().setValue(AntlerTrophyBlock.FACING, Direction.NORTH));
			ArmorStand stand = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
			stand.snapTo(base.getX() + 4.5, base.getY(), base.getZ() + 6.5, 180, 0);
			stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.BEAR_PELT_HELMET));
			stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.BEAR_PELT_CHESTPLATE));
			stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.BEAR_PELT_LEGGINGS));
			stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.BEAR_PELT_BOOTS));
			level.addFreshEntity(stand);
			ArmorStand wings = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
			wings.snapTo(base.getX() + 6.5, base.getY(), base.getZ() + 6.5, 0, 0);
			wings.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.GRIFFIN_ELYTRA));
			level.addFreshEntity(wings);
		});
		context.waitTicks(30);
		look(0, 3.5, -10, 0, 1.5, 2);
		context.waitTicks(30);
		context.takeScreenshot("fase3-griffins");
		look(-4, 2.2, 1.5, -2, 0.3, 6);
		context.waitTicks(20);
		context.takeScreenshot("fase3-rug-egg-trophy");
		look(5.5, 1.6, 2.5, 5.5, 1.0, 6.5);
		context.waitTicks(20);
		context.takeScreenshot("fase3-pelt-armor");
		look(5.5, 1.6, 10.5, 5.5, 1.0, 6.5);
		context.waitTicks(20);
		context.takeScreenshot("fase3-armor-back-elytra");
		reset();
	}

	// ---- Nido, territorio y huevo robado ----

	private void nestAndTerritory() {
		Griffin griffin = spawn(ModEntities.CLIFF_GRIFFIN, 0, 0, 0, 0, g -> { });
		boolean nest = waitFor(10, s -> griffin.getNestPos() != null && level(s).getBlockState(griffin.getNestPos()).is(ModBlocks.GRIFFIN_EGG));
		check(nest, "El grifo salvaje no se hizo un nido con huevo");
		BlockPos nestPos = server.computeOnServer(s -> griffin.getNestPos());
		int hay = server.computeOnServer(s -> {
			int n = 0;
			for (BlockPos pos : BlockPos.betweenClosed(nestPos.offset(-1, 0, -1), nestPos.offset(1, 0, 1))) {
				if (level(s).getBlockState(pos).is(Blocks.HAY_BLOCK)) {
					n++;
				}
			}
			return n;
		});
		check(hay >= 3, "Nido sin heno (" + hay + ")");
		look(nestPos.getX() - base.getX() + 4, 3, nestPos.getZ() - base.getZ() + 4, nestPos.getX() - base.getX(), 0, nestPos.getZ() - base.getZ());
		context.waitTicks(20);
		context.takeScreenshot("fase3-nest");
		// Un jugador en supervivencia a 6 bloques del nido: el grifo lo ataca.
		server.runCommand("gamemode survival @a");
		server.runOnServer(s -> player(s).teleportTo(nestPos.getX() + 6.5, nestPos.getY(), nestPos.getZ() + 0.5));
		boolean angry = waitFor(6, s -> griffin.getTarget() == player(s));
		check(angry, "El grifo no defendió su nido");
		log("grifo: nido con " + hay + " de heno y huevo; ataca al que se acerca");
		// Robar el huevo enfada al grifo aunque estés lejos.
		server.runOnServer(s -> {
			griffin.setTarget(null);
			player(s).teleportTo(nestPos.getX() + 0.5, nestPos.getY() + 1, nestPos.getZ() + 2.5);
			player(s).gameMode.destroyBlock(nestPos);
		});
		boolean thief = waitFor(2, s -> griffin.getTarget() == player(s));
		check(thief, "Robar el huevo no enfadó al grifo");
		log("grifo: robar el huevo lo enfada");
		server.runCommand("gamemode spectator @a");
		reset();
	}

	// ---- Incubación ----

	private void incubation() {
		server.runCommand("gamemode survival @a");
		BlockPos cold = base.offset(-3, 0, 0);
		BlockPos warm = base.offset(3, 0, 0);
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			level.setBlockAndUpdate(cold, ModBlocks.GRIFFIN_EGG.defaultBlockState());
			level.setBlockAndUpdate(warm, ModBlocks.GRIFFIN_EGG.defaultBlockState().setValue(GriffinEggBlock.WARMTH, GriffinEggBlock.MAX_WARMTH - 1));
			level.setBlockAndUpdate(warm.offset(1, 0, 0), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
			player(s).teleportTo(base.getX() + 0.5, base.getY() + 2, base.getZ() + 0.5);
			// Un paso de incubación (el tick programado real llega cada 20 s).
			level.getBlockState(cold).tick(level, cold, level.getRandom());
			level.getBlockState(warm).tick(level, warm, level.getRandom());
		});
		context.waitTicks(5);
		int coldWarmth = server.computeOnServer(s -> level(s).getBlockState(cold).getValue(GriffinEggBlock.WARMTH));
		check(coldWarmth == 0, "El huevo sin fuego se calentó (" + coldWarmth + ")");
		Griffin baby = server.computeOnServer(s -> level(s).getEntitiesOfClass(Griffin.class, new net.minecraft.world.phys.AABB(warm).inflate(3), g -> g.isAlive() && g.isBaby())
				.stream().findFirst().orElse(null));
		check(baby != null, "El huevo junto a la fogata no eclosionó");
		check(server.computeOnServer(s -> baby.isBaby() && baby.isTame() && baby.isOwnedBy(player(s))), "La cría no nació domesticada por el jugador");
		log("grifo: huevo frío no avanza; junto a la fogata nace una cría domesticada");
		reset();
	}

	// ---- La cría solo crece si come ----

	private void babyNeedsFood() {
		Griffin baby = spawn(ModEntities.CLIFF_GRIFFIN, 0, 0, 0, 0, g -> {
			g.setAge(-Griffin.GROW_TICKS);
			g.setHunger(10f);
		});
		server.runOnServer(s -> baby.tame(player(s)));
		int before = server.computeOnServer(s -> baby.getAge());
		context.waitTicks(100);
		int hungry = server.computeOnServer(s -> baby.getAge());
		server.runOnServer(s -> baby.setHunger(100f));
		context.waitTicks(100);
		int fed = server.computeOnServer(s -> baby.getAge());
		check(hungry - before <= 2, "La cría hambrienta creció (" + (hungry - before) + " ticks)");
		check(fed - hungry >= 80, "La cría alimentada no creció (" + (fed - hungry) + " ticks)");
		log("grifo: cría con hambre no crece; alimentada crece " + (fed - hungry) + " ticks en 100");
		reset();
	}

	// ---- Vuelo montado con teclas reales ----

	private void mountedFlight() {
		server.runCommand("gamemode survival @a");
		Griffin griffin = spawn(ModEntities.CLIFF_GRIFFIN, 0, 0, 0, 0, g -> { });
		server.runOnServer(s -> {
			griffin.tame(player(s));
			griffin.setSaddled(true);
			griffin.setStamina(Griffin.maxStamina());
			player(s).teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
			player(s).startRiding(griffin, true, true);
		});
		context.waitTicks(20);
		check(server.computeOnServer(s -> player(s).getVehicle() == griffin), "El jugador no montó el grifo");
		double startY = server.computeOnServer(s -> griffin.getY());
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(60);
		context.takeScreenshot("fase3-flying-hud");
		context.getInput().releaseKey(options -> options.keyJump);
		double highY = server.computeOnServer(s -> griffin.getY());
		int stamina = server.computeOnServer(s -> griffin.getStamina());
		check(highY - startY > 4, "El grifo no subió con espacio (" + (highY - startY) + " bloques)");
		check(stamina < Griffin.maxStamina(), "Volar no gastó energía");
		// Agacharse en el aire: baja y no desmonta.
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(15);
		boolean stillRiding = server.computeOnServer(s -> player(s).getVehicle() == griffin);
		double lowY = server.computeOnServer(s -> griffin.getY());
		context.getInput().releaseKey(options -> options.keyShift);
		check(stillRiding, "Agacharse en el aire desmontó al jugador");
		check(lowY < highY, "Agacharse no hizo bajar al grifo");
		log("grifo montado: subió " + String.format("%.1f", highY - startY) + " bloques, energía " + stamina + "/" + Griffin.maxStamina()
				+ ", agacharse baja sin desmontar");
		server.runOnServer(s -> player(s).stopRiding());
		server.runCommand("gamemode spectator @a");
		reset();
	}

	// ---- Fauna vanilla ----

	private void vanillaHunters() {
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = -6; x <= 6; x++) {
				for (int z = -6; z <= 6; z++) {
					if (Math.abs(x) == 6 || Math.abs(z) == 6 || x == 0) {
						for (int y = 0; y < 3; y++) {
							level.setBlockAndUpdate(base.offset(x, y, z), Blocks.GLASS.defaultBlockState());
						}
					}
				}
			}
		});
		spawn(EntityTypes.WOLF, -4, 0, 0, 0, w -> { });
		FieldMouse wolfPrey = spawn(ModEntities.FIELD_MOUSE, -2, 0, 3, 0, m -> m.setNoAi(true));
		spawn(EntityTypes.CAT, 4, 0, 0, 0, c -> { });
		FieldMouse catPrey = spawn(ModEntities.FIELD_MOUSE, 2, 0, 3, 0, m -> m.setNoAi(true));
		boolean wolf = waitFor(40, s -> !wolfPrey.isAlive());
		boolean cat = waitFor(40, s -> !catPrey.isAlive());
		check(wolf, "El lobo no cazó al ratón");
		check(cat, "El gato no cazó al ratón");
		log("vanilla: lobo y gato cazan ratones del mod");
		reset();
	}

	private void silentArrow() {
		server.runCommand("gamemode survival @a");
		var zombie = spawn(EntityTypes.ZOMBIE, 5, 0, 0, 0, z -> { });
		boolean silent = server.computeOnServer(s -> {
			ServerPlayer player = player(s);
			AbstractArrow arrow = ((SilentArrowItem) ModItems.SILENT_ARROW).createArrow(level(s), new ItemStack(ModItems.SILENT_ARROW), player,
					new ItemStack(net.minecraft.world.item.Items.BOW));
			zombie.hurtServer(level(s), level(s).damageSources().arrow(arrow, player), 1f);
			return arrow.isSilent() && zombie.getLastHurtByMob() == null;
		});
		context.waitTicks(10);
		boolean ignores = server.computeOnServer(s -> zombie.getTarget() != player(s) || zombie.getLastHurtByMob() == null);
		check(silent && ignores, "La flecha silenciosa delató al tirador");
		log("flecha silenciosa: no hace ruido ni delata al tirador");
		server.runCommand("gamemode spectator @a");
	}
}
