package com.example.reorderablelist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.reorderablelist.ui.screen.ReorderableListScreen
import com.example.reorderablelist.ui.theme.ReorderableListTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ReorderableListTheme { ReorderableListScreen() } }
    }
}
