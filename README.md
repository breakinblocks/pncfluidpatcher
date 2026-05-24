# PNC Fluid Patcher

A small NeoForge 1.20.4 coremod (Mixin) that fixes a long-standing race condition
in [PneumaticCraft: Repressurized](https://www.curseforge.com/minecraft/mc-mods/pneumaticcraft-repressurized)
where tag-based machine recipes randomly stop accepting fluids after a world load.

Built for the [FTB NeoTech](https://www.curseforge.com/minecraft/modpacks/ftb-neotech)
modpack but applies to any 1.20.4 pack that ships PNC: Repressurized 7.0.x.

---

## Symptoms

If any of these sound familiar, this mod is for you:

- A Thermopneumatic Processing Plant won't accept Diesel / Kerosene / Gasoline /
  LPG / biodiesel into its input tank, despite the recipe clearly existing in JEI.
- Buckets, dispenser upgrades, Mekanism pipes, IE fluid pipes, SFM, LaserIO —
  none of them can push fluid into the TPP, even though the same setup works
  on other TPPs in the same world.
- Sometimes the bug "fixes itself" after a `/reload` or world restart, then
  comes back at the next session.
- A brand-new world works fine; an existing world is broken.
- Some recipes work (e.g. plastic_from_lpg), others don't (e.g. kerosene from
  diesel) on the same setup at the same time.
- Tracked upstream as [FTBTeam/FTB-Modpack-Issues#5583](https://github.com/FTBTeam/FTB-Modpack-Issues/issues/5583)
  — open since August 2024 and reported across many PNC versions.

Affects the **Thermopneumatic Processing Plant**, **Fluid Mixer**, **Refinery**,
and any other PNC machine whose recipe uses a fluid tag (`forge:diesel`,
`forge:kerosene`, `forge:gasoline`, `forge:lpg`, `forge:biodiesel`, etc.).
Recipes that reference a specific fluid by ID (e.g. `modern_industrialization:diesel`)
are not affected.

---

## The bug

`me.desht.pneumaticcraft.api.crafting.ingredient.FluidIngredient.getFluidEntryList()`
lazily resolves fluid tags the first time it's called and caches the resolved
list forever on the instance:

```java
protected List<FluidEntry> getFluidEntryList() {
    if (fluids == null) {
        fluids = Arrays.stream(fluidValues)
                .flatMap(val -> val.getFluids().stream())
                .distinct()
                .toList();
    }
    return fluids;
}
```

`FluidTagValue.getFluids()` resolves tags via
`BuiltInRegistries.FLUID.getTagOrEmpty(tag)`. If anything queries this *before*
the fluid tag binding is committed — a race that can be triggered by other
mods inspecting recipes during load (JEI plugins, SFM, LaserIO, MI, fuel
event listeners, etc.) — the list locks in as `[Fluids.EMPTY]` for the
lifetime of the recipe instance.

`ThermoPlantBlockEntity.acceptedFluidCache` (a static `Object2ObjectOpenHashMap`
shared across every TPP) then caches the real fluid as `REJECTED` and every
TPP rejects it forever. The cache only clears on `/reload`, world restart, or
server restart.

PNC fixed this upstream on the 1.21 branch by switching to NeoForge's native
`FluidIngredient`. This mod backports a fix to the 1.20.4 line, which is what
NeoTech and similar packs are stuck on.

---

## What this mod does

1. **Patches `FluidIngredient.getFluidEntryList()`** via Mixin to always
   re-resolve the tag, bypassing the broken lazy cache. One HashMap lookup +
   small list allocation per call — cheap; negligible perf impact.
2. **Listens for `TagsUpdatedEvent` and `OnDatapackSyncEvent`** and calls
   `PneumaticCraftRecipeType.clearCachedRecipes()` to flush any
   already-poisoned entries in `ThermoPlantBlockEntity.acceptedFluidCache`,
   `FluidMixerBlockEntity.FLUID_MATCHES`, the refinery cache, the fuel
   registry, etc.

No commands, no config, no UI. It loads, it patches, that's it.

---

## Installing (end users)

1. Download the latest `pncfluidpatcher-1.20.4-x.y.z.jar`.
2. Drop it into your pack's `mods/` folder, next to
   `pneumaticcraft-repressurized-*.jar`.
3. Launch the world. Your stuck TPPs should accept fluid on the first tick
   after load.

That's it. No new blocks, items, or recipes are added.

### Verifying it works

In an affected world:

1. Without this mod: a TPP refusing kerosene won't accept it from a bucket
   right-click either, and JEI shows the recipe as valid.
2. Install the jar, restart the world.
3. The same TPP should now accept the same bucket of kerosene.

If you want belt-and-braces confirmation, run `/reload` after install — fresh
recipe instances + the patched resolution path is the most definitive test.

---

## Building from source

Requirements: JDK 17+ on PATH, internet (first build downloads NeoForge
toolchain ~500 MB).

1. Drop the PNC: Repressurized jar your pack ships into `libs/`. Filename must
   match `pneumaticcraft-repressurized-*.jar`:
   ```
   libs/pneumaticcraft-repressurized-7.0.4.jar
   ```
2. Build:
   ```
   ./gradlew build
   ```
   (Windows: `gradlew.bat build`.)
3. Output jar:
   ```
   build/libs/pncfluidpatcher-1.20.4-1.0.0.jar
   ```

If you need to retarget a different MC/NeoForge version, edit
`gradle.properties` — `minecraft_version`, `neo_version`, and the matching
ranges.

---

## Compatibility

| | |
|---|---|
| Minecraft | 1.20.4 |
| Loader | NeoForge 20.4.190+ |
| PneumaticCraft: Repressurized | 7.0.0+ (tested against 7.0.4) |
| Side | Required on server (validates fluid input). Safe to install on client too. |

Won't work on Forge 1.20.x — uses NeoForge event classes. Won't work on
PNC 1.21+ — that line already fixes the bug a different way (and the
class being patched doesn't exist there).

No known incompatibilities. The Mixin uses `@Inject HEAD cancellable` rather
than `@Overwrite`, so other mods are free to wrap the same method.

---

## Releasing

CI / local release uses [`me.modmuss50.mod-publish-plugin`](https://github.com/modmuss50/mod-publish-plugin)
for CurseForge + Modrinth and `maven-publish` for the BreakInBlocks maven.

Required environment variables (set whichever you intend to push to):

| Env var | Used by |
|---|---|
| `MAVEN_USER` / `MAVEN_TOKEN` | BreakInBlocks maven |
| `CURSEFORGE_TOKEN` | CurseForge upload |
| `MODRINTH_TOKEN` | Modrinth upload |

Common commands:

```
# Publish jar + POM to BreakInBlocks maven only
./gradlew publishMavenJavaPublicationToBreakInBlocksRepository

# Publish to all configured maven repos (currently just BiB)
./gradlew publish

# Local-only publish for smoke tests (writes to ~/.m2)
./gradlew publishToMavenLocal

# Full release flow: BiB maven + CF + Modrinth
./gradlew publishMods
```

Release/snapshot routing is automatic — versions ending in `-SNAPSHOT` go to
`https://maven.breakinblocks.com/snapshots`, everything else to
`/releases`.

The CurseForge and Modrinth `projectId` fields are currently placeholders
(`"000000"` / `"REPLACE_ME"`) — update them in `build.gradle` once the project
pages exist. Until then, only the maven publish is functional; running
`publishMods` will fail at the CF/Modrinth step (the maven publish runs first
via the `publishMods` task dependency when `MAVEN_USER` is set, so a BiB
release still goes through even if CF fails).

Per-release changelog lives in `metadata/changelogs/<mod_version>.md` and is
auto-picked up by the publish plugin.

## When to retire this mod

Pull it out of your pack as soon as either of:

- PNC: Repressurized ships an upstream 1.20.4 fix.
- The pack updates to a PNC version that uses NeoForge's native `FluidIngredient`
  (1.21 branch onwards).

Leaving it installed past that point is harmless but wastes a few cycles
per fluid lookup.

---

## Reporting bugs

Open an issue at
[github.com/breakinblocks/pncfluidpatcher/issues](https://github.com/breakinblocks/pncfluidpatcher/issues).
Include:

- Pack name + version
- PNC: Repressurized version
- Whether the bug reproduces on a fresh world
- A `latest.log` snippet around world load (search for `pncfluidpatcher`)

---

## Credits

- Maintained by [BreakInBlocks](https://github.com/breakinblocks).
- Underlying bug: `FluidIngredient` lazy-tag-cache, courtesy of the
  awkward state of fluid ingredients in NeoForge 1.20.4 before they were
  promoted to first-class API.
- PNC: Repressurized by Des Herriott (desht) and MineMaarten —
  exceptional mod; this is a backport-style hotfix for one specific
  race condition, not a criticism of the project.

## License

MIT — see [`LICENSE.md`](LICENSE.md).
