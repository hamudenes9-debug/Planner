package tr.hotstudio.mailer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF272422)
private val Coral = Color(0xFFE85D3F)
private val Paper = Color(0xFFFFF8F4)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Coral, background = Paper, surface = Color.White)) { MailerScreen(this) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MailerScreen(activity: FragmentActivity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var locked by remember { mutableStateOf(SecureConfig.get(context, "pin").isNotEmpty()) }
    var pin by remember { mutableStateOf("") }
    var intent by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(MailContent.templates.first()) }
    var recipient by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(selected.subject) }
    var body by remember { mutableStateOf(selected.body) }
    var email by remember { mutableStateOf(SecureConfig.get(context, "email")) }
    var appPassword by remember { mutableStateOf(SecureConfig.get(context, "app_password")) }
    var status by remember { mutableStateOf("Çevrimdışı niyet algılama hazır · 200 senaryo · 19 şablon") }
    var tab by remember { mutableIntStateOf(0) }

    if (locked) {
        Column(Modifier.fillMaxSize().background(Paper).padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Güvenli kilit", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(12.dp)); Text("PIN kodunuzu girin", color = Ink)
            OutlinedTextField(pin, { pin = it.take(8) }, label = { Text("PIN") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation())
            Button(onClick = { if (pin == SecureConfig.get(context, "pin")) locked = false else status = "PIN hatalı" }) { Text("Aç") }
            TextButton(onClick = {
                val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { locked = false }
                })
                prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("HotStudio Mailer").setSubtitle("Biyometrik kilidi aç").setNegativeButtonText("İptal").build())
            }) { Text("Biyometriyle aç") }
            Text(status)
        }
        return
    }
    Scaffold(topBar = { TopAppBar(title = { Column { Text("HotStudio", fontWeight = FontWeight.Bold, color = Ink); Text("MAILER  /  STUDIO TOOLS", style = MaterialTheme.typography.labelSmall, color = Coral) } }, actions = { TextButton(onClick = { locked = true }) { Text("KİLİT") } }) }, bottomBar = {
        NavigationBar(containerColor = Color.White) {
            listOf("Oluştur", "Senaryolar", "Ayarlar").forEachIndexed { index, label -> NavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = { Text(listOf("✉", "✦", "⚙")[index]) }, label = { Text(label) }) }
        }
    }) { padding ->
        when (tab) {
            0 -> LazyColumn(Modifier.fillMaxSize().background(Paper).padding(padding).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Spacer(Modifier.height(4.dp)); Text("İyi günler, yaratıcı.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink); Text("Düşünceni yaz, taslağın hazır olsun.", color = Color.Gray) }
                item { Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE8DF)), shape = RoundedCornerShape(18.dp)) { Column(Modifier.padding(16.dp)) { Text("NE YAZMAK İSTİYORSUN?", style = MaterialTheme.typography.labelMedium, color = Coral); OutlinedTextField(intent, { intent = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Örn. nazikçe toplantı talep et") }, minLines = 2); Button(onClick = { selected = MailContent.detectIntent(intent); subject = selected.subject; body = selected.body; status = "Önerilen şablon: ${selected.title}" }) { Text("Niyetimi anla") } } } }
                item { Text("E-POSTA TASLAĞI", style = MaterialTheme.typography.labelMedium, color = Coral) }
                item { OutlinedTextField(recipient, { recipient = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Alıcı e-posta") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true) }
                item { OutlinedTextField(subject, { subject = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Konu") }, singleLine = true) }
                item { OutlinedTextField(body, { body = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 150.dp), label = { Text("Mesaj") }) }
                item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = {
                    if (recipient.isBlank()) { status = "Alıcı e-posta adresini girin." } else scope.launch {
                        status = "E-posta gönderiliyor…"
                        try { withContext(Dispatchers.IO) { SmtpSender.send(context, recipient, subject, body) }; status = "E-posta başarıyla gönderildi." }
                        catch (e: Exception) { status = "Gönderilemedi: ${e.localizedMessage ?: "ayarları kontrol edin"}" }
                    }
                }) { Text("Gönder") }; OutlinedButton(onClick = {
                    if (recipient.isBlank()) status = "Önce alıcı adresini girin." else {
                        context.getSharedPreferences("mail_queue", 0).edit().putString("to", recipient).putString("subject", subject).putString("body", body).apply()
                        MailWorker.schedule(context); status = "Gönderim işi arka plan için sıraya alındı."
                    }
                }) { Text("Arka plana al") } } }
                item { Text(status, color = Coral); Spacer(Modifier.height(8.dp)) }
                item { TextButton(onClick = { selected = MailContent.templates.random(); subject = selected.subject; body = selected.body }) { Text("Başka bir şablon öner") } }
            }
            1 -> LazyColumn(Modifier.fillMaxSize().background(Paper).padding(padding).padding(16.dp)) {
                item { Text("200 SENARYO", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink); Text("Bir senaryoya dokunarak niyet taslağına aktar.", color = Color.Gray); Spacer(Modifier.height(10.dp)) }
                items(MailContent.scenarios) { scenario -> Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = { intent = scenario.substringAfter(": "); selected = MailContent.detectIntent(intent); subject = selected.subject; body = selected.body; tab = 0 }, colors = CardDefaults.cardColors(containerColor = Color.White)) { Text(scenario, Modifier.padding(14.dp), color = Ink) } }
            }
            else -> LazyColumn(Modifier.fillMaxSize().background(Paper).padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Text("GÜVENLİ AYARLAR", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink); Text("Bilgiler cihazda şifreli saklanır. Gmail uygulama şifresi kullanın; normal hesap şifrenizi girmeyin.", color = Color.Gray) }
                item { OutlinedTextField(email, { email = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Gmail adresi") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true) }
                item { OutlinedTextField(appPassword, { appPassword = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Gmail uygulama şifresi") }, visualTransformation = PasswordVisualTransformation(), singleLine = true) }
                item { Button(onClick = { SecureConfig.set(context, "email", email.trim()); SecureConfig.set(context, "app_password", appPassword); status = "Güvenli ayarlar kaydedildi." }) { Text("Ayarları şifreli kaydet") } }
                item { Divider(); Text("Uygulama PIN'i", style = MaterialTheme.typography.titleMedium, color = Ink) }
                item { OutlinedTextField(pin, { pin = it.take(8) }, label = { Text("Yeni PIN (4–8 rakam)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation()) }
                item { Button(onClick = { if (pin.length >= 4) { SecureConfig.set(context, "pin", pin); status = "PIN kaydedildi. Uygulamayı kilitleyip deneyin." } else status = "PIN en az 4 rakam olmalı." }) { Text("PIN'i ayarla") } }
                item { Text(status, color = Coral) }
            }
        }
    }
}
