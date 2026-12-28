package com.tanahlaut.origin

data class LoreEntry(val title: String, val text: String)

object LoreData {
    val RELIC_LORE = listOf(
        LoreEntry(
            "Batu Ombak Takisung",
            "Gema laut selatan menyimpan janji para pelaut pertama yang mendarat di Tanah Laut."
        ),
        LoreEntry(
            "Batu Rimbun Pelaihari",
            "Di antara akar pepohonan tua, angin bukit membawa bisikan penjaga hutan."
        ),
        LoreEntry(
            "Batu Jejak Batakan",
            "Pasir keemasan dan karang pesisir menjadi saksi pertemuan daratan dan samudra."
        ),
        LoreEntry(
            "Batu Lembah Meratus",
            "Embun pagi dari pegunungan menyuburkan tanah bagi generasi penerus."
        ),
        LoreEntry(
            "Batu Cahaya Asal-Usul",
            "Kelima batu telah menyatu. Kembalilah ke Altar Asal-Usul di timur laut!"
        )
    )
}
