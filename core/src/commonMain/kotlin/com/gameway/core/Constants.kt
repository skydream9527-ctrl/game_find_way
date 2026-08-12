package com.gameway.core

object GameConstants {
    const val GRAVITY = 0.6f
    const val JUMP_POWER = 12f
    const val MOVE_SPEED = 5f
    const val MAX_MOVE_SPEED = 6f
    
    const val GAME_WORLD_WIDTH = 800f
    const val GAME_WORLD_HEIGHT = 600f
    
    const val MAX_HORIZONTAL_JUMP_DISTANCE = 200f
    const val MAX_VERTICAL_JUMP_HEIGHT = 120f
    
    const val TOTAL_CHAPTERS = 10
    const val LEVELS_PER_CHAPTER = 10
    const val MIN_PLATFORMS = 20
    const val MAX_PLATFORMS = 50
    
    const val MIN_ITEMS_PER_LEVEL = 3
    const val MAX_ITEMS_PER_LEVEL = 8
    const val MIN_COINS_PER_LEVEL = 10
    const val MAX_COINS_PER_LEVEL = 30
    
    const val FEATHER_DURATION = 10000L
    const val BUTTERFLY_DURATION = 15000L
    const val LIGHTNING_DURATION = 8000L
    
    const val MILLIS_PER_FRAME = 16f
    
    const val COUNTDOWN_DURATION = 2000L
    const val SCROLL_OFFSET = 100f
    const val COIN_SCORE = 10
    const val POWERUP_SCORE = 20
    const val PLATFORM_MOVEMENT_SPEED_FACTOR = 1000f
    const val PLATFORM_MOVEMENT_SCALE = 0.01f
    const val STARTING_POSITION_X = 50f
    
    const val STARTING_PLATFORM_Y = 350f
    const val MIN_PLATFORM_Y = 200f
    const val MAX_PLATFORM_Y = 500f
    const val MIN_HORIZONTAL_GAP = 30f
    const val MAX_HORIZONTAL_GAP_EASY = 120f
    const val MAX_HORIZONTAL_GAP_MEDIUM = 160f
    const val MAX_HORIZONTAL_GAP_HARD = 180f
    const val MAX_HORIZONTAL_GAP_EXPERT = 200f
    const val POWERUP_Y_OFFSET = 30f
    const val COIN_Y_OFFSET = 25f
    const val MOVING_PLATFORM_PROBABILITY = 0.5f
    const val PLATFORM_MIN_MOVE_SPEED = 0.5f
    const val PLATFORM_MAX_MOVE_SPEED = 1.5f

    const val BOSS_SPAWN_X = 600f
    const val BOSS_SPAWN_Y = 300f
    const val CHARACTER_RADIUS = 20f
    const val BOSS_DASH_RADIUS = 40f
    const val BOSS_SURVIVAL_TIME = 30f
    const val PROJECTILE_RADIUS = 15f
}