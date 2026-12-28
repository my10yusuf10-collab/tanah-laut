package com.tanahlaut.origin

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnPlay = findViewById<Button>(R.id.btnPlay)
        val btnAbout = findViewById<Button>(R.id.btnAbout)

        btnPlay.setOnClickListener {
            startActivity(Intent(this, GameActivity::class.java))
        }

        btnAbout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Tanah Laut: The Origin (v0.5)")
                .setMessage(
                    "Edisi GTA Visual & 120 FPS:\n" +
                    "• Dukungan layar tinggi hingga 120 FPS dengan gerakan halus (interpolasi kecepatan & kamera sinematik).\n" +
                    "• Karakter realistis 512x512 gaya open-world modern & animasi langkah/bayangan dinamis.\n" +
                    "• Radar bulat ala GTA dengan garis GPS otomatis menuju target berikutnya.\n" +
                    "• Bintang Alert (Wanted Stars) saat dikejar musuh/boss.\n" +
                    "• 3 Stasiun Radio stereo 44.1 kHz (Pesisir Chill, Night Drive, Meratus Groove).\n" +
                    "• Jaringan jalan aspal HD seamless menghubungkan Dermaga, Kota, Savana, dan Altar."
                )
                .setPositiveButton("Mengerti", null)
                .show()
        }
    }
}
