# Dabi AI Chat App - Panduan Setup

## Deskripsi
Aplikasi Android AI Chat yang terhubung ke API termai.cc dengan AI bernama **Dabi**.
Fitur lengkap: markdown rendering, syntax highlighting, voice input, TTS, history chat, enkripsi API key.

---

## Spesifikasi Teknis
- **Bahasa**: Kotlin 100%
- **Min SDK**: 24 (Android 7.0)
- **Target SDK**: 34 (Android 14)
- **Arsitektur**: MVVM (ViewModel + StateFlow)
- **Database**: Room (lokal)
- **Networking**: Retrofit + OkHttp
- **Enkripsi**: EncryptedSharedPreferences (Android Keystore)
- **Markdown**: Markwon + Prism4j

---

## Langkah Setup di Android Studio

### 1. Import Project
1. Buka Android Studio
2. Pilih **File → Open**
3. Arahkan ke folder `AiChatApp`
4. Klik **OK**

### 2. Sinkronisasi Gradle
Tunggu Android Studio menyelesaikan Gradle sync otomatis.
Jika gagal, klik **File → Sync Project with Gradle Files**

### 3. Build Project
```
./gradlew assembleDebug
```
atau klik tombol **Run** di Android Studio.

---

## Konfigurasi API

### API Key Default
API Key default sudah dikonfigurasi: `Bell409`

Untuk mengganti:
1. Buka aplikasi
2. Tap ikon Settings (roda gigi) di toolbar
3. Masukkan API Key baru
4. Tap **Test Key** untuk memverifikasi
5. Tap **Simpan**

### Endpoint yang Digunakan
| Fungsi | Endpoint |
|--------|----------|
| Chat AI | `POST /api/chat/logic-bell?key={apiKey}` |
| Reset Sesi | `GET /api/chat/logic-bell/reset?id={userId}&key={apiKey}` |
| Text-to-Speech | `GET /api/text2speech/elevenlabs?text={text}&voice={voice}&key={apiKey}` |
| Cek Key | `GET /api/tools/key-checker?key={apiKey}` |

---

## Fitur Aplikasi

### Chat
- Kirim pesan teks ke AI Dabi
- Efek streaming (teks muncul bertahap)
- Tombol Stop untuk menghentikan streaming
- Long press bubble → menu (salin, hapus, bacakan)
- Tombol regenerate untuk generate ulang jawaban AI
- Reset sesi untuk menghapus konteks AI di server

### Markdown & Kode
- Render markdown lengkap (bold, italic, list, table, quote)
- Syntax highlighting untuk 15+ bahasa
- Tombol copy di setiap blok kode
- Scroll horizontal untuk kode panjang

### Voice
- Tap ikon mic → berbicara → teks otomatis masuk ke input
- TTS: AI membacakan jawabannya (aktifkan di Settings)
- Pilih dari 19+ suara ElevenLabs

### History
- Semua chat tersimpan otomatis di database lokal
- Pin chat penting
- Arsipkan chat
- Search di semua percakapan
- Hapus per chat atau semua sekaligus

### Keamanan
- API Key tersimpan dengan enkripsi Android Keystore
- App Lock: PIN atau Fingerprint
- Mode Incognito: chat tidak tersimpan

---

## Struktur Folder

```
app/src/main/java/com/example/aichat/
├── AiChatApplication.kt          ← Hilt app
├── data/
│   ├── api/
│   │   ├── ApiService.kt         ← Retrofit endpoints
│   │   └── ChatRequest.kt        ← Model request/response
│   ├── local/
│   │   ├── ChatDatabase.kt       ← Room database
│   │   └── ChatEntities.kt       ← Entity + DAO
│   └── repository/
│       └── ChatRepository.kt     ← Logic layer
├── di/
│   ├── NetworkModule.kt          ← Hilt network DI
│   └── DatabaseModule.kt         ← Hilt database DI
├── ui/
│   ├── chat/
│   │   ├── ChatActivity.kt
│   │   ├── ChatViewModel.kt
│   │   └── ChatAdapter.kt
│   ├── history/
│   │   ├── HistoryActivity.kt
│   │   └── HistoryViewModel.kt
│   ├── settings/
│   │   ├── SettingsActivity.kt
│   │   └── SettingsViewModel.kt
│   ├── splash/
│   │   └── SplashActivity.kt
│   └── lock/
│       └── AppLockActivity.kt
└── utils/
    ├── EncryptionManager.kt      ← Enkripsi API Key
    ├── MarkdownHelper.kt         ← Render markdown
    ├── TtsHelper.kt              ← Text-to-Speech
    ├── SpeechHelper.kt           ← Voice input
    ├── ExportHelper.kt           ← Ekspor chat
    └── UserIdManager.kt          ← Manage user ID
```

---

## Troubleshooting

### Error: "Prism4jGrammarLocator not found"
Jalankan:
```
./gradlew kaptDebugKotlin
```
File akan di-generate otomatis oleh kapt.

### Error: "EncryptedSharedPreferences"
Pastikan device/emulator menggunakan Android 6.0+ (API 23+).
Minimum SDK project ini adalah API 24 jadi seharusnya aman.

### Error: "Network timeout"
- Cek koneksi internet
- Pastikan `api.termai.cc` bisa diakses
- Cek API Key masih valid dan quota belum habis

### API Key tidak valid (401)
Buka Settings → masukkan API Key yang baru → Test Key → Simpan.

---

## Catatan Penting
- Data chat disimpan **lokal** di device, tidak ke cloud
- API Key dienkripsi dengan Android Keystore
- TTS membutuhkan koneksi internet (download audio dari server)
- Voice input bisa offline jika device support

---

*Dibuat dengan spesifikasi lengkap dari prompt termai.cc / Dabi AI*
