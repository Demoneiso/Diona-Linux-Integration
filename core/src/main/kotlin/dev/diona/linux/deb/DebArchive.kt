package dev.diona.linux.deb

data class ArMember(val name:String,val offset:Long,val size:Long)
class DebArchiveException(message:String):IllegalArgumentException(message)

/** Strict bounded reader for the ar container used by Debian .deb files; never extracts data. */
object DebArchiveReader {
 private val magic="!<arch>\n".toByteArray(Charsets.US_ASCII);private const val HEADER=60
 fun inspect(bytes:ByteArray):List<ArMember>{
  if(bytes.size<magic.size||!bytes.copyOfRange(0,magic.size).contentEquals(magic))throw DebArchiveException("Invalid ar magic")
  val out=mutableListOf<ArMember>();var p=magic.size
  while(p<bytes.size){if(out.size>=4096)throw DebArchiveException("Too many ar members");if(bytes.size-p<HEADER)throw DebArchiveException("Truncated ar header")
   val h=bytes.copyOfRange(p,p+HEADER).toString(Charsets.US_ASCII);if(h.substring(58,60)!=96.toChar().toString()+"\n")throw DebArchiveException("Invalid ar trailer")
   val raw=h.substring(0,16).trim();val name=raw.removeSuffix("/")
   if(name.isEmpty()||name=="/"||name=="//"||name.startsWith("#1/")||name.contains(".."))throw DebArchiveException("Unsupported ar member name: "+raw)
   val size=h.substring(48,58).trim().toLongOrNull()?.takeIf{it>=0}?:throw DebArchiveException("Invalid member size")
   val offset=p.toLong()+HEADER;val end=offset+size;if(end<offset||end>bytes.size.toLong())throw DebArchiveException("Truncated member: "+name)
   if(out.any{it.name==name})throw DebArchiveException("Duplicate member: "+name)
   out+=ArMember(name,offset,size);p=end.toInt()+(size.toInt() and 1);if(p>bytes.size)throw DebArchiveException("Missing ar alignment byte")
  }
  if(out.none{it.name=="debian-binary"}||out.none{it.name.startsWith("control.tar")}||out.none{it.name.startsWith("data.tar")})throw DebArchiveException("Missing required Debian archive member")
  return out
 }
 fun readMember(bytes:ByteArray,member:ArMember):ByteArray {
  require(member.offset>=0&&member.size>=0&&member.size<=bytes.size.toLong()&&member.offset<=bytes.size.toLong()-member.size){"Member descriptor is outside archive"}
  require(member.size<=Int.MAX_VALUE){"Member is too large for in-memory reader"}
  return bytes.copyOfRange(member.offset.toInt(),(member.offset+member.size).toInt())
 }
}
