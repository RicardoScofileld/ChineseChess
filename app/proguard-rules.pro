# Keep all app enums so valueOf()/values() used by SharedPreferences persistence never break under R8
-keep enum com.chinesechess.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep MainActivity entry point
-keep class com.chinesechess.app.MainActivity { *; }
