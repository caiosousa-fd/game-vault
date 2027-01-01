<p align="center">
  <img src="assets/game-vault-logo.png" alt="Game Vault logo" width="520">
</p>

<p align="center">
  A personal game and console catalogue designed to work offline on Android, iOS and the web.
</p>

## What is Game Vault?

Before buying a game, a collector can ask *“Do I already own this edition for this platform?”* Game Vault is designed to answer that question offline.

The catalogue tracks individual copies. A boxed copy and a digital copy of the same game can have different prices, regions and play statuses. Each physical console also has its own record, so selling one console leaves the games for that platform in the collection.

The goal is to browse, edit and search the collection, check which physical copies include a box or manual, and see spending by currency, even without an internet connection. Each installation owns its data. No account or hosted service is required by the design.

## Project status

Development starts with the Java backend. The domain model and the [Games REST contract](game-vault-backend/docs/openapi/openapi.yaml) are in place. The Spring Boot API currently uses sample responses. **Changes made through the API are not saved.**

The next milestone is to save a game locally and retrieve it after restarting the app in airplane mode. The [architecture decision](docs/architecture.md) describes the platform experiments and acceptance criteria.

| Project | Responsibility | Status |
| --- | --- | --- |
| [game-vault-backend](game-vault-backend/) | Java domain, use cases, persistence ports and JVM REST adapter | Domain and simulated Games API available |
| `game-vault-frontend` | Shared React and TypeScript interface | Planned |
| `game-vault-launcher` | Startup, local Capacitor plugins, web integration and packaging | Planned |

## Run the backend

Use JDK 25 and the included Maven Wrapper. The first build needs internet access to download build tools and dependencies.

From the repository root, run the tests and package the application.

```sh
cd game-vault-backend
./mvnw clean package
```

Start the JVM application from the same directory.

```sh
java -jar game-vault-application/target/game-vault-application-0.0.1-SNAPSHOT.jar
```

In another terminal, request the sample physical copy.

```sh
curl http://localhost:8080/games/e89ea45b-904f-44ed-8d1d-5a5d691d348a
```

The JVM application is useful for exercising the HTTP contract. The planned mobile apps will call local use cases through the launcher and will work without this process.
