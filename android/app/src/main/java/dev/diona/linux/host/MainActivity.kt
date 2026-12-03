package dev.diona.linux.host

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.diona.linux.deb.DebPackageInspector
import dev.diona.linux.deb.DebianPackageMetadata
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme{Surface(Modifier.fillMaxSize()){Dashboard()}}}}}
private data class ProbeResult(val root:Boolean,val module:Boolean,val abi:String,val selinux:String,val chroot:Boolean,val mountNamespace:Boolean,val droidspaces:Boolean,val droidspacesDaemon:Boolean,val droidspacesPath:String,val freeKb:Long,val detail:String)

@Composable private fun Dashboard(){
 var result by remember{mutableStateOf<ProbeResult?>(null)};var busy by remember{mutableStateOf(false)}
 var packageInfo by remember{mutableStateOf<DebianPackageMetadata?>(null)};var importBusy by remember{mutableStateOf(false)};var importError by remember{mutableStateOf<String?>(null)}
 var rootfsArchiveUri by remember{mutableStateOf<Uri?>(null)};var rootfsChecksumUri by remember{mutableStateOf<Uri?>(null)}
 var rootfsBusy by remember{mutableStateOf(false)};var rootfsMessage by remember{mutableStateOf<String?>(null)};var rootfsError by remember{mutableStateOf<String?>(null)}
 val context=LocalContext.current
 val executor=remember{Executors.newSingleThreadExecutor()};DisposableEffect(Unit){onDispose{executor.shutdownNow()}}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null){importBusy=true;importError=null;executor.execute{
   val inspected=runCatching{val stream=context.contentResolver.openInputStream(uri)?:error("Cannot open selected file");stream.use{DebPackageInspector.inspect(readBounded(it))}}
   android.os.Handler(android.os.Looper.getMainLooper()).post{inspected.onSuccess{packageInfo=it}.onFailure{packageInfo=null;importError=it.message?:"Failed to inspect Debian package"};importBusy=false}
  }}
 }
 val rootfsArchivePicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->rootfsArchiveUri=uri;rootfsError=null}
 val rootfsChecksumPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->rootfsChecksumUri=uri;rootfsError=null}
 fun installRootfs(){
  val archiveUri=rootfsArchiveUri?:return
  val checksumUri=rootfsChecksumUri?:return
  rootfsBusy=true;rootfsError=null;rootfsMessage=null
  executor.execute{
   val installed=runCatching{
    val checksumStream=context.contentResolver.openInputStream(checksumUri)?:error("Cannot open checksum file")
    val checksumText=checksumStream.use{readBounded(it,4096).toString(Charsets.UTF_8)}
    val sha256=checksumText.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    require(Regex("(?i)^[0-9a-f]{64}$").matches(sha256)){"Checksum file must contain a SHA-256 hash"}
    val archiveFile=File(context.cacheDir,"diona-debian-rootfs.tar.gz")
    try{
     val source=context.contentResolver.openInputStream(archiveUri)?:error("Cannot open rootfs archive")
     source.use{input->FileOutputStream(archiveFile).use{output->copyBounded(input,output,1024L*1024*1024)}}
     val helper="/data/adb/modules/diona_linux_integration/bin/diona-rootfs"
     val command=helper+" install "+shellQuote(archiveFile.absolutePath)+" "+shellQuote(sha256)
     val process=ProcessBuilder("su","-c",command).redirectErrorStream(true).start()
     if(!process.waitFor(20,TimeUnit.MINUTES)){process.destroyForcibly();error("Rootfs installation timed out")}
     val output=process.inputStream.bufferedReader().use{it.readText()}
     if(process.exitValue()!=0)error(output.ifBlank{"Rootfs installer failed"})
     output.ifBlank{"Debian ARM64 rootfs installed"}
    }finally{archiveFile.delete()}
   }
   android.os.Handler(android.os.Looper.getMainLooper()).post{
    installed.onSuccess{rootfsMessage=it;rootfsArchiveUri=null;rootfsChecksumUri=null}
      .onFailure{rootfsError=it.message?:"Rootfs installation failed"}
    rootfsBusy=false
   }
  }
 }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  Text("Diona Linux",style=MaterialTheme.typography.headlineLarge)
  Text("Linux userspace for Android · ARM64",style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Runtime status",style=MaterialTheme.typography.titleLarge)
   Text(if(result==null)"Not checked" else if(result!!.module)"KernelSU module detected" else "Module not detected",style=MaterialTheme.typography.titleMedium)
   Text("Debian rootfs and Linux process execution are experimental and have not been validated on the target device.",color=MaterialTheme.colorScheme.onSurfaceVariant)
   if(busy)CircularProgressIndicator()
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    Button(onClick={busy=true;executor.execute{val p=probe();android.os.Handler(android.os.Looper.getMainLooper()).post{result=p;busy=false}}},enabled=!busy){Text("Check device")}
    OutlinedButton(onClick={result=null},enabled=!busy){Text("Reset")}
   }
  }}
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Device capabilities",style=MaterialTheme.typography.titleLarge)
   Text("Root: "+(result?.let{if(it.root)"available" else "not granted"}?:"unknown"))
   Text("Module: "+(result?.let{if(it.module)"present" else "not found"}?:"unknown"))
   Text("DroidSpaces runtime: "+(result?.let{if(it.droidspaces)"detected" else "not detected"}?:"unknown"))
   Text("DroidSpaces daemon: "+(result?.let{if(it.droidspacesDaemon)"running" else "not detected"}?:"unknown"))
   result?.droidspacesPath?.let{Text("Runtime path: "+it,style=MaterialTheme.typography.bodySmall)}
   Text("ABI: "+(result?.abi?:android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()))
   Text("SELinux: "+(result?.selinux?:"unknown"))
   Text("chroot binary: "+(result?.let{if(it.chroot)"present" else "missing"}?:"unknown"))
   Text("Mount namespaces: "+(result?.let{if(it.mountNamespace)"available" else "unavailable"}?:"unknown"))
   Text("Free /data: "+(result?.let{if(it.freeKb>0)String.format(Locale.ROOT,"%.1f GiB",it.freeKb/1024.0/1024.0)else"unknown"}?:"unknown"))
   if(result!=null)Text(result!!.detail,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }}
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Debian rootfs",style=MaterialTheme.typography.titleLarge)
   Text("Select the ARM64 rootfs tarball and its .sha256 file from the GitHub Actions artifact. The app verifies the checksum through the native root helper before staging and activating the rootfs. KernelSU module installation and root access are required.",color=MaterialTheme.colorScheme.onSurfaceVariant)
   OutlinedButton(onClick={rootfsArchivePicker.launch(arrayOf("*/*"))},enabled=!rootfsBusy){Text(if(rootfsArchiveUri==null)"Choose rootfs .tar.gz" else "Rootfs archive selected")}
   OutlinedButton(onClick={rootfsChecksumPicker.launch(arrayOf("text/plain","*/*"))},enabled=!rootfsBusy){Text(if(rootfsChecksumUri==null)"Choose .sha256 file" else "Checksum selected")}
   Button(onClick={installRootfs()},enabled=!rootfsBusy&&rootfsArchiveUri!=null&&rootfsChecksumUri!=null){Text("Install Debian rootfs")}
   if(rootfsBusy)CircularProgressIndicator()
   if(rootfsMessage!=null)Text(rootfsMessage!!,color=MaterialTheme.colorScheme.primary)
   if(rootfsError!=null)Text(rootfsError!!,color=MaterialTheme.colorScheme.error)
  }}
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text("Debian package inspection",style=MaterialTheme.typography.titleLarge)
   Text("Read package metadata from a .deb archive. This previews the package only; it does not install it.",color=MaterialTheme.colorScheme.onSurfaceVariant)
   Button(onClick={picker.launch(arrayOf("*/*"))},enabled=!importBusy){Text("Select .deb file")}
   if(importBusy)CircularProgressIndicator()
   if(importError!=null)Text(importError!!,color=MaterialTheme.colorScheme.error)
   if(packageInfo!=null){
    Text(packageInfo!!.packageName,style=MaterialTheme.typography.titleMedium)
    Text("Version: "+packageInfo!!.version.value)
    Text("Architecture: "+packageInfo!!.architecture)
    packageInfo!!.section?.let{Text("Section: "+it)}
    packageInfo!!.installedSizeKiB?.let{Text("Installed size: "+it+" KiB")}
    packageInfo!!.description?.let{Text(it)}
    packageInfo!!.depends?.let{Text("Depends: "+it)}
    packageInfo!!.preDepends?.let{Text("Pre-Depends: "+it)}
   }
  }}
  Card(Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   Text("Development build",style=MaterialTheme.typography.titleLarge)
   Text("Debian package installation, dependency resolution, Android launcher integration and Linux graphical windows are not implemented. The chroot runner is not a full container and shares the Android kernel and network namespace.")
  }}
  Spacer(Modifier.height(12.dp))
 }
}

private fun readBounded(input:InputStream,maxBytes:Int=256*1024*1024):ByteArray{
 val out=ByteArrayOutputStream();val buffer=ByteArray(8192);var total=0
 while(true){val n=input.read(buffer);if(n<0)break;if(n==0)continue;total+=n;require(total<=maxBytes){"Selected file exceeds the inspection limit"};out.write(buffer,0,n)}
 return out.toByteArray()
}
private fun copyBounded(input:InputStream,output:OutputStream,maxBytes:Long){
 val buffer=ByteArray(64*1024);var total=0L
 while(true){val n=input.read(buffer);if(n<0)break;if(n==0)continue;total+=n;require(total<=maxBytes){"Rootfs archive exceeds the 1 GiB limit"};output.write(buffer,0,n)}
}
private fun shellQuote(value:String):String="'"+value.replace("'","'\\''")+"'"

private fun probe():ProbeResult{
 val abi=android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
 val command="if [ -x /data/adb/modules/diona_linux_integration/bin/diona-probe ]; then /data/adb/modules/diona_linux_integration/bin/diona-probe; else echo uid=0; echo module=0; echo selinux=unknown; echo chroot=0; echo mount_namespace=0; echo data_free_kb=0; fi"
 return try{
  val p=ProcessBuilder("su","-c",command).redirectErrorStream(true).start()
  if(!p.waitFor(10,TimeUnit.SECONDS)){p.destroyForcibly();return ProbeResult(false,false,abi,"unknown",false,false,false,false,"not-found",0,"Root probe timed out")}
  val output=p.inputStream.bufferedReader().use{it.readText()}.trim()
  val values=output.lines().mapNotNull{line->val at=line.indexOf('=');if(at>0)line.substring(0,at) to line.substring(at+1)else null}.toMap()
  ProbeResult(values["uid"]=="0",values["module"]=="1",values["abi"]?:abi,values["selinux"]?:"unknown",values["chroot"]=="1",values["mount_namespace"]=="1",values["droidspaces_binary"]=="1",values["droidspaces_daemon"]=="1",values["droidspaces_path"]?:"not-found",values["data_free_kb"]?.toLongOrNull()?:0,if(output.isBlank())"No response from su"else output)
 }catch(e:Exception){ProbeResult(false,false,abi,"unknown",false,false,false,false,"not-found",0,e.javaClass.simpleName+": "+(e.message?:"probe failed"))}
}
