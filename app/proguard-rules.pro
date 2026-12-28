# Jetpack Compose rules
-keepclassmembers class * extends androidx.compose.ui.node.LayoutNode { *; }

# Media3 & ExoPlayer
-dontwarn androidx.media3.**

# Coil & Coil Video
-dontwarn coil.**

# Data Models
-keepclassmembers class com.statussaver.whatsapp.model.** { *; }
