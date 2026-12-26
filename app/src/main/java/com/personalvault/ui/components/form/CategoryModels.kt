package com.personalvault.ui.components.form

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

data class CategoryItem(
    val name: String,
    val icon: ImageVector,
    val iconColor: Color,
    val containerColor: Color
)

object CategoryVectors {

    // 1. Other (4-square grid, Red-Orange #EF4444)
    val Other: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatOther",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 4f)
                horizontalLineTo(10f)
                verticalLineTo(10f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                horizontalLineTo(14f)
                close()
                moveTo(4f, 14f)
                horizontalLineTo(10f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(14f, 14f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(14f)
                close()
            }
        }.build()
    }

    // 2. Health (Medical cross with pulse wave, Crimson #F43F5E)
    val Health: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatHealth",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19f, 10.5f)
                horizontalLineTo(15.5f)
                lineTo(14.2f, 7.5f)
                lineTo(12.2f, 12.5f)
                lineTo(10.8f, 9.5f)
                lineTo(9.5f, 10.5f)
                horizontalLineTo(5f)
                curveTo(4.2f, 10.5f, 3.5f, 11.2f, 3.5f, 12f)
                curveTo(3.5f, 12.8f, 4.2f, 13.5f, 5f, 13.5f)
                horizontalLineTo(8.5f)
                lineTo(9.8f, 16.5f)
                lineTo(11.8f, 11.5f)
                lineTo(13.2f, 14.5f)
                lineTo(14.5f, 13.5f)
                horizontalLineTo(19f)
                curveTo(19.8f, 13.5f, 20.5f, 12.8f, 20.5f, 12f)
                curveTo(20.5f, 11.2f, 19.8f, 10.5f, 19f, 10.5f)
                close()
                moveTo(10.5f, 4f)
                horizontalLineTo(13.5f)
                verticalLineTo(7f)
                horizontalLineTo(10.5f)
                close()
                moveTo(10.5f, 17f)
                horizontalLineTo(13.5f)
                verticalLineTo(20f)
                horizontalLineTo(10.5f)
                close()
            }
        }.build()
    }

    // 3. Study (Graduation cap, Rose/Berry #E11D48)
    val Study: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatStudy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 3f)
                lineTo(1f, 9f)
                lineTo(12f, 15f)
                lineTo(21f, 10.09f)
                verticalLineTo(17f)
                horizontalLineTo(23f)
                verticalLineTo(9f)
                lineTo(12f, 3f)
                close()
                moveTo(5f, 13.18f)
                verticalLineTo(17.18f)
                lineTo(12f, 21f)
                lineTo(19f, 17.18f)
                verticalLineTo(13.18f)
                lineTo(12f, 17f)
                lineTo(5f, 13.18f)
                close()
            }
        }.build()
    }

    // 4. Work (Briefcase, Violet/Purple #A855F7)
    val Work: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatWork",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(20f, 6f)
                horizontalLineTo(16f)
                verticalLineTo(4f)
                curveTo(16f, 2.9f, 15.1f, 2f, 14f, 2f)
                horizontalLineTo(10f)
                curveTo(8.9f, 2f, 8f, 2.9f, 8f, 4f)
                verticalLineTo(6f)
                horizontalLineTo(4f)
                curveTo(2.9f, 6f, 2f, 6.9f, 2f, 8f)
                verticalLineTo(19f)
                curveTo(2f, 20.1f, 2.9f, 21f, 4f, 21f)
                horizontalLineTo(20f)
                curveTo(21.1f, 21f, 22f, 20.1f, 22f, 19f)
                verticalLineTo(8f)
                curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f)
                close()
                moveTo(10f, 4f)
                horizontalLineTo(14f)
                verticalLineTo(6f)
                horizontalLineTo(10f)
                verticalLineTo(4f)
                close()
                moveTo(20f, 19f)
                horizontalLineTo(4f)
                verticalLineTo(15f)
                horizontalLineTo(10f)
                verticalLineTo(16f)
                curveTo(10f, 16.55f, 10.45f, 17f, 11f, 17f)
                horizontalLineTo(13f)
                curveTo(13.55f, 17f, 14f, 16.55f, 14f, 16f)
                verticalLineTo(15f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                close()
            }
        }.build()
    }

    // 5. Home (House, Indigo/Purple #8B5CF6)
    val Home: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatHome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(10f, 20f)
                verticalLineTo(14f)
                horizontalLineTo(14f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(12f)
                horizontalLineTo(22f)
                lineTo(12f, 3f)
                lineTo(2f, 12f)
                horizontalLineTo(5f)
                verticalLineTo(20f)
                horizontalLineTo(10f)
                close()
            }
        }.build()
    }

    // 6. Art (Palette, Periwinkle #818CF8)
    val Art: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatArt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 3f)
                curveTo(6.5f, 3f, 2f, 7.5f, 2f, 13f)
                curveTo(2f, 16.5f, 4.8f, 19.3f, 8.3f, 19.3f)
                curveTo(9.3f, 19.3f, 10.2f, 18.9f, 10.8f, 18.2f)
                curveTo(11.4f, 17.6f, 11.8f, 17.2f, 12.5f, 17.2f)
                curveTo(13.6f, 17.2f, 14.5f, 18.1f, 14.5f, 19.2f)
                verticalLineTo(19.5f)
                curveTo(14.5f, 20.9f, 15.6f, 22f, 17f, 22f)
                curveTo(19.8f, 22f, 22f, 18f, 22f, 13f)
                curveTo(22f, 7.5f, 17.5f, 3f, 12f, 3f)
                close()
                moveTo(6.5f, 11.5f)
                curveTo(5.7f, 11.5f, 5f, 10.8f, 5f, 10f)
                curveTo(5f, 9.2f, 5.7f, 8.5f, 6.5f, 8.5f)
                curveTo(7.3f, 8.5f, 8f, 9.2f, 8f, 10f)
                curveTo(8f, 10.8f, 7.3f, 11.5f, 6.5f, 11.5f)
                close()
                moveTo(9.5f, 7.5f)
                curveTo(8.7f, 7.5f, 8f, 6.8f, 8f, 6f)
                curveTo(8f, 5.2f, 8.7f, 4.5f, 9.5f, 4.5f)
                curveTo(10.3f, 4.5f, 11f, 5.2f, 11f, 6f)
                curveTo(11f, 6.8f, 10.3f, 7.5f, 9.5f, 7.5f)
                close()
                moveTo(14.5f, 7.5f)
                curveTo(13.7f, 7.5f, 13f, 6.8f, 13f, 6f)
                curveTo(13f, 5.2f, 13.7f, 4.5f, 14.5f, 4.5f)
                curveTo(15.3f, 4.5f, 16f, 5.2f, 16f, 6f)
                curveTo(16f, 6.8f, 15.3f, 7.5f, 14.5f, 7.5f)
                close()
                moveTo(17.5f, 11.5f)
                curveTo(16.7f, 11.5f, 16f, 10.8f, 16f, 10f)
                curveTo(16f, 9.2f, 16.7f, 8.5f, 17.5f, 8.5f)
                curveTo(18.3f, 8.5f, 19f, 9.2f, 19f, 10f)
                curveTo(19f, 10.8f, 18.3f, 11.5f, 17.5f, 11.5f)
                close()
            }
        }.build()
    }

    // 7. Gym (Fitness leaping figure, Sky Blue #38BDF8)
    val Gym: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatGym",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(13.49f, 5.48f)
                curveTo(14.04f, 4.93f, 14.04f, 4.04f, 13.49f, 3.49f)
                curveTo(12.94f, 2.94f, 12.05f, 2.94f, 11.5f, 3.49f)
                curveTo(10.95f, 4.04f, 10.95f, 4.93f, 11.5f, 5.48f)
                curveTo(12.05f, 6.03f, 12.94f, 6.03f, 13.49f, 5.48f)
                close()
                moveTo(20.5f, 5.5f)
                lineTo(14.5f, 9.5f)
                lineTo(12.5f, 7.5f)
                lineTo(10.5f, 9.5f)
                lineTo(3.5f, 5.5f)
                lineTo(2.5f, 7f)
                lineTo(8.5f, 10.5f)
                lineTo(7f, 16f)
                lineTo(3f, 17f)
                lineTo(3.5f, 19f)
                lineTo(9f, 18f)
                lineTo(11f, 12.5f)
                lineTo(13f, 14.5f)
                lineTo(13.5f, 21f)
                horizontalLineTo(15.5f)
                lineTo(15f, 13.5f)
                lineTo(13.5f, 11f)
                lineTo(15.5f, 10f)
                lineTo(21.5f, 7f)
                lineTo(20.5f, 5.5f)
                close()
            }
        }.build()
    }

    // 8. Outdoor (Nature / Tree, Teal #14B8A6)
    val Outdoor: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatOutdoor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2f)
                curveTo(9.24f, 2f, 7f, 4.24f, 7f, 7f)
                curveTo(7f, 7.38f, 7.04f, 7.74f, 7.12f, 8.1f)
                curveTo(5.34f, 8.58f, 4f, 10.14f, 4f, 12f)
                curveTo(4f, 14.21f, 5.79f, 16f, 8f, 16f)
                horizontalLineTo(11f)
                verticalLineTo(21f)
                horizontalLineTo(13f)
                verticalLineTo(16f)
                horizontalLineTo(16f)
                curveTo(18.21f, 16f, 20f, 14.21f, 20f, 12f)
                curveTo(20f, 10.02f, 18.52f, 8.4f, 16.63f, 8.04f)
                curveTo(16.86f, 7.4f, 17f, 6.72f, 17f, 6f)
                curveTo(17f, 3.79f, 14.76f, 2f, 12f, 2f)
                close()
            }
        }.build()
    }

    // 9. Mental health (Head profile with brain/soundwaves, Green #10B981)
    val MentalHealth: ImageVector by lazy {
        ImageVector.Builder(
            name = "CatMentalHealth",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 14.54f, 4.06f, 16.83f, 5.76f, 18.46f)
                lineTo(5f, 21f)
                lineTo(7.85f, 20.35f)
                curveTo(9.11f, 20.77f, 10.51f, 21f, 12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                close()
                moveTo(9f, 15f)
                horizontalLineTo(7.5f)
                verticalLineTo(9f)
                horizontalLineTo(9f)
                verticalLineTo(15f)
                close()
                moveTo(12.75f, 16f)
                horizontalLineTo(11.25f)
                verticalLineTo(8f)
                horizontalLineTo(12.75f)
                verticalLineTo(16f)
                close()
                moveTo(16.5f, 15f)
                horizontalLineTo(15f)
                verticalLineTo(9f)
                horizontalLineTo(16.5f)
                verticalLineTo(15f)
                close()
            }
        }.build()
    }

    // Gear icon for "Manage Categories" button
    val Gear: ImageVector by lazy {
        ImageVector.Builder(
            name = "Gear",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(19.14f, 12.94f)
                curveTo(19.18f, 12.63f, 19.2f, 12.32f, 19.2f, 12f)
                curveTo(19.2f, 11.68f, 19.18f, 11.37f, 19.14f, 11.06f)
                lineTo(21.41f, 9.29f)
                curveTo(21.62f, 9.13f, 21.68f, 8.83f, 21.54f, 8.6f)
                lineTo(19.4f, 4.88f)
                curveTo(19.26f, 4.64f, 18.97f, 4.56f, 18.73f, 4.65f)
                lineTo(16.06f, 5.73f)
                curveTo(15.5f, 5.3f, 14.89f, 4.96f, 14.23f, 4.71f)
                lineTo(13.82f, 1.88f)
                curveTo(13.78f, 1.62f, 13.56f, 1.43f, 13.3f, 1.43f)
                horizontalLineTo(8.7f)
                curveTo(8.44f, 1.43f, 8.22f, 1.62f, 8.18f, 1.88f)
                lineTo(7.77f, 4.71f)
                curveTo(7.11f, 4.96f, 6.5f, 5.3f, 5.94f, 5.73f)
                lineTo(3.27f, 4.65f)
                curveTo(3.03f, 4.56f, 2.74f, 4.64f, 2.6f, 4.88f)
                lineTo(0.46f, 8.6f)
                curveTo(0.32f, 8.84f, 0.38f, 9.13f, 0.59f, 9.29f)
                lineTo(2.86f, 11.06f)
                curveTo(2.82f, 11.37f, 2.8f, 11.69f, 2.8f, 12f)
                curveTo(2.8f, 12.31f, 2.82f, 12.63f, 2.86f, 12.94f)
                lineTo(0.59f, 14.71f)
                curveTo(0.38f, 14.87f, 0.32f, 15.16f, 0.46f, 15.4f)
                lineTo(2.6f, 19.12f)
                curveTo(2.74f, 19.36f, 3.03f, 19.44f, 3.27f, 19.35f)
                lineTo(5.94f, 18.27f)
                curveTo(6.5f, 18.7f, 7.11f, 19.04f, 7.77f, 19.29f)
                lineTo(8.18f, 22.12f)
                curveTo(8.22f, 22.38f, 8.44f, 22.57f, 8.7f, 22.57f)
                horizontalLineTo(13.3f)
                curveTo(13.56f, 22.57f, 13.78f, 22.38f, 13.82f, 22.12f)
                lineTo(14.23f, 19.29f)
                curveTo(14.89f, 19.04f, 15.5f, 18.7f, 16.06f, 18.27f)
                lineTo(18.73f, 19.35f)
                curveTo(18.97f, 19.44f, 19.26f, 19.36f, 19.4f, 19.12f)
                lineTo(21.54f, 15.4f)
                curveTo(21.68f, 15.16f, 21.62f, 14.87f, 21.41f, 14.71f)
                lineTo(19.14f, 12.94f)
                close()
                moveTo(11f, 15.5f)
                curveTo(9.07f, 15.5f, 7.5f, 13.93f, 7.5f, 12f)
                curveTo(7.5f, 10.07f, 9.07f, 8.5f, 11f, 8.5f)
                curveTo(12.93f, 8.5f, 14.5f, 10.07f, 14.5f, 12f)
                curveTo(14.5f, 13.93f, 12.93f, 15.5f, 11f, 15.5f)
                close()
            }
        }.build()
    }
}

/**
 * 9 Exact Default Categories matching `_design_ref/Habit Category.jpeg`
 */
val DEFAULT_CATEGORIES: List<CategoryItem> = listOf(
    CategoryItem(
        name = "Other",
        icon = CategoryVectors.Other,
        iconColor = Color(0xFFEF4444),
        containerColor = Color(0x33EF4444)
    ),
    CategoryItem(
        name = "Health",
        icon = CategoryVectors.Health,
        iconColor = Color(0xFFF43F5E),
        containerColor = Color(0x33F43F5E)
    ),
    CategoryItem(
        name = "Study",
        icon = CategoryVectors.Study,
        iconColor = Color(0xFFE11D48),
        containerColor = Color(0x33E11D48)
    ),
    CategoryItem(
        name = "Work",
        icon = CategoryVectors.Work,
        iconColor = Color(0xFFA855F7),
        containerColor = Color(0x33A855F7)
    ),
    CategoryItem(
        name = "Home",
        icon = CategoryVectors.Home,
        iconColor = Color(0xFF8B5CF6),
        containerColor = Color(0x338B5CF6)
    ),
    CategoryItem(
        name = "Art",
        icon = CategoryVectors.Art,
        iconColor = Color(0xFF818CF8),
        containerColor = Color(0x33818CF8)
    ),
    CategoryItem(
        name = "Gym",
        icon = CategoryVectors.Gym,
        iconColor = Color(0xFF38BDF8),
        containerColor = Color(0x3338BDF8)
    ),
    CategoryItem(
        name = "Outdoor",
        icon = CategoryVectors.Outdoor,
        iconColor = Color(0xFF14B8A6),
        containerColor = Color(0x3314B8A6)
    ),
    CategoryItem(
        name = "Mental health",
        icon = CategoryVectors.MentalHealth,
        iconColor = Color(0xFF10B981),
        containerColor = Color(0x3310B981)
    )
)

/**
 * Helper to fetch category visual info by name across all screens.
 */
fun getCategoryInfo(name: String?): CategoryItem {
    if (name.isNullOrBlank()) return DEFAULT_CATEGORIES.first()
    val defaultMatch = DEFAULT_CATEGORIES.firstOrNull { it.name.equals(name, ignoreCase = true) }
    if (defaultMatch != null) return defaultMatch

    val icon = CategoryIconCatalog.resolveIcon(name)
    val color = Color(0xFFA78BFA)
    return CategoryItem(
        name = name,
        icon = icon,
        iconColor = color,
        containerColor = color.copy(alpha = 0.22f)
    )
}

