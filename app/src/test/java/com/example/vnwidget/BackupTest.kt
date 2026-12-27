package com.example.vnwidget

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupTest {
    private val fast = 1_000
    private val gio = Events.Ev(1L, "Gi\u1ED7 \u00F4ng n\u1ED9i", 15, 3, lunar = true)
    private val birthday = Events.Ev(2L, "Sinh nh\u1EADt", 29, 2, lunar = false)

    private fun expect(kind: BackupException.Kind, block: () -> Unit) {
        try {
            block()
        } catch (e: BackupException) {
            assertEquals(kind, e.kind)
            return
        }
        fail("Expected $kind")
    }

    @Test
    fun crypto_roundTripAndFreshSalt() {
        val plain = "xin ch\u00E0o".toByteArray()
        val a = BackupCrypto.encrypt(plain, "matkhau123", fast)
        val b = BackupCrypto.encrypt(plain, "matkhau123", fast)
        assertArrayEquals(plain, BackupCrypto.decrypt(a, "matkhau123"))
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun crypto_defaultStrengthRoundTrip() {
        val data = BackupCrypto.encrypt(byteArrayOf(1, 2, 3), "matkhau123")
        assertArrayEquals(byteArrayOf(1, 2, 3), BackupCrypto.decrypt(data, "matkhau123"))
    }

    @Test
    fun crypto_acceptsComposedAndDecomposedVietnamesePassword() {
        val data = BackupCrypto.encrypt(byteArrayOf(7), "m\u1EADtkh\u1EA9u", fast)
        assertArrayEquals(byteArrayOf(7), BackupCrypto.decrypt(data, "ma\u0323\u0302tkha\u0302\u0309u"))
    }

    @Test
    fun crypto_rejectsWrongPasswordAndTampering() {
        val data = BackupCrypto.encrypt("secret".toByteArray(), "matkhau123", fast)
        expect(BackupException.Kind.WRONG_PASSWORD) { BackupCrypto.decrypt(data, "matkhau124") }
        for (i in listOf(12, 30, data.size - 1)) {
            val bad = data.copyOf()
            bad[i] = (bad[i].toInt() xor 1).toByte()
            expect(BackupException.Kind.WRONG_PASSWORD) { BackupCrypto.decrypt(bad, "matkhau123") }
        }
    }

    @Test
    fun crypto_rejectsForeignTruncatedAndNewerFiles() {
        val data = BackupCrypto.encrypt("secret".toByteArray(), "matkhau123", fast)
        expect(BackupException.Kind.NOT_A_BACKUP) { BackupCrypto.decrypt(ByteArray(0), "x") }
        expect(BackupException.Kind.NOT_A_BACKUP) { BackupCrypto.decrypt("%PDF-1.7 something else".toByteArray(), "x") }
        expect(BackupException.Kind.NOT_A_BACKUP) { BackupCrypto.decrypt(data.copyOf(40), "matkhau123") }
        val newer = data.copyOf().also { it[5] = 2 }
        expect(BackupException.Kind.NEWER_VERSION) { BackupCrypto.decrypt(newer, "matkhau123") }
        // An absurd iteration count must not hang the app
        val slow = data.copyOf().also { it[6] = 0x7F }
        expect(BackupException.Kind.NOT_A_BACKUP) { BackupCrypto.decrypt(slow, "matkhau123") }
    }

    @Test
    fun json_roundTripKeepsEventsAndWhitelistedSettingsOnly() {
        val prefs = mapOf(
            "rem_on" to true,
            "rem_hour" to 6,
            "owner_year" to 1990,
            "col_bg1" to "#FFFFFF",
            "lat" to "10.7",
            "lon" to "106.6",
            "name" to "Nh\u00E0",
            "wjson" to "{}",
            "auto_gps" to true
        )
        val json = Backup.toJson(listOf(gio, birthday), prefs, 123L, "1.3.0")
        assertFalse(json.contains("106.6"))
        val out = Backup.fromJson(json)
        assertEquals(listOf(gio.name, birthday.name), out.events.map { it.name })
        assertEquals(listOf(true, false), out.events.map { it.lunar })
        assertEquals(123L, out.createdAt)
        assertEquals("1.3.0", out.appVersion)
        assertEquals(
            mapOf<String, Any>("rem_on" to true, "rem_hour" to 6, "owner_year" to 1990, "col_bg1" to "#FFFFFF"),
            out.settings
        )
    }

    @Test
    fun json_dropsInvalidValues() {
        val raw = """{"app":"nhat-thoi","schema":1,"createdAt":1,"events":[
            {"id":1,"name":"ok","d":30,"m":2,"lunar":true},
            {"id":2,"name":"bad day","d":30,"m":2,"lunar":false},
            {"id":3,"name":" ","d":1,"m":1,"lunar":true},
            {"id":4,"name":"bad month","d":1,"m":13,"lunar":true}],
            "settings":{"rem_hour":99,"rem_on":"yes","acc":3,"lat":"1"}}"""
        val out = Backup.fromJson(raw)
        assertEquals(listOf("ok"), out.events.map { it.name })
        assertEquals(mapOf<String, Any>("acc" to 3), out.settings)
    }

    @Test
    fun json_rejectsForeignAndNewerContent() {
        expect(BackupException.Kind.BAD_CONTENT) { Backup.fromJson("not json") }
        expect(BackupException.Kind.BAD_CONTENT) { Backup.fromJson("""{"app":"other","schema":1,"events":[]}""") }
        expect(BackupException.Kind.BAD_CONTENT) { Backup.fromJson("""{"app":"nhat-thoi","schema":1}""") }
        expect(BackupException.Kind.NEWER_VERSION) {
            Backup.fromJson("""{"app":"nhat-thoi","schema":2,"events":[]}""")
        }
    }

    @Test
    fun merge_skipsDuplicatesAndKeepsIdsUnique() {
        val sameAsGio = Events.Ev(99L, " gi\u1ED7 \u00D4NG n\u1ED9i ", 15, 3, lunar = true)
        val clashingId = Events.Ev(1L, "Gi\u1ED7 b\u00E0 ngo\u1EA1i", 15, 3, lunar = true)
        val incoming = listOf(sameAsGio, clashingId)
        assertEquals(1, Backup.countNew(listOf(gio, birthday), incoming))
        val out = Backup.merge(listOf(gio, birthday), incoming)
        assertEquals(listOf(gio.name, birthday.name, clashingId.name), out.map { it.name })
        assertEquals(3, out.map { it.id }.toSet().size)
        assertEquals(1L, out[0].id)
    }

    @Test
    fun signature_ignoresOrderAndIdsButNotContent() {
        val copy = Events.Ev(50L, gio.name, gio.d, gio.m, gio.lunar)
        assertEquals(Backup.signature(listOf(gio, birthday)), Backup.signature(listOf(birthday, copy)))
        assertNotEquals(Backup.signature(listOf(gio)), Backup.signature(listOf(gio, birthday)))
        assertTrue(Backup.signature(emptyList()).isNotEmpty())
    }
}
