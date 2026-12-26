package com.hueknew

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class QuestionsTest {
    private fun assets() = Category.entries.associateWith {
        Pack.parse(File("src/main/assets/questions/${it.key}.txt").readText())
    }

    @Test fun parsesSectionsCommentsAndRetirements() {
        val pack = Pack.parse("# hi\n[blue]\nCapital of Peru? | Lima\n\n[PINK]\nWho sang it? | Cher\n- Old one?\n")
        assertEquals(listOf(Category.BLUE, Category.PINK), pack.questions.map { it.category })
        assertEquals("Lima", pack.questions[0].answer)
        assertEquals(setOf(Question.idFor("old one")), pack.retired)
        assertTrue(pack.badLines.isEmpty())
    }

    @Test fun olderFilesThatSayBrownStillWork() {
        assertEquals(Category.GREEN, Pack.parse("[brown]\nSymbol for gold? | Au").questions.single().category)
    }

    @Test fun skipsBrokenLinesButKeepsGoodOnes() {
        val pack = Pack.parse("Orphan? | x\n[teal]\nLost? | y\n[blue]\nNo answer\nOK? | yes sir\nEmpty? |")
        assertEquals(listOf("OK?"), pack.questions.map { it.text })
        assertEquals(5, pack.badLines.size)
    }

    @Test fun aWebPageIsNotAQuestionFile() {
        assertTrue(Pack.parse("<html>\n<body>a | b</body>\n</html>").questions.isEmpty())
    }

    @Test fun downloadAddsCorrectsAndRetires() {
        val bank = QuestionBank(
            Pack.parse("[blue]\nA? | 1\nB? | 2"),
            Pack.parse("[blue]\na? | one\nC? | 3\n- B?"),
        )
        assertEquals(2, bank.size)
        val answers = setOf(Question.idFor("A"), Question.idFor("C"))
        assertEquals(answers, bank.ids)
        assertEquals("one", bank.draw(Category.BLUE, setOf(Question.idFor("C")))!!.answer)
    }

    @Test fun drawNeverRepeatsUntilTheColorRunsOut() {
        val bank = QuestionBank(Pack.parse("[blue]\n" + (1..50).joinToString("\n") { "Q$it? | $it" }))
        val seen = mutableSetOf<String>()
        repeat(50) {
            val q = bank.draw(Category.BLUE, seen)
            assertNotNull(q)
            assertTrue(seen.add(q!!.id))
        }
        assertNull(bank.draw(Category.BLUE, seen))
        assertNull(bank.draw(Category.PINK, seen))
    }

    @Test fun builtInQuestionsAreCleanAndPlentiful() {
        val problems = mutableListOf<String>()
        val seen = mutableMapOf<String, String>()
        assets().forEach { (category, pack) ->
            println("${category.key}: ${pack.questions.size}")
            problems += pack.badLines.map { "${category.key}: $it" }
            if (pack.questions.size < 100) problems += "${category.key} has only ${pack.questions.size}"
            pack.questions.forEach { q ->
                if (q.category != category) problems += "wrong file: ${q.text}"
                seen.put(q.id, q.text)?.let { problems += "duplicate: ${q.text}" }
                if (!q.text.endsWith("?")) problems += "not a question: ${q.text}"
                if (q.answer.length > 60) problems += "long answer: ${q.answer}"
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test fun theUpdateFileIsClean() {
        val file = File("../question-updates/questions.txt")
        assumeTrue(file.exists())
        val pack = Pack.parse(file.readText())
        assertEquals(emptyList<String>(), pack.badLines)
        assertEquals(pack.questions.size, pack.questions.distinctBy { it.id }.size)
    }

    @Test fun nothingIsTrueFalseOrMultipleChoice() {
        val banned = Regex("true or false|which of (these|the following)|^(is|are|was|were|does|did|do|can|has|have) ", RegexOption.IGNORE_CASE)
        val yesNo = setOf("yes", "no", "true", "false")
        val bad = assets().values.flatMap { it.questions }
            .filter { banned.containsMatchIn(it.text) || it.answer.lowercase() in yesNo }
        assertTrue(bad.joinToString("\n") { it.text }, bad.isEmpty())
    }

    @Test fun questionsDoNotGiveAwayTheirAnswers() {
        val bad = assets().values.flatMap { it.questions }.filter {
            val answer = it.answer.substringBefore(" (").lowercase().removePrefix("the ").removePrefix("a ")
            answer.length > 3 && Regex("\\b${Regex.escape(answer)}\\b").containsMatchIn(it.text.lowercase())
        }
        assertTrue(bad.joinToString("\n") { "${it.text} | ${it.answer}" }, bad.isEmpty())
    }
}
