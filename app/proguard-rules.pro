# Compose, DataStore and the AndroidX libraries ship consumer ProGuard rules, so nothing here is
# strictly required. Keep the service entry points named: they are referenced from the manifest
# and from notification/media-button intents, where an obfuscated name is a crash at runtime.
-keep class io.github.carlok.intervalclick.service.ClickService { *; }

# Keep BuildConfig: the About screen reads it and R8 would otherwise inline and strip fields.
-keep class io.github.carlok.intervalclick.BuildConfig { *; }
