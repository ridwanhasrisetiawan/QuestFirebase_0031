package com.example.questfirebase.repositori

import android.content.Context
import android.util.Log
import com.example.questfirebase.modeldata.Siswa
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

interface RepositorySiswa {
    suspend fun getDataSiswa(): List<Siswa>
    suspend fun postDataSiswa(siswa: Siswa)
    suspend fun getSatuSiswa(id: Long): Siswa?
    suspend fun editSatuSiswa(id: Long, siswa: Siswa)
    suspend fun hapusSatuSiswa(id: Long)
}

/**
 * Implementasi repository siswa.
 *
 * Data disimpan di Cloud Firestore (collection "siswa") bila project Firebase sudah
 * dikonfigurasi dengan google-services.json yang asli. Bila Firebase belum siap
 * (google-services.json masih placeholder, tidak ada koneksi, atau Firestore menolak
 * request), data otomatis disimpan di penyimpanan lokal perangkat (SharedPreferences)
 * sehingga fitur CRUD tetap berjalan.
 */
class RepositorySiswaImpl(context: Context) : RepositorySiswa {

    private val appContext: Context = context.applicationContext
    private val lokal = PenyimpananLokalSiswa(appContext)

    @Volatile
    private var firebaseSiap: Boolean = cekFirebase()

    private fun cekFirebase(): Boolean {
        return try {
            val app = FirebaseApp.getApps(appContext).firstOrNull()
                ?: FirebaseApp.initializeApp(appContext)
                ?: return false
            val projectId = app.options.projectId.orEmpty()
            // google-services.json placeholder (project "questfirebase-demo") dianggap belum siap
            projectId.isNotBlank() && projectId != "questfirebase-demo"
        } catch (e: Exception) {
            Log.w(TAG, "Firebase belum dikonfigurasi: ${e.message}")
            false
        }
    }

    private fun nonaktifkanFirebase(e: Exception) {
        Log.w(TAG, "Firestore gagal (${e.message}), beralih ke penyimpanan lokal")
        firebaseSiap = false
    }

    private fun koleksi(): com.google.firebase.firestore.CollectionReference =
        FirebaseFirestore.getInstance().collection(KOLEKSI)

    private fun Siswa.keMap(): Map<String, Any> = mapOf(
        "id" to id,
        "nama" to nama,
        "alamat" to alamat,
        "telpon" to telpon
    )

    private fun dokumenKeSiswa(doc: com.google.firebase.firestore.DocumentSnapshot): Siswa = Siswa(
        id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: 0L,
        nama = doc.getString("nama").orEmpty(),
        alamat = doc.getString("alamat").orEmpty(),
        telpon = doc.getString("telpon").orEmpty()
    )

    /** Cari id dokumen Firestore untuk siswa dengan id tertentu (dokumen utama memakai id sebagai docId). */
    private suspend fun cariDocId(firestore: com.google.firebase.firestore.CollectionReference, id: Long): String? {
        val langsung = firestore.document(id.toString())
        if (langsung.get().await().exists()) return langsung.id
        val query = firestore.whereEqualTo("id", id).limit(1).get().await()
        return query.documents.firstOrNull()?.id
    }

    override suspend fun getDataSiswa(): List<Siswa> {
        if (!firebaseSiap) return lokal.semua()
        return try {
            koleksi().get().await().documents.map { dokumenKeSiswa(it) }
                .sortedBy { it.id }
        } catch (e: Exception) {
            nonaktifkanFirebase(e)
            lokal.semua()
        }
    }

    override suspend fun postDataSiswa(siswa: Siswa) {
        if (!firebaseSiap) {
            lokal.tambah(siswa)
            return
        }
        try {
            val id = if (siswa.id != 0L) siswa.id else System.currentTimeMillis()
            val data = siswa.copy(id = id)
            koleksi().document(id.toString()).set(data.keMap()).await()
        } catch (e: Exception) {
            nonaktifkanFirebase(e)
            lokal.tambah(siswa)
        }
    }

    override suspend fun getSatuSiswa(id: Long): Siswa? {
        if (!firebaseSiap) return lokal.satu(id)
        return try {
            val firestore = koleksi()
            val docId = cariDocId(firestore, id)
            if (docId == null) {
                null
            } else {
                val doc = firestore.document(docId).get().await()
                if (doc.exists()) dokumenKeSiswa(doc) else null
            }
        } catch (e: Exception) {
            nonaktifkanFirebase(e)
            lokal.satu(id)
        }
    }

    override suspend fun editSatuSiswa(id: Long, siswa: Siswa) {
        if (!firebaseSiap) {
            lokal.ubah(id, siswa)
            return
        }
        try {
            val firestore = koleksi()
            val docId = cariDocId(firestore, id) ?: id.toString()
            val data = siswa.copy(id = id)
            firestore.document(docId).set(data.keMap()).await()
        } catch (e: Exception) {
            nonaktifkanFirebase(e)
            lokal.ubah(id, siswa)
        }
    }

    override suspend fun hapusSatuSiswa(id: Long) {
        if (!firebaseSiap) {
            lokal.hapus(id)
            return
        }
        try {
            val firestore = koleksi()
            val docId = cariDocId(firestore, id)
            if (docId != null) firestore.document(docId).delete().await()
        } catch (e: Exception) {
            nonaktifkanFirebase(e)
            lokal.hapus(id)
        }
    }

    companion object {
        private const val TAG = "RepositorySiswa"
        private const val KOLEKSI = "siswa"
    }
}

/** Penyimpanan lokal sederhana (SharedPreferences + JSON) sebagai cadangan bila Firestore tidak tersedia. */
class PenyimpananLokalSiswa(context: Context) {

    private val prefs = context.getSharedPreferences("questfirebase_siswa", Context.MODE_PRIVATE)

    @Synchronized
    fun semua(): List<Siswa> {
        val teks = prefs.getString(KEY_DATA, "[]") ?: "[]"
        return try {
            val arr = JSONArray(teks)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Siswa(
                    id = o.optLong("id"),
                    nama = o.optString("nama"),
                    alamat = o.optString("alamat"),
                    telpon = o.optString("telpon")
                )
            }.sortedBy { it.id }
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun satu(id: Long): Siswa? = semua().firstOrNull { it.id == id }

    @Synchronized
    fun tambah(siswa: Siswa) {
        val data = semua().toMutableList()
        val idBaru = if (siswa.id != 0L && data.none { it.id == siswa.id }) {
            siswa.id
        } else {
            maxOf(System.currentTimeMillis(), (data.maxOfOrNull { it.id } ?: 0L) + 1)
        }
        data.add(siswa.copy(id = idBaru))
        simpan(data)
    }

    @Synchronized
    fun ubah(id: Long, siswa: Siswa) {
        val data = semua().toMutableList()
        val index = data.indexOfFirst { it.id == id }
        if (index >= 0) {
            data[index] = siswa.copy(id = id)
        } else {
            data.add(siswa.copy(id = id))
        }
        simpan(data)
    }

    @Synchronized
    fun hapus(id: Long) {
        simpan(semua().filterNot { it.id == id })
    }

    private fun simpan(data: List<Siswa>) {
        val arr = JSONArray()
        data.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("nama", s.nama)
                put("alamat", s.alamat)
                put("telpon", s.telpon)
            })
        }
        prefs.edit().putString(KEY_DATA, arr.toString()).apply()
    }

    companion object {
        private const val KEY_DATA = "data_siswa"
    }
}
