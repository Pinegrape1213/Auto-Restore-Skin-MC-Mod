# Auto Restore Skin

**Auto Restore Skin (ARS)** is a client-side Minecraft Fabric mod that restores missing player skins from alternative launchers and skin services.

The goal is simple:

> **See the skin that the player actually uses — regardless of where that skin comes from.**

![Mod Screenshot](https://cdn.modrinth.com/data/cached_images/c5270d457310422a51bac2dd3c1ff10f6d44bcd5.png)

---

## ✨ Features

### 🌐 Multiple Skin Sources

ARS supports multiple skin providers:

- **Mojang**
- **Ely.by**
- **TLauncher**

When a player joins a world or a multiplayer server, ARS automatically detects the appropriate skin source and restores the correct skin.

This allows players using alternative launchers to appear with their intended skins instead of the default Minecraft skin.

---

### 👤 Player Restoration

ARS supports multiple player profile types, including:

- Standard Minecraft accounts
- Alternative launcher accounts
- Offline-style profiles
- Players whose skins are unavailable through Mojang's services

The mod automatically resolves and restores skins in-game.

---

### 🧑‍🤝‍🧑 NPC & Mannequin Support

Some multiplayer servers use NPCs or mannequins that don't behave like normal Minecraft players.

ARS can also resolve and restore skins for supported NPC and mannequin profiles.

---

### 🌍 World Storage

World Storage keeps track of skins discovered in the current world.

Benefits include:

- Reduced repeated downloads
- Faster skin loading
- World-specific skin history

---

### ⭐ Skin Storage & ❤️ Favorites

Available starting in **version 1.1**, Skin Storage lets you save and organize skins locally across worlds.

Stored information includes:

- Player name
- UUID
- Skin name
- Skin source
- Skin status
- Stored image

You can also mark important skins as **Favorites** for quicker access and organization.

---

### 🗂️ Skin Management

ARS includes an in-game interface for browsing and managing discovered and saved skins.

Available sections:

- **Log**
- **World**
- **Skins**

The interface supports:

- Searching and filtering entries
- Viewing detailed skin information
- Managing and organizing stored skin data

---

### 🔎 Skin Information

![Log Screenshot](https://cdn.modrinth.com/data/cached_images/28f81372065aaa1c9bfd6e4762954da87cd590e3.png)

The information panel displays:

- Player name
- UUID
- Skin source
- Skin name
- Skin status
- Live skin preview

This makes it easier to identify where a skin comes from.

---

### 🗑️ Skin Deletion

![Delete Screenshot](https://cdn.modrinth.com/data/cached_images/29fd2f86ca598770fa90ff3cebc6f00299609604.png)

Users can:

- Delete individual skins
- Remove all skins from a world

This provides direct control over stored skin data.

---

### ⚙️ In-Game Settings & Update Checker

- Configure ARS directly from the in-game Options screen or via **Mod Menu**
- Built-in **Modrinth** update checker to notify you when a new version is available

---

### ⚡ Local Caching

ARS uses local caching to avoid downloading the same skin repeatedly.

This improves loading performance and reduces unnecessary network requests.

---

## 🛠️ Commands

| Command | Description |
| :--- | :--- |
| `/ars open log` | Open the skin log |
| `/ars open world` | Open World Storage |
| `/ars open skins` | Open Skin Storage |
| `/ars refresh_cache` | Refresh the skin cache |

---

## 📦 Compatibility & Requirements

- **Minecraft:** `~26.1.2`
- **Mod Loader:** Fabric (`>=0.19.2`)
- **Dependencies:** Fabric API (Mod Menu optional for config button)
- **Java:** `25+`
- **Environment:** Client-side only

---

## 🔗 Links & License

- **Modrinth:** [modrinth.com/mod/auto-restore-skin](https://modrinth.com/mod/auto-restore-skin)
- **Source Code:** [github.com/Pinegrape1213/Auto-Restore-Skin-MC-Mod](https://github.com/Pinegrape1213/Auto-Restore-Skin-MC-Mod)
- **Issue Tracker:** [github.com/Pinegrape1213/Auto-Restore-Skin-MC-Mod/issues](https://github.com/Pinegrape1213/Auto-Restore-Skin-MC-Mod/issues)
- **License:** All Rights Reserved (`ARR`) — see [`LICENSE`](LICENSE) for details.

---

## ❤️ Why Auto Restore Skin?

Minecraft's default skin system only supports skins provided through Mojang's infrastructure.

Many multiplayer servers include players whose skins come from alternative launchers or third-party skin services.

ARS restores those missing skins and makes them visible again.

**Your skin shouldn't disappear just because your launcher is different.**