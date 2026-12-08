# Changelog

## [0.2.0](https://github.com/vonderheimsk/nodeworks-jei-integration/compare/v0.1.0...v0.2.0) (2026-12-08)


### ⚠ BREAKING CHANGES

* rebrand mod to Nodeworks: JEI Integration

### Code Refactoring

* rebrand mod to Nodeworks: JEI Integration ([7068391](https://github.com/vonderheimsk/nodeworks-jei-integration/commit/706839135799e5da6527e0d68b775b6942e00e49))

## 0.1.0 (first release)

- Clicking **+** on a JEI crafting recipe with the Inventory Terminal open opens Nodeworks' craft amount dialog for each missing ingredient the network can autocraft.
- Exact amounts: counts the player inventory, crafting grid, network storage, ready items in the pinned row and crafts still in progress.
- Craft/Enter confirms every missing ingredient at once; Shift + Craft/Enter confirms only the current one.
- Shift + **+** requests enough for one stack of the result.
- JEI preview: craftable slots in blue, missing ones in red, tooltip listing what will be crafted, and blocked crafts (no controller or handler) with the reason.
- Waits for a free Crafting CPU and resends requests refused because every CPU was busy.
- Fills the crafting grid automatically when the crafts finish.
- Craft queue panel next to the terminal; right-click removes an entry.
- JEI R / U / A keys work on network items, the pinned row and the queue panel.
- Alt + click on the JEI list or bookmarks requests a craft (Shift: one stack).
- Network stock and autocraft availability in item tooltips.
- Client config screen (`config/jeinw-client.toml`); changes apply immediately.
- Disables itself with a log warning, without crashing, if a Nodeworks update breaks the integration.
