package com.oka1da.songsuite.backup

import com.oka1da.songsuite.data.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class BackupArchiveTest {
    @Test fun fullArchivePreservesSettingsContentAndOrdering() {
        val original = Library.fromJson("""{"songs":[{"id":"s","title":"Exercício","readerTranspose":2,"customField":"preservar"}],"playlists":[{"id":"p","songIds":["s"]}]}""")
            .copy(revision = 42, settings = UserSettings(theme = "light", pillOrder = listOf("Favoritas") + UserSettings.DEFAULT_PILLS.filterNot { it == "Favoritas" },
                readerFontSize = 22, readerSpeed = 8, recentSearches = listOf("Teste")),
                customTabs = listOf(CustomTab("b", "B"), CustomTab("a", "A")), favorites = listOf("s"), quickQueue = listOf("s"))
        val (restored, time) = BackupArchive.decode("user-a", BackupArchive.encode("user-a", original, 1234))
        assertEquals(1234L, time)
        assertEquals(original.settings, restored.settings)
        assertEquals(42L, restored.revision)
        assertEquals(listOf("b", "a"), restored.customTabs.map { it.id })
        assertEquals(2, restored.songs.single().json.getInt("readerTranspose"))
        assertEquals("preservar", restored.songs.single().json.getString("customField"))
        assertEquals(original.quickQueue, restored.quickQueue)
        assertEquals(original.favorites, restored.favorites)
        assertEquals(listOf("s"), restored.playlists.single().songIds)
    }
    @Test fun anotherAccountsBackupCannotBeRestored() {
        val archive = BackupArchive.encode("user-a", Library(), 1)
        assertThrows(IllegalArgumentException::class.java) { BackupArchive.decode("user-b", archive) }
    }
    @Test fun futureSchemaIsRejectedInsteadOfSilentlyLosingData() {
        val archive = JSONObject(BackupArchive.encode("a", Library(), 1)).put("schema", 999).toString()
        assertThrows(IllegalArgumentException::class.java) { BackupArchive.decode("a", archive) }
    }
    @Test fun oldLibrariesUseSafeDefaultPreferences() {
        val restored = Library.fromJson("""{"songs":[],"playlists":[]}""")
        assertEquals(UserSettings(), restored.settings)
        assertEquals(0L, restored.revision)
    }
    @Test fun invalidPreferencesCannotHideBuiltInPillsOrBreakReader() {
        val settings = UserSettings.fromJson(JSONObject("""{"theme":"invalid","pillOrder":["Tom","Tom","Início"],"readerFontSize":999,"readerSpeed":-1}"""))
        assertEquals("dark", settings.theme)
        assertEquals("Tom", settings.pillOrder.first())
        assertEquals(UserSettings.DEFAULT_PILLS.toSet(), settings.pillOrder.toSet())
        assertEquals(7, settings.pillOrder.size)
        assertEquals(30, settings.readerFontSize)
        assertEquals(1, settings.readerSpeed)
    }
    @Test fun manualMergeDoesNotReplaceCurrentPreferences() {
        val current = Library(settings = UserSettings(theme = "light"))
        assertEquals("light", current.merge(Library(settings = UserSettings(theme = "dark"))).settings.theme)
    }
    @Test fun homePreferencesAndPillOrderSurviveBackup() {
        val settings = UserSettings(pillOrder = listOf("Todas", "Setlists", "Tom", "Favoritas", "Estilo", "Afinação", "Artista"),
            showRecent = false, recentDefaultCount = 6)
        val (restored, _) = BackupArchive.decode("u", BackupArchive.encode("u", Library(settings = settings), 5))
        assertEquals(settings, restored.settings)
        assertEquals(4, UserSettings.fromJson(JSONObject("""{"recentDefaultCount":99}""")).recentDefaultCount)
    }
    @Test fun oversizedArchivesAreRejectedBeforeUpload() {
        val library = Library.fromJson(org.json.JSONObject().put("songs", org.json.JSONArray().put(
            org.json.JSONObject().put("id", "large").put("content", "x".repeat(BackupArchive.MAX_BYTES))
        )).toString())
        assertThrows(IllegalArgumentException::class.java) { BackupArchive.encode("a", library, 1) }
    }

}
