# Messenger - APK offline dengan LLM (llama.cpp)
1. Buat repo GitHub, upload SEMUA isi folder ini (termasuk .github dan app).
2. Tab Actions > "Build APK LLM offline" > Run workflow.
3. Tunggu 20-40 menit. Hasil: tab Releases > messenger.apk (satu APK universal, jalan di HP 32-bit maupun 64-bit, model Qwen2.5-0.5B).
4. Siapkan ruang kosong minimal ~1,5 GB (APK ~0,5 GB + salinan model saat pertama dibuka).
5. Install, buka app. Pertama kali: "Menyiapkan model" lalu "LLM aktif".
Ganti model: edit URL di workflow (GGUF Q4). Hati-hati, model besar bikin APK susah di-install di HP RAM kecil.
