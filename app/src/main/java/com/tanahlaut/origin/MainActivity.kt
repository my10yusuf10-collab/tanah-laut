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
                .setTitle("Tanah Laut: The Origin (v0.4)")
                .setMessage(
                    "Pembaruan Besar v0.4:\n" +
                    "• Sprite HD fotorealistis untuk Hero, Roh Bayangan, Mini-Boss Penjaga Altar, NPC Tetua Pesisir, Altar, dan Batu Asal-Usul.\n" +
                    "• Peta lebih luas (34x26) dengan bioma baru: Dermaga Kayu & Savana Bukit Pelaihari.\n" +
                    "• 2 soundtrack stereo baru: Desa/Dermaga & Pertarungan Mini-Boss.\n" +
                    "• Buku Lore (bisa dibuka kapan saja), Menu Jeda (Pause), & siklus siang–senja–malam.\n\n" +
                    "Misi Utama:\n" +
                    "1. Temui Tetua Pesisir di Dermaga Awal.\n" +
                    "2. Kumpulkan 5 Batu Asal-Usul.\n" +
                    "3. Kalahkan Penjaga Altar di timur laut lalu aktifkan Altar Asal-Usul!"
                )
                .setPositiveButton("Mengerti", null)
                .show()
        }
    }
}
