package com.example.questfirebase.repositori

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

interface RepositorySiswa {
    suspend fun getDataSiswa(): List<Siswa>
    suspend fun postDataSiswa(siswa: Siswa)
    suspend fun getSatuSiswa(id: Long): Siswa?
    suspend fun editSatuSiswa(id: Long, siswa: Siswa)
    suspend fun hapusSatuSiswa(id: Long)
}

class RepositorySiswaImpl(context: Context) : RepositorySiswa {

    private val lokal = PenyimpananLokalSiswa(context.applicationContext)

    override suspend fun getDataSiswa(): List<Siswa> = lokal.semua()

    override suspend fun postDataSiswa(siswa: Siswa) = lokal.tambah(siswa)

    override suspend fun getSatuSiswa(id: Long): Siswa? = lokal.satu(id)

    override suspend fun editSatuSiswa(id: Long, siswa: Siswa) = lokal.ubah(id, siswa)

    override suspend fun hapusSatuSiswa(id: Long) = lokal.hapus(id)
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
