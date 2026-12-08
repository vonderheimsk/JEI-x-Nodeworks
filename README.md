# Nodeworks: JEI Integration

Client-side addon that connects **Just Enough Items (JEI)** to **Nodeworks (NW)**: clicking **+** on a JEI recipe while the Inventory Terminal is open asks the NW autocrafter for the missing ingredients the network can craft, using NW's own craft amount dialog.

## Features

- **Confirm all:** opens NW's craft amount dialog for the first missing craftable ingredient; Craft/Enter requests it and every next one with the missing amounts. Shift + Craft/Enter requests only the current one, to review them one by one. A hint under the dialog shows what each key does.
- **Exact amounts:** subtracts the player inventory, crafting grid, network storage, ready items in the pinned row and crafts still in progress.
- **Shift + click:** requests enough for one stack of the result.
- **JEI preview:** craftable slots in blue, missing slots without autocraft in red, blue/orange button and a tooltip listing what will be crafted.
- **Blocked craftables:** items with a recipe but no Network Controller or no handler show in red with the reason, and are not queued.
- **Wait for a CPU:** NW refuses crafts when every Crafting CPU is busy; the addon keeps the request and resends it when one of the player's crafts finishes.
- **Grid auto-fill:** when the crafts finish, the crafting grid fills itself with the recipe. Can be cancelled in the queue panel (right-click), and is cancelled if you put a different item in the grid.
- **R / U / A in the terminal:** JEI's keys work on network items (with the right variant), the pinned row and the queue panel.
- **Alt + click in JEI:** with the terminal open, Alt + click on an item in the JEI list or bookmarks opens NW's craft dialog (Shift: one stack).
- **Network tooltip:** with the terminal open, items show their network count and whether they are autocraftable.
- **Queue panel:** on the left of the terminal, in NW's visual style, lists the next items and the ones waiting for a CPU; right-click removes a waiting item.
- **Esc/Cancel** in any dialog cancels the whole queue, including what has not been sent yet.
- **Fails safely:** if an NW version breaks the integration, the addon disables itself with a log warning instead of crashing.

## Configuration

In **Mods → Nodeworks: JEI Integration → Config** (NeoForge's built-in screen) or in `config/nodeworks_jei_integration-client.toml`. Everything is on by default:

| Section | Option | What it does |
|---|---|---|
| `transfer` | `autoCraftMissing` | **+** opens the craft dialog for missing craftable ingredients. |
| `transfer` | `confirmAllByDefault` | Craft/Enter requests all; Shift requests only the current one. Off: the opposite. |
| `transfer` | `autoFillGrid` | Fills the grid when the crafts finish. |
| `queue` | `waitForFreeCpu` | Keeps requests refused because of busy CPUs and resends them later. |
| `queue` | `showQueuePanel` | Shows the queue panel. |
| `jei` | `altClickCraft` | Alt + click on the JEI list/bookmarks requests a craft. |
| `jei` | `networkTooltip` | Network stock and autocraft state in tooltips. |

Changes apply immediately, no restart needed.

## Compatibility

| Component | Version |
|---|---|
| Minecraft | 26.1.2 |
| NeoForge | 26.1.2.x (developed with 26.1.2.109) |
| Nodeworks | 0.11.3 up to < 0.12 |
| JEI | 29.6.2 or newer (developed with 29.6.2.31) |
| Java | 25 |

Only needed on the **client**. Servers don't need the addon.

## Building

Requires JDK 25.

```powershell
.\gradlew.bat build
```

The jar is written to `build/libs/nodeworks_jei_integration-<version>.jar`.

## Compatibility tests

Check, without launching the game, whether a Nodeworks or JEI version breaks the integration (signatures, mixins, behavior assumptions and version ranges):

```powershell
.\gradlew.bat test
.\gradlew.bat test "-Pcompat_nodeworks_version=0.12.0"
.\gradlew.bat test "-Pcompat_jei_version=29.7.0.10"
```

## Running in development

```powershell
.\gradlew.bat runClient
```

The dev run loads NW, JEI, KotlinForForge and GuideME automatically.

## Changelog

See [CHANGELOG.md](CHANGELOG.md).

## License

MIT. See [LICENSE](LICENSE).
