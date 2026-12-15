package app.sofakat.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class SelfRepairTest {
    private val ours = "app.sofakat.launcher/app.sofakat.launcher.HomeKeyService"
    private val other = "com.example/com.example.Reader"

    @Test fun emptyListGetsOurs() = assertEquals(ours, SelfRepair.withService(null, ours))

    @Test fun blankListGetsOurs() = assertEquals(ours, SelfRepair.withService("", ours))

    @Test fun othersAreKept() = assertEquals("$other:$ours", SelfRepair.withService(other, ours))

    @Test fun alreadyOnIsLeftAlone() = assertEquals("$other:$ours", SelfRepair.withService("$other:$ours", ours))

    @Test fun shortFormCountsAsOn() =
        assertEquals("app.sofakat.launcher/.HomeKeyService", SelfRepair.withService("app.sofakat.launcher/.HomeKeyService", ours))
}
