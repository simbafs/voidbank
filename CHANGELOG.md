# Changelog

## [1.11.2]
### Added
- GitHub Actions release workflow: push a `v*` tag to build and publish the .jar automatically
- Traditional Chinese (`zh-TW`) documentation site under `docs/zh/`

### Changed
- Crafting recipe display in docs: replaced `<pre>` block with 3×3 grid table
- Documentation corrections: penalty trigger description, early repayment formula, cost cap

## [1.11.1]
### Fixed
- Confirmation dialogs now use the item's actual max stack size (via `ItemStack.getMaxStackSize()`) for "stacks + remainder" formatting. Non-stackable items (swords, tools) show only the total count.

## [1.11.0]
### Fixed
- Refactored rate tiering to use explicit DS-based tier index (`getTierIndex`) instead of comparing rate values, ensuring service fee, daily rate, and cost cap all scale correctly with item rarity.
- LoanRecord now stores the tier index to guarantee DS-based cost calculation survives reconnects and restarts.

### Changed
- Reworked loan cost from duration-scaled daily compound interest to linear `serviceFee + dailyRate * elapsedDays` cost with tier caps.
- Restored mild duration-dependent daily rate: `adjustedRate = baseRate * (1 + rateDurationSlope * (days-1)/(maxDays-1))`, default slope 0.5 (up to 1.5× at max days).
- Updated default rates to 0.30%/0.45%/0.70%/1.00% per day and service fees to 6%/8%/10%/15% by DS tier.
- Reduced extension rate multipliers to x1.10, x1.20, and x1.35 so extension pressure comes mostly from XP cost instead of runaway interest.

### Added
- Durable item repayment safeguards: damageable items must be returned above the durability threshold, while fractional fees and durability depreciation are paid with XP.
- New economy config options for service fees, cost caps, durability return threshold, durability depreciation, and fractional debt XP conversion.

## [1.9.0] - 2026-06-25
### Added
- **Void Bank Ledger** item: right-click to open the banking interface
  - Crafted with 4 iron ingots + 1 book in a ledger shape
  - Has enchantment glint (`isFoil()`) for visual distinction
  - Custom 16×16 brass/brown ledger book texture
  - `ModItems.java` with `DeferredRegister.Items`
- `docs/` site for GitHub Pages (voidbank.simbafs.cc): features, config reference, download
- `README.md`, updated `AGENTS.md`

### Removed
- B-key binding to open Void Bank UI (replaced by item right-click)
- `ClientEventHandler` key-mapping and client-tick logic

## [1.8.5] - 2026-06-25
### Changed
- **Full UI restyle** to authentic Create Mod industrial aesthetic (brass/copper/andesite palette)
  - Background: dark warm charcoal with raised outer border (replaces blue-purple gradient)
  - Title bar: brass-colored text with brass accent underline
  - Tabs: mechanical raised panels for active tab, flat tabs for inactive
  - Search box area: inset panel (groove) styling
  - Item list: inventory-slot borders around each result icon
  - Debt rows: mechanical ledger rows with raised panel per entry and item-slot icons
  - Extension overlay: raised dialog with brass header bar
  - Confirm dialog: semi-transparent backdrop with raised panel and brass header
  - Status bar: groove divider above messages
- `CreateColors.java`: palette fully replaced — warm charcoal → brass, copper, andesite tones
- `CreateWidgets.java`: added `drawInsetPanel`, `drawItemSlot`, `drawHeaderBar`, `drawGrooveDivider`
- `en_us.json` & `zh_tw.json`: removed non-Minecraft glyphs (✦ ✕ ✓ ✗ ⚠ → ASCII)

## [1.6.0] - 2026-06-24
### Added
- Early repayment penalty system
  - Penalty formula: `ceil(count × baseRate × remainingDays / totalDays)`, 0 if ≤3 days left
  - Can pay penalty with items OR experience (XP = `ceil(DS × penalty × 0.5)`)
  - Borrow confirm shows max possible penalty up front
  - Debt rows show current penalty cost in items and XP
  - Repay confirm dialog: triple-button layout [Pay items] [Pay + XP] [Cancel]

### Changed
- `LoanRecord`: added `penaltyBase` field (locked at borrow time), `getPenaltyItems()`
- `RepayLoanPacket`: added `boolean payPenaltyWithXP`
- `LoanManager.repayLoan()`: handles XP-based penalty payment
- `DebtSnapshot`: added `penaltyBase` for sync

## [1.5.0] - 2026-06-24
### Added
- Second slider for borrow duration (1-99 days)
- Dynamic interest rate: `baseRate × (0.3 + 2.2 × (days-1)/98)`, clamped to [0.5%, 50%]
- Single Borrow button replacing three plan buttons

### Removed
- `LoanPlan` enum — replaced by `int borrowDays` throughout the codebase
- Three fixed loan plans (Short/Medium/Long)

### Changed
- Interest rate now: longer terms = higher rates (inverted from previous)
- `BorrowItemPacket`: `String loanPlan` → `int days`
- `LoanManager.createLoan()`: takes `int days` instead of `LoanPlan`

## [1.4.2] - 2026-06-24

## [1.2.0] - 2026-06-24
### Added
- Complete Create-mod-inspired visual theme via `CreateColors` palette and `CreateWidgets` helpers
- Draggable slider for quantity selection with hover state and click-to-jump
- Shift+scroll on slider area for quick quantity adjustment (Create ScrollInput pattern)
- Card-style alternating row backgrounds for debt entries
- Gradient scroll fade indicators at top/bottom of scrollable regions
- Themed status bar with ✓/✗ icons for success/error messages
- Title bar with Create-blue accent and diamond icon

### Changed
- **Full visual overhaul** to match Create mod aesthetic:
  - Window background: layered blue-dark gradient fills (0xFF1A1D2E / 0xFF252840)
  - Active tab: blue accent underline highlight
  - Search box: bordered with themed dark panel background
  - Item list: selected/hovered states use Create widget color couples (BTN_ACTIVE / BTN_HOVER)
  - Debt rows: card-style with COLOR_CARD/COLOR_CARD_ALT alternating backgrounds
  - Extension overlay: CreateWidgets.drawPanel() with themed header
  - Plan buttons: standard buttons with themed colors
  - All text: Create blue-grey palette (TEXT_PRIMARY 0x575F7A, TEXT_ACCENT 0x5391E1, etc.)
- Slider replaces [-]/[+] buttons for quantity selection
  - Click anywhere on track to jump to position
  - Drag knob to adjust
  - Shift+scroll for ±10 steps
  - Visual fill bar with knob indicator

## [1.1.0] - 2026-06-24
### Added
- `SmoothScroller` utility class for animated scroll transitions (inspired by Create's LerpedFloat/Chaser)
- `OverlayWidget` container with Z-offset rendering (inspired by Create's ScreenOverlay)
- Scissor clipping (`enableScissor`) for scrollable content areas
- Gradient fade indicators at top/bottom of scroll regions showing more content exists
- Enter key on search box selects first result

### Changed
- **Complete GUI rewrite** following Create mod patterns:
  - Smooth animated scrolling via `SmoothScroller` + partial-tick interpolation
  - Extension overlay uses `OverlayWidget` at Z=200 (guaranteed on top of all widgets)
  - `render()` flow: `super.render()` → background → content(scissor+scroll) → status bar
  - `keyPressed()` always forwards to focused EditBox (Create pattern), Enter selects first result
  - `mouseClicked()` auto-defocuses EditBox on click-away (Create pattern)
  - EditBox: bordered=false, white text color, clean inline style

### Fixed
- Extension overlay no longer hidden behind widgets (Z-offset rendering)
- Borrow tab scrolling now smoothly animated instead of instant jumps
- Debt tab scrolling now smoothly animated
- Search box focus preserved correctly after rebuilds

## [1.0.15] - 2026-06-24
### Fixed
- Extension overlay now fully opaque with backdrop covering entire content area
- Panel moved down 12px, buttons aligned with panel position

## [1.0.14] - 2026-06-24
### Fixed
- Search box now auto-focuses when switching to Borrow tab so you can type immediately

## [1.0.13] - 2026-06-24
### Fixed
- Extension days now persist correctly across game restarts
- DebtSnapshot.fromLoan no longer double-subtracts extraDays from deadlineDays

## [1.0.12] - 2026-06-24
### Fixed
- After extension, My Debts tab now shows updated days and rate immediately
- SyncPlayerDebtPacket now triggers screen refresh on client receive

## [1.0.11] - 2026-06-24
### Fixed
- Extension dialog panel no longer shows through to content behind it

## [1.0.10] - 2026-06-24
### Added
- Extension dialog with 3 options when pressing Extend:
  - +3 days (rate ×1.5, 5 XP base)
  - +7 days (rate ×2.0, 12 XP base)
  - +14 days (rate ×2.5, 25 XP base)
- Each option shows: extra days, new interest rate, XP cost
- ExtendResultPacket for success/failure feedback

### Changed
- LoanRecord: dailyRate made mutable, extraDays field added for accurate deadline tracking
- ExtendLoanPacket now includes optionIndex

## [1.0.9] - 2026-06-24
### Changed
- Default borrow quantity changed from half-of-max to 16
- Search results now ranked by relevance (exact match > prefix > contains)

## [1.0.8] - 2026-06-24
### Changed
- Max borrow amount decoupled from DS score, now always 9 stacks (576 for stackable items)
- DS score now only affects interest rate, not borrow quantity
- Simplified plan buttons to show only rate and deadline

## [1.0.7] - 2026-06-24
### Added
- Debts now load automatically when opening the screen (RequestPlayerDebtSyncPacket)
- Mouse wheel scrolling in Borrow item list and My Debts list

## [1.0.6] - 2026-06-24
### Changed
- Shortened repay failure message format

## [1.0.5] - 2026-06-24
### Added
- RepayResultPacket: server tells client whether repayment succeeded or failed with detailed message
  - Shows how many items needed vs. available, and the interest calculation

## [1.0.4] - 2026-06-24
### Fixed
- Repay now works: changed `Math.ceil` to `Math.round` in getTotalDue to prevent 1-tick interest making repayment impossible
- Added debug logging to LoanManager.repayLoan

## [1.0.3] - 2026-06-24
### Added
- SyncPlayerDebtPacket: server sends full debt list to client after borrow/repay/extend
  - Fixes My Debts tab showing empty after borrowing

### Changed
- Quantity UI: `Qty` → `Quantity`, button layout fixed to prevent overlap
- `-`/`+` buttons enlarged to 18×18

## [1.0.2] - 2026-06-24
### Added
- Loading animation (`| / - \`) while analyzing item difficulty
- Debug logging (`[DS]`, `[GUI]`) throughout DifficultyScorer and VoidBankScreen

### Changed
- DS computation deferred to `tick()` after clicking item, instead of during render
- Item list no longer computes DS lazily (removed `computeIfAbsent` in render loop)

## [1.0.1] - 2026-06-24
### Added
- Tabbed GUI (My Debts / Borrow / Debug) at 310×244
- Debug tab showing all online players' debts (OP only, dual client+server permission check)
- Quantity selector (`[-][+]`) for borrow amount
- LoanRecord.deadlineDays field (SHORT=3, MEDIUM=7, LONG=14)

### Changed
- Screen defaults to My Debts tab on open
- Search matches both registry name AND display name, limit increased to 100
- BorrowItemPacket now includes `int count`
- AllDebtsDataPacket with S→C sync for debug tab data

## [1.0.0] - 2026-06-24
### Added
- Initial NeoForge 1.21.1 mod
- B key to open Void Bank GUI
- Survival obtainability detection (recipe check + known item list)
- Difficulty Score (DS) calculation with graph traversal and cycle detection
- Three loan plans (Short/Medium/Long) with compound interest per game day
- Debt repayment, loan extension, and penalty system (Light/Medium/Heavy)
- Denylist/allowlist via item tags
- Data persistence via NeoForge Attachment API
