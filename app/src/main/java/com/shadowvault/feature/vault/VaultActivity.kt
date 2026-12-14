package com.shadowvault.feature.vault

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import com.shadowvault.ShadowVaultApp
import com.shadowvault.core.disguise.AliasSwitcher
import com.shadowvault.core.disguise.Disguise
import com.shadowvault.core.security.SecureActivity
import com.shadowvault.core.security.SessionManager
import com.shadowvault.core.security.VaultMode
import com.shadowvault.domain.model.VaultItem
import com.shadowvault.feature.sandbox.WebSandboxActivity
import kotlinx.coroutines.launch

class VaultActivity : SecureActivity() {

    private class PickAndDelete : ActivityResultContracts.OpenMultipleDocuments() {
        override fun createIntent(context: Context, input: Array<String>): Intent =
            super.createIntent(context, input).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val app = ShadowVaultApp.instance
        val mode = SessionManager.mode
        val vm: VaultViewModel = viewModel(factory = viewModelFactory { initializer { VaultViewModel(app.vaultRepo(mode)) } })
        val tabs = if (mode == VaultMode.REAL) listOf("Dosyalar", "Web", "Ayarlar") else listOf("Dosyalar", "Web")
        var tab by remember { mutableIntStateOf(0) }

        val picker = rememberLauncherForActivityResult(PickAndDelete()) { uris ->
            SessionManager.pickerInFlight = false
            if (uris.isNotEmpty()) vm.import(contentResolver, uris)
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Kasa") },
                    actions = { TextButton(onClick = { SessionManager.lock() }) { Text("Kilitle") } }
                )
            }
        ) { pad ->
            Column(Modifier.padding(pad)) {
                TabRow(selectedTabIndex = tab) {
                    tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
                }
                when (tab) {
                    0 -> FilesTab(vm) { SessionManager.pickerInFlight = true; picker.launch(arrayOf("*/*")) }
                    1 -> WebTab(mode)
                    else -> SettingsTab()
                }
            }
        }
    }
}

@Composable
private fun FilesTab(vm: VaultViewModel, onImport: () -> Unit) {
    val items by vm.items.collectAsState()
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Button(onClick = onImport, modifier = Modifier.fillMaxWidth()) { Text("Dosya ekle (orijinal silinmeye çalışılır)") }
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) Text("Kasa boş.")
        LazyColumn {
            items(items, key = { it.id }) { item -> FileRow(item,
                onOpen = { if (item.isImage) scope.launch { preview = vm.bitmap(item) } },
                onDelete = { vm.delete(item) }) }
        }
    }
    preview?.let { bmp ->
        AlertDialog(
            onDismissRequest = { preview = null },
            confirmButton = { TextButton(onClick = { preview = null }) { Text("Kapat") } },
            text = { Image(bmp.asImageBitmap(), contentDescription = null) }
        )
    }
}

@Composable
private fun FileRow(item: VaultItem, onOpen: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (item.isImage) "🖼️" else if (item.isVideo) "🎞️" else "📄", Modifier.padding(end = 12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, maxLines = 1)
            Text("${item.size / 1024} KB", style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = onDelete) { Text("Sil") }
    }
}

@Composable
private fun WebTab(mode: VaultMode) {
    val ctx = LocalContext.current
    val store = remember { ShadowVaultApp.instance.webStore(mode) }
    var apps by remember { mutableStateOf(store.list()) }
    var adding by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("İzole web uygulaması ekle") }
        LazyColumn {
            items(apps, key = { it.id }) { a ->
                Row(Modifier.fillMaxWidth().clickable {
                    ctx.startActivity(Intent(ctx, WebSandboxActivity::class.java).putExtra("id", a.id))
                }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(a.name); Text(a.url, style = MaterialTheme.typography.bodySmall) }
                    TextButton(onClick = {
                        store.remove(a.id); apps = store.list()
                        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))
                            runCatching { ProfileStore.getInstance().deleteProfile(a.profileName) } // çerez/depolama dahil silinir
                    }) { Text("Sil") }
                }
            }
        }
    }
    if (adding) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Web uygulaması") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Ad") }, singleLine = true)
                    OutlinedTextField(url, { url = it }, label = { Text("Adres (https://…)") }, singleLine = true)
                }
            },
            confirmButton = { TextButton(onClick = { if (url.isNotBlank()) { store.add(name, url.trim()); apps = store.list(); adding = false } }) { Text("Ekle") } }
        )
    }
}

@Composable
private fun SettingsTab() {
    val ctx = LocalContext.current
    val store = ShadowVaultApp.instance.pinStore
    var pin by remember { mutableStateOf("") }
    var panic by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var disguise by remember { mutableStateOf(AliasSwitcher.current(ctx)) }
    val kb = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(12) }, label = { Text("Yeni PIN") },
            keyboardOptions = kb, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        Button(onClick = { msg = if (store.setPin(pin)) "PIN güncellendi" else "Geçersiz PIN (4–12 hane, panik PIN'den farklı)"; pin = "" }) { Text("PIN'i kaydet") }

        OutlinedTextField(panic, { panic = it.filter(Char::isDigit).take(12) }, label = { Text("Yeni Panik PIN") },
            keyboardOptions = kb, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        Button(onClick = { msg = if (store.setPanicPin(panic)) "Panik PIN güncellendi" else "Geçersiz Panik PIN (PIN'den farklı olmalı)"; panic = "" }) { Text("Panik PIN'i kaydet") }
        if (msg.isNotEmpty()) Text(msg)

        Text("Kamuflaj (ikon + ad)", style = MaterialTheme.typography.titleMedium)
        Disguise.values().forEach { d ->
            Row(Modifier.fillMaxWidth().clickable { AliasSwitcher.apply(ctx, d); disguise = d }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = disguise == d, onClick = { AliasSwitcher.apply(ctx, d); disguise = d })
                Text(d.label)
            }
        }
    }
}
