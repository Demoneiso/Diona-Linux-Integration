package dev.diona.linux.deb

/** Debian version comparison following dpkg's epoch/upstream/revision ordering rules. */
data class DebianVersion(val value:String):Comparable<DebianVersion> {
 private val epoch:String
 private val upstream:String
 private val revision:String
 init {
  require(value.isNotBlank()&&value.none(Char::isWhitespace)){"Invalid Debian version: "+value}
  val e=value.split(':',limit=2)
  if(e.size==2){require(e[0].isNotEmpty()&&e[0].all(Char::isDigit)){"Invalid epoch"};epoch=e[0]}else epoch="0"
  val rest=e.last();val dash=rest.lastIndexOf('-')
  upstream=if(dash>=0)rest.substring(0,dash)else rest
  revision=if(dash>=0)rest.substring(dash+1)else "0"
  require(upstream.isNotEmpty()&&upstream.first().isDigit()){"Invalid upstream version"}
  require(revision.isNotEmpty()){"Empty Debian revision"}
 }
 override fun compareTo(other:DebianVersion):Int {
  compareNumeric(epoch,other.epoch).takeIf{it!=0}?.let{return it}
  comparePart(upstream,other.upstream).takeIf{it!=0}?.let{return it}
  return comparePart(revision,other.revision)
 }
 override fun toString()=value
 private fun order(c:Char?):Int=when(c){'~'->-1;null->0;else->if(c.isLetter())c.code else c.code+256}
 private fun comparePart(a:String,b:String):Int {
  var i=0;var j=0
  while(i<a.length||j<b.length){
   while((i<a.length&&!a[i].isDigit())||(j<b.length&&!b[j].isDigit())){
    val ac=if(i<a.length)a[i]else null;val bc=if(j<b.length)b[j]else null
    val diff=order(ac).compareTo(order(bc));if(diff!=0)return diff
    if(i<a.length&&!a[i].isDigit())i++
    if(j<b.length&&!b[j].isDigit())j++
   }
   while(i<a.length&&a[i]=='0')i++
   while(j<b.length&&b[j]=='0')j++
   val ai=i;val bj=j
   while(i<a.length&&a[i].isDigit())i++
   while(j<b.length&&b[j].isDigit())j++
   val al=i-ai;val bl=j-bj
   if(al!=bl)return al.compareTo(bl)
   val digits=a.substring(ai,i).compareTo(b.substring(bj,j));if(digits!=0)return digits
  }
  return 0
 }
 private fun compareNumeric(a:String,b:String):Int {val x=a.trimStart('0').ifEmpty{"0"};val y=b.trimStart('0').ifEmpty{"0"};return x.length.compareTo(y.length).takeIf{it!=0}?:x.compareTo(y)}
}
