package dev.diona.linux.desktop

data class DesktopExecContext(val name:String,val icon:String?=null,val desktopFile:String?=null,val files:List<String> = emptyList(),val urls:List<String> = emptyList())
class DesktopExecException(message:String):IllegalArgumentException(message)

/** Expands a Desktop Entry Exec value into argv without invoking a shell. */
object DesktopExecParser {
 fun expand(exec:String,context:DesktopExecContext):List<String> {
  val tokens=tokenize(exec);if(tokens.isEmpty())throw DesktopExecException("Exec is empty")
  val out=mutableListOf<String>()
  tokens.forEach { token ->
   if(token=="%i"){context.icon?.let{out+="--icon";out+=it};return@forEach}
   val expanded=StringBuilder();var i=0
   while(i<token.length){val c=token[i++];if(c!='%'){expanded.append(c);continue};if(i>=token.length)throw DesktopExecException("Trailing field-code marker");val code=token[i++]
    when(code){'%'->expanded.append('%');'c'->expanded.append(context.name);'k'->expanded.append(context.desktopFile.orEmpty());'f','u'->{val value=if(code=='f')context.files.firstOrNull() else context.urls.firstOrNull();if(value!=null)expanded.append(value)};'F','U'->{val values=if(code=='F')context.files else context.urls;if(values.isNotEmpty()){if(token.length!=2)throw DesktopExecException("Multi-value field code must be a standalone argument");out+=values};};'d','D','n','N','v','m'->Unit;else->throw DesktopExecException("Unsupported field code: %"+code)}
   }
   if(expanded.isNotEmpty())out+=expanded.toString()
  }
  if(out.isEmpty()||out.first().isBlank())throw DesktopExecException("Exec does not contain an executable")
  return out
 }
 private fun tokenize(value:String):List<String>{val result=mutableListOf<String>();val token=StringBuilder();var quoted=false;var escaped=false;var started=false
  value.forEach{c->when{escaped->{token.append(c);escaped=false;started=true};c=='\\'->{escaped=true;started=true};c=='"'->{quoted=!quoted;started=true};c.isWhitespace()&&!quoted->{if(started){result+=token.toString();token.setLength(0);started=false}};else->{token.append(c);started=true}}}
  if(escaped)throw DesktopExecException("Trailing escape in Exec");if(quoted)throw DesktopExecException("Unclosed quote in Exec");if(started)result+=token.toString();return result
 }
}
