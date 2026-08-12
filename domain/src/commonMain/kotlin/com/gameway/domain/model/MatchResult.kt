package com.gameway.domain.model

data class MatchResult(
    val matchId: String,
    val winnerId: String?,
    val winnerName: String?,
    val isDraw: Boolean,
    val challengerId: String = "",
    val challengerName: String = "",
    val challengedId: String = "",
    val challengedName: String = "",
    val challengerScore: Int,
    val challengedScore: Int
)
