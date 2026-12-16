package com.daybook.personal

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import org.json.JSONArray
import java.io.File

class Store(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "journal.json"))
    val data = if (file.baseFile.exists() || File(file.baseFile.path + ".bak").exists()) JSONObject(String(file.readFully(), Charsets.UTF_8)) else JSONObject().put("goals", JSONArray()).put("entries", JSONObject())
    val goals get() = data.getJSONArray("goals")
    val entries get() = data.getJSONObject("entries")
    fun save() {
        val stream = file.startWrite()
        try { stream.write(data.toString().toByteArray(Charsets.UTF_8)); file.finishWrite(stream) }
        catch (e: Exception) { file.failWrite(stream); throw e }
    }
}
fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
