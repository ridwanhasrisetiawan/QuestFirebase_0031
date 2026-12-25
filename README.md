# QuestFirebase

Aplikasi Android berbasis Jetpack Compose untuk mengelola data siswa (CRUD) dengan
penyimpanan Cloud Firestore.

## Fitur

- Menampilkan daftar siswa
- Menambah siswa baru
- Melihat detail siswa
- Mengubah data siswa
- Menghapus siswa dengan dialog konfirmasi

## Teknologi

- Kotlin + Jetpack Compose (Material 3)
- MVVM: ViewModel + Repository
- Navigation Compose
- Cloud Firestore (Firebase BOM 33.7.0)
- Coroutines + `kotlinx-coroutines-play-services`

## Struktur project

```
app/src/main/java/com/example/questfirebase/
├── controllNavigasi/   -> grafik navigasi (PetaNavigasi)
├── modeldata/          -> model Siswa, DetailSiswa, UIStateSiswa
├── repositori/         -> RepositorySiswa (Firestore + fallback lokal), container aplikasi
├── route/              -> halaman Home, Entry, Detail, Edit, Destinasi, top app bar
├── ui/theme/           -> tema Compose
└── viewmodel/          -> HomeViewModel, EntryViewModel, DetailViewModel, EditViewModel
```

## Cara menjalankan

1. Buka project di Android Studio.
2. Pastikan `app/google-services.json` berasal dari project Firebase dengan
   package `com.example.questfirebase`.
3. Aktifkan Firestore Database (mode test untuk development) pada project Firebase.
4. Jalankan aplikasi ke emulator atau device.

## Catatan

Jika Firebase belum dikonfigurasi atau tidak ada koneksi, repository otomatis
memakai penyimpanan lokal perangkat sehingga CRUD tetap berjalan.
