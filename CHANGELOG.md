# Changelog

A list of all changes made to the software in reverse chronological order.

## 4.7.2

- Added support for 26.4
- (26.1+) Fixed "Language Shuffle" effect
- (26.1+) Fixed warning about Drain effect

## 4.7.1

Fixed shader effects not clearing if you left with one active on Fabric/NeoForge 26.3+.

## 4.7.0

### Additions

- Added math problems to the Do-or-Die effect
- New timed effect **Floor Is Lava** sets the player on fire if they walk on some naturally generating blocks like grass
- New timed effect **3x3 mining** "upgrades" your 1x1 digging radius to 3x3
- New effect **Huge Explosion** destroys a large radius of blocks; off by default!
- New effect **Swap Inventories** shuffles around inventories in multiplayer
- New timed effect **One-Hit KO Mobs** allows the player to defeat mobs in one hit
- New timed effect **Invincible Mobs** prevents the player from directly harming mobs
- Backported to 1.21.1 (Fabric/NeoForge) and 23w13a_or_b (Fabric)
  - These versions have been popular in support tickets and our promotional material
    so we are restoring support for them for now.

### Changes

- Migrated from cloud command framework to native brigadier, saving considerable filesize
  - Previously this was available only for 26.1+
- (>1.16.1) Migrated from embedded cloth-config to optional YACL with more visual config options
  - Previously this was available only for 26.1+
- Further improved filesizes

### Fixes

- Fixed several issues with dependency conflicts
- Fixed adding new limits in YACL

## 4.6.3

- The resource pack for Screen effects is now downloaded from Crowd Control's servers

## 4.6.2

This update contains features exclusive to 26.3. These features are experimental, please
[report any issues](https://github.com/qixils/minecraft-crowdcontrol/issues/new/choose)!

- Re-added several Screen effects from Minecraft's old "Super Secret Shaders"
  - Thanks to the abundance of options now, some less interesting ones have been removed
- Added six brand-new Screen effects
- Most new custom Screen effects are now usable without mods by downloading a resource pack
  - Server admins can configure how it's served from the config file
- Screen effects can now stack on each other
- Re-enabled Screen effects on Paper

## 4.6.1

- Fixed issues with spawning boats and chest boats
- Re-added some Shader effects
  - No longer requires mod client
  - Unavailable for now on Paper while waiting for new API; expect this in a later patch
  - More shaders are planned in the future
- (NeoForge patch1) Added death-related Game Events

Includes fixes from 4.6.0 patches:

- (26.1+) Fixed YACL being included in the mod JARs
- (26.1+) Fixed errors when YACL isn't available
- (26.2+) Fixed bundled copy of Adventure

## 4.6.0

- Added support for 26.3
- Added Game Events for Player Died, Player Killed Mob, and Player Earned Advancement
  - With a recent Crowd Control Desktop App update, these can be hooked up to trigger different effects

## 4.5.4

- Added support for 26.2
- Added new effect _Drain Liquids_
- Updated effect registration to further avoid crashes from misbehaving mods
- Fabric/NeoForge: Fixed _Clutter Inventory_ usage with armor
- Fixed more effect exclusivity

## 4.5.3

- Gravel, Ore Vein, and Dig Hole effects no longer replace tile entities

## 4.5.2

- Paper: Added support for 26.1.1 and its new _Age Nearby Mobs_ effects
- Paper: Fixed _Take Item_ not respecting limits
- _Replace Blocks with Gravel_ no longer replaces liquids
- Fixed minor issues with the Soft Lock Observer and tweaked its default settings
- Custom Effects now respect item and entity limit settings
  - Due to limitations in the Paper mod this only works on custom effects with 1 action for now
  - On Fabric/NeoForge, stacked actions may target different random players
- Fabric/NeoForge 26.1+: More config options are available in the GUI

## 4.5.1

- Fabric/NeoForge 26.1+: Config GUI is now available when YACL is installed
- Fabric: Added support for Herdcraft/26w14a/Minecraft's April Fools

## 4.5.0

- Added new effect _Replace Air with Water_
- Fixed _Spectator Mode_ effect showing in chat twice
- Fabric: Added support for 1.16.1
- Fabric/NeoForge: Added support for 26.1
- Fabric/NeoForge 26.1+: Added new effects _Age Nearby Mobs to Babies_ and _Adults_
- Fabric/NeoForge: Fixed run-command in custom effects
- Fabric/NeoForge: Fixed armor trims being given to non-armor items in lootboxes
- Fabric/NeoForge 26.1+: Migrate config UI to YACL and made optional to reduce filesize
  - Temporarily disabled while waiting for YACL to publish a NeoForge build
- Fabric/NeoForge 26.1+: Added more options to the config UI

## 4.4.2

- Fabric: Fixed client effects being unavailable.

## 4.4.1

Fixed loading issue with NeoForge 1.21.11.

## 4.4.0

- NeoForge is once again supported
- Bumped cc4j, fixing socket reconnection issues
- Added support for LuckPerms on Paper
- Fixed inconsistent height of Dig Hole
- Fixed high default price of Summon effects autogenerated for passive mobs

## 4.3.0

- Added user-generated Custom Effects
  - Setup using examples in the config file
  - Releasing initially with NBT item/entity spawns and custom commands
  - Recommended to use Fabric; Paper may be unstable
  - NBT is Minecraft version-dependent and may break between versions

## 4.2.3

- Added support for 1.21.11
- Added new warnings to chat for connection issues
- Fixed lootbox only applying positive attributes
- Fixed lootbox giving overly high speed attributes
- Fixed more potion effects

## 4.2.2

- Added `/crowdcontrol reloadconfig` command
- Fixed durations on some timed effects
- Fixed exclusivity of potion effects
- Fabric/NeoForge: Fixed Lootbox odds to add enchants

## 4.2.1

Fixed an issue with timed effects.

## 4.2.0

- Paper/Fabric: Added support for 1.21.9/1.21.10
  - NeoForge is unsupported on new versions for now due to several breaking changes in their networking stack
- Added auto-generated custom effects
  - Initial trial run to gather ideas and feedback
  - Must be turned on in the mod's config file
  - Auto-generates custom effects for spawning modded mobs, enchants, and potions
  - Prices can be edited in the Crowd Control app after linking your account
- Buffed _Ore Vein_ effect
  - Now generates 3 veins nearby instead of 2
  - Each vein can now be slightly larger
  - Frequency of troll veins (lava, silverfish) are heavily reduced
  - Fabric/NeoForge: Now pulls from the "#c:ores" tag, allowing modded ores to spawn
- Improved Fabric/NeoForge mod compatibility with MixinExtras
- Fixed `admin-required` config setting
- Fixed `soft-lock-observer` config setting on Fabric/NeoForge 
- Removed unused config settings from examples

## 4.1.0

- Added support for 1.21.6/1.21.7/1.21.8
- Added support for 25w14craftmine
- Added _Summon Chicken Jockey_ effect
- Added _Summon Small Ant_ effect

## 4.0.5

- Fabric/NeoForge: Fixed Summon effects crashing the server

## 4.0.4

- Added `/account` and `/session` commands to manage your login and game session
- Added a warning in chat when using an outdated version
- Fixed client-only effects sometimes not showing when intended
- Fixed global-only effects sometimes showing when not intended
- Fixed config-limited effects rarely targeting less streamers than intended
- Fabric/NeoForge: Fixed _Do-or-Die_ effect statuses

## 4.0.3

- Added support for 1.21.5
- Hide join messages when player lacks `crowdcontrol.use`
- Fixed several effects executing regardless of the game being paused
- Fixed timed effects missing their duration in chat
- Fixed possible issues with socket reconnections
- Paper: Fixed _Water Bucket Clutch_ effect

## 4.0.2

- Fixes to timed effects, especially in singleplayer
- Clarify login instructions

## 4.0.1

Hotfix for Fabric

## 4.0.0

- Redesigned the mod to directly authenticate to Crowd Control and manage your session without needing the app or opened ports
- Added support for [NeoForge](https://neoforged.net/)
- Added _Curse of Vanishing_ enchantment to the item given by the _Water Bucket Clutch_ effect
- Disabled ability to spawn or kill dragons in The End (to mitigate fight corruption issues)
- Fixed various mod incompatibility issues
- Paper: Implemented workaround for issues with LuckPerms
- Paper: Fixed *Eat Chorus Fruit* teleporting you into blocks

## 3.6.2

- Fixed missing name and conditions for the _Language Shuffle_ effect
- Fixed missing name for the _Replace Water with Lava_ effect
- Paper: Fixed error handling for custom enchantments added by Spigot plugins
- Paper: Added workaround for upstream issue which broke Max Health effects

## 3.6.1

- Added new client-side effect _Language Shuffle_ which randomizes your language for 30s (requires Fabric client mod and [Language Reload](https://modrinth.com/mod/language-reload))
- Added support for sending Fabric client-side effects from Paper
- Updated the _Lootbox_ effects to prevent the inventory from being closed while it still contains items
- Paper: Fixed [experimental features](https://minecraft.wiki/w/Experiments) support on 1.21+
- [Hotfix 1] Paper: Fixed large mod file size

## 3.6.0

- Added experimental support for [Folia](https://papermc.io/software/folia). Many issues are to be expected!
- Added new effect Replace Water with Lava
- Improved state checks for various effects to prevent marking them as Successful even when they fail
- Updated the Do-or-Die effect to give better rewards even more often
- Fixed ability to Damage Players while under the effects of Invincibility or OHKO
- Fixed incredibly rare multiplayer issue where certain join orders could cause the Clear Inventory effect to randomly erroneously refund viewers
- Paper & Fabric: Fixed various Summon effects
- Paper & Sponge: Fixed Disable Jumping effect duration not being respected

## 3.5.0

- Paper & Fabric: Updated support to 1.21
- Added support for 1.20.6 on Sponge(Forge) 🥳 should also work with SF 1.21 when that releases soon™
- Updated the Clutter Inventory effect to shuffle around all items instead of just a few
- Updated the Summon Armor Stand effect to sometimes give the entity arms with random items
- Updated the Lootbox effects to give unbreakable items a little less often
- Updated the Do-or-Die effect to give better rewards more often
- Paper & Fabric: Updated the Lootbox effects to add random trims to armor
- Updated the Player Size effects to adjust more attributes (step amount, jump strength, etc)
- Fixed the Fling effect to prevent execution while in a vehicle (sorry Feinberg!)
- Fixed the Can't Move effect preventing you from respawning after death (sorry Feinberg?)
- Fixed issue where taking max health would successfully activate but refund anyway
- Fixed compatibility with new Crowd Control client update

## 3.4.2

- Added new effect for dropping a random block, like a falling anvil
- Paper & Fabric: Added new effects for increasing and decreasing the size of players and nearby mobs
- Paper: Updated various effects to use server registries for better plugin compatibility and future-proofing
- Paper: Fixed some missing entity effects
- Paper: Fixed enchant effects always refunding
- Paper & Fabric: Mobs spawned by CC ordinarily have a tag for developers denoting that they were viewer-spawned. This tag is now removed when the mob is renamed via name tag.
- Added `crowdcontrol.use.[EFFECT_ID]` permissions for server admins; see [here](Minecraft.cs) for the list of effect IDs

## 3.4.1

- Ported Fabric's new time effects to Paper
- Ported Fabric's gravity command refactor to Paper
- Fixed time effect announcements
- Fixed issue that forced all Fabric players to install the mod (it's still recommended!)

## 3.4.0

- Added support for 1.20.6 on Paper and Fabric
- Dropped support for Paper and Fabric versions prior to 1.20.6
- Added new entity summon effects (Armadillo, Bogged, Breeze)
- Added new effects for controlling the speed of the game (HyperSpeed, HyperSlowSpeed, Freeze Time)
- Added slow falling potion effect
- Added support for the upcoming Stop All Effects button in the Crowd Control app
- Added the permission node `crowdcontrol.use` for fine-grained control over where effects can be used
- Added support for binding to a specific IP address. Useful for owners of large server networks.
- Added support for pausing some more effects in singleplayer
- Added warnings for running the Paper plugin on an unsupported version
- Fixed an issue allowing sessions to be started earlier than intended
- Fixed an issue causing the global effect warning to be displayed despite the presence of a hosts value

## 3.3.6

- Added support for 1.20.4 on Paper and Fabric
- Dropped non-critical support for Fabric 1.19.2 - 1.20.2
- Added configuration options for the soft-lock resolver
- Added support for pausing some effects in singleplayer
- Fixed some rare effect visibility issues with a recent Crowd Control app update
- Fixed translations being broken by some old mappacks
- Fixed lootbox enchantments maxing out at level 1 on Fabric
- Fixed the "Clutter Inventory" effect always being marked as successful
- Marked the mod as incompatible with ExtraSounds due to https://github.com/KyoriPowered/adventure-platform-fabric/issues/115

## 3.3.5

- Added support for 1.20.2 on Paper and Fabric
- Created a [website](https://mccc.qixils.dev) to guide you through setting up the mod
- Disabled several effects from executing while "Can't Move" is active

## 3.3.4

- Added a new effect Unite Players which teleports all players to one random player
- Added a unique sound effect for Open Lucky Lootbox
- Added extra plants to the Place Flowers effect (mushrooms and fungi)
- Added `CrowdControl` to the prefix of all log messages for easier filtering
- Added new `/crowdcontrol version` command to display the version of the mod
- Added extra diagnostic information to `/crowdcontrol status`
- Changed the Bucket Clutch effect to work in the nether by using a cobweb instead of water
- Changed the Bucket Clutch effect to teleport the player even higher where possible
- Changed the Chorus Fruit effect to better match vanilla behavior
- Fixed compatibility with the latest version (2.0.2) of Crowd Control
- Fixed warnings about duplicate effects on some modpacks
- Fixed summon effects on Sponge 10+ (1.19+)
- Fixed killer rabbits spawning more than intentional on Paper servers
- Removed air from the Lootbox loot table
- Removed the legacy config options which were no longer usable
- Reduced data sent to the Crowd Control app when using large modpacks
- (Hotfix) Fixed entity effects not registering on Paper servers

## 3.3.3

- Allowed `/account link` to function once again
- Fixed the descriptions of gravity effects
- Fixed some broken metadata from other mods causing initialization to fail on Sponge 7
- Added extra fail-safes to ensure broken effects don't prevent the mod from loading
- Restored some backwards-compatibility with Crowd Control "1.0"

## 3.3.2

- Improved the reliability of the account auto-detection feature
- Further updates and fixes for Crowd Control 2.0
- Added support for 1.20.1 on Paper and Fabric

## 3.3.1

- Added an account auto-detection feature which tries to automatically link a streamer's Minecraft
  account and their Crowd Control app session to remove the need to run `/account link`. Certain
  event setups may wish to utilize the `autodetect` config option to disable this feature.
- Further updates and fixes for Crowd Control 2.0
- Increased the height of the Dig Hole effect to destroy partial blocks (i.e. slabs, stairs, etc.)
- Teleport to X Location effects are now more likely to place a glass block to stand on
- Backported the Fabric mod to 1.19.2 (experimental) and updated to 1.20 snapshots
- Fixed loading the Sponge 1.16 mod in the CurseForge client
- Updated some error messages to be more relevant

## 3.3.0

- Created a Sponge 8 implementation for SpongeForge 1.16 and SpongeVanilla 1.16+. Speedrun Minecraft
  while your chat spawns dragons and creepers on you!
- Created a Fabric implementation for 1.19.4. Play the latest modpacks alone or with your friends!
- Added new timed effect: Invincible
- Added new timed effect: One-Hit KO
- Added new timed effects for modifying gravity
- Added new client-side effects for Fabric: Inverted Controls & Inverted Mouse
- Added new client-side effects for Fabric: Screen Effects
- Added new effect: Delete Random Item (a variant of Delete Held Item which picks randomly from the
  entire inventory)
- Added the missing effects for giving and taking enchanted golden apples on Sponge 7
- "Teleport All Entities to Player" now acts as "Teleport Nearby Entities to Player" when not
  running as a global effect
- Added new conditions to Do-or-Die for crafting and jumping
- Added new items to give and take, blocks to place, etc.
- Added new entity summons for Minecraft 1.19
- Replaced the individual Fling effects with just one general Fling Randomly effect
- Add support for mods which backport features from newer versions of the game
  (i.e. if a mod adds bees to 1.12.2, the "Summon Bee" effect will become available)
- Global effects like changing the server difficulty are now hidden from the streamer's effect menu
  if the effects have not been enabled
- When global effects are available, various commands will be grayed out when they cannot be used
  (i.e. enable/disable keep inventory, set difficulty, etc.)
- Hostile enemy spawns are now greyed out when the difficulty is set to peaceful
- Added a warning in chat for when global effects are unavailable
- Global effects can now always be used on the host of a singleplayer world
- Spawned entities now feature various random attributes, including random armor for armor stands
- Cursed enchantments are less likely to be applied to items awarded by Do-or-Die and lucky
  lootboxes
- Potion effects now render as a timed effect on the Crowd Control overlay
- Repair/Damage Item effects now randomly pick from armor items as well as held items
- Damage Item now takes a fixed 20% of the item's max durability instead of 50% of its remaining
  durability
- Lootbox/Do-or-Die/etc. no longer gives unusable items on 1.19.4
- The Gravel & Ore Vein effects can now replace any non-air block instead of just stones
- "Give XYZ Potion Effect" no longer turns infinite duration effects into finite effects
- Fixed an error in the Water Bucket Clutch effect that could cause your held item to be deleted on
  Paper
- Added support for Crowd Control 2.0 (customizable effect durations, non-Twitch streamer targets,
  refactored CS, etc.)
- Added sliders to various effects (give/take health/hunger/items/etc.)
- Added more descriptions to effects
- Added a config option to hide viewer names in-game
- Added a set of config options for limiting how many items or entities can be summoned at once
- Added support for localization of the mod's messages (currently only English US is supported)
- Effect messages are now displayed to spectators and the server console
- Lots of minor bug fixes and improvements

## 3.2.5

Fixed a harmless error for Paper 1.19.3.

## 3.2.4

[java-crowd-control](https://github.com/qixils/java-crowd-control/releases) has been updated to
[v3.5.1](https://github.com/qixils/java-crowd-control/releases/tag/v3.5.1) which introduces support
for Unicode in viewer usernames.

## 3.2.3

- UUIDs listed in the `hosts` config option now count as Crowd Control administrators
- A new config option called `admin-required` has been added which restricts usage of the `/account`
  command to CC admins (defaults to `false`)
- All the "Summon Minecart with XYZ" effects have been fixed
- The plugin will now load even if errors are encountered while registering effects
- [java-crowd-control](https://github.com/qixils/java-crowd-control/releases) has been updated to
  [v3.4.0](https://github.com/qixils/java-crowd-control/releases/tag/v3.4.0) which accounts for
  breaking changes introduced by an upcoming Crowd Control update
- Fixed a harmless error for Paper 1.19.0

## 3.2.2

Added support for Paper 1.18.2.

## 3.2.1

The `/account` command is no longer case-sensitive.

## 3.2.0

- Created a Sponge 7 implementation for SpongeForge 1.12.2 and SpongeVanilla 1.12.2. Play Pixelmon
  while your chat spawns dragons and creepers on you!
- Enchantment commands now apply enchantments higher than the maximum level if the held item already
  has the maximum enchantment level.
- Enchantment commands now apply to items in the off-hand and in armor slots.
- Certain enchantments could not be applied to certain items; this has been fixed.
- Potion effect commands now increase the level of existing effects and set the duration to at least
  20 seconds.
- Fixed the Take Item commands erroneously returning `SUCCESS` responses when it changed nothing.
- Created a new Thunderstorm command to start a thunderstorm.
- Downfall command no longer has a 50% chance of starting a thunderstorm.
- Reset Experience Progress has been renamed to Reset Experience and now sets the target's XP levels
  to zero instead of clearing their progress since the last level-up. This matches the current price
  and description of the perk in Crowd Control.
- Damage Item and Repair Item will now only be marked as successful if the item's damage was
  actually altered.
- Damage Item now has a minimum value of 1% durability (or 15 usages).
- Enchantments on items in the Lootbox can now rarely be higher than the usual maximum.
- The Render Toasts command has been renamed to Annoying Pop-Ups and now opens an obnoxious animated
  inventory.
- Duration of freeze commands have been increased.
- Do-or-Die now grants the streamer a reward for completing their task which generates a random item
  similarly to the Open Lootbox command but which a much higher likelihood of receiving a "good"
  item depending on the difficulty of the completed task.
- The Chorus Fruit command no longer teleports players into blocks.
- Added a new effect: Teleport to a Nearby Structure
- Added a new effect: Teleport to a Random Biome
- Added a new effect: Open Lucky Lootbox
- Added new effects for setting the time to day or night.
- Added new effects for giving and taking items.
- Items from lootboxes now have less spammy descriptions.
- Added some secret new effects for a secret new feature :)
- Automatic detection and resolution of soft-locks (i.e. death loops) has been implemented. When the
  plugin detects that you are in a death loop, it will kill nearby hostile mobs and delete dangerous
  blocks.

## 3.1.3

Water bucket clutch command is now disabled in the nether.

## 3.1.2

The plugin's port can now be changed in the config file.

## 3.1.1

Users on certain bizarre servers were unable to run `/account` due to the plugin being unable to
obtain the user's unique ID. A workaround was added to fix this issue.

## 3.1.0

- Added support for Minecraft 1.18+.
- Removed the unusable "Remove Lightning Bolt" command.
- Added the "Place Bedrock" command.
- Added the "Give Elytra" and "Take Elytra" commands.
- Added default prices and descriptions to every effect.
- Allowed the "Dig Command" to dig larger holes and break any block.
- Prevent the enchantment commands from adding illegal enchantments to items.
- Only allow one End Portal Frame to be distributed or taken at a time via the
  "Give End Portal Frame" command.
- The duration of potion effect commands are now displayed in chat.
