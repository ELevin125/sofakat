package app.sofakat.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AppListsTest {
    @Test fun toggleAdds() = assertEquals(listOf("a", "b"), AppLists.toggle(listOf("a"), "b"))
    @Test fun toggleRemoves() = assertEquals(listOf("b"), AppLists.toggle(listOf("a", "b"), "a"))
    @Test fun neverSavedGivesTheDefault() = assertEquals(listOf("x"), AppLists.load(null, listOf("x")))
    @Test fun emptiedStaysEmpty() = assertEquals(emptyList<String>(), AppLists.load("", listOf("x")))
    @Test fun savesAndLoads() = assertEquals(listOf("a", "b"), AppLists.load(AppLists.save(listOf("a", "b")), emptyList()))
    @Test fun dropsRepeats() = assertEquals(listOf("a"), AppLists.load("a,a", emptyList()))

}
