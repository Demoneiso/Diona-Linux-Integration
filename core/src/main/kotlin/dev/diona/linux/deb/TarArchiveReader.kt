package dev.diona.linux.deb

import java.io.InputStream

/** Reads a single regular file from a tar stream without extracting filesystem entries. */
object TarArchiveReader {
 private const val BLOCK=512
 private const val MAX_ENTRIES=20000
 private const val MAX_EXPANDED_BYTES=64L*1024*1024
 fun readFile(input:InputStream,targetPath:String,maxFileBytes:Int=16*1024*1024):ByteArray {
  val target=ArchivePathPolicy.validate(targetPath);var found:ByteArray?=null;var entries=0;var expanded=0L
  while(true){
   val header=ByteArray(BLOCK);val read=readBlock(input,header)
   if(read==0)throw DebArchiveException("Missing tar end-of-archive marker")
   if(read!=BLOCK)throw DebArchiveException("Truncated tar header")
   if(header.all{it.toInt()==0})break
   if(++entries>MAX_ENTRIES)throw DebArchiveException("Too many tar entries")
   verifyChecksum(header)
   val name=field(header,0,100);val prefix=field(header,345,155);val full=if(prefix.isEmpty())name else prefix+"/"+name
   val normalized=try{ArchivePathPolicy.validate(full)}catch(e:IllegalArgumentException){throw DebArchiveException("Unsafe tar path: "+full)}
   val size=parseOctal(header,124,12);if(size<0)throw DebArchiveException("Negative tar entry size")
   val padding=(BLOCK-(size%BLOCK))%BLOCK
   val blockCost=BLOCK.toLong()+size+padding
   if(blockCost<0||blockCost>MAX_EXPANDED_BYTES-expanded)throw DebArchiveException("Tar archive exceeds expanded-size limit")
   expanded+=blockCost
   val type=header[156].toInt().toChar()
   if(normalized==target&&(type=='0'||type==0.toChar())){
    if(found!=null)throw DebArchiveException("Duplicate tar entry: "+target)
    if(size>maxFileBytes)throw DebArchiveException("Tar entry exceeds size limit")
    val data=ByteArray(size.toInt());readFully(input,data);found=data
   }else skipFully(input,size)
   skipFully(input,padding)
  }
  return found?:throw DebArchiveException("Missing tar entry: "+target)
 }
 private fun field(bytes:ByteArray,start:Int,length:Int):String{var end=start;while(end<start+length&&bytes[end].toInt()!=0)end++;return bytes.copyOfRange(start,end).toString(Charsets.UTF_8)}
 private fun parseOctal(bytes:ByteArray,start:Int,length:Int):Long{
  if((bytes[start].toInt() and 0x80)!=0)throw DebArchiveException("Base-256 tar sizes are unsupported")
  val raw=bytes.copyOfRange(start,start+length).toString(Charsets.US_ASCII).trim(' ',0.toChar())
  if(raw.isEmpty())return 0
  return raw.trimStart('0').ifEmpty{"0"}.toLongOrNull(8)?:throw DebArchiveException("Invalid tar size field")
 }
 private fun verifyChecksum(header:ByteArray){
  val expected=parseOctal(header,148,8);var actual=0L
  header.forEachIndexed{index,b->actual+=(if(index in 148..155)32 else b.toInt() and 0xff).toLong()}
  if(expected!=actual)throw DebArchiveException("Tar header checksum mismatch")
 }
 private fun readBlock(input:InputStream,buffer:ByteArray):Int{var total=0;while(total<buffer.size){val n=input.read(buffer,total,buffer.size-total);if(n<0)break;if(n==0)continue;total+=n};return total}
 private fun readFully(input:InputStream,buffer:ByteArray){var p=0;while(p<buffer.size){val n=input.read(buffer,p,buffer.size-p);if(n<0)throw DebArchiveException("Truncated tar file data");if(n==0)continue;p+=n}}
 private fun skipFully(input:InputStream,count:Long){var remaining=count;val scratch=ByteArray(8192);while(remaining>0){val n=input.read(scratch,0,minOf(scratch.size.toLong(),remaining).toInt());if(n<0)throw DebArchiveException("Truncated tar padding or data");if(n==0)continue;remaining-=n}}
}
