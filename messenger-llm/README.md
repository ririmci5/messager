# Messenger - APK offline dengan LLM (llama.cpp)
1. Buat repo GitHub, upload SEMUA isi folder ini (termasuk .github dan app).
2. Tab Actions > "Build APK LLM offline" > Run workflow.
3. Tunggu 20-40 menit. Hasil: tab Releases > messenger-v7a.apk (armeabi-v7a, Qwen2.5-0.5B) dan messenger-arm64.apk (arm64-v8a, Qwen2.5-1.5B).
4. Install, buka app. Pertama kali: "Menyiapkan model" lalu "LLM aktif". Sebelum aktif, balasan pakai mesin cadangan.
Ganti model: edit `url` di workflow (GGUF Q4, maks ~1,9 GB).
