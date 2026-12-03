package dev.diona.linux.deb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
class DebianVersionTest {
 @Test fun tildeBeforeRelease(){assertTrue(DebianVersion("1.0~~")<DebianVersion("1.0~rc1"));assertTrue(DebianVersion("1.0~rc1")<DebianVersion("1.0"))}
 @Test fun epochAndRevision(){assertTrue(DebianVersion("2:1.0-1")>DebianVersion("1:9.9-9"));assertTrue(DebianVersion("1.0-2")>DebianVersion("1.0-1"))}
 @Test fun numericSegments(){assertTrue(DebianVersion("1.10")>DebianVersion("1.9"));assertTrue(DebianVersion("1.0+really")>DebianVersion("1.0"))}
 @Test fun digitRunsCompareAsWholeNumbers(){assertTrue(DebianVersion("1.10")>DebianVersion("1.9"));assertTrue(DebianVersion("1a")<DebianVersion("11"));assertEquals(0,DebianVersion("1.01").compareTo(DebianVersion("1.1")))}
}
