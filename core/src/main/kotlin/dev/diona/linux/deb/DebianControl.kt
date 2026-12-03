package dev.diona.linux.deb

data class DebianControlParagraph internal constructor(private val values: Map<String, String>) {
 operator fun get(field: String): String? = values[field.lowercase()]
 fun require(field: String): String = get(field) ?: throw DebianControlException("Missing required field: " + field)
 fun fields(): Map<String, String> = values.toMap()
}
class DebianControlException(message: String) : IllegalArgumentException(message)
object DebianControlParser {
 private val fieldName = Regex("^[A-Za-z0-9][A-Za-z0-9-]*$")
 fun parse(input: String): List<DebianControlParagraph> {
  val result = mutableListOf<DebianControlParagraph>(); val fields = linkedMapOf<String, StringBuilder>(); var previousKey: String? = null
  fun flush() { if (fields.isNotEmpty()) { result += DebianControlParagraph(fields.mapValues { it.value.toString() }); fields.clear() }; previousKey = null }
  input.replace("\r\n", "\n").replace('\r', '\n').lineSequence().forEachIndexed { index, raw ->
   if (raw.isEmpty()) { flush(); return@forEachIndexed }; if (raw.startsWith('#')) return@forEachIndexed
   if (raw.startsWith(' ') || raw.startsWith('\t')) { val key = previousKey ?: throw DebianControlException("Orphan continuation at line " + (index + 1)); fields.getValue(key).append('\n').append(raw.drop(1)); return@forEachIndexed }
   val colon = raw.indexOf(':'); if (colon <= 0) throw DebianControlException("Malformed field at line " + (index + 1))
   val name = raw.substring(0, colon); if (!fieldName.matches(name)) throw DebianControlException("Invalid field name at line " + (index + 1))
   val key = name.lowercase(); if (fields.containsKey(key)) throw DebianControlException("Duplicate field: " + name)
   fields[key] = StringBuilder(raw.substring(colon + 1).trimStart()); previousKey = key
  }
  flush(); return result
 }
 fun parseSingle(input: String): DebianControlParagraph { val p = parse(input); if (p.size != 1) throw DebianControlException("Expected one paragraph, found " + p.size); return p.single() }
}
