# KotlinNav project rules

- This is an engine-independent Kotlin/JVM library. Do not add Godot dependencies,
  app/feature dependencies, or consumer-specific routes, arguments, and policy.
- Publish `com.minutesock:kotlin-nav` with Maven Publish; export dependencies used
  in public signatures. Keep stack machinery internal and the consumer API small.
- Add behavioral tests for navigation, arbitrary route formats, immutable argument entries, validation, and host lifecycle.
- Frontend resources, their bindings, and naming helpers belong to consumers.
- Bump the version for published changes and document consumer migration steps.
- Keep companion objects at the bottom of classes; fail fast on initialization errors.
