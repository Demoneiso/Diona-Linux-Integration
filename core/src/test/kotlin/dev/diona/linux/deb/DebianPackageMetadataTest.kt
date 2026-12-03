package dev.diona.linux.deb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
class DebianPackageMetadataTest {
 @Test fun mapsRequiredAndOptionalFields(){val p=DebianControlParser.parseSingle("Package: demo-app\nVersion: 1:2.4-3\nArchitecture: arm64\nInstalled-Size: 1024\nDepends: libc6 (>= 2.35)\nDescription: Example package\n");val m=DebianPackageMetadata.from(p);assertEquals("demo-app",m.packageName);assertEquals("arm64",m.architecture);assertEquals(1024L,m.installedSizeKiB);assertEquals("libc6 (>= 2.35)",m.depends)}
 @Test fun rejectsInvalidPackageName(){val p=DebianControlParser.parseSingle("Package: Bad_Name\nVersion: 1.0\nArchitecture: arm64");assertFailsWith<IllegalArgumentException>{DebianPackageMetadata.from(p)}}
}
