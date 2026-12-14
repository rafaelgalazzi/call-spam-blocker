package com.callspamblocker.app.ui

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import com.callspamblocker.app.BlockerApplication
import com.callspamblocker.app.R
import com.callspamblocker.app.data.Rejection
import java.text.DateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date

class MainActivity : Activity() {
    private val app get() = application as BlockerApplication
    private val roles get() = getSystemService(RoleManager::class.java)
    private lateinit var status: TextView
    private lateinit var toggle: Button
    private lateinit var today: TextView
    private lateinit var historyMessage: TextView
    private lateinit var clear: Button
    private val adapter = HistoryAdapter()
    private var historyRows = emptyList<Rejection>()
    private var page = 0
    private lateinit var pager: LinearLayout
    private lateinit var previous: Button
    private lateinit var next: Button
    private lateinit var pageLabel: TextView
    private var enabled = false
    private var busy = false
    private var resumed = false
    private var pendingEnable = false
    private var refreshGeneration = 0
    private val historyListener: () -> Unit = { refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page = savedInstanceState?.getInt("historyPage") ?: 0
        pendingEnable = savedInstanceState?.getBoolean("pendingEnable") ?: false
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(getColor(R.color.background))
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        } else {
            @Suppress("DEPRECATION")
            root.setOnApplyWindowInsetsListener { view, insets ->
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
                insets
            }
        }
        val list = ListView(this).apply {
            id = R.id.history_list
            divider = null
            clipToPadding = false
            setPadding(dp(16), 0, dp(16), dp(16))
        }
        val header = column()
        header.addView(label(R.string.app_name, 28f, bold = true).apply { setPadding(0, dp(20), 0, dp(8)) })
        header.addView(label(R.string.tagline, 16f).apply { setPadding(0, 0, 0, dp(20)) })
        header.addView(card().apply {
            status = label(R.string.status_loading, 21f, bold = true)
            status.id = R.id.filter_status
            addView(status)
            addView(label(R.string.status_detail))
            toggle = action(R.string.enable) { toggleProtection() }.apply {
                id = R.id.filter_toggle
                isEnabled = false
            }
            addView(toggle)
        })
        header.addView(card().apply {
            addView(label(R.string.hidden_title, 18f, bold = true).apply { setTextColor(getColor(R.color.warning)) })
            addView(label(R.string.hidden_summary))
            addView(action(R.string.open_call_settings) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(R.string.hidden_title)
                    .setMessage(R.string.hidden_detail)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.open_call_settings) { _, _ -> openCallSettings() }
                    .show()
            })
        })
        header.addView(action(R.string.how_it_works) {
            AlertDialog.Builder(this)
                .setTitle(R.string.background_title)
                .setMessage(R.string.background_detail)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        })
        header.addView(label(R.string.privacy, 13f))
        header.addView(label(R.string.history_title, 22f, bold = true))
        today = label(R.string.status_loading)
        header.addView(today)
        header.addView(label(R.string.history_detail, 13f))
        header.addView(action(R.string.refresh) { refresh() })
        clear = action(R.string.clear_history) {
            AlertDialog.Builder(this)
                .setTitle(R.string.clear_history)
                .setMessage(R.string.clear_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete) { _, _ -> mutateHistory { app.history.clear() } }
                .show()
        }.apply { isEnabled = false }
        header.addView(clear)
        historyMessage = label(R.string.empty_history).apply { visibility = View.GONE }
        header.addView(historyMessage)
        list.addHeaderView(header, null, false)
        pager = LinearLayout(this).apply {
            gravity = android.view.Gravity.CENTER_VERTICAL
            visibility = View.GONE
        }
        fun navigate(delta: Int) {
            showPage(page + delta)
            list.setSelection(list.headerViewsCount)
        }
        previous = action(R.string.previous_page) { navigate(-1) }
        next = action(R.string.next_page) { navigate(1) }
        pageLabel = label(R.string.status_loading, 14f).apply {
            gravity = android.view.Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        for (control in listOf(previous, pageLabel, next)) {
            pager.addView(control, LinearLayout.LayoutParams(0, -2, 1f))
        }
        list.addFooterView(pager, null, false)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            adapter.entries.getOrNull(position - list.headerViewsCount)?.let(::showEntry)
        }
        root.addView(list, LinearLayout.LayoutParams(-1, -1))
        setContentView(root)
        root.requestApplyInsets()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        app.historyListeners.add(historyListener)
        refresh()
    }

    override fun onPause() {
        resumed = false
        app.historyListeners.remove(historyListener)
        refreshGeneration++
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("historyPage", page)
        outState.putBoolean("pendingEnable", pendingEnable)
        super.onSaveInstanceState(outState)
    }

    private fun roleAvailable() = roles?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true
    private fun roleHeld() = roles?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true

    private fun renderStatus() {
        val available = roleAvailable()
        val held = roleHeld()
        status.setText(when {
            !available -> R.string.status_unsupported
            !held -> R.string.status_setup
            enabled -> R.string.status_enabled
            else -> R.string.status_paused
        })
        status.setTextColor(getColor(if (enabled && held) R.color.accent else R.color.text))
        toggle.setText(if (enabled && held) R.string.pause else R.string.enable)
        toggle.isEnabled = available && !busy
    }

    private fun showPage(requested: Int) {
        val size = 10
        val last = (historyRows.size - 1).coerceAtLeast(0) / size
        page = requested.coerceIn(0, last)
        val start = page * size
        adapter.entries = historyRows.subList(start, minOf(start + size, historyRows.size))
        previous.isEnabled = page > 0
        next.isEnabled = page < last
        pageLabel.text = getString(R.string.history_page, page + 1, last + 1)
        pager.visibility = if (last > 0) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    private fun refresh() {
        val generation = ++refreshGeneration
        app.storageExecutor.execute {
            val setting = runCatching { app.settings.isEnabled() }
            runOnUiThread {
                if (resumed && generation == refreshGeneration) {
                    enabled = setting.getOrDefault(false)
                    renderStatus()
                }
            }
            val history = runCatching { app.history.recent() }
            runOnUiThread {
                if (!resumed || generation != refreshGeneration) return@runOnUiThread
                historyRows = history.getOrDefault(emptyList())
                showPage(page)
                clear.isEnabled = adapter.entries.isNotEmpty()
                val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val end = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val count = historyRows.count { it.observedAt >= start && it.observedAt < end }
                today.text = if (history.isSuccess) resources.getQuantityString(R.plurals.today_count, count, count) else "—"
                historyMessage.visibility = if (adapter.entries.isEmpty()) View.VISIBLE else View.GONE
                historyMessage.setText(if (history.isFailure) R.string.history_error else R.string.empty_history)
            }
        }
    }

    private fun toggleProtection() {
        if (busy) return
        if (enabled && roleHeld()) {
            saveEnabled(false)
        } else {
            AlertDialog.Builder(this)
                .setTitle(R.string.activate_title)
                .setMessage(R.string.activate_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.continue_action) { _, _ ->
                    if (roleHeld()) saveEnabled(true) else requestRole()
                }.show()
        }
    }

    @Suppress("DEPRECATION")
    private fun requestRole() {
        if (!roleAvailable()) { renderStatus(); return }
        pendingEnable = true
        try {
            startActivityForResult(roles!!.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), ROLE_REQUEST)
        } catch (_: ActivityNotFoundException) {
            pendingEnable = false
            toast(R.string.role_failed)
        }
    }

    @Deprecated("Uses the framework Activity result API to avoid an additional UI dependency")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != ROLE_REQUEST) return
        val requested = pendingEnable
        pendingEnable = false
        if (requested && roleHeld()) saveEnabled(true) else {
            toast(R.string.role_failed)
            refresh()
        }
    }

    private fun saveEnabled(value: Boolean) {
        busy = true
        renderStatus()
        app.storageExecutor.execute {
            val saved = runCatching { app.settings.setEnabled(value) }.getOrDefault(false)
            runOnUiThread {
                busy = false
                if (isDestroyed) return@runOnUiThread
                if (!saved) toast(R.string.operation_failed)
                refresh()
            }
        }
    }

    private fun mutateHistory(mutation: () -> Unit) {
        app.storageExecutor.execute {
            val result = runCatching(mutation)
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                if (result.isFailure) toast(R.string.operation_failed)
                refresh()
            }
        }
    }

    private fun showEntry(entry: Rejection) {
        AlertDialog.Builder(this)
            .setTitle(entry.number.ifBlank { getString(R.string.unknown_number) })
            .setItems(arrayOf(getString(R.string.add_contact), getString(R.string.delete))) { _, which ->
                if (which == 0) addContact(entry.number) else mutateHistory { app.history.delete(entry.id) }
            }.setNegativeButton(R.string.cancel, null).show()
    }

    private fun addContact(number: String) {
        if (number.isBlank()) return
        try {
            startActivity(Intent(Intent.ACTION_INSERT).apply {
                type = ContactsContract.Contacts.CONTENT_TYPE
                putExtra(ContactsContract.Intents.Insert.PHONE, number)
            })
        } catch (_: ActivityNotFoundException) { toast(R.string.contact_unavailable) }
    }

    private fun openCallSettings() {
        try {
            startActivity(Intent(TelecomManager.ACTION_SHOW_CALL_SETTINGS))
        } catch (_: ActivityNotFoundException) { toast(R.string.settings_unavailable) }
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    private fun card() = column().apply {
        background = GradientDrawable().apply {
            setColor(getColor(R.color.surface))
            cornerRadius = dp(16).toFloat()
        }
        setPadding(dp(16), dp(12), dp(16), dp(12))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) }
    }

    private fun label(text: Int, size: Float = 15f, bold: Boolean = false) = TextView(this).apply {
        setText(text)
        textSize = size
        setTextColor(getColor(if (bold) R.color.text else R.color.muted))
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(6), 0, dp(6))
    }

    private fun action(text: Int, clicked: () -> Unit) = Button(this).apply {
        setText(text)
        isAllCaps = false
        minHeight = dp(48)
        layoutParams = LinearLayout.LayoutParams(-1, -2)
        setOnClickListener { clicked() }
    }

    private inner class HistoryAdapter : BaseAdapter() {
        var entries: List<Rejection> = emptyList()
        override fun getCount() = entries.size
        override fun getItem(position: Int) = entries[position]
        override fun getItemId(position: Int) = entries[position].id
        override fun hasStableIds() = true
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = (convertView as? LinearLayout) ?: column().apply {
                setPadding(dp(12), dp(12), dp(12), dp(12))
                minimumHeight = dp(72)
                addView(label(R.string.unknown_number, 18f, bold = true))
                addView(label(R.string.not_in_contacts, 13f))
            }
            val entry = entries[position]
            val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(entry.observedAt))
            (row.getChildAt(0) as TextView).text = entry.number
            (row.getChildAt(1) as TextView).text = getString(R.string.history_row_detail, date)
            row.contentDescription = getString(R.string.row_description, entry.number, date)
            return row
        }
    }

    companion object { private const val ROLE_REQUEST = 100 }
}
