# R8 rules for the release build (REP-141). The libraries bring their own consumer rules (kotlinx.serialization,
# SQLDelight, Compose, Glance, WorkManager, CameraX, Health Connect, FFmpegKit); these are what PokéLife adds.

# Shrink and optimise only: no renaming, so crash reports, the diagnostics report and any class name the code
# reads (javaClass.simpleName in logs) stay as written.
-dontobfuscate
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# FFmpegKit calls back from native code into these classes (its own rules keep the callbacks; keep the whole small
# package so a callback added in a later FFmpegKit release is not stripped).
-keep class com.arthenica.ffmpegkit.** { *; }

# PdfBox-Android decodes JPEG 2000 images only when the separate JP2 library is added, and PokéLife does not add it.
-dontwarn com.gemalto.jp2.**
