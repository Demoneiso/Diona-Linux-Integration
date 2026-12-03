package dev.diona.linux.deb

import org.tukaani.xz.XZInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream

/** Inspects a Debian .deb archive and reads its control metadata; it never installs or extracts it. */
object DebPackageInspector {
 fun inspect(bytes:ByteArray):DebianPackageMetadata {
  val members=DebArchiveReader.inspect(bytes)
  val binary=DebArchiveReader.readMember(bytes,members.single{it.name=="debian-binary"}).toString(Charsets.US_ASCII)
  if(binary!="2.0\n")throw DebArchiveException("Unsupported debian-binary version: "+binary.trim())
  val control=members.single{it.name.startsWith("control.tar")}
  val compressed=DebArchiveReader.readMember(bytes,control)
  val stream:InputStream=when {
   control.name.endsWith(".xz")->XZInputStream(ByteArrayInputStream(compressed))
   control.name.endsWith(".gz")->GZIPInputStream(ByteArrayInputStream(compressed))
   control.name=="control.tar"->ByteArrayInputStream(compressed)
   else->throw DebArchiveException("Unsupported control archive compression: "+control.name)
  }
  val controlBytes=stream.use{TarArchiveReader.readFile(it,"control")}
  val paragraph=DebianControlParser.parseSingle(controlBytes.toString(Charsets.UTF_8))
  return DebianPackageMetadata.from(paragraph)
 }
}
