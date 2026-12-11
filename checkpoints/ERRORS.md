# Fake Frame — Unresolved Errors & Attempted Fixes

## Unresolved Errors

- None.

## Resolved History

- **2026-12-11T07:54:30Z** [CP09] (resolved): Lint NewApi error on PackageInfo.longVersionCode (minSdk 23) -> Guarded with Build.VERSION.SDK_INT >= 28 fallback to versionCode
- **2026-12-11T08:06:23Z** [CP10] (resolved): JUnit4 InvalidTestClassError in BundledDatabaseTest: @Test expression body returned Boolean from File.delete() -> Changed test method to Unit block body wrapping runBlocking
- **2026-12-11T08:10:56Z** [CP10] (resolved): BundledDatabaseTest back-navigation failed Set the stage visibility after LibraryScreen scroll -> Added performScrollTo() on Back to setup button, waitUntil for Set the stage, and substring=true for Scoreboard header
