package io.github.henriquebrisola.bateponto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.henriquebrisola.bateponto.data.GameStateStore
import io.github.henriquebrisola.bateponto.domain.PlayerColorPalette
import io.github.henriquebrisola.bateponto.domain.model.GameState
import io.github.henriquebrisola.bateponto.domain.model.Player
import io.github.henriquebrisola.bateponto.domain.model.ScreenPhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class GameViewModel(
    private val store: GameStateStore,
) : ViewModel() {

    private val _state = MutableStateFlow(defaultInitialState())
    val state: StateFlow<GameState> = _state.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = store.load()
            if (saved != null && saved.players.isNotEmpty()) {
                _state.value = saved
            }
            _isLoaded.value = true
        }
    }

    fun addPlayer() {
        mutateAndPersist { current ->
            val usedColors = current.players.map { it.colorArgb }.toSet()
            val newPlayer = Player(
                id = UUID.randomUUID().toString(),
                name = "",
                colorArgb = PlayerColorPalette.nextUniqueColor(usedColors),
                score = 0,
            )
            current.copy(players = current.players + newPlayer)
        }
    }

    fun removeLastPlayer() {
        mutateAndPersist { current ->
            if (current.players.size <= 1) current
            else current.copy(players = current.players.dropLast(1))
        }
    }

    fun removePlayer(playerId: String) {
        mutateAndPersist { current ->
            if (current.players.size <= 1) current
            else current.copy(players = current.players.filterNot { it.id == playerId })
        }
    }

    fun setPlayerCount(targetCount: Int) {
        val desired = targetCount.coerceAtLeast(1)
        mutateAndPersist { current ->
            val list = current.players.toMutableList()
            while (list.size > desired) {
                list.removeAt(list.lastIndex)
            }
            while (list.size < desired) {
                val used = list.map { it.colorArgb }.toSet()
                list.add(
                    Player(
                        id = UUID.randomUUID().toString(),
                        name = "",
                        colorArgb = PlayerColorPalette.nextUniqueColor(used),
                        score = 0,
                    )
                )
            }
            current.copy(players = list)
        }
    }

    fun updatePlayerName(playerId: String, name: String) {
        mutateAndPersist { current ->
            current.copy(
                players = current.players.map { player ->
                    if (player.id == playerId) player.copy(name = name) else player
                }
            )
        }
    }

    /**
     * Updates a player's color only if no other active player is using [colorArgb].
     * Returns true if applied, false if rejected due to collision.
     */
    fun updatePlayerColor(playerId: String, colorArgb: Long): Boolean {
        val current = _state.value
        val usedByOthers = current.players
            .asSequence()
            .filter { it.id != playerId }
            .map { it.colorArgb }
            .toSet()

        if (colorArgb in usedByOthers) {
            return false
        }

        mutateAndPersist { state ->
            state.copy(
                players = state.players.map { player ->
                    if (player.id == playerId) player.copy(colorArgb = colorArgb) else player
                }
            )
        }
        return true
    }

    fun startMatch() {
        mutateAndPersist { current ->
            val resetScores = !current.isEditingActiveMatch
            current.copy(
                players = if (resetScores) {
                    current.players.map { it.copy(score = 0) }
                } else {
                    current.players
                },
                phase = ScreenPhase.GAME,
                isEditingActiveMatch = false,
            )
        }
    }

    fun openEditPlayers() {
        mutateAndPersist { current ->
            current.copy(
                phase = ScreenPhase.SETUP,
                isEditingActiveMatch = true,
            )
        }
    }

    fun incrementScore(playerId: String, delta: Int = 1) {
        mutateAndPersist { current ->
            current.copy(
                players = current.players.map { player ->
                    if (player.id == playerId) player.copy(score = player.score + delta) else player
                }
            )
        }
    }

    fun setExactScore(playerId: String, newScore: Int) {
        mutateAndPersist { current ->
            current.copy(
                players = current.players.map { player ->
                    if (player.id == playerId) player.copy(score = newScore) else player
                }
            )
        }
    }

    fun movePlayer(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        mutateAndPersist { current ->
            if (fromIndex !in current.players.indices || toIndex !in current.players.indices) {
                current
            } else {
                val mutable = current.players.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                current.copy(players = mutable)
            }
        }
    }

    fun resetScores() {
        mutateAndPersist { current ->
            current.copy(
                players = current.players.map { it.copy(score = 0) },
                phase = ScreenPhase.GAME,
                isEditingActiveMatch = false,
            )
        }
    }

    fun resetToNewMatch() {
        mutateAndPersist {
            defaultInitialState()
        }
    }

    private fun mutateAndPersist(transform: (GameState) -> GameState) {
        var updatedState: GameState? = null
        _state.update { current ->
            val next = transform(current)
            updatedState = next
            next
        }
        updatedState?.let { toSave ->
            viewModelScope.launch {
                store.save(toSave)
            }
        }
    }

    companion object {
        const val DEFAULT_PLAYER_COUNT = 4

        fun defaultInitialState(): GameState {
            val players = mutableListOf<Player>()
            repeat(DEFAULT_PLAYER_COUNT) {
                val used = players.map { it.colorArgb }.toSet()
                players.add(
                    Player(
                        id = UUID.randomUUID().toString(),
                        name = "",
                        colorArgb = PlayerColorPalette.nextUniqueColor(used),
                        score = 0,
                    )
                )
            }
            return GameState(
                players = players,
                phase = ScreenPhase.SETUP,
                isEditingActiveMatch = false,
            )
        }

        fun factory(store: GameStateStore): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return GameViewModel(store) as T
                }
            }
    }
}
