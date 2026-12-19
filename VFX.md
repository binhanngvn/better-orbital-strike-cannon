# Previewing the VFX in Better Orbital Strike Cannon 1.3.0 (DEMO)

Type `/betterorbitalstrike vfx`, then press Space and Tab to pick a name. Use `/betterorbitalstrike vfx list` to print the list. Commands containing `vfx` are visuals only. They spawn no TNT, break no blocks and apply no magic effects. Nearby players can see them too.

| Command | What it shows |
| --- | --- |
| `/betterorbitalstrike vfx all` | Stab, Nuke, LawNuke and the full Nuke Clear sequence. Duration varies with shaft depth |
| `/betterorbitalstrike vfx stop` | Stops what you are watching and cancels the parts not yet played |
| `/betterorbitalstrike vfx stab_shot` | Stab targeting ring and glow |
| `/betterorbitalstrike vfx nuke_shot` | Blue Nuke ring and star fragments |
| `/betterorbitalstrike vfx lawnuke_shot` | Golden LawNuke ring and starburst |
| `/betterorbitalstrike vfx nuke_clear` | The Nuke Clear sequence, from charging until the sphere disappears |

Each preview ends by itself. Picking another one stops your previous preview. By default it is centered on the block under your feet. To watch from a distance, add a block position at the end, for example `/betterorbitalstrike vfx stab_shot ~8 ~-1 ~`. Try large effects in an open area with loaded terrain.

## Nuke Clear parts

Add the name after `/betterorbitalstrike vfx`, for example `/betterorbitalstrike vfx arrows`.

| Name | Part shown |
| --- | --- |
| `temporal_domain` | The golden sphere, clock faces and fracture phase, including the star release |
| `starfall` | The star sequence up to the end of the rain |
| `assembly` | Orb transfer and panel assembly, with the last panel closing behind the orb |
| `time_clock` | The smaller Time Clock sphere, full minute sweep and glass breakup |
| `charge` | The spinning core at the start |
| `portal` | LawNuke ring in the sky, 72 blocks above the center |
| `gate` | The portal opening layer, shown on its own at the selected position |
| `seal` | Ground ring and four arrows |
| `outer` | Outer ring only |
| `arrows` | Four large diagonal arrows |
| `stab_wave` | Stab points moving from the outside to the center in an X shape |
| `collapse` | Upper and lower ring breakup, without the magic sphere |
| `shards` | The last 10 seconds. The sphere keeps rotating at full size. The linework disappears from top to bottom over 3 seconds, then the stars hover for 7 more seconds |
| `stars` | Only the 108 stars flying in 3D space |
| `sphere` | The sphere expands over 2 seconds, holds for 13 seconds, then breaks up and leaves stars for 10 seconds. 25 seconds in total, no damage |

## Individual layers

| Effect | Names |
| --- | --- |
| Stab | `stab_mark` (targeting mark), `stab_halo` (tilted halo) |
| Nuke | `ion_rim`, `ion_wave`, `ion_dial`, `ion_core` |
| LawNuke | `solar_rim`, `solar_wave`, `solar_dial`, `solar_core` |

`rim` is the edge, `wave` is the light wave, `dial` is the pattern and `core` is the center. Commands without `vfx`, such as `/betterorbitalstrike nuke_shot`, still trigger real explosions in game.

## Camera during a live strike

The caster enters the camera automatically. Players inside a running Nuke Clear can click the chat invitation or enter `/betterorbitalstrike watch`. Press Shift to return to your view. This does not cancel the strike. The preview command uses a free viewpoint and never teleports the viewer.
