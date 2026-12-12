# Vosk is called through JNA, which needs the native method names and interfaces unchanged.
-keep class org.vosk.** { *; }
-keep class com.sun.jna.** { *; }
-keep interface de.logoapp.speech.vosk.VoskVocabulary$Lib { *; }
