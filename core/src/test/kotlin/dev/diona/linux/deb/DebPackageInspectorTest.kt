package dev.diona.linux.deb

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.tukaani.xz.LZMA2Options
import org.tukaani.xz.XZOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DebPackageInspectorTest {
 private fun octal(value:Int,length:Int):ByteArray{
  val s=value.toString(8).padStart(length-1,'0')+0.toChar()
  return s.toByteArray().copyOf(length)
 }
 private fun tarFile(name:String,data:ByteArray):ByteArray{
  val h=ByteArray(512)
  name.toByteArray().copyInto(h,0)
  octal(420,8).copyInto(h,100);octal(0,8).copyInto(h,108);octal(0,8).copyInto(h,116)
  octal(data.size,12).copyInto(h,124);octal(0,12).copyInto(h,136)
  ByteArray(8){32}.copyInto(h,148);h[156]='0'.code.toByte()
  "ustar".toByteArray().copyInto(h,257);h[262]=0;"00".toByteArray().copyInto(h,263)
  val sum=h.sumOf{it.toInt() and 0xff}
  ("%06o".format(sum)+0.toChar()+" ").toByteArray().copyInto(h,148)
  val padding=ByteArray((512-data.size%512)%512)
  return h+data+padding+ByteArray(1024)
 }
 private fun gzip(data:ByteArray):ByteArray{
  val out=ByteArrayOutputStream();GZIPOutputStream(out).use{it.write(data)};return out.toByteArray()
 }
 private fun xz(data:ByteArray):ByteArray{
  val out=ByteArrayOutputStream();XZOutputStream(out,LZMA2Options()).use{it.write(data)};return out.toByteArray()
 }
 private fun arMember(name:String,data:ByteArray):ByteArray{
  val header=((name+"/").padEnd(16)+"0".padEnd(12)+"0".padEnd(6)+"0".padEnd(6)+"100644".padEnd(8)+data.size.toString().padEnd(10)+96.toChar()+10.toChar()).toByteArray()
  return header+data+if(data.size%2==1)byteArrayOf(10)else byteArrayOf()
 }
 private fun deb(control:String,compression:String="gz"):ByteArray{
  val rawControl=tarFile("./control",control.toByteArray())
  val controlTar=if(compression=="xz")xz(rawControl)else gzip(rawControl)
  val dataTar=gzip(tarFile("./",byteArrayOf()))
  return "!<arch>".toByteArray()+byteArrayOf(10)+arMember("debian-binary","2.0\n".toByteArray())+arMember("control.tar."+compression,controlTar)+arMember("data.tar.gz",dataTar)
 }
 private fun sampleControl()=listOf("Package: demo-app","Version: 1:2.4-3","Architecture: arm64","Description: Demo package","Depends: libc6 (>= 2.35)","").joinToString("\n")
 @Test fun readsControlMetadataFromDeb(){
  val metadata=DebPackageInspector.inspect(deb(sampleControl()))
  assertEquals("demo-app",metadata.packageName);assertEquals("1:2.4-3",metadata.version.value)
  assertEquals("arm64",metadata.architecture);assertEquals("libc6 (>= 2.35)",metadata.depends)
 }
 @Test fun readsXzCompressedControlArchive(){assertEquals("demo-app",DebPackageInspector.inspect(deb(sampleControl(),"xz")).packageName)}
 @Test fun rejectsUnsupportedCompression(){
  val ar="!<arch>".toByteArray()+byteArrayOf(10)+arMember("debian-binary","2.0\n".toByteArray())+arMember("control.tar.zst",byteArrayOf(1))+arMember("data.tar.zst",byteArrayOf(1))
  assertFailsWith<DebArchiveException>{DebPackageInspector.inspect(ar)}
 }
}
