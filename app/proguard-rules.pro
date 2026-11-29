# Add project specific ProGuard rules here.

# Apache POI and transitive dependency rules
-dontwarn org.apache.poi.**
-dontwarn org.apache.xmlbeans.**
-dontwarn com.microsoft.schemas.**

# Keep Apache POI spreadsheet (Excel) classes used by the app
-keep class org.apache.poi.ss.** { *; }
-keep class org.apache.poi.xssf.** { *; }
-keep class org.apache.poi.hssf.** { *; }
-keep class org.apache.poi.openxml4j.** { *; }

# Suppress missing desktop/OSGi/AWT reference warnings in third-party libraries
-dontwarn aQute.bnd.annotation.spi.**
-dontwarn java.awt.**
-dontwarn java.awt.geom.**
-dontwarn org.osgi.framework.**
-dontwarn org.apache.poi.xslf.**

