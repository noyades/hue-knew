package com.hueknew

import java.security.MessageDigest
import kotlin.random.Random

/** The six colors, in wheel order. Rename a [topic] here and it changes everywhere. */
enum class Category(val key: String, val colorName: String, val topic: String) {
    BLUE("blue", "Blue", "Geography"),
    YELLOW("yellow", "Yellow", "History"),
    GREEN("green", "Green", "Science & Nature"),
    PINK("pink", "Pink", "Entertainment"),
    PURPLE("purple", "Purple", "Arts & Literature"),
    ORANGE("orange", "Orange", "Sports & Leisure");

    companion object {
        /** Green used to be brown, and older question files still say so. */
        fun fromKey(key: String) = key.trim().lowercase().let { name ->
            entries.find { it.key == if (name == "brown") "green" else name }
        }
    }
}

data class Question(val category: Category, val text: String, val answer: String) {
    val id: String = idFor(text)

    companion object {
        /** Stable across releases and small punctuation or capitalization fixes. */
        fun idFor(text: String): String {
            val plain = text.lowercase().filter { it.isLetterOrDigit() }
            return MessageDigest.getInstance("SHA-1").digest(plain.toByteArray())
                .take(8).joinToString("") { "%02x".format(it) }
        }
    }
}

/**
 * One question file. The format is plain text:
 *
 *     # a comment
 *     [blue]
 *     What is the capital of Peru? | Lima
 *     - A question to withdraw from the bank
 */
data class Pack(
    val questions: List<Question>,
    val retired: Set<String>,
    val badLines: List<String>,
) {
    companion object {
        /** Never throws: lines that can't be used are listed in [badLines]. */
        fun parse(text: String): Pack {
            val questions = mutableListOf<Question>()
            val retired = mutableSetOf<String>()
            val bad = mutableListOf<String>()
            var category: Category? = null
            text.removePrefix("\uFEFF").lineSequence().forEachIndexed { index, raw ->
                val line = raw.trim()
                when {
                    line.isEmpty() || line.startsWith("#") -> Unit
                    line.startsWith("[") && line.endsWith("]") -> {
                        category = Category.fromKey(line.substring(1, line.length - 1))
                        if (category == null) bad += "Line ${index + 1}: unknown color $line"
                    }
                    line.startsWith("- ") -> retired += Question.idFor(line.drop(2))
                    else -> {
                        val parts = line.split("|").map { it.trim() }
                        val color = category
                        if (color != null && parts.size == 2 && parts.none { it.isEmpty() }) {
                            questions += Question(color, parts[0], parts[1])
                        } else {
                            bad += "Line ${index + 1}: ${line.take(60)}"
                        }
                    }
                }
            }
            return Pack(questions, retired, bad)
        }
    }
}

/** Everything that can be asked: the built-in questions plus the latest download. */
class QuestionBank(builtIn: Pack, downloaded: Pack? = null) {
    /** A downloaded question with the same wording replaces the built-in one, so answers can be fixed. */
    private val byId: Map<String, Question> = buildMap {
        builtIn.questions.forEach { put(it.id, it) }
        downloaded?.questions?.forEach { put(it.id, it) }
        downloaded?.retired?.forEach { remove(it) }
    }
    private val byCategory = byId.values.groupBy { it.category }

    val size get() = byId.size
    val ids: Set<String> get() = byId.keys

    fun count(category: Category) = byCategory[category].orEmpty().size

    fun fresh(category: Category, seen: Set<String>) =
        byCategory[category].orEmpty().count { it.id !in seen }

    fun idsIn(category: Category): Set<String> =
        byCategory[category].orEmpty().mapTo(mutableSetOf()) { it.id }

    /** A random unseen question, or null once every question of this color has been seen. */
    fun draw(category: Category, seen: Set<String>, random: Random = Random): Question? =
        byCategory[category].orEmpty().filter { it.id !in seen }.randomOrNull(random)
}
