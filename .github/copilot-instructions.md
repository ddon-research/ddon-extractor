# Project: ddon-extractor

Java library and CLI for deserializing proprietary binary resource files from Dragon's Dogma Online (DDON) into JSON/YAML. AGPL-3.0.

## Tech Stack

- **Java 25** (Eclipse Adoptium), full JPMS (`module-info.java` per module)
- **Gradle** (Groovy DSL) with wrapper — **always use `./gradlew`**, never raw `gradle`
- **Lombok** (`io.freefair.lombok`), **Jackson** (JSON/YAML/CSV), **BouncyCastle** (Blowfish), **picocli** (CLI), **JavaFX 25** (desktop)
- **Testing:** JUnit Jupiter 6, Mockito 5 — tests live in `src/test/java` per module; cross-module tests in `lib-test`
- **Static analysis:** SpotBugs (non-blocking, HIGH report level). Runs after tests succeed. Failures are informational — do not treat as build blockers.
- **Coverage:** Jacoco on all subprojects
- **Benchmarks:** JMH (`lib-api`, `cli`)
- **Native packaging:** Badass JLink Plugin (`jlink` + `jpackage`)
- **Dependency versions:** centralized in Gradle version catalogs in `settings.gradle` — update versions there, not in individual `build.gradle` files

## Modules

| Module | Purpose |
|---|---|
| `lib-api` | Core interfaces, data types, I/O utilities, crypto |
| `lib-common` | Shared deserializers and manager base class |
| `lib-season1` | Season 1 deserializers and entities |
| `lib-season2` | Season 2 deserializers and entities |
| `lib-season3` | Season 3 deserializers, entities, network packets |
| `cli` | picocli CLI app (depends on all lib modules) |
| `desktop` | JavaFX GUI app (depends on all lib modules) |
| `lib-test` | Cross-module integration tests |

**Dependency flow:** season modules → `lib-common` → `lib-api`. `cli`/`desktop` → all lib modules.

**Publishable** (`maven-publish`): `lib-api`, `lib-common`, `lib-season1`, `lib-season2`, `lib-season3`. **Non-publishable:** `cli`, `desktop`, `lib-test`.

## Shell Preferences

- **Always use Git Bash** (bash) on Windows — never `cmd` or PowerShell.
- Use forward slashes in paths in terminal commands.

## Build Commands

```bash
./gradlew build          # Full build (compile + test + spotbugs)
./gradlew test           # Run all tests
./gradlew :cli:run       # Run CLI
./gradlew jpackage       # Native executable
```

**Run `./gradlew test` after any major change** to verify nothing is broken.

## Static Analysis: SpotBugs

SpotBugs is configured on all subprojects with `ignoreFailures = true` and `reportLevel = "HIGH"`. It runs after the test task succeeds. Focus on important findings only — SpotBugs warnings are informational and must not block builds or PRs.

## Package Naming

```
org.sehkah.ddon.tools.extractor.{scope}.logic.{domain}.{layer}.{subdomain}
```

- `{scope}`: `api` | `common` | `season1` | `season2` | `season3` | `cli`
- `{domain}`: `resource` | `packet`
- `{layer}`: `deserialization` | `serialization` | `entity`

## Java Coding Conventions

See `.github/java.instructions.md` (auto-applied to `**/*.java`) for: records, pattern matching, immutability, null handling, naming, and static analysis guidelines.

## Architecture Docs

Detailed documentation in `docs/architecture/`:

- `overview.md` — modules, dependency graph, JPMS names
- `core-concepts.md` — seasons, file extensions, deserializer patterns
- `deserialization-flow.md` — binary parsing end-to-end
- `season-handling.md` — season-specific logic organization
- `extension-mapping.md` — 150+ supported file extensions
- `crypto-and-archives.md` — `.arc` unpacking, Blowfish decryption
- `cli-and-packet.md` — CLI commands, packet protocol
- `serialization.md` — binary round-trip (experimental)
- `testing.md` — test strategy

Rendered site: https://ddon-research.github.io/ddon-extractor/

## Testing Guidelines

- **Focus on critical business logic** — test services, validation, and domain models. Do not test Lombok-generated code, trivial exception classes, or framework boilerplate.
- **Think in equivalence classes** — identify distinct input partitions and write one test per class. Do not duplicate tests that exercise the same code path with slightly different data.
- **Keep tests readable and maintainable** — aim for a small, focused set of tests over high coverage numbers. Every test should justify its existence by covering a distinct behavior.
- **Test naming**: `void descriptiveBehavior()` — describe *what* the method does, not *how* (e.g., `resolvesValidRootFolder`, not `testResolveWithValidInput`).
- **Structure**: use `@Nested` classes to group tests by method or concern within a test class.
- **Arrange-Act-Assert**: use blank lines to visually separate the three phases.
- **Use `@TempDir`** for filesystem tests — no manual cleanup needed.
- **JavaFX tests**: initialize the toolkit once via `Platform.startup()` in `@BeforeAll`; guard against `IllegalStateException` for already-initialized JVMs.
- **No UI tests** — do not test FXML controllers or views. Test the services and models they delegate to.

## Key Conventions

- JPMS: `modularity.inferModulePath = true` — all modules participate
- Version catalogs in `settings.gradle` are the single source of truth for dependency versions
- Java source/target compatibility: 25
