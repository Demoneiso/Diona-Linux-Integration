package dev.diona.linux.deb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
class DebArchiveReaderTest {
 private fun member(name:String,payload:String):ByteArray {val data=payload.toByteArray();val h=(name.padEnd(16)+"0".padEnd(12)+"0".padEnd(6)+"0".padEnd(6)+"100644".padEnd(8)+data.size.toString().padEnd(10)+96.toChar()+"\n").toString().toByteArray();return h+data+if(data.size%2==1)byteArrayOf(10)else byteArrayOf()}
 @Test fun readsDebMemberNames(){val a="!<arch>\n".toByteArray()+member("debian-binary/","2.0\n")+member("control.tar.xz/","c")+member("data.tar.xz/","d");assertEquals(listOf("debian-binary","control.tar.xz","data.tar.xz"),DebArchiveReader.inspect(a).map{it.name})}
 @Test fun rejectsTraversal(){val a="!<arch>\n".toByteArray()+member("../evil/","x");assertFailsWith<DebArchiveException>{DebArchiveReader.inspect(a)}}
 @Test fun rejectsTruncated(){assertFailsWith<DebArchiveException>{DebArchiveReader.inspect("!<arch>\nshort".toByteArray())}}
}
