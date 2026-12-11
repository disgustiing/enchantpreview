# Enchant Preview

[Русская версия](README.md)

A mod for Minecraft **1.7.10** (Forge 10.13.4.1614) that shows the **exact** enchanting result for each of the three table buttons before you click. It is the very roll the server will make when you press the button.

The mod is needed on both the client and the server: the server computes the preview, the client draws it.

## Why it works

In 1.7.10 the server-side `ContainerEnchantment` has a single shared `java.util.Random`:

- when an item is placed in the table, the `Random` consumes `nameSeed` and three numbers for the levels;
- when a button is pressed, **the same** `Random` rolls the enchantments through `EnchantmentHelper.buildEnchantmentList`.

So if you copy the current state of that `Random` and run the calculation on the copy, you get exactly what will drop, with no lapis spent and the real generator left untouched. That is how the preview works.

There is a subtlety the result depends on. **Each button needs a fresh clone** of `Random` with the original seed. Running a single clone in sequence makes the second and third buttons wrong (verified by an offline replay of real seeds, 4 matches out of 4).

## How it looks

- You open the table and place an item; the server checks open tables on every tick. If anything changed (item, levels, `Random` state), it computes the preview and sends a packet.
- Hover a button (108×19) and a list of enchantments with levels is drawn above it.
- The preview is cleared after enchanting.
- Works in single player (through the integrated server) and on a dedicated server.

## Structure

| File | Role |
| --- | --- |
| `EnchantPreview.java` | `@Mod` entry point, network and handler registration |
| `PreviewNet.java` | the single S2C packet `SimpleNetworkWrapper`: `windowId` and `{effectId, level}` pairs per button |
| `PreviewStore.java` | shared storage of the last preview (no client references), `windowId = Integer.MIN_VALUE` meaning "no data" |
| `server/EnchantWatcher.java` | server tick: scans players with an open `ContainerEnchantment`, clones `Random` via `Random#seed`, computes all three buttons |
| `client/EnchantClient.java` | swaps the vanilla `GuiEnchantment` for its own when the table opens (via reflection on `field_147075_G`), resets on close |
| `client/EnchantGui.java` | subclass of `GuiEnchantment`, draws the preview above the buttons |
| `client/ClientTasks.java` | task queue for the client main thread (fallback) |
| `META-INF/enchantpreview_at.cfg` | access transformer: opens `rand`, `crafters`, GUI sizes |

Each container's state is cached in a `WeakHashMap` (a closed table drops out by itself), recomputation happens only on a real change, and errors in the tick are caught and logged so the server never crashes.

## Building

The project uses the GTNH build (ExampleMod, `gtnh.settings.blowdryerTag = 0.2.2`, jabel for modern Java syntax).

```bash
./gradlew build          # Windows: gradlew.bat build
```

The finished jar lands in `build/libs/`. Put it into `mods/` on both the client and the server.

Requirements: JDK 8, Minecraft 1.7.10 and Forge 10.13.4.1614.

## Limitations

- If the server does not have the mod, there is no preview (the client simply draws nothing).
- The mod relies on `ContainerEnchantment` internals and 1.7.10 SRG names, so it will not work on other game versions.
