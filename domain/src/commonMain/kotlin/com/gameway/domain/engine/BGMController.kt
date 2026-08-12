package com.gameway.domain.engine

import com.gameway.domain.model.Difficulty
import com.gameway.domain.model.GameState

/**
 * BGM 控制器介面，由 data 層實作（避免 domain 反向依賴 data）。
 */
interface BGMController {
    fun onGameStateChanged(state: GameState)
    fun setDifficulty(difficulty: Difficulty)
    fun onResume()
    fun release()
}
