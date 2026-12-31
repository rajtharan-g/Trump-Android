package com.r2vstudios.trump.ui.screens.home

import com.r2vstudios.trump.domain.model.PlayerStats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeUiStateFlowTest {
    private val stats = PlayerStats(uid = "guest", displayName = "Alex", gamesPlayed = 7)

    @Test fun statsShowWhileTheOnlineCountIsStillWaiting() = runBlocking {
        val state = withTimeout(2_000) {
            homeUiStateFlow(flowOf(stats), flow { awaitCancellation() }).first()
        }
        assertEquals(HomeUiState(stats, 0), state)
    }

    @Test fun failedOnlineCountFallsBackToZero() = runBlocking {
        val states = withTimeout(2_000) {
            homeUiStateFlow(flowOf(stats), flow { emit(3); error("Permission denied") }).toList()
        }
        assertEquals(HomeUiState(stats, 0), states.last())
    }
}
