package com.muhzil.creativecontenpro

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Navy = Color(0xFF101827)
private val NavyCard = Color(0xFF1B293B)
private val Gold = Color(0xFFFFC857)
private val WhiteText = Color(0xFFF4F5F7)
private val MutedText = Color(0xFFB5C0CE)

private const val GEMINI_MODEL = "gemini-3.8-flash"
private const val GEMINI_ENDPOINT =
    "https://generativelanguage.googleapis.com/v1beta/models/$GEMINI_MODEL:generateContent"

private const val MAX_IMAGE_BYTES = 7 * 1024 * 1024

private val httpClient = OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(180, TimeUnit.SECONDS)
    .writeTimeout(60, TimeUnit.SECONDS)
    .callTimeout(180, TimeUnit.SECONDS)
    .build()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MuhzilApp() }
    }
}

@Composable
fun MuhzilApp() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val prefs = remember {
        context.getSharedPreferences(
            "muhzil_settings",
            Context.MODE_PRIVATE
        )
    }

    var productName by remember { mutableStateOf("") }
    var apiKey by remember {
        mutableStateOf(prefs.getString("gemini_key", "") ?: "")
    }

    var showApiKey by remember { mutableStateOf(false) }
    var theme by remember { mutableStateOf("Casual Lifestyle") }
    var motion by remember { mutableStateOf("Natural movement") }
    var duration by remember { mutableStateOf("10 detik") }
    var ratio by remember { mutableStateOf("9:16") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    var result by remember { mutableStateOf("") }
    var sections by remember {
        mutableStateOf(emptyList<Pair<String, String>>())
    }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        imageUri = uri
        errorMessage = ""
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            secondary = Gold,
            background = Navy,
            surface = NavyCard,
            onPrimary = Navy,
            onBackground = WhiteText,
            onSurface = WhiteText
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Navy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "MUHZIL",
                            color = Gold,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "CREATIVE CONTEN PRO",
                            color = WhiteText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "AI Content & Prompt Generator",
                            color = MutedText,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = { showSettings = !showSettings },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyCard
                        )
                    ) {
                        Text("⚙", color = Gold, fontSize = 20.sp)
                    }
                }

                Spacer(Modifier.height(22.dp))

                if (showSettings) {
                    SettingsCard(
                        apiKey = apiKey,
                        onApiKeyChange = { apiKey = it },
                        showApiKey = showApiKey,
                        onToggleVisibility = {
                            showApiKey = !showApiKey
                        },
                        onSave = {
                            prefs.edit()
                                .putString("gemini_key", apiKey.trim())
                                .apply()
                            showSettings = false
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                }

                SectionTitle("01", "INFORMASI PRODUK")

                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nama produk") },
                    placeholder = {
                        Text("Contoh: Sepatu olahraga")
                    },
                    singleLine = true,
                    colors = fieldColors()
                )

                Spacer(Modifier.height(18.dp))
                SectionTitle("02", "PILIH KONSEP KONTEN")

                Text("Tema visual", color = MutedText, fontSize = 13.sp)

                ChoiceDropdown(
                    selected = theme,
                    options = listOf(
                        "Sporty Cycling",
                        "Elegant Fashion",
                        "Casual Lifestyle",
                        "Cinematic",
                        "Futuristic",
                        "Romantic",
                        "Adventure"
                    ),
                    onSelected = { theme = it }
                )

                Spacer(Modifier.height(12.dp))

                Text("Gaya gerakan", color = MutedText, fontSize = 13.sp)

                ChoiceDropdown(
                    selected = motion,
                    options = listOf(
                        "Natural movement",
                        "Walking naturally",
                        "Turning and interacting",
                        "Product demonstration",
                        "Dynamic cinematic movement",
                        "Elegant slow movement",
                        "Sporty energetic movement"
                    ),
                    onSelected = { motion = it }
                )

                Spacer(Modifier.height(12.dp))

                Text("Durasi video", color = MutedText, fontSize = 13.sp)

                ChoiceDropdown(
                    selected = duration,
                    options = listOf(
                        "5 detik",
                        "10 detik",
                        "15 detik"
                    ),
                    onSelected = { duration = it }
                )

                Spacer(Modifier.height(12.dp))

                Text("Rasio gambar", color = MutedText, fontSize = 13.sp)

                ChoiceDropdown(
                    selected = ratio,
                    options = listOf("9:16", "16:9", "1:1"),
                    onSelected = { ratio = it }
                )

                Spacer(Modifier.height(18.dp))
                SectionTitle("03", "GAMBAR REFERENSI")

                Text(
                    "Pilih gambar untuk referensi identitas wajah dan kacamata.",
                    color = MutedText,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (imageUri == null)
                            "Pilih gambar referensi"
                        else
                            "Ganti gambar referensi",
                        color = Gold
                    )
                }

                imageUri?.let { uri ->
                    Spacer(Modifier.height(10.dp))

                    AsyncImage(
                        model = uri,
                        contentDescription = "Gambar referensi",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )

                    TextButton(
                        onClick = { imageUri = null }
                    ) {
                        Text("Hapus gambar", color = Gold)
                    }
                }

                Text(
                    "Jika gambar dipilih, gambar tersebut akan dikirim " +
                        "bersama prompt ke Gemini. Identitas wajah dan " +
                        "kacamata akan dijadikan acuan.",
                    color = MutedText,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        when {
                            productName.isBlank() -> {
                                errorMessage =
                                    "Isi nama produk terlebih dahulu."
                            }

                            apiKey.isBlank() -> {
                                errorMessage =
                                    "Masukkan API key Gemini di pengaturan."
                                showSettings = true
                            }

                            else -> {
                                errorMessage = ""
                                result = ""
                                sections = emptyList()
                                loading = true

                                scope.launch {
                                    try {
                                        val prompt = buildCreativePrompt(
                                            productName = productName.trim(),
                                            theme = theme,
                                            motion = motion,
                                            duration = duration,
                                            ratio = ratio
                                        )

                                        val generated = withContext(
                                            Dispatchers.IO
                                        ) {
                                            generateWithGemini(
                                                context = context,
                                                apiKey = apiKey.trim(),
                                                prompt = prompt,
                                                imageUri = imageUri
                                            )
                                        }

                                        result = generated
                                        sections = parseSections(generated)

                                        if (sections.isEmpty()) {
                                            errorMessage =
                                                "Hasil diterima, tetapi format bagian belum terbaca."
                                        }
                                    } catch (e: Exception) {
                                        errorMessage =
                                            e.message
                                                ?: "Terjadi kesalahan saat menghubungi Gemini."
                                    } finally {
                                        loading = false
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold,
                        contentColor = Navy
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (loading)
                            "SEDANG MEMBUAT PROMPT..."
                        else
                            "GENERATE CREATIVE CONTENT",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (loading) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Gold
                    )
                    Text(
                        "Gemini sedang mengembangkan ide dan prompt...",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                }

                if (errorMessage.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        errorMessage,
                        color = Color(0xFFFF8585),
                        fontSize = 13.sp
                    )
                }

                if (result.isNotBlank()) {
                    Spacer(Modifier.height(24.dp))
                    SectionTitle("04", "HASIL GENERATOR")

                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(result))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold,
                            contentColor = Navy
                        )
                    ) {
                        Text("SALIN SEMUA HASIL")
                    }

                    if (sections.isNotEmpty()) {
                        sections.forEach { (title, content) ->
                            OutputCard(
                                title = title,
                                content = content,
                                onCopy = {
                                    clipboard.setText(
                                        AnnotatedString(content)
                                    )
                                }
                            )
                        }
                    } else {
                        OutputCard(
                            title = "HASIL GEMINI",
                            content = result,
                            onCopy = {
                                clipboard.setText(
                                    AnnotatedString(result)
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(28.dp))
                HorizontalDivider(color = NavyCard)
                Spacer(Modifier.height(12.dp))

                Text(
                    "MUHZIL CREATIVE CONTEN PRO",
                    color = Gold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Create ideas. Build stories. Make content.",
                    color = MutedText,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun SectionTitle(number: String, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 10.dp)
    ) {
        Text(
            number,
            color = Gold,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp
        )
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            color = WhiteText,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun ChoiceDropdown(
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = WhiteText
            )
        ) {
            Text(selected, modifier = Modifier.weight(1f))
            Text("⌄", color = Gold)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(NavyCard)
                .heightIn(max = 300.dp)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, color = WhiteText) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsCard(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    showApiKey: Boolean,
    onToggleVisibility: () -> Unit,
    onSave: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = NavyCard
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "PENGATURAN GEMINI API",
                color = Gold,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = apiKey,
                onValueChange = onApiKeyChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Gemini API Key") },
                placeholder = { Text("Masukkan API key") },
                singleLine = true,
                visualTransformation =
                    if (showApiKey)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                colors = fieldColors()
            )

            TextButton(onClick = onToggleVisibility) {
                Text(
                    if (showApiKey)
                        "Sembunyikan API key"
                    else
                        "Tampilkan API key",
                    color = Gold
                )
            }

            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy
                )
            ) {
                Text("SIMPAN PENGATURAN")
            }

            Text(
                "API key disimpan secara lokal di perangkat. " +
                    "Jangan bagikan API key kepada orang lain.",
                color = MutedText,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun OutputCard(
    title: String,
    content: String,
    onCopy: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = NavyCard
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    title,
                    color = Gold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )

                TextButton(onClick = onCopy) {
                    Text("SALIN", color = Gold)
                }
            }

            Text(
                content.trim(),
                color = WhiteText,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = WhiteText,
    unfocusedTextColor = WhiteText,
    focusedBorderColor = Gold,
    unfocusedBorderColor = MutedText,
    focusedLabelColor = Gold,
    unfocusedLabelColor = MutedText,
    cursorColor = Gold
)

/*
 * Membaca gambar dari URI Android lalu mengubahnya menjadi Base64.
 * Gambar dikirim menggunakan inline_data pada permintaan Gemini.
 */
private suspend fun readReferenceImage(
    context: Context,
    uri: Uri
): Pair<String, String> = withContext(Dispatchers.IO) {
    val mimeType = context.contentResolver.getType(uri)
        ?: "image/jpeg"

    if (!mimeType.startsWith("image/")) {
        throw Exception("File referensi harus berupa gambar.")
    }

    val bytes = context.contentResolver
        .openInputStream(uri)
        ?.use { it.readBytes() }
        ?: throw Exception("Gambar referensi tidak dapat dibaca.")

    if (bytes.isEmpty()) {
        throw Exception("Gambar referensi kosong.")
    }

    if (bytes.size > MAX_IMAGE_BYTES) {
        throw Exception(
            "Ukuran gambar terlalu besar. Gunakan gambar maksimal 7 MB."
        )
    }

    val base64 = Base64.encodeToString(
        bytes,
        Base64.NO_WRAP
    )

    Pair(mimeType, base64)
}

private suspend fun generateWithGemini(
    context: Context,
    apiKey: String,
    prompt: String,
    imageUri: Uri?
): String = withContext(Dispatchers.IO) {

    val parts = JSONArray()

    parts.put(
        JSONObject().put("text", prompt)
    )

    if (imageUri != null) {
        val (mimeType, base64Image) =
            readReferenceImage(context, imageUri)

        parts.put(
            JSONObject().put(
                "inline_data",
                JSONObject().apply {
                    put("mime_type", mimeType)
                    put("data", base64Image)
                }
            )
        )
    }

    val requestJson = JSONObject().apply {
        put(
            "contents",
            JSONArray().put(
                JSONObject().apply {
                    put("parts", parts)
                }
            )
        )

        put(
            "generationConfig",
            JSONObject().apply {
                put("temperature", 0.9)
                put("maxOutputTokens", 8192)
            }
        )
    }

    val body = requestJson.toString().toRequestBody(
        "application/json; charset=utf-8".toMediaType()
    )

    val request = Request.Builder()
        .url(GEMINI_ENDPOINT)
        .addHeader("x-goog-api-key", apiKey)
        .addHeader("Content-Type", "application/json")
        .post(body)
        .build()

    httpClient.newCall(request).execute().use { response ->
        val responseText = response.body?.string().orEmpty()

        if (!response.isSuccessful) {
            val message = try {
                JSONObject(responseText)
                    .getJSONObject("error")
                    .optString("message", responseText)
            } catch (_: Exception) {
                responseText
            }

            throw Exception(
                "Gemini API (${response.code}): $message"
            )
        }

        val json = JSONObject(responseText)

        val candidates = json.optJSONArray("candidates")
            ?: throw Exception(
                "Gemini tidak mengembalikan hasil. Periksa respons API."
            )

        if (candidates.length() == 0) {
            val feedback = json.optJSONObject("promptFeedback")
                ?.optString("blockReason")
                .orEmpty()

            throw Exception(
                if (feedback.isNotBlank())
                    "Permintaan diblokir: $feedback"
                else
                    "Hasil Gemini kosong."
            )
        }

        val content = candidates
            .getJSONObject(0)
            .optJSONObject("content")
            ?: throw Exception("Konten hasil Gemini tidak ditemukan.")

        val responseParts = content.optJSONArray("parts")
            ?: throw Exception("Bagian teks tidak ditemukan.")

        val output = StringBuilder()

        for (i in 0 until responseParts.length()) {
            output.append(
                responseParts.getJSONObject(i)
                    .optString("text", "")
            )
        }

        output.toString().trim().ifBlank {
            throw Exception("Gemini menghasilkan teks kosong.")
        }
    }
}

private fun parseSections(
    text: String
): List<Pair<String, String>> {
    val tags = listOf(
        "IDEA",
        "TRIPLE_HOOK",
        "DIALOGUE_10S",
        "VOICE_DIRECTION",
        "EXPRESSION_LIP_SYNC",
        "CREATIVE_VARIATION",
        "IMAGE_PROMPT",
        "VIDEO_PROMPT",
        "QUALITY_CONTROL"
    )

    val labels = mapOf(
        "IDEA" to "IDE KONTEN",
        "TRIPLE_HOOK" to "TRIPLE HOOK",
        "DIALOGUE_10S" to "DIALOG 10 DETIK",
        "VOICE_DIRECTION" to "ARAHAN SUARA",
        "EXPRESSION_LIP_SYNC" to "EKSPRESI & LIP SYNC",
        "CREATIVE_VARIATION" to "VARIASI KREATIF",
        "IMAGE_PROMPT" to "IMAGE PROMPT",
        "VIDEO_PROMPT" to "VIDEO PROMPT",
        "QUALITY_CONTROL" to "QUALITY CONTROL"
    )

    val results = mutableListOf<Pair<String, String>>()

    tags.forEach { tag ->
        val start = "[$tag]"
        val startIndex = text.indexOf(
            start,
            ignoreCase = true
        )

        if (startIndex >= 0) {
            val contentStart = startIndex + start.length
            var contentEnd = text.length

            tags.forEach { nextTag ->
                val nextIndex = text.indexOf(
                    "[$nextTag]",
                    startIndex + start.length,
                    ignoreCase = true
                )

                if (nextIndex >= 0 && nextIndex < contentEnd) {
                    contentEnd = nextIndex
                }
            }

            val content = text
                .substring(contentStart, contentEnd)
                .trim()

            if (content.isNotBlank()) {
                results.add(
                    (labels[tag] ?: tag) to content
                )
            }
        }
    }

    return results
}

private fun buildCreativePrompt(
    productName: String,
    theme: String,
    motion: String,
    duration: String,
    ratio: String
): String {
    return """
Anda adalah tim kreatif profesional yang terdiri dari sutradara
komunikasi manusia, penulis naskah, sutradara gerakan, sinematografer,
ahli prompt gambar, dan ahli prompt video.

Kembangkan konsep konten promosi visual yang kreatif, unik, realistis,
dan memiliki kualitas produksi profesional.

INFORMASI:
Nama produk: $productName
Tema: $theme
Preferensi gerakan: $motion
Durasi: $duration
Rasio: $ratio

A. HUMAN COMMUNICATION DIRECTOR
- Gunakan bahasa Indonesia sehari-hari yang alami.
- Kalimat harus mudah diucapkan dan tidak terasa seperti membaca iklan.
- Hindari bahasa berbunga-bunga, berlebihan, dan hard selling.
- Jangan membuat klaim manfaat, spesifikasi, atau fakta produk yang tidak diberikan.
- Jangan membuat ajakan membeli atau CTA.
- Sebutkan nama produk secara jelas dan wajar.

B. TRIPLE HOOK
Buat tiga pilihan pembuka yang berbeda:
1. Hook berbasis rasa penasaran.
2. Hook berbasis situasi sehari-hari.
3. Hook berbasis pengalaman atau pengamatan manusia.
Setiap hook harus singkat, kuat, dan tidak berlebihan.

C. DIALOGUE
Buat dialog sesuai durasi $duration.
Untuk durasi 10 detik, target sekitar 18–22 kata.
Sesuaikan jumlah kata dengan durasi lain.
Dialog harus terdengar seperti percakapan manusia, bukan suara iklan.
Berikan ruang untuk jeda dan artikulasi yang wajar.

D. HUMAN SPEECH DIRECTOR
Tentukan:
- Karakter suara.
- Kecepatan bicara.
- Intonasi.
- Penekanan kata.
- Jeda alami.
- Emosi yang sesuai.
Hindari suara robotik, monoton, dan terlalu bersemangat.

E. HUMAN MOTION INTELLIGENCE
Rancang gerakan manusia yang masuk akal:
- Postur tubuh seimbang.
- Gerakan kepala dan bahu alami.
- Ekspresi wajah hidup tetapi tidak berlebihan.
- Gerakan mata dan kedipan wajar.
- Gerakan tangan dan jari dengan anatomi benar.
- Hindari tangan kaku, jari menyatu, atau gerakan berulang.
- Rambut dan pakaian bereaksi secara alami terhadap gerakan.
- Sisipkan momen diam yang alami.
- Transisi gerakan harus halus dan tidak patah-patah.

F. ACTION AND PHYSICAL INTERACTION ENGINE
Tentukan interaksi fisik yang relevan dengan produk.
Setiap sentuhan, pegangan, langkah, dan perubahan posisi harus memiliki
tujuan yang jelas.
Pastikan objek tidak menembus tubuh atau tangan.
Jaga ukuran dan posisi objek tetap konsisten.
Hindari gerakan yang tidak memiliki alasan.

G. CINEMATIC CAMERA INTELLIGENCE
Tentukan sudut, jarak, framing, dan gerakan kamera.
Kamera bergerak dengan tujuan visual yang jelas.
Gunakan pergerakan kamera yang halus dan stabil.
Hindari zoom mendadak, perspektif berubah tanpa alasan, dan kamera
yang bergerak berlebihan.
Komposisi harus tetap memperhatikan produk dan subjek.

H. SCENE AND TEMPORAL CONTINUITY
Bagi adegan menjadi tiga fase:
1. Awal: pembukaan dan gerakan awal yang meyakinkan.
2. Pengembangan: interaksi, ekspresi, dan penyampaian dialog.
3. Akhir: penyelesaian gerakan dengan pose yang natural.
Jaga kesinambungan posisi tubuh, objek, arah pandang, dan kamera.

I. ENVIRONMENT AND LIGHTING INTELLIGENCE
Pilih lingkungan sesuai tema.
Gunakan pencahayaan realistis dan konsisten.
Warna kulit dan warna produk harus tetap wajar.
Hindari perubahan cahaya mendadak, bayangan yang tidak masuk akal,
dan latar yang berubah tanpa transisi.

J. REFERENCE IMAGE IDENTITY CONTROL
Jika pengguna menyertakan gambar referensi:
- Amati gambar referensi yang benar-benar dikirim.
- Pertahankan identitas wajah orang dalam gambar.
- Pertahankan ciri wajah dan bentuk wajah.
- Pertahankan kacamata yang dikenakan, termasuk bentuk dan karakteristiknya.
- Jangan mengganti wajah dengan orang lain.
- Rambut boleh diubah sesuai tema.
- Pakaian harus disesuaikan dengan tema dan boleh diganti sepenuhnya.
- Pose, latar, pencahayaan, dan komposisi boleh berubah.
- Jangan mempertahankan pakaian asli jika tidak sesuai tema.
Jika tidak ada gambar referensi, jangan mengarang bahwa ada identitas
wajah tertentu yang harus dipertahankan.

K. CREATIVE VARIATION DIRECTOR
Tema yang tersedia:
Sporty Cycling, Elegant Fashion, Casual Lifestyle, Cinematic,
Futuristic, Romantic, Adventure.
Sesuaikan gerakan dengan tema $theme dan preferensi $motion.
Hindari konsep generik dan pose yang selalu sama.
Ciptakan variasi visual yang punya karakter tersendiri.

L. IMAGE PROMPT ENGINEER
Buat prompt gambar dalam bahasa Inggris.
Prompt harus:
- Menghasilkan first frame yang kuat secara visual.
- Memiliki komposisi yang jelas.
- Menggunakan pakaian baru yang sesuai tema.
- Memiliki pose anatomis dan realistis.
- Memperhatikan ekspresi wajah dan arah pandang.
- Mempertahankan identitas wajah serta kacamata dari referensi.
- Menggunakan rasio $ratio.
- Mengutamakan gaya live action photorealistic.
- Menghindari anatomi cacat, jari berlebih, dan objek terdistorsi.

M. IMAGE-TO-VIDEO PROMPT ENGINEER
Buat prompt video dalam bahasa Inggris untuk fitur Video pada aplikasi Gemini.
Anggap gambar sumber sudah menentukan penampilan visual awal.
Fokus pada:
- Gerakan subjek yang realistis.
- Ekspresi wajah dan gerakan mata.
- Gerakan tangan dan interaksi fisik.
- Gerakan kamera.
- Perubahan lingkungan yang masuk akal.
- Kesinambungan adegan dari awal sampai akhir.
- Lip sync sesuai dialog.
- Gerakan yang tidak kaku dan tidak mekanis.
- Durasi $duration.
Jangan mendeskripsikan ulang seluruh gambar sumber secara berlebihan.
Jangan meminta perubahan identitas wajah atau kacamata.

N. PROMPT CONFLICT DETECTOR
Periksa apakah ada instruksi yang saling bertentangan.
Pastikan gerakan, kamera, dialog, durasi, dan adegan dapat dilakukan
secara bersamaan.
Perbaiki konflik sebelum memberikan hasil akhir.

O. QUALITY CONTROL
Periksa:
- Kealamian dialog.
- Kesesuaian tema.
- Konsistensi identitas wajah.
- Konsistensi kacamata.
- Kualitas gerakan manusia.
- Anatomi tangan dan jari.
- Kontinuitas objek dan lingkungan.
- Kualitas kamera.
- Kesesuaian durasi.
- Kualitas prompt gambar dan video.
Jangan menyatakan hasil sempurna jika masih ada keterbatasan.

P. FORMAT OUTPUT
Gunakan sembilan tag berikut secara berurutan.
Jangan menghilangkan tag dan jangan menggabungkan beberapa bagian.

[IDEA]
Konsep utama konten.

[TRIPLE_HOOK]
Tiga pilihan hook.

[DIALOGUE_10S]
Dialog sesuai durasi yang dipilih.

[VOICE_DIRECTION]
Arahan karakter dan cara berbicara.

[EXPRESSION_LIP_SYNC]
Ekspresi wajah, gerakan mulut, dan sinkronisasi dialog.

[CREATIVE_VARIATION]
Variasi visual dan gerakan sesuai tema.

[IMAGE_PROMPT]
Prompt gambar dalam bahasa Inggris.

[VIDEO_PROMPT]
Prompt image-to-video dalam bahasa Inggris.

[QUALITY_CONTROL]
Hasil pemeriksaan kualitas dan potensi keterbatasan.

Pastikan hasil kreatif, spesifik, realistis, dan siap digunakan.
""".trimIndent()
}
