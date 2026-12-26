package com.karim.wesh

/** التعبيرات اللي الوش بيعرفها. الموديل بيرجع واحد منها كتاج في أول الرد. */
enum class Expression(val tag: String, val arabic: String) {
    NEUTRAL("neutral", "محايد"),
    SPEAKING("speaking", "بيتكلم"),
    HAPPY("happy", "مبسوط"),
    ANGRY("angry", "متعصب"),
    WORRIED("worried", "قلقان"),
    NERVOUS("nervous", "متوتر");

    companion object {
        fun fromTag(tag: String?): Expression? =
            tag?.trim()?.lowercase()?.let { t -> entries.firstOrNull { it.tag == t } }
    }
}

enum class Status { IDLE, LISTENING, THINKING, SPEAKING }

enum class Speaker { USER, WESH }

data class ChatLine(val speaker: Speaker, val text: String)

data class WeshState(
    val expression: Expression = Expression.NEUTRAL,
    val status: Status = Status.IDLE,
    val lines: List<ChatLine> = emptyList(),
    val needsKey: Boolean = false,
    val engine: String? = null,
    val error: String? = null
)
