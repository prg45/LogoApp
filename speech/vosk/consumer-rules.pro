# Vosk is called through JNA, which needs the native method names and interfaces unchanged.
-keep class org.vosk.** { *; }
-keep class com.sun.jna.** { *; }
-keep interface de.logoapp.speech.vosk.VoskVocabulary$Lib { *; }
# JNA has desktop (AWT) helpers that Android never calls.
-dontwarn java.awt.**
