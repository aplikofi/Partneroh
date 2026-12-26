package com.personalvault.ui.screens.categories

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.data.repository.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NewCategoryViewModel(
    private val categoryIdToEdit: Long?,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _selectedColor = MutableStateFlow(Color(0xFFFF3B30))
    val selectedColor: StateFlow<Color> = _selectedColor.asStateFlow()

    private val _selectedIconName = MutableStateFlow("HeartPulse")
    val selectedIconName: StateFlow<String> = _selectedIconName.asStateFlow()

    private val _isDefaultCategory = MutableStateFlow(false)
    val isDefaultCategory: StateFlow<Boolean> = _isDefaultCategory.asStateFlow()

    val isEditMode: Boolean = categoryIdToEdit != null

    init {
        if (categoryIdToEdit != null) {
            viewModelScope.launch {
                val category = categoryRepository.getCategoryById(categoryIdToEdit)
                if (category != null) {
                    _name.value = category.name
                    _selectedColor.value = Color(category.colorHex)
                    _selectedIconName.value = category.iconName
                    _isDefaultCategory.value = category.isDefault
                }
            }
        }
    }

    fun onNameChange(newName: String) {
        _name.value = newName
    }

    fun onColorChange(newColor: Color) {
        _selectedColor.value = newColor
    }

    fun onIconSelect(iconName: String) {
        _selectedIconName.value = iconName
    }

    fun saveCategory(onSuccess: () -> Unit) {
        val trimmedName = _name.value.trim()
        if (trimmedName.isEmpty()) return

        viewModelScope.launch {
            val colorHex = _selectedColor.value.toArgb().toLong() and 0xFFFFFFFFL
            if (isEditMode && categoryIdToEdit != null) {
                categoryRepository.updateCategory(
                    CategoryEntity(
                        id = categoryIdToEdit,
                        name = trimmedName,
                        iconName = _selectedIconName.value,
                        colorHex = colorHex,
                        isDefault = _isDefaultCategory.value
                    )
                )
            } else {
                categoryRepository.insertCategory(
                    CategoryEntity(
                        name = trimmedName,
                        iconName = _selectedIconName.value,
                        colorHex = colorHex,
                        isDefault = false
                    )
                )
            }
            onSuccess()
        }
    }

    companion object {
        fun provideFactory(
            categoryIdToEdit: Long?,
            categoryRepository: CategoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NewCategoryViewModel(categoryIdToEdit, categoryRepository) as T
            }
        }
    }
}

