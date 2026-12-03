package dev.diona.linux.deb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
class ArchivePathPolicyTest {
 @Test fun normalizesSafePath(){assertEquals("usr/bin/demo",ArchivePathPolicy.validate("./usr/bin/demo"));assertEquals("usr/share/doc",ArchivePathPolicy.validate("usr/share/doc/"))}
 @Test fun rejectsTraversal(){assertFailsWith<IllegalArgumentException>{ArchivePathPolicy.validate("usr/../../data/evil")}}
 @Test fun rejectsAbsoluteAndDrivePaths(){assertFailsWith<IllegalArgumentException>{ArchivePathPolicy.validate("/etc/passwd")};assertFailsWith<IllegalArgumentException>{ArchivePathPolicy.validate("C:/Windows")}}
}
