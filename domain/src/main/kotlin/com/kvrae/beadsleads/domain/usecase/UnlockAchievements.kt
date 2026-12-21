package com.kvrae.beadsleads.domain.usecase

import com.kvrae.beadsleads.domain.model.Achievement
import com.kvrae.beadsleads.domain.repository.AchievementRepository
import com.kvrae.beadsleads.domain.repository.PuzzleRepository
import com.kvrae.beadsleads.domain.repository.StatsRepository
import kotlinx.coroutines.flow.first

/** Keeps the achievements reached so far, so clearing the stats doesn't lock anything again. Gives back the new ones. */
class UnlockAchievements(
    private val stats: StatsRepository,
    private val puzzles: PuzzleRepository,
    private val achievements: AchievementRepository,
) {
    suspend operator fun invoke(): List<Achievement> {
        val stats = stats.stats.first()
        val puzzles = puzzles.progress.first()
        return achievements.add(Achievement.entries.filter { it.progress(stats, puzzles) == it.goal })
    }
}
