package com.example.questfirebase.repositori

import android.content.Context
import com.example.questfirebase.modeldata.Siswa
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

interface RepositorySiswa {
    suspend fun getDataSiswa(): List<Siswa>
    suspend fun postDataSiswa(siswa: Siswa)
    suspend fun getSatuSiswa(id: Long): Siswa?
    suspend fun editSatuSiswa(id: Long, siswa: Siswa)
    suspend fun hapusSatuSiswa(id: Long)
}

/** Implementasi repository siswa berbasis Cloud Firestore (collection "siswa"). */
class RepositorySiswaImpl(context: Context) : RepositorySiswa {

    private val firestore: CollectionReference =
        FirebaseFirestore.getInstance().collection(KOLEKSI)

    private fun Siswa.keMap(): Map<String, Any> = mapOf(
        "id" to id,
        "nama" to nama,
        "alamat" to alamat,
        "telpon" to telpon
    )

    private fun dokumenKeSiswa(doc: DocumentSnapshot): Siswa = Siswa(
        id = doc.getLong("id") ?: doc.id.toLongOrNull() ?: 0L,
        nama = doc.getString("nama").orEmpty(),
        alamat = doc.getString("alamat").orEmpty(),
        telpon = doc.getString("telpon").orEmpty()
    )

    private suspend fun cariDocId(id: Long): String? {
        val langsung = firestore.document(id.toString())
        if (langsung.get().await().exists()) return langsung.id
        val query = firestore.whereEqualTo("id", id).limit(1).get().await()
        return query.documents.firstOrNull()?.id
    }

    override suspend fun getDataSiswa(): List<Siswa> =
        firestore.get().await().documents.map { dokumenKeSiswa(it) }.sortedBy { it.id }

    override suspend fun postDataSiswa(siswa: Siswa) {
        val id = if (siswa.id != 0L) siswa.id else System.currentTimeMillis()
        firestore.document(id.toString()).set(siswa.copy(id = id).keMap()).await()
    }

    override suspend fun getSatuSiswa(id: Long): Siswa? {
        val docId = cariDocId(id) ?: return null
        val doc = firestore.document(docId).get().await()
        return if (doc.exists()) dokumenKeSiswa(doc) else null
    }

    override suspend fun editSatuSiswa(id: Long, siswa: Siswa) {
        val docId = cariDocId(id) ?: id.toString()
        firestore.document(docId).set(siswa.copy(id = id).keMap()).await()
    }

    override suspend fun hapusSatuSiswa(id: Long) {
        val docId = cariDocId(id) ?: return
        firestore.document(docId).delete().await()
    }

    companion object {
        private const val KOLEKSI = "siswa"
    }
}
