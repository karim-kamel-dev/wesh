package com.karim.wesh

import android.content.Context

/** المفاتيح بتتخزن في تخزين التطبيق الخاص على الجهاز، مش في الكود. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("wesh_prefs", Context.MODE_PRIVATE)

    var geminiKey: String
        get() = sp.getString("gemini_key", "").orEmpty()
        set(value) = sp.edit().putString("gemini_key", value).apply()

    var groqKey: String
        get() = sp.getString("groq_key", "").orEmpty()
        set(value) = sp.edit().putString("groq_key", value).apply()

    var voiceId: String
        get() = sp.getString("voice_id", EdgeVoice.SHAKIR.id).orEmpty()
        set(value) = sp.edit().putString("voice_id", value).apply()

    var ratePercent: Int
        get() = sp.getInt("rate_percent", 0)
        set(value) = sp.edit().putInt("rate_percent", value).apply()

    var edgeEnabled: Boolean
        get() = sp.getBoolean("edge_enabled", true)
        set(value) = sp.edit().putBoolean("edge_enabled", value).apply()

    val hasKey: Boolean get() = geminiKey.isNotBlank() || groqKey.isNotBlank()
}
