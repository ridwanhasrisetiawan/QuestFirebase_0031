package com.example.questfirebase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.example.questfirebase.controllNavigasi.DataSiswaApp
import com.example.questfirebase.ui.theme.QuestFirebaseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuestFirebaseTheme {
                DataSiswaApp(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
