package com.gameway.di

import com.gameway.data.audio.AndroidSoundPlayer
import com.gameway.data.audio.BGMManager
import com.gameway.data.local.DataStoreManager
import com.gameway.data.repository.FriendRepositoryImpl
import com.gameway.data.repository.GameProgressRepositoryImpl
import com.gameway.data.repository.LeaderboardRepositoryImpl
import com.gameway.data.repository.MatchRepositoryImpl
import com.gameway.data.repository.SettingsRepositoryImpl
import com.gameway.data.repository.SkinRepositoryImpl
import com.gameway.domain.engine.BGMController
import com.gameway.domain.engine.GameEngine
import com.gameway.domain.engine.MatchManager
import com.gameway.domain.engine.SoundPlayer
import com.gameway.domain.repository.FriendRepository
import com.gameway.domain.repository.GameProgressRepository
import com.gameway.domain.repository.LeaderboardRepository
import com.gameway.domain.repository.MatchRepository
import com.gameway.domain.repository.SettingsRepository
import com.gameway.domain.repository.SkinRepository
import com.gameway.domain.usecase.AcceptMatchUseCase
import com.gameway.domain.usecase.AddFriendUseCase
import com.gameway.domain.usecase.CreateMatchUseCase
import com.gameway.domain.usecase.EquipSkinUseCase
import com.gameway.domain.usecase.GetCharacterStatsUseCase
import com.gameway.domain.usecase.GetChaptersUseCase
import com.gameway.domain.usecase.GetFriendsUseCase
import com.gameway.domain.usecase.GetLeaderboardUseCase
import com.gameway.domain.usecase.GetLevelUseCase
import com.gameway.domain.usecase.PurchaseSkinUseCase
import com.gameway.domain.usecase.RemoveFriendUseCase
import com.gameway.domain.usecase.SaveProgressUseCase
import com.gameway.domain.usecase.SaveScoreUseCase
import com.gameway.domain.usecase.SubmitScoreUseCase
import com.gameway.presentation.screens.chapter.ChapterSelectViewModel
import com.gameway.presentation.screens.friend.FriendViewModel
import com.gameway.presentation.screens.game.GameViewModel
import com.gameway.presentation.screens.leaderboard.LeaderboardViewModel
import com.gameway.presentation.screens.level.LevelSelectViewModel
import com.gameway.presentation.screens.match.MatchViewModel
import com.gameway.presentation.screens.settings.SettingsViewModel
import com.gameway.presentation.screens.skinstore.SkinStoreViewModel
import com.gameway.presentation.screens.stats.StatsViewModel
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val dataModule = module {
    single { DataStoreManager(get()) }
    single<GameProgressRepository> { GameProgressRepositoryImpl(get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single<LeaderboardRepository> { LeaderboardRepositoryImpl(get()) }
    single<FriendRepository> { FriendRepositoryImpl(get()) }
    single<MatchRepository> { MatchRepositoryImpl(get()) }
    single<SkinRepository> { SkinRepositoryImpl(get(), get()) }
    single<BGMController> { BGMManager() }
    single<SoundPlayer> { AndroidSoundPlayer(get()) }
}

val domainModule = module {
    factory { GetChaptersUseCase(get()) }
    factory { GetLevelUseCase() }
    factory { SaveProgressUseCase(get()) }
    factory { GetCharacterStatsUseCase(get()) }
    factory { SaveScoreUseCase(get(), get()) }
    factory { GetFriendsUseCase(get()) }
    factory { AddFriendUseCase(get()) }
    factory { RemoveFriendUseCase(get()) }
    factory { GetLeaderboardUseCase(get()) }
    factory { MatchManager(get()) }
    factory { CreateMatchUseCase(get()) }
    factory { AcceptMatchUseCase(get()) }
    factory { SubmitScoreUseCase(get()) }
    factory { PurchaseSkinUseCase(get()) }
    factory { EquipSkinUseCase(get()) }
    factory { com.gameway.domain.engine.SkinStoreManager(get()) }
}

val presentationModule = module {
    viewModel { GameViewModel(get(), get(), get(), get(), GameEngine(get(), soundPlayer = get(), bgmManager = get())) }
    viewModel { LeaderboardViewModel(get()) }
    viewModel { ChapterSelectViewModel(get()) }
    viewModel { LevelSelectViewModel(get()) }
    viewModel { FriendViewModel(get(), get(), get(), get()) }
    viewModel { MatchViewModel(get(), get(), get(), get(), get(), get(), get()) }
    viewModel { SkinStoreViewModel(get(), get(), get()) }
    viewModel { StatsViewModel(get(), get()) }
    viewModel { SettingsViewModel(get()) }
}
