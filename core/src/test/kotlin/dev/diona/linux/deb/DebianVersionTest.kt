package dev.diona.linux.deb
import kotlin.test.Test
import kotlin.test.assertTrue
class DebianVersionTest{@Test fun tildeBeforeRelease(){assertTrue(DebianVersion("1.0~rc1")<DebianVersion("1.0"))}@Test fun epochAndRevision(){assertTrue(DebianVersion("2:1.0-1")>DebianVersion("1:9.9-9"));assertTrue(DebianVersion("1.0-2")>DebianVersion("1.0-1"))}}
