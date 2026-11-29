# Add project specific ProGuard rules here.

# Apache POI and transitive dependency rules
-dontwarn org.apache.poi.**
-keep class org.apache.poi.** { *; }
-dontwarn org.apache.xmlbeans.**
-keep class org.apache.xmlbeans.** { *; }
-dontwarn com.microsoft.schemas.**
-keep class com.microsoft.schemas.** { *; }

# Suppress missing desktop/OSGi reference warnings in third-party libraries
-dontwarn aQute.bnd.annotation.spi.**
-dontwarn java.awt.**
-dontwarn org.osgi.framework.**

