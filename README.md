# SquackSHolograms 2.0 (Paper 1.20.1 en adelante)

by **SquackS** — Hologramas gigantes (TextDisplay) con **items del juego**, **cabezas de jugador**,
particulas y movimiento, visibles desde muy lejos.

## Obtener el .jar
Sube el proyecto a GitHub. En la pagina principal del repositorio, a la derecha, aparece
"Releases": abre la ultima y descarga `SquackSHolograms.jar` (seccion Assets).
O compila tu mismo con `build.bat` / `mvn clean package` (Java 17+ y Maven).

## Uso rapido
    /sqh create bienvenida &6&lSquackS
    /sqh scale bienvenida 40
    /sqh item add bienvenida diamond_sword 4 0 -3 0
    /sqh item add bienvenida head:Notch 3 -6 -3 0
    /sqh effect preset bienvenida fuego
    /sqh move add bienvenida flotar
    /sqh move add bienvenida girar 0.5

Comando: `/sqh` (alias `/holo`, `/sholo`, `/squackholograms`). Permiso: `squackholograms.admin`.

## Items y cabezas (NUEVO)
Cada holograma puede llevar cuantos items y cabezas quieras, junto al texto o sin texto.
Todos reciben **los mismos movimientos y efectos** que el holograma: se mueven, giran, laten,
siguen la ruta y quedan dentro de las particulas como un solo conjunto.

    /sqh item add <nombre> <item> [escala] [x y z]
    /sqh item set <nombre> <n> <clave> <valor>
    /sqh item list|clear <nombre>
    /sqh item remove <nombre> <n>
    /sqh createitem <nombre> <item>        (holograma solo con item, sin texto)

`<item>` puede ser:
- cualquier item del juego: `diamond_sword`, `golden_apple`, `netherite_helmet`...
- `head:Notch` — cabeza de un jugador (online u offline; se consulta a Mojang sin bloquear el servidor
  y la textura queda guardada)
- `head:<uuid>` — cabeza por UUID
- `head:<url o textura base64>` o `head:<hash de 64 caracteres>` — cabezas decorativas (minecraft-heads)
- `hand` — copia EXACTA del item que llevas en la mano (nombre, encantamientos, model data, cabezas custom...)

Claves de `item set`:
| clave | valor | que hace |
|---|---|---|
| `item` | igual que arriba | cambia el item conservando el resto |
| `scale` | numero | tamano (1 = 1 bloque) |
| `pos` / `x` `y` `z` | bloques | posicion relativa al holograma |
| `mode` | fixed, head, gui, ground, none, thirdperson_righthand... | como se dibuja el item (si una cabeza o item se ve pequeno/raro, prueba otro modo) |
| `billboard` | inherit, center, fixed, vertical, horizontal | mirar al jugador (inherit = igual que el holograma) |
| `spin` | grados/segundo | giro propio del item (funciona aunque el holograma no tenga movimientos) |
| `model` | numero | custom model data (resource packs) |
| `glint` | true/false | brillo de encantamiento |
| `outline` | #RRGGBB / none | contorno brillante de color |

Las posiciones son en bloques, relativas al punto del holograma; el texto va escalado con `/sqh scale`
(por defecto x10), asi que con textos grandes coloca los items con `pos` hasta que encajen.

## Efectos
    /sqh effect add <nombre> <particula> [forma=helice count=60 r=3 ry=8 speed=0 y=0 spin=1 extra=#ff0000]
    /sqh effect preset <nombre> <preset>      (/sqh presets)
    /sqh particles   -> todas las particulas
    /sqh shapes      -> caja, circulo, aro, esfera, helice, tornado, rayo, corazon, estrella, lluvia, fuente
Ejemplos:
    /sqh effect add bienvenida end_rod forma=estrella count=80 r=5 ry=6
    /sqh effect add bienvenida dust forma=aro r=5 ry=5 extra=#FFD700
    /sqh effect add bienvenida snowflake forma=lluvia count=80 r=20 ry=15 speed=0.08

## Movimientos (se pueden combinar varios)
    /sqh move types
    /sqh move add <nombre> <tipo> [velocidad] [amplitud]
    /sqh move remove <nombre> <n> | clear | list
Ruta propia: ponte en un punto, `/sqh path add <nombre>` (repite por cada punto),
y luego `/sqh move add <nombre> ruta 1` (velocidad = x2 bloques/segundo).

## Para verlos desde MUY lejos
1. `/sqh viewrange <nombre> <x>`  -> x64 bloques (por defecto 16 = 1024). Tambien se aplica a sus items.
2. `spigot.yml` -> `entity-tracking-range: display:` (subelo, ej. 512).
3. `server.properties` -> `view-distance`.
4. Cliente: "Distancia de entidades" al maximo y particulas en "Todas".

## Compatibilidad
- Servidor: **Paper** 1.20.1 o superior (usa la API de perfiles de Paper para las cabezas).
- Java: 17 o superior (1.20.5+ ya exige Java 21 en el servidor, el plugin funciona con ambos).
- Los nombres de particulas antiguos y modernos se aceptan en cualquier version.
- En 1.20 y 1.20.1 los movimientos funcionan pero sin el suavizado de teletransporte (eso solo existe desde 1.20.2).
- Si vienes de CraftWarHolograms: tus hologramas se importan solos la primera vez desde
  `plugins/CraftWarHolograms/holograms.yml`. El comando antiguo `/cwh` ahora es `/sqh`.
