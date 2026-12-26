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

    val hasKey: Boolean get() = geminiKey.isNotBlank() || groqKey.isNotBlank()
}
