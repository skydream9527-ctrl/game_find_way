package com.gameway.presentation.screens.chapter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gameway.domain.model.Chapter
import com.gameway.domain.usecase.GetChaptersUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChapterSelectViewModel(
    private val getChaptersUseCase: GetChaptersUseCase
) : ViewModel() {
    private val _chapters = MutableStateFlow(Chapter.getAllChapters())
    val chapters: StateFlow<List<Chapter>> = _chapters.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _chapters.value = getChaptersUseCase()
        }
    }
}

@Composable
fun ChapterSelectScreen(
    viewModel: ChapterSelectViewModel,
    onChapterSelected: (Int) -> Unit,
    onBack: () -> Unit
) {
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF1A237E)).padding(16.dp)) {
        Text(text = "选择章节", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 16.dp))

        LazyVerticalGrid(columns = GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(chapters) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    onClick = {
                        // 鎖定章節不可點擊進入
                        if (chapter.unlocked) onChapterSelected(chapter.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun ChapterCard(chapter: Chapter, onClick: () -> Unit) {
    val bgColor = if (chapter.unlocked) Color(chapter.theme.primaryColor) else Color(0xFF424242)
    val alphaModifier = if (chapter.unlocked) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = Modifier.fillMaxWidth().height(120.dp)
            .background(bgColor, RoundedCornerShape(12.dp))
            .then(alphaModifier).padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = if (chapter.unlocked) chapter.emoji else "🔒", fontSize = 32.sp)
            Text(text = chapter.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(
                text = if (chapter.unlocked) "${chapter.completedLevels}/${chapter.totalLevels}" else "未解锁",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}
