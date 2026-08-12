package com.gameway.data.audio

import com.gameway.domain.engine.BGMController
import com.gameway.domain.model.Difficulty
import com.gameway.domain.model.GameState

class BGMManager(
    private val bgmPlayer: BGMPlayer = ProceduralBGMPlayer()
) : BGMController {
    private var currentDifficulty: Difficulty = Difficulty.EASY

    override fun onGameStateChanged(state: GameState) {
        when (state) {
            is GameState.Playing -> bgmPlayer.playDifficultyBGM(currentDifficulty)
            is GameState.BossActive -> bgmPlayer.playBossBGM()
            is GameState.Paused -> bgmPlayer.setVolume(0.3f)
            is GameState.Countdown -> bgmPlayer.setVolume(0.5f)
            is GameState.Completed, is GameState.Failed -> {
                bgmPlayer.stop()
            }
            is GameState.Loading -> {
                // 載入中不變更 BGM，沿用當前狀態
            }
        }
    }

    override fun setDifficulty(difficulty: Difficulty) {
        currentDifficulty = difficulty
    }

    override fun onResume() {
        bgmPlayer.setVolume(1.0f)
        bgmPlayer.resume()
    }

    override fun release() {
        bgmPlayer.stop()
        if (bgmPlayer is ProceduralBGMPlayer) {
            bgmPlayer.release()
        }
    }
}
