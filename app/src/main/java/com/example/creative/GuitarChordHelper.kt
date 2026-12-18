package com.example.creative

data class GuitarChordShape(
    val name: String,
    val frets: List<Int>, // 6 strings: E A D G B e (-1 = muted X, 0 = open O, >0 = fret)
    val baseFret: Int = 1
)

object GuitarChordHelper {
    private val sharpScale = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val flatMap = mapOf(
        "Db" to "C#",
        "Eb" to "D#",
        "Fb" to "E",
        "Gb" to "F#",
        "Ab" to "G#",
        "Bb" to "A#",
        "Cb" to "B",
        "E#" to "F",
        "B#" to "C"
    )

    private val chordRegex = Regex("^([A-G][#b]?)(.*)$")
    private val inlineChordRegex = Regex("\\[([A-G][#b]?(?:m|maj7|min7|m7|7|sus2|sus4|dim|aug|add9)?(?:/[A-G][#b]?)?)\\]")

    private val chordLibrary = mapOf(
        "C" to listOf(-1, 3, 2, 0, 1, 0),
        "Cm" to listOf(-1, 3, 5, 5, 4, 3),
        "C7" to listOf(-1, 3, 2, 3, 1, 0),
        "C#" to listOf(-1, 4, 6, 6, 6, 4),
        "C#m" to listOf(-1, 4, 6, 6, 5, 4),
        "D" to listOf(-1, -1, 0, 2, 3, 2),
        "Dm" to listOf(-1, -1, 0, 2, 3, 1),
        "D7" to listOf(-1, -1, 0, 2, 1, 2),
        "D#" to listOf(-1, 6, 8, 8, 8, 6),
        "D#m" to listOf(-1, 6, 8, 8, 7, 6),
        "E" to listOf(0, 2, 2, 1, 0, 0),
        "Em" to listOf(0, 2, 2, 0, 0, 0),
        "Em7" to listOf(0, 2, 2, 0, 3, 0),
        "E7" to listOf(0, 2, 0, 1, 0, 0),
        "F" to listOf(1, 3, 3, 2, 1, 1),
        "Fm" to listOf(1, 3, 3, 1, 1, 1),
        "F#m" to listOf(2, 4, 4, 2, 2, 2),
        "F#" to listOf(2, 4, 4, 3, 2, 2),
        "G" to listOf(3, 2, 0, 0, 0, 3),
        "Gm" to listOf(3, 5, 5, 3, 3, 3),
        "G7" to listOf(3, 2, 0, 0, 0, 1),
        "G#" to listOf(4, 6, 6, 5, 4, 4),
        "G#m" to listOf(4, 6, 6, 4, 4, 4),
        "A" to listOf(-1, 0, 2, 2, 2, 0),
        "Am" to listOf(-1, 0, 2, 2, 1, 0),
        "Am7" to listOf(-1, 0, 2, 0, 1, 0),
        "A7" to listOf(-1, 0, 2, 0, 2, 0),
        "A#" to listOf(-1, 1, 3, 3, 3, 1),
        "A#m" to listOf(-1, 1, 3, 3, 2, 1),
        "B" to listOf(-1, 2, 4, 4, 4, 2),
        "Bm" to listOf(-1, 2, 4, 4, 3, 2)
    )

    fun transposeNote(note: String, semitones: Int): String {
        val canonical = flatMap[note] ?: note
        val idx = sharpScale.indexOf(canonical)
        if (idx < 0) return note
        val nextIdx = (idx + semitones).mod(sharpScale.size)
        return sharpScale[nextIdx]
    }

    fun transposeChord(chord: String, semitones: Int): String {
        val clean = chord.trim()
        if (clean.isEmpty() || semitones == 0) return clean
        val slashParts = clean.split("/")
        val main = slashParts[0]
        val mainMatch = chordRegex.matchEntire(main) ?: return clean
        val transposedMain = transposeNote(mainMatch.groupValues[1], semitones) + mainMatch.groupValues[2]
        return if (slashParts.size > 1) {
            "$transposedMain/${transposeNote(slashParts[1], semitones)}"
        } else {
            transposedMain
        }
    }

    fun extractChordsFromLyrics(rawText: String): List<String> {
        return inlineChordRegex.findAll(rawText)
            .map { it.groupValues[1] }
            .distinct()
            .toList()
    }

    fun referenceProgression(genre: String?): List<String> {
        return when {
            genre.orEmpty().contains("Indie", ignoreCase = true) -> listOf("F", "G", "Em", "Am")
            genre.orEmpty().contains("Rock", ignoreCase = true) -> listOf("E", "B", "C#m", "A")
            genre.orEmpty().contains("Lo-Fi", ignoreCase = true) -> listOf("Am7", "Dm", "G7", "C")
            else -> listOf("C", "G", "Am", "F")
        }
    }

    fun lookupShape(chord: String): GuitarChordShape {
        val clean = chord.substringBefore("/").trim()
        val frets = chordLibrary[clean]
            ?: chordLibrary[flatMap[clean.take(2)]?.let { it + clean.drop(2) }]
            ?: chordLibrary[clean.replace("maj7", "").replace("add9", "").replace("sus4", "")]
            ?: listOf(-1, 3, 2, 0, 1, 0)
        return GuitarChordShape(name = clean, frets = frets, baseFret = 1)
    }
}
