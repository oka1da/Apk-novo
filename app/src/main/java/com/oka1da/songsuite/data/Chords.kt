package com.oka1da.songsuite.data

/** Porte das regras essenciais de `www/js/chords.js` do app Capacitor. */
object Chords {
    private val SHARPS = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val FLATS = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")
    private val FLAT_KEYS = setOf("F", "Bb", "Eb", "Ab", "Db", "Gb", "Dm", "Gm", "Cm", "Fm", "Bbm", "Ebm")

    private val CHORD = Regex(
        """^[A-G](?:#|b)?(?:(?:maj|min|dim|aug|sus|add|m|M|°|º|ø|Δ|∆|\+|-)?(?:[0-9]{1,2}[+\-M°º]?|M|°|º|ø|Δ|∆|\+)?)*""" +
            """(?:/(?:[#b+\-]?[0-9]{1,2}[+\-M]?))*(?:\([a-zA-Z0-9#b,+\-/°ºøΔ∆\s]+\))*""" +
            """(?:/(?:[#b+\-]?[0-9]{1,2}[+\-M]?))*(?:/[A-G](?:#|b)?)?$""",
    )
    private val WRAP = Regex("""^([(\[{|]*)(.*?)([)\]}.,;*↓↑~!?|:]*)$""")
    private val METADATA = Regex("""^(?:(?:tom(?:\s+original)?|key|afina[çc][ãa]o|tuning|bpm|andamento)\s*:|(?:sem\s+)?capo(?:traste)?\b).*""", RegexOption.IGNORE_CASE)
    // Linhas de tablatura: o nome da corda não deve ser transposto como acorde
    private val TAB = Regex("""^(?:[A-Ga-g][#b]?\s*)?(?:\|?-{2,}|\|-)|^[A-Ga-g][#b]?\|[^A-G]*$""")
    private val SECTION_TAG = Regex("""^\[[^\]]+]\s*""")
    private val SECTION_LABEL = Regex(
        """^(?:intro|introdução|introducao|solo|refrão|refrao|ponte|final|base|riff|parte\s*\d*|pré-refrão|pre-refrao|verso|estrofe|passagem|interlúdio|interludio|coda|outro)\s*:\s*""",
        RegexOption.IGNORE_CASE,
    )
    private val ANNOTATION = Regex("""\((?:\d+x|x\d+|dedilhado|solo|batida|abafado|parada|repita[^)]*)\)""", RegexOption.IGNORE_CASE)
    private val SEPARATOR = Regex("""^(\||/|\\|-|–|—|->|=>|~|\*|:|x\d+|\d+x|\(|\)|↓|↑|\.\.\.)$""", RegexOption.IGNORE_CASE)
    private val ROOT = Regex("""^[A-G][#b]?""")
    private val BASS = Regex("""/([A-G][#b]?)$""")
    private val TOKEN = Regex("""\S+""")

    private data class Parts(val pre: String, val core: String, val post: String)

    private fun unwrap(token: String): Parts {
        val match = WRAP.find(token) ?: return Parts("", token, "")
        var (pre, core, post) = match.destructured
        // Mantém no acorde os parênteses de extensão, como em F#7(4/9)
        var open = core.count { it == '(' } - core.count { it == ')' }
        while (open > 0 && post.startsWith(")")) {
            core += ")"
            post = post.drop(1)
            open--
        }
        return Parts(pre, core, post)
    }

    fun isChord(token: String): Boolean {
        if (token.length > 26) return false
        val core = unwrap(token).core
        return core.length in 1..22 && CHORD.matches(core)
    }

    fun isChordLine(line: String): Boolean {
        val trimmed = normalize(line).trim()
        if (METADATA.matches(trimmed) || TAB.containsMatchIn(trimmed)) return false
        val body = trimmed.replace(SECTION_TAG, "").replace(SECTION_LABEL, "").replace(ANNOTATION, " ")
        var chords = 0
        var others = 0
        for (token in body.split(Regex("""[\s|]+""")).filter { it.isNotEmpty() }) {
            val joined = token.split('-').filter { it.isNotEmpty() }
            when {
                isChord(token) -> chords++
                joined.size >= 2 && joined.all(::isChord) -> chords += joined.size
                !SEPARATOR.matches(token) -> others++
            }
        }
        return chords > 0 && chords >= others
    }

    private fun normalize(line: String) = line.replace('\u00a0', ' ').replace("\t", "  ").trimEnd('\r')

    private fun shift(note: String, semitones: Int, useFlats: Boolean): String {
        val index = SHARPS.indexOf(note).takeIf { it >= 0 } ?: FLATS.indexOf(note)
        if (index < 0) return note
        return (if (useFlats) FLATS else SHARPS)[Math.floorMod(index + semitones, 12)]
    }

    fun transposeKey(key: String, semitones: Int): String {
        val root = ROOT.find(key)?.value ?: return key
        val minor = if (key.drop(root.length).startsWith("m")) "m" else ""
        return shift(root, semitones, key in FLAT_KEYS && semitones != 0) + minor
    }

    private fun transposeToken(token: String, semitones: Int, useFlats: Boolean): String {
        if (!isChord(token)) {
            val joined = token.split('-')
            val isSequence = joined.size > 1 && joined.all { it.isEmpty() || isChord(it) }
            return if (isSequence) joined.joinToString("-") { transposeToken(it, semitones, useFlats) } else token
        }
        val (pre, core, post) = unwrap(token)
        val moved = core
            .replace(ROOT) { shift(it.value, semitones, useFlats) }
            .replace(BASS) { "/" + shift(it.groupValues[1], semitones, useFlats) }
        return pre + moved + post
    }

    /** Transpõe mantendo, quando possível, a coluna de cada acorde sobre a letra. */
    private fun transposeLine(line: String, semitones: Int, useFlats: Boolean): String {
        val out = StringBuilder()
        for (match in TOKEN.findAll(line)) {
            var padding = match.range.first - out.length
            if (padding < 1 && out.isNotEmpty()) padding = 1
            repeat(padding.coerceAtLeast(0)) { out.append(' ') }
            out.append(transposeToken(match.value, semitones, useFlats))
        }
        return out.toString()
    }

    fun transpose(content: String, semitones: Int, key: String): String {
        if (semitones % 12 == 0) return content
        val useFlats = transposeKey(key, semitones) in FLAT_KEYS
        return content.split('\n').joinToString("\n") { line ->
            if (isChordLine(line)) transposeLine(normalize(line), semitones, useFlats) else line
        }
    }

    /** Extrai acordes únicos na ordem em que aparecem na cifra para exibir os diagramas. */
    fun extractChords(content: String, limit: Int = 24): List<String> {
        val result = LinkedHashSet<String>()
        for (line in content.split('\n')) {
            if (!isChordLine(line)) continue
            val body = normalize(line).trim().replace(SECTION_TAG, "").replace(SECTION_LABEL, "")
            for (token in body.split(Regex("""[\s|]+""")).filter { it.isNotEmpty() }) {
                if (isChord(token)) {
                    result += unwrap(token).core
                    if (result.size >= limit) return result.toList()
                }
            }
        }
        return result.toList()
    }

    /** Simplifica um acorde para a tríade básica (ex.: G5+ -> G, Em7M -> Em, D/F# -> D). */
    fun simplify(token: String): String {
        if (!isChord(token)) return token
        val (pre, core, post) = unwrap(token)
        val root = ROOT.find(core)?.value ?: return token
        val rest = core.drop(root.length)
        val minor = rest.startsWith("m") && !rest.startsWith("maj", ignoreCase = true)
        return pre + root + (if (minor) "m" else "") + post
    }

    /** Simplifica todas as ocorrências de [targetToken] nas linhas de acordes da cifra. */
    fun simplifyAll(content: String, targetToken: String): String {
        val targetCore = unwrap(targetToken).core
        val simplifiedCore = unwrap(simplify(targetToken)).core
        if (targetCore == simplifiedCore) return content
        return content.split('\n').joinToString("\n") { line ->
            if (!isChordLine(line)) line
            else TOKEN.replace(line) { m ->
                val (pre, core, post) = unwrap(m.value)
                if (core == targetCore) pre + simplifiedCore + post else m.value
            }
        }
    }
}
