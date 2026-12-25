package com.hueknew

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Score(val right: Int = 0, val asked: Int = 0)

/** Holds the question bank, the player's progress, and the download that tops the bank up. */
class QuestionStore(
    private val context: Context,
    private val fetch: (String) -> String = ::download,
) {
    private val prefs = context.getSharedPreferences("hueknew", Context.MODE_PRIVATE)
    private val packFile = File(context.filesDir, "downloaded.txt")
    private val refreshLock = Mutex()

    private val builtIn: Pack = Pack.parse(
        Category.entries.joinToString("\n") { category ->
            context.assets.open("questions/${category.key}.txt").bufferedReader().use { it.readText() }
        },
    )
    private val _bank = MutableStateFlow(
        QuestionBank(builtIn, if (packFile.exists()) Pack.parse(packFile.readText()) else null),
    )
    val bank: StateFlow<QuestionBank> = _bank

    var sourceUrl: String
        get() = prefs.getString("url", null) ?: BuildConfig.QUESTIONS_URL
        set(value) = prefs.edit { putString("url", value.trim()) }

    val lastUpdated: Long get() = prefs.getLong("updated", 0)

    val seen: Set<String> get() = prefs.getStringSet("seen", null).orEmpty()

    fun score(category: Category) = Score(
        prefs.getInt("right_${category.key}", 0),
        prefs.getInt("asked_${category.key}", 0),
    )

    /** Draws an unseen question; when a color runs out, its questions go back in the box. */
    fun draw(category: Category): Question? =
        bank.value.draw(category, seen) ?: run {
            prefs.edit { putStringSet("seen", seen - bank.value.idsIn(category)) }
            bank.value.draw(category, seen)
        }

    fun markSeen(question: Question) = prefs.edit { putStringSet("seen", seen + question.id) }

    fun record(category: Category, correct: Boolean) {
        val score = score(category)
        prefs.edit {
            putInt("asked_${category.key}", score.asked + 1)
            if (correct) putInt("right_${category.key}", score.right + 1)
        }
    }

    fun resetProgress() = prefs.edit {
        remove("seen")
        Category.entries.forEach { remove("right_${it.key}"); remove("asked_${it.key}") }
    }

    /**
     * Downloads the question file and merges it in. Returns how many questions are new.
     * The previous download is kept unless the new file contains usable questions.
     */
    suspend fun refresh(): Int = withContext(Dispatchers.IO) {
        refreshLock.withLock {
            val url = sourceUrl
            if (!url.startsWith("https://")) throw IOException("The link must start with https://")
            val text = fetch(url)
            val pack = Pack.parse(text)
            if (pack.questions.isEmpty()) throw IOException("No questions found at that link")

            val temp = File(context.filesDir, "downloaded.tmp")
            temp.writeText(text)
            if (!temp.renameTo(packFile)) throw IOException("Couldn't save the new questions")

            val before = bank.value.ids
            _bank.value = QuestionBank(builtIn, pack)
            prefs.edit { putLong("updated", System.currentTimeMillis()) }
            (bank.value.ids - before).size
        }
    }
}

private const val MAX_BYTES = 5_000_000

private fun download(url: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 15_000
    try {
        if (connection.responseCode != 200) {
            throw IOException("The server answered ${connection.responseCode}")
        }
        val out = java.io.ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(16_384)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                out.write(buffer, 0, n)
                if (out.size() > MAX_BYTES) throw IOException("That file is too large")
            }
        }
        return out.toString("UTF-8")
    } finally {
        connection.disconnect()
    }
}
