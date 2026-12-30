package com.example.tvsmart

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.tvsmart.xtream.XtreamManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SplashActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        com.example.tvsmart.util.ThemeManager.apply(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        tvStatus = findViewById(R.id.tv_splash_status)

        lifecycleScope.launch {
            tvStatus.text = "Iniciando sistema Smart TV…"
            delay(400L)

            val saved = withContext(Dispatchers.IO) {
                try {
                    XtreamManager.getSavedCredentials(this@SplashActivity)
                } catch (_: Exception) {
                    null
                }
            }

            if (saved != null) {
                tvStatus.text = "Cuenta activa: ${saved.username}"
            } else {
                tvStatus.text = "Cargando entorno de reproductor…"
            }

            delay(600L)

            try {
                val intent = Intent(this@SplashActivity, MainActivity::class.java)
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@SplashActivity, "Error al iniciar: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
