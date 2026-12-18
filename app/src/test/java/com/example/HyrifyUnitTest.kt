package com.example

import com.example.creative.AlightMotionXmlExporter
import com.example.creative.BeatAnalyzer
import com.example.creative.GuitarChordHelper
import com.example.data.local.PlaylistCodec
import com.example.data.network.LrcParser
import com.example.data.repository.AnalyticsCalculator
import com.example.data.repository.parseDurationMs
import com.example.domain.model.AnalyticsPeriod
import com.example.domain.model.BeatMarker
import com.example.domain.model.BeatProject
import com.example.domain.model.BeatSensitivity
import com.example.domain.model.ListeningEvent
import com.example.domain.model.Track
import com.example.ui.screens.PasswordValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HyrifyUnitTest {

    @Test
    fun `lrc parser parses timestamps and tracks active line accurately`() {
        val synced = """
            [00:05.00]Baris pertama
            [00:12.50]Baris kedua
            [00:20.00]Baris ketiga
        """.trimIndent()
        val doc = LrcParser.parse("t1", "Judul", "Artis", synced, null)
        assertTrue(doc.isSynced)
        assertEquals(3, doc.lines.size)
        assertEquals(5000L, doc.lines[0].startTimeMs)
        assertEquals(12500L, doc.lines[1].startTimeMs)
        assertEquals(-1, LrcParser.activeLineIndex(doc.lines, 2000L))
        assertEquals(0, LrcParser.activeLineIndex(doc.lines, 6000L))
        assertEquals(1, LrcParser.activeLineIndex(doc.lines, 14000L))
        assertEquals(2, LrcParser.activeLineIndex(doc.lines, 25000L))
    }

    @Test
    fun `password validation enforces minimum 8 characters`() {
        assertFalse(PasswordValidation.hasMinLength(""))
        assertFalse(PasswordValidation.hasMinLength("1234567"))
        assertTrue(PasswordValidation.hasMinLength("12345678"))
        assertTrue(PasswordValidation.hasMinLength("hyrify_secure_pass"))
    }

    @Test
    fun `playlist codec exports and parses csv and m3u`() {
        val tracks = listOf(
            Track(id = "1", title = "Lagu Satu", artistName = "Artis A", albumTitle = "Album X", durationMs = 180000L),
            Track(id = "2", title = "Lagu Dua", artistName = "Artis B", albumTitle = "Album Y", durationMs = 210000L)
        )
        val csv = PlaylistCodec.exportToCsv("Favorit", tracks)
        val parsedCsv = PlaylistCodec.parseImportQueries(csv)
        assertEquals(2, parsedCsv.size)
        assertEquals("Lagu Satu", parsedCsv[0].first)
        assertEquals("Artis A", parsedCsv[0].second)

        val m3u = PlaylistCodec.exportToM3u("Favorit", tracks)
        val parsedM3u = PlaylistCodec.parseImportQueries(m3u)
        assertEquals(2, parsedM3u.size)
        assertEquals("Lagu Dua", parsedM3u[1].first)
    }

    @Test
    fun `analytics calculator computes streak and 100 day milestone`() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 1_760_000_000_000L
        val events = (0 until 100).map { offset ->
            ListeningEvent(
                id = offset.toLong(),
                trackId = "t_${offset % 5}",
                trackTitle = "Track ${offset % 5}",
                artistId = "a_1",
                artistName = "Hyrify Artist",
                genre = "Indie",
                durationListenedMs = 120_000L,
                completed = true,
                playedAtEpochMs = now - offset * dayMs
            )
        }
        val summary = AnalyticsCalculator.summarize(events, AnalyticsPeriod.ALL, now)
        assertEquals(100, summary.totalPlays)
        assertEquals(200, summary.totalMinutes)
        assertEquals(100, summary.streak.currentDays)
        assertTrue(summary.streak.milestone100Reached)
    }

    @Test
    fun `beat analyzer detects periodic energy peaks and alight motion xml exports cleanly`() {
        // Generate synthetic 120 BPM peaks (every 500ms) across 4 seconds
        val energies = (0..200).map { idx ->
            val ts = idx * 20L
            val isBeat = ts % 500L == 0L && ts > 0L
            ts to if (isBeat) 0.95f else 0.12f
        }
        val result = BeatAnalyzer.detectOnsetsFromEnergy(energies, 4000L, BeatSensitivity.MEDIUM)
        assertTrue("Expected detected beats >= 4, got ${result.markers.size}", result.markers.size >= 4)
        assertTrue("Expected BPM around 120, got ${result.estimatedBpm}", result.estimatedBpm in 105..135)

        val project = BeatProject(
            trackTitle = "Demo & Test",
            cropStartMs = 0L,
            cropEndMs = 4000L,
            estimatedBpm = 120,
            markers = listOf(BeatMarker("m1", 500L, "Drop", 1.0f, true))
        )
        val xml = AlightMotionXmlExporter.toAlightMotionXml(project)
        assertTrue(xml.contains("<scene "))
        assertTrue(xml.contains("title=\"Demo &amp; Test\""))
        assertTrue(xml.contains("<bookmark t=\"500\""))
        assertTrue(xml.contains("bpm=\"120\""))

        val csv = AlightMotionXmlExporter.toCsv(project)
        assertTrue(csv.contains("500,500,\"Drop\""))
    }

    @Test
    fun `guitar chord helper transposes chords and parses duration formats`() {
        assertEquals("D", GuitarChordHelper.transposeChord("C", 2))
        assertEquals("F#m", GuitarChordHelper.transposeChord("Em", 2))
        assertEquals("G/B", GuitarChordHelper.transposeChord("F/A", 2))
        assertEquals("C", GuitarChordHelper.transposeChord("C#", -1))

        val chords = GuitarChordHelper.extractChordsFromLyrics("[Am]Sunyi di [F]malam [C]ini [G]bersama")
        assertEquals(listOf("Am", "F", "C", "G"), chords)

        assertEquals(204_000L, parseDurationMs("3:24"))
        assertEquals(3_665_000L, parseDurationMs("1:01:05"))
        assertEquals(180_000L, parseDurationMs("180"))
    }
}
