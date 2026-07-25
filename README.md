# Inventory Management (Android)

An encrypted, offline-first inventory tracker for Android built with an MVVM architecture, a Room database layered over SQLCipher, and a custom Trie for O(k) prefix search. Built as a hands-on exercise in mobile architecture, applied data structures, and secure local storage.

![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/language-Kotlin%20%7C%20Java-7F52FF?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-24-blue)
![Database](https://img.shields.io/badge/database-Room%20%2B%20SQLCipher-informational)
![License](https://img.shields.io/badge/license-MIT-green)

## Overview

The app lets a user register/log in, then manage an inventory of items (name, SKU, quantity, category, description, minimum stock threshold) from a searchable grid. It's designed around three things worth showing in a portfolio:

- **Security** — the database is encrypted at rest with SQLCipher, wired in underneath Room.
- **Applied algorithms** — a hand-rolled Trie drives prefix search in `O(k)` instead of a linear scan, and a custom MergeSort keeps result ordering stable in `O(n log n)`.
- **Clean architecture** — UI (Activities) → ViewModel → Repository → DAO, with background work moved off the main thread via an `ExecutorService` and results surfaced through `LiveData`.

## Features

- **Authentication** — register/login with input validation, backed by a Room `UserDao`.
- **Inventory CRUD** — add, update quantity, and delete items from a `RecyclerView` grid with an empty-state view.
- **Prefix search** — `PrefixTrie` indexes item names for fast, incremental search-as-you-type.
- **Low-stock SMS alerts** — opt-in notification, gated on both a settings toggle and the runtime `SEND_SMS` permission, fires when an item's quantity hits zero.
- **Dark mode** — theme toggle persisted via `SharedPreferences`.
- **Encrypted persistence** — `AppDatabase` opens through a SQLCipher `SupportFactory` so the on-disk `.db` file is encrypted.

## Architecture

```mermaid
graph TD
    subgraph UI["UI Layer — Activities"]
        Login["MainActivity / LoginActivity<br/>(auth)"]
        Grid["InventoryGridActivity<br/>(list, search, CRUD)"]
        Add["AddItemActivity<br/>(create item)"]
        Settings["SettingsActivity<br/>(theme, SMS opt-in)"]
    end

    subgraph VM["ViewModel Layer"]
        UserVM["UserViewModel"]
        InvVM["InventoryViewModel"]
    end

    subgraph Repo["Repository Layer"]
        Repository["InventoryRepository<br/>(ExecutorService-backed)"]
    end

    subgraph Data["Data Layer"]
        Room[("Room — AppDatabase")]
        Cipher["SQLCipher SupportFactory<br/>(encryption at rest)"]
        Trie["PrefixTrie — O(k) search"]
        Sort["InventorySort — MergeSort O(n log n)"]
    end

    Notif["NotificationHelper<br/>(low-stock SMS)"]

    Login --> UserVM
    Grid --> InvVM
    Add --> Repository
    Settings --> Repository

    UserVM --> Repository
    InvVM --> Repository
    Grid -.-> Trie
    Grid -.-> Sort
    Grid --> Notif

    Repository --> Room
    Room --> Cipher
```

## Data Model

```mermaid
erDiagram
    USERS {
        int id PK
        string username UK
        string password
    }
    INVENTORY {
        int id PK
        string item_name
        int quantity
        string sku
        string description
        string category
        int min_stock
        string image_path
    }
```

`USERS` and `INVENTORY` are independent tables today — accounts aren't yet scoped to their own inventories (see [Roadmap](#roadmap)).

## Core Flows

**Login**

```mermaid
sequenceDiagram
    actor User
    participant UI as MainActivity
    participant VM as UserViewModel
    participant Repo as InventoryRepository
    participant DB as Room (SQLCipher)

    User->>UI: Enter username & password
    UI->>VM: login(username, password)
    VM->>Repo: login(username, password, callback)
    Repo->>DB: userDao.login(username, password)
    DB-->>Repo: User or null
    Repo-->>VM: callback.onComplete(user)
    VM-->>UI: loginResult (LiveData)
    alt credentials valid
        UI->>User: navigate to Inventory Grid
    else invalid
        UI->>User: show inline error
    end
```

**Low-stock SMS alert**

```mermaid
sequenceDiagram
    actor User
    participant Grid as InventoryGridActivity
    participant DB as Inventory DB
    participant Notif as NotificationHelper
    participant SMS as Android SmsManager

    User->>Grid: update item quantity to 0
    Grid->>DB: updateItemQuantity(id, 0)
    DB-->>Grid: rows updated
    Grid->>Notif: sendLowStockSms(context, itemName)
    Notif->>Notif: check opt-in preference + SEND_SMS permission
    alt enabled and granted
        Notif->>SMS: sendTextMessage(...)
        SMS-->>User: low-stock alert delivered
    else disabled or not granted
        Notif--xSMS: no-op
    end
```

## Algorithms & Data Structures

Search is the part of this project most worth reading the code for: `PrefixTrie` inserts every item name into a trie keyed by character, so a prefix lookup only walks `k` nodes (the length of the query) instead of scanning every item. Results are then run through a hand-written stable `MergeSort` so ties resolve alphabetically. `AlgorithmDemoTest` exercises both directly.

```mermaid
graph LR
    root(("•")) --> B("B")
    B --> Bo("o")
    Bo --> Bol("l")
    Bol --> Bolt(("t")):::leaf
    B --> Br("r")
    Br --> Bra("a")
    Bra --> Brac("c")
    Brac --> Brack("k")
    Brack --> Bracke("e")
    Bracke --> Bracket(("t")):::leaf
    B --> Ba("a")
    Ba --> Bat("t")
    Bat --> Batt("t")
    Batt --> Batte("e")
    Batte --> Batter("r")
    Batter --> Battery(("y")):::leaf

    classDef leaf fill:#3DDC84,stroke:#1b5e20,color:#000;
```
*Trie built from "Bolt", "Bracket", and "Battery" — searching prefix `"B"` walks one node and then collects every leaf beneath it.*

| Approach | Lookup by prefix | Notes |
|---|---|---|
| Linear scan | `O(n)` | Checks every item's name against the prefix |
| Trie (`PrefixTrie`) | `O(k)` + `O(m)` to collect | `k` = prefix length, `m` = matches returned |
| Result ordering | `O(n log n)` | Custom stable `MergeSort` in `InventorySort` |

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin, Java |
| UI | Android Views (ViewBinding) + Jetpack Compose (Material 3) |
| Architecture | MVVM — ViewModel + Repository pattern |
| Persistence | Room ORM over SQLCipher-encrypted SQLite |
| Concurrency | `ExecutorService` for repository work, `LiveData` for UI state |
| Build | Gradle Kotlin DSL, Android Gradle Plugin, KSP |
| Testing | JUnit4 (unit), AndroidX Test + Espresso (instrumented) |
| Min / Target SDK | 24 / 36 |

## Project Structure

```
app/src/main/java/com/example/cs_360assignmen_inv/
├── MainActivity.kt              # Login / registration entry point
├── LoginActivity.java           # Legacy auth screen (SQLiteOpenHelper-backed)
├── InventoryGridActivity.java   # Item list, search, quantity/delete actions
├── AddItemActivity.java         # New item form
├── SettingsActivity.{java,kt}   # Theme + SMS opt-in
├── NotificationHelper.java      # Low-stock SMS trigger logic
├── DatabaseHelper.java          # Legacy SQLiteOpenHelper (pre-Room)
├── data/
│   ├── AppDatabase.java         # Room database, opened via SQLCipher
│   ├── InventoryDao.java / UserDao.java
│   ├── InventoryItem.java / User.java
│   ├── InventoryRepository.java # Executor-backed repository
│   ├── PrefixTrie.java          # O(k) prefix search
│   └── InventorySort.java       # Stable O(n log n) MergeSort
└── viewmodel/
    ├── InventoryViewModel.java
    └── ViewModelFactory.java
```

## Getting Started

1. Clone the repo and open it in Android Studio (Koala or newer).
2. Let Gradle sync — dependencies are managed through the version catalog in `gradle/libs.versions.toml`.
3. Run on an emulator or device with API 24+.
4. To see the low-stock SMS flow, enable the toggle in Settings and grant the `SEND_SMS` runtime permission when prompted.

```bash
./gradlew assembleDebug
```

## Testing

```bash
./gradlew test                # Unit tests — trie search + merge sort (AlgorithmDemoTest)
./gradlew connectedAndroidTest # Instrumented tests — encrypted Room CRUD (InventoryDaoTest)
```

## Roadmap

- Hash credentials (e.g. BCrypt) instead of comparing plaintext passwords in the legacy auth path.
- Scope inventory rows to the logged-in user (FK from `INVENTORY` to `USERS`).
- Wire up the CSV export and barcode scanner actions, currently stubbed in the UI.
- Finish migrating `DatabaseHelper`/`LoginActivity` off raw `SQLiteOpenHelper` onto the Room + Repository + ViewModel stack used elsewhere.
- Consolidate the duplicate `SettingsActivity` (Java/Kotlin) into a single implementation.

## License

MIT — see [LICENSE](LICENSE).
