package io.github.pocketkitapps.minimal.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayTasksAndScratchpadTest {

    @Test
    fun todayTasksCapAtThreeAndToggleDone() {
        var tasks = TodayTasks.add(emptyList(), "Write notes")
        tasks = TodayTasks.add(tasks, "Call dentist")
        tasks = TodayTasks.add(tasks, "Ship build")
        tasks = TodayTasks.add(tasks, "Ignored fourth")
        assertEquals(3, tasks.size)

        tasks = TodayTasks.toggle(tasks, 1)
        assertTrue(tasks[1].done)
        tasks = TodayTasks.update(tasks, 0, "Write summary")
        assertEquals("Write summary", tasks[0].text)

        val restored = TodayTasks.decode(TodayTasks.encode(tasks))
        assertEquals(tasks, restored)
        assertTrue(TodayTasks.clear().isEmpty())
    }

    @Test
    fun scratchpadNormalizesAndClears() {
        val note = Scratchpad.normalize("  buy oat milk\nand batteries  ")
        assertEquals("  buy oat milk\nand batteries  ", note)
        assertEquals("", Scratchpad.clear())
        assertEquals(Scratchpad.MAX_LENGTH, Scratchpad.normalize("x".repeat(Scratchpad.MAX_LENGTH + 20)).length)
        assertFalse(Scratchpad.normalize(null).isNotEmpty())
    }
}
