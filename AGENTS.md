# AGENTS.md — Void Bank Mod (NeoForge 1.21.1)

## Build & Run

```bash
./gradlew build              # → build/libs/void_bank-{version}.jar
./gradlew runClient          # launch Minecraft client with the mod
./gradlew runServer          # launch dedicated server
```

Requires **JDK 21**.

## NeoForge Gotchas

- **`@EventBusSubscriber` must have `@SubscribeEvent` methods** — an empty annotated class crashes mod loading with `IllegalArgumentException`.
- **`Item.use()` returns `InteractionResultHolder<ItemStack>`**, not `InteractionResult`. Getting this wrong is a compile error.
- **DeferredRegister** usage:
  - Items: `DeferredRegister.Items` → `register("name", () -> new Item(...))` returns `DeferredItem<T>`.
  - Attachments: `DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, modid)`.
- **Client-only code** (screen opening, keybindings, rendering) goes in `client/` package. Guard screen opening with `level.isClientSide()`.
- **Custom items** need a recipe JSON, item model JSON, texture PNG, and lang entries. Model parent is `minecraft:item/generated`. Texture path: `assets/{modid}/textures/item/{name}.png`.

## Lang Files — No Unicode Glyphs

Minecraft's bitmap font does NOT render `✦ ✕ ✓ ✗ ⚠ × · — ▸`. Use ASCII replacements (`*`, `X`, `>`, `!`, `x`, `|`, `--`, `>`).

## Registration

All registries are wired in `VoidBank.java` constructor via `modEventBus`:
```java
ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
ModItems.ITEMS.register(modEventBus);
```

## Screen Opening

As of 1.9.0, the bank UI opens via **right-clicking the Void Bank Ledger item** (no B-key). The item class calls `mc.setScreen(new VoidBankScreen())` inside `level.isClientSide()`.

## Debug Logging

`build.gradle` already has `logLevel = org.slf4j.event.Level.DEBUG` for dev runs. Log prefix table:

| Prefix    | Source            | Content                            |
|-----------|-------------------|------------------------------------|
| `[GUI]`   | VoidBankScreen    | search results, item clicks, borrow |
| `[DS]`    | DifficultyScorer  | cache hits, recipe lookup, cycles   |
| `[repay]` | LoanManager       | repay attempts, item count match    |
| `[extend]`| LoanManager       | extension XP requirement match     |

## Economy Model

- Stackable loans use linear cost: `ceil(count * (1 + min(serviceFee + dailyRate * elapsedDays, tierCostCap)))`.
- Daily rate includes a mild duration multiplier: `baseRate * (1 + rateDurationSlope * (days-1)/(maxDays-1))`, default slope 0.5.
- Default Tier 1 benchmark: borrowing 64 stone for 7 days repays 70 stone.
- Damageable loans repay the original qualified item count; service fee, time cost, and durability depreciation are charged as XP.
- Damageable returns must meet `durabilityReturnThreshold` (default 90% of borrowed remaining durability).
- Extension multipliers are intentionally mild (`1.10`, `1.20`, `1.35`) to avoid recreating runaway interest.

## Data Flow (C→S→C)

```
Client                          Server
VoidBankScreen ──Borrow──→   BorrowItemPacket
                              → LoanManager.createLoan()
                              → SyncPlayerDebtPacket.syncToPlayer()
                              → give items to player

VoidBankScreen ──Repay───→   RepayLoanPacket
                              → LoanManager.repayLoan()
                              → SyncPlayerDebtPacket

VoidBankScreen ──Extend──→   ExtendLoanPacket
                              → LoanManager.extendLoan()
                              → SyncPlayerDebtPacket
```

## Directory Map

```
void_bank/
├── VoidBank.java              @Mod entry, server tick (penalty application)
├── item/
│   ├── ModItems.java          DeferredRegister.Items
│   └── VoidBankLedgerItem.java  right-click → open bank screen
├── attachment/
│   └── ModAttachments.java    AttachmentType registry (PlayerDebtData)
├── bank/
│   ├── DifficultyScorer.java   item DS scoring (graph traversal + tricolor anti-cycle)
│   ├── InterestCalculator.java rate / fee / cap / XP conversion formula
│   ├── LoanManager.java        borrow / repay / extend (server-side)
│   ├── PenaltyManager.java     light/medium/heavy penalties
│   └── SurvivalDetector.java   survival obtainability check (recipes + known list)
├── client/
│   ├── ClientEventHandler.java  stub (was B-key; removed in 1.9.0)
│   ├── screen/
│   │   └── VoidBankScreen.java  main GUI (Create-style, 4 tabs, 2 sliders)
│   ├── theme/
│   │   ├── CreateColors.java    brass/copper/andesite palette
│   │   └── CreateWidgets.java   button/panel/slider/item-slot render helpers
│   ├── util/
│   │   └── SmoothScroller.java  lerp-based smooth scroll
│   └── widget/
│       └── OverlayWidget.java   Z-offset container (like Create ScreenOverlay)
├── data/
│   ├── DenylistConfig.java      item tags (denylisted / allowlisted)
│   ├── LoanRecord.java          single loan record (NBT serialized)
│   └── PlayerDebtData.java      player debt attachment (NBT + borrow history)
└── network/
    └── ...                      C↔S packets (see data flow above)
```

## GUI Tabs

| Tab          | Function |
|--------------|----------|
| My Debts     | active loans with item icon, rate, days, owe amount, Repay/Extend buttons |
| Borrow       | item search (name + registry), DS analysis, quantity + duration sliders, Borrow button |
| History      | transaction log (borrow / repay / extend events) |
| Debug        | all online players' debt summaries (OP-only, dual permission check) |

## Version & Changelog

- Version in `gradle.properties` → `mod_version`
- Patch bump for fixes (`1.8.4` → `1.8.5`), minor bump for features (`1.8.5` → `1.9.0`)
- Log every change in `CHANGELOG.md`, ordered most-recent-first
- Resources live in `src/main/resources/assets/void_bank/` (lang, models, textures) and `src/main/resources/data/void_bank/` (recipes, tags)
