package com.personalvault.ui.screens.money

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.OverviewCardConfigEntity
import com.personalvault.data.local.entity.OverviewCardKey
import com.personalvault.data.repository.MoneyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CustomizeOverviewUiState(
    val configs: List<OverviewCardConfigEntity> = OverviewCardKey.defaultConfigs(),
    val isDefault: Boolean = true
)

class CustomizeOverviewViewModel(
    private val moneyRepository: MoneyRepository
) : ViewModel() {

    val uiState: StateFlow<CustomizeOverviewUiState> = moneyRepository
        .getOverviewCardConfigsStream()
        .map { configs ->
            val sorted = configs.sortedBy { it.sortOrder }
            val defaults = OverviewCardKey.defaultConfigs()
            val matchesDefault = sorted.size == defaults.size &&
                sorted.zip(defaults).all { (a, b) ->
                    a.cardKey == b.cardKey && a.isVisible == b.isVisible && a.sortOrder == b.sortOrder
                }
            CustomizeOverviewUiState(
                configs = sorted,
                isDefault = matchesDefault
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CustomizeOverviewUiState()
        )

    fun onToggleVisibility(cardKey: String, isVisible: Boolean) {
        viewModelScope.launch {
            moneyRepository.setOverviewCardVisible(cardKey, isVisible)
        }
    }

    fun onSaveOrder(reordered: List<OverviewCardConfigEntity>) {
        viewModelScope.launch {
            moneyRepository.saveOverviewCardConfigs(reordered)
        }
    }

    fun onRestoreDefaults() {
        viewModelScope.launch {
            moneyRepository.restoreDefaultOverviewCardConfigs()
        }
    }

    companion object {
        fun provideFactory(
            moneyRepository: MoneyRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CustomizeOverviewViewModel(moneyRepository) as T
            }
        }
    }
}

