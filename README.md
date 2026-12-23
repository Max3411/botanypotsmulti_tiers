# Botany Pots Multi (NeoForge 1.21.1)

An addon for Botany Pots that adds **multi-slot pots**: one block that holds 2, 4, 8 or 16 completely independent
pots. Every cell has its own soil, seed, harvest tool, growth progress and (hopper variants) output storage, and all
cells grow at the same time.

| Pot  | Cells | Layout | Basic recipe |
|------|-------|--------|--------------|
| Twin | 2     | 2x1    | `PIP / III` - P = any Botany Pot, I = iron ingot |
| Quad | 4     | 2x2    | `TGT / GDG` - T = Twin pot, G = gold ingot, D = diamond |
| Octo | 8     | 4x2    | `QEQ / ESE` - Q = Quad pot, E = emerald block, S = nether star |
| Hexa | 16    | 4x4    | `ONO / NBN` - O = Octo pot, N = netherite ingot, B = beacon |

Each size also comes as a **Hopper** pot (basic multi pot + hopper, shapeless) and a **Waxed** pot (basic multi pot +
honeycomb, shapeless), exactly like regular Botany Pots. Everything is listed in the "Botany Pots Multi" creative tab.

## Using it

* The pots are the **same size as a normal Botany Pot**, with a grid drawn on the soil (2x1, 2x2, 4x2 or 4x4) that marks
  where each crop grows.
* **Right-click** opens one menu for the whole block (see the layout below). On basic pots, right-click a spot on
  the grid to harvest a fully grown crop in that cell, or to use bone meal / pot interactions on it.
* Menu layout: on the left, groups of four cells, each group being a row of **seed** slots (yellow) above a row of
  **soil** slots (orange). Hopper pots also have one shared **harvest tool** slot (top right) and a shared **storage**
  grid on the right that collects the output of every cell (8 / 8 / 16 / 32 slots for Twin / Quad / Octo / Hexa).
* Hopper pots push the shared storage into the inventory below, and other mods' hoppers/pipes can take items out of it
  from the bottom face. Breaking the block drops everything. The comparator reads the most advanced cell.

## Compatibility with Botany Pots Tiers

Botany Pots Tiers is an **optional** dependency (7.0.0 or newer; the Advanced edition adds the higher tiers). With it
installed:

* Multi pots are upgraded **in place** with the tier upgrade items, in order: Elite, Ultra, Mega, Giga, Tera, Peta, Exa,
  Omega (right-click, or sneak + right-click). The pot keeps its crops and storage and shows the tier's coloured stripe.
* The tier's speed and yield multipliers apply to **every cell** of the pot.
* A broken tiered multi pot keeps its tier when it is dropped and placed again (stored as a block-state component).
* Tiers' upgrade item can no longer destroy a multi pot. Without this fix the tiers mod looks for a block that
  does not exist and replaces the pot with air (which also loses its contents), so this mod takes over every click of
  an upgrade item on a multi pot.

Without Botany Pots Tiers nothing changes: pots stay at tier "none" and no Tiers class is ever loaded.

## How it works

* `MultiBotanyPotBlockEntity` **extends Botany Pots' `BotanyPotBlockEntity`** and is cell 0. It also owns `size - 1`
  `ExtraPot` entities (also `BotanyPotBlockEntity`s, never placed in the world). The owner ticks them with Botany Pots'
  own `tickPot`, so soils, crops, fertilizers, drops etc. behave exactly like in a normal pot. After every tick the
  output of the hopper cells is moved into the `SharedStorage`, and all cells use cell 0's harvest tool.
* Cells are saved under `extra_pots` (storage under `shared_storage`) and synced to clients without output items.
* `MultiBotanyPotRenderer` draws Botany Pots' own renderer once per cell, scaled to fit inside its grid cell.
* `MultiBotanyPotMenu` / `MultiBotanyPotScreen` implement the menu. The screen is drawn in code (no texture needed);
  there is one menu type per size and per basic/hopper variant.
* Registration goes through Bookshelf's `ContentProvider`, the same way Botany Pots and Botany Pots Tiers do.

## Known limits (please read)

* **Not compiled or tested in-game by its author.** It was written against the real Botany Pots / Bookshelf 1.21.1
  sources and syntax-checked, but could not be built against Minecraft/NeoForge in the environment it was written in.
  Expect to fix small compile errors on the first build.
* Tooltips in the menu use cell 0's recipe context. Shift-click moves one item into the first matching free
  tool/soil/seed slot.
* The look (soil height, crop scale inside the grid) is positioned by calculation, not by test; if soil or plants float
  or sink, adjust `yOffset` in `MultiBotanyPotRenderer`.
* Without Botany Pots Tiers the multi pots add no speed/yield bonus.
* NeoForge only. The dependency repository (`maven.blamejared.com`) in `build.gradle` is the one Darkhax's mods are
  normally published to; adjust it if resolution fails.

## Build

The build compiles against the Botany Pots Tiers jar in `libs/` (needed even if you don't use it at runtime).
JDK 21, then `./gradlew build`. The jar is in `build/libs`. `./gradlew runClient` starts a dev client.

## Getting the jar without installing anything

Create a new (private is fine) GitHub repository, upload the contents of this folder (including the hidden
`.github` folder), and open the **Actions** tab. The "Build jar" workflow runs automatically; when it finishes,
download the `botanypotsmulti-jar` artifact from the run page. If the build fails, the log shows the compile error.
