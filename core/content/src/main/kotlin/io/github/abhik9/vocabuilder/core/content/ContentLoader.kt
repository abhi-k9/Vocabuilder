package io.github.abhik9.vocabuilder.core.content

import io.github.abhik9.vocabuilder.core.model.Deck
import io.github.abhik9.vocabuilder.core.model.DictionaryEntry
import io.github.abhik9.vocabuilder.core.model.DictionarySense
import io.github.abhik9.vocabuilder.core.model.DictionarySource
import io.github.abhik9.vocabuilder.core.model.Level
import io.github.abhik9.vocabuilder.core.model.Pack
import io.github.abhik9.vocabuilder.core.model.PartOfSpeech
import io.github.abhik9.vocabuilder.core.model.Sense
import io.github.abhik9.vocabuilder.core.model.Word
import java.io.IOException
import java.security.MessageDigest
import java.text.Normalizer
import kotlinx.serialization.json.Json

/**
 * A pack as bundled with the app.
 *
 * @property fingerprint changes whenever any of the pack's files does, so the database copy can be
 * refreshed only when needed.
 */
data class BundledPack(
    val pack: Pack,
    val decks: List<Deck>,
    val words: List<Word>,
    val fingerprint: String,
)

class ContentException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Reads the bundled word packs. */
class ContentLoader(private val files: ContentFiles) {
    private val json = Json { ignoreUnknownKeys = false }

    /** The ids of the bundled packs, in order. */
    fun packIds(): List<String> = decode<IndexFile>(INDEX).packs.also {
        validateNames(INDEX, it)
    }

    fun loadAll(): List<BundledPack> = packIds().map(::load)

    /** Hash the same files in the same order as [load], without decoding every deck. */
    fun fingerprint(packId: String): String = readPack(packId) { _, _, _ -> }.second

    fun load(packId: String): BundledPack {
        val decks = mutableListOf<Deck>()
        val words = mutableListOf<Word>()
        val ids = mutableSetOf<String>()
        val (pack, fingerprint) = readPack(packId) { deckIndex, deckName, text ->
            val deckId = "$packId/$deckName"
            val deckFile = decodeText<DeckFile>("$deckId.json", text)
            if (deckFile.words.isEmpty()) throw ContentException("Empty deck $deckId")
            decks += Deck(deckId, packId, deckFile.level.toModel(), deckFile.number, deckIndex)
            deckFile.words.forEachIndexed { wordIndex, value ->
                val word = value.toModel(packId, deckId, wordIndex)
                if (word.senses.isEmpty()) throw ContentException("Missing senses for ${word.id}")
                if (!word.id.startsWith("$packId:") || !ids.add(word.id)) {
                    throw ContentException("Invalid or duplicate word ID ${word.id}")
                }
                words += word
            }
        }
        return BundledPack(pack, decks, words, fingerprint)
    }

    private fun readPack(packId: String, readDeck: (Int, String, String) -> Unit): Pair<Pack, String> {
        val digest = MessageDigest.getInstance("SHA-256")
        fun readTracked(path: String): String = readFile(path).also { digest.update(it.toByteArray()) }

        val path = "$packId/pack.json"
        val manifest = decodeText<PackFile>(path, readTracked(path))
        if (manifest.id != packId) throw ContentException("$path has id ${manifest.id}, expected $packId")
        validateNames(path, manifest.decks)
        manifest.decks.forEachIndexed { index, name ->
            readDeck(index, name, readTracked("$packId/$name.json"))
        }
        return Pack(manifest.id, manifest.name) to digest.digest().toHexString()
    }

    private fun validateNames(path: String, names: List<String>) {
        if (names.isEmpty() || names.distinct().size != names.size || names.any { !it.matches(FILE_NAME) }) {
            throw ContentException("Expected a nonempty list of unique file names in $path")
        }
    }

    /**
     * The dictionary of the synonyms and antonyms that aren't words of the packs: the entries written for Vocabuilder,
     * then those from Open English WordNet.
     */
    fun loadDictionary(): List<DictionaryEntry> =
        decode<DictionaryFile>(WRITTEN_DICTIONARY).entries.map { it.toModel(DictionarySource.VOCABUILDER) } +
            decode<DictionaryFile>(WORDNET_DICTIONARY).entries.map { it.toModel(DictionarySource.WORDNET) }

    private fun readFile(path: String): String = try {
        files.read(path) ?: throw ContentException("Missing content file $path")
    } catch (e: IOException) {
        throw ContentException("Could not read $path", e)
    }

    private inline fun <reified T> decode(path: String): T = decodeText(path, readFile(path))

    private inline fun <reified T> decodeText(path: String, text: String): T = try {
        json.decodeFromString<T>(text)
    } catch (e: IllegalArgumentException) {
        throw ContentException("Invalid content file $path: ${e.message}", e)
    }

    companion object {
        const val INDEX = "index.json"
        const val WORDNET_DICTIONARY = "dictionary/wordnet.json"
        const val WRITTEN_DICTIONARY = "dictionary/written.json"

        /** The id a word gets unless its file sets one: `gre:bete-noire` for "bête noire". */
        fun wordId(packId: String, headword: String): String = "$packId:${slug(headword)}"

        private fun slug(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(MARKS, "")
            .lowercase()
            .replace(NOT_SLUG, "-")
            .trim('-')

        private val FILE_NAME = Regex("[a-zA-Z0-9_-]+")
        private val MARKS = Regex("\\p{M}+")
        private val NOT_SLUG = Regex("[^a-z0-9]+")
    }
}

private fun WordValue.toModel(packId: String, deckId: String, position: Int) = Word(
    id = id ?: ContentLoader.wordId(packId, word),
    deckId = deckId,
    headword = word,
    senses = senses.map { Sense(it.pos.toModel(), it.definition, it.example) },
    synonyms = synonyms,
    antonyms = antonyms,
    note = note,
    position = position,
)

private fun DictionaryEntryValue.toModel(source: DictionarySource) = DictionaryEntry(
    word = word,
    senses = senses.map { DictionarySense(it.pos.toModel(), it.definition, it.example) },
    source = source,
)

private fun LevelValue.toModel() = when (this) {
    LevelValue.COMMON -> Level.COMMON
    LevelValue.INTERMEDIATE -> Level.INTERMEDIATE
    LevelValue.ADVANCED -> Level.ADVANCED
}

private fun PartOfSpeechValue.toModel() = when (this) {
    PartOfSpeechValue.NOUN -> PartOfSpeech.NOUN
    PartOfSpeechValue.VERB -> PartOfSpeech.VERB
    PartOfSpeechValue.ADJECTIVE -> PartOfSpeech.ADJECTIVE
    PartOfSpeechValue.ADVERB -> PartOfSpeech.ADVERB
}
