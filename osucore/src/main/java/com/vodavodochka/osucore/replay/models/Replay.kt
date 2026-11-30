package com.vodavodochka.osucore.replay.models

data class Replay(
    val mode: Byte,
    val version: Int,
    val beatmapHash: String,
    val playerName: String,
    val replayHash: String,
    val count300: Short,
    val count100: Short,
    val count50: Short,
    val countGeki: Short,
    val countKatu: Short,
    val countMiss: Short,
    val score: Int,
    val maxCombo: Short,
    val isPerfect: Boolean,
    val mods: Int,
    val lifeBar: String,
    val timestampTicks: Long,
    val frames: List<ReplayFrame>,
    val onlineScoreId: Long?,
)