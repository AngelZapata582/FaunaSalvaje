# Fauna Salvaje — Especificación para Claude Code

> Mod de Fabric para **Minecraft Java 26.3** que expande la fauna con animales reales, criaturas fantásticas, un ecosistema vivo (depredador/presa, manadas, crías) y animales domesticables.
> Guarda este archivo en `docs/ESPECIFICACION.md` del repo nuevo y pídele a Claude Code que lo implemente por fases.

---

## 0. Datos del proyecto

| Campo | Valor |
|---|---|
| Nombre | Fauna Salvaje (cámbialo si quieres) |
| modid | `faunasalvaje` |
| Paquete base | `com.bigdragon.faunasalvaje` |
| Loader | Fabric (Fabric API + Fabric Loom) |
| Versión de Minecraft | 26.3 |
| Java | La que pida Minecraft 26.3 |
| Idiomas | `es_mx` (principal) y `en_us` |

### Instrucciones generales para Claude Code

1. **Usa como referencia la configuración de Gradle/Loom de mis otros mods** (GoddessDuel, PuebloVivo) para las versiones exactas de Loom, Fabric API y mappings. No inventes números de versión.
2. **Verifica cada API contra las fuentes reales de 26.3** (registro de entidades, atributos, `BiomeModifications`, `SpawnRestriction`/reglas de spawn, model layers, renderers). Si un nombre de clase o método cambió respecto a versiones anteriores, adapta el código y deja un comentario breve.
3. Todo lo que pueda ser data-driven va en `data/` (tags, loot tables, recetas, modificaciones de bioma si la versión lo permite).
4. Cada fase debe compilar y arrancar en `runClient` antes de pasar a la siguiente.
5. Sonidos: en la v1 usa sonidos vanilla como placeholder, registrados como `SoundEvent` propios para poder reemplazarlos después sin tocar código.

---

## 1. Estructura de paquetes

```
com.bigdragon.faunasalvaje
├── FaunaSalvaje.java              // ModInitializer
├── FaunaSalvajeClient.java        // ClientModInitializer (renderers, model layers)
├── registry/
│   ├── ModEntities.java
│   ├── ModItems.java
│   ├── ModSounds.java
│   ├── ModSpawns.java             // biomas, pesos, tamaño de grupo
│   └── ModTags.java
├── entity/
│   ├── base/
│   │   ├── WildAnimal.java        // clase base con dieta, hambre, actividad día/noche
│   │   ├── HerdMember.java        // interfaz para manadas
│   │   └── Diet.java              // enum/record de dieta
│   ├── ai/                        // goals reutilizables (ver sección 3)
│   └── <una clase por criatura>
├── ecosystem/
│   ├── PopulationTracker.java     // control de densidad
│   └── EcosystemConfig.java
├── client/
│   ├── model/                     // un EntityModel por criatura
│   └── renderer/
└── config/
    └── FaunaConfig.java           // JSON en config/faunasalvaje.json
```

---

## 2. Las 12 criaturas de la v1

Medidas en bloques (ancho × alto de hitbox). "Neutral" = solo ataca si lo provocas.

### Animales reales

#### 2.1 Venado (`deer`)
- **Biomas:** bosque, bosque de abedul, taiga, prado (meadow)
- **Grupo:** 3–5, en manada con líder
- **Hitbox:** 0.9 × 1.5 (cría: 0.5 × 0.8)
- **Vida:** 14 · **Velocidad:** 0.25 (huida 0.38)
- **Comportamiento:** presa. Come pasto (convierte bloque de pasto en tierra como la oveja). Huye de depredadores y de jugadores que corren o no van agachados a menos de 8 bloques. Si un miembro huye, toda la manada huye. Los machos tienen astas (variante visual, 50%).
- **Reproducción:** trigo o bayas dulces.
- **Drops:** 1–3 carne de venado cruda, 0–2 cuero. Macho: 10% asta.
- **Modelo:** cuerpo alargado, cuello inclinado hacia adelante, patas largas y delgadas, cola corta. Astas = dos ramas de 3 cubos. Colores: marrón claro `#A8734A`, vientre `#E8D3B5`, manchas blancas en la cría.

#### 2.2 Jabalí (`boar`)
- **Biomas:** bosque, bosque oscuro, sabana
- **Grupo:** 2–4
- **Hitbox:** 0.9 × 0.9 · **Vida:** 20 · **Daño:** 4
- **Comportamiento:** neutral. Si lo golpeas, **embiste**: retrocede 2 bloques, carga en línea recta a velocidad alta y aplica empuje fuerte. Escarba la tierra buscando comida (animación + a veces suelta una seta o una papa). Es presa del oso y del grifo, pero se defiende.
- **Reproducción:** zanahoria, papa, bellotas (ítem nuevo, cae de hojas de roble oscuro con 2%).
- **Drops:** 1–3 carne de cerdo cruda, 0–1 colmillo.
- **Modelo:** cuerpo robusto, cabeza grande y baja, dos colmillos curvos, cresta de pelo en el lomo. Color `#4A3728` con pelo `#2E2118`.

#### 2.3 Oso pardo (`brown_bear`)
- **Biomas:** taiga, taiga de abetos viejos, bosque
- **Grupo:** 1 (o madre + 1–2 crías)
- **Hitbox:** 1.4 × 1.4 (de pie para atacar: animación, no cambia hitbox) · **Vida:** 40 · **Daño:** 7
- **Comportamiento:** depredador neutral. Ataca si te acercas a menos de 6 bloques de sus crías. Cuando tiene hambre caza venados, jabalíes y ratones. Le gustan las bayas dulces y la miel: se acerca a colmenas y arbustos de bayas, y puede romper una colmena para comer (configurable). Duerme de noche dentro de una zona (no deambula).
- **Reproducción:** salmón o botella de miel.
- **Drops:** 1–3 carne de oso, 1–2 piel de oso.
- **Modelo:** masivo, hombros altos (joroba), cabeza redonda con orejas pequeñas, patas gruesas. Color `#5C3A21`.

#### 2.4 Ratón de campo (`field_mouse`)
- **Biomas:** llanuras, girasoles, prado, también cerca de aldeas
- **Grupo:** 2–6
- **Hitbox:** 0.3 × 0.25 · **Vida:** 3
- **Comportamiento:** presa pequeña y **plaga**: busca cultivos maduros en un radio de 12 bloques y se come uno de vez en cuando (lo regresa a etapa 0). Huye de todo. Los gatos vanilla, zorros, búhos y serpientes lo cazan. Así los gatos/búhos se vuelven útiles para proteger granjas.
- **Reproducción:** semillas (se reproduce rápido, pero el control de población lo limita).
- **Drops:** nada o 1 hilo (20%).
- **Modelo:** bola alargada, orejas redondas grandes, cola larga y fina de 1 píxel de grosor. Color `#8B7765`.

#### 2.5 Búho (`owl`)
- **Biomas:** bosque oscuro, taiga, bosque de abedul
- **Grupo:** 1–2
- **Hitbox:** 0.5 × 0.7 · **Vida:** 8
- **Comportamiento:** nocturno. De día duerme posado en hojas o troncos. De noche vuela y caza ratones. Gira la cabeza hacia el jugador.
- **Domesticable:** con **carne cruda de cualquier tipo** (30% por intento). El búho domesticado se posa en tu hombro o en un bloque y **ulula cuando hay un monstruo hostil a menos de 16 bloques** (aviso de sonido + partícula sobre su cabeza).
- **Drops:** 0–2 plumas.
- **Modelo:** cuerpo de huevo, cabeza ancha con dos "cuernos" de plumas, ojos grandes ámbar `#E5A019`, plumaje `#7A5C3E` con pecho moteado `#C9B08A`. Alas plegadas a los lados que se abren al volar.

#### 2.6 Caimán (`caiman`)
- **Biomas:** pantano, manglar, orillas de río en jungla
- **Grupo:** 1–2
- **Hitbox:** 1.2 × 0.5 · **Vida:** 30 · **Daño:** 6
- **Comportamiento:** depredador de **emboscada**. Se queda quieto en agua poco profunda con solo ojos y hocico afuera. Si algo (presa o jugador) se acerca a menos de 4 bloques del agua, salta y muerde; si atrapa algo lo **arrastra al agua** durante 2 segundos. En tierra es lento. Toma el sol en la orilla de día.
- **Reproducción:** pescado crudo. Pone 1–2 huevos en tierra que eclosionan en 5 minutos de juego.
- **Drops:** 0–1 escama de caimán, 0–2 cuero.
- **Modelo:** largo y plano, hocico largo con dientes visibles, cola gruesa del largo del cuerpo, patas cortas a los lados. Verde oliva `#4F5B2E`, vientre `#B8B07A`.

#### 2.7 Mariposa (`butterfly`)
- **Biomas:** todos los que tienen flores (llanuras de flores, bosque de flores, prado, jungla)
- **Grupo:** 3–6 · **Ambiental**
- **Hitbox:** 0.3 × 0.3 · **Vida:** 2
- **Comportamiento:** vuela entre flores. **Poliniza:** cada cierto tiempo da un tick de crecimiento a un cultivo o planta en un radio de 3 bloques de una flor (más suave que la abeja). Solo de día; de noche se posa. Se atrapa con una **red para insectos** (ítem nuevo) y se guarda como ítem; colocarla la libera.
- **Variantes:** 5 colores (naranja monarca, azul, amarillo, blanco, morado).
- **Modelo:** cuerpo de 1×1×4 px, dos pares de alas planas que aletean.

#### 2.8 Alpaca (`alpaca`) — granja
- **Biomas:** prado, laderas nevadas, sabana elevada
- **Grupo:** 3–5
- **Hitbox:** 0.8 × 1.6 · **Vida:** 18
- **Domesticable:** con trigo o heno (como la llama). Una vez domesticada:
  - **Se trasquila** con tijeras (lana del color de la alpaca; se puede teñir).
  - **Lleva carga:** con un cofre equipado tiene 15 espacios.
  - **Escupe** a monstruos hostiles cercanos y a quien la golpee.
  - Sigue al jugador si tiene trigo en la mano.
- **Variantes:** blanca, café, negra, gris, crema.
- **Modelo:** cuello largo recto, cabeza pequeña con orejas largas, lana esponjosa (cubos ligeramente más grandes sobre el cuerpo que desaparecen al trasquilar).

### Criaturas fantásticas

#### 2.9 Farolillo (`lanternbug`)
- **Biomas:** pantano, manglar, bosque oscuro — **solo de noche**
- **Grupo:** 4–8
- **Hitbox:** 0.4 × 0.4 · **Vida:** 4
- **Comportamiento:** luciérnaga gigante del tamaño de una gallina. **Emite luz real** (nivel 10) usando un bloque de luz invisible temporal que sigue a la entidad (o el mecanismo de luz dinámica disponible en 26.3; si no hay uno limpio, usar bloque `light` y limpiarlo al moverse/morir). Parpadea en grupo de forma sincronizada. Es presa del búho.
- **Interacción:** con una botella de vidrio en la mano obtienes **Frasco de farolillo** (y el farolillo desaparece). El frasco se puede colocar como bloque de luz decorativo (nivel 12) o soltar para liberar al bicho.
- **Modelo:** cuerpo segmentado, abdomen grande que brilla (textura emisiva / render fullbright), alitas transparentes. Cuerpo `#2B2A3D`, abdomen `#C8FF6B`.

#### 2.10 Topo de cristal (`crystal_mole`)
- **Biomas:** cuevas (`dripstone_caves`, `lush_caves` y debajo de Y=40 en cualquier bioma de superficie)
- **Grupo:** 1–2
- **Hitbox:** 0.7 × 0.5 · **Vida:** 16
- **Comportamiento:** pasivo, ciego. **Excava túneles cortos** en piedra/deepslate (radio pequeño, configurable y con opción de desactivar el rompimiento de bloques). Si come piedra durante un rato, le crecen cristales en la espalda (3 etapas visuales). En la etapa 3 lo puedes **cepillar** (cepillo vanilla) para obtener fragmentos de cristal; vuelve a la etapa 0.
- **Domesticable:** con amatista. Domesticado, se queda contigo y **"olfatea" menas**: cuando hay una mena de hierro o mejor a menos de 8 bloques, cava en esa dirección y hace un sonido.
- **Drops:** 1–2 fragmentos de cristal si tenía cristales.
- **Modelo:** cuerpo de frijol, garras delanteras grandes en forma de pala, hocico rosado `#D98C9A`, pelo gris oscuro `#3B3B45`, cristales lilas `#B48CF2` (render translúcido).

#### 2.11 Grifo de risco (`cliff_griffin`) — montura
- **Biomas:** picos dentados, picos pedregosos, picos helados, laderas nevadas — aparece **raro** (peso bajo)
- **Grupo:** 1
- **Hitbox:** 1.6 × 1.6 · **Vida:** 50 · **Daño:** 8
- **Comportamiento salvaje:** depredador territorial. Anida en salientes de montaña (genera un nido simple de bloques de heno/ramas a su alrededor la primera vez). Caza cabras, venados y jabalíes; vuela en círculos alto y se lanza en picada. Neutral con el jugador salvo que te acerques a menos de 10 bloques de su nido.
- **Domesticación (proceso especial):**
  1. Encuentra un **huevo de grifo** en un nido (1 por nido, el grifo te ataca si lo tomas).
  2. Incúbalo junto a un bloque de fuego/fogata durante 10 minutos de juego.
  3. Nace una cría domesticada que crece en 2 días de juego si la alimentas con carne cruda.
- **Montura:** con **silla de grifo** (crafteo nuevo). Vuela: espacio = subir, agacharse = bajar. Tiene **energía de vuelo** que se gasta y se recupera en el suelo (barra en el HUD como la del caballo saltando).
- **Drops (salvaje):** 1–3 plumas de grifo.
- **Modelo:** mitad águila (cabeza con pico ganchudo, patas delanteras de garra, alas grandes con 3 segmentos que se pliegan) y mitad león (cuerpo y patas traseras, cola con mechón). Plumas `#E8E2D0` en la cabeza, cuerpo `#B8893F`, alas `#6B4E2E`.

#### 2.12 Serpiente de dunas (`dune_serpent`)
- **Biomas:** desierto, badlands
- **Grupo:** 1
- **Hitbox:** 0.6 × 0.4 (largo visual de 3 bloques) · **Vida:** 20 · **Daño:** 4 + veneno II 4 s
- **Comportamiento:** hostil solo de noche, neutral de día. Se **entierra en la arena** (solo se ven partículas de arena moviéndose). Detecta vibraciones: si el jugador corre o salta cerca, sale y ataca; si vas agachado no te detecta. Caza ratones y conejos.
- **Drops:** 0–1 piel de serpiente, 0–1 colmillo venenoso.
- **Modelo:** **cuerpo segmentado** de 8 segmentos que siguen la trayectoria de la cabeza (cada segmento sigue la posición anterior del de adelante, guardando un buffer de posiciones; NO usar entidades multiparte, se resuelve en el modelo/renderer). Color arena `#D4B483` con bandas `#8A6A3D`.

---

## 3. Sistema de ecosistema vivo

### 3.1 Clase base `WildAnimal`
Todas las criaturas no ambientales heredan de aquí. Añade:

- **Dieta** (`Diet`): `HERBIVORE`, `CARNIVORE`, `OMNIVORE`, `INSECTIVORE` + set de presas por tag.
- **Hambre:** valor 0–100 que baja con el tiempo (más rápido en depredadores). Con hambre < 40 el depredador busca presa o comida. Comer la sube. **No muere de hambre**, solo cambia su comportamiento.
- **Actividad:** `DIURNAL`, `NOCTURNAL`, `CREPUSCULAR` (activo al amanecer/atardecer). Fuera de su horario se queda quieto/duerme (animación de dormir: cabeza baja, ojos cerrados con una textura alternativa o un cubo de párpado).
- **Datos sincronizados:** variante, si duerme, etapa (topo), si está enterrado (serpiente), etc.

### 3.2 Tags de entidad (`data/faunasalvaje/tags/entity_type/`)
- `prey_small`: ratón, conejo, mariposa, farolillo, pollo
- `prey_medium`: venado, jabalí, cabra, oveja, cerdo
- `predator`: oso, caimán, grifo, serpiente, búho (solo de `prey_small`), lobo y zorro vanilla
- `herd_animal`: venado, alpaca, jabalí
- `scares_prey`: `predator` + jugador (con reglas de sigilo)

Así se pueden agregar animales de otros mods o vanilla editando JSON.

### 3.3 Goals de IA reutilizables (`entity/ai/`)
| Goal | Qué hace |
|---|---|
| `HuntPreyGoal` | Si hay hambre, elige la presa más cercana de sus tags en un radio, la persigue y la ataca. Tiene cooldown tras comer. |
| `FleeFromPredatorGoal` | Huye de cualquier entidad de `scares_prey`. Para el jugador: radio 8 si corre, 4 si camina, 0 si va agachado. |
| `HerdFollowGoal` | El miembro sigue al **líder** (el adulto más viejo del grupo). Si el líder muere, se elige otro. |
| `HerdPanicGoal` | Si un miembro entra en pánico, avisa a los demás en 12 bloques. |
| `FollowMotherGoal` | Las crías siguen a la madre (no al líder). |
| `ProtectOffspringGoal` | Oso, jabalí y caimán atacan a quien se acerque a sus crías. |
| `GrazeGoal` | Herbívoros comen pasto/bayas y suben su hambre. |
| `RaidCropsGoal` | Ratón: come cultivos maduros (respeta la gamerule `mobGriefing`). |
| `SleepGoal` | Según su horario de actividad. |
| `AmbushGoal` | Caimán y serpiente: inmóviles/ocultos hasta que la presa entra al rango. |
| `PollinateGoal` | Mariposa. |

### 3.4 Reproducción natural en estado salvaje
- Cada X minutos (configurable, default 20), dos adultos de la misma especie, saciados (hambre > 70) y cerca, pueden tener una cría **sin intervención del jugador**.
- Solo si la población local no supera el límite (ver 3.5).

### 3.5 Control de población (`PopulationTracker`)
- Antes de una reproducción natural o un spawn natural, cuenta las entidades de esa especie en un radio de 48 bloques.
- Límite por especie en el config (ej. ratón 12, venado 10, oso 2, grifo 1).
- Esto evita que los ratones llenen el mundo y que los depredadores acaben con todo: si no hay presas, los depredadores simplemente se quedan con hambre y deambulan más lejos.

### 3.6 Interacción con vanilla
- Lobos y zorros vanilla también cazan `prey_small` del mod (añadir goals por mixin o por el evento/API que exista en 26.3 para modificar goals; si es complicado, dejarlo para la fase 3).
- Gatos vanilla cazan ratones.

---

## 4. Ítems nuevos

| Ítem | id | Uso |
|---|---|---|
| Carne de venado cruda / cocida | `raw_venison` / `cooked_venison` | Comida (cocida: 8 de hambre, saturación alta) |
| Carne de oso cruda / cocida | `raw_bear_meat` / `cooked_bear_meat` | Comida (cocida: 9) |
| Piel de oso | `bear_pelt` | Crafteo de **alfombra de piel de oso** (decorativa) y armadura de piel mejorada (opcional fase 3) |
| Asta | `antler` | Decoración (trofeo colocable en pared) |
| Colmillo de jabalí | `boar_tusk` | Crafteo de **lanza de colmillo** (arma con alcance extra) |
| Bellota | `acorn` | Alimento para jabalíes |
| Pluma de búho | `owl_feather` | Flechas silenciosas (no alertan a mobs; opcional) |
| Escama de caimán | `caiman_scale` | Botas de caimán: más velocidad nadando |
| Red para insectos | `bug_net` | Atrapar mariposas y farolillos |
| Mariposa en frasco / atrapada | `caught_butterfly` | Ítem que guarda la variante |
| Frasco de farolillo | `lanternbug_jar` | Bloque de luz colocable |
| Fragmento de cristal | `crystal_shard` | Crafteo de **lámpara de cristal** y **brújula de menas** |
| Huevo de grifo | `griffin_egg` | Bloque colocable que incuba |
| Pluma de grifo | `griffin_feather` | Crafteo de silla de grifo y **elytra de grifo** (opcional fase 3) |
| Silla de grifo | `griffin_saddle` | Montar al grifo |
| Piel de serpiente | `serpent_skin` | Cuero |
| Colmillo venenoso | `venom_fang` | Pociones de veneno / flecha venenosa |
| Huevos de spawn | uno por criatura | Pestaña creativa propia |

Recetas en `data/faunasalvaje/recipe/`. Todo el mod va en una **pestaña creativa** "Fauna Salvaje" con icono de la pluma de grifo.

---

## 5. Modelos y texturas (generados por Claude Code)

No voy a hacer modelos en Blockbench para esta versión; **Claude Code los genera**:

1. **Modelos:** cada criatura tiene su `EntityModel` en Java con `LayerDefinition` / `MeshDefinition` (o el equivalente de 26.3), construido con cubos según la descripción de la sección 2. Mantener el estilo vanilla: cubos simples, sin exceso de piezas, proporciones legibles.
2. **Texturas:** crea un script `tools/generate_textures.py` (Python + Pillow) que dibuje cada textura PNG en `src/main/resources/assets/faunasalvaje/textures/entity/` según el **UV layout** de su modelo, usando la paleta de cada criatura. Pixel art de 64×64 (o 128×64 para el grifo y el oso), con sombreado simple de 2–3 tonos por color y detalles (ojos, manchas, bandas). Debe poder volver a correrse para regenerar todo.
3. **Variantes:** una textura por variante (venado macho/hembra, colores de alpaca y mariposa, etapas del topo).
4. **Emisivos:** abdomen del farolillo y cristales del topo con capa emisiva/fullbright.
5. **Animaciones** (en `setupAnim`, con seno de `limbSwing`/`ageInTicks`):
   - Caminar en 4 patas (diagonal opuesta), cola que se mueve.
   - Cabeza que mira al objetivo.
   - Alas: aleteo (búho, grifo, mariposa, farolillo).
   - Dormir, comer pasto (cabeza abajo), embestida (jabalí), ponerse de pie (oso), boca abierta al atacar (caimán), ondulación del cuerpo (serpiente).
6. Las crías usan el mismo modelo escalado con cabeza proporcionalmente más grande.
7. Si después hago modelos en Blockbench, deben poder reemplazar a los generados sin tocar la lógica (separar modelo/renderer de la entidad).

---

## 6. Configuración (`config/faunasalvaje.json`)

```json
{
  "spawnWeightMultiplier": 1.0,
  "enableNaturalBreeding": true,
  "naturalBreedingIntervalMinutes": 20,
  "populationRadius": 48,
  "populationCaps": {
    "deer": 10, "boar": 6, "brown_bear": 2, "field_mouse": 12,
    "owl": 3, "caiman": 3, "butterfly": 10, "alpaca": 8,
    "lanternbug": 12, "crystal_mole": 3, "cliff_griffin": 1, "dune_serpent": 2
  },
  "bearsBreakBeehives": true,
  "molesDigBlocks": true,
  "miceEatCrops": true,
  "duneSerpentHostileAtNight": true,
  "griffinFlightStamina": 200
}
```
Todo lo que rompe bloques también respeta `mobGriefing`.

---

## 7. Fases de implementación

### Fase 1 — Base y prueba del ecosistema
- Proyecto Fabric 26.3, registros, pestaña creativa, config, idiomas.
- `WildAnimal`, tags, goals de cazar/huir/manada/dormir, `PopulationTracker`.
- Criaturas: **venado, oso pardo, ratón de campo** (con modelos, texturas, spawns, drops).
- **Criterio:** en un mundo nuevo, los osos cazan venados y ratones cuando tienen hambre, los venados huyen en manada y los ratones se comen cultivos.

### Fase 2 — Resto de criaturas
- Jabalí, búho, caimán, mariposa, alpaca, farolillo, topo de cristal, serpiente de dunas.
- Ítems y recetas correspondientes.

### Fase 3 — Grifo y pulido
- Grifo de risco completo (nido, huevo, incubación, crecimiento, montura con energía de vuelo).
- Integración con lobos/zorros/gatos vanilla.
- Ítems opcionales (elytra de grifo, flechas silenciosas, armadura de piel).
- Balance de spawns y daño.

---

## 8. Pruebas

- Comando de depuración `/fauna debug <entidad>` que muestre sobre la criatura: hambre, objetivo actual, líder de manada y si está durmiendo.
- Comando `/fauna population` que liste cuántas hay de cada especie en el radio configurado.
- Lista de verificación manual por criatura: aparece en su bioma, animaciones correctas, drops, reproducción, domesticación (si aplica), interacción con su presa/depredador.
- Probar en servidor dedicado (`runServer`) con un segundo cliente, ya que lo voy a jugar con mis amigos: nada de lógica en el cliente que deba estar en el servidor.

---

## 9. Fuera de alcance (ideas para después)
- Migraciones estacionales y estaciones del año.
- Más biomas: océano (peces y tiburón), Nether y End.
- Huellas en la nieve/lodo para rastrear animales.
- Integración con Pueblo Vivo (aldeanos cazadores y pastores de alpacas).
