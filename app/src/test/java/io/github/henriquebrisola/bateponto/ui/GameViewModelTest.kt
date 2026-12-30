package io.github.henriquebrisola.bateponto.ui

import io.github.henriquebrisola.bateponto.data.GameStateStore
import io.github.henriquebrisola.bateponto.domain.PlayerColorPalette
import io.github.henriquebrisola.bateponto.domain.model.GameState
import io.github.henriquebrisola.bateponto.domain.model.Player
import io.github.henriquebrisola.bateponto.domain.model.ScreenPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeGameStateStore(initial: GameState? = null) : GameStateStore {
        var persisted: GameState? = initial
        override suspend fun load(): GameState? = persisted
        override suspend fun save(state: GameState) {
            persisted = state
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun restoresPersistedStateOnInit() = runTest(testDispatcher) {
        val saved = GameState(
            players = listOf(
                Player("p1", "Henrique", 0xFFEF5350L, 14),
                Player("p2", "Laila", 0xFF2979FFL, 21),
            ),
            phase = ScreenPhase.GAME,
        )
        val store = FakeGameStateStore(saved)
        val vm = GameViewModel(store)
        advanceUntilIdle()

        assertTrue(vm.isLoaded.value)
        assertEquals(ScreenPhase.GAME, vm.state.value.phase)
        assertEquals(14, vm.state.value.players[0].score)
        assertEquals(21, vm.state.value.players[1].score)
    }

    @Test
    fun preventsDuplicateColorsBetweenPlayers() = runTest(testDispatcher) {
        val store = FakeGameStateStore()
        val vm = GameViewModel(store)
        advanceUntilIdle()

        val p1 = vm.state.value.players[0]
        val p2 = vm.state.value.players[1]

        // Attempting to assign p2's color to p1 must fail
        val rejected = vm.updatePlayerColor(p1.id, p2.colorArgb)
        assertFalse(rejected)
        assertEquals(p1.colorArgb, vm.state.value.players[0].colorArgb)

        // Assigning an unused color must succeed
        val unused = PlayerColorPalette.curatedColors.last()
        val accepted = vm.updatePlayerColor(p1.id, unused)
        assertTrue(accepted)
        assertEquals(unused, vm.state.value.players[0].colorArgb)
    }

    @Test
    fun supportsNegativeScoresAndEditingPlayersWithoutLosingScores() = runTest(testDispatcher) {
        val store = FakeGameStateStore()
        val vm = GameViewModel(store)
        advanceUntilIdle()

        vm.startMatch()
        val p1Id = vm.state.value.players[0].id
        val p2Id = vm.state.value.players[1].id

        vm.incrementScore(p1Id, 10)
        vm.incrementScore(p2Id, -3)
        advanceUntilIdle()

        assertEquals(10, vm.state.value.players[0].score)
        assertEquals(-3, vm.state.value.players[1].score)

        // Enter Edit Players mode, rename p1, add a 5th player, and return to match
        vm.openEditPlayers()
        vm.updatePlayerName(p1Id, "Henrique")
        vm.addPlayer()
        vm.startMatch()
        advanceUntilIdle()

        assertEquals(ScreenPhase.GAME, vm.state.value.phase)
        assertEquals(5, vm.state.value.players.size)
        assertEquals("Henrique", vm.state.value.players[0].name)
        assertEquals(10, vm.state.value.players[0].score)
        assertEquals(-3, vm.state.value.players[1].score)
        assertEquals(0, vm.state.value.players[4].score)
        assertNotNull(store.persisted)
        assertEquals(5, store.persisted!!.players.size)
    }

    @Test
    fun reorderAndResetScoresWorkCorrectly() = runTest(testDispatcher) {
        val store = FakeGameStateStore()
        val vm = GameViewModel(store)
        advanceUntilIdle()

        vm.startMatch()
        val originalFirstId = vm.state.value.players[0].id
        val originalSecondId = vm.state.value.players[1].id
        vm.incrementScore(originalFirstId, 7)

        vm.movePlayer(0, 1)
        assertEquals(originalSecondId, vm.state.value.players[0].id)
        assertEquals(originalFirstId, vm.state.value.players[1].id)
        assertEquals(7, vm.state.value.players[1].score)

        vm.resetScores()
        advanceUntilIdle()
        assertTrue(vm.state.value.players.all { it.score == 0 })
        assertEquals(originalFirstId, vm.state.value.players[1].id)
    }

    @Test
    fun addingTwentyFivePlayersKeepsEveryColorUnique() = runTest(testDispatcher) {
        val store = FakeGameStateStore()
        val vm = GameViewModel(store)
        advanceUntilIdle()

        vm.setPlayerCount(25)
        advanceUntilIdle()

        val colors = vm.state.value.players.map { it.colorArgb }
        assertEquals(25, colors.size)
        assertEquals(25, colors.toSet().size)
    }
}
