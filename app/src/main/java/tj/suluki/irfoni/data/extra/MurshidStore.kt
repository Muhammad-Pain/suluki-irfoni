package tj.suluki.irfoni.data.extra

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import tj.suluki.irfoni.domain.model.Tariqa

/** A question that the murid wants to ask at the next meeting; [answer] is written down afterwards. */
data class MurshidQuestion(val id: Long, val text: String, val day: Long, val answer: String = "", val done: Boolean = false)

data class MurshidState(
    /** Day (epoch day) on which a lesson was received, by [key]. */
    val received: Map<String, Long> = emptyMap(),
    val questions: List<MurshidQuestion> = emptyList(),
    /** Said once after the update, when a lesson that had opened by itself was closed again. */
    val notice: String = "",
)

/** What belongs to the meetings with the murshid: dates of the lessons and the questions. */
class MurshidStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("suluk_murshid", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<MurshidState> = _state.asStateFlow()

    /** True until the lessons that older versions had opened by themselves are closed. */
    var oldRule: Boolean
        get() = !prefs.getBoolean("rule_2", false)
        set(v) = prefs.edit().putBoolean("rule_2", !v).apply()

    fun key(t: Tariqa, n: Int) = "${t.name}_$n"
    fun day(t: Tariqa, n: Int): Long? = _state.value.received[key(t, n)]

    private fun read(): MurshidState = runCatching {
        val o = JSONObject(prefs.getString("state", "{}") ?: "{}")
        val rec = o.optJSONObject("received") ?: JSONObject()
        val q = o.optJSONArray("questions") ?: JSONArray()
        MurshidState(
            received = rec.keys().asSequence().associateWith { rec.getLong(it) },
            questions = List(q.length()) { i ->
                val e = q.getJSONObject(i)
                MurshidQuestion(e.getLong("id"), e.getString("q"), e.getLong("d"), e.optString("a"), e.optBoolean("x"))
            },
            notice = o.optString("notice"),
        )
    }.getOrDefault(MurshidState())

    fun update(block: (MurshidState) -> MurshidState) {
        val s = block(_state.value)
        val o = JSONObject()
        o.put("received", JSONObject().apply { s.received.forEach { (k, v) -> put(k, v) } })
        o.put("questions", JSONArray().apply {
            s.questions.forEach { put(JSONObject().put("id", it.id).put("q", it.text).put("d", it.day).put("a", it.answer).put("x", it.done)) }
        })
        o.put("notice", s.notice)
        prefs.edit().putString("state", o.toString()).apply()
        _state.value = s
    }
}
