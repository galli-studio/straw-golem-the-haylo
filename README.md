# Straw Golem: The Haylo

![Straw Golem waving by the farm](docs/screenshots/hero.jpg)

Little farm helpers for **Minecraft 26.1 - 26.4** (Fabric).
Place a Carved Pumpkin on a Hay Bale and let them take care of the harvest.

Built from the ground up with original code, 3D models, and textures under the MIT license.

## What They Do

- **Harvest & Replant:** Straw Golems tend your fields, replant automatically, and store crops in nearby chests, barrels, and modded containers.
- **Simple Menu:** Right-click a golem to check its status, pick allowed crops and storage, set its home farm, or equip upgrades.
- **Keep Them Fed:** They feed themselves from your harvest, heal when well-fed, and sit down to pout when the pantry runs dry. Try wheat, apples... or something a little shinier.
- **Heart Cores & Haylos:** Equip an Iron, Gold, or Diamond Heart Core for protection, and a floating Haylo to bless replanted crops and ease their appetite.
- **Alive on the Farm:** They share work without crowding, stay off your farmland, gather around campfires at night, and hold a few small surprises of their own.

![Straw Golem carrying crops by a wheat field](docs/screenshots/farm.jpg)

## Configuration

Edit `config/strawgolem_haylo.json` (generated on first launch) to tune range, health, hunger, blessing chance, `mobGriefing`, optional empty-farmland planting, and owner-only menu access.

<details>
<summary>All config options</summary>

| Key | Default | Description |
| --- | --- | --- |
| `workRadiusHorizontal` | `16` | Horizontal work and storage radius around home (`4` - `32`) |
| `workRadiusVertical` | `3` | Vertical work radius around home (`1` - `8`) |
| `strollRadiusFromHome` | `12` | Idle wander radius (`4` - `workRadiusHorizontal`) |
| `homeReturnDistance` | `22` | Distance before heading back home (`workRadiusHorizontal + 4` - `48`) |
| `harvestBatchSize` | `10` | Items gathered before delivering (`1` - `64`) |
| `harvestDurationTicks` | `10` | Ticks spent harvesting one crop (`2` - `60`) |
| `plantEmptyFarmland` | `false` | Plant seeds onto empty farmland and soul sand |
| `respectMobGriefing` | `true` | Respect the `mobGriefing` game rule |
| `golemBaseMaxHealth` | `12.0` | Base max health in half-hearts (`4.0` - `100.0`) |
| `hungerEnabled` | `true` | Enable hunger drain and feeding |
| `baseTicksPerHunger` | `1780.0` | Ticks per hunger point (`200` - `24000`) |
| `animalNibblingEnabled` | `true` | Allow grazing animals to nibble unprotected golems |
| `rainShiverEnabled` | `true` | Rain slowdown and extra hunger drain without protection |
| `hayloBlessingMultiplier` | `1.0` | Haylo bonus growth multiplier (`0.0` - `5.0`, `0.0` disables) |
| `powerModeEnabled` | `true` | Enable special Golden Apple effect |
| `powerModeDurationSeconds` | `45` | Duration in seconds (`10` - `300`) |
| `powerModeHealthBonus` | `18.0` | Bonus max health (`0.0` - `88.0`) |
| `powerModeAttackBonus` | `12.0` | Bonus attack damage (`0.0` - `40.0`) |
| `idlePersonalityEnabled` | `true` | Night campfire resting and daytime idle behaviors |
| `restrictMenuToOwner` | `false` | Restrict menu access to the golem's creator (Creative/OPs bypass) |

</details>

## Modpacks & Datapacks

Extend supported crops and storage blocks with two block tags:

- `#strawgolem_haylo:harvestable_crops` (blocks with an integer `age` property are reset non-destructively)
- `#strawgolem_haylo:allowed_containers`

## Building

Requires **Java 25**.

```bash
./gradlew :26.1:build :26.2:build :26.3:build :26.4:build
```

## License

[MIT](LICENSE) | [Credits](CREDITS.md)
