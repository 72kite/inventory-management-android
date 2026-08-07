# Inventory Management (Android)

An offline inventory tracker for Android built with an MVVM architecture, a SQLCipher-encrypted Room database, and a hand-rolled Trie for `O(k)` prefix search. Originally built for CS 360 (Mobile Architecture and Programming); enhanced for the CS 499 Capstone with the Trie + MergeSort search feature and the encrypted, user-scoped persistence layer below.

![Android CI](https://github.com/72kite/CS_360_assignmen_inv/actions/workflows/android-ci.yml/badge.svg)
![Platform](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/language-Kotlin%20%7C%20Java-7F52FF?logo=kotlin&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-24-blue)
![Database](https://img.shields.io/badge/database-Room-informational)
![License](https://img.shields.io/badge/license-MIT-green)

## Overview

The app lets a user register/log in, then manage an inventory of items (name, SKU, quantity, category, description, minimum stock threshold) from a searchable list. It's designed around two things worth showing in a portfolio:

- **Applied algorithms** — a hand-rolled Trie drives prefix search in `O(k)` instead of a linear scan, and a custom MergeSort keeps result ordering stable in `O(n log n)`.
- **Clean architecture** — UI (Activities) → ViewModel → Repository → DAO, with database work moved off the main thread via Kotlin coroutines and results surfaced through `LiveData`/`Flow`.

## Features

- **Authentication** — register/login with input validation, backed by a Room `UserDao`. Passwords are never stored in plaintext: each account gets a random salt, hashed with PBKDF2WithHmacSHA256 (120,000 iterations).
- **Inventory CRUD** — add, update, and delete items from a `RecyclerView` list with an empty-state view. Every row carries an `ownerId` foreign key to the logged-in user, so one account can never read or modify another account's inventory.
- **Encrypted at rest** — the Room database is opened through SQLCipher. The passphrase is generated once per device with `SecureRandom` and stored in `EncryptedSharedPreferences`, itself protected by an Android Keystore master key — it is never a literal value in source.
- **Prefix search** — `PrefixTrie` indexes item names for fast, incremental search-as-you-type; results are stably sorted with a custom `MergeSort`.
- **Low-stock SMS alerts** — gated on the runtime `SEND_SMS` permission, triggers when an item's quantity drops to or below its minimum stock level.
- **Dark mode** — theme toggle backed by `AppCompatDelegate` night mode (screen currently exists but isn't yet linked into navigation — see [Roadmap](#roadmap)).
- **Sign-In with Google** — an optional SSO button on the login screen, wired through Credential Manager. Inert until a developer supplies a Google OAuth web client id in the gitignored `local.properties` (see [Getting Started](#getting-started)); with none configured it explains itself instead of failing silently.
- **Self-hosted server URL (optional)** — a collapsible field on the login screen persists a self-hosted backend address in `EncryptedSharedPreferences`, for a future sync client to build on. Nothing calls it yet — the app stays fully local-first either way.

## Architecture

```mermaid
graph TD
    subgraph UI["UI Layer — Activities"]
        Login["MainActivity<br/>(login / register)"]
        Grid["InventoryGridActivity<br/>(list, search, CRUD)"]
        Add["AddItemActivity<br/>(create / edit item)"]
    end

    subgraph VM["ViewModel Layer"]
        UserVM["UserViewModel"]
        InvVM["InventoryViewModel"]
    end

    subgraph Repo["Repository Layer"]
        UserRepo["UserRepository"]
        InvRepo["InventoryRepository"]
    end

    subgraph Data["Data Layer"]
        Room[("Room — InventoryDatabase")]
        Trie["PrefixTrie — O(k) search"]
        Sort["InventorySort — MergeSort O(n log n)"]
    end

    Login --> UserVM --> UserRepo --> Room
    Grid --> InvVM
    Add --> InvVM
    InvVM --> InvRepo --> Room
    InvRepo -.keeps in sync.-> Trie
    InvVM -.search query.-> Trie
    Trie --> Sort
```

## Data Model

```mermaid
erDiagram
    USERS ||--o{ INVENTORY_ITEMS : owns
    USERS {
        int id PK
        string username UK
        string password "PBKDF2WithHmacSHA256 hash"
        string passwordSalt
        string authProvider "local | google"
        string ssoSubject UK "nullable; Google sub claim"
        string email "nullable"
    }
    INVENTORY_ITEMS {
        int id PK
        int ownerId FK
        string name
        string sku
        int quantity
        string description
        string category
        int minStockLevel
        boolean smsNotificationsEnabled
    }
```

`INVENTORY_ITEMS.ownerId` is a foreign key into `USERS.id` (`ON DELETE CASCADE`), so every item row is scoped to the account that created it. `InventoryDao` filters every query by the caller's `ownerId` ([InventoryDao.kt](app/src/main/java/com/example/cs_360assignmen_inv/InventoryDao.kt)) and `InventoryGridActivity`/`AddItemActivity` read the current owner from [Session.kt](app/src/main/java/com/example/cs_360assignmen_inv/Session.kt), which is set once at login — never a fixed id.

## Core Flows

**Login**

```mermaid
sequenceDiagram
    actor User
    participant UI as MainActivity
    participant VM as UserViewModel
    participant Repo as UserRepository
    participant DB as Room (UserDao)

    User->>UI: Enter username & password
    UI->>VM: login(username, password)
    VM->>Repo: authenticate(username, password)
    Repo->>DB: getUserByUsername(username)
    DB-->>Repo: User or null
    Repo-->>VM: Boolean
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
    participant VM as InventoryViewModel
    participant DB as Room (InventoryDao)

    User->>Grid: update item quantity
    Grid->>VM: update(item)
    VM->>DB: updateItem(item)
    DB-->>VM: allItems (Flow -> LiveData) re-emits
    VM-->>Grid: updated list
    Grid->>Grid: checkLowStockAlerts(items)
    alt quantity <= minStockLevel and smsNotificationsEnabled and SEND_SMS granted
        Grid->>User: low-stock alert (Toast placeholder for SmsManager.sendTextMessage)
    else
        Grid--xUser: no-op
    end
```

## Algorithms & Data Structures

Search is the part of this project most worth reading the code for. `PrefixTrie` inserts every item name into a trie keyed by character, so a prefix lookup only walks `k` nodes (the length of the query) instead of scanning every item. Results are then run through a hand-written stable `MergeSort` so ties resolve alphabetically. `AlgorithmDemoTest` exercises both directly, independent of Room or Android.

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

**How it's wired in:** `InventoryRepository` keeps a `PrefixTrie` in memory and rebuilds it every time the Room `Flow<List<InventoryItem>>` emits (`refreshSearchIndex`), so the index never drifts from the database. `InventoryViewModel.search(query)` runs `repository.searchItems(query)` off the main thread and posts the Trie-search + MergeSort result to a `LiveData`, which `InventoryGridActivity` observes and feeds straight into the `RecyclerView` adapter as the user types in the search box.

## Security

* **Encryption at rest** — `InventoryDatabase` opens Room through [SQLCipher](https://www.zetetic.net/sqlcipher/)'s `SupportFactory` instead of the framework's default `SupportSQLiteOpenHelper`. The passphrase is 32 random bytes from `SecureRandom`, generated once per device install and persisted in `EncryptedSharedPreferences` (AES-256-GCM, keyed by an Android Keystore master key) — see [DatabasePassphraseProvider.kt](app/src/main/java/com/example/cs_360assignmen_inv/security/DatabasePassphraseProvider.kt). Nothing about the passphrase is a literal in source.
* **Password hashing** — `PasswordHasher` derives a PBKDF2WithHmacSHA256 hash (120,000 iterations, 256-bit output) from the password and a per-user 16-byte random salt; only the hash and salt are stored, never the password itself. See [PasswordHasher.kt](app/src/main/java/com/example/cs_360assignmen_inv/security/PasswordHasher.kt).
* **User-scoped data access** — `inventory_items.ownerId` is a `FOREIGN KEY` into `users.id` (`ON DELETE CASCADE`). Every `InventoryDao` query takes an `ownerId` parameter sourced from [Session.kt](app/src/main/java/com/example/cs_360assignmen_inv/Session.kt) (set once at login), so a user can only ever see or modify their own rows.
* **Real schema migrations** — `exportSchema = true`, with history checked into [app/schemas](app/schemas). `MIGRATION_2_3` in `InventoryDatabase.kt` rebuilds `inventory_items` in place (SQLite can't `ALTER TABLE` to add a foreign key) rather than relying on `fallbackToDestructiveMigration()`.
* **SSO trust model** — Sign-In with Google is verified only against Google's Credential Manager on-device; since there's no backend, the ID token's claims are read locally and never sent anywhere for server-side verification (see [GoogleSignInHelper.kt](app/src/main/java/com/example/cs_360assignmen_inv/GoogleSignInHelper.kt)). `UserRepository.authenticate` explicitly refuses password login for `authProvider != "local"` accounts, since their stored hash is a random value the user never sees.

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin (app + UI), Java (`PrefixTrie`, `InventorySort` algorithm classes) |
| UI | Android Views + ViewBinding |
| Architecture | MVVM — ViewModel + Repository pattern |
| Persistence | Room ORM over SQLite, encrypted at rest via SQLCipher |
| Security | PBKDF2WithHmacSHA256 password hashing, Keystore-backed `EncryptedSharedPreferences` for the DB passphrase |
| Concurrency | Kotlin Coroutines/`Flow` in the repository, `LiveData` for UI state |
| Build | Gradle Kotlin DSL, Android Gradle Plugin, KSP |
| Testing | JUnit4 (unit), Room-backed instrumented DAO tests (androidTest) |
| Min / Target SDK | 24 / 36 |

## Project Structure

```
app/src/main/java/com/example/cs_360assignmen_inv/
├── MainActivity.kt              # Login / registration entry point
├── InventoryGridActivity.kt     # Item list, search, quantity/delete actions
├── AddItemActivity.kt           # New/edit item form
├── CreateAccountActivity.kt     # Stub screen, not currently used (see Roadmap)
├── SettingsActivity.kt          # Theme + low-stock toggle, not yet linked into navigation
├── InventoryApplication.kt      # Provides the singleton (SQLCipher-encrypted) database + repositories
├── InventoryDatabase.kt         # Room database (InventoryItem, User) + MIGRATION_2_3
├── Session.kt                   # Tracks the logged-in user id used to scope inventory queries
├── InventoryDao.kt / UserDao.kt
├── InventoryItem.kt / User.kt
├── InventoryRepository.kt       # Coroutine/Flow-backed repository; owns the search Trie
├── UserRepository.kt
├── InventoryViewModel.kt / UserViewModel.kt
├── InventoryAdapter.kt          # RecyclerView ListAdapter
├── security/
│   ├── DatabasePassphraseProvider.kt  # Keystore-backed SQLCipher passphrase
│   └── PasswordHasher.kt              # PBKDF2WithHmacSHA256 + per-user salt
└── algo/
    ├── PrefixTrie.java          # O(k) prefix search
    └── InventorySort.java       # Stable O(n log n) MergeSort
```

## Getting Started

1. Clone the repo and open it in Android Studio.
2. Let Gradle sync — dependencies are managed through the version catalog in `gradle/libs.versions.toml`.
3. Run on an emulator or device with API 24+.
4. To see the low-stock alert flow, add an item with a low `minStockLevel`, enable its SMS toggle, and grant the `SEND_SMS` runtime permission when prompted.
5. (Optional) To enable the "Sign in with Google" button on the login screen: create an OAuth 2.0 **Web** client id in [Google Cloud Console](https://console.cloud.google.com/apis/credentials) (Credential Manager needs a web client id even for a native app), then add it to `local.properties` (already gitignored, never committed):
   ```properties
   GOOGLE_OAUTH_WEB_CLIENT_ID=your-client-id.apps.googleusercontent.com
   ```
   Without this, the button explains that it isn't configured instead of failing.

```bash
./gradlew assembleDebug
```

## Testing

```bash
./gradlew test                       # Unit tests: AlgorithmDemoTest (trie search + merge sort), InventoryViewModelTest, ServerUrlValidatorTest
./gradlew connectedAndroidTest        # Instrumented tests (needs an emulator/device): DAO tests, MIGRATION_2_3/5_6 against real pre-migration DB files,
                                      # PasswordHasherTest, UserRepositoryTest, UserViewModelTest, GoogleSignInHelperTest
```

## Roadmap

- Wire `CreateAccountActivity` and `SettingsActivity` into actual navigation — registration currently happens inline on `MainActivity`, and settings currently has no entry point.
- Wire up the CSV export action, currently a stub Toast in `SettingsActivity`.
- Add a `MigrationTestHelper`-based test for `MIGRATION_2_3` to verify the table-rebuild migration against a real pre-migration database file, not just a fresh in-memory schema.
- Add a logout action that clears `Session` (currently the session persists until the process's `SharedPreferences` are cleared).

## License

MIT — see [LICENSE](LICENSE).
