# Fauna Salvaje — mod de Minecraft (contexto del proyecto)

Mod privado de Fabric para jugar con amigos: animales reales, criaturas fantásticas y un ecosistema vivo (depredador/presa, manadas, crías). Especificación completa en `docs/ESPECIFICACION.md`; se implementa por fases.

## Sobre el desarrollador
- Angel programa sobre todo en C#/.NET. Al explicar Java/Fabric, comparar con C# cuando ayude. Responder en español.

## Stack
- Igual que los otros mods (`../pueblovivo`, `../goddessduel-kit/goddessduel-kit`, `../backrooms`): Minecraft 26.3, Java 25, Fabric Loader 0.20.1, Fabric API 0.165.0+26.3, Loom 1.19-SNAPSHOT, Gradle 9.8.2. Sin mappings: nombres oficiales de Mojang. Si cambian las versiones en uno, cambiarlas en todos (comparten servidor).
- `gradlew` necesita `JAVA_HOME` apuntando a `~/.jdks/jdk-25.0.5+8`.
- modid `faunasalvaje`, paquete `com.bigdragon.faunasalvaje`; `src/main` (común/servidor), `src/client` (modelos y renderers), `src/gametest`.
- Versión del jar: `<mod_version>.<n.º de commits>`, como en los otros mods.
- Idiomas: `es_mx.json` es el principal; al compilar se copia a `es_es`, `es_ar`, `es_cl`, `es_ec`, `es_uy` y `es_ve`. También `en_us.json`.

## API de 26.3 aprendida aquí
- Tipos de entidad con `FabricEntityType.Builder.createMob(factory, categoría, b -> b.spawnPlacement(...).defaultAttributes(...))`: `SpawnPlacements.register` es privado.
- `EntityType` ya no tiene `is(TagKey)`: `entity.getType().builtInRegistryHolder().is(tag)` (`ModTags.is`).
- Huevos: `new Item.Properties().spawnEgg(tipo)` + `SpawnEggItem::new`, con textura propia (sin tintes).
- Hora: `level.getOverworldClockTime()`, `isBrightOutside()` / `isDarkOutside()`. Gamerules: `level.getGameRules().get(GameRules.MOB_GRIEFING)`.
- Modelos: `EntityModel<RenderState>`; el modelo solo ve el render state. `getAttackAnim` pasó a `getSwingAnimation`. Crías con `AgeableMobRenderer` y `BabyModelTransform` (cabeza ×0,75, cuerpo ×0,5; los offsets de cabeza se calculan para que el cuello quede sobre el cuerpo). Capas con `ModelLayerRegistry.registerModelLayer`.
- Etiqueta sobre la entidad: `shouldShowName` + `getNameTag(T)` del renderer.
- Loot tables: `modifier` (lista) y `condition` (objeto).

## Ecosistema (fase 1, implementado)
- `entity/base/WildAnimal` (extiende `Animal`, implementa `HerdMember`): dieta (`Diet`: tipo + tags de presa), hambre 0–100 (no mata; depredadores pierden 1 cada 10 s, el resto cada 20 s), horario (`Activity`: diurno, nocturno, crepuscular), dormir (dato sincronizado), madre (UUID), líder de manada (adulto con más `LifeTicks`), pánico de manada, reproducción natural y texto de depuración. Números fijos en `ecosystem/EcosystemConfig`.
- Goals en `entity/ai/`: `HuntPreyGoal` (pone objetivo; el `MeleeAttackGoal` caza; al matar come en `killedEntity`), `FleeFromPredatorGoal` (sigilo del jugador: 8 corriendo, 4 andando, 0 agachado), `HerdPanicGoal`, `HerdFollowGoal`, `FollowMotherGoal`, `ProtectOffspringGoal`, `GrazeGoal`, `RaidCropsGoal` y `SeekSweetsGoal` (sobre `SeekBlockGoal`), `SleepGoal`.
- Tags en `data/faunasalvaje/tags/entity_type/` (`prey_small`, `prey_medium`, `predator`, `herd_animal`, `scares_prey`); las criaturas de fases futuras van como entradas `required: false`.
- `ecosystem/PopulationTracker`: límite por especie en `populationRadius` antes de cada spawn natural y de cada reproducción natural.
- Reproducción natural: cada `naturalBreedingIntervalMinutes` (±25 %), un adulto saciado (> 70) con pareja saciada a 8 bloques y sitio en la población: ambos entran en celo y el `BreedGoal` vanilla hace la cría.
- Config `config/faunasalvaje.json` (`config/FaunaConfig`), se reescribe con los campos que falten.
- `/fauna debug <criaturas>` (alterna la etiqueta) y `/fauna population` (nivel de permisos de administrador).

## Criaturas
- **Venado** (`Deer`): manada, pasta, huye; variante 1 = macho con astas (asta 10 % por código en `dropCustomDeathLoot`). Diurno.
- **Oso pardo** (`BrownBear`): caza `prey_small` y `prey_medium` con hambre < 40, bayas y miel (`bearsBreakBeehives`), defiende a sus crías a 6 bloques, la madre responde si golpean a la cría. A veces aparece con 1–2 crías. Diurno.
- **Ratón de campo** (`FieldMouse`): nocturno; come un cultivo maduro cada 1–2 min (desde la casilla de al lado: la navegación no pisa la tierra de cultivo). Huye de todo.

## Arte
- Modelos en Java (`client/model/*Model`), texturas con `tools/generate_textures.py` (Pillow), que pinta cada caja según su `texOffs`: si cambias una caja en el modelo, cámbiala también en el script. Texturas `_sleeping` = ojos cerrados. Ejecutar:
  `uv run --no-project --python <python 3.14 de uv> --with pillow python tools/generate_textures.py`. En este PC `uv` no puede instalar Pythons nuevos (error "Missing expected target directory"): usar `~/AppData/Roaming/uv/python/cpython-3.14.8-windows-x86_64-none/python.exe`.
- Sonidos: `SoundEvent` propios que `sounds.json` apunta a eventos vanilla (`"type": "event"`). Para cambiarlos, poner .ogg y editar el JSON.

## Pruebas
- `./gradlew runClientGameTest`: `EcosystemClientGameTest` en una plataforma en el cielo: fila de modelos (adultos, crías, dormidos), un ratón se come el trigo de noche, un oso hambriento en un corral caza (ratón o venado) y come, una manada huye entera aunque solo uno vea al oso, y `/fauna debug`. Capturas `fauna-*` en `build/run/clientGameTest/screenshots`.
- Pendiente: probar en `runServer` con un segundo cliente (hay que aceptar el EULA en `run/eula.txt`).

## Fases
1. **Base + venado, oso, ratón** (hecha).
2. Jabalí, búho, caimán, mariposa, alpaca, farolillo, topo de cristal, serpiente de dunas, con ítems y recetas.
3. Grifo completo, integración con lobos/zorros/gatos vanilla, ítems opcionales, balance.
