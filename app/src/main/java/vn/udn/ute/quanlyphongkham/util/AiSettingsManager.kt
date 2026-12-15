package vn.udn.ute.quanlyphongkham.util

import android.content.Context

/**
 * Lưu cấu hình Trợ lý AI (Chế độ AI trực tuyến: Groq Llama 3.3 / Google Gemini / OpenAI-compatible & Bộ máy Triage nội bộ).
 */
object AiSettingsManager {

    const val PROVIDER_GEMINI = "GEMINI"
    const val PROVIDER_GROQ = "GROQ"
    const val PROVIDER_OPENAI_COMPAT = "OPENAI_COMPAT"

    private const val PREF_NAME = "healthmate_ai_prefs"
    private const val KEY_EXTERNAL_ENABLED = "external_ai_enabled"
    private const val KEY_PROVIDER = "ai_provider"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_AI_MODEL = "gemini_model"
    private const val KEY_CUSTOM_ENDPOINT = "custom_ai_endpoint"

    fun isExternalAiEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_EXTERNAL_ENABLED, false) && getGeminiApiKey(context).isNotBlank()
    }

    fun setExternalAiEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_EXTERNAL_ENABLED, enabled)
            .apply()
    }

    fun getProvider(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PROVIDER, PROVIDER_GROQ)
            .orEmpty()
            .ifBlank { PROVIDER_GROQ }
    }

    fun setProvider(context: Context, provider: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PROVIDER, provider)
            .apply()
    }

    fun getGeminiApiKey(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GEMINI_API_KEY, "")
            .orEmpty()
            .trim()
    }

    fun setGeminiApiKey(context: Context, apiKey: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GEMINI_API_KEY, apiKey.trim())
            .apply()
    }

    fun defaultModelFor(provider: String): String {
        return when (provider) {
            PROVIDER_GEMINI -> "gemini-2.5-flash"
            PROVIDER_OPENAI_COMPAT -> "openai/gpt-4o-mini"
            else -> "llama-3.3-70b-versatile"
        }
    }

    fun getModelName(context: Context): String {
        val provider = getProvider(context)
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AI_MODEL, defaultModelFor(provider))
            .orEmpty()
            .ifBlank { defaultModelFor(provider) }
    }

    fun setModelName(context: Context, model: String) {
        val provider = getProvider(context)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AI_MODEL, model.trim().ifBlank { defaultModelFor(provider) })
            .apply()
    }

    fun getCustomEndpoint(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_ENDPOINT, "https://openrouter.ai/api/v1/chat/completions")
            .orEmpty()
            .trim()
            .ifBlank { "https://openrouter.ai/api/v1/chat/completions" }
    }

    fun setCustomEndpoint(context: Context, endpoint: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_ENDPOINT, endpoint.trim())
            .apply()
    }
}

