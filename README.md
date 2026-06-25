# Void Bank

A NeoForge 1.21.1 mod that adds an in-game banking system styled after the Create mod. Craft a **Void Bank Ledger**, open the banking interface, and borrow any item — at a price.

## AI declaim

This mod is all built by AI, what I did was complain and ask more features. 

## Features

- **Item-based UI** — right-click the Void Bank Ledger to open the bank screen
- **Borrow any item** — search through every registered item, borrow up to 9 stacks
- **Linear borrowing cost** — DS-based service fee plus daily rent, capped by tier
- **Durable item safeguards** — tools, weapons, and armor must be returned above the durability threshold; fractional costs use XP
- **Extendable loans** — pay XP to extend deadlines at higher interest rates
- **Penalty system** — overdue debts trigger escalating void-themed punishments
- **Create Mod aesthetic** — brass/copper/andesite industrial palette with mechanical widgets

## Installation

1. Install [NeoForge](https://neoforged.net/) for Minecraft 1.21.1
2. Drop `void_bank-{version}.jar` into your `mods/` folder
3. Launch the game

## Usage

### Getting Started

Craft a **Void Bank Ledger** at a crafting table:

```
I I    iron ingot   iron ingot
 B     book
I I    iron ingot   iron ingot
```

Right-click the ledger to open the banking interface.

### Borrowing

1. Switch to the **Borrow** tab
2. Search for an item by name
3. Click the item to analyze its Difficulty Score (DS)
4. Adjust quantity and duration with the sliders
5. Click **Borrow** and confirm

### Repaying

1. Switch to the **My Debts** tab
2. Click **Repay** on the target loan
3. Stackable items are repaid as `ceil(count × (1 + serviceFee + dailyRate × elapsedDays))`
4. Durable items repay the original qualified item count plus XP for fractional fee and durability depreciation
5. If overdue, a penalty cost is added (pay with items or XP)

### Extending

1. Click **Extend** on a loan
2. Choose extension duration (+3, +7, or +14 days)
3. Pay the XP cost to extend at a slightly higher daily rate

## Economy Model

Stackable loans use a linear cost model instead of compound interest:

```
dailyRate = baseRate * (1 + rateDurationSlope * (borrowDays-1) / (maxBorrowDays-1))
extraCostRatio = min(serviceFee + dailyRate * elapsedDays, tierCostCap)
itemsDue = ceil(count * (1 + extraCostRatio))
```

Longer borrow terms have a slightly higher daily rate (default slope 0.5, so at most 1.5× the base rate).
Default Tier 1 values are `6%` service fee and `0.30%/day` base rate, so borrowing 64 stone for 7 days costs `ceil(64 * 1.082) = 70` stone.

Durable loans, such as swords and armor, must be repaid with the same item type above the configured durability threshold. The fee, time cost, and durability depreciation are paid as XP so players cannot borrow high-value gear briefly and return a nearly-broken copy.

## Penalties

Overdue debts trigger escalating void-themed punishments:

| Level  | Threshold | Effects                                                  |
| ------ | --------- | -------------------------------------------------------- |
| Light  | < 500 DS  | Void particles, beneficial effects cleared               |
| Medium | < 2000 DS | Slowness, mining fatigue, random inventory slot deletion |
| Heavy  | ≥ 2000 DS | Weakness, max HP reduced, mass inventory destruction     |

## Configuration

All parameters can be tuned via the in-game Mods menu (server config, per-world). See the [full config reference](https://voidbank.simbafs.cc/config.html) for details.

## License

MIT

## Links

- [Documentation](https://voidbank.simbafs.cc)
- [Downloads](https://github.com/simbafs/voidbank/releases)
- [Source](https://github.com/simbafs/voidbank)
