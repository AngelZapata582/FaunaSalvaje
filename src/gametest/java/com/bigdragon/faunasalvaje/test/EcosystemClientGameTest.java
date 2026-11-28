package com.bigdragon.faunasalvaje.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.bigdragon.faunasalvaje.entity.Deer;
import com.bigdragon.faunasalvaje.entity.base.WildAnimal;
import com.bigdragon.faunasalvaje.registry.ModEntities;

/**
 * Criterio de la fase 1 en un mundo real: los osos cazan venados y ratones con hambre, los venados huyen en manada y
 * los ratones se comen los cultivos. Además deja capturas {@code fauna-*} de los modelos (adultos, crías, dormidos)
 * y de la etiqueta de {@code /fauna debug}.
 */
@SuppressWarnings("UnstableApiUsage")
public class EcosystemClientGameTest implements FabricClientGameTest {
	/** Plataforma en el cielo: nada del terreno estorba. */
	private static final int Y = 150;

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(state -> state.setSeed("20261128"))
				.create()) {
			TestServerContext server = singleplayer.getServer();
			context.waitTicks(40);
			server.runCommand("gamemode spectator @a");
			server.runCommand("time set noon");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("difficulty easy");
			BlockPos base = server.computeOnServer(s -> {
				ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
				return new BlockPos(player.getBlockX(), Y, player.getBlockZ());
			});
			platform(server, base, 30);
			context.waitTicks(20);

			lineup(context, singleplayer, base);
			cropTest(context, server, base);
			huntTest(context, server, base);
			herdTest(context, server, base);
			debugTest(context, singleplayer, base);
		}
	}

	// ---- Escena ----

	private static void platform(TestServerContext server, BlockPos base, int r) {
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = -r; x <= r; x++) {
				for (int z = -r; z <= r; z++) {
					level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState());
					for (int y = 0; y < 6; y++) {
						level.setBlockAndUpdate(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
		});
	}

	private static void clearCreatures(TestServerContext server) {
		server.runCommand("kill @e[type=!player]");
	}

	private static ServerLevel level(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst().level();
	}

	private static <T extends WildAnimal> T spawn(MinecraftServer s, EntityType<T> type, BlockPos base, double x, double z,
			float yaw, Consumer<T> setup) {
		ServerLevel level = level(s);
		T animal = type.create(level, EntitySpawnReason.COMMAND);
		animal.snapTo(base.getX() + x + 0.5, base.getY(), base.getZ() + z + 0.5, yaw, 0);
		animal.setYBodyRot(yaw);
		animal.setYHeadRot(yaw);
		animal.setPersistenceRequired();
		setup.accept(animal);
		level.addFreshEntity(animal);
		return animal;
	}

	private static void look(TestSingleplayerContext singleplayer, BlockPos base, double dx, double dy, double dz, double tx, double ty, double tz) {
		singleplayer.getServer().runOnServer(s -> {
			ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
			player.teleportTo(base.getX() + dx, base.getY() + dy, base.getZ() + dz);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(base.getX() + tx, base.getY() + ty, base.getZ() + tz));
			player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		});
	}

	// ---- Modelos ----

	private void lineup(ClientGameTestContext context, TestSingleplayerContext singleplayer, BlockPos base) {
		TestServerContext server = singleplayer.getServer();
		List<WildAnimal> sleepers = server.computeOnServer(s -> {
			List<WildAnimal> out = new ArrayList<>();
			Consumer<WildAnimal> still = a -> a.setNoAi(true);
			spawn(s, ModEntities.DEER, base, -6, 0, 0, a -> { still.accept(a); a.setVariant(Deer.FEMALE); });
			spawn(s, ModEntities.DEER, base, -3.5, 0, 0, a -> { still.accept(a); a.setVariant(Deer.MALE); });
			spawn(s, ModEntities.DEER, base, -1.5, 0, 0, a -> { still.accept(a); a.setBaby(true); });
			spawn(s, ModEntities.BROWN_BEAR, base, 1.5, 0, 0, still::accept);
			spawn(s, ModEntities.BROWN_BEAR, base, 4, 0, 0, a -> { still.accept(a); a.setBaby(true); });
			spawn(s, ModEntities.FIELD_MOUSE, base, 5.5, 0, 0, still::accept);
			spawn(s, ModEntities.FIELD_MOUSE, base, 6.3, 0, 0, a -> { still.accept(a); a.setBaby(true); });
			// Fila de atrás, dormidos.
			out.add(spawn(s, ModEntities.DEER, base, -4, 4, 0, a -> { still.accept(a); a.setVariant(Deer.MALE); }));
			out.add(spawn(s, ModEntities.BROWN_BEAR, base, 0.5, 4, 0, still::accept));
			out.add(spawn(s, ModEntities.FIELD_MOUSE, base, 4, 4, 0, still::accept));
			return out;
		});
		server.runOnServer(s -> sleepers.forEach(a -> a.setResting(true)));
		context.waitTicks(20);
		// De frente (miran a +Z... el jugador se pone delante, en +Z, mirando a -Z).
		look(singleplayer, base, 0, 2.5, 9, 0, 0.8, 0);
		context.waitTicks(30);
		context.takeScreenshot("fauna-lineup-front");
		look(singleplayer, base, 9, 2.0, 2, 0, 0.6, 2);
		context.waitTicks(20);
		context.takeScreenshot("fauna-lineup-side");
		look(singleplayer, base, 6.5, 1.0, 2.0, 5.5, 0.2, 0);
		context.waitTicks(20);
		context.takeScreenshot("fauna-mouse-close");
		look(singleplayer, base, -4, 1.2, 8, -4, 0.4, 4);
		context.waitTicks(20);
		context.takeScreenshot("fauna-deer-sleeping");
		look(singleplayer, base, -6, 1.0, 1.2, -5.5, 0.4, -1);
		context.waitTicks(20);
		context.takeScreenshot("fauna-deer-side");
		look(singleplayer, base, 3, 1.6, 3.5, 2.5, 0.6, 0);
		context.waitTicks(20);
		context.takeScreenshot("fauna-bears-close");
		clearCreatures(server);
		context.waitTicks(5);
	}

	// ---- El oso caza ----

	private void huntTest(ClientGameTestContext context, TestServerContext server, BlockPos base) {
		// Corral de 9x9 con muro de cristal para que la presa no escape.
		server.runOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = -5; x <= 5; x++) {
				for (int z = -5; z <= 5; z++) {
					if (Math.abs(x) == 5 || Math.abs(z) == 5) {
						for (int y = 0; y < 3; y++) {
							level.setBlockAndUpdate(base.offset(x, y, z), Blocks.GLASS.defaultBlockState());
						}
					}
				}
			}
		});
		var actors = server.computeOnServer(s -> new Object[] {
				spawn(s, ModEntities.BROWN_BEAR, base, -3, 0, 0, a -> a.setHunger(5f)),
				spawn(s, ModEntities.FIELD_MOUSE, base, 3, 3, 0, a -> { }),
				spawn(s, ModEntities.DEER, base, 3, -3, 0, a -> { })
		});
		WildAnimal bear = (WildAnimal) actors[0];
		WildAnimal mouse = (WildAnimal) actors[1];
		WildAnimal deer = (WildAnimal) actors[2];
		boolean ok = false;
		for (int i = 0; i < 60 && !ok; i++) {
			context.waitTicks(20);
			ok = server.computeOnServer(s -> !mouse.isAlive() && !deer.isAlive());
		}
		float hunger = server.computeOnServer(s -> bear.getHunger());
		boolean mouseDead = server.computeOnServer(s -> !mouse.isAlive());
		boolean deerDead = server.computeOnServer(s -> !deer.isAlive());
		if (!mouseDead && !deerDead) {
			throw new AssertionError("El oso hambriento no cazó nada en 60 s (hambre " + hunger + ")");
		}
		if (hunger <= 5f) {
			throw new AssertionError("El oso cazó pero no comió: hambre " + hunger);
		}
		System.out.println("[fauna-test] caza: ratón muerto=" + mouseDead + ", venado muerto=" + deerDead + ", hambre del oso=" + hunger);
		clearCreatures(server);
		platform(server, base, 30);
		context.waitTicks(5);
	}

	// ---- La manada huye junta ----

	private void herdTest(ClientGameTestContext context, TestServerContext server, BlockPos base) {
		List<WildAnimal> herd = server.computeOnServer(s -> {
			List<WildAnimal> out = new ArrayList<>();
			out.add(spawn(s, ModEntities.DEER, base, 0, 0, 0, a -> { }));
			// Los demás a más de 8 bloques del oso: solo los avisa la manada.
			out.add(spawn(s, ModEntities.DEER, base, 9, 2, 0, a -> { }));
			out.add(spawn(s, ModEntities.DEER, base, 9, -2, 0, a -> { }));
			out.add(spawn(s, ModEntities.DEER, base, 11, 0, 0, a -> { }));
			return out;
		});
		context.waitTicks(40);
		server.runOnServer(s -> spawn(s, ModEntities.BROWN_BEAR, base, -3, 0, 0, a -> a.setNoAi(true)));
		boolean allFled = false;
		for (int i = 0; i < 20 && !allFled; i++) {
			context.waitTicks(5);
			allFled = server.computeOnServer(s -> herd.stream().allMatch(WildAnimal::isPanicking));
		}
		if (!allFled) {
			String states = server.computeOnServer(s -> herd.stream().map(d -> d.isPanicking() + "").toList().toString());
			throw new AssertionError("No huyó toda la manada: " + states);
		}
		context.waitTicks(40);
		double minDist = server.computeOnServer(s -> herd.stream()
				.mapToDouble(d -> d.position().distanceTo(Vec3.atBottomCenterOf(base.offset(-3, 0, 0)))).min().orElse(0));
		System.out.println("[fauna-test] manada: todos en pánico; distancia mínima al oso tras 2 s = " + minDist);
		clearCreatures(server);
		context.waitTicks(5);
	}

	// ---- El ratón se come los cultivos ----

	private void cropTest(ClientGameTestContext context, TestServerContext server, BlockPos base) {
		server.runCommand("time set midnight");
		WildAnimal mouse = server.computeOnServer(s -> {
			ServerLevel level = level(s);
			for (int x = 3; x <= 5; x++) {
				for (int z = -1; z <= 1; z++) {
					level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.FARMLAND.defaultBlockState());
					level.setBlockAndUpdate(base.offset(x, 0, z), ((CropBlock) Blocks.WHEAT).getStateForAge(7));
				}
			}
			level.setBlockAndUpdate(base.offset(4, -1, 2), Blocks.WATER.defaultBlockState());
			return spawn(s, ModEntities.FIELD_MOUSE, base, -4, 0, 0, a -> { });
		});
		int eaten = 0;
		for (int i = 0; i < 90 && eaten == 0; i++) {
			context.waitTicks(20);
			if (i % 10 == 0) {
				System.out.println("[fauna-test] ratón: " + server.computeOnServer(s -> mouse.position() + " duerme=" + mouse.isResting()
						+ " oscuro=" + mouse.level().isDarkOutside() + " goals=" + mouse.getGoalSelector().getAvailableGoals().stream()
						.filter(g -> g.isRunning()).map(g -> g.getGoal().getClass().getSimpleName()).toList()));
			}
			eaten = server.computeOnServer(s -> {
				ServerLevel level = level(s);
				int n = 0;
				for (int x = 3; x <= 5; x++) {
					for (int z = -1; z <= 1; z++) {
						var state = level.getBlockState(base.offset(x, 0, z));
						if (state.getBlock() instanceof CropBlock c && c.getAge(state) == 0) {
							n++;
						}
					}
				}
				return n;
			});
		}
		if (eaten == 0) {
			throw new AssertionError("El ratón no se comió ningún cultivo en 90 s de noche");
		}
		System.out.println("[fauna-test] cultivos: el ratón se comió " + eaten);
		clearCreatures(server);
		server.runCommand("time set noon");
		platform(server, base, 30);
		context.waitTicks(5);
	}

	// ---- /fauna debug y /fauna population ----

	private void debugTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, BlockPos base) {
		TestServerContext server = singleplayer.getServer();
		server.runOnServer(s -> {
			spawn(s, ModEntities.DEER, base, -1, 0, 180, a -> a.setNoAi(true));
			spawn(s, ModEntities.BROWN_BEAR, base, 2, 0, 180, a -> a.setNoAi(true));
		});
		context.waitTicks(5);
		server.runCommand("fauna debug @e[type=faunasalvaje:deer]");
		server.runCommand("fauna debug @e[type=faunasalvaje:brown_bear]");
		server.runCommand("fauna population");
		context.waitTicks(30);
		look(singleplayer, base, 0.5, 2.2, -6, 0.5, 1.2, 0);
		context.waitTicks(20);
		context.takeScreenshot("fauna-debug");
		String text = server.computeOnServer(s -> level(s).getEntitiesOfClass(WildAnimal.class,
				new net.minecraft.world.phys.AABB(base).inflate(10)).getFirst().getDebugText());
		if (!text.startsWith("Hambre")) {
			throw new AssertionError("La etiqueta de depuración no se rellenó: '" + text + "'");
		}
	}
}
