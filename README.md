> [!WARNING]
> **This is a DEMO. The mod is not complete yet.** Features may change and bugs are expected.

# Better Orbital Strike Cannon

Fabric mod by binhanngvn. Use the rod items or the `/betterorbitalstrike` command to call a strike.

## Installing 1.3.0

Download [better-orbital-strike-cannon-1.3.0-1.21.11-26.x.jar](https://github.com/binhanngvn/better-orbital-strike-cannon/releases/download/v1.3.0/better-orbital-strike-cannon-1.3.0-1.21.11-26.x.jar). Fabric Loader selects the matching nested mod automatically. The five versions below are supported. Future 26.x versions require explicit support. Install it with Fabric Loader 0.19.5 or later and the matching Fabric API on the client and server. Remove older copies of the mod first.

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
| Stab | Charges for 10 ticks (0.5 seconds at 20 TPS). The shaft opens in up to 24 successive bands. The central shaft has four alternating side drops every two blocks. |
| Nuke | 661 TNT across a disk with a 50-block radius. |
| LawNuke | 1,887 TNT across a disk with a 96-block radius. |

Both patterns use a single release height based on the selected block. On flat ground, impact occurs on tick 24. Detonation starts 20 ticks later and moves outward. Before release, average server tick time determines the batch size. Nuke uses 21, 26 or 34 ticks and LawNuke uses 59, 73 or 95 ticks. Each TNT retains its original power. The timing can affect terrain and entity interactions. On slopes, some drops can detonate above the ground. The four animated layers contract on detonation. Temporary chunk tickets keep the strike area active during the drop. Terrain loading times out after 400 ticks.

Nuke Clear raises a spinning core, plays a harmless burst and opens an overhead portal. The portal releases LawNuke, followed by four inward-moving lines of Stab strikes. Deeper shafts get longer intervals between waves. The rotating shell and its stroke fade share a server clock. A rotating ground seal collapses into a 96-block-radius magic field lasting 300 ticks, including 40 ticks of expansion. While inside, players receive the ?????? effect, take 2 points of magic damage every 20 ticks and receive only 10% of normal healing. Leaving restores normal healing immediately.

Large strikes can still slow a server. Try them in a disposable world first.

## Building

Use JDK 25 for Gradle. Run `python universal.py` with Python 3.9+ from the repository root to build all five variants and create the universal JAR under `build/`.

To build just one variant, choose a Minecraft version from the table. The default is 26.2.

```sh
./gradlew build -Pmc=26.2
```

On Windows use `gradlew.bat build -Pmc=26.2`. The distributable is under `build/<version>/libs/`. Skip the sources JAR.

Gradle runs `tools/Relief.java` to generate the meshes and atlas palettes. After packaging, run `python tools/check_mesh.py` to check that every edge is paired and that every palette texture exists in each variant.

## Visual previews

Rings use continuous rounded profiles and tapered tips. Stars have long and short rays with raised poles so they keep their silhouette from the side. All layers use solid meshes. After 15 seconds the magic ends. For 3 seconds the shell continues rotating at its full radius while the linework disappears stroke by stroke from top to bottom. The three orbit rings unwind along their circumferences. The small stars hover for 7 more seconds. These times assume 20 TPS. Use `/betterorbitalstrike vfx shards` for the breakup alone.

Use `/betterorbitalstrike vfx all` for the full sequence, `/betterorbitalstrike vfx list` for the available parts or `/betterorbitalstrike vfx stop` to cancel your current preview. Use Tab to select a part. An optional block position follows the part name. Previews are visible to nearby players and spawn displays only. See the [VFX command guide](VFX.md).
