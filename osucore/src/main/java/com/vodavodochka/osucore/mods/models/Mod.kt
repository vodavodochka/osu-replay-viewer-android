package com.vodavodochka.osucore.mods.models

enum class Mod(val bit: Int) {
    NoFail(1),
    Easy(2),
    Hidden(8),
    HardRock(16),
    DoubleTime(64),
    Relax(128),
    HalfTime(256),
    Nightcore(512),
    Flashlight(1024),
    Autoplay(2048),
    SpunOut(4096),
    Autopilot(8192);

    companion object {
        fun fromBits(bits: Int): Set<Mod> = entries.filter { bits and it.bit != 0 }.toSet()
    }
}