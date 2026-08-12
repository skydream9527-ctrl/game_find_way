package com.gameway.presentation.theme

/**
 * UI 文字集中管理。
 *
 * 目前作為字串常量的單一來源，方便未來遷移至 Android 資源系統 (strings.xml)
 * 進行國際化。所有畫面文字應優先從此處取用，避免散落於各 Composable。
 *
 * 遷移步驟：
 * 1. 在 strings.xml 建立對應的 <string name="..."> 條目
 * 2. 將此處的常量改為 `stringResource(R.string.xxx)` 的包裝函式
 * 3. 為目標語言建立 values-zh-rTW、values-en 等資源目錄
 */
object UIStrings {
    // --- 通用 ---
    const val BACK = "返回"
    const val CONFIRM = "確認"
    const val CANCEL = "取消"
    const val SAVE = "保存"
    const val LOADING = "載入中..."
    const val LOAD_FAILED = "載入失敗"

    // --- 主選單 ---
    const val APP_NAME = "Find Way"
    const val APP_SUBTITLE = "奇幻冒險之旅"
    const val MENU_START_GAME = "開始遊戲"
    const val MENU_SELECT_CHARACTER = "選擇角色"
    const val MENU_VIEW_STATS = "角色屬性"
    const val MENU_LEADERBOARD = "排行榜"
    const val MENU_FRIENDS = "好友"
    const val MENU_MATCH = "對戰"
    const val MENU_SKIN_STORE = "商店"
    const val MENU_SETTINGS = "設置"

    // --- 遊戲畫面 ---
    const val GAME_SURVIVAL_TIMER_LABEL = "存活時間"
    const val GAME_UNIT_SECONDS = "秒"

    // --- 設定 ---
    const val SETTINGS_TITLE = "設置"
    const val SETTINGS_BGM_VOLUME = "🎵 音樂音量"
    const val SETTINGS_SFX_VOLUME = "🔊 音效音量"
    const val SETTINGS_PLAYER_NAME_LABEL = "暱稱"
    const val SETTINGS_PLAYER_NAME_PLACEHOLDER = "輸入暱稱"
    const val SETTINGS_SAVE_NAME = "保存暱稱"
    const val SETTINGS_VIBRATE = "震動反饋"
    const val SETTINGS_DONE = "完成"
    const val SETTINGS_DEFAULT_PLAYER_NAME = "玩家"

    // --- 排行榜 ---
    const val LEADERBOARD_TITLE = "排行榜"
    const val LEADERBOARD_MY_BEST = "我的最佳"
    const val LEADERBOARD_EMPTY = "暫無排行榜資料，快去挑戰關卡吧！"
    const val LEADERBOARD_SCORE_UNIT = "分"

    // --- 好友 ---
    const val FRIEND_TITLE = "好友"
    const val FRIEND_ADD = "添加好友"
    const val FRIEND_ADD_FROM_LEADERBOARD = "從排行榜添加"
    const val FRIEND_PLAYER_NAME_LABEL = "玩家名"
    const val FRIEND_PLAYER_ID_LABEL = "玩家ID"
    const val FRIEND_EMPTY = "還沒有好友，點擊右上角添加"

    // --- 統計 ---
    const val STATS_ADVENTURER = "冒險者"
    const val STATS_COMPLETED = "已通關"
    const val STATS_COINS = "金幣"
}
