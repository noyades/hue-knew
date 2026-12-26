package com.hueknew

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.io.IOException

enum class Screen { WHEEL, QUESTION, BANK }

data class Tally(val fresh: Int, val total: Int, val score: Score)

data class UiState(
    val screen: Screen = Screen.WHEEL,
    val question: Question? = null,
    val revealed: Boolean = false,
    /** The die: 1 to 6, or 0 when it has not been rolled this turn. */
    val roll: Int = 0,
    /** Counts rolls, so rolling the same number twice still shows. */
    val rolls: Int = 0,
    val tallies: Map<Category, Tally> = emptyMap(),
    val sourceUrl: String = "",
    val lastUpdated: Long = 0,
    val updating: Boolean = false,
    val message: String? = null,
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = (app as HueKnewApp).store

    var state by mutableStateOf(UiState())
        private set

    init {
        // Also runs when the weekly background check brings in new questions.
        viewModelScope.launch { store.bank.collect { sync() } }
    }

    private fun sync() {
        val seen = store.seen
        val bank = store.bank.value
        state = state.copy(
            tallies = Category.entries.associateWith {
                Tally(bank.fresh(it, seen), bank.count(it), store.score(it))
            },
            sourceUrl = store.sourceUrl,
            lastUpdated = store.lastUpdated,
        )
    }

    fun roll() {
        state = state.copy(roll = (1..6).random(), rolls = state.rolls + 1)
    }

    fun pick(category: Category) {
        val question = store.draw(category) ?: return
        state = state.copy(screen = Screen.QUESTION, question = question, revealed = false)
    }

    /** A question only counts as used once its answer has been shown. */
    fun reveal() {
        state.question?.let(store::markSeen)
        state = state.copy(revealed = true)
        sync()
    }

    fun answer(correct: Boolean) {
        state.question?.let { store.record(it.category, correct) }
        state = state.copy(roll = 0) // the turn is over
        goHome()
    }

    fun goHome() {
        state = state.copy(screen = Screen.WHEEL, message = null)
        sync()
    }

    fun openBank() {
        state = state.copy(screen = Screen.BANK)
    }

    fun update(url: String) {
        if (state.updating) return
        store.sourceUrl = url
        if (store.sourceUrl.isBlank()) {
            cancelRefresh(getApplication())
            state = state.copy(message = "Link removed. Automatic updates are off.")
            sync()
            return
        }
        state = state.copy(updating = true, message = null)
        viewModelScope.launch {
            val message = try {
                val added = store.refresh()
                scheduleRefresh(getApplication(), store.sourceUrl)
                when (added) {
                    0 -> "You already have the latest questions."
                    1 -> "Added 1 new question."
                    else -> "Added $added new questions."
                }
            } catch (e: IOException) {
                "Update failed: ${e.message ?: "check your connection"}"
            }
            state = state.copy(updating = false, message = message)
            sync()
        }
    }

    fun resetProgress() {
        store.resetProgress()
        state = state.copy(message = "Progress cleared. Every question is back in play.")
        sync()
    }
}
