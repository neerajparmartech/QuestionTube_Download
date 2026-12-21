package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    val rawUrl: String = BuildConfig.SUPABASE_URL
        .trim()
        .removeSurrounding("\"")
        .removeSurrounding("'")
        .trim()

    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY
        .trim()
        .removeSurrounding("\"")
        .removeSurrounding("'")
        .trim()

    val isJwtAnonKey: Boolean
        get() = anonKey.startsWith("eyJ")

    val isConfigured: Boolean
        get() = rawUrl.isNotBlank() &&
            rawUrl != "https://your-project.supabase.co" &&
            rawUrl.startsWith("https://") &&
            anonKey.isNotBlank() &&
            anonKey != "YOUR_SUPABASE_ANON_KEY"

    val baseUrl: String
        get() {
            val candidate = if (isConfigured) rawUrl else "https://placeholder.supabase.co"
            return if (candidate.endsWith("/")) candidate else "$candidate/"
        }

    const val STORAGE_BUCKET = "gharseva-media"

    const val SETUP_INSTRUCTIONS_SHORT: String =
        "Run supabase/gharseva_schema.sql in your Supabase SQL Editor to delete QuestionTube tables and create the GharSeva India database, RLS policies, 22+ categories, All-India sample hubs, and coupons."
}
