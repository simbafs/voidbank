# Changelog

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
