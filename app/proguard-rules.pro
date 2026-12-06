# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class ch.rolfwalker.calwidget.**$$serializer { *; }
-keepclassmembers class ch.rolfwalker.calwidget.** {
    *** Companion;
}
-dontwarn org.slf4j.**
