package com.daybook.personal

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.ViewGroup
import android.widget.*
import android.text.InputType
import org.json.JSONObject
import org.json.JSONArray
import java.time.LocalDate
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var store: Store
    private lateinit var content: LinearLayout
    private var page = "Today"
    private var date = LocalDate.now()
    private var saveDraft: (() -> Unit)? = null
    private var busy = false
    private val green = Color.rgb(39, 112, 82)
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); store = Store(this); show("Today") }
    override fun onPause() { super.onPause(); saveDraft?.invoke() }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun label(text: String, size: Int = 16) { content.addView(TextView(this).apply { this.text = text; textSize = size.toFloat(); setTextColor(Color.rgb(35,45,40)); setPadding(0,dp(8),0,dp(8)) }) }
    private fun button(text: String, action: () -> Unit): Button = Button(this).apply { this.text = text; isAllCaps = false; setOnClickListener { action() }; content.addView(this) }
    private fun field(hint: String, value: String = "", multi: Boolean = false): EditText = EditText(this).apply { this.hint = hint; setText(value); inputType = if(multi) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES; if(multi) { minLines = 6; gravity = android.view.Gravity.TOP }; content.addView(this, LinearLayout.LayoutParams(-1,-2)) }
    private fun notice(text: String) { Toast.makeText(this,text,Toast.LENGTH_LONG).show() }
    private fun persist(): Boolean = try { store.save(); true } catch(e: Exception) { notice("Save failed: ${e.message}"); false }
    private fun show(next: String) {
        saveDraft?.invoke(); saveDraft = null; page = next
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(250,250,247)); setPadding(dp(12),dp(12),dp(12),dp(8)) }
        root.addView(TextView(this).apply { text = "Daybook"; textSize = 26f; setTextColor(green); setPadding(dp(8),dp(8),0,dp(8)) })
        val scroll = ScrollView(this); content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8),0,dp(8),dp(16)) }; scroll.addView(content); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        val nav = LinearLayout(this); for (tab in listOf("Today","Goals","Progress","History")) nav.addView(Button(this).apply { text = tab; textSize = 12f; isAllCaps = false; if(tab == next) setTextColor(green); setPadding(0,0,0,0); setOnClickListener { show(tab) } },LinearLayout.LayoutParams(0,-2,1f)); root.addView(nav); setContentView(root)
        when(next) { "Today" -> today(); "Goals" -> goals(); "Progress" -> progress(); "History" -> history() }
    }
    private fun scale(name: String, value: Int): Spinner { label(name); return Spinner(this).apply { adapter = ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("1 — Very low","2 — Low","3 — Okay","4 — Good","5 — Great")); setSelection((value-1).coerceIn(0,4)); content.addView(this) } }
    private fun today() {
        val key = date.toString(); val old = store.entries.optJSONObject(key)
        label(key,24); button("Previous day") { saveDraft?.invoke(); saveDraft = null; date = date.minusDays(1); show("Today") }; if(date < LocalDate.now()) button("Next day") { saveDraft?.invoke(); saveDraft = null; date = date.plusDays(1); show("Today") }
        label("What went well? What got in the way?"); val text = field("Write freely…",old?.optString("text") ?: "",true)
        val mood = scale("Mood",old?.optInt("mood",3) ?: 3); val energy = scale("Energy",old?.optInt("energy",3) ?: 3)
        val checked = mutableMapOf<String,CheckBox>(); val oldDone = old?.optJSONArray("done") ?: JSONArray()
        for(g in store.goals.objects()) { label(g.getString("title"),18); for(h in g.getJSONArray("habits").objects()) { val id = h.getString("id"); val cb = CheckBox(this).apply { this.text = h.getString("name"); isChecked = (0 until oldDone.length()).any { oldDone.optString(it) == id } }; checked[id] = cb; content.addView(cb) } }
        fun save(force: Boolean): Boolean {
            val done = JSONArray(); checked.filterValues { it.isChecked }.keys.forEach { done.put(it) }
            if(!force && old == null && text.text.isBlank() && done.length()==0 && mood.selectedItemPosition==2 && energy.selectedItemPosition==2) return true
            val entry = JSONObject().put("text",text.text.toString()).put("mood",mood.selectedItemPosition+1).put("energy",energy.selectedItemPosition+1).put("done",done)
            val existing = store.entries.optJSONObject(key); existing?.optJSONObject("coach")?.let { entry.put("coach",it) }
            store.entries.put(key,entry); return persist()
        }
        saveDraft = { save(false) }; button("Save journal") { if(save(true)) notice("Saved on this phone") }
        button(if(busy) "AI review in progress…" else "Generate AI summary") { if(!busy && save(true)) review(date,false) }
        old?.optJSONObject("coach")?.let { displayCoach(it) }
    }
    private fun goals() {
        label("Your goals",24); for(g in store.goals.objects()) { label(g.getString("title"),20); label("Why: ${g.optString("why")}\nDeadline: ${g.optString("deadline")}\nHabits: ${g.getJSONArray("habits").objects().joinToString { it.getString("name") }}"); button("Remove goal") { AlertDialog.Builder(this).setMessage("Remove this goal? Previous journal entries remain.").setNegativeButton("Cancel",null).setPositiveButton("Remove") { _,_ -> val a = store.goals; for(i in 0 until a.length()) if(a.getJSONObject(i).getString("id")==g.getString("id")) { a.remove(i); break }; persist(); show("Goals") }.show() } }
        label("Add a goal",20); val title = field("Goal"); val why = field("Why it matters"); val deadline = field("Deadline (YYYY-MM-DD, optional)"); val habits = field("Daily habits, comma separated")
        button("Add goal") { if(title.text.isBlank()) { notice("Enter a goal"); return@button }; val d = deadline.text.toString().trim(); if(d.isNotEmpty() && runCatching { LocalDate.parse(d) }.isFailure) { notice("Use YYYY-MM-DD for the deadline"); return@button }; val h = JSONArray(); habits.text.toString().split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { h.put(JSONObject().put("id",UUID.randomUUID().toString()).put("name",it)) }; store.goals.put(JSONObject().put("id",UUID.randomUUID().toString()).put("title",title.text.toString().trim()).put("why",why.text.toString()).put("deadline",d).put("habits",h)); if(persist()) show("Goals") }
        button("Export journal backup") { val intent = android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT).apply { addCategory(android.content.Intent.CATEGORY_OPENABLE); type = "application/json"; putExtra(android.content.Intent.EXTRA_TITLE,"daybook-backup.json") }; startActivityForResult(intent,100) }
    }
    override fun onActivityResult(requestCode: Int,resultCode: Int,data: android.content.Intent?) { super.onActivityResult(requestCode,resultCode,data); if(requestCode==100 && resultCode==RESULT_OK) data?.data?.let { uri -> try { contentResolver.openOutputStream(uri)!!.use { it.write(store.data.toString(2).toByteArray()) }; notice("Backup exported") } catch(e:Exception) { notice("Export failed") } } }
    private fun progress() {
        label("Progress",24); val now = LocalDate.now(); var d = now; if(!store.entries.has(d.toString())) d=d.minusDays(1); var streak=0; while(store.entries.has(d.toString())) { streak++; d=d.minusDays(1) }; label("$streak day streak",22)
        val days=(6 downTo 0).map { now.minusDays(it.toLong()) }; label("${days.count { store.entries.has(it.toString()) }}/7 days journaled"); for(g in store.goals.objects()) for(h in g.getJSONArray("habits").objects()) { val id=h.getString("id"); label(h.getString("name")+"\n"+days.joinToString("  ") { day -> val a=store.entries.optJSONObject(day.toString())?.optJSONArray("done"); if(a==null) "–" else if((0 until a.length()).any { a.optString(it)==id }) "✓" else "○" }) }; label("Mood / energy — last 14 days",20); for(i in 13 downTo 0) { val day=now.minusDays(i.toLong()).toString(); store.entries.optJSONObject(day)?.let { label("$day   ${it.optInt("mood")}/5   ${it.optInt("energy")}/5") } }; button("Generate weekly review") { if(!busy) { if(days.none { store.entries.has(it.toString()) }) notice("Write an entry first") else review(now,true) } }; store.data.optJSONObject("weekly")?.let { displayCoach(it) }
    }
    private fun history() { label("History",24); val keys=store.entries.keys().asSequence().toList().sortedDescending(); if(keys.isEmpty()) label("No entries yet"); for(key in keys) { val e=store.entries.getJSONObject(key); label(key,20); label(e.optString("text")); label("Mood ${e.optInt("mood")}/5 · Energy ${e.optInt("energy")}/5"); e.optJSONObject("coach")?.let { displayCoach(it) }; button("Open $key") { date=LocalDate.parse(key); show("Today") } } }
    private fun displayCoach(c: JSONObject) { label("AI reflection",22); label(c.optString("summary")); for((key,title) in listOf("wins" to "What worked","gaps" to "What to improve","tomorrow" to "Next steps — first is priority")) { label(title,18); val a=c.optJSONArray(key) ?: JSONArray(); for(i in 0 until a.length()) label("• ${a.optString(i)}") }; label(c.optString("motivation")) }
    private fun review(day: LocalDate, weekly: Boolean) { busy=true; notice("Generating AI review…"); val snapshot=JSONObject(store.data.toString()); Thread { val result=runCatching { Coach.ask(snapshot,day,weekly) }; runOnUiThread { busy=false; result.onSuccess { c -> if(weekly) store.data.put("weekly",c) else store.entries.optJSONObject(day.toString())?.put("coach",c); persist(); if(!isFinishing && !isDestroyed) show(page) }.onFailure { notice(it.message ?: "AI request failed") } } }.start() }
}
