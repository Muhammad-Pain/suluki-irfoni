# Room entities and DAOs (generated code is kept by Room's consumer rules; keep our models readable too)
-keep class tj.suluki.irfoni.data.local.db.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep enum helpers used by name lookups (Tariqa.valueOf etc.)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
