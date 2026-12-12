# Fake Frame release optimization & R8 keep rules
-keepclassmembers class com.fakeframes.game.BuildConfig { *; }
-keep class com.fakeframes.game.FakeFramePalette { *; }
-keep class com.fakeframes.game.PlayerSlot { *; }
-keep class com.fakeframes.game.Movie { *; }
-keep class com.fakeframes.game.UpdateManifest { *; }
-dontwarn kotlinx.coroutines.**
