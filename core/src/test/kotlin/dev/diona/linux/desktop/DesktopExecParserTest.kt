package dev.diona.linux.desktop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
class DesktopExecParserTest {
 @Test fun tokenizesQuotesWithoutShell(){val args=DesktopExecParser.expand("/usr/bin/editor \"a file.txt\"",DesktopExecContext("Editor"));assertEquals(listOf("/usr/bin/editor","a file.txt"),args)}
 @Test fun expandsFileCodes(){val args=DesktopExecParser.expand("/usr/bin/viewer %F",DesktopExecContext("Viewer",files=listOf("/tmp/a","/tmp/b")));assertEquals(listOf("/usr/bin/viewer","/tmp/a","/tmp/b"),args)}
 @Test fun expandsIconAndName(){val args=DesktopExecParser.expand("/usr/bin/app --title=%c %i %%",DesktopExecContext("A title","demo-icon"));assertEquals(listOf("/usr/bin/app","--title=A title","--icon","demo-icon","%"),args)}
 @Test fun rejectsUnknownCodes(){assertFailsWith<DesktopExecException>{DesktopExecParser.expand("/bin/app %Z",DesktopExecContext("App"))}}
}
