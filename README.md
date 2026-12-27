# SkysongWardrobe

A Paper 1.21.11 plugin that lets players wear SkysongItems items in a wardrobe menu.
Each worn item can carry skin layers, which are drawn over the player's own skin.

## Requirements

- Paper 1.21.11 and Java 21.
- [SkysongItems](https://github.com/Ghiojo/Skysong-Special-Items): required.
  Every item tag the wardrobe reads lives there.
- SkysongStats: optional. When it is installed, items worn in the wardrobe count towards
  stats with `item-tags:` exactly like items in the inventory, and each profile can have its
  own base skin (see [Profile base skins](#profile-base-skins)). Deleted profiles lose their
  base skin from SkysongStats API 1.6.0 on.
- WorldGuard 7: optional. When it is installed, region flags decide who may place, use and
  break mannequins (see [Mannequins](#mannequins)).
- Citizens 2.0.43 or newer for 1.21.11: optional. When it is installed, player NPCs get a
  wardrobe too (see [Citizens NPCs](#citizens-npcs)).
- MySQL 8 or MariaDB: optional. Only needed for `storage.type: mysql`
  (see [Storage](#storage)).
- A MineSkin API key, so new looks can be shown to players (see [MineSkin setup](#mineskin-setup)).

## Building

```
./gradlew build
```

The plugin jar is written to `build/libs/`. It already contains the MineSkin client, so
drop it into `plugins/` next to SkysongItems and restart the server.

## How it works

1. A player uploads a 64x64 skin image to their **gallery** with `/sw upload`.
   Each gallery entry has an id, a name and an icon.
2. A staff member applies a gallery entry to a SkysongItems item with `/sw apply`.
   The entry is stored on the item as a layer: a regular one, or a dyed one that is tinted
   by the item's dye colour.
3. A player puts items in the slots of their **wardrobe** (`/wardrobe`).
4. When the wardrobe closes, the layers of every worn item are drawn over the player's
   own skin (or their profile's [base skin](#profile-base-skins)), in slot priority order. The plugin uploads the result to MineSkin to get it
   signed, then shows it to everyone. Looks that were signed before are reused at once.

The player's arm model (classic or slim) is kept from their own skin. MineSkin uploads go
through a queue that is saved to disk, so a pending look survives a restart, and each
player only ever has one look waiting.

## Commands

`/sw` is short for `/skysongwardrobe`.

| Command | What it does | Permission |
| --- | --- | --- |
| `/wardrobe [player]` | Opens your wardrobe, or another player's | `skysongwardrobe.wardrobe` (`.other` for another player) |
| `/wardrobe <owner> <viewer>` | Opens `owner`'s wardrobe for the online player `viewer` (works from the console) | `skysongwardrobe.wardrobe.other` |
| `/sw gallery [player]` | Opens your gallery, or another player's | a gallery permission (`.other` for another player) |
| `/sw upload <id> <link> [icon] [name...]` | Adds a skin from a link to your gallery | a gallery permission |
| `/sw edit <id> <name\|icon\|link> <value...>` | Changes an entry of your gallery | a gallery permission |
| `/sw del <id>` | Removes an entry from your gallery | a gallery permission |
| `/sw apply [player:]id <regular\|dyed>` | Puts a gallery entry on the item in your main hand | an apply permission (`.other` for another player's entry) |
| `/sw unapply <regular\|dyed>` | Removes a layer from the item in your main hand | an apply permission |
| `/sw npc [number]` | Opens a Citizens NPC's wardrobe | an NPC permission (`.other` for NPCs you don't own) |
| `/sw npc <number> <player>` | Opens an NPC's wardrobe for the online player `player`, skipping the access rules (works from the console) | the `.other` variant of an NPC permission |
| `/sw npc removed` | Takes items back from removed NPCs' wardrobes | the `.other` variant of an NPC permission |
| `/sw skin [show] [player] [profile]` | Shows the base skin of the profile you play, or of another one | none for your own (`skysongwardrobe.baseskin.other` for another player) |
| `/sw skin set <link> <classic\|slim> [player] [profile]` | Gives a profile a base skin to wear under its outfit | none for your own (`.other` as above) |
| `/sw skin clear [player] [profile]` | Takes a profile back to the player's own skin | none for your own (`.other` as above) |
| `/sw reload` | Reloads every config file | `skysongwardrobe.admin` |
| `/sw storage import` | Copies the YAML files into the database `storage.type` names (console only) | `skysongwardrobe.admin` |

The gallery and apply permissions are lists in `config.yml`. Holding any one of them is
enough, so permissions from other plugins can be listed there. By default they are
`skysongwardrobe.gallery` and `skysongwardrobe.apply`.

Before a skin is downloaded, `/sw upload` and `/sw edit ... link` ask the player to agree
to the upload terms. Links to the server itself or its private network are refused,
including through redirects.

## Item tags

Wardrobe items are SkysongItems items with these tags:

| Tag | Value |
| --- | --- |
| `wardrobe_type` | Which wardrobe slots take the item, such as `coat`. Must match a slot's `accepts`. |
| `wardrobe_layer` | The regular layer, written by `/sw apply ... regular`. |
| `wardrobe_dyable_layer` | The dyed layer, written by `/sw apply ... dyed`. |
| `dye_color` | The tint for the dyed layer, as a packed RGB number. Dyed leather without it is tinted by its leather colour. |

Items worn in the vanilla armour slots draw their layers too, without needing a
`wardrobe_type`. The `armor` section of `wardrobe.yml` gives each armour slot a priority
among the wardrobe slots, or turns it off. The skin is drawn again a second after the armour
changes (equipping, taking off, breaking), so a whole set put on at once uploads once.
Mannequins draw the armour in their equipment slots the same way, and Citizens player NPCs
draw the armour Citizens gives them (`/npc equip`); an NPC's armour is checked once a second.

Layer tags hold `uuid:id`, so they survive name changes. Players see them as `name:id`.

Mannequin spawners use two more tags, described under [Mannequins](#mannequins).

## Mannequins

A mannequin is a player-shaped stand with its own wardrobe. It shows its outfit just like
a player does, and it never moves, turns its head or shows a name. Its arms still sway a
little, because the game itself animates them.

### Spawner items

Any SkysongItems item with a `mannequin_skin` tag is a mannequin spawner. These items can
be crafted, bought and sold like any other item.

| Tag | Value |
| --- | --- |
| `mannequin_skin` | The base skin the mannequin wears under its outfit: the name of a file in `mannequin-skins/`, without `.png`. |
| `mannequin_model` | `slim` for slim arms; anything else, or no tag, means classic arms. |

To place a mannequin, right-click the top of a block with a spawner. The mannequin needs
two free blocks above that block, and it faces the player, rounded to the nearest 45°.
The spawner is used up and saved with the mannequin, so the same item comes back when the
mannequin is picked up.

### Using a mannequin

- **Right-click** opens its wardrobe. Only one player can dress a mannequin at a time, and
  its new look is drawn when the menu closes. Player looks always go before mannequin looks
  in the MineSkin queue.
- **Sneak and punch** picks it up. The spawner and everything the mannequin wore drop on
  the ground. Punching without sneaking only shows a hint, and mannequins can't be hurt.

The mannequin wardrobe has the same slots as a player's, plus six **equipment** slots in
the last two columns of the menu. Items there are worn as real equipment, so armour and
held items show on the mannequin:

| Equipment | Menu position |
| --- | --- |
| Head | 7 |
| Chest | 16 |
| Legs | 25 |
| Feet | 34 |
| Main hand | 17 |
| Off hand | 26 |

These positions are built in. The last two columns (positions 7, 8, 16, 17, 25, 26, 34,
35, 43, 44, 52 and 53) are kept for them, so `wardrobe.yml` can't put slots there, and
slot ids can't start with `equipment:`. Items worn by mannequins never count towards
SkysongStats.

### Poses

Under the equipment slots, the bottom row of the menu shows the mannequin's current pose
(position 52) between an arrow to the previous (51) and next (53) pose. Position 51 is not
one of the reserved columns: a `wardrobe.yml` slot placed there replaces the left arrow. The arrows use the item models
`skysong:gui/left_arrow` and `skysong:gui/right_arrow`, so your resource pack needs both.
A click changes the pose at once. The poses and their names are `mannequins.poses` in
`config.yml`; an empty `list: {}` hides the buttons. The button texts are
`mannequin.pose` in `messages.yml`.

The plugin doesn't draw a pose. It puts the mannequin in the scoreboard team
`sw_pose_<id>` (none while it stands still), and a resource pack picks the model: with the
EMF and ETF mods, a `player.properties` rule such as `variants.5=mannequin` plus
`teams.5=sw_pose_relaxed` shows that pose's model. Players without such a pack see every
mannequin standing normally. Don't put mannequins in teams of your own; an entity can
only be in one.

### Base skins

Put the base skins in `plugins/SkysongWardrobe/mannequin-skins/` as 64x64 PNG files.
The file name is the skin's id, so `stone.png` is the skin `stone`. Names may only use
lowercase `a-z`, `0-9` and `_`; other files are skipped with a warning. Run `/sw reload`
after adding a skin. A spawner whose skin is missing can't place a mannequin.

### Who may do what

Placing a mannequin needs one of the permissions under `mannequins.permissions` in
`config.yml` (by default `skysongwardrobe.mannequin`). The `.other` variant of any of them,
such as `skysongwardrobe.mannequin.other`, makes a player staff: staff may open and pick up
every mannequin, anywhere.

Without WorldGuard, or outside every WorldGuard region, only a mannequin's owner and staff
may open it or pick it up.

With WorldGuard, inside a region the region decides, even for the owner. This plugin adds
three flags:

| Flag | Allows |
| --- | --- |
| `mannequin-place` | Placing mannequins |
| `mannequin-use` | Opening a mannequin's wardrobe |
| `mannequin-break` | Picking mannequins up |

Region members may do all three unless the flag is set to `deny`. Other players may only
where the flag is set to `allow`, for example `/rg flag shop mannequin-use allow`. Players with WorldGuard's region
bypass may always.

### Limits

`config.yml` caps how many mannequins there can be. `0` means no limit.

- `mannequins.max-per-player` (default `0`): how many mannequins one player may have placed.
  Staff are not limited by it.
- `mannequins.max-per-chunk` (default `15`): how many mannequins one chunk may hold, for
  everyone.

## Citizens NPCs

With Citizens installed, player-type NPCs (`/npc type player`, the default) can wear a
wardrobe just like players and mannequins. Other NPC types, such as zombies or mannequin
NPCs, can't.

### Opening an NPC's wardrobe

`/sw npc` opens the wardrobe of the NPC you selected with `/npc sel`, or else the one you
are looking at (within 5 blocks). `/sw npc <number>` opens one by its Citizens number, as
shown by `/npc list`. `/sw npc <number> <player>` opens it for someone else; it skips the
owner check, since only staff and the console can run it, which lets a menu plugin bind a
button to it, for example `[console] sw npc 12 %player_name%`. Other plugins can also open
it through the [API](#api-for-other-plugins). Only one person can dress an NPC at a time. Its new look is drawn
when the menu closes. In the MineSkin queue, player looks go first, then NPCs, then mannequins.

The NPC wardrobe has the same slots as a player's and no equipment slots; give NPCs
equipment with Citizens' own `/npc equip`. Items an NPC wears never count towards
SkysongStats.

### Base skin

An NPC's outfit is drawn over its current Citizens skin, so set one with `/npc skin` first.
The plugin remembers that skin before dressing the NPC, because once dressed the NPC only
holds the rendered look. Changing the skin with `/npc skin` later makes the new skin the
base the next time the wardrobe closes. Whether the NPC has slim or classic arms comes
from its base skin.

### Who may dress an NPC

Opening an NPC's wardrobe needs one of the permissions under `npcs.permissions` in
`config.yml` (by default `skysongwardrobe.npc`), and either:

- being the NPC's Citizens owner (`/npc owner <player>`), or
- holding the `.other` variant of one of those permissions, such as
  `skysongwardrobe.npc.other`, which reaches every NPC.

The access check is a list of rules where any one rule can allow, so other plugins (such
as SkysongEconomy for NPCs that belong to a business) add a rule through the
[API](#api-for-other-plugins) without changing the others.

### Removed and copied NPCs

When an NPC is removed with `/npc remove`, anything in its wardrobe is moved to
`npcs/removed/` so nothing is lost. Staff can get those items back with
`/sw npc removed`: it lists the removed NPCs, newest first, and clicking one opens its
wardrobe, which items can only be taken out of. An entry is deleted once it's empty.

`/npc copy` gives the copy the same wardrobe and base skin as the original.

### Building with Citizens

The plugin compiles against Citizens from `maven.citizensnpcs.co`. If your internet
provider blocks that host, build once over a VPN; Gradle keeps the files afterwards.
Citizens is not bundled in the jar.

## Profile base skins

A base skin is the skin a character wears under its outfit instead of the player's own one.
With SkysongStats every profile can have its own, so switching profiles with
`/profile switch` swaps the skin at once, outfit included. A profile without one wears the
player's own skin. Without SkysongStats each player has a single base skin.

- `/sw skin set <link> <classic|slim>` asks the player to agree to the upload terms, then
  downloads the 64x64 skin from the link. The arm model given there is the one used.
- `[player]` and `[profile]` default to yourself and the profile you are playing. The player
  must be online, and the profile must be one of theirs.
- Your own profiles need no permission. Another player's need
  `skysongwardrobe.baseskin.other`, and the console may always act on them.
- The base skin wins over SkinsRestorer and other skin plugins while a profile has one.
- The wardrobe itself is shared by every profile of a player.
- Deleting a profile in SkysongStats deletes its base skin.
- Each base skin is also signed through MineSkin as soon as it is set (unlisted, like every
  upload), so other plugins can show it on player heads. These uploads wait behind every
  player's, NPC's and mannequin's look, and reuse an earlier upload of the same image.

## Configuration

Run `/sw reload` after editing any of these files.

- `config.yml`: where data is stored, permissions, download limits, the upload cooldown, mannequin limits, NPC
  permissions, the MineSkin API key and skin visibility.
  Turn on `verbose` to log silent failures, such as a worn item whose skin file is missing.
  The `storage:` section is the exception to `/sw reload`: it is read only at start.
- `wardrobe.yml`: the wardrobe and gallery menus. Each wardrobe slot has a `position`
  (0 to 53), the `wardrobe_type` values it `accepts`, and a `priority`; higher priorities
  are drawn over lower ones. The `armor` section does the same for the head, chest, legs
  and feet armour slots, sharing the same priority numbers; a `wardrobe.yml` without it
  draws no armour. If the file has an error, the wardrobe stays closed and the
  error is logged until it is fixed.
- `messages.yml`: every message, in MiniMessage format. The `hotbar` list names the
  sections or keys shown above the hotbar instead of in chat (by default the wardrobe,
  render, mannequin, npc, apply and unapply messages). A messages.yml without the list uses
  the default one.

## Data files

Inside `plugins/SkysongWardrobe/`. With `storage.type: sqlite` or `mysql`, the wardrobes,
signed looks, mannequins and NPCs marked *(database)* live in the database instead (see
[Storage](#storage)).

- `skins/`: one folder per gallery owner, named after the player. The folder keeps the
  owner's UUID inside and is renamed when the player changes name.
- `deleted/`: a copy of every image removed with `/sw del`.
- `wardrobes/`: what each player is wearing. *(database)*
- `texture-cache.yml`: looks MineSkin has already signed, so they are not uploaded again. *(database)*
- `render-queue.yml`: looks still waiting for MineSkin.
- `base-skins/`: one file per player, named by UUID, with the base skin of each profile. *(database)*
- `mannequin-skins/`: the base skins mannequins can wear.
- `mannequins/`: one file per placed mannequin, with its owner, skin, arm model and saved
  spawner. `mannequins/wardrobes/` holds what each mannequin wears. *(database)*
- `npcs/`: one file per dressed Citizens NPC, named by its UUID, with its base skin.
  `npcs/wardrobes/` holds what each NPC wears, and `npcs/removed/` keeps the wardrobes of
  removed NPCs until staff empty them. *(database)*

## Storage

`storage.type` in `config.yml` picks where the plugin keeps its data:

- `yaml` (default): plain files, as listed in [Data files](#data-files).
- `sqlite`: one local database file, `plugins/SkysongWardrobe/data.db` by default. Nothing
  to set up, and much faster than YAML once thousands of looks are signed.
- `mysql`: a MySQL or MariaDB server, set under `storage.mysql`.

The database holds the signed looks, every wardrobe (players, mannequins, NPCs and removed
NPCs), the mannequins and the NPCs' base skins. Galleries (`skins/`), `deleted/`,
`render-queue.yml`, `mannequin-skins/` and the config files always stay as files, so you
can still edit or back them up by hand.

The storage settings are read only at start, so restart the server after changing them.
If the database can't be opened, the plugin logs one line saying why and disables itself.
It never falls back to the files, so nothing is silently written to the wrong place.

The connection pool library (HikariCP) is downloaded by Paper the first time the plugin
starts, and the MySQL and SQLite drivers come with Paper.

### Sharing a MySQL server with SkysongStats

The two plugins can use the same MySQL server and even the same database, but they don't
share settings: SkysongWardrobe never reads SkysongStats' config. Put the connection details
in SkysongWardrobe's own `config.yml`. A separate MySQL user for each plugin is best, so
neither can touch the other's tables. Every table SkysongWardrobe creates starts with
`table-prefix` (`sw_` by default; SkysongStats uses `ss_`), and the plugin creates and
updates its tables by itself. Each server should use its own database or its own prefix.

### Moving existing data into a database

1. Stop the server and back up `plugins/SkysongWardrobe/`.
2. Set `storage.type` to `sqlite` or `mysql` (and the `mysql` details), then start the server.
3. Run `/sw storage import` from the console.

The import copies the signed looks, every kind of wardrobe, the mannequins, the NPC base
skins and the removed-NPC archive, and reports how many of each it copied and skipped. It
only adds what the database doesn't have yet, so running it twice is safe and never
overwrites newer data. The YAML files are left untouched; delete them yourself once
everything looks right. There is no export back to files.

### Resetting

- Signed looks: on `yaml`, delete `texture-cache.yml` with the server stopped. On a
  database, empty the `sw_textures` table with the server stopped. Looks are signed again
  as players use them.
- Everything: with the server stopped, drop every table starting with the prefix, or
  delete `data.db`. The plugin creates the tables again on the next start.

## MineSkin setup

New looks only appear once MineSkin has signed them. Without an API key the wardrobe
still works, but new looks are not shown to players.

1. Create an account at [account.mineskin.org](https://account.mineskin.org).
2. Create an API key there.
3. Put it in `config.yml` under `mineskin.api-key`, then run `/sw reload`.

Skins are uploaded to MineSkin as **unlisted** by default, so they never show up in
MineSkin's public gallery or search. Set `mineskin.visibility: private` to also hide them
from anyone who has the link, if your MineSkin plan allows private skins; otherwise MineSkin
answers "you are not allowed to generate private skins" and uploads pause as for a refused key
(below). Skins are never uploaded as public.

Keep the key private. The plugin sends one upload at a time, and
`render.upload-cooldown-seconds` sets the shortest time between two uploads for the same
player. No look is lost when MineSkin has trouble; it is sent again until it is signed or
the wardrobe changes:

- **MineSkin asks the plugin to slow down** (HTTP 429): every upload pauses for as long as
  MineSkin says.
- **MineSkin has trouble** (a 5xx error, a timeout, or it can't be reached): every upload
  pauses for `mineskin.retry.first-delay-seconds` (30), doubling after each error in a row up
  to `mineskin.retry.max-delay-seconds` (300). The first success starts it over.
- **The API key is missing or refused** (HTTP 401 or 403): every upload pauses for
  `max-delay-seconds`, or until `/sw reload` reads a new key.
- **MineSkin won't take the skin** (any other error): that look is dropped, since sending it
  again can't work.

The console warns once per look, at its first error, and says when it is finally signed.
Set `verbose: true` to log every retry.

## API for other plugins

SkysongWardrobe has a public API, set up like the SkysongItems and SkysongStats ones: the
`api` module is published by JitPack from each git tag, and its classes ship inside the
plugin jar, so never shade them.

```groovy
repositories { maven { url 'https://jitpack.io' } }
dependencies { compileOnly 'com.github.Ghiojo:SkysongWardrobe:<tag>' }
```

Add `depend: [SkysongWardrobe]` (or `softdepend`) to your plugin.yml, then get the API with
`SkysongWardrobeApi.get()`, or `Bukkit.getServicesManager().load(SkysongWardrobeApi.class)`.
Only the `org.skysongdev.skysongwardrobe.api` package is stable; everything else is internal.
Call it on the main thread. `apiVersion()` tells you which version the server runs.

| Part | What it does |
| --- | --- |
| `menus()` | Opens a player's, a Citizens NPC's (by number or UUID) or a mannequin's wardrobe for a player |
| `npcs()` | Finds NPCs, tells whether a player may open one (to show or hide a button), adds access rules |
| `outfits()` | Reads what a player, NPC or mannequin wears, and puts or clears items slot by slot |
| `profileSkins()` | Reads, sets and clears the base skin of a player's profile (since 1.1.0), and gives it as a signed texture for player heads (since 1.2.0) |

A button in your own menu that opens an NPC's wardrobe and comes back afterwards:

```java
SkysongWardrobeApi wardrobe = SkysongWardrobeApi.get();
if (wardrobe.npcs().canOpenWardrobe(player, 12)) {
    OpenResult result = wardrobe.menus().openNpcWardrobe(player, 12, OpenOptions.defaults()
            .onClose(closed -> { if (closed.isOnline()) myMenu.open(closed); }));
}
```

`OpenOptions` honours the usual access rules unless you pass `access(Access.BYPASS)`, sends
the usual message when a wardrobe does not open unless you pass `silent()`, and runs
`onClose` one tick after the wardrobe closes. Every call returns an `OpenResult` saying why
it did not open, if it didn't.

Letting a business's staff dress its NPCs:

```java
wardrobe.npcs().registerAccessRule(this, (viewer, npc) -> businesses.worksFor(viewer, npc.id()));
```

Rules can only let more players in, and leave when your plugin disables. Changing an outfit
follows the menu's slot rules and renders the wearer again:

```java
ChangeResult result = wardrobe.outfits().setItem(Wearer.npc(npcId), "coat", coatItem);
```

Giving a profile a base skin, for example from your own character creator:

```java
SkinChangeResult result = wardrobe.profileSkins().set(player.getUniqueId(), "Mage", png, slim);
```

The player is rendered at once if they are playing that profile. Without SkysongStats the
profile is always `ProfileSkins.PERSONAL`.

Showing a profile's base skin on a player head:

```java
wardrobe.profileSkins().requestSignedTexture(playerId, "Mage").thenAccept(skin -> {
    PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID());
    profile.setProperty(new ProfileProperty("textures", skin.value(), skin.signature()));
    // put the profile on a PLAYER_HEAD's SkullMeta
});
```

`signedTexture` answers at once when the texture is already known (always for online players'
signed base skins). `requestSignedTexture` completes on the main thread, and fails when the
profile has no base skin, there is no MineSkin API key, or MineSkin refuses the skin.

Events, in `org.skysongdev.skysongwardrobe.api.event`:

- `WardrobeOpenEvent`: a wardrobe is about to open; cancel it to keep it closed.
- `WardrobeCloseEvent`: a wardrobe menu closed, and whether anything changed.
- `OutfitRenderedEvent`: a wearer's new skin is on, or MineSkin could not sign it.
- `ProfileSkinChangeEvent`: a profile's base skin was set or cleared, by a command, the API
  or a deleted profile (since 1.1.0).
- `ProfileSkinSignedEvent`: a profile's base skin was signed, so heads showing it can be
  refreshed (since 1.2.0).

To publish a version, push a git tag matching the API version (the first is `1.0.0`) and open
`https://jitpack.io/#Ghiojo/SkysongWardrobe` to build it. JitPack only builds public
repositories unless the account has a private plan.

## Development

Tests use JUnit and MockBukkit: `./gradlew test`.
