# Changelog

All notable changes to this project. Follows [Semantic Versioning](https://semver.org/).

Versions are published as `evernifecore-minecraft`, `evernifecore-hytale`, `evernifecore-common`,
`evernifecore-common-relocated` and `evernifecore-common-tests` under the group
`br.com.finalcraft`.

> **About the `3.0.1-alpha.x` line.** `2.0.4.4` is the last version published to anyone. Everything
> after it is the 2.x -> 3.0 rework, and none of it was ever released: the alpha entries below are
> development milestones reconstructed from the history, not downloads. They carry a pre-release
> identifier because that is what they are - `3.0.1-alpha.1` through `3.0.1-alpha.X` all order below
> `3.0.1`, the version the whole rework converges on. `3.0.1-alpha.68` and older have no tags and no
> artifacts; from `3.0.1-alpha.69` on, each entry is a GitHub pre-release with its jars. The build still
> reads `3.0.1` out of the version catalog. Finished work collects under `[Unreleased]` until it is given a version.

## [Unreleased]

### Added

#### Player state

- **`ECPlayerChangedWorldEvent`, on both platforms**: fired once a logged-in player is in another world, with
  `getFromWorld()` / `getToWorld()` (world names). Bukkit posts it from `PlayerChangedWorldEvent`; Hytale, which has no
  such event, from the `PlayerReadyEvent` of a world other than the player's last one (the session's first world is the
  login and fires nothing).
- **A held inventory drops nothing on death, on both platforms**: while any holder holds `HeldPlayerState.INVENTORY`, the
  core clears the Bukkit death drops (`PlayerDeathEvent`, `LOWEST`) and turns off Hytale's item loss on the
  `DeathComponent` (the inventory stays on the player). Release gives the inventory back, so a drop was a second copy; a
  holder no longer clears drops itself. `HeldPlayerState.isHeld(player, slot)` asks without creating state.

#### Placeholders

- **`PlaceholderArgs.bareWordsAs(idKey, flags...)`**: a bare word naming a flag reads as `flag=true`, any other as a
  value of `idKey`, ahead of the values written for it (`[master_ball]` equals `[name=master_ball]`, cache key included).
  An id spelled like a flag is written explicitly (`species=shiny`). `bareWordsAsTrue` still refuses a stray word.

#### Rewards

- **A reward effect whose type nobody registered is warned about**: the effect still reads pending (a plugin that
  registers the type later resolves it, silently), and if it is still pending once every plugin has enabled - on a
  reload, at the next tick - the plugin that read the table logs one warning naming the type, the step and the way out
  (fix the name, or load the plugin that registers it), instead of the step only failing when paid.

#### Test kit

- **`ActionWorld.recordProvenanceInMemory()` is public** (test kit): a plugin's own test world over a `LogicWorld` puts the
  provenance record on a fresh in-memory storage with one call, and clears it with `ProvenanceTracker.useStorage(null)`.

### Changed

#### Conformance kit

- **`evernifecore-conformance-common` is published to `maven.petrus.dev/public` too**, beside Maven Local, as
  `evernifecore-api-contracts` is: a plugin built off this machine can embed the runner of its own check-up.

#### Test kit

- **`LogicWorld.close()` unregisters its plugin's booster sources and domains** (test kit) itself, beside the managers it
  already closes, so the next world may declare the same domain ids.

### Fixed

#### Config

- **The broken-YAML warning says what the disk holds**: EveryConfig copies the file to `<name>.bak` (it never moved it)
  and keeps a `.bak` at least as new, and the file stays as it was until a save writes the defaults over it. The
  warning now says which: a copy is in the `.bak`, the `.bak` already there is not a copy, or no copy could be written.

#### Test kit

- **`GroupWorld.quit/login` post a `PlayerData` bound to the player** (test kit), as the platform does: the loaded one
  through the `PlayerController` when a PlayerData layer is booted (`handleLogin` / `handlePlayerQuit`), a fresh one
  otherwise. A `HeldPlayerState` slot held at the quit is now given back (or kept by `keepFor`) instead of dropped.

## [3.0.1-alpha.72] - 2026-11-15

Every rule a plugin owns now lives with that plugin. Notifications, waypoints, regions, provenance, cooldowns, boosters,
commands, provider slots and every registry (extra inventories, inv items, item parts, quest checks, dynamic command links)
take their owner, read that plugin's own `config.yml` blocks and leave when it does; the core's texts speak the language of
the plugin whose feature runs them. Rewards gain tables, scenes and phases; deliveries carry icons and survive what a full
inventory could not take. On Bukkit, a plugin that runs its own shutdown no longer loses its pending regions, groups and
quests on a stop. Builds on EveryDatabase 1.5.2, EveryConfig 1.4.4 and Hytale Server 0.7.6.

### Added

#### Plugin config blocks

- **Config blocks a plugin keeps in its own `config.yml`** (`config.plugin`): `NotifySettings` (`notify`), `WaypointSettings`
  (`waypoints`), `RegionSettings` (`regions`), `ProvenanceSettings` (`provenance`), `CooldownSettings` (`cooldowns`) and
  `BoosterSettings` (`boosters`), each with its keys, comments and defaults (times as `FCTimeFrame`, `10s`). A plugin binds
  one as a field of its settings bean under `@Key(X.SECTION)` and may extend it with keys of its own; never a file per
  block. Each is read by its subsystem (`BoosterDomain.Builder.permission`, `NotifyProfile.register`,
  `WaypointProfile.register`, `RegionManager.of`, `ProvenanceTracker.open`, `CooldownRetention.configure`).
- **`BoosterDomain.Builder.permission(prefix, BoosterSettings)`** reads the domain's factors from the `boosters` block
  (`boosters.domains.<name>.permission-factors`); no entry or an empty list leaves the domain with no permission booster.
  A plugin that kept its own factors key reads them from that block instead.

#### Placeholders

- **`PlaceholderArgs.bareWordsAsTrue(flags...)`**: a copy where a bare word naming a flag reads as `flag=true`
  (`[shiny]` equals `[shiny=true]`, cache key included); a bare word that is none of the flags is refused with the list.
- **Manipulators can be listed**: `addManipulator(template, description, parser)` (both overloads),
  `RegexReplacer.describeManipulators()` (template -> description, registration order),
  `ManipulatedParser.getDescription()` and `Manipulator.bareForm()` (`battle_win_[filters?]` -> `battle_win`, null
  when a gap or a mandatory block has no bare form).

#### Regions

- **`destroy-dropped-items`** (core flag, `ITEM_DROP`): an item a player drops in the region leaves the hand and never
  enters the world; `deny-item-drop` still wins and keeps the item with the dropper, and `only`/`except` narrow it to
  some items. The flag marks the drop (`ItemContext.isItemDestroyed()`). Bukkit does all of it at `LOW`: it posts
  `DropActionEvent.Post` with the real item, empties the entity to AIR and cancels `PlayerDropItemEvent`. So a plugin at
  `NORMAL` or later reads a cancelled drop of AIR and can no longer save the item; one that cancels at `LOWEST` still
  keeps it with the player; one that uncancels gets no second `Post`; a Forge mod's `ItemTossEvent` does not fire for it.
  Hytale cancels the `DropItemEvent.Drop` of a `PlayerRequest`, once the stack has left the inventory; a `Drop` with no
  request (an NPC, a command, a full inventory's overflow, a creative throw from the palette) lands and still posts its `Post`.
- **`owner-only-pickup`** (core flag; `ITEM_DROP`, `ITEM_PICKUP` and the new `ITEM_HOPPER_PICKUP`): an item dropped in the
  region can be picked up there only by whoever dropped it, and no hopper or hopper minecart pulls it; `only`/`except`
  narrow it to some items, and it rules where the item lies now. The drop marks the owner (`ItemContext.getItemOwner()`),
  which Bukkit keeps in memory, so a restart or a chunk unload frees the item. Piles of different owners do not merge
  (`ItemMergeEvent`, 1.8+; on 1.7.10 the server merges them with no event). Bukkit only: Hytale hands a walked-over item
  straight to the player with no event to deny it on. `Flag.getRequiredSources()` names the sources a flag cannot work
  without. 63 core flags.
- **`Region.clearItems()` / `clearItems(Predicate<GroundItem>)`**: removes the items lying on the ground inside the
  region's shape on the world's thread - with the filter, only those it accepts; the rest stay - and completes with an
  `ItemClearance`: every `GroundItem` removed (`TypeKey`, amount, `ItemSpec` carrying the native stack, position,
  entity id) plus `getEntityCount()` and `getUnitCount()`. Backed by the new
  `ITerrainAccess.removeItems(world, shape, filter)` (Bukkit and Hytale; `TestTerrain` takes the entities named
  `TestTerrain.ITEM` and the stacks of `TestTerrain.spawnItem`).
- **`Region.removeTemporaryFlag(flag)`** (and `Group.removeTemporaryFlag`, `FlagStore.removeTemporary`): drops only the
  temporary value set with a `Duration`, so the permanent value underneath reads again; `removeFlag` still drops both.
  `removePermanentFlag(flag)` (`Region`, `Group`, `FlagStore.removePermanent`) is the other way round: the temporary value
  keeps reading until it expires, and nothing does afterwards.

#### Player state

- **A quit policy per holder of `HeldPlayerState`**: `HoldOptions.memory()|persistent().onQuit(QuitPolicy.giveBack()|keepFor(d)|delegate())`.
  `keepFor` leaves the slot on the player, saved with them: reconnecting in time finds it still held, and past the window
  `HeldStateQuitEvent.Expired` is posted and the next join gives their own back. `delegate` posts `HeldStateQuitEvent.Delegated` with the
  snapshot and a writable player; no answer gives back. With two holders the slot stays while one keeps it.
  `HeldPlayerState.releaseAway(uuid, slot, holder)` is for the arena that ends during the window.
- **`IPlayerStateAccess.runWhenWritable(player, task)`**: for a platform that announces the login ahead of the entity;
  `TestPlayerState.withEntityLate()` / `entityArrived()` play it in a test.

- **`IPlayerStateAccess.Capability.INVENTORY`** and the `HeldPlayerState.INVENTORY` slot: a plugin holds a player's whole
  inventory aside (a duel kit, an arena), and the last holder to let go gives the own one back - on the release, on the
  quit, or with `persistent` on the next join after a server stop. `getInventory(player)` / `setInventory(player, text)`
  read and write it as the platform's own encoding (the JSON of its `FCPlayerInventory`, extra inventories included); the
  empty string is an empty inventory. Bukkit and Hytale have it.

#### Menus and shops

- **An offer draws its own icon**: `Offer.Builder.icon(ItemSpec)` replaces the goods' item, and
  `icon(Function<FPlayer, ItemSpec>)` asks each viewer at every redraw (a party slot drawn as the Pokemon in it; a null
  answer falls back to the fixed icon, then the goods'). Read back with `Offer.getIcon()`/`getIcon(viewer)`/`hasViewerIcon()`.
  It draws on `offer(id, slot, ...)` buttons, in the paged `offers(...)` list and on the confirmation; an `Icon` passed to
  `offer(id, slots, icon, ...)` still wins. An effect offer with a per-viewer icon no longer needs a button `Icon`.

#### Screens

- **A pending delivery can carry an icon**: `DeliveryIcon.of(Theme)` (`QUEST`, `MONEY`, `ITEM`, `COMMAND`, `AUCTION`,
  `REWARD`) or `DeliveryIcon.of(ItemSpec)` (id, amount and data value kept), stored with the `Delivery`
  (`getIcon()`). The deliveries screen draws a theme with the `THEME_<NAME>` icon of `guis/DeliveriesLayout.yml` (placed
  nowhere, a Minecraft item with a Hytale candidate, the server swaps the item) and an own item as it is, both under
  the entry's text; a delivery without an icon - every one kept before - still draws the entry's chest.
- **`Icon.itemFor(Function<FPlayer, ItemSpec>)`**: the item each viewer sees in place of the icon's own, asked at every
  render (null answer = the icon's own item); text, placeholders and data lines still apply over it.
- **`RankingRequest.icon(Function<RankedEntry<?>, ItemSpec>)`**: each ranking entry drawn as the item it answers (a
  player's head, the ranked thing's own item) under the layout's `ENTRY` text; a null answer keeps the layout's item.
- **An editable area is read and written with its screen open**: `StorageView.of(view, binding)` (Bukkit) is the area
  of an open chest, `getItem(index)` reads what the window shows and `setItem(index, item)` writes the window and the
  store together, asked and told as a `PLUGIN` change (`false` when the store refuses). A button processes the area
  without closing the screen; writing the store alone is still undone by the next read-back.

#### Deliveries

- **`give-item` says where what does not fit goes**: `overflow: pending` (the default, a delivery claimed later),
  `overflow: ground` (dropped at the player's feet; a player who is not online gets it pending) or any delivery
  destination's id - a plugin registers its own `DeliveryDestination` and decides in code with the context (player,
  caller, the item that did not fit); what it hands back waits pending. An `overflow:` nobody registered is refused on
  load with the registered ids. The new `evernifecore:ground` destination is the core's, and `to: ground` sends a whole
  item to the floor. `InventoryDestination.drop(player, item)` is new: each platform drops a full stack at a time on the
  player's thread and answers false for a player who is not online. `DeliveryDestinations.getIds()` lists the ids.

#### Testing

- **`TestInventory.drop` records what lands at a player's feet** (`getDropped(player)`), refusing an offline player.
- **`LogicWorld.deliveries()` called before any player is refused** with what to call first, instead of the platform's
  `getOnlinePlayers` refusal from deep inside the PlayerData boot.
- **A broadcast is observable in tests**: `Platforms.neutralChatAdapter()` broadcasts to the online players and the new
  `TestPlatform.getBroadcastConsole()` instead of nobody, and `TestLocaleMessage.broadcast()` sends to that audience
  instead of throwing.
- **`Locales.retext(plugin, key, lang, text)`**: gives a registered locale message another text in one language, as an
  admin edit of the lang file would, until the returned `Retext` closes. `ScreenWorld` now loads the core locale
  messages its core screens draw.
- **`PlayerDouble` closes as a server does**: the close event fires while the window is still the open one, and
  `getInventoryResyncs()` counts the inventory resends made with no window open - the only ones a 1.7.10 client applies.

#### Rewards

- **`RewardScene` and `RewardOccasion`** (`logic.reward`): a plugin declares an occasion in code (id, the marks a
  participant may carry, the `{variables}` its texts read) and describes each payment as a scene under it -
  participants (uuid, name, contribution, marks) plus the variables (`{stage}` = 5). `RewardContext.Builder.scene(scene)`
  makes the participants the candidates of the payment, members of no owner included; a mark or variable the occasion
  does not declare is refused when the scene is built. `RewardRule.parse(plugin, occasion, node)` refuses a `{variable}`
  the occasion does not give (its own, `{player}`, `{player-uuid}`, `{owner}`, `{caller}`, any registered variable),
  listing the accepted ones.
- **The `mark`, `any-of` and `not` eligibilities**: `{type: mark, mark: alive}` takes the scene's participants carrying
  that mark; read under an occasion it refuses a mark the occasion does not declare (listing the declared), read with no
  occasion (a quest) it is refused. `{type: any-of, of: [...]}` accepts whoever one of the list accepts and
  `{type: not, of: {...}}` turns one around; both nest any eligibility and serve any rule, a quest's included.
  `Eligibility.mark/anyOf/not` build them in code.
- **`once: true` on a reward rule**: its effects apply one time, on the main thread, from the console, with the
  reward's attributes and the scene's variables (`{stage}`) and no member - with no participant too. With
  `eligibility`, `distribution`, `absent`, `leaver` or `joiner` it is refused on load, saying why, and
  `RewardRule.Builder.build()` refuses it with an eligibility, distribution, absence or membership set, with the same
  message. Its receipt step has no line, and it writes one `REWARD_PAID` audit line.
- **`name:` on a reward rule** (`RewardRule.getName()`): written in the `REWARD_PAID` audit line of its payments.
- **A `target` other than `self` in a reward rule logs a warning** on the caller's log, naming the step by its index
  and name: the effect reaches its targets once for every member paid.
- **`RewardTable` and `RewardReceipt`**: a reward is an ordered list of steps (`RewardRule`s);
  `RewardTable.parse(plugin, occasion, node)` reads it, `pay(ctx)` pays the steps one after the other and completes with
  a `RewardReceipt` (per step: index, name, and per member its share, amount and status `ONLINE`, `DELIVERED`, `LOST` or
  `REDISTRIBUTED`), and `preview(ctx)` answers the same receipt applying nothing - no effect, delivery,
  `RewardPaidEvent` or audit line. A step that asks for a group role on an owner that is not a group refuses the whole
  table before anything is paid. It is the one way to pay: `Rewards.pay(rule, ctx)` is internal now, and a single rule
  pays as `RewardTable.of(Collections.singletonList(rule))`.
- **`PhasedRewardTable`**: a table per phase of an occasion, keyed `5`, `4-10`, `10+`, `every 5` or `default`; the most
  specific key wins (exact, the narrowest range, the highest `N+`, the largest `every N`, `default`), and two keys of
  one kind that take a common phase without nesting (`4-10` and `8-12`) are refused on load, naming both and the phase.
- **`{amount}`, `{base-amount}` and `{share}`** in every effect of a member's payment: what the step's effects with an
  amount give that member (`Effect.getAmount`, answered by `money`) after and before boosters, and its part of the step,
  0-1. Every occasion accepts them.
- **`RewardContext.Builder.boostedBy(BoosterDomain...)`**: a reward paid with it multiplies each member's amount by
  their multiplier of those domains (two domains multiply together), resolved once per member and step when the receipt
  is settled and frozen on its line (`RewardReceipt.Line.getBaseAmount()`, `getMultiplier()`, `getAmount()` = base x
  multiplier). The `money` effect pays exactly that `{amount}` - it reads the frozen multiplier
  (`Rewards.MULTIPLIER_ATTRIBUTE`), never a booster - and an offline member's pending delivery keeps it, so the login
  pays the number of the payment even after the booster ended. Without `boostedBy` nothing multiplies, and `money`
  outside a reward never does.
- **`RewardOccasion.Builder.phase(...)` and `sample(...)`**: what the occasion's phases count (`stage`, `wave`,
  `position`) and a sample scene, built and checked with the occasion.
- **`RewardCommandNode`** (`logic.reward.command`): the reward verbs a plugin mounts under its own command,
  `new RewardCommandNode(plugin, permissionBase).occasion(occasion, () -> config.getNode(...))`. `export` writes
  `<plugin data folder>/export/rewards.json` (`format` 1): every registered effect, condition and variable, each reward
  piece under its role, the effect modifiers with their accepted values, and the node's occasions with their sample
  scene and current config - the reward editor's input. `simulate <occasion> <phase>` prints the receipt of that phase's
  `preview` on the occasion's sample, applying nothing. The core mounts it nowhere. `occasion(occasion, rewards,
  domains...)` names the booster domains the plugin pays the occasion with: `simulate` prints each line as
  `500 × 2.5 = 1250` (`{base-amount}` × multiplier = `{amount}`), and the export lists the plugin's `domains` (id,
  join, permission prefix and factors), each occasion's `boosted-by` and `base-amount` among `always-accepted`
  (still `format` 1: only fields were added).
- **`TypeDescriptor.Builder.category(...)`**: the part of its kind a type plays; every core reward piece declares its
  role (`eligibility`, `distribution`, `absence`, `moment`, `membership`), and a plugin's piece should too. The types
  reference shows it. `TypeReference.toJson(registry, descriptor)` / `toJson(param)` describe a type as data, and
  `EffectModifiers.getParams()` the keys every effect takes.

#### Threading

- **A `join()` or `get()` that blocks the server thread on a core future logs a warning**: once the wait ends, one WARN
  line names the frame that called it and the milliseconds the server stood still, and says how to leave it
  (`thenAccept` + `ECScheduler.onMainThread`). An already complete future, or a wait on any other thread, logs nothing.
  One line per calling frame per 60 s; the next one counts the waits in between. Watched: what `PlayerController` and
  `PlayerData` hand out (sections, account sections, lookups, logins, saves), `ECScheduler.supplyAsyncFuture` /
  `runAsyncFuture`, and what derives from them (`thenApply`, `thenCompose`, ...). The return types stay
  `CompletableFuture`. `BlockingJoinWarning.watch(future)` / `newFuture()` give the same to any future.
- **`ECScheduler.MainThread.isServerThread()`** (a new method every main thread implements) and
  `ECScheduler.isServerThread()`: whether the calling thread is one the server ticks on - Bukkit's server thread, or on
  Hytale the core's main thread or any world's thread. In tests, with `mainThreadInline()`, the thread that built the
  `ECoreTestWorld` plays it.

### Changed

#### Hytale

- **`ItemDataPart.registerType` is private** on Hytale: the parts the class ships with are the whole set; no plugin
  registered one.

#### Items

- **Extra inventories, inv items and item parts have an owner** (breaking): `ExtraInvManager.registerFactory(owner, factory)`
  (Bukkit and Hytale), `InvItemManager.register(owner, invItem)` and `ItemEngine.register(owner, registration)`. Each leaves
  when its plugin does (`IPlatform.releasePluginRegistrations`), with no call from the plugin. A second plugin registering
  an extra inventory id, or an inv item id or material, that another one holds gets an `IllegalStateException` naming both;
  the same plugin registering again (a reload) replaces its own. `InvItemManager.INVITEM_MAP`/`INVITEM_ID_MAP` are private
  now - read through `InvItemManager.of(...)`. The parts the `ItemEngine` ships with have no owner and never leave
  (`RegisteredPart.getOwner()` is null for them).

#### Notifications

- **A notification has an owner, and each plugin declares its own chains and durations.** `Notification.of(owner, kind)`
  replaces `Notification.of(kind)`; the id is scoped to the owner, so two plugins showing the same id get two boss bars,
  and `Notifier.clear(player, owner, id)` (was `clear(player, id)`) never drops another plugin's. A plugin hands its
  `NotifySettings` block to `NotifyProfile.register(owner, settings)` at enable; registering again on reload replaces
  it, and what is already on screen keeps the duration it was shown with. A plugin that registers none, the core
  included, takes the built-in chains. A chain naming an unknown channel, or a key that is no kind, fails the
  `register` naming the key. The core's `Settings.Notify.*` keys are gone (`ECSettings.getNotifyChain`,
  `getNotifyDuration`, `loadNotifySettings`). The default quest presenter's
  ids lost their `quest-` prefix (`progress:<quest>`, `tracked:<quest>`, ...); `NotifyChannel.clear` gets the handle.

#### Waypoints

- **Each plugin declares the channels and the particle path length of its waypoints.** A plugin hands its
  `WaypointSettings` block to `WaypointProfile.register(owner, settings)` at enable; a waypoint that sets no channels
  takes the profile of the plugin its `WaypointId` names, and one that registers none, the core included, takes the
  built-in `compass` + `particle-path` and 16 points. Registering again on reload replaces it; it leaves with the plugin.
  A channel nobody registered fails the `register` naming the key. `Waypoint.Builder.particlePathLength(n)` sets the
  length on one waypoint, and `ParticlePathWaypointChannel` reads it from the waypoint. The core's
  `Settings.Waypoint.channels` and `Settings.Waypoint.particle-path-length` are gone (`ECSettings.WAYPOINT_CHANNELS`,
  `WAYPOINT_PARTICLE_PATH_LENGTH`). `Settings.Waypoint.refresh-ticks` stays.

#### Provenance

- **One provenance record, in EverNifeCore's storage, open only while a plugin asks.** `ProvenanceTracker.open(owner,
  ProvenanceSettings)` replaces `open(owner, storage)`: it gives the plugin its access to the one record, opening the record
  (on the core's backend) when nobody had it open; opening again replaces the settings, and `closeOwnedBy` (run when the
  plugin leaves) closes its recordings, the last one closing the record and its subscriptions. The record keeps a placed
  block for the longest `retention.player-placed` among the plugins open (`ProvenanceTracker.getRetention()`); when that
  plugin leaves, older blocks read as natural on their next read. `isOpen()` tells whether anyone has it open, and a
  plugin that wants history from boot calls `record()` in its enable. `openShared`/`closeShared`, the core's
  `Provenance.shared`, `Provenance.always` and `Provenance.retention.player-placed` (`ECSettings.PROVENANCE_*`,
  `loadProvenanceSettings`) and `ProvenanceSettings.recordFromBoot` (`record-from-boot`) are gone. A `QuestEngine` with an
  origin test opens the record itself (the owner's settings when it opened one, else the built-in ones), so an engine
  without storage takes origin tests too. `ActionWorld.provenance(settings)` is new in the test engine, which keeps the
  record in memory.

#### Cooldowns

- **Every cooldown has an owner.** `Cooldown.of(owner, id)`, `Cooldown.network(owner, id)`, `Cooldown.of(owner, uuid, id[,
  policy])`, `Cooldown.network(owner, uuid, id[, policy])` and `IPlayerData.getCooldown(owner, id[, policy])` /
  `getNetworkCooldown(owner, id[, policy])` replace the forms without one: the counter is stored as `<Plugin>#<id>`
  (`Cooldowns.keyOf`), so two plugins with the same id count apart. A plugin passes its own `ECPluginData`; a server-wide
  counter of nobody in particular names the core (`EverNifeCore.getEcPluginData()`). `Cooldowns.resolve` stores under the
  same key. `Cooldown.inMemory(id)` keeps no owner (nothing else can reach it).
- **A plugin's server cooldowns live in its own folder**, `plugins/<Plugin>/Cooldowns.yml`, opened on its first cooldown and
  dropped when it leaves; `ConfigManager.getCooldowns()`, `reloadCooldownConfig()` and `Cooldowns.loadServerFile()` are gone
  (`Cooldowns.reloadServerFiles()`).
- **Cooldown retention per plugin**: `CooldownRetention.configure(owner, CooldownSettings)` applies the plugin's
  `cooldowns.retention-days` and `retention-overrides` to its own counters only; `Settings.Cooldown.RETENTION_DAYS` stays the
  server's default (`CooldownRetention.setDefaultDays`) and `Settings.Cooldown.RETENTION_OVERRIDES` is gone.
- **The legacy PlayerData import drops the 2.x `Cooldown:` block** (`PlayerCooldownsLocal.fromLegacyYaml` is gone): the
  key is reported as `DISCARDED` and no longer holds the file back from the archive; no cooldown is carried over.
- **`/eccooldown` names a cooldown by its full key** `<Plugin>#<id>` (`reset`, `resetplayer`, `set`, `setplayer`), completing
  the plugin part; an unknown plugin is refused with the list of loaded ones.

#### Boosters

- **A booster boosts a `BoosterDomain`, one gain of one plugin declared in code**:
  `BoosterDomain.of(plugin, "win").join(BoosterJoin.sumBonus().cap(3)).permission("duels.booster.win", 2, 4).register()`,
  id `<plugin>:<name>` (lowercase), gone with its plugin; registering the same id twice is refused. `Boosters.findDomain(id)` and
  `Boosters.getDomains(plugin)` find them. `domain.resolve(ctx)` joins its boosters; `domain.resolve(uuid)` answers an offline
  player with the boosters a `BoosterManager` granted and the permission booster their permissions in memory hold. `Booster.on(BoosterDomain)`
  replaces `Booster.on(String)`, `BoosterSource.boostersFor` receives the domain, `BoosterResult.getDomain()` replaces
  `getVariableId()`, and `Boosters.declareJoin`/`getJoin`/`resolve(ctx, id)` gave way to the domain's builder and `resolve`.
- **No booster crosses plugins**: the global permission `vip.booster.<gain>.<factor>` is gone; a domain that declares
  `permission(prefix, factors...)` is boosted by `<prefix>.<factor>` (`duels.booster.win.2` or `.2.0`) for the factors
  the plugin listed there (a prefix with none is refused by `register()`; a plugin that wants them configurable reads its
  own config). The core keeps no booster key in its `config.yml`: `Boosters.permission-factors` and `Boosters.join`
  are gone (with `ECSettings.loadBoosterSettings`), and the join is the one the domain's `join(...)` declares - a plugin
  that wants it configurable reads its own config and passes it.
- **`BoosterResult.applyToCount(base, CountRounding)`** boosts a count: `FLOOR`, `ROUND` (half up) or `CHANCE` (the
  fraction is the chance of one more; an overload takes the random source). `apply(BigDecimal)` boosts an amount.
- **The `money` effect never resolves a booster** and lost its `boosted` param: it
  multiplies only inside a reward paid with `boostedBy`, by the multiplier the receipt froze. `ExecutionContext.getMultiplier`, `Multipliers` and
  `MultiplierProvider` are gone - a rank bonus is a `BoosterSource`.
- **A shop sale is boosted only by the domains its offer names**: `Offer.Builder.boostedBy(BoosterDomain...)` (their
  multipliers multiply; none by default, a BUY refuses it), instead of every price line by its currency's boosters.
- The `boosters` region flag names a domain (`on=duels:win factor=1.5`); an entry that is not `<plugin>:<domain>` is
  refused, one naming an undeclared domain boosts nothing. A `Booster` in a config writes `on: <plugin>:<domain>`.
- **`BoosterCommandNode(plugin[, permissionBase])`**, mounted by a plugin under its own command (the core mounts it
  nowhere): `give <player> <domain> <factor> <duration>` (`2`/`x2` multiplies, `+0.5`/`+50%` a bonus) grants through the
  plugin's `BoosterManager`, which audits it; `list [player]`, `revoke <id>` and `explain <player> <domain>` (the
  multiplier, each parcel and what could not be read). `<player>` is a `PlayerData` (any player the server has seen,
  completed offline too); `<domain>` is one of the plugin's own, whole or short (`win`), and completes both ways;
  every argument describes itself on the help line. `<base>.<verb>` per verb.
- **A permission booster counts for an offline player** without blocking the server thread: `IPlatform.getOfflinePermissions()`
  (`IOfflinePermissions`: `isSupported`, `isLoaded`, `load`, `holds`) reads LuckPerms' in-memory users on Bukkit (none
  without LuckPerms) and the permissions module on Hytale. A boosted reward step loads its offline candidates first
  (`Boosters.loadPermissions(domains, players)`, on LuckPerms' threads) and, when it had to load one, settles back on the
  main thread; `BoosterResult.getUnread()`, and the `! not read` line of `explain()`, say when a source could not read
  them. `BoosterSource.getUnreadReason` is the hook. A source's `UnsupportedOperationException` (a platform refusing
  the call) now reaches the caller of `resolve`; any other failure is still logged and skipped. `common-tests` adds
  `Platforms.offlinePermissions()` / `TestOfflinePermissions`, `Platforms.mainThreadQueued()` (a main-thread task asked
  off the test thread waits for `TestPlatform.runQueuedMainThreadTasks()`) and the conformance check.

#### Screens

- **`LayoutDiff` returns data and `/ecore screen diff` says it in the core's language**: `Entry.getDetail()` is
  `getOrigin()`, `getStateCount()`, `getLanguages()` and `getPermission()`; `getWarnings()` is `getUnreadableSlots()` and
  `getSlotDisputes()`, which names a group as `[group]`.
- **The ranking marks the viewer's row with a core locale message**: the `{marker}` of `RankingLayout.ENTRY` was a fixed
  green arrow; it is now `RankingScreen.SELF_MARKER` (en_US, pt_BR, same arrow by default), in the viewer's language and
  editable in the core's language file.
- **The confirmation's display item sits where `ConfirmLayout.DISPLAY` says**: it was placed at the computed centre;
  `DISPLAY` (slot 13, the same centre on the 3-row default, written into an existing `ConfirmLayout.yml` by itself)
  now holds the place, drawn only when the request has a display item, and a name or lore written on it replaces the
  item's. A child layout with more rows now finds it at slot 13 too, until its file moves it.

- **`/ecore screen` speaks the core locale**: `CoreScreenCommands` moved to en_US and pt_BR messages and joined the boot's
  list; `LayoutDiff`'s own details and warnings stay as the diff writes them.

- **A prompt's refusal without a reason and the colours of a `Choice` live in the core's language file**:
  `PromptRegistry.REFUSED_WITHOUT_REASON`, `Choice.ENABLED_NAME_COLOUR`, `DISABLED_NAME_COLOUR` and `COST_LINE`
  (`${costs}`), with the same green, grey and grey by default. `ScreenWorld` and `BukkitScreenWorld` load them.

#### Logic

- **A reward payment's context carries what the payment knows**: every effect of `Rewards.pay` and the `condition`
  eligibility read the `RewardContext`'s attributes and, under a scene, its variables and the participant's name as
  `{player}` (it wins over the last name the server saw). The `condition` eligibility used to test an empty context.
- **`compare` reads a variable the executor wrote** (a scene's `stage`) before a registered one, as a resolved text
  already did; the written text compares as a number, true/false or text.
- **`offline: run|skip|on-login` is a modifier of every effect** (`EffectModifiers.getOffline()`), no longer a parameter
  of `command`: for a player owner with no player online, `skip` audits `EFFECT_SKIPPED` and `on-login` keeps the effect
  as a delivery for the next login, whatever its type (a `message` too); `run`, or nothing written, applies it as
  before. A `command` reads the same: without `offline` it runs now from the console, or waits under `as: player`;
  `offline: run` with `as: player` is still refused on load. `ExecutionContext.getVariables()` lists what the executor wrote.

- **The texts of `/ecore logic trace|audit`, of `AuditCommandNode` and of `/ecore group` are in the core's language file**,
  each line of an audit page included (`AuditCommandNode.LINE`). The public `AuditCommandNode.line(entry)` is gone: the page
  draws that message.

#### Regions

- **Each plugin's regions run on its own `RegionSettings`** (the `regions:` section of its `config.yml`):
  `RegionManager.of(owner, storage, settings)` / `of(owner, settings)`; opening again with settings (a reload) or
  `setSettings` replaces them, `getSettings()` reads them, and the plain `of` forms run on the built-in ones. A region
  whose own manager lists its world in `disabled-worlds` gives no value to any lookup (`decide`, `resolve`, `explain`,
  session flags, `ProtectionAll`) while another plugin's region in that world still decides; it keeps existing and
  answering `at`/`in`/`by*` (`RegionLookup.enforced(regions)` is the cut, `RegionManager.isActiveIn(world)` the test).
  A platform listener skips a world only when every open manager disabled it (`RegionManager.isDisabledEverywhere`).
  `SettingsFilePolicy.FOLLOW_SERVER` became `FOLLOW_OWNER`: a core flag follows the core's
  `Regions.generate-global-settings-configuration-files`, a plugin's flag follows `regions.flag-settings-files` of its
  manager (off with no manager), and `setSettings` reloads that plugin's flags (`FlagRegistry.reloadSettingsOf(owner)`;
  the core's reload no longer reloads every plugin's flags). The `view` verb of `RegionCommandNode` lasts the manager's
  `view-time`, and what a `SelectionSpec` leaves unset comes from its `selection.live-preview`/`selection.idle-time`
  (`SelectionSpec.withDefaults(selection)`, `withShapeType(type)`; with neither, the built-in `false`/`5m`). The core's
  `Regions.disabled-worlds`, `Regions.visualizer.view-time` and `Regions.selection.*` are gone (`ECSettings.REGIONS_DISABLED_WORLDS`,
  `REGIONS_VISUALIZER_VIEW_TIME`, `REGIONS_SELECTION_LIVE_PREVIEW`, `REGIONS_SELECTION_IDLE_TIME`), and so is the
  dropping of `Regions` keys named for a unit. A plugin
  author binds a `RegionSettings` (or a subclass) in its settings bean and passes it to `RegionManager.of`.
- **The time left in the region and group commands reads from the locale** (`CoreRegionCommands.REMAINING`, `${time} left`);
  `CoreRegionCommands.remaining` now takes the viewer.
- **A flag the platform cannot serve is silent and out of sight** (`FlagRegistry.isSupported`, derived from what the
  platform declared: no source it needs is raised, one of `getRequiredSources()` is not, a capability is missing, or it
  refines another flag only for actors never classified). It logs nothing at boot, leaves the completions and the flag
  listings of `/ecore region`, `RegionCommandNode` and the group verbs, which refuse its name, and nothing asks it nor
  keeps a listener for it; a value set by API is kept and does nothing. `describeWithoutEffect` became
  `describePartialEffect`: only a flag acting in part still logs a line. `getBySource` answers with supported flags;
  `getSupported()`, `findSupported(text)` and `supportedOf(values)` are new.

- **`glow-members` and `share-xp` follow the same rule**: where nothing glows (no `IGroupGlowProvider`, Hytale, Bukkit
  before 1.9) or no `XP_GAIN` is raised (Hytale) each one is not supported, so it logs nothing, leaves the group listings
  and the verbs refuse its name; the marker `(glow-members: unsupported on this platform)` of `/ecore group` went with it.
  `Flag.isAvailableOnPlatform()` is new: the answer of a flag that no source or capability describes.

#### Deliveries

- **A `command` for an offline player runs now by default**: it no longer follows the `pending` destination of
  `Absence.deliver`, but its own `offline: run | skip | on-login`. `run` (the default) runs from the console with the last
  name the server saw, and audits `EFFECT_FAILED` instead of running a literal `{player}` when none is known; `skip`
  audits the new `AuditKind.EFFECT_SKIPPED`; `on-login` waits as a delivery and resolves `{player}` at the claim.
  `as: player` without `offline` waits; `offline: run` with `as: player` is refused on load. A context with no player
  owner runs as before. `{player}` resolves offline in every text, and `{player-uuid}` is new. A command that needs the
  player in the world (`give`, `tp`) writes `on-login` or `skip`: the server does not report the miss. A `delay:` that ends
  with the player gone obeys the same `offline`, instead of always waiting as a delivery (`Effect.decidesAbsence`).
- **`Rewards.pay` records each share's effects in the caller's `AuditLog`**, so a failed or skipped one is readable there.
- **`Deliveries.enqueue(recipient, origin, policy, ttl, icon, effects)` and `keepFor(ctx, policy, ttl, icon, node)`**
  take the `@Nullable DeliveryIcon` the delivery is drawn with; the core's own leftovers pass none.
- **`list` of `DeliveriesCommandNode` opens the deliveries screen**: click an entry to claim it, or claim everything;
  the claim's answer goes to the chat with the screen open and the page redraws with what is still owed. Where no screen
  opens for the player (no renderer) the chat lists them as before.
- **The deliveries screen draws what each delivery owes**: a delivery kept without an icon draws its first effect's
  (`Delivery.getDrawnIcon()`: a `give-item`'s own item, `THEME_MONEY` for `money`, `THEME_COMMAND` for `command`, the
  entry's chest for anything else). `DeliveriesLayout.ENTRY` reads `{created}` and `{expires}` (`-` for never), and a lore
  line citing `{effect}` repeats once per effect still owed (`36x minecraft:stone`, the currency's format, `/spawn`);
  the default lore lists them instead of the `{effects}` count, which still reads.

- **Everything the deliveries commands say is a core locale message**: `DeliveriesCommandNode` and
  `CoreDeliveriesCommands` (en_US, pt_BR), one message per sentence. `DeliveriesCommandNode.line(Delivery)` left the
  public API: a line now depends on who reads it.

#### Dialogues

- **The dialogue speaker is drawn in the layout's format**: `DialogueScreen` coloured the speaker and the line itself;
  `DialogueLayout.SPEAKER` now carries the format (`§e{speaker}`, lore `{text}` by default) and the screen only fills
  `{speaker}` (`...` when the dialogue names none, which was grey before and is now the layout's colour) and `{text}`
  (a lore line citing it repeats once per line of the text).

- **`/ecore dialogue <player>` speaks the core locale**: the lines of the player's state are `CoreDialogueCommands`
  messages (en_US, pt_BR).

#### Quests

- **A quest pays through a `RewardTable`**: `Reward.getTable()` replaces `getRules()`, and its steps pay in order, one
  after the other; the quest file does not change. A step asking for a group role on a quest that is not a group's now
  stops the whole reward before anything is paid, logged as before.
- **The quest journal names statuses and its filter in the viewer's language**: `{status}` and `{filter}` printed the
  enum (`ACTIVE`, `ALL`); they are now the core locale messages `QuestJournalScreen.STATUS.<STATUS>` (one per
  `QuestStatus`) and `QuestJournalScreen.FILTER.ALL`, en_US and pt_BR.
- **The quest offer's `{missing}` is plain text**: the grey it carried is now on `QuestOfferLayout.ACCEPT`'s lore
  (`§8{missing}`), where the server restyles it.
- **`QuestEngine.addDefinitionCheck(owner, check)`** (breaking): a definition check has an owner and leaves with it; closing
  the returned handle still removes it earlier.
- **Every quest text of the core is in its lang files**: the default presenter's progress line, completion and failure
  (`NotifierQuestPresenter.PROGRESS`, `COMPLETED_MARK`, `COMPLETED`, `FAILED`, spoken in the language of the plugin that
  owns the engine), the lines of `/ecore quest <player>` (`CoreQuestCommands.*`, PT_BR translated) and the `list`/`info`
  lines of `QuestCommandNode`. The English output is the same as before; an admin can now recolour or reword each line.
  A test that drives the default presenter or these verbs outside the boot loads the class
  (`FCLocaleManager.loadLocale`), or reads `[quest text not loaded]` from the presenter.

#### Menus and shops

- **`MenuCommandNode` answers with locale messages**: the seven fixed English answers of `open`, `openfor` and `list`
  (not a player, no `.others` permission, player offline, malformed id, no such menu, the list header and line) are
  locale messages of `MenuCommandNode` (en_US, pt_BR), registered under the plugin that mounts the node.
- **A menu's refused open reaches the player as a core locale message**: the gate's explanation went out as a fixed red
  line; it is now `MenuRegistry.OPEN_REFUSED` (`${why}`, red by default, en_US and pt_BR). The `Menus` test engine
  loads it.

#### Player state

- **`HeldPlayerState.hold` takes `HoldOptions` instead of `boolean persistent`**, with no overload left: `false` is
  `HoldOptions.memory()`, `true` is `HoldOptions.persistent()`. The default on quit is still to give back.
- **What a hold left in the backup comes back on every login** (`ECPlayerFullyLoggedInEvent`), not only with a region of MOVE
  loaded: a server stop mid-hold used to wait in the backup for a region that may never come. A slot a region holds is not written over, in either order.
- An inventory held in `memory()` whose give-back the platform refused lands in the backup for the next join, instead of being lost.

#### Commands

- **The mountable nodes describe every argument on the help line**, en_US and pt_BR, through `@Arg(locales = ...)`:
  `BoosterCommandNode`, `DeliveriesCommandNode`, `RewardCommandNode`, `RegionCommandNode` and `AuditCommandNode`
  (its flags too). The description shows when hovering the argument on the help and on the line a wrong usage sends back.
- **`claim <id>` of `DeliveriesCommandNode` completes the ids `list` shows** of the player's own pending deliveries, and
  `all` - from what is loaded, never waiting for storage on the server thread.
- **Unregistering a plugin's own command logs at debug**, not WARN: every stop takes each command and alias off the
  map, which broke any "WARN = 0" check over a whole log. Removing another plugin's or the server's command still warns.
- **A plugin's command registry file is `plugins/<Plugin>/commands.yml`**, in its own folder; the switch
  (`Settings.Commands.REGISTRY_FILES_ENABLED`) stays in the core's `config.yml`. The core no longer reads nor mentions
  `plugins/EverNifeCore/commands/`.
- **The core's texts speak the language of the plugin whose feature runs them**: the command dispatch (run, tab-complete,
  help) and a screen's open, redraw and click enter `LocaleScope` with the owning plugin, and a message of EverNifeCore
  sent inside it (a mounted core node, a core parser's refusal, the help, `FCMessageUtil`) resolves its language by that
  plugin. A message of another plugin never changes, and the player's own choice (per-player locale) still wins. A reply
  after a future carries the scope with `LocaleScope.carry(...)`, which the core's mountable nodes now use; a plugin's own
  async reply that sends a core message does the same. `FinalCmdTestHarness.withSeparateCore(folder)` (test engine) gives
  a harness a core apart from its plugin, to test the two languages.
- **A `DynamicCommand` link has an owner** (breaking): `DynamicCommand.builder(owner)` and
  `FCCommandUtil.dynamicCommand(owner, runnable, ...)`. The link stops working when that plugin leaves (a click answers the
  usual "this UUID has no command"), instead of running a closure of a disabled plugin for up to 30 minutes, and the core
  texts its action sends speak that plugin's language. `DynamicCommandManager.DYNAMIC_COMMANDS` is private; read it through
  `find(uuid)` / `remove(uuid)`.

#### Providers and utilities

- **The server-wide slots remember who filled them and empty themselves when that plugin is released**:
  `OntimeManager.setOntimeProvider(owner, provider)`, `ECConsoleFilter.global().setProvider(owner, provider)`,
  `ECIgnores.setProvider(owner, kind, provider)` and the new `ECProviders.setSpawn(owner, spawn)`. A plugin no longer
  takes them back in its shutdown: `OntimeManager.removeProvider`, `ECConsoleFilter.removeProvider` and
  `ECIgnores.removeProvider` are gone (the release runs `unregister(owner)` / `unregisterAll(owner)` /
  `unregisterSpawn(owner)`), and a plugin already replaced leaves its successor in place.
- **`FCEcoUtil` moves money on the plugin's `Caller`**: `ecoGive`, `ecoTake` and `ecoSet` take a `Caller` first
  (`Caller.of(plugin, "shop/buy")`), which the `BalanceChangeEvent` and an audit log name; the reads are unchanged.
- **The giver decides about items that did not fit**: `FCBukkitUtil.giveItemsTo(player, ItemOverflow, items...)` and
  `FCHytaleUtil.giveItemsTo(player, ItemOverflow, items)` replace the `boolean dropIfExceeded` form - `DROP_AND_WARN`
  (the default of the form without it), `DROP`, `DISCARD`. The core key
  `Settings.FCBukkitUtil.warnWhenPlayersCannotReceiveItensOnItsInventory` is gone.
- **`DefaultIcons` embeds only the vanilla item**; the items of a modpack come from `Screens.default-icons.<button>` of
  the core's `config.yml` (`previous-page`, `next-page`, `back`, `confirm`, `deny`, `info`, `wrench`), tried before the
  vanilla one.

#### Build and dependencies

- **The test engine owns its temp folders**: `TestTempFolders` (`common-tests`) keeps one root per JVM,
  `<java.io.tmpdir>/evernifecore-tests/jvm-*`, where `@TempDirNobodyCleans` and `ECoreTestWorld` now create theirs; the core
  of a test world and its inventory owner keep one folder per JVM instead of one per world. A JVM deletes its own root on
  exit, and the next one deletes roots older than 1 hour. A plugin gets this by recompiling, with no build setting. The
  `Test` tasks of this repository still point `java.io.tmpdir` at their own `build/tmp/<task>`, emptied before each run.
- **Hytale Server 0.7.6** (`hytale-server` in the catalog). No code change; a walked-over pickup still raises no event.
- **EveryDatabase 1.5.2**: the release that carries the optimistic lock of the memory and file backends, so a clean
  build gets it from `maven.petrus.dev` instead of only from a local `publishToMavenLocal`.
- **EveryConfig 1.4.4**: `getValue(path, Object.class)` answers by the node's shape - a `List` for a sequence, the value for
  a scalar, a `Map` for a map, `null` when absent - where 1.4.3 handed back an empty map for a sequence and a scalar. A
  plugin reading an old value only to learn its shape can now ask for `Object.class`.

### Fixed

#### Configuration

- **A plugin's file that cannot be parsed is reported**: EveryConfig moves it to `<name>.bak` and opens it empty, and
  every `ConfigFactory.open` that takes the plugin now logs one WARNING on the plugin's log naming the file and the
  `.bak`, instead of the plugin silently running on its defaults.
- **A position written by hand with a coordinate missing names it**: `Location` (Bukkit), every position of
  `CFPositionFamily` and the Hytale vectors read their coordinates through `PositionNodes.requireNumber`, so
  `spawn: {worldName: world, x: 10}` fails naming `y` and showing the entry instead of throwing a bare
  `NullPointerException`. A `Location`'s missing `yaw`/`pitch` read as `0`.

#### Commands

- **A command class registered as a root loads its static texts into the plugin that ships it**, as a mounted node
  already did: two plugins registering one library's command class share one `LocaleMessage`, owned by the library,
  instead of the second registrant overwriting the first one's.
- **Bukkit: unregistering a plugin's own command also takes `<plugin>:<label>`** (and `<plugin>:<alias>`) off the
  command map. A command turned off or an alias dropped in `commands.yml` stopped answering by its plain label but kept
  answering, and tab-completing, as `/<plugin>:<label>` until a restart. Taking another plugin's label (the core over
  `/list`) still leaves `<other>:list` in place.

#### Plugin lifecycle

- **A plugin leaves the registry at the end of its own shutdown.** `runECPluginShutdown` ends with
  `ECPluginManager.removePluginData`, so no `ECPluginData` is left behind under the plugin's name (on Hytale nothing removed
  it at all), and `removePluginData` now unregisters the plugin's player data sections as its last step - they answer
  through the plugin's whole teardown, on both platforms. What a platform keeps for a plugin outside `common` (protection
  handlers and PlaceholderAPI expansions on Bukkit) is released through the new `IPlatform.releasePluginRegistrations`,
  one more step of the same release. A plugin implementing `IECPluginBootstrap` directly has to call
  `runECPluginShutdown()` from its disable, or it never leaves the registry.
- **Bukkit: a plugin that runs its own shutdown no longer loses its pending regions, groups and quests on a stop.**
  Bukkit posts `PluginDisableEvent` before `onDisable`, and the core forgot the plugin on that event: what it still had to
  write was discarded while its storage was open, and `onDisable` then built a fresh `ECPluginData` that stayed in the
  registry. The event now forgets only a plugin that is not an `IECPluginBootstrap` (and takes back the core's built-in
  protection handler for any); a bootstrap plugin forgets itself at the end of `runECPluginShutdown`. Seen on Paper and
  Arclight 1.21.1, Mohist 1.16.5 and Crucible 1.7.10.

#### Deliveries

- **What a `give-item` could not fit is never lost in silence**: when the deliveries store refuses it (the players' data
  not loaded), the effect logs a warning and audits `DELIVERY_DISCARDED`; it used to vanish. The same now holds for a
  `money` sent `to:` the `pending` destination or to one nobody registered, and for an offline `command` with
  `as: player`: `Deliveries.keepOrAudit(ctx, ttl, node)` is the one path, and a plugin's own destination can use it.
- **A delivery left by a screen names the screen, not its title**: the emitter is `screen:<id>` (`Screen.getId()`: the
  key, else the layout's name, else the title without colour codes) instead of `screen:§2Woodcutter`.
- **A pending `money` keeps the number its texts show**: `PendingDestination.moneyNode` writes `1250`, not `1250.0`.
- **A delivery keeps the variables of the context that kept it** (`Delivery.getVariables()`): an offline participant's
  `on-login` message or command claimed with `{stage}` and `{player}` raw, or with the login's name; the claim now
  resolves them with the scene's values and the participant's name, ahead of the claiming player's own.
- **A login on Hytale no longer loses what it claims**: `ECPlayerFullyLoggedInEvent` comes ahead of the entity there, and a claim that
  ran before it took the delivery with its `give-item` landing nowhere. The login claim now waits for `IPlayerStateAccess.runWhenWritable`.
- **The chest themes draw on Hytale**: `THEME_QUEST`, `THEME_ITEM` and `THEME_COMMAND` named `hytale:Furniture_Chest`, which the
  server has no item for. They now name `hytale:Furniture_Crude_Chest_Small`; a layout file already written keeps the old id until it is edited.
- **`Deliveries.listFrom` fails when the stored deliveries cannot be read**, and so does `purge`, which then removes nothing:
  the failure used to be a log line, and the admin read a list and a purge of only the loaded players.
- **`claim <id>` of `DeliveriesCommandNode` takes an id**: `@Arg("<id|all>")` read as a closed list of the two words, so
  the parser refused every id and only `claim all` ever ran. It is `<id>` now, and `all` still claims everything.

#### Regions

- **A region's terrain no longer stops a JSON store from opening.** The journal and snapshots moved from
  `<owner data>/regions/terrain/<region>/` to `<owner data>/region-terrain/<region>/`: a grouped file JSON store in
  `<owner data>/regions` refused to open on the next boot, taking the plugin's setup down with it, once a `journal.json` (or
  on Hytale a `.prefab.json`) lay below it.
- **`deny-item-drop` on Hytale keeps the item with the dropper**: it denied `DropItemEvent.Drop`, which the server fires
  once the stack has left the slot, so the cancelled drop spawned nothing and gave nothing back. It now denies
  `DropItemEvent.PlayerRequest`, while the stack is still in its slot (the request names no quantity: its context
  carries the whole stack in the slot); the `Drop` is never denied and only posts the `Post` and destroys what
  `destroy-dropped-items` marked.

#### Quests

- **The quest journal and the quest offer draw a quest with its `meta.icon`**: `QuestMeta.getIcon()` promised "the item
  a screen draws the quest with", and both core screens drew the layout's book for every quest. The layout's text and
  amount stay; a quest without an icon keeps the layout's item.

#### Menus and shops

- **The confirmation of a confirmed offer speaks the core locale**: "Buy/Sell `<goods>` for `<price>`?" was hardcoded
  English; it is now `Transactions`' `CONFIRM_BUY`/`CONFIRM_SELL` (en_US, pt_BR), in the trading context's language and
  editable in the core's language file like the other trade texts.

#### Screens

- **The claim, confirm and quest offer messages show their values**: `DeliveriesScreen.CLAIMED`,
  `ConfirmScreen.CANNOT_CONFIRM` and `QuestOfferScreen.NOT_STARTED` declared `%x%` keys, which never match, so the player
  read the `%delivered%` raw. The texts now read `${delivered}`, `${kept}`, `${missing}` and `${why}`; a language file
  written before this keeps the old text until it is edited.
- **What a closing chest gives back shows on a 1.7.10 client**: the cursor's stack and whatever `onClose` hands over are
  given inside the close event, while the chest is still the open window, and that client ignored the resend - the
  items appeared only after a relog. The player's inventory is now resent a tick after the screen closes.

#### Groups

- **A `GroupManager` without storage closes at once**: `flush()` and `close()` no longer hop to the async scheduler
  with nothing to write, so the owner's shutdown under a `TestClock` nobody pumps stops waiting the real 30 s.

#### Player state

- **Seeding a player already online keeps what they hold**: `RegionMovementTracker.onJoin` ran also when the MOVE listener
  arrived on a running server (and on Hytale after nobody needed MOVE for a while), and it dropped a hold with no window
  without giving it back, so the next quit gave nothing back. A player who was online goes through the new
  `seedOnline`; `onJoin` is a login.
- **Hytale: what is held comes back on the disconnect.** The server dispatches `PlayerDisconnectEvent` on the channel's thread, where
  every write is refused, so the give-back failed and a `memory()` hold lost the inventory for good. The quit now hops to the world
  ahead of `Player.remove`, with the entity alive: `ECPlayerQuitEvent` is posted on the world thread there. The login gives back on the first
  tick the entity is seen, since `ECPlayerFullyLoggedInEvent` comes while it is not in a world yet.
- A held slot whose give-back the platform refused stays in `PlayerStateBackup` and is tried again on the next join; it
  used to be dropped from the backup and lost.

#### Items

- `FCPlayerInventory` (Bukkit) keeps the off-hand (`offHand`, null before 1.9) and `restoreTo` no longer blanks it: the
  36-slot `setContents` emptied every slot after the main ones.

#### Hytale

- **A session that skipped setup-connect loads its login sections.** `PlayerConnectEvent` took a `PlayerData` cached by a lookup
  for a finished login, so an injected player never had `PlayerStateBackup` or any other login section in memory: what a
  persistent hold kept through a restart was not given back. New `PlayerController.hasLoginSectionsLoaded(uuid)`.
- **Restoring an inventory now empties the armor slots.** `GenericInventory.restoreTo` went through the slot's add filter, which
  refuses the empty stack: a held inventory never took the armor off, and a restore kept a piece the snapshot did not have.

## [3.0.1-alpha.71] - 2026-11-02

### Added

#### Quests

- **`StartResult.getReason()` and `QuestPresenter.refusal(player, definition, result)`**: which check refused a start
  or an offer (`NO_GROUP`, `NOT_LOADED`, `STATUS`, `REQUIRES`, `WINDOW`, `OWNER_KIND`, `GATE`, `CANCELLED`,
  `UNKNOWN_QUEST`), and a presenter that rewrites the text the quest command node and the offer screen send for it.
  `QuestCommandNode.start` goes through the same group check as the other verbs, one `StartResult.noGroup` text for both.
- **`QuestEngine.getStatus(owner, id, viewer)`**: the gate checked with the member who looks; `quest list` and the
  journal use it.
- **`QuestEngine.of(owner, storage, section, configure)`** takes the section's `PDSectionConfiguration.Builder` (legacy
  YAML, migration, collection) in its one registration; the lifecycle stays `ONLINE`.
- **`QuestPool`: `reroll.per-window`** (`Builder.rerollsPerWindow`) caps the rerolls of an owner per window, and
  **`expire-active-on-turn`** (`Builder.expireActiveOnTurn`) expires the previous draw's ACTIVE quests when the window
  turns, as a closed window does (`QuestExpireEvent`, `on-window-end` rules). `PoolDraw.getRerolls()` counts them.
- **Quest engine** (`evernifecore.quest`): a plugin opens `QuestEngine.of(plugin, storage, MyQuestSection.class)` and
  registers `QuestDefinition`s (YAML through `QuestDefinitions` or a builder) - stages as graph nodes (`then`, goto,
  `COMPLETE`/`FAIL`, `all`/`any`/`at-least` groups), objectives of event (one stock `ObjectiveType` per action source,
  `TypeKey` globs, `each-match`, `cancelsNative`) or state (`state`, `timer`, `quest-completed`), frozen params,
  `RepeatPolicy`, `requires` with cycle detection, `version` with `KEEP_BY_ID`/`RESET`. Player progress lives in the
  plugin's own `QuestSection` and counts only while it is loaded; other owners' progress in the plugin's storage
  (`quest_states`). The `QuestIndex` listens to an action source only while an active objective needs it. Stock logic:
  condition `quest-status`, variable `quest-times`, effects `start-quest`, `offer-quest`, `complete-quest`,
  `fail-quest`, `track-quest`; the `quest.event` family; `ECDebugModule.QUESTS`. Engine: `QuestWorld`,
  `QuestDefinitionsFixture`.
- **Quest owners, rewards, pools and region objectives**: a quest of `owner: group` started by a member belongs to
  their group (every member counts, by contribution), `owner: region` counts the actions inside the region; a dissolved
  group or a removed region fails its quests with `FailCause.OWNER_GONE`. `rewards:` is a list of `logic.reward`
  `RewardRule`s paid by `Rewards.pay` with the measured contributions and last actor - on completion, at the end of the
  quest's `window: {from, to}` (then it expires) and when the owner is gone; new reward piece `completed-objective`.
  `QuestEngine.pool(...)` / YAML `pools:` draw quests per owner and window (weights, `noRepeatLast`, paid `reroll`).
  Objective types `enter-region`, `leave-region`, `stay-in-region` (`measure: continuous|accumulated`) and
  `reach-location` (a `TRANSIENT` region tagged `evernifecore:quest-target` while the quest is registered); conditions
  `in-region` (with `for-at-least`), `region-flag`, `region-member` and variable `region-time` in `logic.core`.
  Engine: `QuestWorld.region/move`, fixtures `arena-night` and `arena-warmup`.
- **Objective origin tests**: `provenance: {natural, spawner, own-drop}` on an objective counts a match only when the
  origin of its block, creature or item answers each written test (`ProvenanceFilter`). The engine keeps the owner's
  `ProvenanceTracker` (on the engine's storage, or the shared one) recording while a registered quest tests origins; a
  transient engine without a tracker refuses such a quest. Engine: `QuestWorld.contexts()` / `provenance()`.
- **Quest commands**: `QuestCommandNode` is the mountable node of a plugin's quests - `list [status] [player]`, `info`,
  `start <quest> [player] [k=v...]`, `offer`, `abandon`, admin `reset` (an orphan state too), `complete`, `progress`, and
  `track <quest|off>` - with `<base>.<verb>` permissions; `ArgParserQuest` reads `<quest>` (a `QuestDefinition`). The core
  reads only: `/ecore quest <player>` (`evernifecore.command.quest`) lists every engine's active quests, orphans, objectives
  waiting for their type and the sources the index listens to. `QuestEngine.getOwnerFor(player, quest)` resolves a group quest.
- **Quest placeholders**: `QuestPlaceholders.register(replacer, QuestPlaceholderScope.ownedBy(plugin))` serves
  `quest_[quest]_status|stage|percent|times|cooldown|time_left|name|description|progress_[obj]|goal_[obj]|param_[k]`,
  `tracked_<op>`, `quests_active_count`, `quests_completed_count` and `pool_[pool]_<n>|count|reroll_in`; the core serves
  them under `%evernifecore_...%` over every engine by full id. New readers: `QuestDefinition.getStageProgress(state)` /
  `getObjective(id)`, `QuestEngine.getTracked(UUID)`, `QuestPool.getRerollCooldown()`.
- **Quest presenter**: `QuestPresenter` (progress, objective, stage, complete, fail, abandon, track, untrack) is how an
  engine shows quest moments to the player of a player's quest or the online members of a group's;
  `NotifierQuestPresenter` is the default (`PROGRESS`, `COMPLETE` with the level-up sound, `TRACKED` with the stage's
  progress, through the admin's notify chains) and points a `Waypoint` at each target of the tracked quest
  (`ObjectiveType.targetOf`, answered by `reach-location`). `QuestEngine.setPresenter` swaps it; a failing presenter is
  logged and the quest moves on. Engine: `RecordingQuestPresenter`.
- **Quest screens**: `ScreenKey.QUEST_JOURNAL` (`QuestJournalScreen`, from a `QuestJournalScreen.Request` of one engine or
  all and a status filter the viewer cycles; a click tracks) and `ScreenKey.QUEST_OFFER` (`QuestOfferScreen`, from a
  `QuestOfferScreen.Request`: name, description, what the gate still misses on the accept button; accept starts, decline
  closes) are core defaults, restyled in `guis/QuestJournalLayout.yml` / `guis/QuestOfferLayout.yml`.
  `QuestEngine.checkStart(player, quest)` answers the gate without paying it.
- **Hytale native objectives for quests**: a quest's `hytale-native: {markers, npc-actions, spawns, asset}` (all off by
  default) bridges it to the server's `Hytale:Objectives` (`HyObjectivesBridge`, one System scanning each world once a
  second): `markers` puts a native map marker on each active objective with a place, from an objective asset made at
  runtime; `npc-actions` starts the quest when an NPC role starts the native `asset` and completes the quest objective of
  each native task set it closes; `spawns` cancels that native objective when the quest ends without completing. A quest
  with a switch on and an objective the native objectives cannot express (only `break-block`, `place-block`, `kill`,
  `pickup`, `craft`, `interact`, `reach-location` map) is refused on registration, naming the objective.
  `QuestEngine.addDefinitionCheck` is the hook; `QuestDefinition.getHytaleNative()` the raw map.

#### Dialogue

- **`Dialogue.parseYaml(owner, name, yaml)`**, in the server's zone; text that is not YAML names the dialogue.
- **Dialogue trees** (`br.com.finalcraft.evernifecore.dialogue`): nodes, options gated by a `Gate`, effects, `goto`, one
  session per player with timeout and fail-when, started by the `start-dialogue` effect, an NPC or a region crossing, and
  drawn by the default `evernifecore:dialogue` screen that any plugin may override. A `Dialogue` is built in code
  (`Dialogue.builder`) or read from a plugin's YAML (`Dialogue.parse`) and refused at build when a `goto` or the entry
  names no node, a `remember` names no custom `String` variable, or a loop has no way out. `Dialogues.of(plugin)` keeps
  them (texts through the plugin's `LocaleOverlay`, `pt-BR` reading as `PT_BR`), `Dialogues.start` opens a
  `DialogueSession` that ends once with a `DialogueEndCause` (`END`, `CLOSED`, `TIMEOUT`, `FAIL_WHEN`, `PLAYER_LEFT`,
  `REPLACED`, `OWNER_DISABLED`, `API`); `DialogueStartedEvent` and `DialogueChoiceEvent` cancel, `DialogueEndedEvent`
  reports. The effect `end-dialogue` ends the player's session; `@Arg("<dialogue>") Dialogue` parses `owner:name`;
  `/ecore dialogue <player>` (permission `evernifecore.command.dialogue`) reads the session. `Choice.pickedBy`,
  `Screen.choice(SlotSet, ...)` and a public `Screens.build` let an engine route a choice and know the screen it showed.
  The test engine gains `DialogueTrees`.

#### NPCs

- **NPC references (`br.com.finalcraft.evernifecore.npc`)**: `NpcRef` is `provider:id` (`citizens:12`,
  `fancynpcs:<uuid>`, `znpcsplus:merchant`, `hytale:<uuid>`, lowercased); the `NpcProvider` SPI answers `resolve(entity)`,
  `find(ref)`, `getLocation(ref)`, `getName(ref)` and starts raising clicks only while needed; `Npcs.register(owner,
  provider)` (a duplicate id names both owners), `Npcs.resolve/find/getLocation/getName`, `Npcs.requireProvider(ref)`
  (`NpcProviderException` lists the providers registered). Citizens, FancyNpcs and ZNPCsPlus are recognised by
  reflection on Bukkit - none is a dependency, an absent one is simply unavailable, and the three join the core's
  `softdepend`; NPC entities by uuid on Hytale (`HyNpcProvider`). `Actor.getNpc()` carries the reference
  (`Actor.entity(key, type, root, handle, npc)`), so a kill of a Citizens or Hytale NPC names it. The new source
  `interact-npc` (`InteractNpcActionEvent.Pre/Post` over an `EntityContext`) is a player right-clicking an NPC - packet
  NPCs included -, raised by each provider from its plugin's click event; `EntityContext.getItemInHandKey()` says what the
  player held out (also on `interact` with an entity). The condition `near-npc: {npc, radius}` (needs `MOVE`) and the
  waypoint target `NpcWaypointTarget` read the NPC's location; both refuse a reference to an unregistered provider.
  `common-tests`: `FakeNpcProvider`, `Actors.npc(key, ref)`.

#### Menus and shops

- **Page arrows for a menu's paged offers**: `Menu.Builder.offers(region, previous, next, source)` draws the framework's
  arrows on the raw slots given (a null side draws none), and `Menu.getOfferList()` hands back the screen's own
  `PagedList<Offer, ?>` (id `offers`) - `arrows(...)`, `pagedBy(...)`, `spillIntoPageArrows` or `pager` on it without a
  cast. A menu pours one paged offer list: a second `offers(...)` is refused.
- **An item's data value**: `ItemSpec.getData()`/`withData(int)` (`-1` = unspecified, the default) and
  `ItemMatcher.of(id, data)`/`withData(int)`, compared only when both sides specify one - `of("minecraft:wool", 14)` no
  longer takes white wool. `ItemSpec.equals` includes it. The Bukkit inventory describes every stack with its
  `getDurability()` (0 for a plain one) and builds what it hands out with the spec's data; the chest draws a spec's data
  before 1.13 (from 1.13 the colour is in the id). The stock `give-item` effect and `item` cost take an optional `data`,
  and a pending item keeps it. Hytale items stay `-1`.
- **`MenuRegistry.unregister(owner, name)`**: takes out one menu of its owner (a reload that drops a menu file, an
  editor that deletes one) and answers whether it was there; `name` is the bare name or `owner:name`. Unregistering a
  menu another plugin registered is refused naming both.
- **Menus and shops (`menu`)**: a plugin registers a `Menu` (a `Screen` with offer buttons) under `owner:name` and
  anything opens it by id with positional arguments (`MenuRegistry.open`, the `evernifecore:open-menu` effect - on top
  of the screen a click came from, so back returns -, the mountable `MenuCommandNode` with `open`, `openfor`, `list`).
  An offer button trades through one `ClickRule` per gesture of a `ClickMap` (`market()`: left buys one, shift-left a
  stack, right sells one, shift-right all held, middle asks how many through the prompt channel), asks
  `ScreenKey.CONFIRM` first for a `confirm()` offer, reads `{price}`/`{sell-price}`/`{quantity}` in its text and tells
  the player the menu's success or deny text (`{result}`, `{missing}`); `Menu.offers(region, source)` pages a catalog.
  `MenuContext` reads the menu, offer, gesture, arguments and view off an `ExecutionContext`. A plugin's menus leave
  with its shutdown. The core reads no menu file.
- **Shop transactions (`menu`)**: an `Offer` buys or sells `Goods` (`ItemGoods`, an item matched by `ItemMatcher`, or
  `EffectGoods`, effects run once per unit) for a composite `Price` in any registered currencies (lines read from a
  `Variable` at every quote; item lines on a BUY), behind a `Gate`, with a `RepeatPolicy` limit per player, group or
  server, optional confirmation and a delivery destination. `Transactions.quote/buy/sell/trade/sellAll/sellHand` run it
  in one fixed order - gate, limit, room, cancellable `TransactionPreEvent` (mutable quantity and totals, the original
  kept), one atomic `Gate.pay` of price and fixed costs, goods, limit, `AuditKind.TRANSACTION` in the owner's
  `AuditLog`, informative `TransactionEvent` - and answer a typed `TransactionResult`; goods that do not fit go to the
  pending deliveries unless the offer says `NoSpacePolicy.REFUSE`. `OfferCatalog` finds the SELL offer of an item for
  `sellHand` (held stack or the same item everywhere) and `sellAll`. Engine: `Menus` (over `ScreenWorld` + `LogicWorld`),
  `CountedGoods`, `RecordingGoods`, `TestCurrency.refuseTakes`, `TestInventory.hold/addSeparately`.
- `ItemSpec.withText(displayName, lore)`.

#### Screens

- **`RendererConformance` checks each element kind**: `label-draws-its-text`, `choice-disabled-carries-reason`,
  `progress-reports-ratio`, `input-asks-through-a-prompt` and `list-pages-with-arrows`, and
  `check(renderer, world, Supplier<FPlayer> viewers)` lets a renderer whose `supports` needs a handshake give its own
  viewers. The probe now forwards `suspended()` to the renderer's window. `ScreenWorld.click` documents that its
  boolean is whether the item move may go through, never whether a handler ran.
- **`Screen.label(SlotSet, Icon)`, `Screen.input(SlotSet, Icon)`, `Screen.progress(SlotSet, Icon, State<Double>)`**: the
  three element kinds that only had a layout form can sit on raw slots, like `icon` and `choice`.
- **`PagedList.arrows(previous, next)`**: the icons of page arrows placed on raw slots by `pagedBy(SlotSet, SlotSet)`;
  a `null` side keeps the framework's arrow.
- **`Button.visibleWhen(Predicate<ScreenView>[, ticks])`**: the predicate receives the view being drawn, so one
  screen can show an icon to one viewer and hide it from another (`view.getViewer()`, `view.test(condition)`). The
  `Supplier` forms stay.
- **Screens render on Hytale**: `HyPageRenderer` (`evernifecore:page`, `hytale.screen`) draws any `Screen` as a server
  page (`InteractiveCustomUIPage`) from the core's own layouts in its asset pack (`EverNifeCore/Screen.ui`, `Cell.ui`,
  `Prompt.ui`): a frame sized to the grid, the title, one cell per slot with the item, its amount and the name and lore
  as tooltip; a closed `Choice` is a disabled cell whose tooltip says why. Clicks come back by slot as `PRIMARY`,
  `SECONDARY` or `DOUBLE` (a page has no shift or middle click), a state change as an update of only the cells it
  touched, escape as `PLAYER_CLOSED`, a server close or another screen opened over it as `REQUESTED`, a quit as
  `DISCONNECTED`. It declares `TITLE_CHANGE`, not `STORAGE_SLOTS` (a page shows items, it does not move them): a screen
  with an editable area is refused there, or opens its `onMissingCapability` alternative. Screens on Hytale run on a
  thread of their own (`EverNifeCore Screens`) and reach the page on the viewer's world thread. Its prompt channel,
  `HyPagePrompt`, asks on a page with a field, OK and Cancel; a parser's refusal shows under the field. Registered at
  enable; `ScreenWorld.open(dir, platform, ...)` adjusts the test platform (`Platforms::offWorldThread`). The
  `hytale-0.7.1` conformance flavor gains the `screen` suite (8 cases) and `/ecc screen sample <player>`.

#### Logic

- **`AuditLog.awaitWrites()` is public** (for tests and shutdown: completes when every write started so far landed),
  and the test kit's `LogicWorld.awaitAudit()` waits on the owner's open log - no more polling a query.
- **`target: online-players`**: an effect applies to every online player (the members of `ProgressOwner.global()`),
  whatever the owner of the context.
- **Group rewards (`br.com.finalcraft.evernifecore.logic.reward`)**: `Rewards.pay(rule, context)` pays a group
  (or any `ProgressOwner`) by one `RewardRule` built from registrable pieces - eligibility (`any-member`, `online`,
  `present`, `role`, `last-actor`, `contribution-at-least`, `contribution-share`, `top`, `condition`), distribution
  (`each`, `split-equal`, `proportional`, `top-takes-all`, `tiers`), absence (`deliver` as a pending delivery,
  `forfeit`, `redistribute`), moment and leaver/joiner rules - with the same YAML a quest writes (`RewardRule.parse`).
  The caller hands in the contributions and the last actor through `RewardContext`; every payment posts a
  `RewardPaidEvent` and lands in the caller plugin's `AuditLog` (`AuditKind.REWARD_PAID`). Plugins add pieces on
  `Rewards.registry()` ("reward-piece"). `LogicWorld` registers the pieces with its stock.
- **Dynamic values and contributions** (`br.com.finalcraft.evernifecore.logic.value`): `DynamicValues.of(plugin,
  storage).define(id, spec)` - base, min/max, step per bump, decay toward the base computed on read from the clock, one
  state per `ProgressOwner`, persisted (`ec_dynamic_values`), readable as the variable `{plugin:id}`; a `DynamicValueSpec`
  is written as `{base, min, max, step, decay: {amount, every}}`. `Contributions.of(plugin, storage).define(id, target,
  requirement)` collects deposits per member up to the target (`CurrencyRequirement.of(currency, amount)`, `consume` or
  `check()`), posts a `ContributionDepositEvent` per deposit and applies its completion effects once
  (`ContributionCompletedEvent`).
- Stock cost and effect `money` (`amount` a number or a `{variable}`, `currency` default `money`; the effect is boosted
  unless `boosted: false`, a missing wallet or economy is audited and never thrown; the cost names what to install when
  there is no economy).
- **Pending deliveries** (`br.com.finalcraft.evernifecore.logic.delivery`): what cannot be handed over now (a full
  inventory, an offline recipient, a delayed effect whose player left) becomes a `Delivery` - raw effect nodes with
  origin (`DeliveryOrigin` plugin, emitter, reason), date, optional expiry and policy (`KEEP_SELF_CONTAINED` hands out
  the core's effects and keeps a missing plugin's ones raw; `REQUIRES_ORIGIN` waits whole for every plugin) - kept by
  the core in the player's `deliveries` section (`ONLINE`). `Deliveries.get()` `enqueue`, `listOf`, `claim`, `claimAll`
  (run on every login), `purge`, `listFrom`, `enqueueSelfContained` (keeps only the core's nodes and audits the rest as
  `DELIVERY_DISCARDED`); expired ones are swept once a minute; every step posts a `DeliveryEvent`. A claim keeps what
  still does not fit in the same delivery. `DeliveriesCommandNode` (`list`, `claim <id>|all`) mounts on a plugin's
  command; `/ecore deliveries list|purge <plugin>` (`evernifecore.command.deliveries`) is the admin side.
- **Delivery destinations**: the effect modifier `to: <destination>` (accepted by effects whose
  `Effect.acceptsDestination()` is true - `give-item` and `money`; refused, naming them, on any other) sends what the
  effect gives to a `DeliveryDestination` of `DeliveryDestinations` (a `TypeRegistry` "destination"):
  `evernifecore:inventory` (an `InventoryDestination` each platform registers - Bukkit and Hytale), `evernifecore:pending`
  or a plugin's own. A destination nobody registered keeps the whole node, `to:` included, as a pending delivery.
- Stock effect `give-item` (`item` id, `amount`, `expires`; what does not fit becomes a pending delivery from the
  caller) and stock cost `item` (`item` id - a bare name matches any namespace - and `amount`: counted and taken from the
  inventory all or nothing, given back through it on a refund). `item.ItemMatcher`, `ItemSpec.getAmount()`/`withAmount`/
  `of(id, amount)` (that factory keeps the id's case: Hytale ids are case-sensitive), `logic.value.ItemRequirement` for
  item contributions.
- **Audit log** (`br.com.finalcraft.evernifecore.logic.audit`): `AuditLog.of(plugin, storage[, AuditRetention])` keeps
  (`ec_audit`) what the plugin's own gates paid or denied, refunds that failed, balance changes, transfers (the payer as
  `player`, the receiver as `getCounterparty()`) and deliveries, plus the boosters its `BoosterManager` grants and the
  deposits to its contributions; `record(entry|trail)` adds more. `query(AuditQuery)` filters by player, counterparty,
  `between(a, b)` (who traded with whom, in either order), `since`, kind and limit, newest first. Retention (30 days by
  default, `AuditRetention.forever()`) is swept hourly (`ECDebugModule.AUDIT` logs the count). A plugin shows its log
  through the mountable `AuditCommandNode` (`/<cmd> log [--player] [--since] [--kind] [--page]` or `log view [player]
  [since] [kind] [page]`, gated on `<base>.view`); `/ecore logic audit <plugin> [player] [since]`
  (`evernifecore.command.logic.audit`) stays for debugging. `AuditEntry` gains an id, `getPlayer()`, `getCounterparty()`
  and `getSubject()`, and `AuditEntry.builder(kind, caller)`; `AuditKind` gains the kinds of balances, transfers,
  deposits, boosters and deliveries. `AuditLog.closeOwnedBy` runs at the owner's shutdown.
- **Self-describing type registries (`types`)**: a `TypeRegistry<T>` holds the types of one kind by `owner:name` key,
  each described by a `TypeDescriptor` (aliases, one-sentence description, `ParamSpec` parameters, platforms, needed
  player capabilities, event sources, factory). A definition node (`{type: compare, amount: 3}`, or `permission: shop.vip`
  for a one-parameter type) is validated before the factory runs, and every refusal names the type, the parameter, the
  value, the expected format and the type's parameters; a bare name resolves to the caller's own type first, an
  ambiguous one lists the owners. `parseLater` keeps a definition that cites an absent type as a `PendingDefinition`
  that resolves when the type registers (a child node always does), and a type this platform cannot run fails the
  parse. A plugin's types leave on shutdown (`TypeRegistries.unregisterAll`).
- **The operations engine (`logic`)**: `ExecutionContext` (built with a mandatory `Caller` - plugin + readable origin -
  and a `ProgressOwner`: `player`, `global`, `region`, `world`, or a kind a plugin answers through a
  `ProgressOwnerProvider`), `Condition`/`Cost`/`Effect`/`Variable`/`MutableVariable`, and `Gate`: `check` lists every
  failure, `pay` takes the costs in order and refunds the taken ones in reverse when one does not come out (a refund
  that throws is audited and logged severe). The compositions `all`/`any`/`none`/`at-least`/`optional` are condition
  types; effects take the modifiers `delay`, `chance`, `if`, `repeat`+`every`, `as` and `target`, and `Effects.apply`
  runs each on its target's thread (a delayed effect whose player left goes to a `DeferredEffectSink`, never to an
  offline player). `ctx.resolve(text)` fills `{variables}` and `%placeholders%`; `getMultiplier` multiplies the
  registered `MultiplierProvider`s. Every step is written to the context's `AuditTrail` and posted as `GateCheckEvent`,
  `GatePrePayEvent` (cancellable), `CostTakeEvent`, `CostRefundEvent`, `EffectApplyEvent` (cancellable, the effect
  replaceable), `GatePaidEvent` and `GateDeniedEvent`. `common-tests` gains `LogicWorld` and `TestClock`, the clock and
  scheduler `RegionWorld` now shares with it.
- **The stock logic types**: the variables `exp-level`, `exp-points`, `health`, `food`, `gamemode` (all writable),
  `permission`, `placeholder`, `playtime` and `stat`; the conditions `compare` (numbers, texts, true/false) and
  `permission`; the effects `message`, `command` (`as: player|console`), `set`, `add`, `teleport` and the holdable
  `gamemode`, `fly`, `potion-effect`, `player-time` and `player-weather` - `scope: held` holds the slot for the context's
  `StateHolder` (`HoldableEffect.HOLDER_ATTRIBUTE`) and the slot is given back when it lets go or on quit; `scope: held`
  on an effect that cannot be held fails the parse. `IPlayerStateAccess` gains the capabilities `EXPERIENCE`
  (`getLevel`/`setLevel`/`getExp`/`setExp`) and `STATISTICS` (`getStatistic`); Bukkit has both, Hytale neither yet.
- **`RepeatPolicy` and plugin variables**: `RepeatPolicy` (`once`/`limited(n)`/`unlimited`, a minimum gap with
  `cooldown(Duration)`, a count that resets each `window(Window)`, `reach(LOCAL|NETWORK)`, `persistent`) reads
  `{limit: 3, cooldown: 10m, window: "daily at 04:00", reach: network}` and becomes a gate cost with `asCost(id)`, or
  the stock cost `{type: repeat, counter: vip-door, limit: 3, window: "daily at 04:00"}` in a definition - the use is
  given back when a later cost does not come out. `Cooldowns.resolve(caller, owner, id, policy)` routes the
  counter by owner: a player's row, the server's, or, for a region, a world or a group, the `ec_cooldowns` collection of
  the plugin's own storage (`Cooldowns.of(plugin, storage)`; without one only a non-persistent policy is accepted), pruned
  by retention once a minute. `Variables.custom(plugin, storage).define(name, type, initial)` gives a plugin its own
  variable, one value per owner, stored in `ec_variables` and read as `{plugin:name}` or `{type: custom, id: ...}`;
  `.window(Window)` makes it an accumulator that starts over each window. `LogicWorld` gains `cooldowns()` and
  `customVariables()`.
- **`/ecore logic trace <player> [plugin]` and `/ecore types export [kind]`**: the trace (permission
  `evernifecore.command.logic`) toggles, for whoever typed it, a line per condition checked, cost taken or refunded,
  effect applied and multiplier of that player's contexts - only one plugin's callers when one is named - with the
  caller in front (`LogicTrace`; a player who watches stops on quit), and the `LOGIC` debug module (off by default)
  writes the same lines to the log. The export (permission `evernifecore.command.types`) writes
  `export/types-<kind>.md` into the core's folder from the live registries: one table per type with its parameters,
  platforms, sources, capabilities and whether this platform runs it. `LogicWorld.trace(player)` hands a test the
  lines.

#### Actions

- **`ItemContext.getItem()`**: the item of a pickup, drop, craft, consume, enchant or catch as an `ItemSpec` carrying the
  platform's stack (name and lore included), so a plugin reads it without `getNativeEvent(CraftItemEvent.class)`. The
  stack is copied on the first call only; null for a Bukkit smelt and a Hytale craft, whose events carry no stack. The
  constructor takes the item as a last `@Nullable Supplier<ItemSpec>`. Test kit: `ItemMetaDouble.factory()`.
- **A left click on an NPC raises `interact-npc` too**: `EntityContext.getClickType()` (`ClickType.LEFT`/`RIGHT`) says
  which. The Bukkit providers hear both clicks (Citizens' `NPCLeftClickEvent` beside `NPCRightClickEvent`, the left
  click of FancyNpcs and ZNPCsPlus), and the test kit's `FakeNpcProvider.leftClick(player, ref)` punches. An
  `interact-npc` objective takes `click: right|left` (default `right`), and a dialogue opens on the right click only, so
  today's quests and dialogues behave as before. A cancelled `Pre` of a punch cancels the NPC plugin's left-click event.
  `McActionContexts.npcUse` takes the click type. On Hytale the `Use` of an NPC is `RIGHT` and a hit a player lands
  on it with his hand is `LEFT` (the server's primary attack ends in a `Damage`, never a `UseEntityEvent`); a
  cancelled `Pre` of the punch cancels the hit.
- **Public action events** (`action.event`): every game event the core translates posts a `<Source>ActionEvent` on the
  `ECEventBus` - `.Pre` (cancellable, posted after the regions allowed the action, where the platform has a point before
  the outcome) and `.Post` (after it, never for a cancelled native event): `Break`, `Place`, `Interact`, `Damage`,
  `Spawn`, `Explosion`, `Fluid`, `Respawn`, `Pickup`, `Drop`, `Vehicle`, `FireSpread`, `FlightToggle`. Built only while
  somebody listens, and the native listener or System of the source is on the server only while somebody listens
  (`EventSourceUsage` holds the source for each listened pair, 3 min idle); subscribing to the base `ActionEvent`
  switches every source on. `ActionEvents` is the catalog (`of(source).getPre()/getPost()`, `newPre/newPost(context)`,
  `all()`), `Actions` what a platform listener does (`denied`, `cancelled`, `post`), `SimpleContext` the context of a
  source with no detail. On Bukkit each listener posts the `.Pre` at its deciding priority and the `.Post` from a
  `MONITOR` handler that ignores cancelled events (a piston moving blocks is asked of the regions and posts nothing); on
  Hytale the deciding System posts both, the `.Post` once it leaves the event uncancelled (a hit on a block or an
  explosion's block damage posts only the `.Pre`: it is not the break).
  `ActionSupport` says which sources a platform raises and where a `.Pre` exists (`declare`, `isServed`, `hasPre`,
  `isNativeCommandSource`); `ActionSupport.requireServed` is the loud failure (`UnsupportedSourceException`, naming the
  definition, the source and the server) a definition raises at load on a platform without the source.
  Twelve new sources, each with its pair: `KILL` (`KillActionEvent`, a `DamageContext` whose victim died), `CRAFT`,
  `SMELT`, `FISH`, `CONSUME`, `ENCHANT` (`ItemContext`), `XP_GAIN` (`XpContext`), `TAME`, `BREED`, `SHEAR`
  (`EntityContext`), `COMMAND` (`CommandContext`: the label typed and every name of the command, moved here from
  FinalProtection) and `EXPLORE` (`ExploreContext`: the chunk left and the chunk entered). `KILL`, `SMELT` and
  `XP_GAIN` have no `.Pre` on Bukkit (none of those events can be cancelled). Bukkit raises all twelve through
  `KillActionListener`, `CraftActionListener`, `SmeltActionListener`, `FishActionListener` (a catch only),
  `ConsumeActionListener`, `XpGainActionListener` (a gain only), `EnchantActionListener`, `TameActionListener`,
  `BreedActionListener` (from 1.12; before it `BREED` is declared not raised), `ShearActionListener`,
  `CommandActionListener` (`PlayerCommandPreprocessEvent`, every plugin's commands) and `ExploreActionListener`.
  Where the platform has no command event (`ActionSupport.isNativeCommandSource()` false: Hytale), the `FinalCMD`
  executor raises `COMMAND` for its own commands: the `.Pre` past the command's permission and before anything runs (a
  denial or a cancelled `.Pre` stops the command), the `.Post` after it ran; on Bukkit it never posts, so a command is
  posted once. Hytale raises `CRAFT` (`CraftRecipeEvent.Pre` asks and can cancel, `.Post` posts; the amount is the
  recipe's primary output times the crafts), `KILL` (on the server's death hook, the killer named by the death's damage),
  `RESPAWN` (`RespawnEvent`, with a `.Pre` that keeps the player dead), `EXPLORE` (the region tick, on a chunk change,
  `.Post` only) and `COMMAND` (through `FinalCMD`); it has no event for smelting, fishing, eating, experience,
  enchanting, taming, breeding or shearing, and declares those sources not raised. With `RESPAWN` raised, Hytale's boot
  no longer warns about `spawn-point`.
- **Provenance** (`action.provenance`): `ProvenanceTracker.open(owner, storage)` records who placed a block
  (`PLAYER_PLACED`), what made a creature (`SPAWNER`, `EGG`, `BREEDING`, `COMMAND`) and who dropped an item
  (`PLAYER_DROP`), as a subscriber of the action events - `record()` returns the `ProvenanceHold` that keeps it
  subscribed, and subscribing is what switches the platform's listeners on - and answers `getOrigin(block)` (async),
  `peekOrigin(block)` and `getOrigin(entity)`; `Provenance.isOwn(player)` tells a player's own block or drop. Nothing
  recorded reads `NATURAL`. Blocks persist per chunk on the owner's storage (`provenance_blocks`, write-back through
  `SVWorldDataManager`); creatures and items live in memory only (50 000 at most), and Hytale spawns are all natural. A
  break, a kill and a pickup forget the record. Off by default; the core settings gain `Provenance.shared` (one tracker
  in a storage the core opens on the default backend of its `storage.yml`, answering every plugin), `Provenance.always`
  (record from boot) and `Provenance.retention.player-placed` (30d; an older placed block reads natural and its record
  is dropped when read). A plugin's tracker closes in `onECPluginShutdownPre`, before its regions.

#### Flags

- **Six core flags over the logic module** (56 in `CoreFlags.all()`): `effects-on-enter` / `effects-on-exit` (a list of
  effects of any plugin, `{type: <name>, ...}` maps, applied as a player enters or leaves; one whose plugin is absent is
  kept as written, skipped and shown as `(pending: <type>)` in `region info` until it registers), `effects-while-inside`
  (`ACTOR`; holdable effects only - `gamemode`, `fly`, `potion-effect`, `player-time`, `player-weather` - held while the
  value applies and given back on leaving or quitting; any other effect is refused when read, naming `effects-on-enter`),
  `entry-gate` (a `Gate`, `{require: [...], cost: [...]}`: the conditions are checked on every entry, the costs charged
  through the gate's own audited `pay` as `EntryGateSettings.charge` says - `ONCE_PER_SESSION`, `EVERY_ENTRY` or
  `PER_WINDOW` with a `window`; a player who fails is sent back and told why), `boosters` (`ACTOR`, `DATA`: a list of
  `BoosterEntry` `on=<gain> factor=<n>` or `bonus=<n>`, exactly one of the two, joined by `concat` for the booster engine
  to read) and `damage-multiplier` (`ACTOR`: scales the damage a player takes; layers multiply within
  `DamageMultiplierSettings` `floor`/`cap`, written on the hit by `DamageContext.multiplyDamage` and applied by the damage
  listener on Bukkit and Hytale; an `invincible` player is denied first).
- `FlagTypes.effects(flag, holdableOnly)`, `FlagTypes.gate(flag)` and `FlagTypes.BOOSTERS`; `FlagDefinition` keeps a logic
  definition with the node it was written as (what is stored, shown and compared). `Effects.getPendingType(effect)`,
  `HeldPlayerState.releaseAll(holder, player)`, `RegionPlayerSession.getPaidGates()`.

#### Regions

- **`RegionCrossedEvent`**: posted once a crossing took effect, with the regions left, the regions entered, the
  player, from/to, the `MoveCause` and the native event; never cancellable. `RegionEnterEvent`/`RegionLeaveEvent`
  keep their "before the crossing, cancellable" role.
- **`RegionManager.of(owner)`**: a manager without storage, for `TRANSIENT` regions only - creating a `PERSISTENT`
  region there is a refusal in the `CreationResult` that says how to open the manager on a storage.

#### Groups

- **`GroupKindRegisteredEvent`**: `GroupManager.registerKind` posts it (after reading the stored groups of the kind, when
  the manager has loaded), so a plugin waiting for a kind no longer needs the first `GroupCreatedEvent`.
- **Group engine (`br.com.finalcraft.evernifecore.group`)**: `GroupManager.of(owner, storage)` keeps a plugin's groups in
  its own storage (collection `groups`; `of(owner)` holds TRANSIENT groups only and refuses a PERSISTENT one saying how
  to persist it); `GroupKind` declares cardinality (`ONE` refuses a second group of the kind on `add` and `join`), a roles
  ladder and flag defaults, registered before `load()` - a stored group of a kind not registered stays unread and is read
  when the kind registers. A `Group` has members with roles and an optional deadline, a transferable leader, invites with
  expiry, its own flag values (ACTOR: they follow the members) and the virtual membership (predicate, permission,
  `MembershipCheck`). The owner's `add`/`remove` and the player's `join`/`leave`/`accept` (a `GateResult` that explains a
  refusal) post `GroupMemberPreJoinEvent` (cancellable, `setDenyReason`), `GroupMemberJoinedEvent`, `GroupMemberLeftEvent`
  (with its `LeaveCause`), `GroupRoleChangedEvent`, `GroupLeaderChangedEvent`, `GroupInviteEvent`, `GroupFlagChangedEvent`,
  `GroupCreatedEvent` and `GroupDissolvedEvent` (with the last members). The core closes each plugin's manager on its
  shutdown, right after its regions. `GroupWorld` in `evernifecore-common-tests`. `GateResult.passed/denied(ctx, ...)`
  answer for a path with no gate in it.
- **Ephemeral groups, edges and the group lookup**: `Groups.ephemeral(owner, kind)` builds a TRANSIENT group with a
  `Roster` (`snapshot` of players or of a condition, or `live`: the sweeper takes in who starts passing and lets go who
  stops, `LeaveCause.ROSTER`), join/leave `Edge`s (`Edge.gate(gate)` paid on the way through and given back when the join
  is refused after it, `notify(EdgeAudience, text)` resolved per crossing and sent through the `Notifier`), `kickWhen`
  (`Group.kick(uuid, reason)` tells the player), `QuitPolicy` (LEAVE by default for TRANSIENT groups; one quit listener,
  on the bus only while such a group exists), `Dissolution.whenEmpty/after/at` (an emptied group's `GroupDissolvedEvent`
  carries the member who emptied it) and a `scope`; the same live behaviour on any group through its setters and
  `GroupOptions`. The region sweeper also sweeps every `GroupManager` (timed members,
  invites, timed flag values, dissolution times, live rules). `GroupLookup` answers across every manager and the
  `GroupProvider`s plugins register (`GroupManager` is one): `getGroupsOf`, `byId`, `getMembers`, `getLeader`,
  `hasOnlineMember`, `shareGroup`, `byScope`, and feeds the ACTOR layer of the flag resolution - a member joining,
  leaving or expiring, and a flag change of the group, invalidate the member's region session. `ProgressOwner.group(id)`
  (owner kind `group`, answered by the core), effect `evernifecore:dissolve-group`. `GroupWorld.notifier()`
  (`RecordingNotifier`) and `GroupWorld.player(name)` online on the test platform.
- **Group flags**: `deny-friendly-fire`, `max-members`, `share-xp`, `share-money`, `glow-members` - ACTOR flags a group
  (or a group inside a region) carries, applied by the core; `glow-members` needs 1.9+. `deny-friendly-fire` (not
  bypassable) denies a hit between two players who share a group of any provider, set on a place or on the group;
  `deny-pvp: TRUE` already denies every hit, `deny-pvp: FALSE` with it leaves PvP between different groups only.
  `max-members` (0 = no cap; also a `GroupKind` flag default) refuses `add` (false), `join` and `accept` with "is full
  (n/n, max-members)". `share-xp`/`share-money` give every other online member in range (`ShareSettings`: `radius` 50,
  `sameWorld`) a copy of `gain * fraction` of an `XpGainActionEvent` or a positive `money` change, under the caller
  `evernifecore:group/share-*`, never shared again; one listener, on the bus only while a group shares, and a platform
  with no XP source (Hytale) logs once. `glow-members` goes through the `IGroupGlowProvider` the Bukkit side registers
  on 1.9+ (`setGlowing` plus one scoreboard team colour per group; a player on another plugin's team keeps it);
  elsewhere it logs once. `Platforms.withGlow()` / `TestGlow` in `evernifecore-common-tests`.
- **`GroupNetwork` SPI**: `send(group, server)`, `getServer(player)`, `follow(group)` with `SendResult`;
  `Groups.network()` refuses with `GroupNetworkUnavailableException` (teaching `Groups.registerNetwork(owner, impl)`)
  until a plugin registers one, `Groups.hasNetwork()` tells beforehand, one per server; it leaves with its owner.
- **Group commands**: `/ecore group <player>` (permission `evernifecore.command.group`) reads every group of a player
  across managers and providers - kind, leader, the player's roles, member since and expiry, online/total, the group's
  flags with origin and time left, and `glow-members: unsupported on this platform` where nothing glows. The mountable
  `GroupCommandNode(manager, kind, permissionBase)` gives a plugin `create <name> [leader]`, `invite <group> <player>
  [ttl]` (5 minutes by default), `join <group>` (through the invite when there is one), `leave [group]` (the sender's in a
  ONE kind), `kick`, `promote`/`demote <group> <player> <role>`, `disband`, `info`, `list` and `flag <group> <flag>
  [value|-] [-t ttl]`, every message in EN_US and PT_BR.

#### Boosters

- **Boosters** (`br.com.finalcraft.evernifecore.booster`): `Booster.on(gain).factor/bonus.forOwner(...).lasting/until/during(season)`,
  `BoosterManager.of(plugin, storage)` keeps a plugin's boosters in its own storage (`ec_boosters`; `of(plugin)` in memory),
  `grant` posts a `BoosterGrantedEvent`, a booster past its end stops counting at once and a sweep drops it once a minute.
  `BoosterSource` SPI, stock sources by permission (`vip.booster.<gain>.<factor>`, the factors listed in `config.yml`
  `Boosters.permission-factors`, the largest held counts) and by the region flag `boosters`; `BoosterJoin` (sum of
  bonuses, max, product, cap) declared per gain with `Boosters.declareJoin` and swappable in `config.yml`
  (`Boosters.join.<gain>`) only within what the declaration accepts. `ExecutionContext.getMultiplier` joins them and the
  trace names each parcel. A booster multiplies at the source of the gain (`money` effect `boosted: true`), never inside
  `Currency.give`. A `Booster` is written in a config as `{on: money, factor: 1.5, owner: global, lasting: 1h}`.

#### Ranking

- **`ranking`**: `RankedList<T>` is the data half of a ranked list - id `owner:name` (`RankedList.of(plugin, name, type)`,
  or `anonymous(type)` for a list that depends on a command argument), a plain or `CompletableFuture` source
  (`source`/`sourceAsync`), ceiling, order, `addValue` keys and a `CachePolicy` (`ttl`/`none`/`manual`), with one
  `RankedSnapshot` shared by every reader. An async source never blocks the caller and keeps one read in flight; a failed
  read keeps the previous snapshot and is retried once per policy lifetime, not once per reader.
  `RankedPlaceholders.register(replacer, owner)` serves `%<prefix>_top_[list]_{n}_name|value|[key]%`, `_size`, `_total`,
  `_position` and `_age`; the core serves `%evernifecore_top_[owner:name]_...%`. `RankedLists.find`/`ownedBy`/`closeOwnedBy`
  (run at the owner's shutdown).

#### Notifications and HUD

- **`IPlatform.getHud()`**: the `notify.IHudAccess` seam - action bar, title, boss bar (with progress), sidebar, toast,
  quest tracker, sound and compass - with `supports(Capability)`; a call of a capability the platform lacks throws.
  Bukkit answers by version (action bar and title above 1.7.10 or with NecroTempus, boss bar from 1.9, toast from 1.12;
  sidebar, tracker, sound and compass everywhere), Hytale has title, toast, tracker and sound. `HudSounds` names four
  portable sound aliases. `common-tests`: `Platforms.hud()` / `hudWithout(...)` / `hudAccess(...)` and
  `TestPlatform.getTestHud()`; `PlatformConformance` checks that every unsupported capability refuses.
- **Notifications**: `notify.Notifier` delivers a `Notification` through a chain of channels - chat, action bar,
  title, sound, boss bar (with progress), sidebar, toast and the quest tracker - taking the first step the platform
  supports (`Settings.Notify.chains.<kind>`; defaults: action bar for progress, title + sound for completion, boss bar
  for the tracked quest; `Settings.Notify.durations.<kind>`). A chain with no supported step fails loud at load
  (`Notifier.validate`), and a misspelled channel in the config fails the boot naming the key. Channels are a
  `TypeRegistry` (`Notifier.register`); a player who quits is forgotten by every channel, and a queued channel writes
  only to the platform it started on.
- **Waypoints**: `waypoint.Waypoints.show(player, waypoint)` points a player at a position, a region or a moving
  target (`WaypointTarget.at` / `region` / `following`) through every supported channel the waypoint asks for -
  compass and particle path in the core, and on Bukkit a hologram only that player sees (DecentHolograms or
  FancyHolograms) and a web-map marker everyone sees (BlueMap, dynmap or squaremap), both by reflection and soft-depend.
  The target is read again every `Settings.Waypoint.refresh-ticks`; a target that is gone, a duration that ends, a
  quit or the owner's shutdown hides it. None of its channels supported -> `WaypointException` naming them and the
  platform (`Waypoints.validate` is the load-time check). Channels are a `TypeRegistry` (`Waypoints.register`);
  `Settings.Waypoint.channels` (default `compass`, `particle-path`), `refresh-ticks` (10), `particle-path-length` (16).

#### PlayerData

- `PlayerController.getRemoteSignal(sectionClass)` answers how this server hears another server's write to a section's
  rows: `RemoteSignal.LIVE` (a cache-sync covers the collection), `CONFLICT_ONLY` (a shared network backend without one:
  only the next flush conflict tells) or `NONE` (file, H2, memory). A plugin running on several servers decides how
  careful a debit must be by it.
- `PlayerController.findSections(sectionClass, uuids)`: the stored rows of a known set of players in ONE backend read by
  key, never filling the cache (the key needs no `@Indexed`, unlike `querySections`) - a clan page over its members.
- **`PlayerController.getAllSections(cls)`**: every stored row of a `PRELOADED` section, from memory (transient defaults
  left out); any other lifecycle refuses and names `.lifecycle(SectionLifecycle.PRELOADED)` and `querySections` as the
  ways out.
- **Section hooks for a network**, on every `PDSection` and `AccountSection`: `onFlushed()` (this row was written; not
  for a row that lost an optimistic race), `onRemoteChange(ChangeEvent)` (another server wrote or deleted it, told by the
  multi-server cache-sync before the cell goes stale; never for this server's own writes), `getLockVersion()` and
  `readStoredVersion()` (one key+version read of the backend). The remote hook needs EveryDatabase 1.5.1
  (`CacheSync.onRemoteChange`); a throw from either hook is logged and swallowed.

#### Config and locale

- **`LocaleOverlay`**: per-locale translation files for the text of a plugin's YAML definitions
  (`localization/overlay/<LOCALE>.yml`, flat keys on the stable path `<definitionId>.<path in the definition>`).
  `LocaleOverlay.of(plugin).register(id, root[, textKeys])` marks the text leaves (`DEFAULT_TEXT_KEYS` by default);
  `text(id, path, locale)` answers the overlay file, then an inline language map on the leaf (`{EN_US: ..., PT_BR: ...}`),
  then the plugin's language, then the author's text. `/ecore i18n export <plugin> <locale>` (`OverlayExporter`,
  permission `evernifecore.command.i18n`) writes the missing paths with today's text for a translator and never
  overwrites a translated one. A plugin's overlay is dropped at its shutdown.

#### Scheduler and time

- **`ECScheduler.repeatAsync(task, delayMillis, periodMillis)`**: a repeated async task with a `RepeatingTask` handle that
  cancels it; a run that throws is printed and the next one still comes. It runs through the same `Backend` as
  `scheduleAsync`, so `TestClock` drives it.
- **`time.Window` and `Season`**: daily, weekly, monthly (29-31 clamp to the month's last day), 5-field cron and season
  windows in a `ZoneId`, with `currentStart`/`nextBoundary`/`isOpen`; daylight-saving safe (a boundary in the spring gap
  moves forward, one in the autumn overlap takes the first occurrence). `Window.parse` reads `daily at 04:00`,
  `weekly on monday at 18:00 zone Europe/Lisbon`, `monthly on 1`, `cron 0 4 * * 1` and `{season: {id, from, to, zone}}`;
  a cron that can never match is a parse error.

#### Common utilities

- **`FancyText.raw(String)`**: a piece that renders its text as written - no `&` colour translation, no `${key}`
  resolution - for player-typed text inside a line with hover/click (`FancySegment.isRaw()`).

#### Bukkit platform

- **`FCommandSender.canSee(FPlayer)`**: whether the platform hides that player from the sender (Bukkit `canSee`,
  Hytale `HiddenPlayersManager`; the console sees everyone). `TestFPlayerSender.hide(FPlayer)` in `common-tests`.
- **The console filter is a provider**: `ECConsoleFilter.global()` asks one `IConsoleFilterProvider` for every
  console line; the default `CORE_COMMANDS` hides the echo of `/ecdcmd` and `/ecpage`, and a plugin (FinalConsoleFilter)
  replaces it with `setProvider`/`removeProvider`. On Bukkit the core installs `ECBukkitConsoleFilter` on the Log4j root
  logger at enable and removes it at shutdown - the hook it never installed before. `ECBukkitConsoleFilter.applyFilter()`
  is gone (`install()` is the core's).

#### Hytale

- **The Hytale `inventory-readers` conformance case**: in a live Hytale server, five stone in the bot's active hotbar
  slot are what `getHeld` reads, `getContents` lists them, and `roomFor` has room that is gone once every slot is full.

#### Test kit

- **A strict double's refusal that the core only reported fails the world** (test kit): `notConfigured` throws
  `PlatformNotConfiguredException` (still an `UnsupportedOperationException`), and `ECoreTestWorld` watches the global
  bus's exception handler for it: `close()` fails with the refusal's message, which names the builder call. A product
  test that hit an unconfigured `Platforms.strict()` call inside a subscriber used to stay green with a log line.
- **`PlayerDouble.getTitles()` / `getActionBars()`** (test kit): the titles (`PlayerDouble.Title`, `Title.CLEARED` for a
  cleared one) and action bars a chest test's player was shown through the Bukkit API.
- **`BukkitScreenWorld.withEconomy(economy)`** (test kit): the chest test's economy, the same form as
  `ECoreTestWorld.withEconomy` (`Economies.inMemory()...build()`), put back on `close()` - no more registering an
  `IEconomyProvider` by hand. Its `PlayerDouble` answers `getStorageContents`/`setStorageContents`, so
  `FCInventoryUtil` counts, finds and takes items from the player of a chest test: a whole sale runs on the real chest.
- **`BukkitScreenWorld.install(dir, platform)`** (test kit): the chest over
  the lenient platform adjusted by a `UnaryOperator<Platforms>`, the same form as `ScreenWorld.open(dir, platform)` -
  `Platforms::capturingCommands` for a button that runs a command as the player, `p -> p.parsingWith(...)` for a
  placeholder.
- **`CountedGoods.refuseGives(why)`** (test kit): goods whose give throws, for the path where a trade must refund and
  refuse.
- **`RecordingRenderer.refuseNextOpen()`** (test kit) refuses exactly the next open and opens the ones after it, so a
  test tells "the screen on top was refused" from "the way back was refused"; `refuseOpens(true)` still refuses every
  open.
- **`ScriptedStorage.releaseNewestWrite()`, `heldWrites()` and `lastLanded(collection, type)`** (test kit): a held
  backend can let its writes through newest first, one at a time, and a test reads which entity the backend took
  last - for code that must survive writes completing out of order. `releaseWrites()` releases in arrival order.
- **`evernifecore-minecraft-tests` ships the chest test kit**: `BukkitScreenWorld` (`install`,
  `over(ScreenWorld)`) and its doubles (`PlayerDouble`, `SurfaceDouble`, `SchedulerDouble`, `ScreenEventBus`,
  `ClickSimulator`) move to the published test fixtures as `testing.minecraft.screen`, so a plugin's test opens the real
  `ChestScreenRenderer` over a described server and reads the names and lore it drew.
- **`Plugins.fakeOther(name, dir)`** (test kit): the `ECPluginData` of a second fake plugin (the owner of a currency
  or a flag) without replacing the extractor the test world installed; `fakeCore` is now `fakeOther("EverNifeCore", dir)`.
- **`LogicWorld.rebootPlayers()`** (test kit) writes every dirty PlayerData row and drops the offline players' sections
  from the cache, so their next load reads them back from storage.
- **`ECoreTestWorld.withCorePluginData(data)`** lends the core its own plugin data (`EverNifeCore.getLog()`, the core's
  debug modules) for the life of the world; `EverNifeCore.onLoaderInstantiate(null)` clears it. `-Dec.debug=LOGIC,QUESTS`
  on a test run switches those debug modules and the core's debug on in every world.
- Engine: `Platforms.withInventory(slots)` registers a `TestInventory` as `evernifecore:inventory` for the life of the
  world; `LogicWorld.deliveries()` (an in-memory PlayerData layer) and `LogicWorld.auditLog()`;
  `ScriptedStorage.inMemory()`.
- **`ActionWorld` in `common-tests`**: one plugin's actions against the test doubles - `pre`/`post` as a native listener
  does them, the contexts they carry, `isNeeded(source)` and the owner's `provenance()` on the world's storage.

### Fixed

#### Quests

- **Quest effects and rewards run after the owner's lock**: `on-start`, `on-complete`, `on-fail`, `on-abandon`, a
  stage's `on-complete` and the reward rules wait until the engine let go of every owner's lane, as `on-match` already
  did. A player's completion starting a group quest while that group's completion started a quest for the player no
  longer leaves the two waiting for each other forever.
- **A cancelled QuestCompletePreEvent no longer replays the stage**: the stage's on-complete effects, StageCompleteEvent and
  presenter run once (`QuestState.isStageClosed()` remembers it across a restart); only the move after them is retried by
  the sweep.
- **on-version-change applies everywhere an older instance appears**: to states read from the storage (`load()`), to a
  player's section at login and to a definition registered after a restart - not only to a hot re-register.
- **A failed, abandoned or expired quest can be offered again** (offer and start agree), `getStatus` reads it AVAILABLE
  while the quest takes new instances (the raw status stays on `QuestState`), and a quest past its expires-at refuses
  start and offer with `Reason.WINDOW`. An offer starts from a fresh state that keeps only the completion count.
- **QuestEngine.offer resolves a group quest asked for a player** to the player's group, as start does.
- **An objective's on-match effects run once the owner's lock is released**: an effect that takes another owner's lock
  (a start-quest of a member's quest) no longer nests it inside the first.
- **Two quest engines can no longer deadlock each other**: the owner's lock is one monitor per owner shared by every
  engine, so a `requires`, `quest-completed` or `quest-status` read of another plugin's quest re-enters the lock already
  held instead of waiting on an engine that waits back.
- **An objective's costs are taken only when the match counts**: a cancelled `ObjectiveProgressPreEvent` (or a delta
  set to 0), or an objective already done, charges nothing; the costs are paid after the pre event, in one place for
  actions, crossings and `QuestEngine.progress` - which now pays them too.
- **`QuestDefinitions.parse` names the key in every error**: `gate`, `requires`, `fail-when[i]`, `repeat`,
  `rewards[i]`, `on-start/on-complete/on-fail/on-abandon[i]`, and for an objective its stage too
  (`Quest 'x', stage 'dig', objective 'iron' key 'mode': 'bogus' is not a progress mode - write count or each-match.`).
- **`quest list` and the quest journal obey `meta.visibility`** (`QuestMeta.Visibility.lists`): `secret` lists once it
  is no longer LOCKED, `hidden` once started (not LOCKED, AVAILABLE nor OFFERED).
- **A `quest-status` loop between gates answers LOCKED** where it closes and logs the chain once, instead of a
  `StackOverflowError` in every list and placeholder.
- **A group or global quest's gate is checked and paid with the member who starts it**: a `permission` or item gate no
  longer denies the member who holds it. A money cost still takes from the owner's wallet.

#### Dialogue

- **`DialogueScreen` checks each option's gate once per redraw**: the one check a `Choice` makes decides whether it
  is hidden (new `Choice.hiddenUntilPassed()`), disabled with its reasons or enabled with its costs - before, a hidden
  option was checked three times per redraw and a visible one twice, each check posting a `GateCheckEvent`. A
  `Choice` now dresses the name and lore itself: a name with no colour of its own reads green when it can be picked
  and grey when not, a pass adds the costs as the last lore line, and a failure leaves the reasons to the renderer
  (the dialogue no longer bakes them into the lore).

#### Menus and shops

- **A shop button whose goods throw tells the player, with or without a confirmation**: a `Goods.give` that throws no
  longer turns `Transactions.buy`/`trade` into an `IllegalStateException`; the price still goes back, the plugin's log
  gets the exception, and the trade answers the new `TransactionResult.Failure.NOT_DELIVERED` ("... could not be handed
  over; what you paid went back."), which the menu's deny text tells the player. Before, a direct click only logged it
  and a confirmed one lost it inside the confirmation's callback. A trade that breaks in `OfferButtons` is logged severe
  on the menu owner's log and the screen redraws.
- **A sale never takes worn armor or the off-hand**: `McInventoryDestination.count` and `take` read the main
  inventory (36 slots) like `getContents` and `roomFor` already did; on 1.9+ `getContents()` carries armor and the
  off-hand after them, and a `sellHand`/`sellAll`/`ALL_HELD` by matcher could count and take a worn chestplate. An item
  price line (`ItemLine.asCost`) counts the same way, so worn armor no longer pays for a purchase.
- **`ChestItems` reads the `minecraft:` prefix in any case**: `MINECRAFT:STONE` is drawn as stone, not as the
  placeholder barrier.
- **A fractional total on an item price line is refused by `Quote.setTotal`** with the rule in the message, instead of
  an `ArithmeticException` out of the click that left the player reading nothing.
- **A `TransactionPreEvent` listener that raises the quantity is held to the limit, the room and the items**, and a
  limit counter that could not count the trade is logged severe and audited instead of staying silent.
- **`Transactions.sellAll` and `sellHand` sell up to the offer's limit** instead of refusing the whole lot with
  `LIMIT_REACHED`; `sellHand(HELD_STACK)` with less than one unit in hand answers `NO_ITEMS` and takes nothing.
- **A confirmed offer confirms the trade it makes**: the question names the resolved quantity and its total
  (`Sell 30x Diamond for 300 coins?`) and a yes trades exactly that quantity, and `Quantity.ASK` asks the number before
  the confirmation. An offer where nothing fits skips the question and answers the trade's own refusal.
- **A menu's open gate is paid after its screen opened**: an open the platform refuses (the player is asleep, another
  plugin cancelled it) no longer charges; the gate is still checked first, so a player who cannot pay reads why and
  nothing opens. `ScreenNavigation.open(current, next, args, admit)` is the hook: `admit` runs once `next` holds the
  window, and a refusal from it takes `next` back down.
- **`Transactions.quote` prices a per-player or per-group limited offer for a context without that owner**: a catalog
  priced from the console or a server-wide screen gets the totals and every other check, without the limit, instead of
  an `IllegalStateException`; `buy`/`sell`/`trade` still refuse with it. New `LimitScope.findOwner(ctx)` (null when the
  context has no owner of that scope); `ownerOf` keeps throwing.

#### Screens

- **A `Choice` over an icon with a language block shows its state colour**: the `§a` (enabled) / `§7` (disabled) of a
  name with no colour of its own is put on the text the viewer reads - `Icon` applies it after the block and the
  placeholders - where the block used to replace the name without it.
- **A disabled native item with no name keeps its vanilla name in a chest**: the grey `§7` it was given as a name, and
  the empty name an unnamed item was written with, are no longer written.
- **A layout title the file does not carry is coloured**: the `@ScreenLayout` title a per-language read falls back to
  translates `&` codes like the file's.
- **A `Choice` over an icon with a language block shows its cost line**: the line goes under the text the viewer reads
  (`Icon` trailing lore), where the block's lore replaced it.
- **A player's item keeps its own name and lore in a chest screen.** `ChestItems.specOf(stack)` carries the stack's
  name and lore as the spec's text; it carried none, and drawing the stack wrote an empty name over the player's.
- **A chest screen that goes away closes its window on Bukkit.** A `back()` out of a root screen (CONFIRM/DENY of the
  confirmation included), `Screens.closeAll()`/`closeOwnedBy()` and a failed open released the view first and then
  looked the player up through it, so `closeInventory` never ran: the chest stayed up unguarded, its icons could be
  taken, and an editable area's items, already read back into the store, could be taken a second time. The window now
  keeps its viewer's id. A step back whose screen underneath is refused its window, and a refused `replace`, close the
  window they left behind too.
- **A slot whose item did not change still reaches the renderer when its element state did**: a `ProgressBar` whose
  ratio moved, or an element turning disabled with the same item, sends its patch. The commit compared only the
  drawn item, so a renderer that draws by element kept the old ratio.
- **`ScreenNavigation.replace` of a screen set aside swaps it in place**: the replacement waits set aside where the
  old one was (inheriting what it owed its opener), the screen on top keeps its window, and stepping back from the top
  lands on the replacement. It used to push the replacement on top, taking the window of the screen the player was
  looking at. New `NavStack.replace(old, next)`, `contains` and `remove`. A refused replacement drops the old screen
  from the chain and cancels its answer.
- **The chest renderer draws a disabled element**: a `Choice` whose gate fails (any element the view paints disabled)
  shows its name grey, unless it has a colour of its own, and its reason as the last lore lines in red - before, the
  chest drew it exactly like an enabled one. A `Choice`'s reason holds one failure per line.

#### Logic

- **A custom variable is read under its row's monitor** (`CustomVariables.CustomVariable.read`, and the snapshot the
  writer takes): a value and the window it was set in are read as one pair, never a new value with an old window.
- **`AuditLog.of(owner, storage)` closed and reopened the log on every call**: `AuditRetention` compared by identity and
  the two-argument form builds a new `days(30)` each time. Retentions are now equal by value (`equals`/`hashCode`), so
  opening the log again with an equal retention returns the one already open.
- **`CustomVariables` handed the live row to the backend**: a `set` racing an earlier write could store a half-changed
  row, and two writes landing newest first left the older value. It now writes like contributions and dynamic values -
  a copy taken under the row's monitor, one write per key at a time (`logic.value.RowWriter`, now public).
- **Two first `CustomVariables.define` of one variable at once no longer throw**: the define is one atomic step, so
  every thread racing to define a variable gets the same instance and only the one that created it registers its
  variable type - before, the loser threw `already registered`.
- **Contributions and dynamic values no longer leave the backend a write behind**: two changes of one row whose writes
  completed out of order left the older snapshot in storage until the next change. Each row now has at most one write
  on its way, and a change made meanwhile writes the row's latest state once that one lands (`Contributions`,
  `DynamicValues`); the row's monitor is held only for the copy.
- **A delivery no longer drops what failed on the claim**: an effect of the core that runs and fails on a claim (a
  currency that is not registered or cannot pay, an inventory that is not there) stays in the delivery, is logged, and
  is tried on the next claim, instead of being dropped as delivered. The `money` effect and cost treat an unregistered
  currency as one that cannot pay right now: the effect is audited `EFFECT_FAILED` (logged once per id), the cost's
  test fails saying what to do, its `take` answers false and a refund throws.
- **A `Contribution` deposit no longer locks the contribution while it reaches the wallet or the inventory**, so a reader
  on the player's thread (a menu, a placeholder reading `getTotal()`) never waits behind a deposit that is waiting for
  that thread. What a racing deposit took past the target is given back through the new
  `ContributionRequirement.giveBack(ctx, amount)` (a currency back to the wallet, items to the inventory and the rest
  as a delivery; a failure is audited `REFUND_FAILED` and logged severe). The row a `Contribution` or a `DynamicValue`
  hands the storage is a snapshot, and reopening `Contributions`, `DynamicValues` or a `BoosterManager` on another
  storage waits for the writes of the one it replaces. The test kit's `ScriptedStorage` captures the last `save` per
  collection (`lastSaved`) and can hold the writes (`holdWrites`/`releaseWrites`/`pendingSaves`).
- **`Cooldown.seed(lastUseAt)` counts one use in the window of that instant** for a limited policy, so an adopted
  claim of today leaves one use fewer; a use seeded in an older window counts nothing now and leaves the current
  window's count as it is. A caller that did `tryUse()` + `seed()` to count it now counts it twice.
- **The `currency` of the stock `money` cost and effect resolves `{variables}`** when it runs
  (`currency: "finalpoints:{points-currency}"`); `toString` keeps what was written.
- **`Effects` no longer audits `EFFECT_APPLIED` after an effect audited its own `EFFECT_FAILED`**: an effect that
  refuses (`open-screen` without a player, a `money` effect the wallet refused) reads as failed only, not as both.

#### Actions

- **Plugin teardown drops the `ActorHolders` providers the plugin registered** (`onECPluginShutdownPre` and
  `ECPluginManager.removePluginData`), so no holder of a gone plugin joins a resolution.

#### Flags

- **A flag that cannot act in full logs its line once**: `FlagRegistry` remembers the line each flag last logged and stays
  quiet on a re-check that does not change it. Hytale declares its sources (`ActionSupport.declare`) and then its missing
  player-state capabilities, and each of those used to repeat every flag's line (`force-fly`, `track-changes`, both
  `*-fake-players`) in the boot log.
- **stay-in-region closes when its duration ends**: the engine schedules one check for that moment on every crossing into the target; the 60 s sweep is no longer what notices it.

#### Regions

- **region: a failed re-read of an owner already loaded says it kept its regions** ("are loaded from an earlier
  read; the re-read failed ...") instead of "did not load after 1 try", in the future and the log.
- **region: the placeholder cache never re-admits a removed region**: a caller still holding the removed
  `Region` is answered, and the answer is not kept. `Region.isAttached()` (live in its manager) is public.

#### Groups

- **A `GroupProvider` that throws no longer breaks the group lookup**: `GroupLookup` asks every provider a plugin
  registered inside its own guard, so one that throws counts as one that does not answer - `getGroupsOf`, `exists`,
  `getMembers`, `getLeader` and `getHoldersOf` go on with the others, and the damage, rewards and quests that ask a
  player's groups keep working. The server is warned once per registered provider, naming its plugin and the exception.
  The core's own `GroupManager`s are not shielded.
- **A group's `stay-in-region` is measured on its members**: the new `presence` param says when the group is inside -
  `all` (the default) while every online member is, `any` while one is; no member online is outside. Any member's
  crossing and the sweep measure the group, so a party standing still in the region completes; before, only the member
  who crossed was measured and the sweep skipped group quests. A player's quest ignores `presence`.
- **A group kind's flag default now reaches the flag resolution**: `Group.getFlagValue` answers the kind's
  `flagDefault` when the group sets nothing, so a kind that defaults `deny-friendly-fire` (or `invincible`,
  `damage-multiplier`) acts on its members; before, only `getEffectiveFlag` saw the default and the resolution read the
  flag's own default instead. The group's own value still wins.
- **`glow-members` glows a member who logs in and stops glowing one who quits**: the quit unglows while the player is
  still online, so no `Glowing` tag rides the logout and comes back after the flag went away. Nothing listens while no
  group glows.

#### Economy

- **A currency announces the balance before at its own scale**: `AbstractCurrency.take`/`give`/`transfer` round the
  amount by the currency's `NumericSpec` before the wallet moves, so a `take(0.015)` on a scale-2 currency at `100.00`
  posts a `BalanceChangeEvent` with `before = 100.00` (not `99.995`) and the response carries the `0.02` that moved.
  An amount that rounds to zero is a successful no-op, like zero.

#### Boosters

- **`PermissionBoosterSource` no longer grants the largest factor to every op**: a `vip.booster.*` node counts only
  when it is set (`FCommandSender.isPermissionSet`, new) and granted, never by the op wildcard of Bukkit. A Hytale
  operator still gets it: its `hytale:Admin` group grants `*`, which is a set node. `TestFPlayerSender.op(true)`
  answers `hasPermission` true to every node and `isPermissionSet` only for what `grant` gave.

#### Notifications and HUD

- **A title or an action bar sent with no core plugin running** (a test server) tried the Adventure bridge first,
  which cannot be built without the plugin, and an action bar ended dropped with a SEVERE. Both now go straight to the
  Bukkit API there (`player.sendTitle`/`resetTitle`, `player.spigot().sendMessage(ACTION_BAR, ...)`), as chat already
  did; `FCMinecraftAdventureUtil.isAdventureAvailable()` tells the two cases apart.
- **A message to a player arrives when no core plugin is running** (a test server, `BukkitScreenWorld`): without the
  Spigot chat API and without `EverNifeCoreBukkitPlugin.instance` it goes out as legacy text through
  `Player.sendMessage(String)`, where building the Adventure bridge threw a `NullPointerException`.

#### PlayerData

- **PlayerData on the memory and file backends keeps a real lock version.** The current EveryDatabase 1.5.1 makes
  the in-memory, local-file and grouped-file backends check and advance the version of a versioned section like SQL and Mongo do: a
  section adopts version 0 on its first write, each flush moves it by one, and a write behind another server's lands
  as a conflict that resolves by `ADOPT_WINNER` instead of silently overwriting it.

#### Config and locale

- **Colour codes written with `&` in a layout file are translated again**: `name:`, `lore:`, the `Locale` blocks
  and `settings.title` of a `guis/*.yml` read `&a` as `§a`, as every layout did before the screen layer took over
  reading them. A `§` written in the file is kept, and a seeded file now writes its colours with `&`.
- **`FCColorUtil.colorfy` translates only an `&` that starts a colour code**: `Tom & Jerry` stays text instead of
  becoming `Tom § Jerry`.
- **The locale scanner tells a command class scanned by hand** that its `@FCLocale` live in the `@FinalCMD` annotations
  and are read when the command registers, instead of only "has no fields of LocaleMessage.class".
- **An icon read back from `guis/<Layout>.yml` keeps the fallbacks its field declared**: the file holds only the
  primary item, and re-reading it dropped the rest, so from the second boot `CONFIRM`/`DENY` drew a barrier instead of
  the lime/red wool on a server without the mod items. The same for a state's `DisplayItem`. New
  `Icon.setFallbacks(List<ItemSpec>)` and `Icon.getStateFallbacks(name)`.

#### Commands

- **An object-node argument with a double quote left open** (`a="b c`) was read as if closed at the end. It is now
  refused, and the message says to close the quote after the value or to write a JSON object.

#### Scheduler and time

- **`FCTimeFrame` formats before the core locale loads** (a test world, a plugin's static init): its words fall back to
  English where the formatting threw a `NullPointerException`, so a screen with a time in its text no longer needs
  `FCLocaleScanner.scanForLocale(FCTimeFrame.class)` first.

#### Plugin lifecycle

- **`IECPluginBootstrap.runECPluginShutdown()` runs every step when one throws**: a failing Pre, main or Post hook no longer skips the hooks after it, `closeOpenFileLoggers()` or the unpublish of the instance; the failure is rethrown once they ran.
- **A plugin that leaves releases everything, by either exit path**: the shutdown hook (`onECPluginShutdownPre`) and
  the plugin-disable path (`ECPluginManager.removePluginData`) now run one list of releases - boosters, audit log, flags,
  currencies, destinations, parsers, commands, listeners, screens, prompts, menus, cooldowns, variables, values,
  contributions and the rest - each step on its own, so one that throws is logged on the plugin's log and the rest still
  runs. A plugin that leaves without its shutdown hook no longer keeps multiplying gains through its boosters or writing
  audit entries to a closed storage. `ArgParserManager.unregisterAll` of the core keeps the builtin parsers.
- **A plugin that fails before EverNifeCore enables no longer takes the core down**: a section registered by a plugin
  whose enable failed ahead of the core (its jar already closed) is dropped with a SEVERE line naming the plugin, and the
  core and every other section boot; before, `PlayerController` died binding it (`IllegalStateException: zip file closed`)
  and every plugin on the core failed with it.

#### Common utilities

- **`FancyFormatter.getText()` returns the text of every piece**, concatenated in order; it returned only the last
  piece's, so a joined `GateResult.explain().getText()` (and every text read that way) lost all but its last failure.
- **`RegexReplacer` manipulators keep a deterministic order**: longer prefix first, then more `_`, then registration
  order. Two tied templates no longer swap priority with every later `addManipulator`, and both overloads sort by the
  same rule.

#### Bukkit platform

- **The console filter comes off on 1.7.10**: its undo called `Logger#get()`, which the log4j 2.0-beta9 of a 1.7.10 server lacks, so the core shutdown ended in a `NoSuchMethodError` and a `/reload` left one more filter installed. It now reaches the `LoggerConfig` through the configuration of the logger, on every log4j.
- **`FCItemFactory.from("minecraft:<id>")` builds without an NMS bridge** (a unit test, an unsupported server): a vanilla
  id without snbt resolves through the Bukkit `Material` of the same name; any other id is refused with an
  `IllegalArgumentException` that names the Bukkit material to write instead, where the build threw
  `UnsupportedOperationException`.
- **`ComparableItemComplex` on a server with no NMS bridge** (`NMSUtils.isSupported()` false, a unit test) threw from
  NBT-API on construction; it now reads no tag there (`getNbtCompound()` is null) and compares by what Bukkit answers
  (`ItemStack.isSimilar`), so `FCInventoryUtil.getAmount`/`contains`/`removeFrom` work with it.
- **`FCItemUtils.getLocalizedName` answers without an NMS bridge** (an unsupported server, a unit test): it reads a name
  off the material (`DIAMOND_SWORD` -> "Diamond Sword") where it threw `UnsupportedOperationException`.
- **minecraft: an `ECEvent` builds in a JVM without a Bukkit server** (synchronous: there is no other thread), so a
  plugin's unit test posts one on the global bus without the Bukkit event rig. **`PluginListener` cleans up after a plugin
  disabled before the core enabled** - one ahead of the core in Bukkit's enable order and disabled now loses its sections,
  protections, PAPI expansions and plugin data, as a disable heard live would; a plugin after the core and a name Bukkit
  does not know are left alone.
- **Player tab-complete no longer reveals vanished players**: the `FPlayer` and Bukkit `Player` parsers, and the
  online form of the player-data and `UUID` parsers, list only the players the sender can see.
- **Mohist subscribes on the buses a plugin hands in**: `ForgeListener.registerListener(plugin, listener, bus...)` on
  Mohist 1.16.5 puts the handlers on each modern bus passed (Pixelmon's `EVENT_BUS` included) instead of Forge's main
  bus, where a mod's own events never arrive; a 1.12.2 bus is heard through Mohist's Bukkit mirror, and no bus means
  Forge's main one, as before.
- **A plugin's PlaceholderAPI expansion is unregistered on its disable** (Bukkit): a runtime disable/re-enable no
  longer leaves the old expansion answering. Best effort - a PlaceholderAPI build without unregister (1.7.10) keeps it
  until a restart, with a warning.

#### Hytale

- **Hytale: `HyPAPIIntegration.isPresent()` asks whether PlaceholderAPI is enabled, every time**, like the Bukkit side: only
  the classpath probe is cached (`isApiOnClasspath`), and the answer comes from `IPlatform.isPluginEnabled("PlaceholderAPI")`.
  An answer given before PlaceholderAPI started, or after it shut down, no longer sticks.
- **Hytale: a hammer, bucket, hoe or light used inside `deny-interact` is now denied.** The interaction-start System
  judges the block the client aimed at (or the entity), read from the chain's packet data; the context's target meta
  it used to read is only filled by the server after the event, so the System never saw a target.
- **Hytale: `spawn-point` after a real death.** The flag's teleport is put once the server's own teleport has left the
  player (checked tick by tick, up to two seconds), instead of replacing it in the same buffer, where the server's
  teleport system ignored the replacement. Past the wait it is dropped with a warning.
- **hytale: an environment block break reaches the track-changes journal and `BreakActionEvent.Post`; spawn-point
  teleports the respawned player.** A System hears `EnvironmentBreakBlockEvent` (fire, a harvest nobody did), keeps the
  block in the journal and posts a BREAK by `environment:break`; the event is not cancellable, so no flag denies it.
  `spawn-point` sends the player to its point once the server's own respawn moved him (immediately for a `RespawnEvent`
  with no death behind it).

#### Test kit

- **A `BukkitScreenWorld` closing removed a core it had not registered** (test kit): a core already registered when
  it was installed is now left registered on `close()`; one it registered itself is removed as before.
- **`Plugins.forget(Plugins.CORE)` after a `Plugins.fakeCore` that found a core already registered** (test kit; a
  `BukkitScreenWorld`'s, another world's) removed that core from `ECPluginManager`. `fakeCore` still hands out the
  registered one, and `forget(CORE)` now leaves it with whoever registered it; a core `fakeCore` built itself is
  forgotten as before.
- **`LogicWorld` beside another world**: it puts the stock on a core plugin data the test already built (and leaves it
  there when it closes), and adds or takes only its own players on the platform's online list instead of replacing it,
  so a `GroupWorld` (or `RegionWorld`) open next to it keeps its players.

### Changed

#### Quests

- **The quest engine refuses another owner's lane inside one it holds** (`QuestEngine`): a subscriber of a quest event runs
  inside the owner's change, and one that calls the engine for another owner gets an `IllegalStateException` telling it
  to leave the thread (`ECScheduler.runAsync`), where two such threads could wait for each other forever. Calling back
  for the same owner is unchanged.

#### Menus and shops

- **Trade texts in the player's language**: every text `Transactions` writes for the player - the refusals (no room, not
  held, cannot be sold, catalog line, called off, nothing in hand, nobody buys, a price line not paid), the quantity
  prompt and its errors - and `TransactionResult.describe` ("Bought 3x sword for 30 coins") are core locale messages
  in `EN_US` and `PT_BR`, read in `ExecutionContext.getLocale()`; they were English only. `SellAllResult`'s
  constructor is public. Engine: `Menus` loads the trade texts.
- **`ItemMatcher` reads name and lore when asked**: `plainOnly()` refuses an item with a name or lore of its own and
  `exact(ItemSpec)` wants its very name and lore; `of(id)` still looks at the material only. Both platforms' inventories
  now match on the whole description.
- **`InventoryDestination` exposes the inventory**: `getContents(player)` (main inventory, described), `getHeld(player)`
  and `roomFor(player, item)` join `count`/`take`, implemented on Bukkit, Hytale and `TestInventory`.

#### Screens

- **Text written in code reads `&` as colour, as text in a file does**: `Screen.title` (both forms, and so
  `ConfirmRequest.of`, `RankingRequest.title` and `Menu.Builder.title`), `Icon.displayName` and `Icon.lore` colour
  `&` codes and `&#RRGGBB`. A value put in later - an opener's `{0}`, a replacer, a placeholder - is never coloured.
- **`Icon.displayName`/`lore` replace the icon's language block**, so `DefaultIcons.info().displayName("x")` draws
  "x" and is accepted in a layout field without `@FCLocale`; a field with `@FCLocale` and a `.displayName()` is still
  refused ("names the same icon in two places").
- **`ConfirmScreen<L extends ConfirmLayout>` is extensible**: `protected ConfirmScreen(L layout, ConfirmRequest)`, and
  `ConfirmScreen.of(request)` returns `ConfirmScreen<ConfirmLayout>`. A plugin's own confirmation extends it over a
  layout that extends `ConfirmLayout` and keeps the shift-click of a dangerous request, the paid gate and `{cost}`.
- **`Screens.closeAll()` and `Screens.closeOwnedBy(owner)` run from any thread**: each screen closes (and each one
  set aside is released) on its renderer's thread, inline when the caller is already there, and the call waits for
  them up to 5 s, naming in a SEVERE line the viewers whose screens did not close. On Hytale the shutdown thread used
  to run every `onClose` itself, off the screen thread the screen lives on.
- **`ScreenSurface.suspended()` tells the window its view was set aside** (a prompt asks, or a screen opened on top):
  a renderer that is not the chest now hears it. The chest closes its inventory there, a tick later and only if the
  player still has it open - a screen or an anvil opened on top keeps its window and the cursor where it was - instead
  of the chat prompt channel closing it; a click on that chest in the tick between is cancelled.
  `RecordingSurface.isSuspended()` records it.
- **Prompts have one registry and an anvil channel**: `PromptRegistry.get().ask(view, spec)` keeps the one pending
  question per screen (set aside and given back, timeout on the screen's clock, a second question cancels the first,
  `QUIT` when the screen is released mid-question, delivery on the screen's thread) for every channel; `PromptKind`
  (`PAGE`, `ANVIL`, `CHAT`) names them and `PromptSpec.prefer(kind)` steers the choice (default: the richest that serves
  the player, chat last; none at all ends `CANCELLED` and logs how to register one). A `PromptChannel` is now dumb:
  `getKind()`, `isSupported(FPlayer)`, `open(PromptSession)`, `dismiss(PromptSession)`; a session's `answer(typed)`
  returns `PromptReply.accepted()` or `refused(message)`, and a session that ended ignores what its channel reports.
  Bukkit registers `BukkitAnvilPromptChannel` (over ECNmsUtils' `anvil()`) and `BukkitChatPromptChannel` at enable,
  Hytale its `HyPagePrompt` as `PAGE`. On the anvil a refused answer keeps it open with the parser's text as the
  result's name, closing it ends the prompt `CANCELLED`, the screen comes back without an `onClose`, XP cost is zero and
  no item reaches the inventory; where `NMSUtils.isSupported()` or the anvil's own probe is false the question falls
  back to chat. `PromptSpec` is the one final class (`Prompt` is gone) and gains `prefer`, `initialText` and
  `icon(ItemSpec)`; `ScreenRenderer.getPromptChannel()` is gone (the registry picks the channel), and
  `ScreenScheduler.ticksOf(millis)` converts a timeout to the renderer's ticks. Test engine: `ScreenWorld.prompts()`
  (`FakePromptChannels`, one fake `CHAT` by default) replaces the recording renderer's channel, and
  `ScreenWorld.close()` fails while a question is still out (after ending it, `PromptRegistry.abandonAll()`). ECNmsUtils
  2.2.0.
- **`ClickContext.open(screen, args...)` and `ClickContext.open(key, request)`**: a screen opened on top can carry its
  own `{0}..{n}`, and a keyed screen (`ScreenKey.CONFIRM`) opens on top through the four override layers;
  `ScreenNavigation.open(current, next, args)` underneath.
- **The gui framework is the `screen` package of `:common`.** `Gui` is `Screen`, `GuiView` is `ScreenView`, `Icon` carries
  an `ItemSpec` and only looks like something; what a slot does is a `Button` (`screen.icon(l -> l.X)` answers one), a
  `Label`, a `PagedList`, an `InputField`, a `ProgressBar` or a dialogue `Choice`, each with a stable id. A click runs
  `ClickRule`s (`Gate` + effects, by `ClickGesture`), `ClickContext.getViewer()` is an `FPlayer`, and a button that
  `dependsOn(condition)` redraws itself when one of the condition's event sources fires for the viewer - batched, one
  write per tick. Who draws is a `ScreenRenderer` chosen per player and per screen (highest priority that supports both
  and covers the screen's capabilities); the chest renderer in `:minecraft` (`minecraft.screen`, `ChestKind` for hopper,
  dispenser, brewing stand and workbench) is the Bukkit fallback and the only one with `STORAGE_SLOTS`. `Screens.open(player,
  key, request)` resolves a `ScreenKey` through four override layers (caller, content owner, server, core default), and
  the core ships `evernifecore:confirm`, `evernifecore:deliveries` and `evernifecore:ranking` as working examples.
  `/ecoregui reload|diff` is `/ecore screen reload|diff|which`. `evernifecore-common-tests` gains `ScreenWorld` and
  `RendererConformance`, the suite every renderer passes.
  Details: renderers register with `Screens.registerRenderer(owner, renderer)` in the `renderer` `TypeRegistry`; a screen
  no renderer covers is refused naming the capability and the renderer, or opens its `ScreenFallback`. Text resolves in
  one fixed order: the viewer's language block, the open's `{0}`..`{n}`, the icon's scopes, the screen's replacers, its
  `subject`, then PlaceholderAPI; a `ProgressBar` icon reads `{progress}` as a whole percentage. A server override is one
  plugin per key (a second throws naming both), `Screens.override(...)` answers a `Cancellable` and the plugin's shutdown
  takes its overrides and views back; `ConfirmScreen` pays its `Gate` on confirm (`Screens.confirm` answers
  `CompletableFuture<Boolean>`, cancelled when nobody answers); the stock effect `open-screen` opens a key from logic.
  On the chest an icon id is a modern one (`minecraft:red_wool`; before 1.13 coloured wool and glass map to their data
  value, an item the server lacks is a barrier, warned once); an editable area is backed by an `ItemStore` or a
  `GenericInventory` and `ScreenSurface.released(reason)` gives back what a window held before `onClose`;
  `FCItemBuilder.asIcon()` answers a `screen.Icon`; permission `evernifecore.command.screen`. ECoreConformance's `gui`
  suite is `screen` (`/ecc screen <screen> <player>`, 19 screens on every Bukkit flavor).
- `ConfigSetting` and `SettingsScanner` moved from `minecraft.gui.cfg` to `br.com.finalcraft.evernifecore.config`
  (`:common`): they read annotated fields over EveryConfig and never were gui code.

#### Logic

- **An effect the platform refuses** (`UnsupportedOperationException`) is still audited `EFFECT_FAILED`, but goes to the
  global bus's exception handler (SEVERE with the stack, by default) instead of the caller's warning, so a strict test
  double's refusal fails the `ECoreTestWorld`. `ECEventExceptionHandler.onSubscriberFailure` takes a null subscription
  for such a report.
- **A login claim the platform refuses** (`UnsupportedOperationException`: a call the platform does not offer) goes to
  the global bus's exception handler (SEVERE with the stack, by default) instead of a "not claimed on login" warning:
  every login would hit it again. A storage failure keeps the warning and waits for the next login.
- **A delayed or repeated effect whose player left becomes a delivery**: `Deliveries.start()` registers the deferred
  sink (`closeAll()` puts the dropping one back), which keeps the core's own effects for the player to claim on login.
  `DeferredEffectSink.defer(ctx, effect, node, absentPlayer)` carries the effect's node without the modifiers that
  already ran (`delay`, `every`, `repeat`, `target`, `chance`, `if`); a share of a reward is still dropped, its node
  saying the whole amount. `ECoreTestWorld.close()` restores the dropping sink; `LogicWorld.rejoin(player)`.
- **Cooldowns learn repeat policies.** `GenericCooldown`, `PlayerCooldown` and `NetworkCooldown` are gone: the one
  handle is `Cooldown`, built from a `RepeatPolicy` over the same storage (`CooldownEntry` now carries `uses` and the
  window it counts in; `PlayerCooldownsLocal`/`PlayerCooldownsNetwork`, `Cooldowns.yml` and `ServerCooldowns` keep their
  rows and files, and an old row reads no uses). `isInCooldown`, `startWith`, `warnPlayer` and the other verbs keep
  working; `canUse`, `tryUse`/`tryUse(n)` (all or nothing), `giveBack`, `getUsesLeft`, `getRemaining`, `getLastUseAt`,
  `seed`, `reset` and `explain` join them. `IPlayerData.getCooldown(id)` and `getNetworkCooldown(id)` stay, return
  `CompletableFuture<Cooldown>` and gain a `RepeatPolicy` overload; `PlayerCooldown.of(uuid, id)` is
  `Cooldown.of(uuid, id)` (`network` alike); `new GenericCooldown("")` is `Cooldown.inMemory(id)`, never stored nor
  listed; `Cooldown.initialize()`, `getMapOfCooldowns()` and `fromConfigMap` moved to `Cooldowns` (`loadServerFile()`).
  A player cooldown that is not persistent is now shared by every handle over it until it expires, instead of living
  only in the handle that started it. `/eccooldown` keeps its verbs, shows the uses and window, and `reset` clears them.

#### Actions

- **`HeldPlayerState.release` puts back the value of the holder that stays**: when the latest holder of a shared slot
  lets go, the holder now latest writes its own value again - a `scope: held` gamemode released inside a `game-mode`
  region gives back the region's mode, not the effect's. `hold(slot, holder, value, rewrite, persistent, online)` takes
  that writer; a holder that takes the slot again becomes the latest. The flags lost their own work-around for it.
- `FlagRegistry.setServedSources` is gone: a platform declares what it raises with `ActionSupport.declare(platform, post,
  pre, nativeCommandSource)`, and `FlagRegistry.getUnservedSources` reads `ActionSupport.isServed`.
- The Bukkit listeners of `minecraft.action.listener` are named for the action: `RegionListeners` is `ActionListeners`
  (`ActionListeners.follow` for a plugin's own source), each `Region<X>Listener` is `<X>ActionListener`
  (`RegionItemListeners`/`RegionVehicleListeners` are `ItemActionListeners`/`VehicleActionListeners`), `RegionContexts` is
  `McActionContexts`; the `track-changes` journal listeners are `TerrainJournalListener` and
  `TerrainJournalBlockExplodeListener`. On Hytale `hytale.region.HyRegionContexts` is `hytale.action.HyActionContexts`.
- The Bukkit spawn listener posts `SpawnActionEvent` for egg spawns too; the regions still never decide those.
- **The region engine's shared pieces leave `region`**: the action contexts, `Actor`/`TypeKey`/`ECEntityType`,
  `EventSource`, `EventSourceUsage`/`UsageHold`/`UsageWatch` and `TriggerThrottle` now live in
  `br.com.finalcraft.evernifecore.action`; `IPlayerStateAccess`, `HeldPlayerState`, `PlayerStateBackup`, `ECGameMode`,
  `PlayerTime`, `ActiveEffect` and `EffectLevel` in `player.state`; `ItemSpec` in `item`; everything of `region.flag`
  and `region.flag.core` plus `Resolution` in `flag` / `flag.core`, where `RegionFlag<T>` is now `Flag<T>`. Same
  classes, same behaviour, same stored format (`regions/flags/<name>.yml` and the region records are keyed by flag
  key, not by class): a plugin updates its imports and `extends Flag<T>`.
- **One clock and one scheduler**: `time.ECClock` replaces `RegionClock`; `time.ECScheduler` replaces both
  `scheduler.FCScheduler` and `RegionScheduler` with the same static methods (`runAsync`, `scheduleAsync`,
  `runAsyncFuture`, `supplyAsyncFuture`, `getScheduler`, `getMinecraftScheduler`, `getHytaleScheduler`; the test
  seam `RegionScheduler.set` is `ECScheduler.set`). No alias is kept; `McFCScheduler`/`HyFCScheduler` are unchanged.
- **`HeldPlayerState` is one per player** (`HeldPlayerState.of(uuid)`, no public constructor) and is held by any
  `StateHolder` - `Flag` and `FlagKey` are holders - instead of a region flag: `hold`/`release` take a `StateHolder` and
  `getHolders` answers by holder id. What is still held when the player quits is given back (`HeldPlayerState.forget`).
- **The Bukkit region listeners live in `minecraft.action.listener`** (`RegionListeners`, `RegionContexts`, ...); on
  Hytale `HyRegionSystems` is `hytale.action.HyActionSystems`.
- `ItemContext`, `EntityContext` and `DamageContext` take their source, and refuse one they do not serve:
  `ItemContext(source, position, actor, nativeEvent, itemKey, amount, itemEntity)` serves the pickup, drop, craft, smelt,
  fish, consume and enchant sources (`getAmount()`, `getItemEntityId()` - null for a craft or a meal);
  `EntityContext(source, ...)` the interact, tame, breed and shear sources; `DamageContext(source, ...)` the damage and
  kill sources.
- **A `FlagHandler` of a flag that protects a victim** (`invincible`, `deny-damage-from-mobs`, `damage-multiplier`)
  **gets the victim as `FlagOutcomeContext.getPlayer()`**, not the attacker (nor null under a mob's hit): the outcome
  carries the flag's subject, the player its value was resolved for.

#### Flags

- **flag: the boot log says "acts in part" for a flag with some sources served and "never matches" for an actor kind
  the platform has none of**: `track-changes` and `force-fly` on Hytale act in part (no explosion, no flight toggle there),
  `deny-block-break-fake-players`/`-place-fake-players` never match. `ActionSupport.declare` takes a fifth argument, the
  `ECEntityType`s no context of the platform ever carries (null for none; Hytale declares `FAKE_PLAYER`), and
  `ActionSupport.neverClassifies(entry)` answers it. "Has no effect" stays for a flag none of whose sources is raised.
- **The victim's protection flags speak for the victim**: `invincible`, `deny-damage-from-mobs` and `damage-multiplier`
  resolve the groups and following holders (and the bypass) of the player hit, not of the attacker - a party's
  `invincible` now protects its member from a mob outside every region, and no longer shields whoever its members hit.
  `Flag.getSubject(context)` names whose layers a flag reads.
- **Flags are a value model, not a region feature.** `Flag<T>` declares a `FlagScope` (`PLACE` or `ACTOR`); every
  `FlagHolder` (a region, a group of a region, and a holder that follows a player wherever they stand, registered in
  `ActorHolders`) carries values with an envelope: `mode: add|set`, a written `priority`, a `lock` marker and `since`.
  Resolution orders every defined layer `lock` > `priority` > contextual order (group in the region > region, by
  priority and hierarchy > holder of the player) > most recent, cuts after the first `set`, and joins what is left with
  the flag's `FlagResolver` (`first-defined`, `prefer-among-equals`, `sum-by-interval`, `union-max-level`, `concat`,
  `product-capped`, `max`, `min`); the settings of a flag may name another strategy with `resolve:`, among those the
  flag accepts - one outside the list fails the load naming them. `Resolution` explains every layer (`getLayers()`,
  `getCountedLayers()`, `getResolver()`); `getSource()` is a `FlagHolder`, `getRegion()` the region when there is one;
  `Reason.TIE`, `SKIPPED_ANCESTOR`, `NO_VALUE` and `Resolution.Step`/`getSteps()` are gone, `Reason.ACTOR_VALUE`
  arrives. `Flag.resolveTie` and `FlagType.resolveTie` are gone: a flag overrides `getResolver()` /
  `getAcceptedResolvers()`. A layer the flag refuses (`Flag.accepts(FlagHolder)`) is ignored and warned once.
- **Flags that touch the same slot or channel declare how they interact** (`Flag.getChannels()`, `getInteractions()`,
  `FlagInteraction`); two undeclared flags on one channel fail to register, naming both. Two `lock` values that disagree
  where regions overlap are reported at load and on `setFlag`, and in `region info`; the most specific wins.
- `heal`, `feed`, `damage-over-time` and `hunger-over-time` take a list of `N every T` entries (one is still typed and
  stored as before); layers with the same interval add up, different intervals run each on its own tick, `heal` and
  `damage-over-time` (`feed` and `hunger-over-time`) of one interval apply as one net change, `invincible = TRUE` blocks
  the damage, and `0 every 1s` is a value (meaningful with `mode: set`). `time-lock`, `weather-lock`, `game-mode`,
  `allow-fly`, `force-fly`, `potion-effects` (now joined by `union-max-level`), `invincible`, `deny-pvp`,
  `deny-damage-from-mobs`, `deny-item-pickup` and `deny-item-drop` are `ACTOR` flags. `command-on-enter` /
  `command-on-exit` concatenate across overlapping regions, and each line runs through the logic's `command` effect
  (`{variables}` resolve in it too).
- `region.setFlag(flag, FlagValue)` (and on a group); the `flag` and `group flag` verbs take `--mode`, `--priority`
  (`-p`), `--lock` and read the envelope back; `info` shows the envelope, the strategy, lock conflicts and declared
  interactions; `here` shows every layer and what the resolver did with it. Stored values written before this change read
  unchanged (`add`, priority 0, no lock, oldest).
- `SessionContext.getRegion()` may be null (a value that came only from a holder that follows the player);
  `SessionContext.getSettings(flag)` gives the settings in effect either way. `FlagOutcomeContext.getResolution()` gives
  the layers behind an outcome. Protection and session flags of a holder that follows the player apply outside every region.

#### Groups

- **`AccessGroup` is gone**: `Region.getGroup(name)` returns a `Group` of `GroupKind.REGION_LOCAL` (same stored format,
  now with optional leader, roles - free tags in a region's group - and invites; a record written before still reads);
  `Membership` is `GroupMember` (`getMembership(uuid)` -> `getMember(uuid)`, `addMember` -> `add`, `removeMember` ->
  `remove(uuid, LeaveCause)`); `RegionGroupChangedEvent` and `GroupChange` are replaced by the `Group*Event`s, whose
  `getGroup().getRegion()` names the region; `MembershipCheck` moved to `group`. Removing a group or its region dissolves
  it (`DissolveCause.REGION_REMOVED`). The region `group` command node gains `leader <player|->` and `role <player> <role|->`.

#### Economy

- **Economy is `Currency`** (`br.com.finalcraft.evernifecore.economy`): plugins read and move money through
  `Currencies.money()` (or any registered currency, `Currencies.find/require(id)`) with a `CurrencyOwner` -
  `player(uuid)`, `group(id)`, `global()` - and a `Caller`; `Currency.supports(kind)` says which owners a currency
  keeps wallets for (`money`: players only). Every implementation extends `AbstractCurrency`, whose final verbs own the
  rules (negative amount, unsupported owner, unavailable currency, zero as a no-op); `transfer` gives the first leg back
  when the second fails and posts one `TransferEvent`; every change posts one `BalanceChangeEvent`. A registered
  currency is also a variable of the same id. `EcoResponse` gains `UNSUPPORTED_OWNER`, `UNAVAILABLE` and
  `getCurrency()` - no call throws for a missing economy any more: a move answers `UNAVAILABLE`, a read answers zero.
  `LevelCurve` (`linear`, `quadratic`, `table`) maps exp to level. Config codecs for `Currency` (by id),
  `CurrencyOwner`, `LevelCurve` and `Balance`. `IEconomyProvider`, `LazyEconomyProvider` and the Vault/VaultUnlocked
  bridges stay as the internal bridge behind `money` - an economy plugin still registers there - and no longer repeat
  the amount rules. Bukkit registers the currencies `exp-levels` and `exp-points`. EveryLibs 1.3.0 (`Balance`,
  `NumericSpec`).
- `FCEcoUtil` stays as the one-liner facade over `Currencies.money()`: `ecoGive`, `ecoTake`, `ecoSet`,
  `ecoHasEnough`, `ecoGet` and `ecoFormat` keep their `double` and `BigDecimal` overloads and still answer an
  `EcoResponse`, on the core's own caller; code that needs another currency, a group owner or its own `Caller` uses
  `Currency`. `FCMessageUtil.ecoNotEnough` and `EcoResponse.warnIfInsufficient` format with the currency that refused.
- `EconomyConformance` checks a `Currency` (`check(currency)`, `checkMutating(currency, scratch, caller)`, one
  `BalanceChangeEvent` per verb that moved money); `Economies.currency(id[, kinds])` builds a `TestCurrency` next to
  the `TestEconomy` bridge, and `ECoreTestWorld.withCurrency(owner, currency, aliases...)` registers it for the world.

#### Ranking

- **common: `RankedList` no longer knows its chat renderer**: `getPageViewer`/`setPageViewer` are gone;
  `PageViewer.attachedTo(list)` answers what `/ecpage <id>` sends. Keep the `PageViewer` you built in a field.
- **`PageViewer` is now the chat renderer of a `RankedList`**: `PageViewer.of(rankedList)` keeps the format, theme,
  navigation, page size and viewer placeholders; `source`, `maxEntries`, `orderBy`, `cache`, `id` and `addRowPlaceholder`
  moved to `RankedList` (`addRowPlaceholder` is `RankedList.Builder.addValue`). `PageViewer.of(Class)` and `PageRegistry`
  are gone (`RankedLists` finds a list by id). `/ecpage <id> <page>` sends the list's renderer. A list with an async
  source is delivered on the main thread when its read lands, still naming the command it was sent from.
- The core's `/ecore region list` page is an anonymous list now (a world name is not an id): it pages by session.

#### Notifications and HUD

- **`VisualStyle.PATH`**: the outline renderers draw a waypoint path with a particle of its own (Bukkit `HEART`,
  Hytale `Lore_Note_Glow`).

#### PlayerData

- **`PlayerController.querySections` / `queryAccountSections`** are static (the instance `querySection` /
  `queryAccountSection` are gone) and wait for the controller to be ready like every other facade method.
- **`forceSave()`** replaces `PDSection.forceSavePDSection()` and is the one name on both section kinds.
- `CacheSyncWiring.startIfEnabled` takes the `RemoteChangeListener` the sync calls.
- **`region.Persistence` moved to `storage.Persistence`**: regions, groups and quests share it.

#### Config and locale

- **EveryConfig 1.4.3**: `getOrMergeValue(path, bean)` keeps an unreadable value in the file (reported as a
  `COERCION` `LoadIssue`) instead of writing the field default over it.

#### Commands

- **`RegionVerbAccess` is `NodeVerbAccess`** (`commands.finalcmd.accessvalidation`): any node that implements
  `VerbPermissionBase` (`getPermissionBase()`) - the region and the group nodes and their branches - gates each verb on
  `<base>.<verb>`. `RegionCommandNode.getVerbPermission(verb)` and `RegionCommandNode.of(executor)` are gone.

#### Scheduler and time

- **`PlatformConformance.check` observes the thread hops**: `runOnWorldThread` must complete within five seconds and,
  when it completes normally, must have run the task on the world's thread (`isWorldThread` true inside it);
  `runOnWorldThreadNextTick` is held to the same when the caller is not the world's thread (the world's own thread
  would wait on the tick it has to give). `onWorldLoaded`/`onWorldUnloaded` must refuse a null listener, and the check
  no longer leaves a listener of its own behind; the test double refuses null too. The Hytale conformance plugin now
  runs the same check against `HyPlatform` (`platform` case), and both platforms prove `runOnWorldThreadNextTick`
  lands in a later tick (`world-thread-next-tick`).

#### Common utilities

- **common: `ItemSpec.of(id, name, lore)` keeps the id's case**, as `of(id, amount)` already did - a Hytale asset id is
  case-sensitive. Only the blanks around it go.

#### Hytale

- **On Hytale the main-thread hop runs on one dedicated thread**: `ECScheduler.onMainThread` / `onMainThreadLater` run
  their tasks one at a time, in the order asked, on the core's own thread (`evernifecore-main`), and `onMainThread` runs
  in place when the caller already is that thread - as on Bukkit. Before, every task ran on a fresh background thread,
  so two tasks of the same plugin could run at once.
- **Hytale Server 0.7.5** (was 0.7.2; no source change).

#### Test kit

- **`BukkitScreenWorld.install` draws item text** (test kit): its items remember a name, a lore and a flag, so a test reads
  an icon's name off a plain `install(...)` where it got a null `ItemMeta`. `installWithItemMetadata` is removed: call
  `install`. Only `BukkitScreenWorld.over(...)` stays on items without metadata.
- **`BukkitScreenWorld.newPlayer` is online on the world's platform** (test kit): `EverNifeCore.getPlatform().getPlayer(uuid)`
  finds them without `Platforms.onlinePlayers(...)`. `TestPlatform.addOnlinePlayer(player)` adds one player to who is
  online.
- **The strict double's refusal of `isPluginLoaded`/`isPluginEnabled` teaches both answers** (test kit):
  `pluginsLoaded("X")` when the plugin runs, `pluginsLoaded()` with no names when no plugin does.
- **common-tests: `ECoreTestWorld` and `FinalCmdTestHarness` hand back the core's plugin data on close** (null
  included) instead of leaving the last one lent for the rest of the JVM; the one a world lends when none is set is built
  on a lenient double, so a strict world needs no logging for it. **`QuestWorld.login` attaches the `FPlayer`**
  (`PDSection.getPlayer()` answers it) and `quit` detaches it.
- `common-tests`: `RegionWorld.actorHolder(id, members...)` (`TestActorHolder`, also usable alone through
  `TestActorHolder.providerOf(holders)`) and `RegionWorld.explain(flag, player)`.

#### Build and dependencies

- **`checkLinkage` reads the ECNmsUtils era packages** (build): each `v1_*` package is asked about its `org/bukkit/` references
  against the release of its own revision (`linkageEraRuntimes`: 1.7.10, 1.12.2, 1.16.5, 1.20.1, 1.20.2, 1.21.1 - the last
  three read only for their era), and the log prints the count per era. An unmapped era fails the check. Its CraftBukkit and
  NMS references stay unchecked: no API jar carries them.
- **Every test task stops after 5 minutes** (build): a suite that deadlocks (lanes left held) ends `BUILD FAILED` with
  "Timeout has been exceeded" instead of hanging until killed.
- **common: the `evernifecore-common` and `-relocated` POMs carry `jakarta.annotation-api`**, so a plugin can use
  `@Nullable`/`@Nonnull` without declaring it. The Hytale jar leaves it out: the annotations only
  serve the compiler, and a missing annotation class never fails at runtime.
- Requires EveryDatabase 1.5.1.

### Removed

#### Screens

- **`RendererCapability.FREE_LAYOUT` and `TEXT_INPUT`**: no screen ever required them and no renderer could serve
  them - a `NamedRegion` has no coordinates to place by, and an `InputField` asks through `PromptRegistry` on every
  renderer. A capability comes back together with the API that uses it.
- **Removed `br.com.finalcraft.evernifecore.minecraft.gui`** (65 classes), `ResultGui`, `LayoutGui`, `LayoutResultGui`,
  `SubjectHolder`, `EnumWool`, `EnumStainedGlassPane` (`DefaultIcons.wool/pane(Color)`), `GuiType` (`minecraft.screen.ChestKind`),
  `FCItemBuilder.onClick/every` (`asIcon()` stays), `ClickContext.sound(...)` (a `sound` effect does it). Plugins compiled
  against `minecraft.gui` break at load: AWShop, LabQuests, DailyRewards, EverNifeTemplate, FinalPokeBuilder, FinalAuction,
  EveryInventoryRollback, EvRTraders, FinalWonderTrade, PokeRecycler, KazumonCompanion, RandomCrate, FinalAlerts,
  PokeShowdown, BlockLimiter, FinalKits, FinalTags, TheMarket, EveryInventoryAPI, MCTF.

#### Actions

- **`minecraft.region.listener`** (the 13 `Region*Listener` classes): the Bukkit native listeners are
  `minecraft.action.listener`, attached only while a loaded region uses a flag of their `EventSource`.
  `minecraft.commands.CMDGuiLayout` (`/ecoregui`) is gone with `minecraft.gui`: `/ecore screen reload|diff|which`.
- **The Bukkit-only events** `ECPlayerCraftItemEvent`, `ECPlayerChangeChunkEvent` and the `ECPlayerdataDamagePlayerdata`
  family (`ECPlayerDamagedByPlayer`, `ECPlayerDamagedByPet`, `ECPetDamagedByPet`, `ECPetDamagedByPlayer`) no longer exist,
  nor do their producers `PlayerCraftListener`, `PlayerMoveListener` and `PlayerDamageByEntityListener`. Use
  `DamageActionEvent` instead of the damage family, on Hytale as on Bukkit: `getActor()` is the attacker, its
  `getRootPlayer()` the pet's owner or the shooter, `getContext().getVictim()` the victim (a player hurt by a pet is a
  `DamageActionEvent` whose actor is not a player and has a root player). `ECPlayerCraftItemEvent` is
  `CraftActionEvent` (`.Pre` to cancel the craft, `.Post` after it; `getContext().getAmount()` is the old
  `getAmountProduced()`, a shift-click counted the same way); `ECPlayerChangeChunkEvent` is `ExploreActionEvent`
  (`getContext().getFrom()`/`getTo()` are the chunks, `.Pre` cancels the step).

#### Groups

- **`Group.resolve(flag, player)`**: use `getEffectiveFlag(flag)` (the kind's default included) and
  `contains(player)`.

#### Ranking

- `pageviewer.CachePolicy`, `PageSnapshot`, `Row`, `PageOrder`, `PageRegistry` (moved to `ranking` as `CachePolicy`,
  `RankedSnapshot`, `RankedEntry`, internal, `RankedLists`).

#### Notifications and HUD

- **`IPlatform.runOnMainThread` and `IPlatform.runOnMainThreadNextTick`** (the `Runnable` and `Supplier` forms): the
  main-thread hop belongs to `time.ECScheduler`, which each platform installs through `ECScheduler.setMainThread`.
  `getPlatform().runOnMainThread(task)` becomes `ECScheduler.onMainThread(task)` (in place when the caller already
  is the main thread, as before); `getPlatform().runOnMainThreadNextTick(task)` becomes
  `ECScheduler.onMainThreadLater(task)` (never in place; asked during enable it still runs once every plugin has
  enabled). The new name drops the "next tick" the old one never kept on Paper or Hytale - to pace work one tick at a
  time use `IPlatform.runOnWorldThreadNextTick`. In `common-tests`, `Platforms.mainThreadInline()` now also installs
  the in-place main thread on `ECScheduler` for the life of the `ECoreTestWorld`.
- **`IPlatform.sendActionBarMessage` / `serverSupportsActionBar`**: `getHud().sendActionBar(...)` /
  `getHud().supports(IHudAccess.Capability.ACTION_BAR)`. In `common-tests`, `Platforms.actionBarSupported(...)` and
  `TestPlatform.getActionBars()` gave way to `Platforms.hud()` / `hudWithout(ACTION_BAR)` and
  `getTestHud().getActionBarCalls()`.
- **`actionbar.ActionBarAPI` / `ActionBarMessage` / `PlayerActionBarManager`** and the Bukkit-only
  **`minecraft.title.TitleAPI` / `TitleMessage` / `PlayerTitleManager`**: send through
  `Notifier.get().notify(player, Notification.of(NotifyKind.INFO).text(...).channels("action-bar").build())` (or
  `"title"`; `priority`, `id` and `duration`/`ticks` keep the old queue's meaning). Plugins still on the old API
  (EveryCommands, FinalHomesAndWarps, FinalRTP) migrate in the template round.

#### Scheduler and time

- **`time.DayOfToday`**: `Window.getServerZone()` is the server zone (`Settings.Time.ZONE_ID_OF_DAY_OF_TODAY`, the
  system's when unset or unreadable) and `ECTimeFormat` formats in it; its `currentTimeMillisWithOffset` ignored daylight
  saving.

## [3.0.1-alpha.70] - 2026-10-19

Regions decide by who acts - a player, a fake player, a mob, a block or the environment - and now cover explosions,
fire, pistons and fluids; plugins can register event sources of their own. Regions keep and restore their terrain,
serve placeholders, and the core flag catalog grows to 50. The Hytale port protects regions too.

### Added

- **Session and time flags in the core** (12): `time-lock` (from FinalProtection, `TimeLock` + `TimeLockSettings`),
  `weather-lock` (`clear`, `rain` or a weather id of the server - `FlagTypes.WEATHER`; an unknown id stays raw),
  `allow-fly` and `force-fly` (`FlightFlag`, default `UNDEFINED`; `force-fly = TRUE` wins and cancels landing through the
  new `EventSource.FLIGHT_TOGGLE` and the Bukkit `RegionFlightToggleListener`; `allow-fly = FALSE` grounds all but a
  spectator), `game-mode`, `potion-effects` (renewed by the region tick; on the way out only what it gave is taken),
  `command-on-enter` / `command-on-exit` (`player:` / `console:` per line, placeholders resolved), and the timed `heal`,
  `feed`, `damage-over-time` and `hunger-over-time` (`2 every 5s`; healing and feeding stop at full). `CoreFlags.all()`
  holds 50. On Hytale `weather-lock`, `feed`, `hunger-over-time` (no capability) and `force-fly` (no flight toggle) warn
  at boot.
- **Player state given back** (`region.playerstate.HeldPlayerState`, per movement session): the first flag to change a
  slot (clock, weather, flight, game mode, one effect) keeps what the player had, the last to let it go writes it back -
  on leaving, on quitting, and, with the flag setting `restore: PERSISTENT` (default; `MEMORY` keeps it only in memory),
  on the next join after a server stop, through the core's `PlayerStateBackup` PDSection (`region_state`).
  `PlayerStateSettings` carries `restore`; `SessionContext` carries the session it runs in.
- **`damage-over-time` respects armor** by default - Bukkit `Player.damage`, Hytale `DamageSystems.executeDamage` - and
  its setting `ignoreArmor: true` lowers the health straight. `IPlayerStateAccess.damage(player, amount, ignoreArmor)`
  replaces `damage(player, amount)`; `TestPlayerState.State.armor` models the armor in tests.
- **Region tick** (`region.session.RegionTicker`): `EventSource.TICK` is live - one task a second, scheduled only while
  some region holds a `TickingFlag`, that ticks only the players standing in such a region, on their world thread; both
  platforms start it. `RegionFlag.getNeededCapabilities()` and `FlagRegistry.setMissingCapabilities` put a flag that
  changes what the platform cannot on a player in the boot warning, as unserved sources already were; Hytale reports its
  missing weather and food.
- **Player state** (`region.playerstate`): `IPlatform.getPlayerState()` -> `IPlayerStateAccess` - clock, weather,
  flight, game mode (`ECGameMode`), effects, health, food and commands, each a `Capability` the platform declares through
  `supports`. Bukkit has every one (game modes as the server version has them); Hytale lacks weather and food, and an
  effect there has no level. Test engine: `Platforms.playerState()` / `TestPlayerState`, Bukkit test players keep that
  state, and the Bukkit test registries mint potion effect types.
- **Flag value types**: `FlagTypes.AMOUNT_EVERY` (`2 every 5s` - `AmountEvery`, amount above zero, interval 1s or more),
  `FlagTypes.EFFECT` (`speed:2` - `EffectLevel`, level 1 when left out), `TEXT_LIST` (`;`-separated), `EFFECT_LIST`
  (`,`-separated) and `FlagTypes.listOf(element, separator)`, stored as a JSON array.
- **Actors** (`region.actor`): `Actor` (`ENTITY` / `BLOCK` / `ENVIRONMENT`, with `getRootPlayer()` and native handles
  made on demand and closed once the event is dispatched), `TypeKey` (`namespace:path`, matched case-insensitively with
  `*` globs) and `ECEntityType` (`PLAYER`, `FAKE_PLAYER`, `ANIMAL`, `MONSTER`, `NPC`, `OTHER`). Every `ActionContext`
  carries its `getActor()`; `NativeEntity` / `NativeBlock` are the platform handles.
- **`DenySettings`**: every deny flag's settings take `actors` (empty = every actor) and `exceptActors`, written as
  an `ECEntityType` word (`fake-player`), an actor type word (`environment`) or a key glob (`minecraft:*`).
- **New core flags**: `deny-explosion`, `deny-explosion-mobs`, `deny-block-break-mobs`,
  `deny-block-break-environment`, `deny-block-break-fake-players` and `deny-block-place-fake-players`. `ActorDenyFlag`
  builds such a per-actor refinement of any `DenyFlag`; where it is not set, its parent decides.
- **Event sources `EXPLOSION` and `FLUID`**, with `ExplosionContext` and `FluidContext`. An explosion is one
  `RegionDispatch` (`RegionLookup.dispatch()`): the whole, then each block it breaks, with the same actor - so
  `deny-block-break` alone holds a creeper. The `FLUID` listener exists only while a flag asks for it.
- **Bukkit**: the region listeners ask about explosions, mob and fire block changes (burn, ignite, spread,
  `EntityChangeBlockEvent`) and pistons pushing across a border. Blocks, items and entities are keyed by the server's
  registry, so a hybrid's mod block or mob carries the mod's namespace; below 1.13 without the NMS bridge the key says
  `bukkit:`. A Citizens NPC is an `NPC` actor.
- **Plugin event sources**: `EventSource.register(owner, name)` keys a source by `owner:name` and gives it the same
  `FlagHandler`, throttle and usage count as the core's. `RegionListeners.follow(...)` puts a Bukkit listener on the
  server only while its source is needed. A plugin's sources and usage watches leave on its shutdown.
- **`deny-entry` setting `expelFoundInside`** (`EntryDenySettings`, default `false`): a denied player found inside
  without crossing the border - logged in there, or the region appeared or changed around them - is sent out.
  `MoveCause.REGION_CHANGED` names that move. `deny-entry-with-message` takes the same `EntryDenySettings` - revert,
  stuck fallback, actor filter and `expelFoundInside` - as `deny-entry`.
- **A denied step on Bukkit is watched for 40 ticks**: Crucible fires no `PlayerMoveEvent` for a step under about
  1/16 of a block, so the drift a player kept after being sent back carried them a few hundredths into the region
  unasked. While watched, the tracker reads where the player really stands every tick and teleports a drift back.
- **`DenyFlag` tells the denied player the region's `deny-message`.**
- `Region.editFlagSettings(flag, edit)` edits a region's own copy of a flag's settings, leaving the server's alone.
- `RegionFlag.getDefaultTriggerInterval()` and the `onApplied(context, value, settings)` overload.
- `FlagRegistry.unregister(flag)` and `FlagKey.of(ownerName, name)`.
- **`RetryPolicy`** (`util.retry`): attempt, time and backoff ceilings for anything retried.
- **`RegionManager.load(RetryPolicy)`**, `isLoaded()` and `whenLoaded()`; `load()` retries every 30 s forever.
- `RegionScheduler.set(Backend)` swaps where the region system schedules its work.
- **Hytale regions**: protection through ECS systems (`HyRegionSystems`) registered once and gated by source usage,
  border tracking by a per-tick player system (`HyRegionMoveSystem`), the selection tool (`HySelectionItems`), outline
  particles and spawn denial.
- Hytale registers every `@FinalCMD` label after the first as a command alias.
- Hytale no longer asks the permission node the server generates for a `@FinalCMD` command
  (`<group>.command.<label>`): a player needs only the command's own `@FinalCMD` permission.
- **Region terrain** (`region.terrain`): the `track-changes` core flag keeps the original state of every position
  changed inside a region (the first change wins), in memory or on disk (`TrackChangesSettings`: `persistence`,
  `blocks`, `nbt`, `entities`), and `RegionManager.getTerrain().restoreJournal(region, blocksPerTick)` puts it back on
  the world thread, a budget per tick. Platforms read and write blocks through `IPlatform.getTerrainAccess()`
  (`ITerrainAccess`): Bukkit keeps the block (`BlockData` from 1.13, material + data before), its tile entity's NBT
  and the armor stands and hanging entities broken (a frame or painting respawns hung on its wall, 1.7.10 included);
  Hytale keeps the block and, with `nbt`, its block entity (a chest's items) as the server serializes it, but no
  entities (its server fires no event when an entity is removed). The journal hears a change only
  after every plugin decided - a `MONITOR` listener on Bukkit, a System ordered after the deciding one on Hytale -
  and never a cancelled one. A place on Bukkit records what the player's right click found at that position
  before the server placed the block, falling back to the event's replaced state: Crucible and Arclight build
  `BlockPlaceEvent.getBlockReplacedState()` after the place, so it reports the new block. The test engine answers
  the access with `TestTerrain`.
- **Region snapshots**: `RegionTerrain.snapshot(region[, content])` saves the region's bounding box under
  `<owner data>/regions/terrain/<region>/<stamp>.<ext>` - a WorldEdit `.schem` (`.schematic` on WorldEdit 6) plus the
  entities beside it on Bukkit, a prefab through the server's `PrefabStore` on Hytale, with each block's entity only
  while `nbt` is on (as in the journal) and the box's prefab-copyable entities - keeping the
  `getSnapshotRetention()` newest (3 unless set); `restoreSnapshot(region, index, blocksPerTick)` puts one back a
  budget per tick, and only the blocks and entities the region's shape holds - a polygon leaves the corners of its box
  alone - completing with the blocks it wrote. The platform's `TerrainPlacement` hands over its box and one position at
  a time; `RegionTerrain` walks it. A snapshot carries the game version it was taken on (`ITerrainAccess.getGameVersion()`, a
  `.version` file beside it) and `restoreSnapshot` refuses another one. With `nbt` off the Bukkit snapshot leaves the
  tile entities' data out of the schematic (`FCBlockArrayClipboard.clearNbtData()`); on 1.7.10 the snapshot holds that
  data only with WorldEdit Forge in `mods/` beside the plugin (see `WEPlatform.adaptWorld`). Without WorldEdit a Bukkit
  snapshot fails naming WorldEdit and the journal, and `getSnapshots` answers an empty list. `RegionTerrainEvent`
  (`SNAPSHOT`, `RESTORE_START`, `RESTORE_TICK`, `RESTORE_END`) reports both: `getNanos()` is the time the snapshot's
  write or a restore tick took on the world thread, `getBlocks()` what that tick put back. A restore runs its first
  tick at once and each next one a tick later, so `blocksPerTick` is a real per-tick budget on both platforms. For a
  snapshot that budget counts every position of the box the tick walks, written or skipped by the shape, so a sparse
  polygon in a large box costs a tick what its whole walk costs, and `getNanos()` times that whole walk.
- **`terrain <region>` verbs on `RegionCommandNode`**: `terrain <region> snapshot`, `snapshots` (index, the date in the
  file's name stamp, size and game version of each, plus the `track-changes` state and journal size), `restore [n] --confirm` (without `--confirm`
  it only describes the snapshot it would put back; a missing index says how many there are) and `undo` (the journal). They work on the terrain of the region's
  own manager, need `<permissionBase>.<verb>` like every verb, and `restore`/`undo` answer when they start and again when
  they end, walking `getTerrainBudget()` positions per tick (`setTerrainBudget`, 1000 by default). Turning the journal on
  stays with `flag <region> track-changes true` and `settings <region> track-changes ...`.
- **One terrain operation per region at a time**: while a restore of a region runs, `restoreSnapshot`, `restoreJournal`
  and `snapshot` of the same region complete with an `IllegalStateException` naming the running one; its end, success
  or failure, frees the region. `RegionTerrain.getSnapshot(region, index)`, `getSnapshotTakenAt(file)` and
  `readSnapshotGameVersion(file)` read a snapshot without restoring it.
- **WorldEdit Forge on 1.7.10**: `WEPlatform.adaptWorld(org.bukkit.World)` is the one WorldEdit world the core's copy,
  paste and snapshot restore work on. On 1.7.10 with WorldEdit Forge (https://github.com/GTNewHorizons/worldedit-gtnh) in
  `mods/` it is the mod's world, reached by reflection (`WorldEditForge`), because the WorldEdit 6 plugin has no working
  adapter there and loses chest items and sign text; elsewhere it is the plugin's world, 1.12.2 included. A 1.7.10
  server with the WorldEdit plugin and without the mod gets one console warning at boot naming the mod.
- **`IPlatform.runOnWorldThreadNextTick(world, task)`**: runs on the world's thread on its next tick, never the current
  one (Bukkit: one tick of delay on the main thread - a zero-delay task scheduled from a running one may run in the
  same tick; Hytale: on the world's executor once its tick counter moved). The test engine runs it inline and lists
  it in `TestPlatform.getWorldThreadNextTickRuns()`.
- **The `[...]` block in placeholder templates**: next to the `{x}` gap, `RegexReplacer.addManipulator` takes `[x]` (a
  block that ends at the `]` balancing it, so an `_` inside never cuts it) and `[x?]` (one that may be left out with the
  `_` before it). `ManipulationContext.getArgs("[x]")` reads it as `PlaceholderArgs`: positional values, `k=v|k=v`, `,`
  for several values, quotes or `\` to keep `] [ | = , {` as text, and `{placeholder}` resolved by the same replacer.
  A block that breaks the grammar leaves the placeholder as written; a value the parser refuses
  (`getInt`, `getEnum`, `getBoolean`, `allowOnly`) answers `[<block>: <what failed>]` where the value would be.
- **Region display name and description**: `Region.get/setDisplayName` and `get/setDescription` (free text, color
  codes and spaces kept; null or blank clears), stored with the region and announced as `RegionChangedEvent.Type`
  `DISPLAY_NAME` / `DESCRIPTION`. Every `RegionCommandNode` gains `displayname <region> [name...]` and
  `description <region> [text...]` (no text clears), and `info` prints both.
- **`RegionPlayerSession.getEnteredAt(region)`**: when the player entered each region they are in, by `RegionClock`;
  kept while they stay, dropped when they leave.
- **Region placeholders** (`region.placeholder`): `RegionPlaceholders.register(replacer, scope)` serves on any plugin's
  `RegexReplacer` the 35 region placeholders - `in_region`, `in_region_[name]`, `region_count`, and every operation on
  the player's region (`region_<op>`) or a named one (`region_[name]_<op>`): `name`, `name_[fallback='...']`,
  `has_display_name`, `description`, `id`, `full_id`, `plugin_owner`, `world`, `priority`, `parent`, `expires_in`,
  `min_x`..`max_z`, `center_x`..`center_z`, `volume`, `players_count`, `players_<n>`, `players_[index=n|sort=entry]`,
  `players_list`, `time_inside`, `has_player_[name]`, `flag_[flag]`, `has_flag_[flag]`, `flags_count`, `groups_count`,
  `group_[group]_members_count`. `RegionPlaceholderScope.everyRegion()` sees every region by full id;
  `ownedBy(plugin)` only that plugin's, by bare name. What does not exist answers `""`. The players inside and a flag's
  value are read at most once a second per region (and flag). The core serves `%evernifecore_region_...%` over every
  region on both platforms whenever PlaceholderAPI is present. Test engine: `Platforms.recordingPlaceholderIntegrations()`,
  `TestPlatform.getPlaceholderIntegration(prefix)`, `getOnlinePlayersCalls()` and `setOnlinePlayers(...)`.
- **Event sources `RESPAWN`, `ITEM_PICKUP`, `ITEM_DROP`, `VEHICLE` and `FIRE_SPREAD`** (`evernifecore:respawn`,
  `item-pickup`, `item-drop`, `vehicle`, `fire-spread`). Pickup and drop are apart because a pickup fires every tick for
  each item next to a player; fire spreading is apart from `PLACE` so a flag about placing never hears it.
- **`bypassPermission` in every flag's settings** (`FlagSettings`): a node chosen by the server that lifts a bypassable
  flag like `evernifecore.region.bypass.<owner>.<flag>` does, read from the settings in effect in each region where the
  flag is read. `deny-pvp`, which is not bypassable, ignores it.
- **Protection flags in the core catalog**: `spawn-point` (a location: who dies inside respawns there, ahead of a bed
  or an anchor), `deny-item-pickup` / `deny-item-drop` (narrowed by `only`/`except` item keys), `deny-vehicle` with
  `deny-vehicle-place` / `-break` / `-enter`, `deny-block-place-environment`, `deny-fire-spread`, `deny-spawn` (every
  creature, narrowed by `only`/`except` creature keys) with `deny-spawn-monster` / `deny-spawn-animal`,
  `deny-fluid-flow` (moved here from FinalProtection, same behaviour) and `deny-damage-from-mobs` (a mob with no
  player behind it cannot hurt a player; falls and lava still do). `ItemContext` and `VehicleContext` carry the new
  actions.
- **`FlagRegistry.setServedSources(sources)`**: a platform declares the core sources it raises, and each flag that
  needs one it never raises - a plugin's included, registered before or after - logs one line saying it has no effect
  there (`describeWithoutEffect`, `getUnservedSources`).
- **Bukkit listeners for the new sources**, each on the server only while a region needs its source:
  `RegionRespawnListener` (`spawn-point`, set at `HIGH` over the bed or anchor, read where the player died),
  `RegionItemListeners` (`Drop`; `Pickup` from 1.12 on `EntityPickupItemEvent`, `LegacyPickup` before on
  `PlayerPickupItemEvent`), `RegionVehicleListeners` (`BreakAndEnter`; `Place` from 1.13 on `EntityPlaceEvent`,
  `LegacyPlace` before on the click of a minecart or boat item) and `RegionFireSpreadListener`.
- **Hytale item protection**: `deny-item-drop` on `DropItemEvent.Drop` and `deny-item-pickup` on
  `InteractivelyPickupItemEvent` (the server raises nothing for an item picked up by walking over it).
  `HyRegionSystems.SERVED_SOURCES` declares what Hytale raises, and every flag needing anything else - `spawn-point`,
  the vehicle flags, `deny-fire-spread`, `deny-fluid-flow`, `deny-explosion` (Hytale has no explosion event) - logs at
  boot, one line each, that it has no effect there.

### Changed

- **`RegionLookup.resolve` and `explain` climb an undefined refinement to its parent**, as `decide` always did: where no
  region defines `deny-block-break-mobs`, both answer the value of `deny-block-break`. `Resolution.getFlag()` and
  `Resolution.Step.getFlag()` name the flag of the chain each value came from, and the `here` explanation shows it
  (`via deny-block-break`); the `flag_[...]` region placeholder reads the same effective value.
- The warning of a failing overlap provider names regions: `Region overlaps: the <source> provider failed ...`.
- With the core's debug mode on, the Bukkit move listener logs every denied step: who, from, to and the point
  it was sent back to.
- **Packages and names in the region API**: `region.flag.stock` -> `region.flag.core` (`StockFlags` -> `CoreFlags`,
  whose flags are public static instances; `StockDenyFlag` -> `DenyFlag`, now open to plugins; `StockInteractFlag` ->
  `InteractDenyFlag`); the action contexts -> `region.flag.context`; `FlagTriggers` -> `flag.ProtectionFlagGate`; the
  overlap SPI (`Overlap`, `OverlapProvider`, `OverlapProviders`, `OverlapSource`) -> `region.overlap`; the Bukkit region
  listeners -> `minecraft.region.listener`, with `RegionEvents` -> `RegionContexts` and `McRegionListeners` ->
  `RegionListeners`.
- **Renamed types**: `RegionAgenda` -> `RegionScheduler`, `RegionTime` -> `RegionClock`, the resolution reason ->
  `Resolution.Reason`, and the `Kind` enums of `Revalidation`, `MembershipCheck` and `RevertStrategy` -> `Type`
  (`getKind()` -> `getType()`). `RegionGroupChangedEvent.getType()` -> `getChange()`.
- **`EventSource` is a class**, not an enum: the core's sources are its constants, keyed `evernifecore:<name>`.
- **Contexts take actors**: `BlockContext.getBlockId()` -> `getBlockKey()`, `getItemInHandId()` ->
  `getItemInHandKey()` (both `TypeKey`); `DamageContext`, `EntityContext` and `SpawnContext` expose the `Actor` they
  hurt or spawn (`getVictim()`, `getEntity()`) in place of their `Kind` enums, type ids and players.
- **`FlagRegistry.register(owner, flag)`** binds the flag to the plugin its key names and refuses any other.
- **A flag's effect runs on every denial by default** (`triggerInterval` `0s`, was `2s`), paced by the victim when no
  player acts. The five movement denials keep a 250 ms floor and `deny-block-break` a 1 s one.
- **`RegionManager` refuses `create` until its regions are loaded** (`REGIONS_NOT_LOADED` on the command): a create
  before the load could overwrite a stored region of the same name.
- `RegionManager.closeAll()` closes the whole region runtime - open selections first; `RegionRuntime` is gone.
- **Hytale Server 0.7.2** (was 0.6.8; 0.7.2 needed no source change): reads go through `ChunkStore` and the entity components. A plugin is named by
  its manifest `Name`, not `Group:Name` - the `:` killed the core in setup. `HytaleFPlayer` teleports without blocking,
  as the server's own command does: two crossing teleports deadlocked both worlds.
- Bukkit `MinecraftFPlayer` teleports to a location given as coordinates alone, keeping the player's facing.
- **ECNmsUtils 2.1.0**, **PlaceholderAPI-Hytale 1.0.8** and **VaultUnlocked 2.20.1**; both Hytale plugin APIs resolve
  non-transitively.
- The `ECoreConformance` check-up gains a regions suite and a Hytale plugin with its matrix flavor.
- The release workflow skips the `[Unreleased]` entry: only the newest versioned entry is published.
- **`FCBlockArrayClipboard.paste` applies its `Transform` and returns the `EditSession`** that undoes it, through
  WorldEdit's own copy on WorldEdit 6 and 7; the never-honoured `allowUndo` parameter is gone.
- **`deny-monster-spawn` / `deny-animal-spawn` -> `deny-spawn-monster` / `deny-spawn-animal`**
  (`CoreFlags.DENY_SPAWN_MONSTER` / `DENY_SPAWN_ANIMAL`, class `DenySpawnFlag`), now refinements of `deny-spawn`. No
  alias: a stored value under the old key stays raw until it is set again under the new one.
- **`InteractSettings` -> `TypeFilterSettings`**: the same `only`/`except` key filter, now shared by the interact, item
  and spawn flags.
- **Fire spreading on its own is `FIRE_SPREAD`, no longer `PLACE`**: `deny-block-place` stops denying it, and
  `deny-fire-spread` does. Fire lit by a player or by lava stays a `PLACE`; `deny-block-place-environment` decides the
  latter.

### Removed

- `deny-fake-player-break` (`DenyFakePlayerBreakFlag`): use `deny-block-break-fake-players`.
- `WorldEditIntegration` and its `CustomMask` (`pasteSchematic` read WorldEdit 6 only): paste through
  `WEPlatform` / `FCBlockArrayClipboard.paste`.

### Fixed

- **Bukkit**: `PAPIIntegration.isPresent()` asks for PlaceholderAPI ENABLED, not just its classes, and asks anew each
  time: a PlaceholderAPI that failed to enable made `parse` die with a `NoClassDefFoundError`.
- Hytale's held-item argument refuses a player who already left, and items given to a departed player are skipped
  with a warning in the log.
- The Hytale jar no longer embeds a relocated `org.bson` and links against the server's: item metadata
  (`ItemDataPartMetadata`, `ComparableItemComplex`) works on a real server. The server has no bson record codec, so the
  jar carries `bson-record-codec` alone, unrelocated, for the Mongo driver to find.
- A player's command on Hytale reaches FinalCMD as that player: the server dispatches it with the `PlayerRef` as the
  sender (chat and `sudo`), which the core used to take for the console, refusing every player-only verb.
- `ComparableItemComplex.deserialize` keeps the metadata of the serialized line (`ItemStack` is immutable), and an
  item without metadata serializes and compares as an empty document instead of throwing.
- **WorldGuard wrappers are safe without WorldGuard**: `WGPlatform.isPresent()` (like `WEPlatform`), the adapter
  resolves on first use and `getInstance()` without WorldGuard throws naming `isPresent()`; `WGFlags` stays null
  instead of crashing its class load; `FCRegionManager.getRegions()` reflects regions added or removed later.
- A stored region whose record does not decode is skipped and logged by name, and the owner's other regions load:
  the load reads the collection by `scanAll` pages, where the backend reports a bad row instead of failing or hiding it.
- **A rejoin loads the `ONLINE` sections again**: a player who left, had their sections released by the idle grace and
  came back in the same server run (or was looked up before joining) logged in without them, because a login found their
  `PlayerData` already in memory and skipped the section load. Every login now loads them; a lookup
  (`getPlayerData`, `getOrCreate`) no longer loads any section, also for a player not in memory.

## [3.0.1-alpha.69] - 2026-10-12

A clean clone builds: every dependency resolves by a public coordinate, and a GitHub Actions workflow proves it on
every push - and, from this version on, publishes each new changelog version as a GitHub pre-release.

### Added

- **`.github/workflows/build.yml`** runs `./gradlew build` on JDK 25 (Temurin) for every push and pull request to
  `master`. It needs no secret.
- **A GitHub release per changelog version.** A push to `master` whose newest entry here names a version with no
  release yet publishes `v<version>` - a pre-release while the version carries a `-alpha.N` suffix - with
  `EverNifeCore-<version>.jar`, `EverNifeCore-<version>-Hytale.jar` and `CHANGELOG-<version>.md`; the entry is also
  the release notes. The heading of the entry is the only place the version is written: a new entry is a new
  release, a push without one republishes nothing. The jars themselves still carry the catalog version (`3.0.1`).

### Changed

- The plugin APIs the Bukkit side compiles against come from their public repositories, versions in
  `gradle/libs.versions.toml`: AuthMe 5.4.0 (CodeMC), PlaceholderAPI 2.11.6 (extendedclip; 2.11.2 is not published),
  WorldGuard 6.1 / 6.2 (`worldguard-legacy`) / 7.0.5 and WorldEdit 6.0 / 7.2.5 (EngineHub, bukkit + core, non-transitive).
  GriefDefender 2.2.1 and GriefPreventionPlus 13.3, which no public repository carries, come from
  `EverNife/Petrus-Github-Maven`, a git repository in Maven layout.
- `checkLinkage` reads the 1.7.10 API from the newest Crucible staging release on GitHub (`staging-ebe44c7`) through
  an `ivy` repository. That build has `Player.sendTitle(String, String)` and `Player.resetTitle()`, so their three
  allowlist entries are gone. The embedded ECNmsUtils it checks resolves from mavenLocal or, in a clean clone,
  from `maven.petrus.dev`.
- **EveryConfig 1.4.2.** A config file rewritten with content of the same size inside the same clock tick as the
  last read is now seen as modified: when the stamp is too recent to trust, the content is compared. A plugin
  whose `localization_config.yml` switches between two locale names of equal length picks the new language up
  on the spot.

### Removed

- **`ENC_LOCAL_LIBS`** and the local-jar directories it fed. mavenLocal stays, filtered to the sibling FinalCraft
  libraries, for iterating across repositories.
- The **FeatherBoard**, **MVdWPlaceholderAPI** and **ProtocolLib** dependencies, which no source referenced, and the
  last two from the `softdepend` of `plugin.yml`.
- The unused `hytale/libs` directory from the Hytale classpath.

## [3.0.1-alpha.68] - 2026-10-12

EverNifeCore no longer integrates with BossShopPro. A shop and menu foundation of its own is being specified;
until it lands, a plugin that needs BossShopPro talks to its API directly.

### Removed

- **BossShopPro integration**: `BossShopIntegration`, `ECShop`, `ECConfigShop`, `IECShop`, the `nbt` item data
  part for shop items, the replaced `ItemStackTranslator` and the `CopyToLocations` shop option, with the
  `loadbefore: [ BossShopPro ]` entry of `plugin.yml`.

## [3.0.1-alpha.67] - 2026-10-11

The repository carries no path of the maintainer's machine: everything local is read from an environment variable,
and a build without them still compiles and tests everything but the Bukkit module.

### Changed

- **`ENC_LOCAL_LIBS`** lists the directories of the local-only jars (paid or unobtainable plugins and the Crucible
  server), separated by the platform path separator. Without it `:minecraft` and `checkLinkage` fail naming the
  variable; `:common`, `:hytale`, `:api-contracts` and `:libby` build and test as before.
- **`MCTF_HOME`** (the mctf framework root) and **`MCTF_CLI`** (its `mctf.py`) drive
  `conformance/scripts/conformance-matrix.py`. Without them it exits with code 2 before any call, `--dry-run`
  included: the matrix is a maintainer tool, not part of the build.
- The PlaceholderAPI the matrix routes into its servers (2.11.6) is resolved from the public extendedclip repository
  by `:conformance:minecraft:shadowJar` into `conformance/minecraft/build/matrix/`, the driver's default.

## [3.0.1-alpha.66] - 2026-10-11

The region config reads like a server admin writes it: times are durations (`3m`, `1s`) with no unit in the key, and
a flag's settings file exists only when the server asks for it.

### Changed

- **Region time keys are durations, renamed without their unit**: `Regions.listener-idle-ticks` ->
  `Regions.listener-idle-time` (default `3m`, was 100 ticks), `Regions.sweeper-interval-ticks` ->
  `Regions.sweeper-interval` (`1s`), `Regions.visualizer.view-seconds` -> `Regions.visualizer.view-time` (`10s`),
  `Regions.selection.idle-minutes` -> `Regions.selection.idle-time` (`5m`). A `Regions` key still named for a unit is
  removed from `config.yml` on load, unread. The `ECSettings` fields follow (`REGIONS_LISTENER_IDLE_TIME`, ...) and are
  `Duration`s; `EventSourceUsage.setIdleTime(Duration)`/`getIdleTime()` and `RegionSweeper.setInterval(Duration)`
  replace the tick and millisecond setters.
- **Flag settings files are written only on demand**: `regions/flags/<name>.yml` exists while
  `Regions.generate-global-settings-configuration-files` is `true` (or the flag forces it). Its fields sit under a
  `Settings:` root, every time field is a readable duration, and the header says which flag it is, what it does, its
  value type and the time format. A file left behind while generation is off is not read, and the log says so once per
  load. A reload of EverNifeCore re-reads the settings of every plugin's flags. A region's stored override keeps its
  shape and still reads the ISO form (`PT5S`) it was written in.
- `FCTimeFrame.fromConfigString` reads ISO-8601 too, and refuses an unreadable text with an `IllegalArgumentException`
  that quotes it and shows the format, instead of a `NullPointerException`.
- `build.gradle` tags only the VaultUnlocked dependency with `TargetJvmVersion=25` instead of every configuration, and
  the Java 8 artifacts publish their Gradle module metadata again.

### Added

- `Regions.generate-global-settings-configuration-files` (default `false`).
- `RegionFlag.getSettingsFilePolicy()` (`SettingsFilePolicy.FOLLOW_SERVER` / `ALWAYS` / `NEVER`) and
  `RegionFlag.getDescription()`; every stock flag describes itself.
- `@Comment` on every field of `FlagSettings`, `InteractSettings` and `MoveDenySettings`.
- `FCTimeFrame.of(Duration)`, `toDuration()` and `ACCEPTED_FORMAT`.
- `checkLinkage` also checks the ECNmsUtils classes outside its era packages against every supported server.

## [3.0.1-alpha.65] - 2026-10-09

The NMS bridge becomes ECNmsUtils 2.0.0, a library with no dependency on the core, and the shadow jar now proves that
every FinalCraft reference it makes lands inside it.

### Changed

- **NMS moved to `br.com.finalcraft.ecnmsutils` (ECNmsUtils 2.0.0)**, embedded unrelocated in `evernifecore-minecraft`.
  One accessor per subject: `NMSUtils.get().items()`, `.entities()`, `.worlds()`, `.registries()`. `NMSUtils.get()` is
  never `null` - on a revision with no bridge every subject throws naming the server it saw - and
  `NMSUtils.isSupported()` / `NMSUtils.revision()` replace the null check. The revision is read by the library itself
  from the CraftBukkit package and the reported release.
- The item dictionary (`registries().oreDictionary()`, `OreDictEntry`) answers on every served revision in that
  revision's own names: Forge's `OreDictionary` up to 1.12.2, the item tags from 1.16.5 on. `/oredictinfo` and the
  `OreDictEntry` argument parser are registered on every supported server, not only on a modded one.
- `FCItemUtils.fromMinecraftIdentifier` owns the `<registry name> [amount] [meta] [{snbt}]` grammar and applies the
  snbt through the NBT-API; a non-numeric amount or meta is an `IllegalArgumentException` naming the form.

### Added

- `nms` suite in `ECoreConformance` (12 cases): registry names both ways, localized name, handle, tool and armor
  slots, entity and world round trips, fake player, and the item dictionary on each of the five servers.
- `shadowJar` runs `checkEmbeddedLinkage`: every reference to a `br/com/finalcraft/` class in the finished jar must
  resolve to a class and member the jar carries, with the shape it was compiled for. Exceptions go in
  `tools/linkage-allowlist.txt` as `embedded` lines.

### Removed

- `br.com.finalcraft.evernifecore.minecraft.nms` (`INMSUtils`, `NMSUtils`, `OreDictEntry`, `IMCOreRegistry`,
  `IMCMaterialRegistry`, `IMcBlockWrapper`, `IMcItemWrapper`, `IHasMinecraftIdentifier`). Gone with it from the
  bridge: `serializeItemStack` (use `FCNBTUtil.readItem(item).toString()`), `autoRespawnOnDeath`
  (`player.spigot().respawn()`), `getItemFromMinecraftIdentifier` (`FCItemUtils.fromMinecraftIdentifier`) and the
  block/item registries.

## [3.0.1-alpha.64] - 2026-10-08

The in-server probe becomes `ECoreConformance`, a plugin that runs the core's conformance suites inside a real server,
and its first run across the matrix caught Paper being detected as Hytale.

### Added

- **`ECoreConformance`** (module `conformance/`: `:conformance:common` + `:conformance:minecraft`). A Bukkit plugin,
  routed beside the core for a check-up and never shipped with it, that runs 13 declared suites where only a live
  server can answer: `items`, `nbt` (with a write/read pair across a restart), `platform` (the `PlatformConformance`,
  `ECEventConformance` and `EconomyConformance` checks against the registered platform), `version`, `commands`, `gui`
  (11 screens), `scheduler`, `playerdata` (write/read), `events`, `selection-click`, `particles`, `text-metrics` and
  `hooks`. `/ecc list|run|write|read <suite|all> [--player <p>] [--cid <id>]`, plus `/ecc gui|click|text <...>` to
  leave a screen or a wand in front of a client. Every case is a readable `[ECoreConformance]` line, an
  `ENCTEST {...}` marker and a line in the plugin's own NDJSON report. Version-dependent cases carry
  `expected=<bool> since=<version>` in their detail.
- `conformance/scripts/conformance-matrix.py`: boots each flavor of the matrix with the core and the plugin, joins a
  headless player, runs every suite, opens each screen on both sides, restarts, reads the persisted half back, and
  writes `build/conformance/<flavor>/` plus a `summary.md`. Exit code 0 only with `failed=0` everywhere.

### Removed

- The throwaway `ECItemProbe` (`/ecprobe`, `minecraft/src/inServerProbe`). Its checks live on in the `items` and `nbt`
  suites.

### Fixed

- **Paper is Minecraft, not Hytale.** `FCPlatformType` asked only the plugin's own class loader for
  `org/bukkit/Bukkit.class`, and Bukkit's `PluginClassLoader` answers resources from the plugin jar alone; a server
  started through a launcher (Paper's paperclip) keeps its classes off the system classpath too. On Paper 1.21.1 the
  core reported Hytale: FancyText swapped `●`/`▶` for `•` and `/svinfo` printed `Platform: Hytale`. The probe now
  walks the loader's parents.

## [3.0.1-alpha.63] - 2026-10-08

The region selection tool marks points on 1.7.10, and the core's `/list` can be turned off in `config.yml`.

### Fixed

- **A tag written by the item engine survives on 1.7.10.** Onto a plain Bukkit `ItemStack` the nbt library brought the
  tag back through `ItemMeta`, and the 1.7.10 metadata (Crucible included) drops every key it does not know: the
  selection tool lost its `enc:selection` mark (left clicks never set a point) and `setUnbreakable()` below 1.11 lost
  `Unbreakable`. A recipe built from an `ItemStack` or an identifier was already server-backed and kept its tag.
  Measured with an in-server probe on Crucible 1.7.10, Mohist 1.12.2 and 1.16.5, Arclight and Paper 1.21.1.
- **A tag in an item identifier loads on 1.21.1.** `FCItemUtils.fromMinecraftIdentifier("<id> <n> <meta> {<snbt>}")`
  called a builder method the core no longer has (`setNbt`) from the bundled ECNmsUtils, a `NoSuchMethodError`
  waiting for the first identifier that carried a tag. `checkLinkage` does not scan the bundled ECNmsUtils classes.

### Changed

- **`NbtDoor.modifyBatch` returns the stack that carries the write** and the caller continues with it. A server-backed
  item is edited in place and returned; any other is copied into a server-backed one first and left untouched. The
  component side returns the stack rebuilt from the edited item instead of copying its metadata back.
- `McSelectionItems.ItemMark.mark` returns the marked stack.
- **`FCNBTUtil` is scoped end to end.** Every `getFrom(...)`, `empyNBT()` and `isEmpty(NBTCompound)` is gone, along
  with the NBT-API constructors they wrapped (deprecated upstream; `NBTBlock`/`NBTChunk` as whole classes). In their
  place: `createEmpty()`, `parse(String)`, `isEmpty(ReadableNBT)`; `readItem(item)` (a read-only copy),
  `readItem(item, fn)`, `modifyItem(item, editor)` returning the stack that carries the write; `readEntity`/
  `modifyEntity` and the PDC pair `readEntityData`/`modifyEntityData`; `readTileEntity`/`modifyTileEntity` and
  `readTileEntityData`/`modifyTileEntityData`; `readBlockData`/`modifyBlockData` and `readChunkData`/
  `modifyChunkData` (chunk PDC, 1.16.4+); `readFile`/`writeFile`. Everything returns the `ReadWriteNBT`/
  `ReadableNBT` interfaces. The old item door wrote through `ItemMeta` in direct-apply mode, which on 1.7.10
  dropped every custom key, even on an item taken from an inventory.
- `NbtDoor.view(item)`: a read-only copy of the item's tag. `ComparableItemComplex` holds a `ReadWriteNBT`.
- `NBTPlayer` removed: a player is an entity, `readEntity`/`modifyEntity` cover it.
- **`/list` can be turned off.** The core's player list is `/playerlist`, and it also takes `/list` while
  `Settings.Commands.LIST_ALIAS` in `config.yml` is `true` (the default). `false` leaves the server's own `/list` in
  place - otherwise, on Paper, the core unregisters it with a `Removing existent command [list]` warning.

## [3.0.1-alpha.62] - 2026-10-07

A player without a command's permission is told which permission is missing, not "Unknown or incomplete command".

### Changed

- **The `@FinalCMD` permission no longer goes on the Bukkit command.** From 1.13 the players' command tree drops a node
  whose Bukkit permission the player lacks, so a player without it got `Unknown or incomplete command` (Paper, Arclight
  and Youer 1.21.1). The executor already refused a missing root permission itself and named it; it is now the only
  check. Side effect: the command name is offered to players who cannot run it - in the 1.13+ command tree and in the
  pre-1.13 command-name tab completion (measured on 1.21.1, Spigot 1.12.2 and Crucible 1.7.10).
- `McFinalCMDPluginCommand.testPermission` override removed: with no Bukkit permission it had nothing to answer.

## [3.0.1-alpha.61] - 2026-10-07

A command registered after startup reaches players on Arclight, and the core can tell which server software it runs on.

### Added

- **`minecraft.version.ServerSoftware`**: `CRUCIBLE`, `ARCLIGHT`, `YOUER`, `MOHIST`, `CATSERVER`, `PAPER`, `SPIGOT`,
  `CRAFTBUKKIT` or `UNKNOWN`, detected once by a marker class each ships (`getCurrent()`, `isCurrent()`, `isHybrid()`).
  Hybrids are probed before the Paper/Spigot API they bundle, and Youer (`com.mohistmc.youer.Youer`) before Mohist.
  `ForgeListener` picks its adapter through it; the adapter each hybrid gets is unchanged. `MCServerType` stays what
  it was: the owner's personal servers, not server software.

### Fixed

- **Late commands on Arclight**: a command registered through `McPlatform.registerCommand` after the core enabled
  answered `Unknown or incomplete command` to players (the console ran it), because Arclight only rebuilds the players'
  command tree at the end of startup. On Arclight 1.13+ the core now calls `CraftServer#syncCommands` on the next tick,
  one call for every registration of that tick. Other servers, and registrations before the core enables or during its
  shutdown, are untouched.

## [3.0.1-alpha.60] - 2026-10-07

A plugin that loads before EverNifeCore keeps its first-tick task.

### Fixed

- **`McFCScheduler.runSync` before the core enables**: a plugin that enables first (`loadbefore: [EverNifeCore]`) got
  `IllegalPluginAccessException: Plugin attempted to register task while disabled` from its `runOnFirstTick()`, because
  the task is owned by the core. The task is now held and scheduled at the end of the core's enable, so it still runs on
  the first tick, after the core's own first-tick work (the first-boot legacy import included).

## [3.0.1-alpha.59] - 2026-10-07

Two tests that failed now and then on a busy machine stop depending on the clock, and the test engine names the next
test that leaves state on the global event bus.

### Added

- **`RecordingAudience.getGateCheckLog()`** (`evernifecore-common-tests`): every question the bus asked the audience's
  gate, as a `GateCheck` with the event type, the thread and the codebase frames that led to it. `getGateChecks()` is
  its size, so a failing count assertion can print who asked.
- **Leak guard in `ECoreTestWorld.close()`**: a listener watch or native audience added to the global event bus since
  `install()` and still there fails the close with an `AssertionError` naming each one.
- **`region.RegionRuntime.shutdown()`** (Internal): stops the global `EventSourceUsage` and `RegionMovementTracker`
  (`shutdown()` on each) and resets the sweeper; each starts again on its next use. The test engine calls it when the
  last `RegionWorld` and every `ECoreTestWorld` close.

### Fixed

- The locale bootstrap writes a plugin's hardcoded language files (`localization/lang_<LANG>.yml`) synchronously, so
  they are on disk when `FCLocaleManager.loadLocale` returns. The discarded `saveAsync()` could still be writing
  when the data folder was deleted or moved, which on Windows failed JUnit's temp dir cleanup.

## [3.0.1-alpha.58] - 2026-10-07

The selection tool and the outline visualizer work on Bukkit, and a WorldEdit selection can become a region shape.

### Added

- **Selection tool on Bukkit**: `McSelectionItems` hands out the tool marked with the `enc:selection` NBT tag - the
  spec's item (the golden hoe by default, resolved per version: `golden_hoe` is `GOLD_HOE` before 1.13) or the plugin's
  own `ItemStack`, cloned and only marked; a full inventory drops it at the player's feet. `McSelectionListener` turns
  a click with the tool into `SelectionTool.handleClick` and cancels it, ahead of the region flags, so `deny-interact`
  never keeps a player from selecting; it is on the server only while some selection is open.
- **`McSelectionTool.start(Player, SelectionSpec, ItemStack, Consumer<Shape>)`**: a selection with the plugin's own
  tool item. **`ItemSpec.withNativeItem(NativeItem)`** / `getNativeItem()` carry it through `:common`; `NativeItem`
  (`api.platoverride.item`) is a compile-time stub that Bukkit and Hytale replace with their own item wrapper.
- **`McParticleOutlineRenderer`**: outlines drawn with one particle per point - `END_ROD`, `FLAME`, `CRIT`, `NOTE` by
  style - from 1.9 and on 1.7.10 Crucible (its backported particle API); a smoke puff per point where there is no
  particle API. `McPlatform` now answers it and `McSelectionItems` instead of `NONE`.
- **`McWorldEditSelectionBridge.selectionOf(Player)`** and **`WEPlatform.getSelection(Player)`** (WorldEdit 6 and 7):
  the player's selection as a `Shape`, a polygon with its Y span, anything else as the box of its extremes.
- The `<player>` of the region command's `group add`/`remove` tab-completes the names online; any name or UUID is
  still accepted, since a member may be offline.

### Fixed

- `WEPlatform` no longer dies in its static initializer without WorldEdit (`NoClassDefFoundError` on every later
  touch): `isPresent()` answers first, and `getInstance()` throws `IllegalStateException` naming that check instead
  of returning `null`.

## [3.0.1-alpha.57] - 2026-10-07

Regions protect for real on Bukkit: each kind of event is heard only while some region needs it, movement denial
puts the player back, and `ProtectionAll` becomes a registry that the regions answer too.

### Added

- **Region listeners on Bukkit** (`minecraft.region`): `RegionBlockListener` (BREAK and PLACE), `RegionInteractListener`
  (a block builds a `BlockContext`, an entity an `EntityContext`), `RegionDamageListener` (asked where the victim
  stands, with the player behind the hit - a projectile's shooter, a primed TNT's igniter, a pet's owner - as the
  attacker), `RegionSpawnListener` (spawns from `EGG`, `SPAWNER_EGG` and `DISPENSE_EGG` are never asked) and
  `RegionMoveListener` (walking, teleport, vehicle, join, quit, respawn, world change). `McRegionListeners` puts each on
  the server only while `EventSourceUsage` says its source is needed; when MOVE arrives every online player is placed
  in the regions they stand in, so their first step is not an entry. `Regions.disabled-worlds` is read by every handler.
- **Movement denial**: a denied step is put back with `setTo` on the last valid block (facing where the player turned);
  a denied teleport is cancelled; a denied vehicle ride ejects and sends back the whole vehicle with every passenger,
  each passenger being asked.
- **`McRegionProtectionHandler`** (`getName()` = `EverNifeCore`): the regions answer `ProtectionAll` from their flags;
  area checks sample the center and the eight corners.
- **World hooks**: `McWorldListener` fires `McPlatform`'s world load/unload listeners from `WorldLoadEvent` and
  `WorldUnloadEvent`.
- **Per-world height**: from 1.17 `McPlatform.getWorldHeight` answers the loaded world's own floor and ceiling (a 1.18+
  nether starts at 0), through `WorldHeights` in the pinned `VersionedPlugins` module.
- Bukkit test rig: `BukkitEventWorld.world(name, minY, maxY)`, `player(name, at, permissions...)` (online on the rig's
  server and in the platform's `getOnlinePlayers()`) and the public `isRegistered(HandlerList, Class)`.

### Changed

- **`ProtectionAll`** is a registry with owners: `register(ECPluginData, ProtectionHandler)` (the same instance twice is
  one registration), `unregister(handler)`, `unregisterAll(owner)` - run for every plugin that disables. The bundled
  WorldGuard, GriefDefender and GriefPreventionPlus handlers arrive when their plugin enables, before or after the core,
  and leave when it disables. The public constructor and the static detection are gone; `getProtectionHandlers()` is an
  unmodifiable snapshot.
- `/protectiontest` reads the handler list when it runs, not when it was registered.
- The `MINECRAFT` region grid (floor -64) applies from 1.18, not 1.19.

## [3.0.1-alpha.56] - 2026-10-07

A command node can lend its verbs to the parent, flags repeat by type, movement denial can send a player to
spawn, and interact protection splits into blocks and entities through a flag hierarchy.

### Added

- **Hoisted node**: `@FinalCMD.Node(subcmd = "")` mounts a node with no label of its own - its verbs answer right
  under the parent (`/fprotect define` instead of `/fprotect region define`), while the node's permission,
  validations and locales still gate each of them, in dispatch, tab and help. A verb clashing with a sibling of the
  parent is refused at mount; a hoisted node cannot declare `@FinalCMD.Capture` or `@FinalCMD.Execute`.
- **Repeatable flags**: an `@Arg.Flag` declared as `String` joins every occurrence with one space; `List<E>` keeps
  each occurrence in order and `Set<E>` keeps the first arrival of each (`LinkedHashSet`), each parsed by the
  element's own parser. `MultiArgumentos.getFlagValues(name)` reads every occurrence.
- **`ArgParserObjectNode`** (builtin for `ObjectNode`): `key=value key2="two words"` or a JSON object.
- **Spawn**: `spawn.ISpawnProvider` (registered by a spawn plugin; read through `ECProviders.getSpawn()` /
  `getSpawnOrNull()`), `IPlatform.getWorldSpawn(world)` and `spawn.SpawnPoints`, which falls back to the world spawn
  with one warning per boot while no provider is registered.
- **`RevertStrategy`**: `spawn`, `worldspawn` and `fixed:x,y,z` (the player's own world) next to
  `fixed:x,y,z,world`.
- **`region.flag.EntityContext`** (an entity used, `EventSource.INTERACT`) and **`InteractSettings`** (`only` /
  `except` by id, `*` wildcards).
- **Flag hierarchy**: `RegionFlag` takes a parent of the same `FlagType` (`getParent()`, `FlagRegistry.getChildren`);
  the most specific flag that applies to an action is asked, and where no region defines it, it reads the nearest
  defined ancestor. New stock flags `deny-interact-blocks` and `deny-interact-entities` refine `deny-interact`.
- **`--flag-settings` / `--fs`** on the region `flag` verb: `flag arena deny-entry true --fs revert=spawn`, repeated
  occurrences merged in order.

### Changed

- The text form of a fixed revert is `fixed:x,y,z[,world]`; `fixed:world,x,y,z` is refused.
- The region `settings` verb also takes a JSON object (`settings arena deny-entry {"revert":"spawn"}`).
- `RegionFlag.applies(ActionContext)` is public, and `decide(context, value, settings)` receives the settings in
  effect where the value came from.

### Removed

- `OverlapSource.WORLDGUARD`.

## [3.0.1-alpha.55] - 2026-10-06

Regions get a selection tool, an outline visualizer, region parsers and a command node a plugin mounts under its
own command; `/ecore region` reads every owner's regions.

### Added

- **`region.selection`**: `SelectionTool.start(player, SelectionSpec, onConfirm)` opens one selection per player
  (left click adds a point, right click removes the last, sneak + right click confirms), gives the `ItemSpec` tool
  through the platform (default `minecraft:golden_hoe`), expires after `Regions.selection.idle-minutes` and dies on
  quit or on a click in another world. An open selection holds the `INTERACT` event source.
- **`region.visual`**: `RegionVisualizer` draws outlines sampled by `OutlineSampler` (step, radius and a per-frame
  point budget) through the platform's `IOutlineRenderer`; off by default (`Regions.visualizer.enabled`).
- **Region parsers**: `Region` (`ArgParserRegion`: `owner:name` anywhere, a bare name only when one owner has it -
  or, under a `RegionScope`, only that scope's owner) and `RegionFlag` (`ArgParserRegionFlag`) are builtin;
  `ArgParserFlagValue` completes a flag's value from its type, and `FlagValues` reads values and per-region
  settings (`field=value`, quotes keep spaces).
- **`region.command.RegionCommandNode`**: the region verbs (`define`, `redefine`, `remove`, `info`, `list`, `flag`,
  `settings`, `group ... add|remove|flag|list|priority|permission`, `priority`, `parent`, `tp`, `select`, `view`,
  `tag`, `here`) for one `RegionManager`, mounted with `@FinalCMD.Node` on a field. An optional `permissionBase`
  gates each verb on `<base>.<verb>` through `RegionVerbAccess`, before parsing and in tab and help.
  `allowForeign(ForeignAccess.all() | owners(...))` lets the node edit another owner's region named by full id,
  unless that owner refuses with `RegionManager.setForeignAccess(false)`. `deny-build` sets both build flags.
- **`/ecore region here|info|list`** (`evernifecore.command.region`): every owner's regions at a player's
  position with an explanation of each flag that holds there, the full description of a region, and a page of
  regions filtered by owner and world. None of them changes a region.
- **Test engine**: `Senders.player(name).at(world, x, y, z)` and `getTeleports()`, `RegionWorld` (an owner with an
  in-memory storage, a clock and an agenda the test moves), `Plugins.routing()`, `FinalCmdTestHarness.withPluginExtractor`,
  and `Platforms.recordingOutlines()` / `recordingSelectionItems()`.
- `Region.getFlagHandlerOwner(flag)` and `SelectionSession.finish()`.

### Changed

- **`IPlatform`** gains `getOutlineRenderer()` and `getSelectionItems()` (`IOutlineRenderer.NONE` /
  `ISelectionItems.NONE` on both platforms until they draw and hand out items).
- **`ParseCall.getExecutor()` / `TabContext.getExecutor()`**: a parser knows the object whose method the dispatch
  invokes. `ParseCall`'s constructor takes it as a new last argument.
- **`ECSettings.REGIONS_*`**: the `Regions.*` keys of the core `config.yml`, applied on boot and reload by
  `ECSettings.applyRegionSettings()` (listener idle ticks, sweeper interval, huge-chunk threshold).

## [3.0.1-alpha.54] - 2026-10-06

Regions get flags, access groups and a resolver: what a flag is worth at a point, for a given player.

### Added

- **`region.flag`**: `RegionFlag`/`TristateFlag` over a `FlagType` (`FlagTypes` for the built-in kinds), keyed by
  `FlagKey` (`owner:name`), with `FlagValue` (permanent or until an `Instant`), per-flag `FlagSettings` saved under
  `<dataFolder>/regions/flags/<name>.yml`, `TriggerThrottle` and `Revalidation`. `FlagRegistry` relinks stored values
  when a flag registers late and keeps the raw value of a flag nobody registered. All flag clocks read `RegionTime.now()`.
- **`region.flag.stock`**: the core's 18 stock flags (`deny-*`, `greeting`, `farewell`, `teleport-point`, `invincible`,
  ...), registered through `StockFlags.registerAll(owner)`. `deny-pvp` is not bypassable.
- **`region.group`**: `AccessGroup` with members (optionally until a deadline), a predicate or a permission, and a
  `MembershipCheck` that says how long a membership answer may be cached.
- **`region.session.RegionPlayerSession`** and **`RegionLookup.resolve` / `explain` / `isTrue` / `at(FPlayer)`**:
  resolution by priority bands, where a child stands in for its parent, ties go to the flag's `resolveTie`, and a
  player's groups override the region's own value. A holder of `evernifecore.region.bypass.*` or
  `evernifecore.region.bypass.<owner>.<name>` reads the flag's default.

### Changed

- **`RegionId.requireOwner` / `requireName`** are public, so other region packages validate names the same way.

## [3.0.1-alpha.53] - 2026-10-06

The first pieces of the region system: ids, shapes, the world height a platform reports, and a per-world spatial index.

### Added

- **`region.RegionId`** (`owner:name`, lowercase, name `[a-z0-9_-]{1,64}`) and **`region.shape`**: `Shape`,
  `CuboidShape`, `PolygonShape`, `WorldShape`, `BoundingBox`, `WorldHeight`. Shapes are immutable and world-less;
  an unbounded Y is explicit (`ofUnboundedY`), never clamped to the region grid. `getVolume()` is a `long`.
- **Config codecs for the shapes**, registered with the core types: a `Shape` field round-trips polymorphically
  through config and `ECStorage` by its `type` key (`cuboid`, `polygon`, `world`).
- **`region.Region`, `RegionIndex` and `RegionLookup`**: an immutable per-world snapshot, rebuilt only in the chunks
  a change touches and read without locks from any thread.

### Changed

- **`IPlatform.getWorldHeight(String worldName)`** is a new abstract method: every direct `IPlatform`
  implementation must answer it. The test doubles in `evernifecore-common-tests` answer it through
  `Platforms.strict().worldHeight(minY, maxY)`; the lenient double answers `0..255`.
## [3.0.1-alpha.52] - 2026-10-06

The region grid takes its heights as (min, max), and a Hytale chunk position resolves to its own chunk.

### Changed

- **`RegionGridOptions(chunkSize, minHeight, maxHeight)`.** The constructor used to declare the two
  heights as `(maxHeight, minHeight)` while every constant passed them as `(min, max)`, so
  `getMinHeight()` answered the ceiling and `getMaxHeight()` the floor. The parameters are now
  `(chunkSize, minHeight, maxHeight)`, and the constructor rejects `minHeight >= maxHeight` with an
  `IllegalArgumentException` that names both values. The `HYTALE` grid's ceiling is 319, the last
  valid block, not 320.

### Fixed

- **A `CuboidSelection` keeps its Y range.** With the heights swapped, `recalculate()` clamped every
  selection to the ceiling: `0,64,0 <> 10,70,10` became a flat slab at Y 255 (volume 121 instead of
  847), and `expandVert()` could not reach the world limits. Both now use the real floor and ceiling
  of the current grid; `CuboidSelectionTest` pins it on the three grids.
- **`AdaptChunkPos.getChunk(World)` on Hytale returns the chunk it names.** The adapter passed chunk
  coordinates to `ChunkUtil.indexChunkFromBlock`, which divides by the chunk size again, so chunk
  (5, 5) resolved to chunk (0, 0). It now indexes through the new `getChunkIndex()`, built on
  `ChunkUtil.indexChunk`.
## [3.0.1-alpha.51] - 2026-10-05

A Forge listener is heard on Arclight NeoForge 1.21.1 and on Mohist 1.16.5, a dashed word in a command
is text unless a flag reads it, and the config layer moves to EveryConfig 1.4.1.

### Added

- **`ForgeListener` serves the NeoForge side of an Arclight hybrid.** On Arclight NeoForge 1.21.1
  `isAvailable()` now answers `true` and a listener is registered on `NeoForge.EVENT_BUS` (or on the
  `net.neoforged.bus.api.IEventBus` handed in) through the new `ArclightNeoForgeListener`. The listener
  has to be annotated with `net.neoforged.bus.api.SubscribeEvent`: on 1.21 a plugin picks its Forge
  listener by mod loader, not by Minecraft version alone.

### Changed

- **`@FinalCMD(flags = false)` and `@SubCMD(flags = false)` are gone.** A path that declares no flag is
  no longer scanned for one, and a single-dash word is a flag only when it spells a declared one, so a
  word like `-zombie` reaches a free-text command as text with nothing to turn off. Reading an
  undeclared flag off a dispatched line now throws.
- **Both Arclight adapters refuse a bus of the wrong kind.** `registerListener(plugin, listener, buses...)`
  throws an `IllegalArgumentException` naming the bus before registering on any of them; the Forge-era
  adapter used to skip such a bus in silence.
- **EveryConfig 1.4.1.** A typed read of an absent path is `null` for a bean too, no longer a fresh
  instance at its defaults (`getValueInto(path, new T())` and `getOrSetValueIfAbsent` ask for the
  defaults). A bean's `List`/`Set`/array field of a `@KeyIndex` type is stored as a section per
  element, keyed by the id; a file holding the plain list still reads and is rewritten keyed on the
  next binding write. A new file lists a bean's keys in field declaration order even when some are
  renamed with `@Key`/`@JsonProperty`; an existing file keeps its order.

### Fixed

- **A Forge listener on Mohist 1.16.5 hears events posted on the main thread.** The adapter relied on
  Mohist's Bukkit mirror, which on the build measured only wraps events posted off the main thread, so
  a `@SubscribeEvent` method registered without an error and was never called for gameplay events.
  Each method is now subscribed on `MinecraftForge.EVENT_BUS` itself, keeping the annotation's
  `priority` and `receiveCanceled`. Mohist 1.12.2 still goes through the mirror.
- **A YAML key that is markup no longer breaks the file.** With EveryConfig 1.3.1 a key starting with
  an indicator, such as a PlaceholderAPI `%placeholder%`, is written quoted; it used to produce a file
  that no longer parsed, which the next open backed up and replaced with the defaults.

## [3.0.1-alpha.50] - 2026-09-28

An ignore provider can answer for a player who is not loaded.

### Added

- **`ECIgnores.isIgnoringAsync(ignorer, ignored, kind)` and `IIgnoreProvider.isIgnoringAsync`.** A
  caller that can wait - an offline ignorer, a command, a queued request - gets a future the provider
  may complete after loading what it needs, off the calling thread. The chain walks the broader kinds
  like `isIgnoring`, completing `true` on the first provider that says so and `false` only after all
  of them answered. A provider that does not override it answers its synchronous `isIgnoring`, which
  stays the in-memory hot path for chat.

## [3.0.1-alpha.49] - 2026-09-28

Reading an item stops losing what an older server keeps in the tag, and a single-page gui list can use
its arrow slots.

### Added

- **`ListComponent.spillIntoPageArrows(boolean)`.** While the whole list fits on one page counting the
  page-button slots, those slots hold entries: a 24-slot region with two arrows shows up to 26 entries
  on one screen, filling the region first and then previous, then next. From 27 on the list pages over
  the region alone and the arrows are drawn, so every page keeps the same size. Works for a materialized
  list and for a `PageSource` with `total(...)`.

### Changed

- **`ItemDataPartNBT` takes its engine in the constructor, and `getKeysOwnedElsewhere()` is gone.**
  `getPathsOwnedElsewhere()` answers the tag paths left out on that engine's runtime.

### Fixed

- **`nbt:` leaves out only what an active key already writes.** It used to strip `ench`, `Enchantments`,
  `HideFlags`, `CustomModelData` and `Damage` on every server, so on a server too old for `enchant:`
  (below 1.13) an enchanted item was read, and saved, without its enchants. The whole `display` compound
  was stripped too, which lost a leather armour's colour on every version: now only `Name` and `Lore`
  are left to `name:` and `lore:`. From 1.20.5 the tag is custom data only and nothing is stripped.
- **A read no longer reports the keys a server is too old for.** Every item read on 1.7.10 came back
  incomplete, naming `CustomModelData`, `hideflags`, `components` and `enchant`, which warned on every
  config save. Only a capability missing on a server new enough is a gap now.
- **`/iteminfo` keeps the copyable item-data block clean.** A real gap is shown on a line of its own
  instead of inside the block that is pasted into configs.

## [3.0.1-alpha.48] - 2026-09-24

The command framework learns to leave text alone and to clean up after itself: flags can be switched
off per command or per subcommand, read inside a variadic tail, and every global argument parser has an
owner that takes it back.

### Added

- **`@FinalCMD(flags = false)` and `@SubCMD(flags = false)`.** A command whose arguments are free text
  turns flag extraction off: every token reaches the method as a positional, the bare `--` included,
  and a word like `-zombie` is just a word. A method of such a command cannot declare an `@Arg.Flag`,
  and the refusal names the declaration that turned flags off. On a subcommand the switch covers its
  own window only; the words before its label are walked before the subcommand is known, so they follow
  the command's setting. A subcommand can only turn the scan off, never back on.
- **A declared flag readable inside the variadic tail.** `@Arg.Flag(insideTail = true)` makes a marker
  of that flag extracted even after the tail opened, and it leaves the tail: `/kit give Steve vip 7d -sb`
  reads `-sb` as the flag and hands `"7d"` to the tail. Any other marker-shaped word in the tail stays
  text, so the `--` escape is still only needed before the tail.
- **`ArgParserManager.addGlobalParser(owner, ...)` / `addGlobalContextualParser(owner, ...)`, with
  `unregisterGlobalParser` / `unregisterGlobalContextualParser`.** A global parser is now owned by a
  plugin. Taking it back restores the parser it had covered, so a plugin reload never leaves a type
  without one, and registering over another plugin's parser logs a warning naming both.

### Changed

- **`ArgParserManager.unregisterAll(ECPluginData)` releases the global parsers too.** The default
  `onECPluginShutdownPre` calls it together with the command teardown, so a plugin that is disabled or
  reloaded leaves no parser behind. The platform's builtin parsers are owned by the core itself, so a
  plugin's `unregisterAll` can never take them.

## [3.0.1-alpha.47] - 2026-09-24

A round of small additions the sibling plugins were asking for: ignore providers, a way to tell an
installed plugin from a running one, player queries beyond the loaded set, and a handful of
conveniences on `FPlayer`, config, the GUI list and the ontime provider.

### Added

- **`ECIgnores`, per-kind player ignore providers.** `IgnoreKind` names what is ignored (chat, private
  messages, teleport requests) and each kind can be answered by a different plugin through an
  `IIgnoreProvider`; a kind nobody answers ignores nobody. `isIgnoring` also honours a broader kind
  that covers the asked one - ignoring `CHAT` hides private messages too. Providers must be
  thread-safe, because chat asks once per recipient per line, and `removeProvider` only evicts the
  provider it is given, so a disabling plugin never removes its successor. Reached through
  `ECProviders.getIgnores()`.
- **`PlayerController.queryPlayers(Query)` and `getLoadMode()`.** `queryPlayers` matches the stored
  rows, so it reaches players `getAllLoaded()` does not hold when the load mode is `RECENT`. A loaded
  match comes back as the live instance; an unloaded one is a detached copy that is never cached and
  persists nothing - resolve it with `getPlayerData(UUID)` to edit it.
- **`IPlatform.isPluginEnabled(String)`.** `isPluginLoaded` now means installed, `isPluginEnabled`
  means installed and running; `ECListener`'s required plugins and the LuckPerms fallback ask the
  latter. The test engine gains `Platforms.pluginsDisabled(...)` for the installed-but-not-running case.
- **`FPlayer.hasPlayedBefore()`, on both platforms.** Bukkit answers from the player file, so during a
  first session it stays `false` until the player leaves; Hytale answers whether its universe player
  storage holds a file for the player, which the server writes on its own schedule, so it can turn
  `true` while the first session is still running.
- **`FCommandSender.sendRawMessage(String)`.** Shows text as written: section-sign codes apply and an
  `&` stays plain text, for a chat relay or a Discord bridge. `FCColorUtil.sectionCodedComponent`
  is the matching component builder.
- **`ConfigFactory.openAll(plugin, folder, recursive)` and `ConfigFactory.copyAsset(plugin, assetPath,
  target)`.** `openAll` opens every `.yml` / `.yaml` in a folder, in path order, and returns an empty
  list for a folder that does not exist yet. `copyAsset` seeds a default file out of the plugin's jar
  and never touches a target that already exists.
- **`ListComponent.every(long ticks)`.** A GUI list can redraw on a clock of its own while the screen is
  open, for entries that read a clock such as a countdown; the source is read again on each pass.
- **`OntimeManager.removeProvider(provider)`.** A provider takes itself back on shutdown and the core's
  own answer (zero for everyone) returns; a provider already replaced is left alone.
- **`HyFCScheduler.getMainWorldTps()`, `tpsOf(World)` and `ticksToMillis(ticks, tps)`.** Hytale ticks
  are scheduled on the world's own configured tick rate instead of a fixed 20, falling back to the
  server default of 30 when there is no world to ask.

### Changed

- **`AccountSection.merge` receives a `MergeReason`.** `IDENTITY_LINK` combines the rows of different
  identities, where a balance must add up; `WRITE_CONFLICT` reconciles two versions of the same row
  written by two servers, where adding would count the shared history twice and keeping the backend's
  version is a valid answer. A section whose combination is the same either way ignores it. The
  signature changed, so existing `merge` overrides must take the new parameter.
- **`IEconomyProvider` recommends main-thread writes instead of requiring them.** Threading is not
  enforced by the bridge; reading and writing from the main thread is recommended, and off it only
  reads are.
- **A stored location map that is empty reads as an unset location** instead of failing to decode.
- **The build moves to EveryDatabase 1.5.0**, where a `BigDecimal` read back from storage keeps its
  scale instead of coming back as a double.

## [3.0.1-alpha.46] - 2026-09-24

The Forge route gets an exit: every registration hands back a handle that undoes it.

### Added

- **`ForgeRegistration`, returned by every `ForgeListener.registerListener(...)`.** `unregister()` takes
  the listener off every bus that registration reached, so a plugin can undo its Forge listeners in its
  own shutdown instead of asking for a server restart. Only the first call does anything, and a hybrid
  that offers no way to take a listener off a bus fails with an `IllegalStateException` naming the bus
  and the member it looked for.

### Fixed

- **`unregister()` reaches every bus even when one of them fails**, instead of stopping at the first
  failure and leaving the rest registered.
- **The Mohist handler table is safe to change while an event is posting**, so a listener registered or
  removed mid-post no longer disturbs the dispatch in flight.

## [3.0.1-alpha.45] - 2026-09-24

The Bukkit half of the test engine is published, so a plugin's own Bukkit tests run on the same doubles
this repository uses.

### Added

- **`evernifecore-minecraft-tests`.** A plugin's Bukkit tests link against the relocated fat jar, so the
  kit brings the Jackson stack libby would download at runtime plus the `common-tests` engine rewritten
  onto the same relocated names. `spigot-api` is left out of its POM (the server API version is the
  consumer's choice) and the relocated Jackson modules stay discoverable through their service files.

## [3.0.1-alpha.44] - 2026-09-23

Forge and NeoForge detection made honest, and the dependency floor moved up.

### Changed

- **The build moves to EveryLibs 1.1.0 and `hytale-server` 0.6.8.**
- **The 1.7.10 default Forge registration also listens on FML's own bus.** 1.7.10 posts `TickEvent` and
  the FML `PlayerEvent` family on a bus of its own, so a registration on `MinecraftForge.EVENT_BUS`
  alone never heard them. From 1.8 FML hands out that same bus and it is registered once.

### Fixed

- **A Forge bus the server carries but cannot load is refused, not skipped in silence.** It used to read
  as absent, so the Arclight registration dropped every bus without a word.
- **NeoForge hybrids are recognised.** The loader detection stopped at the Forge 1.13+ `ModList`, so a
  NeoForge hybrid read as a plain Bukkit server and `isModded`, `isModLoaded` and `isFakePlayer` all
  answered `false`. Fake players are now recognised by reading the entity class directly, without
  needing NMSUtils.

## [3.0.1-alpha.43] - 2026-09-06

Accounts get friendlier to integrations and to commands, and the Hytale platform stops stubbing three
calls.

### Added

- **`AccountSection` as a command argument.** The token still names a player, but the row handed to the
  method is the one of that player's account, so two linked identities resolve to the same live
  instance. The value carries no player identity, so a command that also needs the name or the online
  state declares the player as a second parameter. The player lookup shared with `IPlayerData` moved
  into a common base.

### Changed

- **An account can be created under its anchor member's uuid.** `Accounts.linkExternal(...)` with an
  explicit account id may now pass the uuid of the player the account is being created for, which is how
  a network whose backend mints the platform uuids keeps `accountId == platform uuid` past the first
  link. That member is then the account's key and can never leave through `unlink`; every other member
  is an ordinary alias. The uuid of any other stored player is still refused.

### Fixed

- **Hytale `IPlatform` console and player command dispatch, and the third stub, are wired to the real
  API.** The code already existed in `FCHytaleUtil` and was never reached. The returned boolean reports
  dispatch only, since Hytale hands back no success signal.

## [3.0.1-alpha.42] - 2026-08-30

PlaceholderAPI presence is answered by the platform that owns it, the running bootstrap is published by
the core, and the Arclight Forge route stops claiming NeoForge servers.

### Added

- **`ECBootstrap`, the running bootstrap instance published by the core.** A plugin's common bootstrap
  declares `ECBootstrap<MyBootstrap> INSTANCE = ECBootstrap.of(MyBootstrap.class)` and reads it back
  through its own accessor. Publishing used to be the plugin's job across four lifecycle hooks, and
  missing the last one silently kept handing out an instance that had already shut down.

### Fixed

- **`PAPIIntegration.isPresent()` asks the platform.** It returned a hardcoded `false` while its
  siblings delegated, so every guarded registration was disabled on every server, with no error and no
  log, including the core's own Hytale loader.
- **The PlaceholderAPI probe names each platform's own class.** The Bukkit probe named the Hytale
  plugin's main class, which no Bukkit server loads, so the expansion never registered and `parse()`
  returned third-party tokens unresolved.
- **`InnerPAPIRegisterer.register` is only called when PlaceholderAPI is present**, on both platforms,
  so a server without it no longer risks a `NoClassDefFoundError`.
- **The Arclight Forge route is refused on a NeoForge runtime.** The Arclight brand spans eras that
  disagree on where the Forge types live; on a NeoForge Arclight the route used to win detection and
  die at first use with an unrelated `NoClassDefFoundError`. Now `isAvailable()` answers `false`,
  callers get the clean `IllegalStateException` a plain Bukkit server gives, and one warning names both
  classes.

## [3.0.1-alpha.41] - 2026-08-18

Account lifecycle becomes observable, and a Hytale player whose data failed to load is no longer let in.

### Added

- **`ECAccountLinkedEvent`, `ECAccountMergedEvent` and `ECAccountUnlinkedEvent`.** `Accounts` posts them
  on the bus as each operation completes. They are bus-only events (never mirrored into a platform bus)
  and are posted on the account pipeline's completion thread, so a handler must not assume the main
  thread. A link that attaches an identity without fusing a second account is `Linked`; two whole
  accounts fusing is `Merged`.
- **Audit stamps on accounts.** `Account` records `createdAt`, and a linked member records `linkedAt`
  and `linkedBy` (an `AccountActor`, the player, console or integration that performed the link).

### Changed

- **The build moves to `hytale-server` 0.5.9.**

### Fixed

- **The Hytale connect is denied when player data fails to load.** A failed login-time load used to
  admit a data-less session, where a fresh profile could overwrite the stored one. The setup connect
  event is now cancelled with a reason instead.

## [3.0.1-alpha.40] - 2026-08-16

The event bus becomes inspectable: a subscription is a value with options and a failure policy, lookups
no longer scan every handler, and `/ecore events` shows who listens to what.

### Added

- **`/ecore events [type]`.** Without a type it lists the subscribed event types with their counts and
  the active listener watches; with one it prints the bus subscriptions in delivery order and what
  every native audience reports, listening or silent, with the native listeners it can name. A type that
  only implements `IECEvent` is not put to the audiences, since no platform can ever see it. The type
  may also be one only a listener watch knows about, which is the case for an event nobody has
  subscribed to yet.
- **`ECSubscribeOptions` on functional subscriptions.** A subscription can skip cancelled events or
  hear only the exact class it named, the same options the annotation reads. The subscription handed
  back is a view an operator can list: type, options, subscriber and owner.
- **`ECEventExceptionHandler`.** A subscriber that throws goes to the bus's handler: the global bus
  keeps logging, a scoped bus may fail the test instead. Under `@ECoreTest` the global handler is
  swapped for a failing one for the length of the class, so a broken subscriber fails the test at the
  post that drove it.
- **`describeListeners` on the audience SPI.** Descriptive only; `hasListeners` keeps deciding
  presence. The Hytale and Forge audiences inherit the empty default.

### Changed

- **Bus subscriptions are indexed by the class they named.** The plan of a concrete event class is
  assembled from the lists of its ancestors, so registering a plugin's listeners no longer costs every
  other plugin's handlers per event class. Ties keep the global subscription order.
- **The Bukkit audience honours the `exact` option.**
- **A `with...` change that alters nothing hands back the same `ECSubscribeOptions` instance.**

## [3.0.1-alpha.39] - 2026-08-15

Bukkit events run through the bus, and a producer costs nothing while nobody listens.

### Added

- **`ECEventBus.hasListeners(Class)` and `postIfListened`.** The bus answers whether a post of exactly
  that class would reach anyone: local handlers by assignability, native audiences only for an
  `ECEvent` on a mirroring bus. `postIfListened` builds the event only on a yes. The audience SPI now
  takes the class instead of an instance, since the question is asked before the event exists.
- **`watchListeners`.** Follows a class's listener presence and runs one action when the first listener
  arrives and another when the last leaves, with the callbacks outside every lock. A native audience
  that can see its own registrations pushes changes through `refreshListenerWatches`; one that cannot
  is polled. `unsubscribeAll` drains the plugin's watches after its subscriptions.
- **`ECListener.registerWhileListened`.** Registers an on-demand producer on the first listener, bus or
  server, and unregisters it on the last.
- **`ECEvent.getHandlerListOf(Class)`.** Every EC event gets a `HandlerList` of its own on Bukkit, so
  the native gate answers per event type instead of for the whole family, and the common events
  declare the static `getHandlerList` that points at it. Every EC list reports its mutations to the
  bus.

### Changed

- **The chunk-change, craft and damage events extend `ECEvent`.** Bus subscribers and
  `@ECEventHandler` methods hear them, the thread guard covers them, and a Bukkit `@EventHandler`
  works unchanged. `PlayerMoveListener` compares chunk coordinates arithmetically and only looks
  chunks up when a listener exists.
- **The Forge audience reports no listeners while nothing can cross.** Answering the hybrid flag held
  every listener watch open, and built every gated event, on the hybrid servers this project runs on,
  for a bus no event reaches yet.

### Fixed

- **A producer whose registration blew up is retried.** The registered flag drops back on any exit that
  did not register, so a producer never stands as registered while nothing is.

## [3.0.1-alpha.38] - 2026-08-15

The Forge listener code moves into the core and resolves the Forge side by name, so a Bukkit jar builds
without any Forge artifact.

### Added

- **A forge audience.** `McForgeAudience` mirrors `ECEvent`s into the Forge bus next to the Bukkit
  one, registered in the Post enable hook.

### Changed

- **The Forge listeners live under the `minecraft` package.** This is a source-incompatible move:
  the previous package shipped in the deployed jar, so every plugin importing it needs its import
  rewritten. The CatServer adapter was dropped; nothing referenced it.
- **The Forge side is resolved by name, and its build-time jars are gone.** A compiled Forge type puts
  a descriptor in the bytecode, and the eras disagree on it (`MinecraftForge.EVENT_BUS` is a `cpw.mods`
  bus on 1.7.10 and an `IEventBus` from 1.16.5 on). The Mohist bridge registers programmatically instead
  of through an `@EventHandler` method. Building `:minecraft` needs `mohist-1.16.5-api.jar` in
  `PublicLibs/Bukkit`.
- **Detection is total.** A platform that only half-matches loses the Forge route and says so, where it
  used to fail the class initialization and turn every later call into a `NoClassDefFoundError`.

### Fixed

- **A by-name lookup that throws is refused, not only one that misses.** A hybrid's rewritten
  classloader raises a `LinkageError` from inside the lookup, and the raw error that escaped named a
  Bukkit class for a failure on the Forge side.

## [3.0.1-alpha.37] - 2026-08-14

Logging stops reading external text as a format string, and the test count learns its scope.

### Added

- **A `countTests` Gradle task.** Runs every module's test task and prints one line per task, the total
  with how many tasks it summed, and the tasks it left out, so a number never travels without its scope.

### Fixed

- **Externally built text is logged as a parameter, not concatenated into the format string.** A player
  name, a region name from config, a collection name or an exception message can contain `{}`, and when
  a `Throwable` followed, the placeholder consumed it and the stack trace never reached the line meant to
  explain the failure. Sites pasting only class names, method names, enum constants or numbers are
  unchanged; `ItemEngine.warn` keeps its single-`String` signature.

## [3.0.1-alpha.36] - 2026-08-14

The logging stack, rebuilt: a message format that cannot throw, one door for modular logging, and a
logger that answers before the server does.

### Added

- **`ECLogFormat`, `{}` messages that never throw.** Placeholders are filled left to right and every
  way the call could fail has a defined output instead of an exception: a placeholder with no
  argument stays literal, surplus arguments are appended in brackets, `\{}` escapes, an array renders
  its contents, and a `toString()` that throws becomes `<toString failed: FQCN>`. **A `Throwable` in
  the last position that no placeholder consumed has its stack trace appended, at any level** - which
  is why no `severe(String, Throwable)` overload is needed anywhere. The formatter is shared by the
  console logger and the file logger.
- **`ECLogLevel` on the log SPI.** `ILogAdapter` is now one method, `log(ECLogLevel, String)`:
  `common` names the four severities itself instead of imposing `java.util.logging` on every platform
  that implements the SPI, and mapping them onto the server's own logger is the adapter's whole job.
  Both platform adapters map `DEBUG` onto `INFO`, because those consoles filter everything below it.
- **`ECFallbackLog`, so `EverNifeCore.getLog()` always answers.** With no plugin data plugged in - a
  static initializer that beat the bootstrap, a plugin that reached the core first, a bare JUnit run -
  the call returns a logger publishing to the JUL logger named by `ECFallbackLog.LOGGER_NAME`, which
  is where an operator points a `logging.properties` handler. It needs no platform and no config.
- **Platform gating for debug modules.** `IDebugModule.isAvailable(IPlatform)` plus the new
  `PlatformId` constants: a module the running platform does not have is never seeded into
  `config.yml`, cannot log even when the file says its switch is on, and a key inherited from another
  platform is **removed from the file** by the next read - on its own, with nothing else pending.
- **`ECPluginData.loadDebugConfig()`, an explicit read of the `DebugMode` block.** The enable runs it
  before the first hook, so the whole enable already logs under the switches the file asks for, and
  the reload runs it up front, so the reload's own debug lines obey the edited file. It always
  re-reads and writes back only when it completed the file. Afterwards a query answers from memory and
  touches no disk; a query that somehow arrives first still triggers exactly one read however many
  threads race it.
- **A builder for `FCFileLogger`, and a roll on open.** `of(File)` / `of(File, String)` /
  `of(ECPluginData, String)` open a builder carrying `withTimestamps([pattern])` and
  `rollOnOpen([pattern])`; nothing touches the disk until `build()`. The roll archives the file
  already at the target the way a server treats `latest.log`, and never overwrites: a pattern that
  resolves onto an existing name is counted up, counter before the extension. Also `isOpen()` and
  `getFile()`.
- **A file logger opened from a plugin is closed by that plugin's shutdown**, after the last teardown
  hook - so a plugin still writes its closing lines during its own teardown, and one handle that
  refuses to close does not keep the others open. The two ownerless ports stay the caller's business.
- **An identity cache for plugin data.** `ECPluginManager` answers a known plugin object from an
  `IdentityHashMap` consulted before it validates or names anything, so a log call from a hot path no
  longer pays for a platform round trip. `IECPluginBootstrap.clearCachedPluginData()` is the
  bookkeeping that keeps the shortcut from outliving the registry entry.

### Changed

- **Log messages are `{}`, not printf.** `ECLogger` formatted with `String.format`, so a stray `%` in
  a message ended the call with `UnknownFormatConversionException` - a log line that became the
  incident. Nothing throws now, and a `%` is ordinary text.
- **Modular logging has one door.** The ten `*Module` methods of `ECLogger` are gone; a module logs
  through itself - `MyDebug.ARENA.debug(...)` / `.info(...)` / `.warning(...)` / `.severe(...)`.
  `ECLogger` and `IDebugModule` both lost their type parameter, so no call site carries `ECLogger<?>`
  any more. `debug` is the only verb the switch gates; the other three tag the line with the module
  name and always log.
- **`ECPluginManager.getECPluginsMap()` returns an immutable snapshot** (`Map`, was a live
  `HashMap`). The live map was a second exit from the registry, and removing a plugin through it
  would leave the identity cache answering for a plugin that no longer exists. Removal goes through
  `removePluginData(...)`.

### Removed

- **`ECLogger.severe(String, Throwable)`**, made unnecessary by the trailing-throwable rule. The call
  site is unchanged - it now resolves to the varargs verb - and the trace still lands next to the
  message it is about.
- **`info(Supplier)` / `warning(Supplier)` / `severe(Supplier)`**, on both `ECLogger` and
  `IDebugModule`. Nothing gates them, so the `get()` always ran: a supplier there bought laziness that
  did not exist. `debug(Supplier<String>)` stays, on both, because that one is gated.
- **`PDLog`**, and every private `Logger.getLogger("EverNifeCore")` behind it - thirteen files' worth
  of emergency loggers written because `getLog()` could throw. It cannot any more.
- **`FCFileLogger`'s public constructor and `getPs()`.** The `PrintStream` was a second way to write
  into a file the logger was already flushing per line; the constructor is the builder's now.
- **`ECPluginData.setDebugEnabled(Boolean)`.** The boxed form existed so `null` could mean "forget
  what you read"; that meaning is `loadDebugConfig()` now, and keeping both would have left
  `setDebugEnabled(null)` as a side door back into the unloaded state. The primitive stays as the
  hook for tests and tooling.

### Fixed

- **An escaped placeholder read the same way with and without arguments.** A fast path for the
  argument-less call skipped the scanner, and the scanner is what consumes an escape - so
  `format("a \{} b")` leaked its backslash into the log line while `format("a \{} b", "x")` did not.
  The shortcut now fires only where neither a placeholder nor an escape can exist.

## [3.0.1-alpha.35] - 2026-08-12

A section a query materialized answers for itself, and an account can list the identities it holds.

### Added

- **`PlayerController.getAccountMembers(accountId)`** - the player identities linked into one
  account, as a single indexed query over the base collection. An `AccountSection` could not list
  its own members: it holds one row for the account and knows nothing about the players sharing it,
  and `PlayerData.accountId` carried no index, so the answer meant scanning the whole base. The
  field is now `@Indexed` - on EveryDatabase 1.4.0 a `UUID` is indexable directly, so this needs no
  surrogate `String` field and no explicit `type`. A player already in the cache comes back as that
  live instance, so a caller never ends up holding a second copy of one player.

### Fixed

- **A `PDSection` read straight from the backend no longer fails on the members that need no player.**
  `querySection` returns decoded rows without loading their players - that is the point of it, and the
  test pinning the section cache at zero after the query says so - but every member delegating to the
  attached `PlayerData` threw `NullPointerException` on such a row, `getName()` included. `getName()`
  and `getPlayer()` now answer `null`, joining `getUniqueId()`, `getStorageKey()` and
  `isPlayerOnline()`, which already handled it. The members that genuinely read the PLAYER -
  `getFirstSeen`, `getLastSeen`, `getLastSaved`, `forceSavePlayerData` and the `getPDSection*` family -
  throw `IllegalStateException` naming what is missing and pointing at `getUniqueId()`, instead of a
  bare NPE. Returning `0` for the timestamps was rejected deliberately: "first seen in 1970" is a
  silent wrong answer an inactivity sweep would act on.

## [3.0.1-alpha.34] - 2026-08-11

Per-block data, rebuilt as a write-back store on the plugin's own backend.

### Added

- **`SVWorldDataManager<O>`, per-block data on any backend.** One persisted entity per
  `(world, chunk)`, and the instance living in the cache IS the state: a write mutates it under that
  chunk's monitor and a flush persists it later. `getBlock`/`peekBlock`/`getChunk`/`getRange`,
  `setBlock`/`removeBlock`/`computeBlock`, each also taking a `WorldBlockPos`. `getRange` is a cube
  and costs one backend call however wide the radius. The storage is a plugin-owned `ECStorage`, so
  the format on disk and the `Ref` graph are the ones the plugin's own config declared.
- **A cache preset an admin edits.** `policy` (`ALWAYS | TTL`), `ttl-seconds`, `max-chunks` and
  `preload` (`AUTO | ALWAYS | NEVER`), each default written into the section. `AUTO` reads the whole
  collection at boot exactly when the cache would end up holding it anyway - which is what a store
  built with no cache setting does. `NOCACHE` is refused with the reason: a changed block lives in
  the cache until the flush persists it.
- **A flush that cannot lose a write.** Every changed chunk goes out as one batched write of a
  snapshot taken under its monitor, a chunk left with no blocks has its entity deleted, and a failed
  write leaves its chunks dirty for the next pass. The `FlushReport` is returned and logged. It runs
  on a daemon thread of its own every ten minutes, jittered so servers sharing a backend do not flush
  in lockstep; `close()` stops it and persists what is left, bounded at 30 seconds.
- **A grid sentinel per collection.** The chunk size a collection was written with is recorded under
  its reserved `$meta` key, and a server whose grid disagrees is refused at build time - naming both
  sizes and the two ways out - instead of reading keys that name chunks of another size.
- **Ref participation, declared.** A store joins its plugin's `Ref` graph by default, so a `Ref` held
  elsewhere in the plugin resolves the live chunk; the second store of the same plugin is refused by
  name and points at `ISOLATED`, which collides with nothing and is invisible from outside.
- **Change listeners.** `onChange(...)` is called after each block change, outside every lock, and a
  replace fires once carrying both sides.
- **Coverage for the block store.** The write-back cycle against the in-memory and H2 backends, the
  cache preset and the preload, TTL against unsaved writes, the range cube's exact border, the `Ref`
  graph, the grid sentinel, concurrent writers against a failing backend, and the legacy import.

### Changed

- **`ECDebugModule.SVDATA_MANAGER` is now `SV_WORLD_DATA`.** The module name **is** the config key,
  so an existing `config.yml` keeps an orphaned `DebugMode.DebugModules.SVDATA_MANAGER` entry - not
  read, not deleted - and gains `SV_WORLD_DATA` seeded to `true` beside it. Delete the orphan by hand.
- **The legacy region-YAML importer reads a whole file per round trip.** One key-only lookup names
  every chunk of a region file the collection already has, where it used to ask once per chunk; what
  is missing goes out as one write. It still never deletes a YAML file and never lets a broken one
  abort the run.
- **A world name may not start with `$meta`.** That prefix opens the key space the store reserves for
  its own metadata, so the write is refused on the spot instead of being accepted and never persisted.

### Removed

- **The whole `worlddata` package.** `ServerData`, `WorldData`, `ChunkData`, `BlockMetaData`,
  `SVDataManager` and `WorldChunkDataBinding` are gone, with no shim - the in-memory tree they formed
  is the model that got replaced.

## [3.0.1-alpha.33] - 2026-08-10

The GUI framework, rebuilt in-house from title to teardown.

### Added

- **A GUI framework, in place of the deleted one.** `Gui` and its views, `Region`/`SlotSet`, icon
  states and cycles, list components with paging, storage regions that write through to an
  `ItemStore`, a navigation chain that carries a result back, and `askOnChat` for a free-text answer.
  Screens are declared once (`@GuiLayout`) and every window is painted for the viewer who opened it.
- **Layout files an admin owns.** A layout seeds its own YAML - type, rows, icons, slots, language
  blocks - and a per-language overlay restyles only what it names. `/ecoregui` (permission
  `evernifecore.command.gui`) diffs a class against its file and writes the missing keys.
- **`StoredInventory`, and a save format with a version on it.** A stored inventory carries its
  size, its per-slot ceilings and a schema version, so an old file is read forever and a file written
  by a newer version is refused with a message instead of read wrong.
- **A text-recipe item engine.** `ItemEngine` builds an item out of lines (`type:`, `amount:`,
  `name:`, `lore:`, `enchant:`, `nbt:`, `components:`, ...), each part declaring the runtime it needs;
  `ItemRuntime.probe()` measures the server once and a part the server cannot serve is refused by
  name instead of crashing where it is used.
- **`checkLinkage`.** A build gate that reads the compiled bytecode and asks every supported server's
  API jar whether each `org/bukkit` reference resolves there - including the class/interface flip,
  which no presence check can see. It guards both `check` and `shadowJar`, and every knowingly
  guarded reference is declared, with its site, in `tools/linkage-allowlist.txt`.
- **`minecraft:modules:modern`.** The artifact compiled against the post-flip shape of `Biome`;
  `BiomeAccessHolder` loads it or the legacy one by asking `Biome.class.isInterface()`.
- **Version table answers about releases.** `MCDetailedVersion.getReleaseFamily()`,
  `getLowestRelease()` and `getCraftBukkitClassNames(...)`, plus `MCVersion.v26` for the year-based
  scheme.
- **`McFCScheduler.repeatSyncInTicks(...)`**, and `scheduleSyncInTicks` now hands back the task.
- **Coverage for the command tree and the parse engine.** The tree, its captures, its registration
  errors, tab over the tree, `ParseResult`/`ParseOutcome`, the parser routing table, the contextual
  call grammar, the declarative flag matrix and the marker grammar, the tree help and its locale
  keys, the registry file and the access contract, the builtin commands against their own framework,
  and each platform's own parsers against the registry.
- **A page speaks the reader's language.** `setFormatHeader`/`setFormatLine`/`setFormatFooter` accept
  a `LocaleMessage`, and the header, the count and the navigation bar are resolved per recipient
  instead of in the plugin's default language.
- **Two named levels of placeholder.** `addRowPlaceholder` is computed once per entry and shared by
  everyone reading the page; the new `addViewerPlaceholder` is computed once per entry per reader, so
  a line can highlight the reader's own row or answer for their own state.
- **`PageSnapshot`, `CachePolicy` and `invalidate()`.** A page caches one ordered read of its source -
  the half nobody's language changes - with a policy declared where the cost is known: `ttl`,
  `none` or `manual`.
- **Three navigation strategies.** `PageNavigation.command("/finaljobs top %page%")` re-runs the
  caller's own line, `registered("plugin:name")` navigates by name through the new `/ecpage`, and
  `session()` keeps a ten-minute handle that only its own reader may use.
- **`PageTheme`, and an empty state.** The chrome is a theme (`classic()`, `autoFit()`, `none()`)
  instead of three booleans, and a page with no entries says so instead of printing buttons pointing
  at page 1 of 0.
- **The test engine refuses like a server.** The platform doubles refuse what a real server refuses,
  conserve items through drags and let a test player go offline, and the pieces needed to run the
  apparatus without a server are published.
- **Coverage for the gui framework.** Geometry and the slot codec, the click path from surface guard
  to dispatch, open refusal and teardown, render diff and layers, layout seeding and reload,
  per-viewer language, storage regions and the editable region, navigation and the chat prompt.

### Changed

- **The version table is ordered by release, not by a folded number.** Comparison walks digit group
  by digit group, which is what makes `26.2` land above `1.21.11`; constants declare the lowest
  release they cover instead of an integer; a server whose reported version string does not read as a
  release now fails by name instead of being guessed as the newest known one.
- **`IPlatform.runOnMainThread` means what it says.** It runs inline when the caller already is the
  main thread and schedules otherwise; the always-wait-for-the-next-tick form - which enable-time
  bootstrap depends on - is now `runOnMainThreadNextTick`.
- **The core compiles and tests against `spigot-api` 26.2**, with NBT-API on 2.16.0. The supported
  floor is unchanged (1.7.10): `checkLinkage` is what proves it, era by era.
- **Bean Validation rides into the jar unrelocated and pinned.** `jakarta.validation-api` is declared
  in the version catalog, because it is the contract a plugin's own validation rules compile against.
- **`FCSoundUtil.pickByEra` takes an `MCDetailedVersion`** instead of an era number.
- **`PageViewer` takes one type parameter and a step builder that asks for the ceiling.**
  `PageViewer.of(Class).source(...)` then `maxEntries(...)` or `unlimitedEntries()`; there is no
  default ceiling to be surprised by. Ordering is declared with `orderBy(...).ascending()` /
  `.descending()` and is the order that was asked for - the fixed `Collections.reverse` and the
  comparator nobody asked for are gone. Without `orderBy`, entries come out as the source returned
  them.
- **`showAll` shows all of it.** `maxEntries` caps the read and `pageSize` slices the message; what
  the ceiling left out is counted and announced in the hover of the total, costing no line of chat.

### Fixed

- **An action bar lasts as long as it was asked to.**
- **The dependency loader survives a class loader libraries cannot be injected into.**

### Removed

- **The old GUI stack, and triumph-gui with it.** `FCGuiFactory`, `PlayerGui`, `GuiComplex`,
  `PaginatedGuiComplex`, `GuiItemComplex`, `ComplexGuiBuilder`, `PaginatedComplexGuiBuilder`,
  `LayoutManager`, `FCLayoutScanner`, `LayoutIcon`/`LayoutIconBuilder`/`LayoutIconData`,
  `LayoutBaseData`, `IHasLayout` and `ConfigParseEngine` are gone. The shadow jar no longer carries a
  single relocated triumph-gui class.
- **`MCDetailedVersion.getValue()`, `getShortValue()` and `getShortVersion()`**, along with the
  constants `v1_11_R2`, `v1_12_R2`, `v1_14_R2` and `v1_15_R2` - revisions that never named a distinct
  release.
- **`/ecoredictinfo menu`.** The subcommand is gone; a server that ran an earlier version still has
  the old click persisted in `localization/lang_<LANG>.yml` and should delete that entry.
- **`Settings.PageViewers` is gone from `config.yml`** - both `REFRESH_TIME` (now a `CachePolicy`
  declared on the page) and `FULL_LOCALIZATION` (the localized chrome is the only path now).
- **The per-send dynamic command links.** A page no longer schedules three `DynamicCommand` entries
  per send, each retaining the viewer for thirty minutes.

## [3.0.1-alpha.32] - 2026-07-31

The parse engine: one way to answer a parse, one way to call a parser.

### Added

- **`ParseResult`, routed by `ParseEngine`.** Every parse answers a result object instead of a value
  plus a convention about `null`. All builtin parsers route through the engine.
- **A resolution phase for contextual parsers**, which now share the plain parsers' call shape. A
  parser is resolved by its own type before assignability, so a subtype no longer captures a
  supertype's slot.
- **A contextual `ItemStack` can name the equipment slot it wants.**

### Changed

- The builtin commands were adapted to the tree and the parse engine.

### Fixed

- A bad config value is reported to the log, not to the console chat.
- Each Hytale inventory section restores into its own container.

## [3.0.1-alpha.31] - 2026-07-30

The command framework becomes a tree.

### Added

- **A command node tree with a recursive registration scanner**, walked and dispatched in five
  ordered phases.
- **A variadic tail on `@Arg`**, which now folds every argument source into one annotation.
- **One flag namespace for the whole command path**, with help lines rendered per path instead of
  mutated in place, and permission and validation evaluated over the whole path.
- Tab answers from the tree, and only where the tree can answer.

### Changed

- **The command registry file is opt-in and per plugin.**

## [3.0.1-alpha.30] - 2026-07-29

Storage stops being described by backend type and starts being described by role.

### Added

- **`/ecstorage` can move the whole network family to another backend in one command**, and shows
  where a key goes instead of listing keys flat.
- A plugin can reach the shared network backend.
- The network cooldowns get an entry the admin can see and edit.

### Changed

- **Backends are seeded by role, not by type**, and the network backend lives under a block that
  says network.
- Two file backends that would share a directory are refused; a bind that merely risks a shared
  write warns instead of aborting.
- EveryDatabase 1.2.0, with the file change feed off by default.

## [3.0.1-alpha.29] - 2026-07-28

Section caching gets one descriptor and an idle policy.

### Added

- **A section lifecycle descriptor replaces the cache knobs**, and registering a section now requires
  an explicit, stable id. A repeated registration is treated as a reload.
- **A configurable idle grace**, defaulting to one hour, applied to sections and to account rows
  alike; idle account rows are swept, not just player sections. The advertised floor is a real
  number rather than zero.
- The admin can override a section's lifecycle, and `AccountSections` gets a visible, editable entry.
- A slow login explains itself instead of just being slow.

### Changed

- **`ONLINE` is the default section lifecycle.**
- Unregistered-section and `NOCACHE` failures are loud; a write on a released section instance is
  reported.
- A plugin `ECStorage` can no longer silently outlive a reload.
- EveryDatabase 1.1.1 (single-flight loads); ECForgeListener 1.0.7, rebuilt against this API.
- The server version is detected from the release the server reports.

## [3.0.1-alpha.28] - 2026-07-27

The test apparatus becomes a module, and two long-standing platform lies are corrected.

### Added

- **`common-tests`**, this repository's test engine and a published library: platform doubles, an
  installable test world, the storage and PlayerData lifecycle fixtures, the command harness, the
  senders and the fake plugin. Providers can be unregistered so a suite can rebuild the platform.
  The whole suite was migrated onto it and the duplicated fixtures deleted.
- **One economy provider contract**, checked against every implementation.

### Changed

- **Chat text is measured against the chat font, not the map font.** `MinecraftFont` is the map
  font: it disagrees on eight ASCII characters and most of Latin-1, and has no glyph above U+0191.
- The platform is detected by a real Bukkit classpath entry, and `/svinfo` prints what it detected.

### Removed

- **ChatMenuAPI.** The chat expectation listener is now this project's own.

## [3.0.1-alpha.27] - 2026-07-27

One placeholder engine for messages, and the FancyText vocabulary settles.

### Added

- **A message owns its placeholder provider**, with keys taken literally, over a `RegexReplacer`
  on `${key}`. The framework's own messages moved onto it, including `${label}` and `${subcmd}`.
- A guarded message can state its condition instead of wrapping it.
- A page's own declaration beats the automatic key, and page lines are resolved with the project's
  placeholder engine and published only once the list is complete.

### Changed

- **The FancyText decoration surface is `setX`**, `SendCustom` speaks the FancyText vocabulary, and
  the chat adapter owns the one broadcast audience.
- `render` returns the trailing colour instead of storing it; a locale with no language at all
  renders its key.
- The README documents the current FancyText and locale APIs; server owners are warned that an
  unreachable storage backend stops the boot.

## [3.0.1-alpha.26] - 2026-07-25

### Added

- **`${key}` placeholders resolved lazily through a single engine.**
- **Opt-in per-player locale resolution**, with `/eclocale self` to choose a language, if enabled on config.yml
- FancyText convenience: `appendLine`, `send(List)`, `toLegacyString`, `toPlainText`.

### Changed

- **The command context is scoped to the thread that is executing it.**
- The chain has one append semantics: always splice, always copy. List-replace helpers return a fresh
  list instead of mutating.
- Locale key collisions are reported across the whole plugin, not per class.

### Fixed

- The config codec keeps click and item hover payloads literal, and decides the hover branch by the
  hover value rather than by its string form.
- Each page line is sent to one recipient instead of the whole array.

## [3.0.1-alpha.25] - 2026-07-23

### Added

- **A runtime registry makes FancyText hover pluggable**, and hover is persisted through it.
- `ZH_CN` in `LocaleType`.

### Changed

- **`FancyText` is an interface with `FancySegment` as its leaf.**
- Click and hover types are written explicitly in the codec, and the click/hover vocabulary is
  unified across FancyText and `FCLocale` on both platforms.
- **The server stops when an enabled storage backend is unreachable.**

## [3.0.1-alpha.24] - 2026-07-23

The command surface becomes declarative.

### Added

- **`--name value` flags.** The tokenizer was reworked to the industry-standard syntax and the
  `@FlagArg` annotation finalized, with declarative extraction wired through `CMDMethodInterpreter`.
  Declared flags surface on help hover and tab-complete.
- **`def()` on `@Arg`** for declarative defaults.
- Registered commands are tracked on `ECPluginData`, with unregister APIs.

### Changed

- **`desc()` is gone from the command annotations in favour of `locales()`**, with a per-instance
  `LocaleMessage` override replacing `CMDData.desc`.
- Storage commands unified into `/ecstorage status|transfer`; `CMDAccount` renamed `CMDECAccount`;
  the `CMDECCooldown` set matrix collapsed into a `--network` flag.

### Fixed

- Varargs concat bugs in `FCArrayUtil`, plus ordering and array bugs the new registry tests exposed.

## [3.0.1-alpha.23] - 2026-07-23

### Added

- **A headless test harness for the FinalCMD command system**, and the matrix suites over it:
  registration, dispatch, `@Arg` parsing for the builtin parsers, usage/help/hover, tab-complete,
  the manual `MultiArgumentos` flag facility, and `ICustomFinalCMD`/`CustomizeContext`.

### Fixed

- Two headless locale gaps the dispatch tests exposed.

## [3.0.1-alpha.22] - 2026-07-22

### Added

- **`IECPluginBootstrap`**, the plugin lifecycle contract, with platform bridges, Pre/Post hooks and
  teardown-first cleanup. EverNifeCore's own mains run through it.
- **`runOnMainThread`**, a deferred-run primitive for both `Runnable` and `Supplier`.
- `IPlayerData.getNetworkCooldown`.

### Changed

- Cooldowns are organised into `player/` and `server/` subpackages, with builtin registration
  simplified and guarded against reload rebinding.
- `PlayerController`'s bootstrap is now `initialize`.

## [3.0.1-alpha.21] - 2026-07-20

The hardening pass reaches the platforms, and plugin-owned storage becomes a handle.

### Added

- **`ECStorage` absorbs `OwnedBackend` as an async per-plugin storage handle**, which reconnects
  after a core storage reload. A `Ref` inside a `PDSection` binds to the plugin's registry.
- An opt-in NBT-aware item similarity check, leaving the cheap default alone.
- LuckPerms meta is persisted and overridable; offline permissions resolve through LuckPerms.

### Fixed

- **Minecraft:** action bars are sent through Adventure with a public-API fallback, dropping the
  versioned `CraftPlayer` reflection; the action-bar and title queues are guarded against the async
  tick and cleared on quit; captured armor is cloned; `ComparableItemComplex` NBT is serialized so a
  match survives a reload; item damage is compared by value; per-era sound keys are modelled and the
  anvil-break key fixed; chunk changes are detected by coordinate and world instead of reference;
  paginated page numbers are clamped.
- **Framework:** silent losses in command method registration; argument parsers hardened against
  edge inputs; the dynamic-command registry bounded with a self-expiring map; `ECListener` is
  registered only when its required plugins are present and stays registered if `onRegister` fails;
  the Bukkit platform returns the real command-dispatch result; `IECEvent` reaches
  `@ECEventHandler` methods on every platform; update-check streams are closed.
- **Hytale:** teleport rotation, listener unregister key, placeholder parse null-guard, Vault
  economy assignment, `Vector2d` deserialized as double, the compact `Location` format validated,
  the chunk index widened to long, and opening the SQL backend fails fast with a clear message.
- EveryDatabase 1.1.0 (map order preserved, cache-sync scoped by store).

### Removed

- checkerframework, the dead `MinecraftArgumento` stub, the ignored flag parameter on
  `MultiArgumentos`, and the dead compound permission on `FinalCMDPluginCommand`.

## [3.0.1-alpha.20] - 2026-07-19

A hardening pass over the common module: about twenty correctness fixes, mostly in the areas the
rework had just moved.

### Fixed

- **FancyText and locale:** `FancyFormatter` cloning and empty-list access hardened and the
  main-thread block on send avoided; link and compound replacers applied per concatenated locale
  segment; empty locale maps guarded; backslashes escaped in placeholder replacements; zero-width
  fill strings rejected; the Adventure bridge closed on disable; cached page lines pinned during
  send.
- **PlayerData:** the freeze flag is re-read under the section lock before a flushed cell is
  cleared; the section cache migrates from the section manager so evicted-base cells transfer; an
  orphan section whose base is still cache-resident is kept; a disabled plugin's registry entries
  are released on unregister; `CacheableSupplier` is safe to read from several threads; a linked
  member's stranded former-key account row is deleted.
- **Storage:** the `openBackend` init failure is unwrapped into `StorageConfigException`; only a
  freshly claimed target collection is released on a failed transfer; `SVDataManager` pending writes
  are guarded by a stable monitor and an ordered concurrent set.
- A server-network cooldown is born persistent; unknown names are echoed in UUID normalization;
  config type adapters are deduped by class.
- The legacy migration logs, the storage backend docs and several stale javadocs were made honest.

## [3.0.1-alpha.19] - 2026-07-18

### Added

- **Third-party plugins can open their own inline backend** through a parameterized template;
  `openBackend` returns a handle carrying its backend definition.

### Changed

- `storage.yml`'s cache-sync block was redesigned and its backend references renamed.
- A finished legacy migration is consolidated into a single archive folder.

## [3.0.1-alpha.18] - 2026-07-17

### Added

- **Cooldowns remade as a server/player x local/network matrix**, with `/cooldown` to view and set
  across the whole reach matrix.
- **`ConfigFactory`'s type authority is bridged into the storage codecs**, so payload-schema
  migrations can be expressed over a type-aware `ConfigSection`.

## [3.0.1-alpha.17] - 2026-07-16

### Added

- The legacy migration tracks its progress in a metadata file, archives a legacy file only once all
  of it migrated, and narrates itself in the console and in a report.
- **A relocated compile view of the common module** is published, so downstream plugins compile
  against the classes the deployed jar actually carries.

### Fixed

- **FancyText on legacy clients:** sends are routed by chat capability, restoring hover and click on
  1.7.10; `&#RRGGBB` hex colours are parsed in `colorfyComponent`; a colour-name leak and unsplit
  newlines no longer garble the output; click events work again on pre-1.21.5 clients.
- `/fclocale list` no longer duplicates the active locale button.
- All kyori modules are included in the shadow jar.

## [3.0.1-alpha.16] - 2026-07-15

### Changed

- **Every version lives in the version catalog**, including the project version, and the build reads
  it from there.
- **Every module moved to the Java 25 toolchain**, with the bytecode caps declared at the root.
- **The CraftBukkit jars and the dead resolution overrides were dropped.** What remained of
  CraftBukkit is reflection strings resolved against the real server at runtime.
- EveryDatabase 1.0.9.

## [3.0.1-alpha.15] - 2026-07-13

### Added

- **`IECPlugin`**, and `ECTimeFormat` split out of `FCTimeUtil`.
- **Per-section schema migrations** with an eager sweep.
- A startup NBT-API self-test on the Crucible-fixed fork.

### Changed

- **[EveryLibs](https://github.com/EverNife/EveryLibs) is adopted**, dropping the duplicated reflection, util and executor classes.
- `jackson-dataformat-toml` is fetched through libby, and so is `commons-lang3` on Paper 1.16.5 when
  the server does not provide it.
- ECNmsUtils 1.1.5.

## [3.0.1-alpha.14] - 2026-07-06

The configuration engine is replaced.

### Added

- **`ConfigFactory`**, with the common built-in types registered centrally and the platform types
  registered by `IPlatform`. `FancyText`, `NumberWrapper`, `FCTimeFrame` and the item, inventory and
  position types describe themselves in config.

### Changed

- Every common and Minecraft call site was migrated to the [EveryConfig](https://github.com/evernife/EveryConfig) API, and `SVDataManager`
  world data now persists on the storage backend.

### Removed

- **The legacy Simple-YAML config engine.** EveryConfig is bundled in the shadow jar and Simple-YAML
  is no longer fetched at runtime.

## [3.0.1-alpha.13] - 2026-07-02

### Added

- **Runtime storage transfer**: write freeze, verified copy and re-bind, without stopping the server.

## [3.0.1-alpha.12] - 2026-07-01

PlayerData is rebuilt on a real database.

### Added

- **The EveryDatabase storage layer**: `ECStorage`, the registry and the backend types, configured
  through `storage.yml` (backend definitions, defaults and per-section admin config).
- **PlayerData and `PDSection` persist on EveryDatabase**, with per-plugin bindings, per-section
  cache policies, flush-on-quit and async login resolution.
- **Concurrent PlayerData writes resolve through a single visible first-wins `ADOPT_WINNER`
  pipeline.**
- **The account layer**: linked members, account-scoped sections and `/account`.
- **Integrity operations**: delete cascade, a paged orphan reaper and presence queries.
- **Legacy PlayerData YAML files are imported on first boot.**
- EveryDatabase's runtime dependencies are downloaded through libby; `docker-compose.yml` starts the
  network backends for local testing.

## [3.0.1-alpha.11] - 2026-06-21

### Changed

- **Gradle 9, and the whole project compiles on Java 25.**
- [EveryDatabase](https://github.com/EverNife/EveryDatabase) is added as a dependency, and the code prepared for the new PlayerData system.
- The vector API was updated from Hytale.

## [3.0.1-alpha.10] - 2026-05-27

### Added

- `INMSUtils` is back, and a prototype of `FCMinecraftAdventureUtil`.

## [3.0.1-alpha.9] - 2026-05-12

The platform seam gets its adapters.

### Added

- **`FCPlatformType`, `ArgumentoAdapter`, `FPlayerAdapter` and the platform vec adapters**, plus
  `IECBaseListener` in `api-contracts` so a platform listener is easier to extend.
- `ColorEnum` and an improved `FCColorUtil`.

### Changed

- **FancyText lives in common**, saved and loaded there; the Minecraft copy was removed.
- `registerConfigLoadableSalvables` and `registerArgParsers` moved to the platform.
- The WorldGuard default flags are no longer overridden by inheritance; reflection does it.
- `HyEverNifeCore` is now `EverNifeCoreHytalePlugin`.

## [3.0.1-alpha.8] - 2026-05-07

The great migration: about thirty-five subsystems left the Minecraft module for common.

### Changed

- **Moved to common and made platform-agnostic:** the locale system, config and PlayerData,
  `ECPlugin` and its events, listeners and `ECListener`, `ECLogger`, the console filter, the
  dependency manager, `FCScheduler`, `SimpleThread`, the cooldowns, `DynamicCommand`, `PageViewer`,
  placeholders and regex replacers, `ActionBarAPI`, `Argumento` and FinalCMD, `WorldData`,
  `CacheableSupplier`, `FCReflection`, `FCTimeFrame` and `DayOfToday`, ontime, the
  PlaceholderAPI and LuckPerms integrations, and `SaveConfigThread`.
- **A chat adapter replaces common's `FCTextUtil`**; `McEverNifeCore` implements the Minecraft side.
- `ProtectionHandler`, the integrations and the item/`ItemDataPart` layer were refactored to fit.

## [3.0.1-alpha.7] - 2026-05-02

### Added

- **The position system in common:** `BlockPos`, `ChunkPos`, `LocPos`, `RegionPos` and `FCVectors`,
  with the `MCGameVecAdapter` contract and `getMinecraftAdapter` bridging to the platform types.
  `CuboidSelection` gained a min/max height and a better serialization.

### Removed

- The old `FCPosUtil`, the duplicated position system inside `minecraft.modules.VersionedPlugins`
  (which now compiles against common), the Hibernate factories and database, and the FeatherBoard
  integration.

## [3.0.1-alpha.6] - 2026-04-22

### Added

- `FCommandSender.asPlayer()`, `Argumento.asMinecraftArg()`, `IPlatform.sendActionBarMessage()`, and
  an api-contract for `MinecraftArgumento`.

### Changed

- `getPluginData` is now `getMetaInfo`; providers are reached directly through `getProviders()`;
  nullability annotations are jakarta's.

## [3.0.1-alpha.5] - 2026-04-07

### Changed

- **NMSUtils left the project** for `br.com.finalcraft:ECNmsUtils`.
- Enchantments are serialized in `ItemDataPart` on Minecraft 1.21.1.

## [3.0.1-alpha.4] - 2026-04-04

### Changed

- **The bulk of the shared code moved into common:** `FCEcoUtil` and the economy manager,
  `VirtualThreadedScheduledExecutor` (no longer tied to log4j), the cache, `FCJavaVersion`, the time
  feature, the reflection helpers, the config layer, cooldowns, `PageViewer` and `FCRegexReplacers`,
  the vectors and `WorldData`, with `FCScheduler` split into its common and platform-specific parts.
- The Hytale module was overhauled in one move rather than split incrementally.

## [3.0.1-alpha.3] - 2026-04-03

The rework proper begins.

### Added

- **`api-contracts`**, the compile-time stub module: common references a class that only a platform
  can implement, and each platform ships the real class under the same fully-qualified name.
- **A platform-independent `FinalCMDManager`** and the contextual-argument concept, with the
  `ArgParsers` and several commands moved to common and Hytale-specific arguments added.
- **A Hytale loader.**

### Changed

- libby became a separate subproject.

## [3.0.1-alpha.2] - 2026-03-22

### Changed

- **`EconomyManager` was removed and the Vault integration re-implemented** on VaultUnlocked
  (Vault v2), with `double` overloads next to the `BigDecimal` ones to avoid pointless wrapping.
- Command unregistration calls `unregister` on modern Minecraft and also removes the extra
  `minecraft:`-prefixed aliases, which is what makes it able to remove Forge and vanilla commands.

## [3.0.1-alpha.1] - 2026-03-14

### Changed

- **The build flow was rebuilt around multiple modules** with the version-compat modules
   moved under `minecraft/`.
- **EverNifeHyCore was imported into this repository**, unifying the two projects.

---

# 2.x - the published line

Everything below was actually released only for Minecraft, at 3.0.x, the project start to aim
to be more platform agnostic and to also support Hytale as a platform.

## [2.0.4.4] - 2026-02-08

- `VirtualThreadedScheduledExecutor` for modern Java, `FCJavaVersion`, and the Java version shown in
  `/svinfo`.
- NMSUtils and NBT-API support up to Minecraft 1.21; `FancyTextManager` fixed on Paper 1.21.1+.
- `FConfig` gained `Map`/`HashMap`/`LinkedHashMap` serializers; `FCTimeFrame` became a loadable
  salvable; PlayerData gained a `firstSeen` tracker.
- EverForgeLib was removed; annotations moved to jakarta; the Vault integration retries and explains
  how to set CMI up as the economy.

## [2.0.4.3] - 2025-07-23

- `FConfig` split into per-field annotations, with `%field_name%` keys, key prefixes, optional
  kebab-case and enum loadables.
- Item, block and ore registry wrappers with a 1.7.10 implementation, an ore-dict `ArgParser`, and
  `/oredictinfo` with its own GUI.
- An `ArgParser` for `FCTimeFrame`; `PAGEVIEWERS_FULL_LOCALIZATION` for full PageViewer
  customization; `ActionBarMessage.setTicks`.
- Fixed `OutOfMemoryError: unable to create new native thread` and moved to a
  `ScheduledThreadPoolExecutor` that supports delayed tasks (community contribution).

## [2.0.4.2] - 2024-11-10

A memory release.

- **Caching one `SimpleYamlImplementation` per config file cut PlayerData memory use by ~98%**,
  together with `SmartCachedYamlFileHolder` and a `daysSinceLastLoginToLoadPlayerDataInMemory`
  setting.
- **`PDSectionConfiguration`**: sections declare how they are stored and cached, and are hot-loaded
  after a reload; PlayerData gained a `lastSaved` timestamp.
- **`FConfig`**, an annotation system for saving POJOs in YAML.
- `CacheableSupplier`, `FCTickUtil`, `FCJsonUtil`, `FCFileUtil`.
- WorldGuard's final flag list is patched through `sun.misc.Unsafe` on 1.7.10; `/entityinfo` added;
  ECForgeListener adopted as a dependency.

## [2.0.4.1] - 2024-03-19

- An `ArgParser` for `NumberWrapper`, triumph-gui relocated, and flags added to the modified
  WorldGuard 6.1 on 1.7.10.

## [2.0.3.4] - 2023-11-18

- `ComparableItem` and `ComparableItemComplex`, item comparators with and without NBT.
- Context-aware `@Arg` syntax (`<(Player)>` required-or-contextual, `[(Player)]`
  optional-or-contextual), `@FinalCMD.Ignore`, previous-argument awareness in tab completion, and an
  `ArgParser` for WorldGuard regions.
- **Jabel**: the code is written in Java 17 and still compiled to Java 8 bytecode.
- NMSUtils for 1.20.1 and 1.20.2, `MCDetailedVersion`, NBT-API updated to match.
- The basics of a Forge event handler reachable through Bukkit.

## [2.0.3.3] - 2023-04-13

- **The protection layer**: `ProtectionAll` reintroduced over WorldGuard, GriefDefender and
  GriefPreventionPlus handlers, with `/protectiontest` to see what EverNifeCore can actually listen
  to. `CuboidSelection` arrived with it.
- **The UUID system was reworked** so a server switching `online-mode` no longer corrupts its
  database.
- `@FCLocale.Child` for nested locale messages, localizable `@Arg`s, and multiple
  `CMDAccessValidation`s per command; `@Arg` was separated from `@FlagArg` and given an `ArgContext`.
- ItemStacks can be hover texts on FancyText; `FCPlayerInventory` and the `InvItem` system were
  refactored.
- Fluency was removed from the FinalCMD getters and setters.

## [2.0.3.2] - 2023-02-11

- `lastSeen` marks the PlayerData as changed; `MCVersion` compares the minor version.

## [2.0.3.1] - 2023-02-05

The largest 2.x release.

- **The Gradle build gained submodules** - `VersionedPlugins`, `v1_7_10`, `v1_12_2`, `v1_16_5` - so
  version-specific plugin dependencies (WorldGuard 6.1 and 7) are compiled against rather than
  reflected at.
- **A single WorldEdit adaptation for schematic copy and paste from 1.7.10 to 1.16.5.**
- `CMDAccessValidation` for the pre-command process, tab completion and help context, plus a context
  string on `@FinalCMD`.
- `TitleAPI`, the `SVDataManager` rework of server data, `ECLogger` and a modular debug system.
- The ItemStack save format moved onto `ItemDataPart`; the GUI layout icons and `PageViewer`
  step-builder arrived.
- **PlayerData saves asynchronously** - on 21k unique players, load time halved.
- Five events covering player-and-pet damage combinations; `FCMaterialUtil`; `MinMax`; `TriState`;
  `FCReflectionUtil` renamed; Java 12+ compatibility.

## [2.0.3.0] - 2022-11-05

- The placeholder system was completely reworked, the deprecated `FCPlaceholders` and
  `PlaceHolderIntegration` removed, and a console filter added so `/ecdcmd` stops flooding the log.

## [2.0.2.2] - 2022-09-14

- **The GUI layout system**: `LayoutIcon`, `LayoutBase`, `LayoutIconBuilder`, `@ConfigSetting`, a
  paginated builder and background icons.
- **NBT reading moved from NMSUtils to Item-NBT-API**, with NMSUtils implemented for 1.16.5.
- Config comments as a first-class API, `CompoundReplacer`, and indexed loadable lists.
- Spigot 1.18 with `api-version: 1.13`; PlaceholderAPI 2.11.2 compatibility, legacy support kept.

## [2.0.2.1] - 2022-05-07

- NBT-API embedded; the deprecated `Config.Loadable`/`Config.Salvable` annotations replaced by the
  standalone ones; javadoc and sources artifacts published.

## [2.0.1.9] - 2022-05-07

- **The config engine moved to Simple-YAML**, shadowed and relocated, with dependencies injected on
  first class load.
- A `DataHolder` system modelled on Minecraft's own (`MCServerData` -> `MCWorldData` ->
  `MCChunkData` -> block data).
- **The `DynamicCommand` system**: commands scheduled now and run when the player clicks a message.
- The `ECPluginManager` reload pattern, `/ecore info` showing every installed ECPlugin and its
  available updates, and an entire rework of how the locale system is stored and written.
- `FCItemStack` was removed in favour of the plain Bukkit `ItemStack`.

## [2.0.1.8] - 2022-03-23

- **[Glory to Mankind] the full FinalCMD rework**: the old `CMDBuilder` is gone, and tab completion,
  localization and `@Arg` argument parsing are all first-class.
- `FCItemBuilder` and `FCItemFactory`; `ECPluginData` to hold per-plugin localizations and tab
  completion; `ArgParser`s for boolean and UUID; `/eclocale` (alias `/fclocale`); `FCTimeUtil`;
  lombok adopted.

## [2.0.1.7] - 2022-02-12

- PageViewer line bounds fixed, ChatMenuAPI updated against ProtocolLib, and `ECListener`
  registration made failure-tolerant.

## [2.0.1.6] - 2022-02-07

- Player cooldowns are saved and loaded by the cooldown class itself instead of through
  `savePlayerData()`; the update-check message moved after the MOTD; `PageViewer` accepts `-1` as
  the last page.

## [2.0.1.5] - 2022-01-03

The first documented stretch after the initial public state.

- FancyText broadcasts, the `ActionBarAPI` with message priorities, the placeholder system, the
  `PageViewer`, and the locale system's growth into what the later versions build on.
- Libby as a runtime dependency loader, with Hibernate and SQLite support behind it.
- triumph-gui and the beginnings of the complex GUI features; `ItemDataPart` for item description.
- PlayerData events (`ECFullyLoggedInEvent`, `ECCraftItemEvent`, `ECPlayerChangeChunkEvent`), the
  LuckPerms and BossShopPro integrations, `EconomyManager`/`FCEcoUtil`, bStats metrics and the
  Spigot update checker.

## [2.0.1] - 2021-10-14

The repository's initial state, with the commands that had lived in FinalCraftCore moved in. There
is no history before this point.

[2.0.4.4]: https://github.com/evernife/EverNifeCore/compare/v2.0.4.3...v2.0.4.4
[2.0.4.3]: https://github.com/evernife/EverNifeCore/compare/v2.0.4.2...v2.0.4.3
[2.0.4.2]: https://github.com/evernife/EverNifeCore/compare/v2.0.4.1...v2.0.4.2
[2.0.4.1]: https://github.com/evernife/EverNifeCore/compare/v2.0.3.4...v2.0.4.1
[2.0.3.4]: https://github.com/evernife/EverNifeCore/compare/v2.0.3.3...v2.0.3.4
[2.0.3.3]: https://github.com/evernife/EverNifeCore/compare/v2.0.3.2...v2.0.3.3
[2.0.3.2]: https://github.com/evernife/EverNifeCore/compare/v2.0.3.1...v2.0.3.2
[2.0.3.1]: https://github.com/evernife/EverNifeCore/compare/v2.0.2.2...v2.0.3.1
[2.0.2.2]: https://github.com/evernife/EverNifeCore/compare/v2.0.2.1...v2.0.2.2
[2.0.2.1]: https://github.com/evernife/EverNifeCore/compare/v2.0.1.7...v2.0.2.1
[2.0.1.7]: https://github.com/evernife/EverNifeCore/compare/v2.0.1.6...v2.0.1.7
[2.0.1.6]: https://github.com/evernife/EverNifeCore/compare/v2.0.1.5...v2.0.1.6
[2.0.1.5]: https://github.com/evernife/EverNifeCore/compare/v2.0.1.4...v2.0.1.5
[2.0.1]: https://github.com/evernife/EverNifeCore/releases/tag/v2.0.1
