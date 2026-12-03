package dev.diona.linux.deb

data class DebianPackageMetadata(
 val packageName:String,
 val version:DebianVersion,
 val architecture:String,
 val description:String?,
 val maintainer:String?,
 val section:String?,
 val installedSizeKiB:Long?,
 val depends:String?,
 val preDepends:String?,
) {
 companion object {
  private val packagePattern=Regex("^[a-z0-9][a-z0-9+.-]+$")
  private val architecturePattern=Regex("^[a-z0-9][a-z0-9-]*$")
  fun from(paragraph:DebianControlParagraph):DebianPackageMetadata {
   val name=paragraph.require("Package");require(packagePattern.matches(name)){"Invalid Debian package name: "+name}
   val architecture=paragraph.require("Architecture");require(architecturePattern.matches(architecture)||architecture=="all"){"Invalid architecture: "+architecture}
   val size=paragraph["Installed-Size"]?.toLongOrNull()?.takeIf{it>=0} ?: if(paragraph["Installed-Size"]==null)null else throw IllegalArgumentException("Invalid Installed-Size")
   return DebianPackageMetadata(name,DebianVersion(paragraph.require("Version")),architecture,paragraph["Description"],paragraph["Maintainer"],paragraph["Section"],size,paragraph["Depends"],paragraph["Pre-Depends"])
  }
 }
}
