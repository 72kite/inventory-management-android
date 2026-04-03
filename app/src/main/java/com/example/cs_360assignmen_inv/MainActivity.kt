package com.example.cs_360assignmen_inv

import android.os.Bundle
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // This line tells Android to load your XML layout instead of Jetpack Compose
        setContentView(R.layout.activity_login)
    }
}