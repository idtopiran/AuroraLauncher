# Launcher keeps app metadata; do not strip ComponentName strings used for launching.
-keep class com.aurora.launcher.data.AppInfo { *; }
# Compose/AGP defaults handle the rest. Add rules here if you introduce serialization later.
