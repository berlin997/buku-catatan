# Buku Catatan (Java)

Aplikasi web **Buku Catatan** berbasis **Java murni (JDK 11+)** tanpa dependensi eksternal. Backend menggunakan `com.sun.net.httpserver.HttpServer` bawaan JDK untuk melayani tampilan web dan REST API, serta menyimpan semua catatan ke file `data/notes.json`.

## Struktur Proyek
```
buku-catatan/
├── src/
│   ├── Main.java       # Server HTTP & REST API (/api/notes)
│   ├── Note.java       # Model data catatan & serialisasi JSON
│   ├── NoteStore.java  # Penyimpanan catatan ke data/notes.json
│   └── JsonUtil.java   # Parser JSON ringan tanpa library tambahan
└── public/
    ├── index.html      # Antarmuka web Buku Catatan
    ├── style.css       # Gaya responsif (mode terang & gelap)
    └── app.js          # Klien frontend ke /api/notes
```

## Fitur
- Tambah, edit, dan hapus catatan (tersimpan otomatis di `data/notes.json`)
- Pencarian catatan secara langsung
- Sematkan (*pin*) catatan penting ke bagian atas
- Label warna catatan & ekspor ke `.txt`
- Mode terang dan gelap (*dark mode*) serta tampilan responsif

## Cara Menjalankan
Pastikan JDK 11 atau lebih baru sudah terpasang (mendukung desktop maupun Termux):

```bash
mkdir -p out
javac -d out src/*.java
java -cp out Main
```

Lalu buka browser dan akses:
```
http://localhost:8080
```

Untuk mengganti port, gunakan variabel lingkungan `PORT`:
```bash
PORT=3000 java -cp out Main
```
