package com.example.volumebooster

enum class Preset(val id: String, val label: String, val low: Int, val mid: Int, val high: Int) {
    CUSTOM("custom", "Custom Configuration", 50, 50, 50),
    STUDIO("studio", "Studio Master", 55, 55, 55),
    BASS("bass", "Bass Explosion", 80, 50, 45),
    VOCAL("vocal", "Crystal Vocals", 40, 75, 50),
    NIGHT("night", "Night Mode", 30, 40, 35);

    companion object {
        fun fromId(id: String): Preset = values().firstOrNull { it.id == id } ?: CUSTOM
    }
}
