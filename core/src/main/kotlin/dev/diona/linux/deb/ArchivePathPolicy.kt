package dev.diona.linux.deb

/** Path validation primitive for future tar extraction. It does not create files. */
object ArchivePathPolicy {
 fun validate(relativePath:String):String {
  require(relativePath.isNotEmpty()) { "Empty archive path" }
  require(relativePath.indexOf(0.toChar()) < 0) { "NUL in archive path" }
  require(!relativePath.startsWith('/') && !relativePath.startsWith('\\')) { "Absolute archive path" }
  require(!Regex("^[A-Za-z]:").containsMatchIn(relativePath)) { "Drive-qualified archive path" }
  val clean=relativePath.trimEnd('/')
  require(clean.isNotEmpty()) { "Empty archive path" }
  val parts=clean.split('/')
  require(parts.none{it==".."}) { "Archive path traversal" }
  require(parts.none{it.isEmpty()}) { "Empty path component" }
  return parts.filter{it!="."}.joinToString("/").ifEmpty { "." }
 }
}
