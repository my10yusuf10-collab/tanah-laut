package com.tanahlaut.origin

enum class TileType(val solid: Boolean) {
    GRASS(false),
    SAND(false),
    WATER(true),
    STONE_PATH(false),
    SAVANA(false),
    WOODEN_DOCK(false)
}

data class WorldProp(
    val x: Float,
    val y: Float,
    val type: PropType,
    val radius: Float
)

enum class PropType {
    TREE,
    ROCK,
    SHRINE
}

class WorldMap(
    val cols: Int = 34,
    val rows: Int = 26,
    val tileSize: Float = 96f
) {
    val worldWidth: Float get() = cols * tileSize
    val worldHeight: Float get() = rows * tileSize

    val tiles: Array<Array<TileType>> = Array(rows) { Array(cols) { TileType.GRASS } }
    val props: MutableList<WorldProp> = mutableListOf()

    var shrineX: Float = 0f
    var shrineY: Float = 0f
    var npcX: Float = 0f
    var npcY: Float = 0f

    init {
        generate()
    }

    private fun generate() {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                tiles[r][c] = when {
                    r == 0 || r == rows - 1 || c == 0 || c == cols - 1 -> TileType.WATER
                    r >= rows - 5 && c <= 16 -> TileType.WATER
                    r >= rows - 7 && c <= 18 -> TileType.SAND
                    c in 1..5 && r >= 14 -> TileType.SAND
                    r in 14..23 && c in 19..32 -> TileType.SAVANA
                    else -> TileType.GRASS
                }
            }
        }

        // Dermaga kayu di Pesisir Awal
        for (r in 18..22) {
            for (c in 6..8) {
                tiles[r][c] = TileType.WOODEN_DOCK
            }
        }

        // Jalur batu kuno menghubungkan dermaga, savana, hutan, dan Altar Asal-Usul
        for (c in 7..27) {
            tiles[14][c] = TileType.STONE_PATH
            tiles[15][c] = TileType.STONE_PATH
        }
        for (r in 4..15) {
            tiles[r][26] = TileType.STONE_PATH
            tiles[r][27] = TileType.STONE_PATH
        }
        for (r in 14..18) {
            tiles[r][7] = TileType.STONE_PATH
        }

        // Danau/kolam sungai di barat tengah
        for (r in 7..9) {
            for (c in 6..9) {
                tiles[r][c] = TileType.WATER
            }
        }

        val treeCoords = listOf(
            3 to 3, 5 to 2, 11 to 3, 13 to 4, 16 to 2, 19 to 4, 21 to 6,
            12 to 8, 15 to 9, 20 to 11, 30 to 6, 31 to 10, 29 to 15,
            23 to 19, 17 to 18, 12 to 17, 30 to 21, 26 to 23, 3 to 12,
            10 to 12, 14 to 17, 29 to 17, 17 to 5, 22 to 3, 31 to 18,
            20 to 22, 16 to 11, 8 to 4
        )
        for ((c, r) in treeCoords) {
            if (tiles[r][c] == TileType.GRASS || tiles[r][c] == TileType.SAVANA) {
                props.add(
                    WorldProp(
                        x = c * tileSize + tileSize / 2f,
                        y = r * tileSize + tileSize / 2f,
                        type = PropType.TREE,
                        radius = tileSize * 0.34f
                    )
                )
            }
        }

        val rockCoords = listOf(
            6 to 5, 14 to 7, 19 to 8, 22 to 12, 29 to 9,
            21 to 17, 25 to 19, 11 to 19, 5 to 17, 13 to 21,
            28 to 20, 31 to 13
        )
        for ((c, r) in rockCoords) {
            if (tiles[r][c] != TileType.WATER && tiles[r][c] != TileType.STONE_PATH && tiles[r][c] != TileType.WOODEN_DOCK) {
                props.add(
                    WorldProp(
                        x = c * tileSize + tileSize / 2f,
                        y = r * tileSize + tileSize / 2f,
                        type = PropType.ROCK,
                        radius = tileSize * 0.30f
                    )
                )
            }
        }

        npcX = 8.5f * tileSize
        npcY = 18.8f * tileSize

        shrineX = 26.5f * tileSize
        shrineY = 3.5f * tileSize
        props.add(WorldProp(shrineX, shrineY, PropType.SHRINE, tileSize * 0.45f))
    }

    fun getTileAt(wx: Float, wy: Float): TileType {
        val c = (wx / tileSize).toInt()
        val r = (wy / tileSize).toInt()
        if (r < 0 || r >= rows || c < 0 || c >= cols) return TileType.WATER
        return tiles[r][c]
    }

    fun getZoneName(wx: Float, wy: Float): String {
        val c = (wx / tileSize).toInt()
        val r = (wy / tileSize).toInt()
        return when {
            r <= 7 && c >= 22 -> "Altar Asal-Usul"
            r >= 17 && c in 5..10 -> "Dermaga Awal"
            r >= rows - 8 && c <= 18 -> "Pesisir Takisung"
            r >= 14 && c >= 19 -> "Savana Bukit"
            c <= 11 && r in 5..12 -> "Rawa Sungai"
            else -> "Hutan Pelaihari"
        }
    }

    fun isWalkable(wx: Float, wy: Float, entityRadius: Float): Boolean {
        val offsets = listOf(
            -entityRadius to -entityRadius,
            entityRadius to -entityRadius,
            -entityRadius to entityRadius,
            entityRadius to entityRadius
        )
        for ((ox, oy) in offsets) {
            if (getTileAt(wx + ox, wy + oy).solid) return false
        }
        for (p in props) {
            val dx = wx - p.x
            val dy = wy - p.y
            val minDist = entityRadius + p.radius * 0.72f
            if (dx * dx + dy * dy < minDist * minDist) return false
        }
        return true
    }
}
