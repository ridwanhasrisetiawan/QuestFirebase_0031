package com.example.questfirebase.repositori

import android.app.Application

interface ContainerApp {
    val repositorySiswa: RepositorySiswa
}

class DefaultContainerApp(private val application: Application) : ContainerApp {
    override val repositorySiswa: RepositorySiswa by lazy {
        RepositorySiswaImpl(application.applicationContext)
    }
}

class AplikasiDataSiswa : Application() {
    lateinit var container: ContainerApp
    override fun onCreate() {
        super.onCreate()
        this.container = DefaultContainerApp(this)
    }
}
