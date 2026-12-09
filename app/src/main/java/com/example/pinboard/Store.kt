package com.example.pinboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Note(val id: Long, val text: String, val color: Int, val enabled: Boolean = true)

object Store {
    private fun p(c: Context) = c.getSharedPreferences("pinboard", Context.MODE_PRIVATE)

    fun notes(c: Context): List<Note> {
        val a = JSONArray(p(c).getString("notes", "[]"))
        return List(a.length()) {
            val o = a.getJSONObject(it)
            Note(o.getLong("id"), o.getString("text"), o.getInt("color"), o.optBoolean("on", true))
        }
    }

    fun saveNotes(c: Context, list: List<Note>) {
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("id", it.id).put("text", it.text)
                .put("color", it.color).put("on", it.enabled))
        }
        p(c).edit().putString("notes", a.toString()).apply()
    }

    fun enabled(c: Context) = p(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("enabled", v).apply()

    fun interval(c: Context) = p(c).getInt("interval", 15)
    fun setInterval(c: Context, v: Int) = p(c).edit().putInt("interval", v).apply()

    fun boardSize(c: Context) = p(c).getInt("size", 6)
    fun setBoardSize(c: Context, v: Int) = p(c).edit().putInt("size", v).apply()

    fun accent(c: Context) = p(c).getInt("accent", 0xFF80CBC4.toInt())
    fun setAccent(c: Context, v: Int) = p(c).edit().putInt("accent", v).apply()

    fun sound(c: Context): String = p(c).getString("sound", "") ?: ""
    fun soundName(c: Context): String = p(c).getString("soundName", "") ?: ""
    fun setSound(c: Context, uri: String, name: String) =
        p(c).edit().putString("sound", uri).putString("soundName", name).apply()

    fun index(c: Context) = p(c).getInt("index", 0)
    fun setIndex(c: Context, v: Int) = p(c).edit().putInt("index", v).apply()
}
