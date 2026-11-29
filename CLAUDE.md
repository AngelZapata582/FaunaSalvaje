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
- Bloques sin `codec()` (ya no hace falta). Pociones: recetas de destilería en JSON (`recipe/brewing/`, tipo `minecraft:brewing`). Categorías de receta con forma: `building`, `redstone`, `equipment`, `misc` (no hay `tools`).
- Ítems de color: `Items.DYE.pick(DyeColor.X)`, `Blocks.WOOL.pick(...)`; el tinte de un ítem es el componente `DataComponents.DYE`.
- Lanzas: `Item.Properties.spear(material, 9 floats)` (valores de la de hierro en `ModItems`) y modelo de ítem con `select` por `display_context` + `item/spear_in_hand` (textura en mano de 32×32).
- Armadura: `ArmorMaterial` + `EquipmentAsset` propio (`assets/<mod>/equipment/<id>.json` → `textures/entity/equipment/humanoid/<id>.png`).
- Mover a otra entidad (empujar, arrastrar): `Motion.set`, que a los jugadores les manda el paquete (no hay `hurtMarked` público). `knockback` pide `DamageSource`.
- `PathNavigation.moveTo` con precisión 1 da por llegado un destino a 1 bloque: para pasos de un bloque, `getMoveControl().setWantedPosition(...)` **cada tick**.
- Un mob con `NoAI` no actualiza `onGround`: si importa (búho volando), mirar la colisión justo debajo.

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

## Fase 2 (implementado)
- `WildAnimal` extiende `TamableAnimal` (dueño y "sentado" para búho, topo y grifo). Reglas de spawn en `ecosystem/SpawnRules` (suelo por tag de bloque, hora, cuevas, límite de población).
- **Jabalí** (`Boar`): neutral; `ChargeGoal` (retrocede, escarba, carga en línea recta, empuja) contra quien le pegue a él o a su grupo; `RootGoal` escarba (8 %: seta o papa). Crepuscular pero solo duerme de noche cerrada. Bellotas: 2 % de las hojas de roble oscuro (`ModLoot`, Fabric loot API).
- **Búho** (`Owl`): vuela (`FlyingPathNavigation`), nocturno; de día `PerchGoal` lo posa en hojas/troncos y duerme; caza `prey_small`. Domar con carne (30 %); clic = sentarse/seguir, agachado + clic = al hombro (monta al jugador con `getVehicleAttachmentPoint` desplazado; se baja al agacharte). Avisa (sonido + nota) de monstruos a 16 bloques. `FLYING` sincronizado.
- **Caimán** (`Caiman`): anfibio (`AmphibiousPathNavigation` + `SmoothSwimmingMoveControl`, flota a ras del agua). `AmbushGoal`: presa o jugador a menos de 4 bloques **del agua** → salta y muerde; arrastra 2 s hacia el agua. De día y saciado, `ShoreGoal.bask` (orilla); si no, `ShoreGoal.ambushSpot`. Pone 1–2 huevos (`CaimanEggBlock`, tick programado de 5 min).
- **Mariposa** y **farolillo** (`AmbientBug`, `AmbientCreature`): vuelo tipo murciélago sin goals; se posan fuera de su horario. Mariposa: 5 variantes, poliniza (un paso de crecimiento como la abeja) en 3 bloques de la flor. Farolillo: bloque `light` 10 que lo sigue (se quita al moverse/morir/descargarse; 26.3 no tiene luz dinámica), parpadeo por la hora del mundo, botella → frasco.
- **Alpaca** (`Alpaca`) extiende `Llama`: hereda cofre (15 casillas), caravana y escupitajo. Domar con trigo (30 %)/heno (60 %); trasquilar (lana de su color o del tinte; vuelve a crecer en 5 min); escupe a monstruos (no creepers) si está domada. Su manada es la caravana vanilla (no es `WildAnimal`).
- **Topo de cristal** (`CrystalMole`): en cuevas; `DigTunnelGoal` (túneles cortos, respeta `molesDigBlocks` y `mobGriefing`); 4 bloques comidos = 1 etapa de cristal (0–3); cepillo en etapa 3 → 2–4 fragmentos. Domar con amatista (33 %); domesticado, `SniffOreGoal` cava hacia menas (tag `mole_sniffs`) a 8 bloques sin romperlas.
- **Serpiente de dunas** (`DuneSerpent`): se entierra en arena tras 5 s sin objetivo (partículas de arena, no se dibuja); siente a quien corre o salta (agachado no), y presas si tiene hambre. Hostil de noche (config). Veneno II 4 s. 8 segmentos que siguen el rastro de la cabeza (`SerpentSegments` en el cliente: mundo → modelo con la rotación del renderer).
- Ítems: bellota, colmillo, lanza de colmillo, pluma de búho (→ pluma), escama y botas de caimán (+0,5 de eficiencia en el agua), red para insectos, mariposa atrapada (componente `faunasalvaje:butterfly_variant` + `custom_model_data` para teñir el icono), frasco de farolillo (bloque luz 12; agachado + clic al aire lo libera), fragmento de cristal, lámpara de cristal (luz 15), brújula de menas (16 bloques), piel de serpiente (→ cuero), colmillo venenoso (poción rara + colmillo → veneno II).
- Cliente: `WildAnimalRenderState` común con campos por criatura; `GlowLayer` (tipo de render `eyes`) para el abdomen del farolillo y los cristales del topo; la lana de la alpaca es un segundo modelo (`AlpacaModel.createFleeceLayer`) con textura natural o gris teñida.

## Fase 3 (implementado)
- **Grifo de risco** (`Griffin`, `WildAnimal`): cumbres (picos y laderas nevadas), peso 1 y límite 1 en 48 bloques. Salvaje: al tocar suelo por primera vez se hace un nido (anillo de heno con hojas de abeto en las esquinas y `griffin_egg` en el centro; respeta `mobGriefing`) y guarda `Nest`. Sin nido no vuela en círculos. De día `GriffinCircleGoal` (círculos a 14 bloques sobre el nido), caza `prey_medium` en picada, `GuardNestGoal` ataca al jugador a menos de 10 bloques del nido; romper el huevo (`ModEvents`, `PlayerBlockBreakEvents.AFTER`) enfada al grifo de ese nido. Duerme de noche.
- **Huevo** (`GriffinEggBlock`): `warmth` 0–30, un paso cada 20 s (tick programado) si hay fuego, lava o fogata encendida a 2 bloques: 10 min. Eclosiona una cría domesticada por el jugador no espectador más cercano (16 bloques).
- **Cría**: crece en 2 días de juego (`GROW_TICKS`), pero con hambre < 40 el crecimiento se detiene; carne cruda la alimenta.
- **Montura**: silla de grifo en un adulto domesticado; clic vacío monta (agachado + clic: sentarse). `travel` en el cliente del jinete: WASD, espacio sube (si hay energía), agacharse baja; sin energía planea hacia abajo. Energía `griffinFlightStamina` (ticks): −1 por tick en el aire con jinete, +2 en el suelo; sincronizada. `mixin/PlayerMixin`: agacharse no desmonta mientras el grifo vuela. Barra dorada en el HUD (`GriffinStaminaHud`, Fabric `HudElementRegistry`) sobre la de experiencia. Con jinete el cuello baja para no tapar la vista.
- **Fauna vanilla** (`ecosystem/VanillaHunters`, `ServerEntityEvents.ENTITY_LOAD` + `mixin/MobAccessor` para `targetSelector`): lobos salvajes y zorros cazan `prey_small` del mod; los gatos (también domesticados, salvo sentados) cazan ratones.
- **Ítems**: silla de grifo, huevo de grifo (bloque), élitros de grifo (componente `glider`, capa `wings` propia, se reparan con plumas de grifo), flecha silenciosa (pluma de búho; sin sonido y con la etiqueta de entidad `faunasalvaje_silent`: `ServerLivingEntityEvents.AFTER_DAMAGE` borra quién hirió al mob), armadura de piel de oso (entre cuero y hierro, deja pisar nieve polvo), alfombra de piel de oso y trofeo de asta (solo en pared).
- **Balance** (revisado; sin cambios de números): pesos de spawn 1–10 (vanilla 5–12); daño oso 7, grifo 8, caimán 6 + arrastre, jabalí 4 + embestida, serpiente 4 + veneno II 4 s, búho 2. El freno real de la población es `populationCaps`.
- Goals de objetivo: nunca filtrar con `tickCount % N` (el selector evalúa cada 2 ticks y puede no coincidir nunca); usar `getRandom().nextInt(reducedTickDelay(N))`.

## Arte
- Modelos en Java (`client/model/*Model`), texturas con `tools/generate_textures.py` (Pillow), que pinta cada caja según su `texOffs`: si cambias una caja en el modelo, cámbiala también en el script. Texturas `_sleeping` = ojos cerrados. Ejecutar:
  `uv run --no-project --python <python 3.14 de uv> --with pillow python tools/generate_textures.py`. En este PC `uv` no puede instalar Pythons nuevos (error "Missing expected target directory"): usar `~/AppData/Roaming/uv/python/cpython-3.14.8-windows-x86_64-none/python.exe`.
- Sonidos: `SoundEvent` propios que `sounds.json` apunta a eventos vanilla (`"type": "event"`). Para cambiarlos, poner .ogg y editar el JSON.

## Pruebas
- `./gradlew runClientGameTest`: `EcosystemClientGameTest` en una plataforma en el cielo: fila de modelos (adultos, crías, dormidos), un ratón se come el trigo de noche, un oso hambriento en un corral caza (ratón o venado) y come, una manada huye entera aunque solo uno vea al oso, y `/fauna debug`. Capturas `fauna-*` en `build/run/clientGameTest/screenshots`.
- `Phase2ClientGameTest`: fila con las 8 criaturas de la fase 2 y sus variantes, y una prueba por mecánica (embestida, aviso del búho, emboscada y huevos del caimán, polinización, luz del farolillo, topo, serpiente, alpaca, red). Capturas `fase2-*`. Tarda ~5 min.
- `Phase3ClientGameTest`: grifos (salvaje, en vuelo, cría, con silla), alfombra, trofeo, huevo, armadura y élitros; nido y territorio; huevo robado; incubación con y sin fuego; cría que solo crece comiendo; vuelo montado con teclas reales (`context.getInput().holdKey`); lobo y gato cazando ratones; flecha silenciosa. Capturas `fase3-*`. Las tres fases juntas: ~4 min.
- Pendiente: probar en `runServer` con un segundo cliente (hay que aceptar el EULA en `run/eula.txt`); sin test automático: búho en el hombro, zorros cazando (duermen de día).

## Fases
1. **Base + venado, oso, ratón** (hecha).
2. **Jabalí, búho, caimán, mariposa, alpaca, farolillo, topo de cristal, serpiente de dunas**, con ítems y recetas (hecha).
3. **Grifo completo, integración con lobos/zorros/gatos vanilla, ítems opcionales, balance** (hecha).
- Ideas para después (spec, sección 9): estaciones y migraciones, océano/Nether/End, huellas, integración con Pueblo Vivo.
