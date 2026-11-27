# KotlinNav

Engine-independent Kotlin/JVM navigation shared by personal client projects.
Requires JDK 17; builds with Kotlin 2.4.21 and Gradle 9.1.0. No Godot dependencies.

## Publish and consume

```sh
./gradlew check publishToMavenLocal
```

This publishes `com.minutesock:kotlin-nav:0.3.0` and its sources to Maven Local
(normally `~/.m2/repository`). Publication runs checks before installing artifacts.
In the consumer's repository configuration, add:

```kotlin
mavenLocal { content { includeModule("com.minutesock", "kotlin-nav") } }
mavenCentral()
```

A consumer navigation module uses `java-library` and exports the artifact:

```kotlin
dependencies { api("com.minutesock:kotlin-nav:0.3.0") }
```

Publish on each development machine before building consumers. Maven Local is
per machine; cloning a consumer does not install this library. Bump this repo's
version when publishing changed library behavior and update the consumer version
catalog. If deliberately replacing a local development build at the same version,
use `--refresh-dependencies` in the consumer to avoid stale resolution.

## Consumer-owned destinations and arguments

Consumers define destinations by implementing `NavigationDestination`, commonly
with an enum. The library imposes no URI scheme, file extension, or resource
naming convention. Routes must be nonblank and registered before use.

```kotlin
import com.minutesock.nav.*

data class DetailArgs(val itemId: Int = 0) : NavArg

enum class Dest(
    override val route: String,
    override val defaultArgs: NavArg = EmptyNavArg,
) : NavigationDestination {
    Home("home"),
    Details("account/details", DetailArgs()),
}

val navigation = Navigator(
    destinations = Dest.entries,
    startDestination = Dest.Home,
    backFallback = Dest.Home,
)
navigation.navigate(Dest.Details) // Uses DetailArgs().
navigation.navigate(Dest.Details, DetailArgs(itemId = 42))
navigation.navBack() // Restores the previous entry, including its original args.
```

`EmptyNavArg` is the shared no-payload value and the interface default. A consumer
need not define an empty argument class for every no-payload destination. Typed
payloads implement `NavArg`. Their values and defaults must be immutable, using
objects or data classes with immutable fields. The library retains those values;
it does not deep-copy arbitrary consumer objects or mutate destination defaults.

Every navigation call produces a `NavigationEntry(destination, args)`. State
exposes `backStack` as a list of entries, `entry` as the current entry, and
convenient `destination` and `args` accessors. Two entries with the same destination
but different arguments are distinct. An equal current entry is ignored, except
Reset still collapses a multi-entry stack.

Arguments must have exactly the same concrete runtime class as the destination's
`defaultArgs`. Invalid payloads throw `IllegalArgumentException` before changing
state. This check also applies to initial arguments and copied entries. Enums
cannot expose a different generic argument type for each entry; consumer-owned
named methods provide compile-time checking, while this runtime validation
protects direct calls. Type validation does not validate the payload's business
values; put that validation in the consumer's argument class or domain layer.

Public operations include `navigate(destination, args, mode, transition)`, push/
replace/reset helpers, Back, read-only state, and changes. Initial payloads can
be overridden with `startArgs`; root fallback uses its own destination defaults.
Back restores stored arguments. The library does not retain rendered views or
controller state. Transition configuration still uses destination route strings.

Consumers map destinations to their frontend rendering operations. Frontend
resource lookup and instantiation remain outside KotlinNav.

## Hosting

`NavigatorProvider` and `NavigatorHost` support install-once delegation from a
consumer's lifecycle adapter. Access before installation and repeated installation
fail fast. Install on the owning lifecycle thread. The consumer remains responsible
for rendering, dependency injection, and cancellation.

Tests cover defaults, per-call arguments, validation, stack operations, concurrency,
transitions, arbitrary route formats, modes, and installation. Consumers test
their named policies, argument values, and actual frontend behavior separately.

## Migrating to 0.3.0

`NavigationDestination` now defines both `route` and `defaultArgs`; the separate
`NavigationRoute` interface is removed. Pass destination definitions directly to
`Navigator(destinations = ...)`. Consumer enums replace separate route enums and
destination subclasses. Payloads implement `NavArg`, defaulting to `EmptyNavArg`.

The back stack now stores `NavigationEntry` values. Read `state.destination` and
`state.args`, or `state.entry`; update code that previously treated stack entries
as destinations directly. Payloads precede mode/transition parameters, so prefer
named `mode = ...` and `transition = ...` when omitting the default arguments.
