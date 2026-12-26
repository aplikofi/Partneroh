package com.personalvault.ui.screens.categories

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personalvault.PersonalVaultApp
import com.personalvault.data.local.entity.CategoryEntity
import com.personalvault.ui.components.CategoryIcons
import com.personalvault.ui.components.form.CategoryIconCatalog
import com.personalvault.ui.components.form.FormIcons
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

private val LavenderButton = Color(0xFFA78BFA)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoriesScreen(
    onBack: () -> Unit,
    onNavigateToNewCategory: () -> Unit,
    onEditCategory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = remember {
        (context.applicationContext as PersonalVaultApp).container
    }

    val viewModel: CategoriesViewModel = viewModel(
        factory = CategoriesViewModel.provideFactory(container.categoryRepository)
    )

    val categoriesWithCounts by viewModel.categoriesWithCounts.collectAsStateWithLifecycle()
    var categoryToDelete by remember { mutableStateOf<CategoryEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DeepObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // TOP HEADER matching Cat edit 1.jpeg
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Circular Back Chevron
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ElevatedSteel)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = FormIcons.ChevronLeft,
                    contentDescription = "Back",
                    tint = CrispWhite,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = "Categories",
                color = CrispWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            // Right View Mode Icon (≡)
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ElevatedSteel),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryIcons.Hamburger,
                    contentDescription = "Menu",
                    tint = CrispWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 4-COLUMN CATEGORIES GRID matching Cat edit 1.jpeg
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(
                items = categoriesWithCounts,
                key = { it.category.id }
            ) { item ->
                val category = item.category
                val categoryColor = Color(category.colorHex)
                val categoryIcon = CategoryIconCatalog.resolveIcon(category.iconName)
                val entryCountText = if (item.entryCount == 1) "1 entry" else "${item.entryCount} entries"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onEditCategory(category.id) },
                            onLongClick = {
                                if (!category.isDefault) {
                                    categoryToDelete = category
                                }
                            }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Centered Rounded Square Badge with Category Tint
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(categoryColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon,
                            contentDescription = category.name,
                            tint = categoryColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Category Name
                    Text(
                        text = category.name,
                        color = CrispWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Entry Count
                    Text(
                        text = entryCountText,
                        color = SlateGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // BOTTOM FULL-WIDTH "New Category" PILL BUTTON matching Cat edit 1.jpeg
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = onNavigateToNewCategory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LavenderButton,
                    contentColor = DeepObsidian
                )
            ) {
                Text(
                    text = "New Category",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Confirmation Dialog for deleting custom categories
    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = {
                Text(
                    text = "Delete \"${cat.name}\"?",
                    color = CrispWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "All habits and tasks assigned to this category will be safely reassigned to \"Other\".",
                    color = SlateGray,
                    fontSize = 14.sp
                )
            },
            containerColor = SlateGraphite,
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCategory(cat)
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = CrispWhite
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("Cancel", color = SlateGray)
                }
            }
        )
    }
}
