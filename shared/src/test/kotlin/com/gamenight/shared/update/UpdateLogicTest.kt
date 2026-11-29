package com.gamenight.shared.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UpdateLogicTest {
    private val manifest = """{
        "tv": {"versionCode":3,"versionName":"0.3.0","apkUrl":"https://x/gamenight-tv.apk","sha256":"ABCDEF","notes":"Nuevo"},
        "mobile": {"versionCode":4,"versionName":"0.4.0","apkUrl":"https://x/gamenight-mobile.apk"}
    }"""

    @Test fun readsTheEntryOfEachApp() {
        assertEquals(UpdateInfo(3, "0.3.0", "https://x/gamenight-tv.apk", "abcdef", "Nuevo"), parseUpdateManifest(manifest, UpdateApp.TV))
        assertEquals(UpdateInfo(4, "0.4.0", "https://x/gamenight-mobile.apk", null, null), parseUpdateManifest(manifest, UpdateApp.MOBILE))
    }

    @Test fun rejectsIncompleteBrokenOrMissingEntries() {
        assertNull(parseUpdateManifest("""{"tv":{"versionCode":3,"versionName":"0.3.0"}}""", UpdateApp.TV))
        assertNull(parseUpdateManifest("""{"tv":{"versionCode":0,"versionName":"x","apkUrl":"https://a/b.apk"}}""", UpdateApp.TV))
        assertNull(parseUpdateManifest("""{"mobile":{"versionCode":3,"versionName":"0.3.0","apkUrl":"https://a/b.apk"}}""", UpdateApp.TV))
        assertNull(parseUpdateManifest("<html>no es json</html>", UpdateApp.TV))
        assertNull(parseUpdateManifest("", UpdateApp.TV))
    }

    @Test fun refusesNonHttpApkUrls() =
        assertNull(parseUpdateManifest("""{"tv":{"versionCode":3,"versionName":"0.3.0","apkUrl":"file:///sdcard/app.apk"}}""", UpdateApp.TV))

    @Test fun offersOnlyStrictlyNewerVersions() {
        val newer = UpdateInfo(3, "0.3.0", "https://a/b.apk", null, null)
        assertEquals(UpdateStatus.Available(newer), decideUpdate(currentCode = 2, remote = newer))
        assertEquals(UpdateStatus.UpToDate, decideUpdate(currentCode = 3, remote = newer))
        assertEquals(UpdateStatus.Failed, decideUpdate(currentCode = 2, remote = null))
    }

    @Test fun checksumMustMatchWhenGiven() {
        val hex = sha256Hex("hola".toByteArray())
        assertEquals("b221d9dbb083a7f33428d7c2a3c3198ae925614d70210e28716ccaa7cd4ddb79", hex)
        assertTrue(checksumMatches("B221D9DBB083A7F33428D7C2A3C3198AE925614D70210E28716CCAA7CD4DDB79", hex))
        assertFalse(checksumMatches("0000", hex))
        assertTrue(checksumMatches(null, hex))
    }

    @Test fun checksAgainEvery12Hours() {
        assertTrue(shouldCheckForUpdate(0, 1_000))
        assertFalse(shouldCheckForUpdate(1_000, 1_000 + UPDATE_INTERVAL_MS - 1))
        assertTrue(shouldCheckForUpdate(1_000, 1_000 + UPDATE_INTERVAL_MS))
        assertTrue(shouldCheckForUpdate(5_000, 1_000)) // reloj retrocedió
    }
}
