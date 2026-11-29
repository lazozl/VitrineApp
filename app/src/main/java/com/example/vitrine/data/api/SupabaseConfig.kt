package com.example.vitrine.data.api

object SupabaseConfig {
    const val BASE_URL = "https://hbbrfjspweksdqpoplci.supabase.co/"
    const val ANON_KEY = "sb_publishable_3QVoVl_xzWQf5hVkIy7_HQ_xXB_e7tH"
    const val DEFAULT_TEST_EMAIL = "customer01@ksu.edu.sa"
    const val DEFAULT_TEST_PASSWORD = "Vitrine2026!"

    @Volatile
    var accessToken: String? = null
}
