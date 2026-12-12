# Most libraries bring their own keep rules (kotlinx.serialization, Compose, AndroidX);
# Vosk/JNA and the YouTube bridge add theirs as consumer rules in their modules.

# Keep file and line numbers, so a crash report still points at the right place.
-keepattributes SourceFile,LineNumberTable
