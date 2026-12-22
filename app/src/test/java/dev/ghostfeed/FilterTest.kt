package dev.ghostfeed

import org.junit.Assert.assertEquals
import org.junit.Test

class FilterTest {
    private val video = Video("Мой кот дома", "demo", setOf("Cats"), "")

    @Test fun wholeWordsOnly() {
        assertEquals(Action.SHOW, decide(video, listOf(Rule(Kind.WORD, "ко", Action.HIDE))))
        assertEquals(Action.HIDE, decide(video, listOf(Rule(Kind.WORD, "КОТ", Action.HIDE))))
    }

    @Test fun strictestRuleWins() {
        val rules = listOf(Rule(Kind.TAG, "cats", Action.BLUR), Rule(Kind.AUTHOR, "demo", Action.HIDE))
        assertEquals(Action.HIDE, decide(video, rules))
    }
}
