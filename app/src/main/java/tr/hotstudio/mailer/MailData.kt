package tr.hotstudio.mailer

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import java.util.Properties
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

 data class MailTemplate(val title: String, val subject: String, val body: String)

object MailContent {
    private val bases = listOf(
        "İş birliği teklifi" to "Merhaba, çalışmalarınızı ilgiyle takip ediyoruz. Birlikte üretilebilecek bir proje hakkında görüşmek isteriz. Uygun olduğunuz zamanı paylaşabilir misiniz?",
        "Proje sunumu" to "Merhaba, yeni projemizi kısaca sizinle paylaşmak isteriz. Detayları konuşmak için kısa bir görüşme planlayabilir miyiz?",
        "Toplantı talebi" to "Merhaba, gündemimizdeki konuları değerlendirmek üzere bir toplantı rica ediyoruz. Size uygun gün ve saatleri iletebilir misiniz?",
        "Teklif takibi" to "Merhaba, ilettiğimiz teklif hakkında geri bildiriminizi rica ederiz. Sorularınız olursa memnuniyetle yanıtlarız.",
        "Teşekkür" to "Merhaba, zamanınız ve değerli geri bildiriminiz için çok teşekkür ederiz. Birlikte çalışmayı umuyoruz.",
        "Tanışma" to "Merhaba, ben HotStudio ekibinden yazıyorum. Çalışmalarınızı gördüm; tanışıp olası iş birliği fırsatlarını konuşmak isterim.",
        "Bilgi talebi" to "Merhaba, hizmetleriniz ve çalışma süreciniz hakkında biraz daha bilgi alabilir miyim? Uygun olduğunuzda detayları paylaşmanızı rica ederim.",
        "Randevu onayı" to "Merhaba, görüşmemizi teyit etmek isterim. Belirttiğimiz tarih ve saat sizin için hâlâ uygun mudur?",
        "Teslim bildirimi" to "Merhaba, üzerinde çalıştığımız dosyaları ekte iletiyorum. İncelemenizin ardından görüşlerinizi paylaşabilir misiniz?",
        "Nazik hatırlatma" to "Merhaba, önceki mesajımı nazikçe hatırlatmak istedim. Uygun olduğunuzda dönüşünüzü bekliyorum.",
        "Gecikme bilgilendirmesi" to "Merhaba, süreçteki gecikme için özür dileriz. Güncel planımızı ve yeni teslim tarihini en kısa sürede paylaşacağız.",
        "Fiyat teklifi" to "Merhaba, talebiniz doğrultusunda hazırladığımız fiyat teklifini aşağıda bilgilerinize sunuyoruz. Detayları görüşmeye hazırız.",
        "Etkinlik daveti" to "Merhaba, sizi yaklaşan etkinliğimize davet etmekten mutluluk duyarız. Katılım durumunuzu bildirmenizi rica ederiz.",
        "İş başvurusu" to "Merhaba, ekibinizdeki fırsatlarla ilgileniyorum. Deneyimimin katkı sağlayabileceğini düşünüyorum; özgeçmişimi değerlendirmenize sunarım.",
        "Geri bildirim" to "Merhaba, hizmetimizi değerlendirmek için birkaç dakikanızı ayırabilir misiniz? Görüşleriniz bizim için çok değerli.",
        "Şikâyet yanıtı" to "Merhaba, yaşadığınız sorun için üzgünüz. Konuyu inceliyoruz ve çözüm için sizinle en kısa sürede iletişime geçeceğiz.",
        "İş ortaklığı" to "Merhaba, kurumlarımız arasında verimli bir iş ortaklığı kurulabileceğini düşünüyoruz. Olası çalışma alanlarını görüşmek isteriz.",
        "Ödeme hatırlatması" to "Merhaba, vadesi yaklaşan ödemeniz için nazik bir hatırlatma yapmak isteriz. Ödeme durumunu teyit edebilir misiniz?",
        "Kapanış" to "Merhaba, görüşmemiz için tekrar teşekkür ederim. Değerlendirmenizi bekliyor, iyi çalışmalar diliyorum."
    )
    val templates: List<MailTemplate> = bases.map { (title, body) -> MailTemplate(title, title, body) }
    val scenarios: List<String> = listOf("İlk kez iş birliği önermek", "Bir müşteriyle toplantı ayarlamak", "Teklif sonrası nazikçe takip etmek", "Proje teslimini bildirmek", "Gecikme için özür dilemek", "Etkinliğe davet göndermek", "Bilgi ve fiyat istemek", "İş başvurusu yapmak", "Geri bildirim istemek", "Ödeme durumunu hatırlatmak").let { seeds ->
        (0 until 200).map { i -> "Senaryo ${i + 1}: ${seeds[i % seeds.size]}" }
    }

    fun detectIntent(text: String): MailTemplate {
        val q = text.lowercase()
        val keywords = listOf(
            listOf("iş birliği", "ortaklık", "partner") to 0, listOf("proje", "sunum") to 1,
            listOf("toplantı", "görüşme", "randevu") to 2, listOf("teklif", "fiyat") to 11,
            listOf("teşekkür", "sağ ol") to 4, listOf("tanış", "ilk kez") to 5,
            listOf("bilgi", "sor", "öğren") to 6, listOf("randevu", "teyit") to 7,
            listOf("teslim", "dosya", "ek") to 8, listOf("hatırlat", "dönüş") to 9,
            listOf("gecik", "özür") to 10, listOf("etkinlik", "davet") to 12,
            listOf("başvur", "iş ilan") to 13, listOf("geri bildirim", "anket") to 14,
            listOf("şikâyet", "şikayet", "sorun") to 15, listOf("ödeme", "fatura") to 17
        )
        val match = keywords.firstOrNull { (words, _) -> words.any(q::contains) }?.second ?: 0
        return templates[match]
    }
}

object SecureConfig {
    private fun prefs(context: Context) = EncryptedSharedPreferences.create(
        "mailer_secure", MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC), context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
    fun get(context: Context, key: String) = prefs(context).getString(key, "") ?: ""
    fun set(context: Context, key: String, value: String) { prefs(context).edit().putString(key, value).apply() }
}

object SmtpSender {
    fun send(context: Context, to: String, subject: String, body: String) {
        val user = SecureConfig.get(context, "email")
        val password = SecureConfig.get(context, "app_password").replace(" ", "")
        require(user.isNotBlank() && password.isNotBlank()) { "Önce Gmail ve uygulama şifresini ayarlayın." }
        val props = Properties().apply {
            put("mail.smtp.host", "smtp.gmail.com"); put("mail.smtp.port", "465")
            put("mail.smtp.auth", "true"); put("mail.smtp.ssl.enable", "true")
            put("mail.smtp.connectiontimeout", "15000"); put("mail.smtp.timeout", "15000")
        }
        val session = Session.getInstance(props, object : javax.mail.Authenticator() {
            override fun getPasswordAuthentication() = PasswordAuthentication(user, password)
        })
        val message = MimeMessage(session).apply {
            setFrom(InternetAddress(user)); setRecipients(Message.RecipientType.TO, InternetAddress.parse(to))
            setSubject(subject, "UTF-8"); setText(body, "UTF-8")
        }
        Transport.send(message)
    }
}
