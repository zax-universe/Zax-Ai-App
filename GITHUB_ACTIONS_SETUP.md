# 🚀 Setup GitHub Actions - Dabi AI

## Cara Setup Build APK Otomatis

### 1. Upload Project ke GitHub
Push semua file project ke repository GitHub kamu.

---

### 2. Buat Keystore (untuk Release APK)
Jika belum punya keystore, buat dulu di terminal/CMD:

```bash
keytool -genkey -v \
  -keystore dabi-release.keystore \
  -alias dabi-key \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Isi pertanyaan yang muncul (nama, organisasi, dll), lalu simpan password-nya.

---

### 3. Convert Keystore ke Base64
```bash
# Linux / Mac
base64 -i dabi-release.keystore

# Windows (PowerShell)
[Convert]::ToBase64String([IO.File]::ReadAllBytes("dabi-release.keystore"))
```
Copy output base64-nya.

---

### 4. Tambahkan GitHub Secrets
Buka repository GitHub → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**

Tambahkan 4 secrets berikut:

| Secret Name       | Value                              |
|-------------------|------------------------------------|
| `KEYSTORE_BASE64` | Hasil base64 dari file .keystore   |
| `KEY_ALIAS`       | Nama alias keystore (misal: `dabi-key`) |
| `KEY_PASSWORD`    | Password alias keystore            |
| `STORE_PASSWORD`  | Password file keystore             |

---

### 5. Jalankan Build
Build akan otomatis berjalan saat:
- Push ke branch `main` atau `master`
- Ada Pull Request ke `main` / `master`
- Atau trigger manual: **Actions** → **Build APK** → **Run workflow**

---

### 6. Download APK
Setelah build selesai:
1. Buka tab **Actions** di GitHub
2. Klik workflow run yang sudah selesai ✅
3. Scroll ke bawah ke bagian **Artifacts**
4. Download:
   - `DabiAI-Debug-APK` — untuk testing (disimpan 7 hari)
   - `DabiAI-Release-APK` — untuk distribusi (disimpan 30 hari)

---

### ⚠️ Penting
- **Jangan** commit file `.keystore` ke repository!
- Tambahkan `*.keystore` ke `.gitignore`
- Simpan file keystore di tempat aman — jika hilang, tidak bisa update app yang sudah dipublish ke Play Store
