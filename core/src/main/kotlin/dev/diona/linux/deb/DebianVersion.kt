package dev.diona.linux.deb
/** Debian version comparison using epoch, upstream version and revision. */
data class DebianVersion(val value: String) : Comparable<DebianVersion> {
 private val epoch: String; private val upstream: String; private val revision: String
 init { require(value.isNotBlank() && value.none(Char::isWhitespace)) { "Invalid version: " + value }; val e=value.split(':',limit=2); if(e.size==2){require(e[0].isNotEmpty()&&e[0].all(Char::isDigit));epoch=e[0]}else epoch="0"; val rest=e.last();val d=rest.lastIndexOf('-');upstream=if(d>=0)rest.substring(0,d)else rest;revision=if(d>=0)rest.substring(d+1)else "0";require(upstream.isNotEmpty()) }
 override fun compareTo(other: DebianVersion): Int { compareNumeric(epoch,other.epoch).takeIf{it!=0}?.let{return it};comparePart(upstream,other.upstream).takeIf{it!=0}?.let{return it};return comparePart(revision,other.revision) }
 override fun toString()=value
 private fun order(c:Char?):Int=when(c){'~'->-1;null->0;else->if(c.isLetter())c.code else c.code+256}
 private fun zero(s:String,start:Int):Int{var p=start;while(p<s.length&&s[p]=='0')p++;return p}
 private fun comparePart(a:String,b:String):Int { var i=0;var j=0;while(i<a.length||j<b.length){while((i<a.length&&!a[i].isDigit())||(j<b.length&&!b[j].isDigit())){val x=if(i<a.length&&!a[i].isDigit())a[i]else null;val y=if(j<b.length&&!b[j].isDigit())b[j]else null;val d=order(x).compareTo(order(y));if(d!=0)return d;if(x!=null)i++;if(y!=null)j++};val ai=zero(a,i);val bj=zero(b,j);i=ai;j=bj;while(i<a.length&&a[i].isDigit()&&j<b.length&&b[j].isDigit()){i++;j++};val al=i-ai;val bl=j-bj;if(al!=bl)return al.compareTo(bl);val n=a.substring(ai,i).compareTo(b.substring(bj,j));if(n!=0)return n};return 0 }
 private fun compareNumeric(a:String,b:String):Int {val x=a.trimStart('0').ifEmpty{"0"};val y=b.trimStart('0').ifEmpty{"0"};return x.length.compareTo(y.length).takeIf{it!=0}?:x.compareTo(y)}
}
