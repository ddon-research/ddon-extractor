---
description: 'Java coding conventions for ddon-extractor'
applyTo: '**/*.java'
---

# Java Coding Conventions

## Language Level

- **Java 25** — use modern language features (pattern matching, sealed classes, switch expressions, text blocks) when they improve clarity.
- Prefer readable and **debuggable** code over clever one-liners.

## Entity and Data Modeling

- **Entity/resource classes use Lombok-annotated classes**, not records — the object hierarchy requires inheritance, which records do not support.
- Standard Lombok annotation stack for entities: `@ToString`, `@EqualsAndHashCode`, `@AllArgsConstructor`, `@NoArgsConstructor`, `@Getter`, `@Setter`.
- Top-level resource entities extend `Resource` and use `@ToString(callSuper = true)`, `@EqualsAndHashCode(callSuper = true)`.
- All entity classes are annotated with `@JsonTypeInfo(use = JsonTypeInfo.Id.CLASS)`.
- Records are acceptable only for simple, flat value objects with no inheritance (e.g., `Vector3f`, `Color`, `FileHeader`).
- Use `@Data` for non-entity managed classes (e.g., `ClientResourceFile`).

## Entity Field Naming

- Entity fields use **`UpperCamelCase`** (e.g., `StageNo`, `AreaId`, `ResourceNum`) to mirror the original binary format field names. This is an intentional project-wide convention that overrides standard Java naming for these classes.
- Derived/enriched fields are annotated with `@MetaInformation`.

## Metadata Enums

- Metadata enums (e.g., `BitCommandType`, `EventParamEventType`) follow a consistent pattern:
  - `public final long value` field with a constructor.
  - A `static of(long value)` factory method using `Arrays.stream(values()).filter(...).findFirst()`.
  - An `UNKNOWN` / `INVALID` sentinel value for unrecognized inputs.

## Deserializer Pattern

- Deserializers extend `ClientResourceFileDeserializer<T>` and override `parseClientResourceFile`.
- Binary field reading is done in `private static` helper methods that take `BufferReader` (and optionally `ResourceMetadataLookupUtil`).
- Use method references for `readArray` callbacks (e.g., `BitTableDeserializer::readBitData`, `BufferReader::readUnsignedInteger`).

## Season Handling and Resource Overrides

The project supports three game seasons with a layered override architecture:

### Three-tier resource resolution

1. **`lib-common`** — deserializers and entities shared across all seasons (registered in `ClientResourceFileManager.addCommonResourceMapping`). These use version numbers that are the same across all seasons.
2. **`lib-season{1,2,3}`** — season-specific overrides. Each season module has its own `ClientResourceFileManagerSeason{N}` extending `ClientResourceFileManager`, with a `setupResourceMapping()` that registers season-specific deserializer+entity pairs.
3. Season managers **add to** the common set — they do not replace it. The common mappings are always registered first, then the season-specific ones are added. If a resource has the same extension but a **different file header version**, the season-specific entry wins at lookup time because the `(extension, fileHeader)` composite key differs.

### When to put code in `lib-common` vs a season module

- **`lib-common`**: the binary format is identical across all seasons (same version number, same fields, same deserialization logic).
- **`lib-season{N}`**: the binary format changed in that season — different version number in the `FileHeader`, different/added fields in the entity, or different deserialization logic. Even if only one field was added, the **entire deserializer and entity must be duplicated** into the season module because the binary layout is positional and cannot skip fields.

### How deserializers differ between seasons

- **Version number change**: the same `ClientResourceFileExtension` (e.g., `rCharParamEnemy`) is registered with a different `FileHeader` version per season (e.g., version `10` in season 2, version `11` in season 3).
- **Deserialization logic change**: the `readXxx` static methods read additional fields in later seasons (the binary format appends fields at the end). The constructor call in the deserializer grows to include the new fields.
- **Identical logic, different imports**: some season deserializers are code-identical to other seasons but import their own season-specific entity classes (different package). This is intentional — it keeps each season self-contained.

### How entities differ between seasons

- Later seasons often **append fields** to an entity (e.g., `CharParamEnemy` gains `DownPerformanceOff`, `IsDispDownGuage`, etc. in season 3).
- Some entities are **structurally redesigned** between seasons (e.g., `ItemList` in season 2 has flat arrays vs season 3 which has typed sub-lists with an inheritance hierarchy like `Item` → `ItemCore` → `Consumable`/`Weapon`/`Armor`).
- Entity classes are **not shared across season modules** even when identical — each season has its own copy in its own package. This avoids cross-season coupling and allows independent evolution.

### Adding a new resource handler

1. Check if the binary format is the same across all target seasons. If yes, add deserializer + entity to `lib-common` and register it in `addCommonResourceMapping`.
2. If the format differs per season, create separate deserializer + entity classes in each affected `lib-season{N}` module and register them in the corresponding `setupResourceMapping()` with the correct `FileHeader` version.
3. Add the `ClientResourceFileExtension` enum value in `lib-api` if it doesn't exist yet.
4. Always create both the top-level `Resource` subclass (the "list" wrapper) and the inner entity class(es).
5. Wire the deserializer in the season manager with the correct `new ClientResourceFile<>(extension, fileHeader, deserializer)` call.

## Logging

- Use `@Slf4j` (Lombok) for logging. Do not instantiate loggers manually.
- Use SLF4J placeholder syntax (`{}`) for structured log messages; `.formatted()` is acceptable for exception messages.

## Immutability and Null Safety

- Make fields `final` where possible. Use `List.of()` / `Map.of()` for fixed collections.
- Avoid returning or accepting `null`. Use `Optional<T>` for possibly-absent return values and `Objects.requireNonNull()` for required parameters.

## Streams and Lambdas

- Use the Streams API for collection processing, but **keep chains short** (≤ 3–4 intermediate operations). Break longer pipelines into named intermediate variables or helper methods for readability and debuggability.
- Prefer method references (`Foo::bar`) over verbose lambdas when the intent is clear.
- Use `Stream.toList()` for immutable list results.

## Performance

- Prioritize **efficient, performant code**. Avoid unnecessary allocations, redundant iterations, and autoboxing in hot paths.
- Prefer `for` loops over streams when performance matters or when the stream chain would be complex.
- Use appropriately sized collections: `HashMap.newHashMap(size)`, `LinkedHashSet.newLinkedHashSet(size)`, `new ArrayList<>(capacity)`.

## String Formatting

- Use `.formatted()` (instance method on `String`) for constructing messages, especially in exceptions.

## Type Inference and Pattern Matching

- Use `var` for local variables only when the type is obvious from the right-hand side.
- Use pattern matching for `instanceof` and `switch` expressions to eliminate manual casts.

## Utility Classes

- Utility classes use a `private` no-arg constructor to prevent instantiation (e.g., `BlowFishUtil`).
- Static constants use `UPPER_SNAKE_CASE`.

## Dependencies

- **Do not introduce new dependencies** unless they are well-established, proven libraries (e.g., Apache Commons) and provide clear value over JDK standard library solutions.

## Naming

- `UpperCamelCase` for classes/interfaces, `lowerCamelCase` for methods/variables, `UPPER_SNAKE_CASE` for constants, `lowercase` for packages.
- Exception: entity fields use `UpperCamelCase` (see above).
- Nouns for classes, verbs for methods. Avoid abbreviations and Hungarian notation.

## Common Bug Patterns

- **Resources** — Always close resources via try-with-resources.
- **Equality** — Use `.equals()` or `Objects.equals()` for non-primitives, never `==`.
- **Redundant casts** — Remove unnecessary casts; rely on generics and type inference.
- **Dead conditions** — Eliminate always-true/false conditionals; they indicate bugs or dead code.

## Code Smells

- Keep method parameter lists short; group into value objects or use builders when needed.
- Keep methods small and focused; extract helpers for readability and testability.
- Reduce nesting by extracting methods or using early returns.
- Extract repeated literals into named constants or enums.
- Remove dead code and unused variables.
- Replace magic numbers with named constants.

## Build Verification

- After modifying code, run `./gradlew build` to verify compilation, tests, and static analysis pass.
