<h1 align="center">
  <img src="https://img.shields.io/badge/wCrates-Minecraft%20Plugin-orange?style=for-the-badge" alt="wCrates" />
</h1>

<p align="center">
  <b>Crate rewards system for Paper servers with animated GUI, MySQL storage and multi-version NMS support.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.0+-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Paper-1.21.1--1.21.11-44cc11?style=flat-square" alt="Paper" />
  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/MySQL-HikariCP-4479A1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="License" />
</p>

---

## Features

- **Crate system** — fully configurable crates with weighted rewards (items, commands)
- **Animated GUI** — spinning roulette animation when opening crates
- **Quick open** — instant open option without animation
- **Preview GUI** — click any crate block to see all possible rewards with drop chances
- **MySQL storage** — async player data storage with HikariCP connection pool
- **Multi-version NMS** — supports Paper 1.21.1 through 1.21.11
- **MiniMessage** — full Adventure API support for text formatting (gradients, hex colors)
- **Configurable keys** — custom key items with glow effect using PersistentDataContainer
- **Per-crate config** — each crate is a separate `.yml` file in the `crates/` folder

---

## Commands

| Command | Description | Permission |
|---------|------------|------------|
| `/crate help` | Show help menu | `wcrates.use` |
| `/crate give <player> <crate> <amount>` | Give crate keys to a player | `wcrates.admin` |
| `/crate set <crate>` | Set target block as a crate location | `wcrates.admin` |
| `/crate remove` | Remove crate from target block | `wcrates.admin` |
| `/crate reload` | Reload all configs | `wcrates.admin` |
| `/crate keys` | Check your keys | `wcrates.use` |

---

## How It Works

1. Admin places a crate using `/crate set <name>` while looking at a block
2. Admin gives keys to players with `/crate give <player> <crate> <amount>`
3. Player clicks the crate block (LMB or RMB) to open the **Main GUI**
4. Main GUI shows all possible rewards with their drop chances
5. Player clicks **"Open with Animation"** for a roulette spin or **"Quick Open"** for instant reward

---

## Configuration

### config.yml

```yaml
database:
  host: "localhost"
  port: 3306
  name: "wcrates"
  username: "root"
  password: "password"
  pool-size: 10

messages:
  prefix: "<gradient:#ff6600:#ffcc00><bold>wCrates</bold></gradient> <dark_gray>» <gray>"
  no-keys: "<red>You need a key to open this crate!"
  crate-opened: "<green>You opened <gold>{crate}</gold> and won <gold>{reward}</gold>!"
```

### crates/example.yml

```yaml
display-name: "<gradient:#ff6600:#ffcc00><bold>Legendary Crate</bold></gradient>"
block-type: ENDER_CHEST

key:
  material: TRIPWIRE_HOOK
  name: "<gold><bold>Legendary Key"
  glow: true

rewards:
  diamond_sword:
    weight: 10
    type: ITEM
    material: DIAMOND_SWORD
    enchantments:
      SHARPNESS: 5

  money_1000:
    weight: 30
    type: COMMAND
    command: "eco give {player} 1000"
```

---

## Project Structure

```
src/main/kotlin/dev/wyliczanek/wcrates/
├── WCrates.kt                 — main plugin class
├── command/                   — command handling & tab completion
├── config/                    — config loading & crate config models
├── crate/                     — crate, key & reward data classes
├── database/                  — MySQL connection & player data repository
├── gui/                       — main GUI, animation GUI
├── listener/                  — block interact, GUI clicks, player join
├── nms/                       — NMS adapter interface + 11 version implementations
└── util/                      — color parsing, item builder
```

---

## Building

```bash
./gradlew shadowJar
```

The output JAR will be in `build/libs/`.

---

## Requirements

- **Paper** 1.21.1 — 1.21.11
- **Java** 21+
- **MySQL** database

---

<p align="center">
  Made by <a href="https://github.com/wyliczanek5">wyliczanek5</a>
</p>
