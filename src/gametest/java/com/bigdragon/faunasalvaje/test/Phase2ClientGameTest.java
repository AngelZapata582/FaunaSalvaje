package com.bigdragon.faunasalvaje.test;

import java.util.function.Consumer;
import java.util.function.Function;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.bigdragon.faunasalvaje.block.CaimanEggBlock;
import com.bigdragon.faunasalvaje.entity.Alpaca;
import com.bigdragon.faunasalvaje.entity.Boar;
import com.bigdragon.faunasalvaje.entity.Butterfly;
import com.bigdragon.faunasalvaje.entity.Caiman;
import com.bigdragon.faunasalvaje.entity.CrystalMole;
import com.bigdragon.faunasalvaje.entity.DuneSerpent;
import com.bigdragon.faunasalvaje.entity.FieldMouse;
import com.bigdragon.faunasalvaje.entity.Lanternbug;
import com.bigdragon.faunasalvaje.entity.Owl;
import com.bigdragon.faunasalvaje.entity.ai.DigTunnelGoal;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModBlocks;
import com.bigdragon.faunasalvaje.registry.ModComponents;
import com.bigdragon.faunasalvaje.registry.ModEntities;
import com.bigdragon.faunasalvaje.registry.ModItems;

/**
 * Fase 2 en un mundo real: fila con las 8 criaturas (y variantes) para capturas {@code fase2-*}, y una prueba de cada
 * mecánica: embestida del jabalí, aviso del búho, emboscada y huevos del caimán, polinización, luz del farolillo,
 * topo (cristales, cepillo, olfatear menas), serpiente (se entierra y caza), alpaca (domar, trasquilar, teñir, cofre)
 * y la red para insectos.
 */
@SuppressWarnings("UnstableApiUsage")
public class Phase2ClientGameTest implements FabricClientGameTest {
	private static final int Y = 150;

	private ClientGameTestContext context;
	private TestSingleplayerContext singleplayer;
	private TestServerContext server;
	private BlockPos base;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(state -> state.setSeed("20261129"))
				.create()) {
			this.context = context;
			this.singleplayer = singleplayer;
			this.server = singleplayer.getServer();
			context.waitTicks(40);
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule random_tick_speed 0");
			server.runCommand("difficulty easy");
			base = server.computeOnServer(s -> {
				ServerPlayer player = player(s);
				return new BlockPos(player.getBlockX(), Y, player.getBlockZ());
			});
			platform();
			context.waitTicks(20);

			lineup();
			boarCharge();
			owlWarns();
			caimanAmbushAndEggs();
			butterflyPollinates();
			lanternbugLight();
			crystalMole();
			duneSerpent();
			alpaca();
			bugNet();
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
					level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
					for (int y = 0; y < 8; y++) {
						level.setBlockAndUpdate(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
		});
	}

	private void reset() {
		server.runCommand("kill @e[type=!player]");
		platform();
		server.runCommand("time set noon");
		context.waitTicks(5);
	}

	private <T extends Mob> T spawn(MinecraftServer s, EntityType<T> type, double x, double y, double z, float yaw, Consumer<T> setup) {
		ServerLevel level = level(s);
		T mob = type.create(level, EntitySpawnReason.COMMAND);
		mob.snapTo(base.getX() + x + 0.5, base.getY() + y, base.getZ() + z + 0.5, yaw, 0);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		mob.setPersistenceRequired();
		setup.accept(mob);
		level.addFreshEntity(mob);
		return mob;
	}

	private <T extends Mob> T spawn(EntityType<T> type, double x, double y, double z, Consumer<T> setup) {
		return server.computeOnServer(s -> spawn(s, type, x, y, z, 0, setup));
	}

	private void look(double dx, double dy, double dz, double tx, double ty, double tz) {
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.teleportTo(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(base.getX() + tx, base.getY() + ty, base.getZ() + tz));
			player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		});
	}

	private void set(int x, int y, int z, net.minecraft.world.level.block.state.BlockState state) {
		server.runOnServer(s -> level(s).setBlockAndUpdate(base.offset(x, y, z), state));
	}

	/** Espera hasta que se cumpla (comprobado en el servidor cada segundo). */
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
		Consumer<Mob> still = m -> m.setNoAi(true);
		server.runOnServer(s -> {
			spawn(s, ModEntities.BOAR, -9, 0, 0, 0, still::accept);
			spawn(s, ModEntities.BOAR, -7, 0, 0, 0, b -> { still.accept(b); b.setBaby(true); });
			spawn(s, ModEntities.OWL, -5, 0, 0, 0, still::accept);
			spawn(s, ModEntities.OWL, -4, 0, 0, 0, o -> { still.accept(o); o.setResting(true); });
			spawn(s, ModEntities.CAIMAN, -1.5, 0, 0, 0, still::accept);
			spawn(s, ModEntities.CAIMAN, 1, 0, 0, 0, c -> { still.accept(c); c.setBaby(true); });
			spawn(s, ModEntities.CRYSTAL_MOLE, 3, 0, 0, 0, m -> { still.accept(m); m.setCrystalStage(3); });
			spawn(s, ModEntities.CRYSTAL_MOLE, 4.5, 0, 0, 0, m -> { still.accept(m); m.setCrystalStage(1); });
			spawn(s, ModEntities.DUNE_SERPENT, 7, 0, -1, 0, still::accept);
			// Fila de atrás: alpacas (una con cofre, una trasquilada, una teñida) y bichos.
			Alpaca.Variant[] variants = Alpaca.Variant.values();
			for (int i = 0; i < variants.length; i++) {
				int index = i;
				spawn(s, ModEntities.ALPACA, -8 + i * 2.2, 0, 5, 0, a -> {
					still.accept(a);
					a.setAlpacaVariant(variants[index]);
					if (index == 1) {
						a.setChest(true);
					}
					if (index == 3) {
						a.setSheared(true);
					}
				});
			}
			spawn(s, ModEntities.ALPACA, 3.5, 0, 5, 0, a -> { still.accept(a); a.setBaby(true); });
			for (int i = 0; i < Butterfly.VARIANTS; i++) {
				int variant = i;
				spawn(s, ModEntities.BUTTERFLY, 5 + i * 0.8, 1.2 + (i % 2) * 0.4, 4, 0, b -> {
					still.accept(b);
					b.setNoGravity(true);
					b.setVariant(variant);
				});
			}
			spawn(s, ModEntities.LANTERNBUG, 9.5, 1.2, 4, 0, b -> { still.accept(b); b.setNoGravity(true); });
		});
		context.waitTicks(10);
		// Tiñe la tercera alpaca de rojo, como lo haría un jugador.
		server.runOnServer(s -> level(s).getEntitiesOfClass(Alpaca.class, new AABB(base).inflate(20)).stream()
				.filter(a -> a.getAlpacaVariant() == Alpaca.Variant.BLACK).forEach(a -> {
					ServerPlayer player = player(s);
					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pick(net.minecraft.world.item.DyeColor.RED)));
					a.mobInteract(player, InteractionHand.MAIN_HAND);
				}));
		context.waitTicks(20);
		look(0, 2.6, 11, 0, 0.6, 2);
		context.waitTicks(30);
		context.takeScreenshot("fase2-lineup");
		look(-6, 1.4, 4.5, -6, 0.5, 0);
		context.waitTicks(20);
		context.takeScreenshot("fase2-boar-owl");
		look(1.5, 1.2, 3.5, 1.5, 0.3, 0);
		context.waitTicks(20);
		context.takeScreenshot("fase2-caiman-mole");
		look(5, 1.3, 2.5, 7, 0.3, -2);
		context.waitTicks(20);
		context.takeScreenshot("fase2-serpent");
		look(-3, 2.2, 11, -3, 0.9, 5);
		context.waitTicks(20);
		context.takeScreenshot("fase2-alpacas");
		look(7, 1.6, 7.5, 7, 1.2, 4);
		context.waitTicks(20);
		context.takeScreenshot("fase2-bugs");
		server.runCommand("time set midnight");
		context.waitTicks(20);
		context.takeScreenshot("fase2-bugs-night");
		reset();
	}

	// ---- Mecánicas ----

	private void boarCharge() {
		var bear = spawn(ModEntities.BROWN_BEAR, 5, 0, 0, b -> b.setNoAi(true));
		Boar boar = spawn(ModEntities.BOAR, -2, 0, 0, b -> { });
		server.runOnServer(s -> boar.setTarget(bear));
		boolean hit = waitFor(15, s -> bear.getHealth() < bear.getMaxHealth());
		check(hit, "El jabalí no embistió al oso en 15 s");
		log("jabalí: embistió; vida del oso " + server.computeOnServer(s -> bear.getHealth()));
		reset();
	}

	private void owlWarns() {
		server.runCommand("time set midnight");
		Owl owl = spawn(ModEntities.OWL, 0, 0, 0, o -> { });
		server.runOnServer(s -> {
			owl.tame(player(s));
			owl.setOrderedToSit(true);
			spawn(s, EntityTypes.ZOMBIE, 10, 0, 0, 0, z -> z.setNoAi(true));
		});
		boolean warned = waitFor(8, s -> owl.getLastWarnTick() > 0);
		check(warned, "El búho domesticado no avisó del zombi a 10 bloques");
		log("búho: avisó del zombi");
		reset();
	}

	private void caimanAmbushAndEggs() {
		// Charca de 7x7 de un bloque de hondo.
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					level.setBlockAndUpdate(base.offset(x, -2, z), Blocks.MUD.defaultBlockState());
					level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.WATER.defaultBlockState());
				}
			}
		});
		Caiman caiman = spawn(ModEntities.CAIMAN, 0, -1, 0, c -> c.setHunger(10f));
		context.waitTicks(40);
		FieldMouse mouse = spawn(ModEntities.FIELD_MOUSE, 5, 0, 0, m -> m.setNoAi(true));
		boolean caught = waitFor(20, s -> !mouse.isAlive());
		check(caught, "El caimán hambriento no atrapó al ratón junto al agua");
		log("caimán: atrapó al ratón; hambre " + server.computeOnServer(s -> caiman.getHunger()));
		look(-3, 2.5, 6, 0, -0.5, 0);
		context.waitTicks(20);
		context.takeScreenshot("fase2-caiman-water");
		// Huevos: dos caimanes en celo ponen 1–2 en tierra.
		server.runOnServer(s -> {
			spawn(s, ModEntities.CAIMAN, 6, 0, 2, 0, c -> c.setInLove(null));
			spawn(s, ModEntities.CAIMAN, 7, 0, 2, 0, c -> c.setInLove(null));
		});
		boolean eggs = waitFor(20, s -> {
			ServerLevel level = level(s);
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-10, -2, -10), base.offset(15, 3, 15))) {
				if (level.getBlockState(pos).is(ModBlocks.CAIMAN_EGG)) {
					return true;
				}
			}
			return false;
		});
		check(eggs, "Los caimanes en celo no pusieron huevos");
		log("caimán: puso huevos (eclosionan en " + CaimanEggBlock.HATCH_TICKS / 20 + " s)");
		reset();
	}

	private void butterflyPollinates() {
		set(0, 0, 0, Blocks.POPPY.defaultBlockState());
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					if (x != 0 || z != 0) {
						level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.FARMLAND.defaultBlockState());
						level.setBlockAndUpdate(base.offset(x, 0, z), ((CropBlock) Blocks.WHEAT).getStateForAge(0));
					}
				}
			}
		});
		Butterfly butterfly = spawn(ModEntities.BUTTERFLY, 0, 1.5, 0, b -> { });
		boolean grew = server.computeOnServer(s -> butterfly.pollinate(level(s), base));
		int grown = server.computeOnServer(s -> {
			int n = 0;
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-3, 0, -3), base.offset(3, 0, 3))) {
				var state = level(s).getBlockState(pos);
				if (state.getBlock() instanceof CropBlock crop && crop.getAge(state) > 0) {
					n++;
				}
			}
			return n;
		});
		check(grew && grown > 0, "La mariposa no polinizó ningún cultivo (random_tick_speed 0, solo ella)");
		log("mariposa: polinizó " + grown + " cultivo(s)");
		reset();
	}

	private void lanternbugLight() {
		server.runCommand("time set midnight");
		Lanternbug bug = spawn(ModEntities.LANTERNBUG, 0, 1.5, 0, b -> b.setNoGravity(true));
		context.waitTicks(10);
		BlockPos light = server.computeOnServer(s -> bug.getLightPos());
		check(light != null, "El farolillo no puso su bloque de luz");
		int level = server.computeOnServer(s -> {
			var state = level(s).getBlockState(light);
			return state.is(Blocks.LIGHT) ? state.getValue(LightBlock.LEVEL) : -1;
		});
		check(level == Lanternbug.LIGHT_LEVEL, "Luz del farolillo " + level + ", se esperaba 10");
		look(3, 1.5, 3, 0, 1.5, 0);
		context.waitTicks(20);
		context.takeScreenshot("fase2-lanternbug-light");
		server.runOnServer(s -> bug.kill(level(s)));
		context.waitTicks(30);
		boolean cleared = server.computeOnServer(s -> !level(s).getBlockState(light).is(Blocks.LIGHT));
		check(cleared, "Al morir el farolillo quedó su bloque de luz");
		log("farolillo: luz 10 y se limpia al morir");
		reset();
	}

	private void crystalMole() {
		// Cámara de piedra con una mena de hierro a 5 bloques.
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-8, -1, -8), base.offset(8, 4, 8))) {
				level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
			}
			level.setBlockAndUpdate(base, Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(base.above(), Blocks.AIR.defaultBlockState());
			level.setBlockAndUpdate(base.offset(5, 0, 0), Blocks.IRON_ORE.defaultBlockState());
		});
		CrystalMole mole = spawn(ModEntities.CRYSTAL_MOLE, 0, 0, 0, m -> { });
		// Comer piedra hace crecer los cristales.
		server.runOnServer(s -> {
			for (int i = 0; i < CrystalMole.STONE_PER_STAGE; i++) {
				mole.ateStone();
			}
		});
		check(server.computeOnServer(s -> mole.getCrystalStage()) == 1, "4 bloques de piedra no dieron la etapa 1");
		// Cepillar en la etapa 3.
		server.runOnServer(s -> {
			mole.setCrystalStage(3);
			ServerPlayer player = player(s);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BRUSH));
			mole.mobInteract(player, InteractionHand.MAIN_HAND);
		});
		context.waitTicks(5);
		int shards = server.computeOnServer(s -> level(s).getEntitiesOfClass(ItemEntity.class, mole.getBoundingBox().inflate(3),
				e -> e.getItem().is(ModItems.CRYSTAL_SHARD)).stream().mapToInt(e -> e.getItem().getCount()).sum());
		check(shards >= 2 && server.computeOnServer(s -> mole.getCrystalStage()) == 0, "El cepillo no dio fragmentos (" + shards + ")");
		log("topo: etapa por piedra, cepillado da " + shards + " fragmentos");
		// Domesticado y sentado no; de pie, olfatea la mena y cava hasta ella.
		server.runOnServer(s -> {
			level(s).getEntitiesOfClass(ItemEntity.class, mole.getBoundingBox().inflate(3)).forEach(ItemEntity::discard);
			mole.tame(player(s));
			mole.setOrderedToSit(false);
		});
		boolean dug = waitFor(40, s -> mole.position().distanceTo(Vec3.atCenterOf(base.offset(5, 0, 0))) < 2.6);
		double distance = server.computeOnServer(s -> mole.position().distanceTo(Vec3.atCenterOf(base.offset(5, 0, 0))));
		check(dug, "El topo domesticado no cavó hasta la mena (a " + distance + ")");
		check(server.computeOnServer(s -> level(s).getBlockState(base.offset(5, 0, 0)).is(Blocks.IRON_ORE)), "El topo rompió la mena");
		log("topo: cavó hasta la mena (a " + distance + " bloques)");
		check(server.computeOnServer(s -> DigTunnelGoal.canDig(level(s))), "mobGriefing/config");
		reset();
	}

	private void duneSerpent() {
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = -10; x <= 10; x++) {
				for (int z = -10; z <= 10; z++) {
					level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.SAND.defaultBlockState());
				}
			}
		});
		DuneSerpent serpent = spawn(ModEntities.DUNE_SERPENT, 0, 0, 0, d -> d.setHunger(10f));
		boolean buried = waitFor(12, s -> serpent.isBuried());
		check(buried, "La serpiente no se enterró en la arena");
		look(3, 1.5, 3, 0, 0, 0);
		context.waitTicks(10);
		context.takeScreenshot("fase2-serpent-buried");
		FieldMouse mouse = spawn(ModEntities.FIELD_MOUSE, 3, 0, 0, m -> m.setNoAi(true));
		boolean ate = waitFor(20, s -> !mouse.isAlive());
		check(ate, "La serpiente hambrienta no salió a cazar al ratón");
		log("serpiente: se entierra y caza");
		look(4, 1.4, 4, 0, 0.2, 0);
		context.waitTicks(10);
		context.takeScreenshot("fase2-serpent-hunting");
		reset();
	}

	private void alpaca() {
		Alpaca alpaca = spawn(ModEntities.ALPACA, 0, 0, 0, a -> a.setAlpacaVariant(Alpaca.Variant.BROWN));
		boolean tamed = server.computeOnServer(s -> {
			ServerPlayer player = player(s);
			for (int i = 0; i < 20 && !alpaca.isTamed(); i++) {
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HAY_BLOCK));
				alpaca.mobInteract(player, InteractionHand.MAIN_HAND);
			}
			return alpaca.isTamed();
		});
		check(tamed, "No se pudo domesticar la alpaca con heno");
		server.runOnServer(s -> {
			ServerPlayer player = player(s);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
			alpaca.mobInteract(player, InteractionHand.MAIN_HAND);
		});
		context.waitTicks(10);
		int wool = server.computeOnServer(s -> level(s).getEntitiesOfClass(ItemEntity.class, alpaca.getBoundingBox().inflate(4),
				e -> e.getItem().is(Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BROWN).asItem())).stream().mapToInt(e -> e.getItem().getCount()).sum());
		check(wool >= 1 && server.computeOnServer(s -> alpaca.isSheared()), "Trasquilar no dio lana marrón");
		server.runOnServer(s -> alpaca.setChest(true));
		check(server.computeOnServer(s -> alpaca.getInventoryColumns() * 3) == 15, "El cofre de la alpaca no tiene 15 casillas");
		log("alpaca: domada con heno, " + wool + " de lana marrón, cofre de 15");
		reset();
	}

	private void bugNet() {
		Butterfly butterfly = spawn(ModEntities.BUTTERFLY, 1, 1, 0, b -> { b.setVariant(4); b.setNoAi(true); });
		int variant = server.computeOnServer(s -> {
			ServerPlayer player = player(s);
			player.getInventory().clearContent();
			ItemStack net = new ItemStack(ModItems.BUG_NET);
			player.setItemInHand(InteractionHand.MAIN_HAND, net);
			net.getItem().interactLivingEntity(net, player, butterfly, InteractionHand.MAIN_HAND);
			for (ItemStack stack : player.getInventory()) {
				if (stack.is(ModItems.CAUGHT_BUTTERFLY)) {
					return stack.getOrDefault(ModComponents.BUTTERFLY_VARIANT, -1);
				}
			}
			return -1;
		});
		check(variant == 4, "La red no guardó la mariposa con su variante (" + variant + ")");
		log("red: mariposa morada atrapada");
	}
}
