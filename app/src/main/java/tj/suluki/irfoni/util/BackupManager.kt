package tj.suluki.irfoni.util

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import tj.suluki.irfoni.data.local.db.AppDatabase

/**
 * Exports every table and both preference files to one JSON file chosen by the user (SAF), and restores it.
 * Lets users keep progress when they reinstall the app.
 */
class BackupManager(private val context: Context, private val db: AppDatabase) {
    private val tables = listOf("lesson_progress", "daily_stats", "custom_wirds", "wird_checks", "journal", "khatm_progress", "favorites")

    suspend fun export(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject()
            root.put("app", "suluki-irfoni")
            root.put("version", 2)
            root.put("createdAt", System.currentTimeMillis())
            var rows = 0
            val sql = db.openHelper.readableDatabase
            val tablesJson = JSONObject()
            for (t in tables) {
                val arr = JSONArray()
                sql.query("SELECT * FROM `$t`").use { c ->
                    while (c.moveToNext()) {
                        val o = JSONObject()
                        for (i in 0 until c.columnCount) {
                            val name = c.getColumnName(i)
                            when (c.getType(i)) {
                                Cursor.FIELD_TYPE_INTEGER -> o.put(name, c.getLong(i))
                                Cursor.FIELD_TYPE_FLOAT -> o.put(name, c.getDouble(i))
                                Cursor.FIELD_TYPE_STRING -> o.put(name, c.getString(i))
                                else -> o.put(name, JSONObject.NULL)
                            }
                        }
                        arr.put(o)
                        rows++
                    }
                }
                tablesJson.put(t, arr)
            }
            root.put("tables", tablesJson)
            root.put("prefs", prefsToJson("suluk_extra"))
            root.put("vocab", prefsToJson("suluk_vocab"))
            root.put("stories", prefsToJson("suluk_stories"))
            root.put("murshid", prefsToJson("suluk_murshid"))
            context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(root.toString().toByteArray(Charsets.UTF_8)) }
                ?: error("Файл кушода нашуд")
            rows
        }
    }

    suspend fun restore(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: error("Файл кушода нашуд")
            val root = JSONObject(text)
            require(root.optString("app") == "suluki-irfoni") { "Ин файли нусхаи «Сулуки Ирфонӣ» нест" }
            val tablesJson = root.getJSONObject("tables")
            var rows = 0
            db.runInTransaction(Runnable {
                val sql = db.openHelper.writableDatabase
                for (t in tables) {
                    val arr = tablesJson.optJSONArray(t) ?: continue
                    sql.execSQL("DELETE FROM `$t`")
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val cv = ContentValues()
                        val keys = o.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            when (val v = o.get(k)) {
                                is Int -> cv.put(k, v.toLong())
                                is Long -> cv.put(k, v)
                                is Double -> cv.put(k, v)
                                is String -> cv.put(k, v)
                                is Boolean -> cv.put(k, if (v) 1L else 0L)
                                else -> cv.putNull(k)
                            }
                        }
                        sql.insert(t, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE, cv)
                        rows++
                    }
                }
            })
            root.optJSONObject("prefs")?.let { jsonToPrefs("suluk_extra", it) }
            root.optJSONObject("vocab")?.let { jsonToPrefs("suluk_vocab", it) }
            root.optJSONObject("stories")?.let { jsonToPrefs("suluk_stories", it) }
            val murshid = root.optJSONObject("murshid")
            if (murshid != null) jsonToPrefs("suluk_murshid", murshid)
            // a copy made by an older version may hold a lesson that had opened by itself: check it at the next start
            else context.getSharedPreferences("suluk_murshid", Context.MODE_PRIVATE).edit().putBoolean("rule_2", false).apply()
            rows
        }
    }

    private fun prefsToJson(name: String): JSONObject {
        val o = JSONObject()
        context.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (k, v) ->
            val e = JSONObject()
            when (v) {
                is Int -> { e.put("t", "i"); e.put("v", v) }
                is Long -> { e.put("t", "l"); e.put("v", v) }
                is Float -> { e.put("t", "f"); e.put("v", v.toDouble()) }
                is Boolean -> { e.put("t", "b"); e.put("v", v) }
                is String -> { e.put("t", "s"); e.put("v", v) }
                is Set<*> -> { e.put("t", "ss"); e.put("v", org.json.JSONArray(v.filterIsInstance<String>())) }
                else -> return@forEach
            }
            o.put(k, e)
        }
        return o
    }

    private fun jsonToPrefs(name: String, o: JSONObject) {
        val ed = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val e = o.getJSONObject(k)
            when (e.getString("t")) {
                "i" -> ed.putInt(k, e.getInt("v"))
                "l" -> ed.putLong(k, e.getLong("v"))
                "f" -> ed.putFloat(k, e.getDouble("v").toFloat())
                "b" -> ed.putBoolean(k, e.getBoolean("v"))
                "s" -> ed.putString(k, e.getString("v"))
                "ss" -> {
                    val arr = e.getJSONArray("v")
                    ed.putStringSet(k, (0 until arr.length()).map { arr.getString(it) }.toSet())
                }
            }
        }
        ed.apply()
    }
}
