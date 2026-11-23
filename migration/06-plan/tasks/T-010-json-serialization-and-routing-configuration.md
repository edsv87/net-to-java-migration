---
id: T-010
title: JSON serialization and routing configuration
owner: software-developer
status: done
wave: 2
parallel: false
depends_on: [T-006]
traces: [C-005, F-015]
---

# T-010: JSON serialization and routing configuration

## Goal
Spring MVC reads and writes JSON and matches routes the way the .NET application does.

## Scope
- In scope:
  - Jackson: camelCase output, case-insensitive property matching on input, null values written, unknown properties ignored; `JsonSerializer` for `Instant`: ISO 8601 UTC with `Z`, up to 7 fractional digits (truncated to 100 ns), trailing zeros removed, no fractional part when zero
  - MVC routing: case-insensitive path matching and trailing-slash tolerance, using the simplest mechanism supported by the chosen Spring Boot version (record the choice)
  - JSON `Content-Type` stays `application/json` without a charset suffix (D-5)
- Out of scope:
  - Controllers (later tasks)
  - Error bodies (T-015)

## Inputs
- `migration/04-architecture/adr/ADR-007-*.md` (amendments A-04, A-05)
- `migration/05-test-strategy/test-strategy.md` RR-03, RR-05, RR-07

## Approach notes
- Tests use a small test-only controller under `src/test`, not production code.
- A whole-second timestamp cannot be forced in .NET, so the no-fractional-part rule is `inferred` from the serializer behaviour; say so in the test name or comment.

## Definition of done
- [x] Unit tests for the timestamp format: 7 digits, 6 digits, trailing zeros trimmed, whole second, always `Z`
- [x] Slice tests with a test controller: `/API/PACKAGES` casing, trailing slash, PascalCase input accepted, unknown input property ignored, null written, camelCase output
- [x] The mechanism chosen for trailing slashes is recorded with the Spring Boot version it was verified on
- [x] Replay-ready: the behaviours match RR-03, RR-05 and RR-07 of the strategy
- [x] Formatter check passes (`./mvnw spotless:check` in `java/`)
- [x] `./mvnw verify` is green (unit, slice and integration tests)
- [x] CRAP check on the changed files passes (`scripts/crap.sh --changed`, threshold 8.0; methods shown as N/A are not a pass)
- [x] Coverage of the touched code meets the project minimum (line coverage at least 90%)
- [x] Any difference from the .NET behaviour is logged in `migration/07-implementation/deviations.md` and matches an approved deviation
- [x] Execution log below is filled in

## Execution log
Completed 2026-11-23. All definition-of-done items verified. Verified on Spring Boot 4.2.0 (Spring Framework 7.1.0, Jackson 3.1.8, `tools.jackson`).

### Delivered (`java/src/main`, package `com.example.aitoolkit.config`)
- `DotNetInstantSerializer` (package-private `ValueSerializer<Instant>`): `uuuu-MM-dd'T'HH:mm:ss` in UTC, then a fraction of `nano / 100` as 7 digits with trailing zeros removed, then `Z`. Truncates to 100 ns, never rounds, and writes no fraction for a whole second.
- `JsonConfiguration`: one `JacksonModule` bean (`SimpleModule` with that serializer). Spring Boot 4's `JacksonAutoConfiguration` registers module beans on its `JsonMapper`.
- `WebConfiguration` (`WebMvcConfigurer`): `PathPatternParser.setCaseSensitive(false)` for case-insensitive routing, and a `FilterRegistrationBean<UrlHandlerFilter>` for the trailing slash.
- `application.yml`: `spring.jackson.mapper.accept-case-insensitive-properties: true`, `default-property-inclusion: always`, `deserialization.fail-on-unknown-properties: false`. camelCase output needs no setting (record and getter names are used as they are).

### Decisions
- **Trailing slash (recorded as required):** `UrlHandlerFilter.trailingSlashHandler("/**").wrapRequest()`, verified on Spring Framework 7.1.0 / Spring Boot 4.2.0. `PathPatternParser` has no trailing-separator option any more (only `setCaseSensitive` is left), so the filter is the supported mechanism. `wrapRequest()` serves the request as if the slash were not there (no redirect), which is what ASP.NET does. The filter is registered with `Ordered.HIGHEST_PRECEDENCE`, so it runs before the Spring Security chain: T-016 matches rules against the already trimmed path and does not need its own trailing-slash handling.
- **Content type (D-5 / DEV-12):** nothing to configure. Spring 7 writes `application/json` without a charset; a test pins it.
- **Properties instead of code** for the case-insensitive, null and unknown-property rules: they are the documented `spring.jackson.*` settings, so no custom `JsonMapper` bean was needed. `fail-on-unknown-properties` and `default-property-inclusion` are the Boot defaults and are written down anyway because they are part of the contract.
- **Whole-second timestamps** have no fraction; this is `inferred` (a .NET `DateTime` cannot be forced to a whole second through the API), and the test case carries the comment.

### Delivered (`java/src/test`)
- `config/DotNetInstantSerializerTest` (12 tests): 11 table cases (7 digits, 6 digits, trailing zeros trimmed, leading zeros kept, finer than 100 ns truncated not rounded for `.123456789` and `.999999999`, below 100 ns gives no fraction, whole second, epoch) and the instant inside an object.
- `web/JsonRoutingTestController` (test-only, route `/api/Packages`, a body with a null and a 7-digit timestamp) and `web/JsonAndRoutingTest` (14 tests, `@WebMvcTest` with `MockMvcTester`): four casings of the route; trailing slash on `GET` (two casings) and on `POST`; three input casings (`OriginWarehouse`, `originWarehouse`, `ORIGINWAREHOUSE` + `finaldestination`) answered with the exact camelCase body including `"shipmentReference":null` and the timestamp; unknown input properties ignored (including a nested object); `application/json` without a charset; a path that is no route stays `404`.
- `pom.xml`: test dependency `spring-boot-starter-webmvc-test` (in Spring Boot 4 `@WebMvcTest` and the MockMvc support live in their own starter).

### Verification
| Check | Result |
|---|---|
| `./mvnw -B spotless:apply`, then `verify` | BUILD SUCCESS, Spotless clean |
| tests | 65 unit and 63 integration, 0 failures (26 new unit and slice tests) |
| line coverage | 90 of 90 = 100% (12 classes); the three new classes are fully covered |
| `scripts/crap.sh --changed` | exit 0; `format` 2.0, `serialize`, `dotNetTimestampModule`, `configurePathMatch`, `trailingSlashFilter` 1.0 each; threshold 8.0, no `N/A` |
| the new tests can fail | three temporary breaks, each restored (files identical to the backups afterwards): `setCaseSensitive(true)` failed 4 routing tests; a filter pattern that matches nothing failed the 3 trailing-slash tests; `accept-case-insensitive-properties: false` failed the 3 input-casing tests |

### Findings
- Spring Boot 4 names: `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`; Jackson 3 classes are `tools.jackson.databind.ValueSerializer`, `SerializationContext`, `JacksonModule`, `module.SimpleModule`; `JsonMapper` is `tools.jackson.databind.json.JsonMapper`.
- `@WebMvcTest` does not pick up plain `@Configuration` classes from scanning, so the test imports `JsonConfiguration` and `WebConfiguration` explicitly. In the slice, `FilterRegistrationBean` filters are applied to MockMvc, so the trailing-slash filter is exercised for real.
- Case-insensitive matching works with record constructor parameters in Jackson 3 (a known problem area in Jackson 2); the test proves it.

### Not covered here
- Error bodies and the `404`/`405` shapes (T-015), real controllers (T-013), the `Location` header (T-013), `HEAD`/`OPTIONS` (DEV-10, T-015).
- Behaviour for a double trailing slash or a slash on the root path; no reference case exists.

### Notes for later tasks
- T-013: the packages controller can keep a plain `@RequestMapping("/api/Packages")`; casing and trailing slash are handled globally.
- T-016: the trailing-slash filter runs before the security chain (order `HIGHEST_PRECEDENCE`); keep it that way, and add a test that `/API/PACKAGES/` with and without a token follows the same rule as `/api/Packages`.
- T-019: replay RR-03, RR-05 and RR-07 and DEV-12 against the full application.
