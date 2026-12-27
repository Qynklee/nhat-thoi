package com.example.vnwidget

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupUi(
    private val act: Activity,
    private val ui: Ui,
    private val askPerms: (Array<String>, () -> Unit) -> Unit,
    private val onImported: () -> Unit
) {
    private companion object {
        const val REQ_SAVE = 7301
        const val REQ_OPEN = 7302
        const val MAX_FILE_BYTES = 4 * 1024 * 1024
        const val PERM_NOTIFY = "android.permission.POST_NOTIFICATIONS"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var statusTv: TextView? = null

    fun buildCard(root: LinearLayout) {
        val c = ui.card(root)
        c.addView(ui.tv("Sao L\u01B0u & Kh\u00F4i Ph\u1EE5c", Type.TITLE, Pal.DARK, true))
        c.addView(
            ui.tv(
                "Xu\u1EA5t s\u1EF1 ki\u1EC7n v\u00E0 c\u00E0i \u0111\u1EB7t ra m\u1ED9t file c\u00F3 m\u1EADt kh\u1EA9u, t\u1EF1 g\u1EEDi l\u00EAn Drive, Telegram... Khi c\u00E0i l\u1EA1i app, ch\u1ECDn file \u0111\u00F3 \u0111\u1EC3 kh\u00F4i ph\u1EE5c.",
                Type.CAPTION,
                Pal.SUB
            ),
            ui.params(ui.MATCH, ui.WRAP, top = 2)
        )
        val st = ui.tv("", Type.CAPTION, Pal.SUB, bold = true)
        st.setPadding(ui.dp(Space.MD), ui.dp(Space.SM), ui.dp(Space.MD), ui.dp(Space.SM))
        ui.put(c, st, Space.MD)
        statusTv = st

        val row = ui.row()
        row.addView(
            ui.btn("Xu\u1EA5t file", Pal.INDIGO) { showExportDialog() },
            ui.params(0, ui.WRAP, weight = 1f, right = Space.SM)
        )
        row.addView(
            ui.btn("Nh\u1EADp file", Pal.INDIGO_L, Pal.INDIGO) { pickFile() },
            ui.params(0, ui.WRAP, weight = 1f)
        )
        ui.put(c, row, Space.MD)
        refreshStatus()
    }

    fun refreshStatus() {
        val tv = statusTv ?: return
        val status = Backup.status(act)
        val hasEvents = Events.load(act).isNotEmpty()
        val last = "Sao l\u01B0u l\u1EA7n cu\u1ED1i: ${formatTime(Backup.lastBackupAt(act))}"
        when {
            status == Backup.Status.UP_TO_DATE -> {
                tv.text = "\u2713 $last"
                tv.setTextColor(Pal.GREEN)
                tv.background = ui.rect(Pal.GREEN_L, Radius.SM, Pal.GREEN_B, 1)
            }
            status == Backup.Status.CHANGED -> {
                tv.text = "$last\nS\u1EF1 ki\u1EC7n \u0111\u00E3 thay \u0111\u1ED5i, h\u00E3y xu\u1EA5t file m\u1EDBi."
                tv.setTextColor(Pal.AMBER)
                tv.background = ui.rect(Pal.AMBER_L, Radius.SM, Pal.AMBER_B, 1)
            }
            hasEvents -> {
                tv.text = "Ch\u01B0a sao l\u01B0u l\u1EA7n n\u00E0o. G\u1EE1 app s\u1EBD m\u1EA5t c\u00E1c s\u1EF1 ki\u1EC7n \u0111\u00E3 l\u01B0u."
                tv.setTextColor(Pal.AMBER)
                tv.background = ui.rect(Pal.AMBER_L, Radius.SM, Pal.AMBER_B, 1)
            }
            else -> {
                tv.text = "Ch\u01B0a sao l\u01B0u l\u1EA7n n\u00E0o."
                tv.setTextColor(Pal.SUB)
                tv.background = ui.rect(Pal.FIELD, Radius.SM, Pal.BORDER, 1)
            }
        }
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQ_SAVE && requestCode != REQ_OPEN) return
        val uri = data?.data
        if (resultCode != Activity.RESULT_OK || uri == null) return
        if (requestCode == REQ_SAVE) saveTo(uri) else readFrom(uri)
    }

    // ---- Export ----

    private fun showExportDialog() {
        val (dlg, box) = dialog("Xu\u1EA5t file sao l\u01B0u")
        ui.put(
            box,
            ui.tv(
                "\u0110\u1EB7t m\u1EADt kh\u1EA9u cho file, t\u1ED1i thi\u1EC3u ${Backup.MIN_PASSWORD_LEN} k\u00FD t\u1EF1.",
                Type.BODY,
                Pal.BODY
            ),
            Space.SM
        )
        val pass1 = passwordInput("M\u1EADt kh\u1EA9u")
        val pass2 = passwordInput("Nh\u1EADp l\u1EA1i m\u1EADt kh\u1EA9u")
        ui.put(box, pass1, Space.MD)
        ui.put(box, pass2, Space.SM)
        ui.put(box, showPasswordToggle(pass1, pass2), Space.XS)
        val warn = ui.tv(
            "Qu\u00EAn m\u1EADt kh\u1EA9u th\u00EC kh\u00F4ng ai m\u1EDF l\u1EA1i \u0111\u01B0\u1EE3c file n\u00E0y.",
            Type.CAPTION,
            Pal.AMBER,
            bold = true
        )
        warn.background = ui.rect(Pal.AMBER_L, Radius.SM, Pal.AMBER_B, 1)
        warn.setPadding(ui.dp(Space.MD), ui.dp(Space.SM), ui.dp(Space.MD), ui.dp(Space.SM))
        ui.put(box, warn, Space.XS)
        val err = errorLine(box)

        val buttons = ArrayList<Button>()
        fun start(btn: Button, deliver: (String) -> Unit) {
            val pw = pass1.text.toString()
            when {
                BackupCrypto.normalizePassword(pw).length < Backup.MIN_PASSWORD_LEN -> {
                    showError(err, "M\u1EADt kh\u1EA9u c\u1EA7n \u00EDt nh\u1EA5t ${Backup.MIN_PASSWORD_LEN} k\u00FD t\u1EF1.")
                    return
                }
                pw != pass2.text.toString() -> {
                    showError(err, "Hai l\u1EA7n nh\u1EADp m\u1EADt kh\u1EA9u ch\u01B0a gi\u1ED1ng nhau.")
                    return
                }
            }
            err.visibility = View.GONE
            val label = btn.text
            setBusy(buttons, btn, "\u0110ang m\u00E3 h\u00F3a...")
            val app = act.applicationContext
            background({ Backup.createFile(app, pw) }) { result ->
                buttons.forEach { it.isEnabled = true }
                btn.text = label
                val name = result.getOrNull()
                if (name == null) {
                    showError(err, "Kh\u00F4ng t\u1EA1o \u0111\u01B0\u1EE3c file sao l\u01B0u. H\u00E3y ki\u1EC3m tra b\u1ED9 nh\u1EDB m\u00E1y r\u1ED3i th\u1EED l\u1EA1i.")
                } else {
                    dlg.dismiss()
                    deliver(name)
                }
            }
        }

        lateinit var shareBtn: Button
        lateinit var saveBtn: Button
        shareBtn = ui.btn("Chia s\u1EBB qua \u1EE9ng d\u1EE5ng kh\u00E1c", Pal.INDIGO) { start(shareBtn) { share(it) } }
        saveBtn = ui.btn("L\u01B0u v\u00E0o m\u00E1y", Pal.INDIGO_L, Pal.INDIGO) { start(saveBtn) { chooseSaveLocation(it) } }
        buttons.add(shareBtn)
        buttons.add(saveBtn)
        ui.put(box, shareBtn, Space.MD)
        ui.put(box, saveBtn, Space.SM)
        ui.put(box, ui.btn("H\u1EE7y", Pal.FIELD, Pal.SUB) { dlg.dismiss() }, Space.SM)
        show(dlg)
    }

    private fun share(name: String) {
        val uri = BackupFileProvider.uriFor(act, name)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = BackupFileProvider.MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, name)
            clipData = ClipData.newRawUri(name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // The system fills in the chosen app, so this one has to stay mutable
        val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val picked = PendingIntent.getBroadcast(
            act,
            REQ_SAVE,
            Intent(act, BackupShareReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or mutable
        )
        try {
            act.startActivity(Intent.createChooser(send, "G\u1EEDi file sao l\u01B0u", picked.intentSender))
        } catch (_: ActivityNotFoundException) {
            ui.toast("Kh\u00F4ng m\u1EDF \u0111\u01B0\u1EE3c b\u1EA3ng chia s\u1EBB")
        }
    }

    @Suppress("DEPRECATION")
    private fun chooseSaveLocation(name: String) {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(BackupFileProvider.MIME)
            .putExtra(Intent.EXTRA_TITLE, name)
        try {
            act.startActivityForResult(intent, REQ_SAVE)
        } catch (_: ActivityNotFoundException) {
            ui.toast("M\u00E1y kh\u00F4ng c\u00F3 tr\u00ECnh qu\u1EA3n l\u00FD file")
        }
    }

    private fun saveTo(uri: Uri) {
        val app = act.applicationContext
        background({
            val src = BackupFileProvider.latest(app) ?: throw IOException("No pending export")
            val out = app.contentResolver.openOutputStream(uri) ?: throw IOException("Cannot open target")
            out.use { o -> src.inputStream().use { it.copyTo(o) } }
            Backup.markDelivered(app)
        }) { result ->
            refreshStatus()
            ui.toast(
                if (result.isSuccess) "\u0110\u00E3 l\u01B0u file sao l\u01B0u" else "L\u01B0u file th\u1EA5t b\u1EA1i, h\u00E3y xu\u1EA5t l\u1EA1i"
            )
        }
    }

    // ---- Import ----

    @Suppress("DEPRECATION")
    private fun pickFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
        try {
            act.startActivityForResult(intent, REQ_OPEN)
        } catch (_: ActivityNotFoundException) {
            ui.toast("M\u00E1y kh\u00F4ng c\u00F3 tr\u00ECnh qu\u1EA3n l\u00FD file")
        }
    }

    private fun readFrom(uri: Uri) {
        val app = act.applicationContext
        background({
            val input = app.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open file")
            val out = ByteArrayOutputStream()
            input.use {
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = it.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > MAX_FILE_BYTES) {
                        throw BackupException(BackupException.Kind.NOT_A_BACKUP)
                    }
                }
            }
            out.toByteArray().also { BackupCrypto.checkHeader(it) }
        }) { result ->
            val data = result.getOrNull()
            if (data != null) {
                showPasswordDialog(data)
            } else {
                showMessage("Kh\u00F4ng m\u1EDF \u0111\u01B0\u1EE3c file", describe(result.exceptionOrNull()))
            }
        }
    }

    private fun showPasswordDialog(data: ByteArray) {
        val (dlg, box) = dialog("Nh\u1EADp m\u1EADt kh\u1EA9u")
        ui.put(
            box,
            ui.tv("Nh\u1EADp m\u1EADt kh\u1EA9u b\u1EA1n \u0111\u00E3 \u0111\u1EB7t khi xu\u1EA5t file n\u00E0y.", Type.BODY, Pal.BODY),
            Space.SM
        )
        val pass = passwordInput("M\u1EADt kh\u1EA9u")
        ui.put(box, pass, Space.MD)
        ui.put(box, showPasswordToggle(pass), Space.XS)
        val err = errorLine(box)
        val buttons = ArrayList<Button>()
        lateinit var openBtn: Button
        openBtn = ui.btn("M\u1EDF file", Pal.INDIGO) {
            val pw = pass.text.toString()
            if (pw.isEmpty()) {
                showError(err, "Vui l\u00F2ng nh\u1EADp m\u1EADt kh\u1EA9u.")
                return@btn
            }
            err.visibility = View.GONE
            setBusy(buttons, openBtn, "\u0110ang m\u1EDF...")
            background({ Backup.open(data, pw) }) { result ->
                openBtn.isEnabled = true
                openBtn.text = "M\u1EDF file"
                val content = result.getOrNull()
                if (content != null) {
                    dlg.dismiss()
                    showPreviewDialog(content)
                } else {
                    showError(err, describe(result.exceptionOrNull()))
                }
            }
        }
        buttons.add(openBtn)
        ui.put(box, cancelRow(dlg, openBtn), Space.LG)
        show(dlg)
    }

    private fun showPreviewDialog(content: Backup.Content) {
        val current = Events.load(act)
        val (dlg, box) = dialog("Kh\u00F4i ph\u1EE5c d\u1EEF li\u1EC7u")
        ui.put(
            box,
            ui.tv(
                "${content.events.size} s\u1EF1 ki\u1EC7n, sao l\u01B0u l\u00FAc ${formatTime(content.createdAt)}",
                Type.BODY,
                Pal.DARK,
                bold = true
            ),
            Space.SM
        )
        if (content.events.isNotEmpty()) {
            val shown = content.events.take(5).joinToString("\n") { ev ->
                "\u2022 ${ev.name} (${ev.d}/${ev.m}${if (ev.lunar) " \u00C2L" else ""})"
            }
            val more = content.events.size - 5
            val list = ui.tv(
                if (more > 0) "$shown\n... v\u00E0 $more s\u1EF1 ki\u1EC7n kh\u00E1c" else shown,
                Type.CAPTION,
                Pal.BODY
            )
            list.background = ui.rect(Pal.FIELD, Radius.MD, Pal.BORDER, 1)
            list.setPadding(ui.dp(Space.MD), ui.dp(Space.MD), ui.dp(Space.MD), ui.dp(Space.MD))
            ui.put(box, list, Space.SM)
        }
        val cb = ui.checkbox("Kh\u00F4i ph\u1EE5c c\u1EA3 c\u00E0i \u0111\u1EB7t (nh\u1EAFc nh\u1EDF, tu\u1ED5i gia ch\u1EE7, widget)", true)
        ui.put(box, cb, Space.SM)
        val err = errorLine(box)

        val buttons = ArrayList<Button>()
        fun start(btn: Button, replace: Boolean) {
            val withSettings = cb.isChecked
            val label = btn.text
            setBusy(buttons, btn, "\u0110ang kh\u00F4i ph\u1EE5c...")
            val app = act.applicationContext
            background({
                if (!Backup.apply(app, content, replace, withSettings)) throw IOException("Commit failed")
            }) { result ->
                if (result.isSuccess) {
                    dlg.dismiss()
                    finishImport()
                } else {
                    buttons.forEach { it.isEnabled = true }
                    btn.text = label
                    showError(err, "Kh\u00F4ng ghi \u0111\u01B0\u1EE3c d\u1EEF li\u1EC7u. H\u00E3y ki\u1EC3m tra b\u1ED9 nh\u1EDB m\u00E1y r\u1ED3i th\u1EED l\u1EA1i.")
                }
            }
        }

        if (current.isEmpty()) {
            lateinit var restoreBtn: Button
            restoreBtn = ui.btn("Kh\u00F4i ph\u1EE5c", Pal.INDIGO) { start(restoreBtn, true) }
            buttons.add(restoreBtn)
            ui.put(box, restoreBtn, Space.MD)
        } else {
            val fresh = Backup.countNew(current, content.events)
            ui.put(
                box,
                ui.tv(
                    "M\u00E1y \u0111ang c\u00F3 ${current.size} s\u1EF1 ki\u1EC7n. G\u1ED9p s\u1EBD th\u00EAm $fresh s\u1EF1 ki\u1EC7n ch\u01B0a c\u00F3. Thay th\u1EBF s\u1EBD x\u00F3a ${current.size} s\u1EF1 ki\u1EC7n hi\u1EC7n t\u1EA1i.",
                    Type.CAPTION,
                    Pal.SUB
                ),
                Space.SM
            )
            lateinit var mergeBtn: Button
            lateinit var replaceBtn: Button
            mergeBtn = ui.btn("G\u1ED9p", Pal.INDIGO) { start(mergeBtn, false) }
            replaceBtn = ui.btn("Thay th\u1EBF", Pal.RED_L, Pal.RED) { start(replaceBtn, true) }
            buttons.add(mergeBtn)
            buttons.add(replaceBtn)
            ui.put(box, mergeBtn, Space.MD)
            ui.put(box, replaceBtn, Space.SM)
        }
        val cancel = ui.btn("H\u1EE7y", Pal.FIELD, Pal.SUB) { dlg.dismiss() }
        buttons.add(cancel)
        ui.put(box, cancel, Space.SM)
        show(dlg)
    }

    private fun finishImport() {
        val prefs = act.getSharedPreferences(Weather.PREFS, 0)
        val needsPermission = Build.VERSION.SDK_INT >= 33 &&
            prefs.getBoolean("rem_on", false) &&
            act.checkSelfPermission(PERM_NOTIFY) != 0
        if (!needsPermission) {
            rescheduleAndReload("\u0110\u00E3 kh\u00F4i ph\u1EE5c d\u1EEF li\u1EC7u")
            return
        }
        // A reinstalled app has lost its notification permission; reminders cannot work without it
        askPerms(arrayOf(PERM_NOTIFY)) {
            if (act.checkSelfPermission(PERM_NOTIFY) == 0) {
                rescheduleAndReload("\u0110\u00E3 kh\u00F4i ph\u1EE5c d\u1EEF li\u1EC7u")
            } else {
                prefs.edit().putBoolean("rem_on", false).apply()
                rescheduleAndReload("\u0110\u00E3 kh\u00F4i ph\u1EE5c. Nh\u1EAFc h\u1EB1ng ng\u00E0y \u0111ang t\u1EAFt v\u00EC ch\u01B0a c\u00F3 quy\u1EC1n th\u00F4ng b\u00E1o.")
            }
        }
    }

    private fun rescheduleAndReload(message: String) {
        val app = act.applicationContext
        Thread {
            try {
                Reminders.schedule(app, forceReset = true)
                Weather.schedule(app, forceReset = true)
                Renderer.updateAll(app, refreshPreviews = true)
            } catch (_: Throwable) {
            }
        }.start()
        ui.toast(message)
        onImported()
    }

    // ---- Helpers ----

    private fun <T> background(work: () -> T, done: (Result<T>) -> Unit) {
        Thread {
            val result = runCatching(work)
            mainHandler.post {
                if (!act.isFinishing && !act.isDestroyed) done(result)
            }
        }.start()
    }

    private fun describe(e: Throwable?): String = when ((e as? BackupException)?.kind) {
        BackupException.Kind.NOT_A_BACKUP -> "\u0110\u00E2y kh\u00F4ng ph\u1EA3i file sao l\u01B0u c\u1EE7a L\u1ECBch Nh\u00E0 M\u00ECnh."
        BackupException.Kind.NEWER_VERSION -> "File n\u00E0y \u0111\u01B0\u1EE3c t\u1EA1o t\u1EEB b\u1EA3n app m\u1EDBi h\u01A1n. H\u00E3y c\u1EADp nh\u1EADt app r\u1ED3i th\u1EED l\u1EA1i."
        BackupException.Kind.WRONG_PASSWORD -> "Sai m\u1EADt kh\u1EA9u, ho\u1EB7c file \u0111\u00E3 b\u1ECB h\u1ECFng. D\u1EEF li\u1EC7u hi\u1EC7n c\u00F3 v\u1EABn gi\u1EEF nguy\u00EAn."
        BackupException.Kind.BAD_CONTENT -> "N\u1ED9i dung file kh\u00F4ng h\u1EE3p l\u1EC7. D\u1EEF li\u1EC7u hi\u1EC7n c\u00F3 v\u1EABn gi\u1EEF nguy\u00EAn."
        null -> "Kh\u00F4ng \u0111\u1ECDc \u0111\u01B0\u1EE3c file. N\u1EBFu file n\u1EB1m tr\u00EAn Drive, h\u00E3y ki\u1EC3m tra m\u1EA1ng r\u1ED3i th\u1EED l\u1EA1i."
    }

    private fun formatTime(ts: Long): String =
        SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.US).format(Date(ts))

    private fun dialog(title: String): Pair<AlertDialog, LinearLayout> {
        val box = ui.dialogContainer()
        ui.put(box, ui.tv(title, Type.TITLE, Pal.DARK, bold = true))
        // Scrolls so the buttons stay reachable above the keyboard on small screens
        val scroll = ScrollView(act).apply {
            isVerticalScrollBarEnabled = false
            addView(box)
        }
        return Pair(AlertDialog.Builder(act).setView(scroll).create(), box)
    }

    private fun show(dlg: AlertDialog) {
        dlg.setCanceledOnTouchOutside(false)
        dlg.show()
        ui.styleDialogWindow(dlg, 0.90f, 400)
    }

    private fun showMessage(title: String, message: String) {
        val (dlg, box) = dialog(title)
        ui.put(box, ui.tv(message, Type.BODY, Pal.BODY), Space.SM)
        ui.put(box, ui.btn("\u0110\u00F3ng", Pal.INDIGO_L, Pal.INDIGO) { dlg.dismiss() }, Space.LG)
        show(dlg)
    }

    private fun cancelRow(dlg: AlertDialog, primary: Button): LinearLayout {
        val row = ui.row()
        row.addView(
            ui.btn("H\u1EE7y", Pal.FIELD, Pal.SUB) { dlg.dismiss() },
            ui.params(0, ui.WRAP, weight = 1f, right = Space.SM)
        )
        row.addView(primary, ui.params(0, ui.WRAP, weight = 1f))
        return row
    }

    private fun passwordInput(hintText: String): EditText = ui.input("", false).apply {
        hint = hintText
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        typeface = Typeface.DEFAULT // password fields switch to monospace otherwise
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
    }

    private fun showPasswordToggle(vararg inputs: EditText): View {
        val cb = ui.checkbox("Hi\u1EC7n m\u1EADt kh\u1EA9u", false)
        cb.setOnCheckedChangeListener { _, checked ->
            val variation = if (checked) {
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            for (e in inputs) {
                val at = e.selectionEnd
                e.inputType = InputType.TYPE_CLASS_TEXT or variation
                e.typeface = Typeface.DEFAULT
                e.setSelection(at.coerceIn(0, e.text.length))
            }
        }
        return cb
    }

    private fun errorLine(box: LinearLayout): TextView {
        val tv = ui.tv("", Type.CAPTION, Pal.RED).apply { visibility = View.GONE }
        ui.put(box, tv, Space.SM)
        return tv
    }

    private fun showError(tv: TextView, message: String) {
        tv.text = message
        tv.visibility = View.VISIBLE
    }

    private fun setBusy(all: List<Button>, active: Button, label: String) {
        all.forEach { it.isEnabled = false }
        active.text = label
    }
}
