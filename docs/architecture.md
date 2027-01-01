# Game Vault architecture decision

**Status** — Accepted project boundaries and offline requirements. Cross-platform Java execution and on-device migrations still need verification.

**Scope** — Android, iOS and web. See the [README](../README.md) for what runs today.

## Decision and rationale

A collector must be able to check for duplicates, record a purchase and reopen the collection without a network connection. Each installation therefore owns its collection. Normal use must work without an account, a hosted database, a Spring Boot process or a local HTTP server.

Organize the repository into three projects. Keep business rules in the backend, user interactions in the frontend and platform-specific integration in the launcher. This lets us develop and test the domain first while keeping the choice of mobile and browser runtime open.

| Project | Owns | Boundary |
| --- | --- | --- |
| `game-vault-backend` | Domain types, use cases, repository interfaces, persistence adapters and the JVM REST API | Keep the core free of Spring, HTTP, SQL and platform SDKs. |
| `game-vault-frontend` | React components, navigation, forms and TypeScript interfaces for the operations the UI needs | Receive service implementations at startup. Keep native APIs and SQL out of components. |
| `game-vault-launcher` | Startup, dependency wiring, local Capacitor plugins, the browser adapter, permissions, signing and builds | Translate platform calls and errors. Delegate business decisions to use cases. |

Keep plugins inside the launcher. They serve one product and can ship with it. A plugin continues to handle requests after startup. The launcher also selects the appropriate adapters and packages the frontend. A separate plugin project or Maven mobile module would add another build boundary without a demonstrated consumer.

## How a local operation works

The diagram shows the target call flow. The launcher supplies the implementation of the TypeScript service interface. The core defines the repository port that a local storage adapter implements.

```mermaid
flowchart TD
    UI["React screen"] --> Service["TypeScript service interface"]
    Service --> Mobile["Android or iOS local plugin"]
    Service --> Web["Browser adapter"]
    Mobile --> UseCase["Local use case"]
    Web --> UseCase
    UseCase --> Domain["Domain rules"]
    UseCase --> Port["Repository port"]
    Port --> Storage["Local storage adapter"]
    Storage --> DB[("SQLite")]
```

For example, consider recording a physical copy of a game.

1. The frontend collects the title, platform, condition, box and manual flags, and acquisition details.
2. The launcher passes the request to the local add-game use case. The adapter checks input types and translates identifiers and dates.
3. The use case checks that the platform exists and constructs a valid game. A purchase requires an amount and currency. A gift has no price.
4. The repository saves the copy under its own UUID. The UI shows success only after the write commits. A failed write must leave the previous collection intact.
5. On the next launch, the same installation reads the saved copy from local storage.

A platform identifies a system such as PlayStation 3. A console identifies one physical unit. Games reference the platform, so removing a console does not remove its games. Spending totals group purchase amounts by currency.

## Existing Java backend

Retain the five [Maven modules](../game-vault-backend/pom.xml). The JVM entry point stays in the backend. The launcher will own mobile and web startup.

| Module | Current state and intended role |
| --- | --- |
| [game-vault-core](../game-vault-backend/game-vault-core/) | Contains the domain model. Add use cases and repository ports here. |
| [game-vault-api](../game-vault-backend/game-vault-api/) | Generates Spring interfaces and DTOs from OpenAPI. The Games delegate currently returns simulated results. |
| [game-vault-application](../game-vault-backend/game-vault-application/) | Starts Spring Boot and configures the JVM application. |
| [game-vault-output](../game-vault-backend/game-vault-output/) | Reserved for JVM persistence adapters and the shared SQL changelog. |
| [game-vault-testing](../game-vault-backend/game-vault-testing/) | Reserved for reusable test fixtures and support code. |

The [OpenAPI specification](../game-vault-backend/docs/openapi/openapi.yaml) describes the REST adapter. Its five Games operations guide the local service contract. For example, fetching a game by ID maps to a local lookup. A missing copy becomes a typed failure in the plugin and a 404 in the HTTP adapter. The frontend should not have to interpret HTTP status codes when running offline.

## Platform choices to validate

The desired outcome is one Java implementation of the business rules. Sharing a TypeScript interface alone does not prove that the Java core runs on every target.

| Target | Candidate execution path | Evidence needed |
| --- | --- | --- |
| Android | Capacitor plugin calling a compatible Java library | Build the core with the Android toolchain and call a use case from the WebView. |
| iOS | Swift or Objective-C plugin calling Java code translated with J2ObjC | Compile the translated core in Xcode and exercise the same use case on iOS. |
| Web | Browser adapter calling a browser-compatible build of the core, potentially via TeaVM | Run without a JVM server, reopen the browser offline and verify durable local storage. |

Check records, sealed interfaces, Lombok-generated code, UUIDs, dates, decimal precision and currencies on each target. Keep the JVM REST stack out of mobile builds. If translation fails, document the incompatible features and compare alternatives before duplicating business rules or changing languages.

A single shared UI still produces separate Android, iOS and web builds. A root Makefile may later wrap those workflows once their actual build commands are known.

## Storage and upgrades

Use SQLite for local relational data. The mobile SQLite integration and the browser storage mechanism remain open. The browser proof of concept must establish how application assets and data survive an offline restart and what happens when site storage is cleared.

Use **one Liquibase Formatted SQL changelog** at the following planned path.

```text
game-vault-backend/game-vault-output/src/main/resources/db/changelog/db.changelog-master.sql
```

- Append one changeset per logical change, including indexes, constraints and seed data. Keep applied changesets and their author/ID pairs stable.
- Use sequential, descriptive IDs such as `001-create-platforms`, SQL keywords in uppercase and identifiers in `snake_case`. Include explicit rollback SQL where practical.
- Validate the changelog against SQLite during development and in CI. The device migration runner must consume the same ordered changes, track applied versions and recover safely from failures. Its implementation is still open.
- Test both a fresh installation and an upgrade with existing games, consoles and local media. Reopening the app must not repeat migrations or duplicate seed data.

Liquibase defines the migration source. The proof of concept must show how to apply the SQL locally without depending on a JVM on the device.

## Consequences for users

There is no automatic synchronization between installations. Losing a device, uninstalling the app or clearing browser data can remove the only copy of a collection. Plan a portable export and restore flow that includes collection data, local images and a format version. Verify a restore on another device before relying on backups. Remote cover URLs alone cannot guarantee offline availability.

## Backend-first implementation sequence

1. Implement a small Java use case and its repository port. Cover domain rules with JVM tests and shared examples of valid and invalid input.
2. Build the smallest platform integrations needed to run that use case. A test screen is enough to check the bridge before building the full UI.
3. Validate local storage and migrations on each target with the acceptance checks below. Record the results before committing to a translation tool or database adapter.
4. Complete the SQLite schema, repositories and remaining use cases for games, platforms, consoles and statistics.
5. Build the React screens, finish platform packaging and verify backup and restore.

### Acceptance checks for the proof of concept

Run these checks on Android, iOS and web. Record the toolchain versions, device or browser, and any platform-specific adaptations.

- [ ] Start with the installed or previously loaded app, network disabled and no JVM server running.
- [ ] Save a physical purchase with an exact decimal amount. Reject a purchase without a price and a digital copy with a box.
- [ ] Close the app completely, reopen offline and retrieve the same UUID, acquisition details and amount.
- [ ] Save a second copy of the same title. Remove one copy and confirm the other remains.
- [ ] Upgrade a populated database, restart twice and verify the saved data and migration history. Simulate a failed upgrade and verify recovery.
- [ ] Run the same validation examples on every target and compare the results with the JVM tests.
