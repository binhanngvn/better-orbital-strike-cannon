> [!WARNING]
> **This is a DEMO. The mod is not complete yet.** Features may change and bugs are expected.

# Better Orbital Strike Cannon

Fabric mod by binhanngvn. Use the rod items or the `/betterorbitalstrike` command to call a strike.

## Installing 1.3.0 DEMO

Download [better-orbital-strike-cannon-1.3.0-DEMO-1.21.11-26.x.jar](https://github.com/binhanngvn/better-orbital-strike-cannon/releases/download/v1.3.0-demo/better-orbital-strike-cannon-1.3.0-DEMO-1.21.11-26.x.jar). Fabric Loader selects the matching nested mod automatically. The five versions below are supported. Future 26.x versions require explicit support. Install it with Fabric Loader 0.19.5 or later and the matching Fabric API on the client and server. Remove older copies of the mod first.

| Minecraft | Java runtime | Fabric API used to build |
| --- | --- | --- |
| 1.21.11 | 21+ | 0.141.6+1.21.11 |
| 26.1 | 25+ | 0.145.1+26.1 |
| 26.1.1 | 25+ | 0.145.4+26.1.1 |
| 26.1.2 | 25+ | 0.155.4+26.1.2 |
| 26.2 | 25+ | 0.157.0+26.2 |

## Strike changes

| Shot | Effect |
| --- | --- |
| Stab | After a 10-tick charge, the rod and command open the whole shaft in one tick. Only Nuke Clear staggers the depths. |
| Nuke | 661 TNT across a disk with a 50-block radius. The blue ring fractures into drifting stars. |
| LawNuke | 1,887 TNT across a disk with a 96-block radius. The gold ring bursts outward. |

Nuke and LawNuke launch all circles together. Each circle has a random starting angle, with bounded variation along its circumference. The center never moves sideways. All TNT reach the plane above the selected block on tick 32 and detonate together 20 ticks later (one second at 20 TPS). Slopes can leave some TNT airborne at detonation. Simultaneous explosions may stall the server. Terrain loading times out after 400 ticks.

## Nuke Clear

Ignite the block with flint and steel or a fire charge. The caster moves to a small platform 112 blocks from the target and 84 blocks above it, with a random direction. The DEMO temporarily disables the 10-minute Nuke Clear cooldown. Redstone and dispenser activations run without a caster.

1. The core rises as a golden sphere expands to a radius of 96 blocks. Slowing spreads inward. Near the middle, movement can fall to 2% of normal. The caster is exempt from this strike. Inside the sphere, healing is blocked and each 30 seconds of continuous exposure costs half a heart, even in Creative. As cracks spread, speed and healing return.
2. An overhead gate traces each ring in order, releasing 1,887 stars from the outside in. They turn into TNT. The center detonates first and the blasts spread outward. Stab strikes advance along four diagonals, pacing the depth of each shaft.
3. A miniature orb collects the stars. A hit from inside the sphere during the casting animation can force an early throw and cost the caster four extra hearts. Otherwise the orb passes through the last opening in the new shell before it closes.
4. The 96-block magic field lasts 15 seconds. Players inside receive the ?????? effect and 10% of normal healing. Magic damage is one heart per second, or half a heart after an early throw. An early throw also suppresses the final stars. The caster is exempt.
5. After the visual sequence, the platform shrinks for 30 more seconds. Descending within 10 blocks of terrain grants 3 seconds of Slow Falling once. Flying upward cancels the platform and the landing aid.

The caster's camera starts automatically. Nearby players inside the sphere can click the chat invitation or run `/betterorbitalstrike watch`. The camera follows the first falling star, then picks up the orb in the caster’s hand and follows it through the last opening in the shell. The casting animation mirrors the main arm. The caster stays centered on the platform during playback. Use the sneak key shown in the bottom right (Left Shift by default) to leave the camera and move freely. The strike continues and the HUD returns to its previous visibility. Use the same mod on both sides.

## Time items

| Item | How to get it |
| --- | --- |
| Time Shard | 4% per eligible chest. Mining a block whose ID ends in `_ore` with a suitable tool and no Silk Touch also has a 2% chance outside Creative. |
| Time Gear | 2% per eligible chest, or surround one diamond with eight Time Shards. |
| Time Clock | Put a clock in the center, four gears on the sides and redstone blocks in the corners. |
| Nuke Clear | Place LawNuke Shot in the center, Stab Shots left and right, Time Clocks above and below and TNT x18 in all four corners. |

Buried Treasure, Ancient City and End City treasure chests roll independently for one gear and one shard. There is no guaranteed drop after a set number of chests.

Use a Time Clock for a 24-block sphere that slows movement to 32% for up to a minute, with the five-minute cooldown temporarily disabled in the DEMO. Reusing it replaces your previous clock. It spares its user and allows healing. Each long hand completes one turn in 1,200 ticks before the dial and shell separate into fading pieces. These durations assume 20 TPS.

## Demo limits

Try live strikes in a disposable world. Thousands of real explosions can cause stalls and destroy terrain. Time effects change player movement and the server tick rate of many entities. Block ticks, item use and other mods may follow their own timing. The camera can vary with terrain, render distance and client mods.

## Building

Use JDK 25 for Gradle. Run `python universal.py` with Python 3.9+ from the repository root to build all five variants and create the universal JAR under `build/`.

To build just one variant, choose a Minecraft version from the table. The default is 26.2.

```sh
./gradlew build -Pmc=26.2
```

On Windows use `gradlew.bat build -Pmc=26.2`. The distributable is under `build/<version>/libs/`. Skip the sources JAR.

Gradle runs `tools/Relief.java` to generate the meshes and atlas palettes. After packaging, run `python tools/check_mesh.py` to check that every edge is paired and that every palette texture exists in each variant.

## Visual previews

Rings use continuous rounded profiles and tapered tips. Stars have long and short rays with raised poles so they keep their silhouette from the side. The full magic field lasts 15 seconds. For 3 seconds the shell continues rotating at its full radius while the linework disappears stroke by stroke from top to bottom. The three orbit rings unwind along their circumferences. The small stars hover for 7 more seconds. These times assume 20 TPS. Use `/betterorbitalstrike vfx shards` for the breakup alone.

Use `/betterorbitalstrike vfx all` for the full sequence, `/betterorbitalstrike vfx list` for the available parts or `/betterorbitalstrike vfx stop` to cancel your current preview. Use Tab to select a part. An optional block position follows the part name. Previews are visible to nearby players and do not damage the world. See the [VFX command guide](VFX.md).
