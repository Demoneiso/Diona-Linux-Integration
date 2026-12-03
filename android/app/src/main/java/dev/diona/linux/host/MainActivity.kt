package dev.diona.linux.host

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { Dashboard() } } } }
}
private data class ProbeResult(val root:Boolean,val module:Boolean,val abi:String,val detail:String)

@Composable private fun Dashboard() {
 var result by remember { mutableStateOf<ProbeResult?>(null) }; var busy by remember { mutableStateOf(false) }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
  Text("Diona Linux",style=MaterialTheme.typography.headlineLarge)
  Text("Linux userspace for Android · ARM64",style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Text("Runtime status",style=MaterialTheme.typography.titleLarge)
   Text(if(result==null)"Not checked" else if(result!!.module)"KernelSU module detected" else "Module not detected",style=MaterialTheme.typography.titleMedium)
   Text("The Debian root filesystem and process runtime are not part of this development build.",color=MaterialTheme.colorScheme.onSurfaceVariant)
   if(busy) CircularProgressIndicator()
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    Button(onClick={busy=true;Executors.newSingleThreadExecutor().execute{val p=probe();android.os.Handler(android.os.Looper.getMainLooper()).post{result=p;busy=false}}},enabled=!busy){Text("Check device")}
    OutlinedButton(onClick={result=null},enabled=!busy){Text("Reset")}
   }
  } }
  Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   Text("Device checks",style=MaterialTheme.typography.titleLarge)
   Text("Root access: "+(result?.let{if(it.root)"available" else "not granted"}?:"unknown"))
   Text("KernelSU module: "+(result?.let{if(it.module)"present" else "not found"}?:"unknown"))
   Text("ABI: "+(result?.abi?:android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()))
   if(result!=null) Text(result!!.detail,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  } }
  Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
   Text("Development build",style=MaterialTheme.typography.titleLarge)
   Text("This app currently performs a read-only environment probe. Package installation, desktop launching, graphical sessions and the Debian runtime are not implemented yet.")
  } }
  Spacer(Modifier.height(12.dp))
 }
}

private fun probe():ProbeResult {
 val abi=android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
 return try {
  val p=ProcessBuilder("su","-c","id -u; test -d /data/adb/modules/diona_linux_integration && echo module-present || echo module-absent").redirectErrorStream(true).start()
  if(!p.waitFor(5,TimeUnit.SECONDS)){p.destroyForcibly();return ProbeResult(false,false,abi,"Root probe timed out")}
  val output=p.inputStream.bufferedReader().use{it.readText()}.trim();val lines=output.lines()
  ProbeResult(p.exitValue()==0&&lines.firstOrNull()=="0",lines.any{it=="module-present"},abi,if(output.isBlank())"No response from su" else output)
 } catch(e:Exception){ProbeResult(false,false,abi,e.javaClass.simpleName+": "+(e.message?:"probe failed"))}
}
