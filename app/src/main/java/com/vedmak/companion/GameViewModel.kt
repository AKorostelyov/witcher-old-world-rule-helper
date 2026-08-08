package com.vedmak.companion

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

class GameViewModel : ViewModel() {
    var playerCount by mutableIntStateOf(0)
        private set

    /** Раздел, открытый в правой панели двухпанельного (планшетного) режима. */
    var selectedSectionId by mutableStateOf<String?>(null)

    fun setPlayers(count: Int) {
        playerCount = count.coerceIn(1, 5)
    }
}
