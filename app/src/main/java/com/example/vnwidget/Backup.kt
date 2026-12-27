package com.example.vnwidget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupException(val kind: Kind, cause: Throwable? = null) : Exception(kind.name, cause) {
    enum class Kind { NOT_A_BACKUP, NEWER_VERSION, WRONG_PASSWORD, BAD_CONTENT }
}

// File layout: "NTBAK" | format (1) | PBKDF2 iterations (4) | salt (16) | IV (12) | AES-256-GCM output.
// The whole header is authenticated, so a tampered file fails the same way as a wrong password.
object BackupCrypto {
    private val MAGIC = "NTBAK".toByteArray(Charsets.US_ASCII)
    private const val FORMAT = 1
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    private const val DEFAULT_ITERATIONS = 600_000
    private const val MIN_ITERATIONS = 1_000
    private const val MAX_ITERATIONS = 5_000_000
    private val HEADER_LEN = MAGIC.size + 1 + 4 + SALT_LEN + IV_LEN

    fun encrypt(plain: ByteArray, password: String, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        val rnd = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rnd.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rnd.nextBytes(it) }
        val header = ByteBuffer.allocate(HEADER_LEN)
            .put(MAGIC)
            .put(FORMAT.toByte())
            .putInt(iterations)
            .put(salt)
            .put(iv)
            .array()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(header)
        return header + cipher.doFinal(plain)
    }

    fun checkHeader(data: ByteArray) {
        if (data.size < MAGIC.size + 1 || !data.copyOf(MAGIC.size).contentEquals(MAGIC)) {
            throw BackupException(BackupException.Kind.NOT_A_BACKUP)
        }
        if (data[MAGIC.size].toInt() > FORMAT) {
            throw BackupException(BackupException.Kind.NEWER_VERSION)
        }
        if (data[MAGIC.size].toInt() != FORMAT || data.size < HEADER_LEN + TAG_BITS / 8) {
            throw BackupException(BackupException.Kind.NOT_A_BACKUP)
        }
    }

    fun decrypt(data: ByteArray, password: String): ByteArray {
        checkHeader(data)
        val buf = ByteBuffer.wrap(data)
        buf.position(MAGIC.size + 1)
        val iterations = buf.int
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) {
            throw BackupException(BackupException.Kind.NOT_A_BACKUP)
        }
        val salt = ByteArray(SALT_LEN).also { buf.get(it) }
        val iv = ByteArray(IV_LEN).also { buf.get(it) }
        val key = deriveKey(password, salt, iterations)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(data, 0, HEADER_LEN)
            return cipher.doFinal(data, HEADER_LEN, data.size - HEADER_LEN)
        } catch (e: GeneralSecurityException) {
            throw BackupException(BackupException.Kind.WRONG_PASSWORD, e)
        }
    }

    // Vietnamese keyboards may emit composed or decomposed characters for the same password
    fun normalizePassword(raw: String): String = Normalizer.normalize(raw, Normalizer.Form.NFC)

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(normalizePassword(password).toCharArray(), salt, iterations, 256)
        try {
            val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(raw, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}

object Backup {
    const val MIN_PASSWORD_LEN = 8
    private const val SCHEMA = 1
    // Kept from before the app was renamed, so files exported by 1.3.0 still open
    private const val APP_TAG = "nhat-thoi"

    private const val PREF_TS = "backup_ts"
    private const val PREF_SIG = "backup_sig"
    private const val PREF_PENDING_TS = "backup_pending_ts"
    private const val PREF_PENDING_SIG = "backup_pending_sig"

    class Content(
        val events: List<Events.Ev>,
        val settings: Map<String, Any>,
        val createdAt: Long,
        val appVersion: String
    )

    enum class Status { NEVER, CHANGED, UP_TO_DATE }

    // Only these keys leave the device. Location, weather cache and scheduler state are left out on purpose.
    private val INT_KEYS: Map<String, IntRange> = mapOf(
        "owner_year" to 1900..2100,
        "rem_hour" to 5..10,
        "acc" to 0..5,
        "border_style" to 0..3,
        "border_w" to 1..8,
        "border_alpha" to 0..100,
        "border_glow" to 0..100,
        "bgop" to 0..100,
        "foot_alpha" to 0..100,
        "radius" to 0..40,
        "clock_sp" to 22..70,
        "temp_sp" to 16..50,
        "date_sp" to 9..22,
        "scale" to 80..130,
        "fx_alpha" to 20..100,
        "fx_soft" to 0..100,
        "refresh_idx" to 0..100,
        "preview_stage_bg" to 0..2
    )
    private val BOOL_KEYS: Set<String> = setOf(
        "owner_male", "rem_on", "fx_on", "h24", "show_lunar", "show_week", "show_extra"
    )
    private val STRING_KEYS: Set<String> = setOf(
        "col_bg1", "col_bg2", "col_clock", "col_temp", "col_date", "col_foot", "col_border",
        "saved_colors", "preview_kind", "app_clock", "app_weather", "app_calendar"
    )
    private val ALL_KEYS: Set<String> = INT_KEYS.keys + BOOL_KEYS + STRING_KEYS

    private fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(Weather.PREFS, Context.MODE_PRIVATE)

    // ---- Pure logic (unit tested) ----

    private fun cleanSetting(key: String, value: Any?): Any? = when {
        key in INT_KEYS -> (value as? Number)?.toInt()?.takeIf { it in INT_KEYS.getValue(key) }
        key in BOOL_KEYS -> value as? Boolean
        key in STRING_KEYS -> (value as? String)?.takeIf { it.length <= 2_000 }
        else -> null
    }

    fun toJson(
        events: List<Events.Ev>,
        allPrefs: Map<String, *>,
        createdAt: Long,
        appVersion: String
    ): String {
        val settings = JSONObject()
        for (key in ALL_KEYS) {
            cleanSetting(key, allPrefs[key])?.let { settings.put(key, it) }
        }
        return JSONObject()
            .put("app", APP_TAG)
            .put("schema", SCHEMA)
            .put("createdAt", createdAt)
            .put("appVersion", appVersion)
            .put("events", Events.toJson(events))
            .put("settings", settings)
            .toString()
    }

    fun fromJson(raw: String): Content {
        try {
            val root = JSONObject(raw)
            if (root.optString("app") != APP_TAG) {
                throw BackupException(BackupException.Kind.BAD_CONTENT)
            }
            if (root.getInt("schema") > SCHEMA) {
                throw BackupException(BackupException.Kind.NEWER_VERSION)
            }
            val events = Events.fromJson(root.getJSONArray("events"))
                .filter { it.name.isNotBlank() && isValidDate(it.d, it.m, it.lunar) }
            val settings = LinkedHashMap<String, Any>()
            val obj = root.optJSONObject("settings") ?: JSONObject()
            for (key in ALL_KEYS) {
                cleanSetting(key, obj.opt(key))?.let { settings[key] = it }
            }
            return Content(events, settings, root.optLong("createdAt", 0L), root.optString("appVersion"))
        } catch (e: JSONException) {
            throw BackupException(BackupException.Kind.BAD_CONTENT, e)
        }
    }

    private fun isValidDate(d: Int, m: Int, lunar: Boolean): Boolean {
        if (m !in 1..12) return false
        val maxDay = if (lunar) 30 else java.time.Month.of(m).maxLength()
        return d in 1..maxDay
    }

    private fun matchKey(ev: Events.Ev): String {
        val name = Normalizer.normalize(ev.name.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT)
        return "${ev.d}|${ev.m}|${ev.lunar}|$name"
    }

    fun countNew(current: List<Events.Ev>, incoming: List<Events.Ev>): Int {
        val known = current.mapTo(HashSet()) { matchKey(it) }
        return incoming.count { matchKey(it) !in known }
    }

    fun merge(current: List<Events.Ev>, incoming: List<Events.Ev>): List<Events.Ev> {
        val known = current.mapTo(HashSet()) { matchKey(it) }
        return withUniqueIds(current + incoming.filter { matchKey(it) !in known })
    }

    // Deleting an event matches on id, so two events must never share one
    fun withUniqueIds(list: List<Events.Ev>): List<Events.Ev> {
        val used = HashSet<Long>()
        var next = (list.maxOfOrNull { it.id } ?: 0L) + 1L
        return list.map { ev ->
            if (used.add(ev.id)) {
                ev
            } else {
                val fresh = Events.Ev(next++, ev.name, ev.d, ev.m, ev.lunar)
                used.add(fresh.id)
                fresh
            }
        }
    }

    fun signature(events: List<Events.Ev>): String {
        val text = events.map { matchKey(it) }.sorted().joinToString("\n")
        return MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(Locale.ROOT, it) }
    }

    // ---- Device state ----

    // Encrypts the current data into a shareable cache file. Slow (key derivation): call off the main thread.
    fun createFile(c: Context, password: String): String {
        val now = System.currentTimeMillis()
        val events = Events.load(c)
        val json = toJson(events, prefs(c).all, now, AppUpdater.currentVersionName(c))
        val name = BackupFileProvider.write(
            c,
            now,
            BackupCrypto.encrypt(json.toByteArray(Charsets.UTF_8), password)
        )
        prefs(c).edit()
            .putLong(PREF_PENDING_TS, now)
            .putString(PREF_PENDING_SIG, signature(events))
            .apply()
        return name
    }

    // The export only counts once the file has really been handed to another app or saved
    fun markDelivered(c: Context) {
        val p = prefs(c)
        val sig = p.getString(PREF_PENDING_SIG, null) ?: return
        p.edit()
            .putLong(PREF_TS, p.getLong(PREF_PENDING_TS, 0L))
            .putString(PREF_SIG, sig)
            .remove(PREF_PENDING_TS)
            .remove(PREF_PENDING_SIG)
            .apply()
    }

    fun lastBackupAt(c: Context): Long = prefs(c).getLong(PREF_TS, 0L)

    fun status(c: Context): Status {
        val sig = prefs(c).getString(PREF_SIG, null) ?: return Status.NEVER
        return if (sig == signature(Events.load(c))) Status.UP_TO_DATE else Status.CHANGED
    }

    fun open(data: ByteArray, password: String): Content =
        fromJson(String(BackupCrypto.decrypt(data, password), Charsets.UTF_8))

    fun apply(c: Context, content: Content, replaceEvents: Boolean, withSettings: Boolean): Boolean {
        val events = if (replaceEvents) {
            withUniqueIds(content.events)
        } else {
            merge(Events.load(c), content.events)
        }
        val ed = prefs(c).edit()
        ed.putString("events", Events.toJson(events).toString())
        if (withSettings) {
            for (key in ALL_KEYS) {
                when (val v = content.settings[key]) {
                    is Int -> ed.putInt(key, v)
                    is Boolean -> ed.putBoolean(key, v)
                    is String -> ed.putString(key, v)
                    else -> ed.remove(key)
                }
            }
        }
        ed.putLong(PREF_TS, content.createdAt)
        ed.putString(PREF_SIG, signature(content.events))
        return ed.commit()
    }
}

// Told by the system share sheet which app the user picked; not called when the sheet is dismissed
class BackupShareReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.hasExtra(Intent.EXTRA_CHOSEN_COMPONENT)) {
            Backup.markDelivered(context)
        }
    }
}
