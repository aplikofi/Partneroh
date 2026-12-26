package com.personalvault.ui.components.form

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

data class IconItem(
    val name: String,
    val vector: ImageVector
)

data class IconCategoryGroup(
    val title: String,
    val icons: List<IconItem>
)

object CategoryIconCatalog {

    private inline fun buildIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    // ==========================================
    // 1. HEALTH & FITNESS
    // ==========================================
    val HeartPulse = buildIcon("HeartPulse") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 21.35f)
            lineTo(10.55f, 20.03f)
            curveTo(5.4f, 15.36f, 2f, 12.28f, 2f, 8.5f)
            curveTo(2f, 5.42f, 4.42f, 3f, 7.5f, 3f)
            curveTo(9.24f, 3f, 10.91f, 3.81f, 12f, 5.09f)
            curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f)
            curveTo(19.58f, 3f, 22f, 5.42f, 22f, 8.5f)
            curveTo(22f, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f)
            lineTo(12f, 21.35f)
            close()
        }
    }

    val MedicalCross = CategoryVectors.Health

    val Dumbbell = buildIcon("Dumbbell") {
        path(fill = SolidColor(Color.White)) {
            moveTo(6.5f, 5f)
            horizontalLineTo(4f)
            verticalLineTo(19f)
            horizontalLineTo(6.5f)
            verticalLineTo(15f)
            horizontalLineTo(17.5f)
            verticalLineTo(19f)
            horizontalLineTo(20f)
            verticalLineTo(5f)
            horizontalLineTo(17.5f)
            verticalLineTo(9f)
            horizontalLineTo(6.5f)
            verticalLineTo(5f)
            close()
            moveTo(2f, 8f)
            horizontalLineTo(4f)
            verticalLineTo(16f)
            horizontalLineTo(2f)
            close()
            moveTo(20f, 8f)
            horizontalLineTo(22f)
            verticalLineTo(16f)
            horizontalLineTo(20f)
            close()
        }
    }

    val YogaStretching = buildIcon("YogaStretching") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(13.1f, 2f, 14f, 2.9f, 14f, 4f)
            curveTo(14f, 5.1f, 13.1f, 6f, 12f, 6f)
            curveTo(10.9f, 6f, 10f, 5.1f, 10f, 4f)
            curveTo(10f, 2.9f, 10.9f, 2f, 12f, 2f)
            close()
            moveTo(21f, 9f)
            horizontalLineTo(15f)
            verticalLineTo(22f)
            horizontalLineTo(13f)
            verticalLineTo(16f)
            horizontalLineTo(11f)
            verticalLineTo(22f)
            horizontalLineTo(9f)
            verticalLineTo(9f)
            horizontalLineTo(3f)
            verticalLineTo(7f)
            horizontalLineTo(21f)
            verticalLineTo(9f)
            close()
        }
    }

    val WaterDrop = buildIcon("WaterDrop") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2.69f)
            lineTo(7.05f, 8.14f)
            curveTo(4.9f, 10.51f, 4.9f, 14.1f, 7.05f, 16.47f)
            curveTo(9.2f, 18.84f, 12.7f, 18.84f, 14.85f, 16.47f)
            curveTo(17f, 14.1f, 17f, 10.51f, 14.85f, 8.14f)
            lineTo(12f, 2.69f)
            close()
        }
    }

    val Apple = buildIcon("Apple") {
        path(fill = SolidColor(Color.White)) {
            moveTo(18.71f, 19.5f)
            curveTo(17.88f, 20.74f, 17f, 21.95f, 15.66f, 21.97f)
            curveTo(14.32f, 22f, 13.89f, 21.18f, 12.37f, 21.18f)
            curveTo(10.84f, 21.18f, 10.37f, 21.95f, 9.1f, 22f)
            curveTo(7.79f, 22.05f, 6.8f, 20.68f, 5.96f, 19.47f)
            curveTo(4.25f, 17f, 2.94f, 12.45f, 4.7f, 9.39f)
            curveTo(5.57f, 7.87f, 7.13f, 6.91f, 8.82f, 6.88f)
            curveTo(10.1f, 6.86f, 11.32f, 7.75f, 12.11f, 7.75f)
            curveTo(12.89f, 7.75f, 14.37f, 6.68f, 15.92f, 6.84f)
            curveTo(16.57f, 6.87f, 18.39f, 7.1f, 19.56f, 8.82f)
            curveTo(19.47f, 8.88f, 17.39f, 10.1f, 17.41f, 12.63f)
            curveTo(17.44f, 15.65f, 20.06f, 16.66f, 20.12f, 16.69f)
            close()
            moveTo(14.97f, 4.97f)
            curveTo(15.63f, 4.17f, 16.08f, 3.05f, 15.96f, 1.93f)
            curveTo(15f, 1.97f, 13.85f, 2.58f, 13.2f, 3.34f)
            curveTo(12.62f, 4.01f, 12.11f, 5.15f, 12.25f, 6.24f)
            curveTo(13.33f, 6.32f, 14.41f, 5.67f, 14.97f, 4.97f)
            close()
        }
    }

    val RunningShoe = buildIcon("RunningShoe") {
        path(fill = SolidColor(Color.White)) {
            moveTo(2f, 18f)
            horizontalLineTo(22f)
            verticalLineTo(20f)
            horizontalLineTo(2f)
            close()
            moveTo(3f, 16f)
            lineTo(8f, 7f)
            lineTo(13f, 11f)
            lineTo(19f, 10f)
            lineTo(22f, 16f)
            horizontalLineTo(3f)
            close()
        }
    }

    val BedSleep = buildIcon("BedSleep") {
        path(fill = SolidColor(Color.White)) {
            moveTo(7f, 13f)
            curveTo(8.66f, 13f, 10f, 11.66f, 10f, 10f)
            curveTo(10f, 8.34f, 8.66f, 7f, 7f, 7f)
            curveTo(5.34f, 7f, 4f, 8.34f, 4f, 10f)
            curveTo(4f, 11.66f, 5.34f, 13f, 7f, 13f)
            close()
            moveTo(19f, 7f)
            horizontalLineTo(11f)
            verticalLineTo(14f)
            horizontalLineTo(3f)
            verticalLineTo(5f)
            horizontalLineTo(1f)
            verticalLineTo(20f)
            horizontalLineTo(3f)
            verticalLineTo(17f)
            horizontalLineTo(21f)
            verticalLineTo(20f)
            horizontalLineTo(23f)
            verticalLineTo(11f)
            curveTo(23f, 8.79f, 21.21f, 7f, 19f, 7f)
            close()
        }
    }

    val ScaleWeight = buildIcon("ScaleWeight") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            close()
            moveTo(12f, 6f)
            curveTo(13.66f, 6f, 15f, 7.34f, 15f, 9f)
            curveTo(15f, 10.66f, 13.66f, 12f, 12f, 12f)
            curveTo(10.34f, 12f, 9f, 10.66f, 9f, 9f)
            curveTo(9f, 7.34f, 10.34f, 6f, 12f, 6f)
            close()
        }
    }

    val MoonPhase = buildIcon("MoonPhase") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12.3f, 2f)
            curveTo(6.78f, 2f, 2.3f, 6.48f, 2.3f, 12f)
            curveTo(2.3f, 17.52f, 6.78f, 22f, 12.3f, 22f)
            curveTo(15.28f, 22f, 17.96f, 20.69f, 19.8f, 18.61f)
            curveTo(13.48f, 18.19f, 8.44f, 12.89f, 8.89f, 6.46f)
            curveTo(9.08f, 3.73f, 10.39f, 1.34f, 12.3f, 2f)
            close()
        }
    }

    val LungsBreathing = buildIcon("LungsBreathing") {
        path(fill = SolidColor(Color.White)) {
            moveTo(11f, 4f)
            verticalLineTo(10.5f)
            curveTo(10f, 10f, 8.5f, 10f, 7f, 10.5f)
            curveTo(5f, 11.2f, 3.5f, 13f, 3.5f, 15.5f)
            curveTo(3.5f, 18.5f, 6f, 21f, 9f, 21f)
            curveTo(10.5f, 21f, 11.5f, 20f, 12f, 19f)
            curveTo(12.5f, 20f, 13.5f, 21f, 15f, 21f)
            curveTo(18f, 21f, 20.5f, 18.5f, 20.5f, 15.5f)
            curveTo(20.5f, 13f, 19f, 11.2f, 17f, 10.5f)
            curveTo(15.5f, 10f, 14f, 10f, 13f, 10.5f)
            verticalLineTo(4f)
            horizontalLineTo(11f)
            close()
        }
    }

    val GlassWater = buildIcon("GlassWater") {
        path(fill = SolidColor(Color.White)) {
            moveTo(5.5f, 3f)
            lineTo(7.5f, 21f)
            horizontalLineTo(16.5f)
            lineTo(18.5f, 3f)
            horizontalLineTo(5.5f)
            close()
            moveTo(8.5f, 19f)
            lineTo(7.2f, 7f)
            horizontalLineTo(16.8f)
            lineTo(15.5f, 19f)
            horizontalLineTo(8.5f)
            close()
        }
    }

    val PillMedicine = buildIcon("PillMedicine") {
        path(fill = SolidColor(Color.White)) {
            moveTo(6f, 3f)
            curveTo(4.34f, 3f, 3f, 4.34f, 3f, 6f)
            verticalLineTo(18f)
            curveTo(3f, 19.66f, 4.34f, 21f, 6f, 21f)
            horizontalLineTo(18f)
            curveTo(19.66f, 21f, 21f, 19.66f, 21f, 18f)
            verticalLineTo(6f)
            curveTo(21f, 4.34f, 19.66f, 3f, 18f, 3f)
            horizontalLineTo(6f)
            close()
            moveTo(11f, 6f)
            horizontalLineTo(13f)
            verticalLineTo(11f)
            horizontalLineTo(18f)
            verticalLineTo(13f)
            horizontalLineTo(13f)
            verticalLineTo(18f)
            horizontalLineTo(11f)
            verticalLineTo(13f)
            horizontalLineTo(6f)
            verticalLineTo(11f)
            horizontalLineTo(11f)
            verticalLineTo(6f)
            close()
        }
    }

    // ==========================================
    // 2. SPORTS & OUTDOORS
    // ==========================================
    val Gym = CategoryVectors.Gym
    val Outdoor = CategoryVectors.Outdoor

    val SoccerBall = buildIcon("SoccerBall") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12f, 5f)
            lineTo(15.5f, 7.5f)
            lineTo(14f, 12f)
            lineTo(10f, 12f)
            lineTo(8.5f, 7.5f)
            close()
        }
    }

    val Basketball = buildIcon("Basketball") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12f, 4f)
            curveTo(13.4f, 6.4f, 14.1f, 9.1f, 14.1f, 12f)
            curveTo(14.1f, 14.9f, 13.4f, 17.6f, 12f, 20f)
            curveTo(10.6f, 17.6f, 9.9f, 14.9f, 9.9f, 12f)
            curveTo(9.9f, 9.1f, 10.6f, 6.4f, 12f, 4f)
            close()
        }
    }

    val Tennis = buildIcon("Tennis") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(17f, 12f)
            curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f)
            curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
            curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f)
            curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
            close()
        }
    }

    val Swimming = buildIcon("Swimming") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 4.5f)
            curveTo(19.83f, 4.5f, 20.5f, 3.83f, 20.5f, 3f)
            curveTo(20.5f, 2.17f, 19.83f, 1.5f, 19f, 1.5f)
            curveTo(18.17f, 1.5f, 17.5f, 2.17f, 17.5f, 3f)
            curveTo(17.5f, 3.83f, 18.17f, 4.5f, 19f, 4.5f)
            close()
            moveTo(1f, 18f)
            curveTo(2.5f, 18f, 3.5f, 19f, 5f, 19f)
            curveTo(6.5f, 19f, 7.5f, 18f, 9f, 18f)
            curveTo(10.5f, 18f, 11.5f, 19f, 13f, 19f)
            curveTo(14.5f, 19f, 15.5f, 18f, 17f, 18f)
            curveTo(18.5f, 18f, 19.5f, 19f, 21f, 19f)
            curveTo(22.5f, 19f, 23f, 18.5f, 23f, 18.5f)
            lineTo(23f, 21f)
            curveTo(23f, 21f, 22f, 21.5f, 21f, 21.5f)
            curveTo(19.5f, 21.5f, 18.5f, 20.5f, 17f, 20.5f)
            curveTo(15.5f, 20.5f, 14.5f, 21.5f, 13f, 21.5f)
            curveTo(11.5f, 21.5f, 10.5f, 20.5f, 9f, 20.5f)
            curveTo(7.5f, 20.5f, 6.5f, 21.5f, 5f, 21.5f)
            curveTo(3.5f, 21.5f, 2.5f, 20.5f, 1f, 20.5f)
            lineTo(1f, 18f)
            close()
            moveTo(7.5f, 9.5f)
            lineTo(12.5f, 12f)
            lineTo(17.5f, 9.5f)
            lineTo(19f, 11f)
            lineTo(14f, 14f)
            lineTo(6f, 11.5f)
            close()
        }
    }

    val CyclingBike = buildIcon("CyclingBike") {
        path(fill = SolidColor(Color.White)) {
            moveTo(15.5f, 5.5f)
            curveTo(16.33f, 5.5f, 17f, 4.83f, 17f, 4f)
            curveTo(17f, 3.17f, 16.33f, 2.5f, 15.5f, 2.5f)
            curveTo(14.67f, 2.5f, 14f, 3.17f, 14f, 4f)
            curveTo(14f, 4.83f, 14.67f, 5.5f, 15.5f, 5.5f)
            close()
            moveTo(5f, 12f)
            curveTo(2.24f, 12f, 0f, 14.24f, 0f, 17f)
            curveTo(0f, 19.76f, 2.24f, 22f, 5f, 22f)
            curveTo(7.76f, 22f, 10f, 19.76f, 10f, 17f)
            curveTo(10f, 14.24f, 7.76f, 12f, 5f, 12f)
            close()
            moveTo(19f, 12f)
            curveTo(16.24f, 12f, 14f, 14.24f, 14f, 17f)
            curveTo(14f, 19.76f, 16.24f, 22f, 19f, 22f)
            curveTo(21.76f, 22f, 24f, 19.76f, 24f, 17f)
            curveTo(24f, 14.24f, 21.76f, 12f, 19f, 12f)
            close()
        }
    }

    val HikingBoot = buildIcon("HikingBoot") {
        path(fill = SolidColor(Color.White)) {
            moveTo(13.5f, 5.5f)
            curveTo(14.6f, 5.5f, 15.5f, 4.6f, 15.5f, 3.5f)
            curveTo(15.5f, 2.4f, 14.6f, 1.5f, 13.5f, 1.5f)
            curveTo(12.4f, 1.5f, 11.5f, 2.4f, 11.5f, 3.5f)
            curveTo(11.5f, 4.6f, 12.4f, 5.5f, 13.5f, 5.5f)
            close()
            moveTo(9.8f, 8.9f)
            lineTo(7f, 23f)
            horizontalLineTo(9.1f)
            lineTo(10.9f, 15f)
            lineTo(13f, 17f)
            verticalLineTo(23f)
            horizontalLineTo(15f)
            verticalLineTo(15.5f)
            lineTo(12.9f, 13.5f)
            lineTo(13.5f, 10.5f)
            curveTo(14.8f, 12f, 16.8f, 13f, 19f, 13f)
            verticalLineTo(11f)
            curveTo(17.1f, 11f, 15.5f, 10f, 14.7f, 8.6f)
            lineTo(13.7f, 7f)
            curveTo(13.3f, 6.4f, 12.7f, 6f, 12f, 6f)
            curveTo(11.7f, 6f, 11.5f, 6.1f, 11.2f, 6.1f)
            lineTo(6f, 8.3f)
            verticalLineTo(13f)
            horizontalLineTo(8f)
            verticalLineTo(9.6f)
            lineTo(9.8f, 8.9f)
            close()
        }
    }

    val CampingTent = buildIcon("CampingTent") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 3f)
            lineTo(2f, 21f)
            horizontalLineTo(22f)
            lineTo(12f, 3f)
            close()
            moveTo(12f, 7.5f)
            lineTo(18f, 19f)
            horizontalLineTo(6f)
            lineTo(12f, 7.5f)
            close()
        }
    }

    val Trophy = buildIcon("Trophy") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 5f)
            horizontalLineTo(17f)
            verticalLineTo(3f)
            horizontalLineTo(7f)
            verticalLineTo(5f)
            horizontalLineTo(5f)
            curveTo(3.9f, 5f, 3f, 5.9f, 3f, 7f)
            verticalLineTo(8f)
            curveTo(3f, 10.55f, 4.92f, 12.64f, 7.39f, 12.94f)
            curveTo(8.11f, 14.41f, 9.42f, 15.53f, 11f, 15.86f)
            verticalLineTo(19f)
            horizontalLineTo(8f)
            verticalLineTo(21f)
            horizontalLineTo(16f)
            verticalLineTo(19f)
            horizontalLineTo(13f)
            verticalLineTo(15.86f)
            curveTo(14.58f, 15.53f, 15.89f, 14.41f, 16.61f, 12.94f)
            curveTo(19.08f, 12.64f, 21f, 10.55f, 21f, 8f)
            verticalLineTo(7f)
            curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
            close()
        }
    }

    val GamepadController = buildIcon("GamepadController") {
        path(fill = SolidColor(Color.White)) {
            moveTo(21f, 6f)
            horizontalLineTo(3f)
            curveTo(1.9f, 6f, 1f, 6.9f, 1f, 8f)
            verticalLineTo(16f)
            curveTo(1f, 17.1f, 1.9f, 18f, 3f, 18f)
            horizontalLineTo(21f)
            curveTo(22.1f, 18f, 23f, 17.1f, 23f, 16f)
            verticalLineTo(8f)
            curveTo(23f, 6.9f, 22.1f, 6f, 21f, 6f)
            close()
            moveTo(9f, 13f)
            horizontalLineTo(7f)
            verticalLineTo(15f)
            horizontalLineTo(6f)
            verticalLineTo(13f)
            horizontalLineTo(4f)
            verticalLineTo(12f)
            horizontalLineTo(6f)
            verticalLineTo(10f)
            horizontalLineTo(7f)
            verticalLineTo(12f)
            horizontalLineTo(9f)
            verticalLineTo(13f)
            close()
        }
    }

    val Flag = buildIcon("Flag") {
        path(fill = SolidColor(Color.White)) {
            moveTo(14.4f, 6f)
            lineTo(14f, 4f)
            horizontalLineTo(5f)
            verticalLineTo(21f)
            horizontalLineTo(7f)
            verticalLineTo(14f)
            horizontalLineTo(12.6f)
            lineTo(13f, 16f)
            horizontalLineTo(20f)
            verticalLineTo(6f)
            horizontalLineTo(14.4f)
            close()
        }
    }

    // ==========================================
    // 3. EDUCATION & PRODUCTIVITY
    // ==========================================
    val GraduationCap = CategoryVectors.Study
    val BriefcaseWork = CategoryVectors.Work

    val BookStudy = buildIcon("BookStudy") {
        path(fill = SolidColor(Color.White)) {
            moveTo(21f, 5f)
            curveTo(19.89f, 4.65f, 18.67f, 4.5f, 17.5f, 4.5f)
            curveTo(15.55f, 4.5f, 13.45f, 4.9f, 12f, 6f)
            curveTo(10.55f, 4.9f, 8.45f, 4.5f, 6.5f, 4.5f)
            curveTo(4.55f, 4.5f, 2.45f, 4.9f, 1f, 6f)
            verticalLineTo(20.65f)
            curveTo(1f, 20.9f, 1.25f, 21.15f, 1.5f, 21.15f)
            curveTo(1.6f, 21.15f, 1.65f, 21.1f, 1.75f, 21.1f)
            curveTo(3.1f, 20.45f, 5.05f, 20f, 6.5f, 20f)
            curveTo(8.45f, 20f, 10.55f, 20.4f, 12f, 21.5f)
            curveTo(13.35f, 20.65f, 15.8f, 20f, 17.5f, 20f)
            curveTo(19.15f, 20f, 20.85f, 20.3f, 22.25f, 21.05f)
            curveTo(22.75f, 21.15f, 23f, 20.9f, 23f, 20.65f)
            verticalLineTo(6f)
            curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21f, 5f)
            close()
        }
    }

    val LaptopComputer = buildIcon("LaptopComputer") {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 18f)
            curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f)
            verticalLineTo(6f)
            curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            verticalLineTo(16f)
            curveTo(2f, 17.1f, 2.9f, 18f, 4f, 18f)
            horizontalLineTo(0f)
            verticalLineTo(20f)
            horizontalLineTo(24f)
            verticalLineTo(18f)
            horizontalLineTo(20f)
            close()
            moveTo(4f, 6f)
            horizontalLineTo(20f)
            verticalLineTo(16f)
            horizontalLineTo(4f)
            verticalLineTo(6f)
            close()
        }
    }

    val CodeTerminal = buildIcon("CodeTerminal") {
        path(fill = SolidColor(Color.White)) {
            moveTo(9.4f, 16.6f)
            lineTo(4.8f, 12f)
            lineTo(9.4f, 7.4f)
            lineTo(8f, 6f)
            lineTo(2f, 12f)
            lineTo(8f, 18f)
            lineTo(9.4f, 16.6f)
            close()
            moveTo(14.6f, 16.6f)
            lineTo(19.2f, 12f)
            lineTo(14.6f, 7.4f)
            lineTo(16f, 6f)
            lineTo(22f, 12f)
            lineTo(16f, 18f)
            lineTo(14.6f, 16.6f)
            close()
        }
    }

    val LightbulbIdea = buildIcon("LightbulbIdea") {
        path(fill = SolidColor(Color.White)) {
            moveTo(9f, 21f)
            curveTo(9f, 21.55f, 9.45f, 22f, 10f, 22f)
            horizontalLineTo(14f)
            curveTo(14.55f, 22f, 15f, 21.55f, 15f, 21f)
            verticalLineTo(20f)
            horizontalLineTo(9f)
            verticalLineTo(21f)
            close()
            moveTo(12f, 2f)
            curveTo(7.58f, 2f, 4f, 5.58f, 4f, 10f)
            curveTo(4f, 12.72f, 5.36f, 15.12f, 7.44f, 16.57f)
            curveTo(8.06f, 17f, 8.44f, 17.72f, 8.44f, 18.5f)
            verticalLineTo(19f)
            horizontalLineTo(15.56f)
            verticalLineTo(18.5f)
            curveTo(15.56f, 17.72f, 15.94f, 17f, 16.56f, 16.57f)
            curveTo(18.64f, 15.12f, 20f, 12.72f, 20f, 10f)
            curveTo(20f, 5.58f, 16.42f, 2f, 12f, 2f)
            close()
        }
    }

    val PenPencil = buildIcon("PenPencil") {
        path(fill = SolidColor(Color.White)) {
            moveTo(3f, 17.25f)
            verticalLineTo(21f)
            horizontalLineTo(6.75f)
            lineTo(17.81f, 9.94f)
            lineTo(14.06f, 6.19f)
            lineTo(3f, 17.25f)
            close()
            moveTo(20.71f, 7.04f)
            curveTo(21.1f, 6.65f, 21.1f, 6.02f, 20.71f, 5.63f)
            lineTo(18.37f, 3.29f)
            curveTo(17.98f, 2.9f, 17.35f, 2.9f, 16.96f, 3.29f)
            lineTo(15.13f, 5.12f)
            lineTo(18.88f, 8.87f)
            lineTo(20.71f, 7.04f)
            close()
        }
    }

    val DocumentFile = buildIcon("DocumentFile") {
        path(fill = SolidColor(Color.White)) {
            moveTo(14f, 2f)
            horizontalLineTo(6f)
            curveTo(4.9f, 2f, 4.01f, 2.9f, 4.01f, 4f)
            lineTo(4f, 20f)
            curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f)
            horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            verticalLineTo(8f)
            lineTo(14f, 2f)
            close()
            moveTo(16f, 18f)
            horizontalLineTo(8f)
            verticalLineTo(16f)
            horizontalLineTo(16f)
            verticalLineTo(18f)
            close()
            moveTo(16f, 14f)
            horizontalLineTo(8f)
            verticalLineTo(12f)
            horizontalLineTo(16f)
            verticalLineTo(14f)
            close()
            moveTo(13f, 9f)
            verticalLineTo(3.5f)
            lineTo(18.5f, 9f)
            horizontalLineTo(13f)
            close()
        }
    }

    val Calculator = buildIcon("Calculator") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            close()
            moveTo(17f, 8f)
            horizontalLineTo(7f)
            verticalLineTo(6f)
            horizontalLineTo(17f)
            verticalLineTo(8f)
            close()
            moveTo(9f, 12f)
            horizontalLineTo(7f)
            verticalLineTo(10f)
            horizontalLineTo(9f)
            verticalLineTo(12f)
            close()
            moveTo(13f, 12f)
            horizontalLineTo(11f)
            verticalLineTo(10f)
            horizontalLineTo(13f)
            verticalLineTo(12f)
            close()
            moveTo(17f, 12f)
            horizontalLineTo(15f)
            verticalLineTo(10f)
            horizontalLineTo(17f)
            verticalLineTo(12f)
            close()
            moveTo(9f, 16f)
            horizontalLineTo(7f)
            verticalLineTo(14f)
            horizontalLineTo(9f)
            verticalLineTo(16f)
            close()
            moveTo(13f, 16f)
            horizontalLineTo(11f)
            verticalLineTo(14f)
            horizontalLineTo(13f)
            verticalLineTo(16f)
            close()
            moveTo(17f, 16f)
            horizontalLineTo(15f)
            verticalLineTo(14f)
            horizontalLineTo(17f)
            verticalLineTo(16f)
            close()
        }
    }

    val ToolWrench = buildIcon("ToolWrench") {
        path(fill = SolidColor(Color.White)) {
            moveTo(22.7f, 19.3f)
            lineTo(13.7f, 10.3f)
            curveTo(14.5f, 8.6f, 14.2f, 6.4f, 12.8f, 5f)
            curveTo(11.3f, 3.5f, 9.1f, 3.2f, 7.4f, 4.1f)
            lineTo(10.6f, 7.3f)
            lineTo(8.4f, 9.5f)
            lineTo(5.2f, 6.3f)
            curveTo(4.3f, 8f, 4.6f, 10.2f, 6.1f, 11.7f)
            curveTo(7.5f, 13.1f, 9.7f, 13.4f, 11.4f, 12.6f)
            lineTo(20.4f, 21.6f)
            curveTo(20.8f, 22f, 21.4f, 22f, 21.8f, 21.6f)
            lineTo(22.7f, 20.7f)
            curveTo(23.1f, 20.3f, 23.1f, 19.7f, 22.7f, 19.3f)
            close()
        }
    }

    // ==========================================
    // 4. ARTS & ENTERTAINMENT
    // ==========================================
    val ArtistPalette = CategoryVectors.Art

    val CinemaCamera = buildIcon("CinemaCamera") {
        path(fill = SolidColor(Color.White)) {
            moveTo(18f, 4f)
            lineTo(20f, 8f)
            horizontalLineTo(17f)
            lineTo(15f, 4f)
            horizontalLineTo(13f)
            lineTo(15f, 8f)
            horizontalLineTo(12f)
            lineTo(10f, 4f)
            horizontalLineTo(8f)
            lineTo(10f, 8f)
            horizontalLineTo(7f)
            lineTo(5f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            verticalLineTo(18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            verticalLineTo(4f)
            horizontalLineTo(18f)
            close()
        }
    }

    val MusicNote = buildIcon("MusicNote") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 3f)
            verticalLineTo(13.55f)
            curveTo(11.41f, 13.21f, 10.73f, 13f, 10f, 13f)
            curveTo(7.79f, 13f, 6f, 14.79f, 6f, 17f)
            curveTo(6f, 19.21f, 7.79f, 21f, 10f, 21f)
            curveTo(12.21f, 21f, 14f, 19.21f, 14f, 17f)
            verticalLineTo(7f)
            horizontalLineTo(18f)
            verticalLineTo(3f)
            horizontalLineTo(12f)
            close()
        }
    }

    val Headphones = buildIcon("Headphones") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 3f)
            curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
            verticalLineTo(19f)
            curveTo(3f, 20.66f, 4.34f, 22f, 6f, 22f)
            horizontalLineTo(9f)
            verticalLineTo(14f)
            horizontalLineTo(5f)
            verticalLineTo(12f)
            curveTo(5f, 8.13f, 8.13f, 5f, 12f, 5f)
            curveTo(15.87f, 5f, 19f, 8.13f, 19f, 12f)
            verticalLineTo(14f)
            horizontalLineTo(15f)
            verticalLineTo(22f)
            horizontalLineTo(18f)
            curveTo(19.66f, 22f, 21f, 20.66f, 21f, 19f)
            verticalLineTo(12f)
            curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
            close()
        }
    }

    val TheaterMasks = buildIcon("TheaterMasks") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(8.5f, 10.5f)
            curveTo(9.33f, 10.5f, 10f, 9.83f, 10f, 9f)
            curveTo(10f, 8.17f, 9.33f, 7.5f, 8.5f, 7.5f)
            curveTo(7.67f, 7.5f, 7f, 8.17f, 7f, 9f)
            curveTo(7f, 9.83f, 7.67f, 10.5f, 8.5f, 10.5f)
            close()
            moveTo(15.5f, 10.5f)
            curveTo(16.33f, 10.5f, 17f, 9.83f, 17f, 9f)
            curveTo(17f, 8.17f, 16.33f, 7.5f, 15.5f, 7.5f)
            curveTo(14.67f, 7.5f, 14f, 8.17f, 14f, 9f)
            curveTo(14f, 9.83f, 14.67f, 10.5f, 15.5f, 10.5f)
            close()
            moveTo(12f, 17.5f)
            curveTo(9.67f, 17.5f, 7.69f, 16.04f, 6.89f, 14f)
            horizontalLineTo(17.11f)
            curveTo(16.31f, 16.04f, 14.33f, 17.5f, 12f, 17.5f)
            close()
        }
    }

    val CameraPhoto = buildIcon("CameraPhoto") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 12f)
            curveTo(10.34f, 12f, 9f, 13.34f, 9f, 15f)
            curveTo(9f, 16.66f, 10.34f, 18f, 12f, 18f)
            curveTo(13.66f, 18f, 15f, 16.66f, 15f, 15f)
            curveTo(15f, 13.34f, 13.66f, 12f, 12f, 12f)
            close()
            moveTo(9f, 2f)
            lineTo(7.17f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            verticalLineTo(18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            verticalLineTo(6f)
            curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f)
            horizontalLineTo(16.83f)
            lineTo(15f, 2f)
            horizontalLineTo(9f)
            close()
        }
    }

    val GamingDice = buildIcon("GamingDice") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 3f)
            horizontalLineTo(5f)
            curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(5f)
            curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
            close()
            moveTo(8f, 8.5f)
            curveTo(7.17f, 8.5f, 6.5f, 7.83f, 6.5f, 7f)
            curveTo(6.5f, 6.17f, 7.17f, 5.5f, 8f, 5.5f)
            curveTo(8.83f, 5.5f, 9.5f, 6.17f, 9.5f, 7f)
            curveTo(9.5f, 7.83f, 8.83f, 8.5f, 8f, 8.5f)
            close()
            moveTo(12f, 13.5f)
            curveTo(11.17f, 13.5f, 10.5f, 12.83f, 10.5f, 12f)
            curveTo(10.5f, 11.17f, 11.17f, 10.5f, 12f, 10.5f)
            curveTo(12.83f, 10.5f, 13.5f, 11.17f, 13.5f, 12f)
            curveTo(13.5f, 12.83f, 12.83f, 13.5f, 12f, 13.5f)
            close()
            moveTo(16f, 18.5f)
            curveTo(15.17f, 18.5f, 14.5f, 17.83f, 14.5f, 17f)
            curveTo(14.5f, 16.17f, 15.17f, 15.5f, 16f, 15.5f)
            curveTo(16.83f, 15.5f, 17.5f, 16.17f, 17.5f, 17f)
            curveTo(17.5f, 17.83f, 16.83f, 18.5f, 16f, 18.5f)
            close()
        }
    }

    // ==========================================
    // 5. HOME & LIFESTYLE
    // ==========================================
    val HouseHome = CategoryVectors.Home
    val Other = CategoryVectors.Other

    val PlantFlower = buildIcon("PlantFlower") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 3f)
            curveTo(11.45f, 3f, 11f, 3.45f, 11f, 4f)
            verticalLineTo(8.1f)
            curveTo(9.53f, 8.52f, 8.44f, 9.77f, 8.12f, 11.33f)
            curveTo(6.62f, 11.83f, 5.5f, 13.25f, 5.5f, 15f)
            curveTo(5.5f, 17.21f, 7.29f, 19f, 9.5f, 19f)
            horizontalLineTo(14.5f)
            curveTo(16.71f, 19f, 18.5f, 17.21f, 18.5f, 15f)
            curveTo(18.5f, 13.25f, 17.38f, 11.83f, 15.88f, 11.33f)
            curveTo(15.56f, 9.77f, 14.47f, 8.52f, 13f, 8.1f)
            verticalLineTo(4f)
            curveTo(13f, 3.45f, 12.55f, 3f, 12f, 3f)
            close()
        }
    }

    val PetPawDog = buildIcon("PetPawDog") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 14.5f)
            curveTo(9.5f, 14.5f, 8f, 16.5f, 8f, 18.5f)
            curveTo(8f, 20.5f, 9.8f, 22f, 12f, 22f)
            curveTo(14.2f, 22f, 16f, 20.5f, 16f, 18.5f)
            curveTo(16f, 16.5f, 14.5f, 14.5f, 12f, 14.5f)
            close()
            moveTo(5f, 13.5f)
            curveTo(6.38f, 13.5f, 7.5f, 12.38f, 7.5f, 11f)
            curveTo(7.5f, 9.62f, 6.38f, 8.5f, 5f, 8.5f)
            curveTo(3.62f, 8.5f, 2.5f, 9.62f, 2.5f, 11f)
            curveTo(2.5f, 12.38f, 3.62f, 13.5f, 5f, 13.5f)
            close()
            moveTo(19f, 13.5f)
            curveTo(20.38f, 13.5f, 21.5f, 12.38f, 21.5f, 11f)
            curveTo(21.5f, 9.62f, 20.38f, 8.5f, 19f, 8.5f)
            curveTo(17.62f, 8.5f, 16.5f, 9.62f, 16.5f, 11f)
            curveTo(16.5f, 12.38f, 17.62f, 13.5f, 19f, 13.5f)
            close()
        }
    }

    val KitchenCooking = buildIcon("KitchenCooking") {
        path(fill = SolidColor(Color.White)) {
            moveTo(11f, 9f)
            horizontalLineTo(9f)
            verticalLineTo(2f)
            horizontalLineTo(7f)
            verticalLineTo(9f)
            horizontalLineTo(5f)
            verticalLineTo(2f)
            horizontalLineTo(3f)
            verticalLineTo(9f)
            curveTo(3f, 11.12f, 4.66f, 12.84f, 6.75f, 12.97f)
            verticalLineTo(22f)
            horizontalLineTo(9.25f)
            verticalLineTo(12.97f)
            curveTo(11.34f, 12.84f, 13f, 11.12f, 13f, 9f)
            verticalLineTo(2f)
            horizontalLineTo(11f)
            verticalLineTo(9f)
            close()
            moveTo(16f, 6f)
            verticalLineTo(14f)
            horizontalLineTo(18.5f)
            verticalLineTo(22f)
            horizontalLineTo(21f)
            verticalLineTo(2f)
            curveTo(18.24f, 2f, 16f, 4.24f, 16f, 6f)
            close()
        }
    }

    val CoffeeCup = buildIcon("CoffeeCup") {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 3f)
            horizontalLineTo(4f)
            verticalLineTo(13f)
            curveTo(4f, 16.31f, 6.69f, 19f, 10f, 19f)
            horizontalLineTo(14f)
            curveTo(17.31f, 19f, 20f, 16.31f, 20f, 13f)
            verticalLineTo(11f)
            horizontalLineTo(22f)
            curveTo(23.1f, 11f, 24f, 10.1f, 24f, 9f)
            verticalLineTo(5f)
            curveTo(24f, 3.9f, 23.1f, 3f, 22f, 3f)
            horizontalLineTo(20f)
            close()
            moveTo(20f, 9f)
            horizontalLineTo(22f)
            verticalLineTo(5f)
            horizontalLineTo(20f)
            verticalLineTo(9f)
            close()
            moveTo(2f, 21f)
            horizontalLineTo(22f)
            verticalLineTo(23f)
            horizontalLineTo(2f)
            close()
        }
    }

    val ShoppingCart = buildIcon("ShoppingCart") {
        path(fill = SolidColor(Color.White)) {
            moveTo(7f, 18f)
            curveTo(5.9f, 18f, 5.01f, 18.9f, 5.01f, 20f)
            curveTo(5.01f, 21.1f, 5.9f, 22f, 7f, 22f)
            curveTo(8.1f, 22f, 9f, 21.1f, 9f, 20f)
            curveTo(9f, 18.9f, 8.1f, 18f, 7f, 18f)
            close()
            moveTo(17f, 18f)
            curveTo(15.9f, 18f, 15.01f, 18.9f, 15.01f, 20f)
            curveTo(15.01f, 21.1f, 15.9f, 22f, 17f, 22f)
            curveTo(18.1f, 22f, 19f, 21.1f, 19f, 20f)
            curveTo(19f, 18.9f, 18.1f, 18f, 17f, 18f)
            close()
            moveTo(7.17f, 14.75f)
            lineTo(7.2f, 14.63f)
            lineTo(8.1f, 13f)
            horizontalLineTo(15.55f)
            curveTo(16.3f, 13f, 16.96f, 12.59f, 17.3f, 11.97f)
            lineTo(21.16f, 4.96f)
            lineTo(19.42f, 4f)
            lineTo(15.55f, 11f)
            horizontalLineTo(8.53f)
            lineTo(4.27f, 2f)
            horizontalLineTo(1f)
            verticalLineTo(4f)
            horizontalLineTo(3f)
            lineTo(6.6f, 11.59f)
            lineTo(5.25f, 14.04f)
            curveTo(5.09f, 14.32f, 5f, 14.65f, 5f, 15f)
            curveTo(5f, 16.1f, 5.9f, 17f, 7f, 17f)
            horizontalLineTo(19f)
            verticalLineTo(15f)
            horizontalLineTo(7.42f)
            curveTo(7.28f, 15f, 7.17f, 14.89f, 7.17f, 14.75f)
            close()
        }
    }

    val CleaningBroom = buildIcon("CleaningBroom") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19.36f, 2.72f)
            lineTo(20.78f, 4.14f)
            lineTo(15.12f, 9.8f)
            lineTo(13.7f, 8.38f)
            lineTo(19.36f, 2.72f)
            close()
            moveTo(12.29f, 9.8f)
            lineTo(13.7f, 11.21f)
            lineTo(6.5f, 18.41f)
            lineTo(3.5f, 18f)
            lineTo(4f, 15f)
            lineTo(12.29f, 9.8f)
            close()
            moveTo(3f, 21f)
            horizontalLineTo(21f)
            verticalLineTo(22f)
            horizontalLineTo(3f)
            verticalLineTo(21f)
            close()
        }
    }

    // ==========================================
    // 6. FINANCE & COMMERCE
    // ==========================================
    val WalletMoney = buildIcon("WalletMoney") {
        path(fill = SolidColor(Color.White)) {
            moveTo(21f, 18f)
            verticalLineTo(6f)
            curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f)
            horizontalLineTo(5f)
            curveTo(3.9f, 4f, 3f, 4.9f, 3f, 6f)
            verticalLineTo(18f)
            curveTo(3f, 19.1f, 3.9f, 20f, 5f, 20f)
            horizontalLineTo(19f)
            curveTo(20.1f, 20f, 21f, 19.1f, 21f, 18f)
            close()
            moveTo(16f, 13f)
            curveTo(15.45f, 13f, 15f, 12.55f, 15f, 12f)
            curveTo(15f, 11.45f, 15.45f, 11f, 16f, 11f)
            curveTo(16.55f, 11f, 17f, 11.45f, 17f, 12f)
            curveTo(17f, 12.55f, 16.55f, 13f, 16f, 13f)
            close()
        }
    }

    val CreditCard = buildIcon("CreditCard") {
        path(fill = SolidColor(Color.White)) {
            moveTo(20f, 4f)
            horizontalLineTo(4f)
            curveTo(2.89f, 4f, 2.01f, 4.89f, 2.01f, 6f)
            lineTo(2f, 18f)
            curveTo(2f, 19.11f, 2.89f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.11f, 20f, 22f, 19.11f, 22f, 18f)
            verticalLineTo(6f)
            curveTo(22f, 4.89f, 21.11f, 4f, 20f, 4f)
            close()
            moveTo(20f, 18f)
            horizontalLineTo(4f)
            verticalLineTo(12f)
            horizontalLineTo(20f)
            verticalLineTo(18f)
            close()
            moveTo(20f, 8f)
            horizontalLineTo(4f)
            verticalLineTo(6f)
            horizontalLineTo(20f)
            verticalLineTo(8f)
            close()
        }
    }

    val BankBuilding = buildIcon("BankBuilding") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 1f)
            lineTo(2f, 6f)
            verticalLineTo(8f)
            horizontalLineTo(22f)
            verticalLineTo(6f)
            lineTo(12f, 1f)
            close()
            moveTo(4f, 19f)
            horizontalLineTo(20f)
            verticalLineTo(21f)
            horizontalLineTo(4f)
            verticalLineTo(19f)
            close()
            moveTo(4f, 10f)
            horizontalLineTo(7f)
            verticalLineTo(17f)
            horizontalLineTo(4f)
            verticalLineTo(10f)
            close()
            moveTo(10.5f, 10f)
            horizontalLineTo(13.5f)
            verticalLineTo(17f)
            horizontalLineTo(10.5f)
            verticalLineTo(10f)
            close()
            moveTo(17f, 10f)
            horizontalLineTo(20f)
            verticalLineTo(17f)
            horizontalLineTo(17f)
            verticalLineTo(10f)
            close()
        }
    }

    val CoinPiggy = buildIcon("CoinPiggy") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(12.5f, 17f)
            verticalLineTo(15.5f)
            curveTo(10.5f, 15.5f, 9f, 14.3f, 9f, 12.8f)
            horizontalLineTo(11f)
            curveTo(11f, 13.5f, 11.6f, 14f, 12.5f, 14f)
            curveTo(13.4f, 14f, 14f, 13.5f, 14f, 12.8f)
            curveTo(14f, 12f, 13.4f, 11.7f, 12.2f, 11.4f)
            curveTo(10.3f, 11f, 9.2f, 10.2f, 9.2f, 8.7f)
            curveTo(9.2f, 7.3f, 10.2f, 6.3f, 11.5f, 6.1f)
            verticalLineTo(5f)
            horizontalLineTo(13.5f)
            verticalLineTo(6.1f)
            curveTo(14.8f, 6.4f, 15.8f, 7.3f, 15.9f, 8.7f)
            horizontalLineTo(14f)
            curveTo(13.9f, 8f, 13.3f, 7.6f, 12.5f, 7.6f)
            curveTo(11.7f, 7.6f, 11.1f, 8f, 11.1f, 8.6f)
            curveTo(11.1f, 9.3f, 11.8f, 9.6f, 12.9f, 9.9f)
            curveTo(14.7f, 10.3f, 16f, 11.1f, 16f, 12.8f)
            curveTo(16f, 14.3f, 14.8f, 15.3f, 13.5f, 15.5f)
            verticalLineTo(17f)
            horizontalLineTo(12.5f)
            close()
        }
    }

    val BarChartUp = buildIcon("BarChartUp") {
        path(fill = SolidColor(Color.White)) {
            moveTo(5f, 9.2f)
            horizontalLineTo(3f)
            verticalLineTo(19f)
            horizontalLineTo(5f)
            verticalLineTo(9.2f)
            close()
            moveTo(10.5f, 5f)
            horizontalLineTo(8.5f)
            verticalLineTo(19f)
            horizontalLineTo(10.5f)
            verticalLineTo(5f)
            close()
            moveTo(16f, 13f)
            horizontalLineTo(14f)
            verticalLineTo(19f)
            horizontalLineTo(16f)
            verticalLineTo(13f)
            close()
            moveTo(21.5f, 2f)
            horizontalLineTo(19.5f)
            verticalLineTo(19f)
            horizontalLineTo(21.5f)
            verticalLineTo(2f)
            close()
        }
    }

    val ReceiptCheck = buildIcon("ReceiptCheck") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19.5f, 3.5f)
            lineTo(18f, 2f)
            lineTo(16.5f, 3.5f)
            lineTo(15f, 2f)
            lineTo(13.5f, 3.5f)
            lineTo(12f, 2f)
            lineTo(10.5f, 3.5f)
            lineTo(9f, 2f)
            lineTo(7.5f, 3.5f)
            lineTo(6f, 2f)
            lineTo(4.5f, 3.5f)
            lineTo(3f, 2f)
            verticalLineTo(22f)
            lineTo(4.5f, 20.5f)
            lineTo(6f, 22f)
            lineTo(7.5f, 20.5f)
            lineTo(9f, 22f)
            lineTo(10.5f, 20.5f)
            lineTo(12f, 22f)
            lineTo(13.5f, 20.5f)
            lineTo(15f, 22f)
            lineTo(16.5f, 20.5f)
            lineTo(18f, 22f)
            lineTo(19.5f, 20.5f)
            lineTo(21f, 22f)
            verticalLineTo(2f)
            lineTo(19.5f, 3.5f)
            close()
            moveTo(17f, 17f)
            horizontalLineTo(7f)
            verticalLineTo(15f)
            horizontalLineTo(17f)
            verticalLineTo(17f)
            close()
            moveTo(17f, 13f)
            horizontalLineTo(7f)
            verticalLineTo(11f)
            horizontalLineTo(17f)
            verticalLineTo(13f)
            close()
            moveTo(17f, 9f)
            horizontalLineTo(7f)
            verticalLineTo(7f)
            horizontalLineTo(17f)
            verticalLineTo(9f)
            close()
        }
    }

    // ==========================================
    // 7. TRAVEL & PLACES
    // ==========================================
    val AirplaneFlight = buildIcon("AirplaneFlight") {
        path(fill = SolidColor(Color.White)) {
            moveTo(21f, 16f)
            verticalLineTo(14f)
            lineTo(13f, 9f)
            verticalLineTo(3.5f)
            curveTo(13f, 2.67f, 12.33f, 2f, 11.5f, 2f)
            curveTo(10.67f, 2f, 10f, 2.67f, 10f, 3.5f)
            verticalLineTo(9f)
            lineTo(2f, 14f)
            verticalLineTo(16f)
            lineTo(10f, 13.5f)
            verticalLineTo(19f)
            lineTo(8f, 20.5f)
            verticalLineTo(22f)
            lineTo(11.5f, 21f)
            lineTo(15f, 22f)
            verticalLineTo(20.5f)
            lineTo(13f, 19f)
            verticalLineTo(13.5f)
            lineTo(21f, 16f)
            close()
        }
    }

    val CarAuto = buildIcon("CarAuto") {
        path(fill = SolidColor(Color.White)) {
            moveTo(18.92f, 6.01f)
            curveTo(18.72f, 5.42f, 18.16f, 5f, 17.5f, 5f)
            horizontalLineTo(6.5f)
            curveTo(5.84f, 5f, 5.28f, 5.42f, 5.08f, 6.01f)
            lineTo(3f, 12f)
            verticalLineTo(20f)
            curveTo(3f, 20.55f, 3.45f, 21f, 4f, 21f)
            horizontalLineTo(5f)
            curveTo(5.55f, 21f, 6f, 20.55f, 6f, 20f)
            verticalLineTo(19f)
            horizontalLineTo(18f)
            verticalLineTo(20f)
            curveTo(18f, 20.55f, 18.45f, 21f, 19f, 21f)
            horizontalLineTo(20f)
            curveTo(20.55f, 21f, 21f, 20.55f, 21f, 20f)
            verticalLineTo(12f)
            lineTo(18.92f, 6.01f)
            close()
            moveTo(6.85f, 7f)
            horizontalLineTo(17.14f)
            lineTo(18.22f, 10f)
            horizontalLineTo(5.78f)
            lineTo(6.85f, 7f)
            close()
        }
    }

    val TrainMetro = buildIcon("TrainMetro") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(8f, 2f, 4f, 2.5f, 4f, 6f)
            verticalLineTo(15.5f)
            curveTo(4f, 17.43f, 5.57f, 19f, 7.5f, 19f)
            lineTo(6f, 20.5f)
            verticalLineTo(21f)
            horizontalLineTo(8f)
            lineTo(10f, 19f)
            horizontalLineTo(14f)
            lineTo(16f, 21f)
            horizontalLineTo(18f)
            verticalLineTo(20.5f)
            lineTo(16.5f, 19f)
            curveTo(18.43f, 19f, 20f, 17.43f, 20f, 15.5f)
            verticalLineTo(6f)
            curveTo(20f, 2.5f, 16f, 2f, 12f, 2f)
            close()
            moveTo(7.5f, 17f)
            curveTo(6.67f, 17f, 6f, 16.33f, 6f, 15.5f)
            curveTo(6f, 14.67f, 6.67f, 14f, 7.5f, 14f)
            curveTo(8.33f, 14f, 9f, 14.67f, 9f, 15.5f)
            curveTo(9f, 16.33f, 8.33f, 17f, 7.5f, 17f)
            close()
            moveTo(16.5f, 17f)
            curveTo(15.67f, 17f, 15f, 16.33f, 15f, 15.5f)
            curveTo(15f, 14.67f, 15.67f, 14f, 16.5f, 14f)
            curveTo(17.33f, 14f, 18f, 14.67f, 18f, 15.5f)
            curveTo(18f, 16.33f, 17.33f, 17f, 16.5f, 17f)
            close()
            moveTo(18f, 10f)
            horizontalLineTo(6f)
            verticalLineTo(6f)
            horizontalLineTo(18f)
            verticalLineTo(10f)
            close()
        }
    }

    val CompassMap = buildIcon("CompassMap") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
            curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
            close()
            moveTo(14.19f, 14.19f)
            lineTo(6f, 18f)
            lineTo(9.81f, 9.81f)
            lineTo(18f, 6f)
            lineTo(14.19f, 14.19f)
            close()
            moveTo(12f, 10.9f)
            curveTo(11.39f, 10.9f, 10.9f, 11.39f, 10.9f, 12f)
            curveTo(10.9f, 12.61f, 11.39f, 13.1f, 12f, 13.1f)
            curveTo(12.61f, 13.1f, 13.1f, 12.61f, 13.1f, 12f)
            curveTo(13.1f, 11.39f, 12.61f, 10.9f, 12f, 10.9f)
            close()
        }
    }

    val SuitcaseTravel = buildIcon("SuitcaseTravel") {
        path(fill = SolidColor(Color.White)) {
            moveTo(19f, 7f)
            horizontalLineTo(16f)
            verticalLineTo(5f)
            curveTo(16f, 3.9f, 15.1f, 3f, 14f, 3f)
            horizontalLineTo(10f)
            curveTo(8.9f, 3f, 8f, 3.9f, 8f, 5f)
            verticalLineTo(7f)
            horizontalLineTo(5f)
            curveTo(3.9f, 7f, 3f, 7.9f, 3f, 9f)
            verticalLineTo(19f)
            curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f)
            horizontalLineTo(19f)
            curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f)
            verticalLineTo(9f)
            curveTo(21f, 7.9f, 20.1f, 7f, 19f, 7f)
            close()
            moveTo(10f, 5f)
            horizontalLineTo(14f)
            verticalLineTo(7f)
            horizontalLineTo(10f)
            verticalLineTo(5f)
            close()
        }
    }

    // ==========================================
    // 8. MIND & EMOTIONS
    // ==========================================
    val MeditationMind = CategoryVectors.MentalHealth

    val BrainThought = buildIcon("BrainThought") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            curveTo(8.5f, 2f, 6f, 4.5f, 6f, 8f)
            curveTo(6f, 10f, 7f, 11.5f, 8f, 12.5f)
            verticalLineTo(16f)
            horizontalLineTo(16f)
            verticalLineTo(12.5f)
            curveTo(17f, 11.5f, 18f, 10f, 18f, 8f)
            curveTo(18f, 4.5f, 15.5f, 2f, 12f, 2f)
            close()
            moveTo(9f, 18f)
            horizontalLineTo(15f)
            verticalLineTo(20f)
            horizontalLineTo(9f)
            verticalLineTo(18f)
            close()
            moveTo(10f, 21f)
            horizontalLineTo(14f)
            verticalLineTo(22f)
            horizontalLineTo(10f)
            verticalLineTo(21f)
            close()
        }
    }

    val SparklesStar = buildIcon("SparklesStar") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 2f)
            lineTo(14.5f, 9.5f)
            lineTo(22f, 12f)
            lineTo(14.5f, 14.5f)
            lineTo(12f, 22f)
            lineTo(9.5f, 14.5f)
            lineTo(2f, 12f)
            lineTo(9.5f, 9.5f)
            close()
        }
    }

    val SunWarmth = buildIcon("SunWarmth") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 7f)
            curveTo(9.24f, 7f, 7f, 9.24f, 7f, 12f)
            curveTo(7f, 14.76f, 9.24f, 17f, 12f, 17f)
            curveTo(14.76f, 17f, 17f, 14.76f, 17f, 12f)
            curveTo(17f, 9.24f, 14.76f, 7f, 12f, 7f)
            close()
            moveTo(12f, 2f)
            horizontalLineTo(11f)
            verticalLineTo(5f)
            horizontalLineTo(12f)
            verticalLineTo(2f)
            close()
            moveTo(12f, 19f)
            horizontalLineTo(11f)
            verticalLineTo(22f)
            horizontalLineTo(12f)
            verticalLineTo(19f)
            close()
        }
    }

    val ShieldCheck = buildIcon("ShieldCheck") {
        path(fill = SolidColor(Color.White)) {
            moveTo(12f, 1f)
            lineTo(3f, 5f)
            verticalLineTo(11f)
            curveTo(3f, 16.55f, 6.84f, 21.74f, 12f, 23f)
            curveTo(17.16f, 21.74f, 21f, 16.55f, 21f, 11f)
            verticalLineTo(5f)
            lineTo(12f, 1f)
            close()
            moveTo(10f, 17f)
            lineTo(6f, 13f)
            lineTo(7.41f, 11.59f)
            lineTo(10f, 14.17f)
            lineTo(16.59f, 7.58f)
            lineTo(18f, 9f)
            lineTo(10f, 17f)
            close()
        }
    }

    val HeartLove = buildIcon("HeartLove") {
        path(fill = SolidColor(Color.White)) {
            moveTo(16.5f, 3f)
            curveTo(14.76f, 3f, 13.09f, 3.81f, 12f, 5.09f)
            curveTo(10.91f, 3.81f, 9.24f, 3f, 7.5f, 3f)
            curveTo(4.42f, 3f, 2f, 5.42f, 2f, 8.5f)
            curveTo(2f, 12.28f, 5.4f, 15.36f, 10.55f, 20.04f)
            lineTo(12f, 21.35f)
            lineTo(13.45f, 20.03f)
            curveTo(18.6f, 15.36f, 22f, 12.28f, 22f, 8.5f)
            curveTo(22f, 5.42f, 19.58f, 3f, 16.5f, 3f)
            close()
        }
    }

    /**
     * Complete 10-Sheet Categorized Icon Catalog covering all reference sheets
     * (`_design_ref/icon 1.jpeg` through `_design_ref/icon 10.jpeg`).
     */
    val GROUPS: List<IconCategoryGroup> = listOf(
        IconCategoryGroup(
            title = "HEALTH & FITNESS",
            icons = listOf(
                IconItem("HeartPulse", HeartPulse),
                IconItem("Health", MedicalCross),
                IconItem("Dumbbell", Dumbbell),
                IconItem("YogaStretching", YogaStretching),
                IconItem("WaterDrop", WaterDrop),
                IconItem("Apple", Apple),
                IconItem("RunningShoe", RunningShoe),
                IconItem("BedSleep", BedSleep),
                IconItem("ScaleWeight", ScaleWeight),
                IconItem("MoonPhase", MoonPhase),
                IconItem("LungsBreathing", LungsBreathing),
                IconItem("GlassWater", GlassWater),
                IconItem("PillMedicine", PillMedicine)
            )
        ),
        IconCategoryGroup(
            title = "SPORTS & OUTDOORS",
            icons = listOf(
                IconItem("Gym", Gym),
                IconItem("Outdoor", Outdoor),
                IconItem("SoccerBall", SoccerBall),
                IconItem("Basketball", Basketball),
                IconItem("Tennis", Tennis),
                IconItem("Swimming", Swimming),
                IconItem("CyclingBike", CyclingBike),
                IconItem("HikingBoot", HikingBoot),
                IconItem("CampingTent", CampingTent),
                IconItem("Trophy", Trophy),
                IconItem("GamepadController", GamepadController),
                IconItem("Flag", Flag)
            )
        ),
        IconCategoryGroup(
            title = "EDUCATION & PRODUCTIVITY",
            icons = listOf(
                IconItem("Study", GraduationCap),
                IconItem("Work", BriefcaseWork),
                IconItem("BookStudy", BookStudy),
                IconItem("LaptopComputer", LaptopComputer),
                IconItem("CodeTerminal", CodeTerminal),
                IconItem("LightbulbIdea", LightbulbIdea),
                IconItem("PenPencil", PenPencil),
                IconItem("DocumentFile", DocumentFile),
                IconItem("Calculator", Calculator),
                IconItem("ToolWrench", ToolWrench)
            )
        ),
        IconCategoryGroup(
            title = "ARTS & ENTERTAINMENT",
            icons = listOf(
                IconItem("Art", ArtistPalette),
                IconItem("CinemaCamera", CinemaCamera),
                IconItem("MusicNote", MusicNote),
                IconItem("Headphones", Headphones),
                IconItem("TheaterMasks", TheaterMasks),
                IconItem("CameraPhoto", CameraPhoto),
                IconItem("GamingDice", GamingDice)
            )
        ),
        IconCategoryGroup(
            title = "HOME & LIFESTYLE",
            icons = listOf(
                IconItem("Home", HouseHome),
                IconItem("PlantFlower", PlantFlower),
                IconItem("PetPawDog", PetPawDog),
                IconItem("KitchenCooking", KitchenCooking),
                IconItem("CoffeeCup", CoffeeCup),
                IconItem("ShoppingCart", ShoppingCart),
                IconItem("CleaningBroom", CleaningBroom),
                IconItem("Other", Other)
            )
        ),
        IconCategoryGroup(
            title = "FINANCE & COMMERCE",
            icons = listOf(
                IconItem("WalletMoney", WalletMoney),
                IconItem("CreditCard", CreditCard),
                IconItem("BankBuilding", BankBuilding),
                IconItem("CoinPiggy", CoinPiggy),
                IconItem("BarChartUp", BarChartUp),
                IconItem("ReceiptCheck", ReceiptCheck)
            )
        ),
        IconCategoryGroup(
            title = "TRAVEL & PLACES",
            icons = listOf(
                IconItem("AirplaneFlight", AirplaneFlight),
                IconItem("CarAuto", CarAuto),
                IconItem("TrainMetro", TrainMetro),
                IconItem("CompassMap", CompassMap),
                IconItem("SuitcaseTravel", SuitcaseTravel)
            )
        ),
        IconCategoryGroup(
            title = "MIND & EMOTIONS",
            icons = listOf(
                IconItem("Mental health", MeditationMind),
                IconItem("BrainThought", BrainThought),
                IconItem("SparklesStar", SparklesStar),
                IconItem("SunWarmth", SunWarmth),
                IconItem("ShieldCheck", ShieldCheck),
                IconItem("HeartLove", HeartLove)
            )
        )
    )

    private val allIconsMap: Map<String, ImageVector> by lazy {
        val map = mutableMapOf<String, ImageVector>()
        GROUPS.forEach { group ->
            group.icons.forEach { item ->
                map[item.name.lowercase()] = item.vector
            }
        }
        // Standard aliases
        map["other"] = Other
        map["health"] = MedicalCross
        map["study"] = GraduationCap
        map["work"] = BriefcaseWork
        map["home"] = HouseHome
        map["art"] = ArtistPalette
        map["gym"] = Gym
        map["outdoor"] = Outdoor
        map["mental health"] = MeditationMind
        map["fitness"] = Dumbbell
        map["bicycle"] = CyclingBike
        map["bookopen"] = BookStudy
        map["laptop"] = LaptopComputer
        map["gamepad"] = GamepadController
        map["petpaw"] = PetPawDog
        map["moonsleep"] = MoonPhase
        map["applefruit"] = Apple
        map["cinemafilm"] = CinemaCamera
        map["musicsong"] = MusicNote
        map
    }

    /**
     * Resolves any category icon by its name or returns fallback "Other" icon.
     */
    fun resolveIcon(iconName: String?): ImageVector {
        if (iconName.isNullOrBlank()) return Other
        return allIconsMap[iconName.trim().lowercase()] ?: Other
    }
}
