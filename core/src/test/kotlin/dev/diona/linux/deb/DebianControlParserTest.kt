package dev.diona.linux.deb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
class DebianControlParserTest{@Test fun continuation(){val p=DebianControlParser.parseSingle("Package: demo\nDescription: first\n second\n");assertEquals("first\nsecond",p.require("description"))}@Test fun duplicateRejected(){assertFailsWith<DebianControlException>{DebianControlParser.parseSingle("Package: a\npackage: b")}}@Test fun orphanRejected(){assertFailsWith<DebianControlException>{DebianControlParser.parseSingle(" orphan")}}}
