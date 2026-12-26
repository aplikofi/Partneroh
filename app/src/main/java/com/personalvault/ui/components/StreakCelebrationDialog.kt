package com.personalvault.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.security.BiometricLockManager
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.DeepObsidian
import com.personalvault.ui.theme.ElevatedSteel
import com.personalvault.ui.theme.FocusEmerald
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray
import com.personalvault.ui.theme.TacticalAmber

val MedalStarIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "MedalStar",
        defaultWidth = 64.dp,
        defaultHeight = 64.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color(0xFFF59E0B))) {
            moveTo(12f, 7f)
            curveTo(8.13f, 7f, 5f, 10.13f, 5f, 14f)
            curveTo(5f, 17.87f, 8.13f, 21f, 12f, 21f)
            curveTo(15.87f, 21f, 19f, 17.87f, 19f, 14f)
            curveTo(19f, 10.13f, 15.87f, 7f, 12f, 7f)
            close()
            moveTo(12f, 19f)
            curveTo(9.24f, 19f, 7f, 16.76f, 7f, 14f)
            curveTo(7f, 11.24f, 9.24f, 9f, 12f, 9f)
            curveTo(14.76f, 9f, 17f, 11.24f, 17f, 14f)
            curveTo(17f, 16.76f, 14.76f, 19f, 12f, 19f)
            close()
            moveTo(12f, 10.5f)
            lineTo(13.08f, 12.69f)
            lineTo(15.5f, 13.04f)
            lineTo(13.75f, 14.75f)
            lineTo(14.16f, 17.16f)
            lineTo(12f, 16.02f)
            lineTo(9.84f, 17.16f)
            lineTo(10.25f, 14.75f)
            lineTo(8.5f, 13.04f)
            lineTo(10.92f, 12.69f)
            close()
            moveTo(9.5f, 1.5f)
            lineTo(12f, 6f)
            lineTo(14.5f, 1.5f)
            horizontalLineTo(18f)
            lineTo(14.5f, 7.8f)
            curveTo(13.72f, 7.29f, 12.89f, 7f, 12f, 7f)
            curveTo(11.11f, 7f, 10.28f, 7.29f, 9.5f, 7.8f)
            lineTo(6f, 1.5f)
            close()
        }
    }.build()
}

val ShareIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Share",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.White)) {
            moveTo(18f, 16.08f)
            curveTo(17.24f, 16.08f, 16.56f, 16.38f, 16.04f, 16.85f)
            lineTo(8.91f, 12.7f)
            curveTo(8.96f, 12.47f, 9f, 12.24f, 9f, 12f)
            curveTo(9f, 11.76f, 8.96f, 11.53f, 8.91f, 11.3f)
            lineTo(15.96f, 7.19f)
            curveTo(16.5f, 7.69f, 17.21f, 8f, 18f, 8f)
            curveTo(19.66f, 8f, 21f, 6.66f, 21f, 5f)
            curveTo(21f, 3.34f, 19.66f, 2f, 18f, 2f)
            curveTo(16.34f, 2f, 15f, 3.34f, 15f, 5f)
            curveTo(15f, 5.24f, 15.04f, 5.47f, 15.09f, 5.7f)
            lineTo(8.04f, 9.81f)
            curveTo(7.5f, 9.31f, 6.79f, 9f, 6f, 9f)
            curveTo(4.34f, 9f, 3f, 10.34f, 3f, 12f)
            curveTo(3f, 13.66f, 4.34f, 15f, 6f, 15f)
            curveTo(6.79f, 15f, 7.5f, 14.69f, 8.04f, 14.19f)
            lineTo(15.16f, 18.35f)
            curveTo(15.11f, 18.56f, 15.08f, 18.78f, 15.08f, 19f)
            curveTo(15.08f, 20.61f, 16.39f, 21.92f, 18f, 21.92f)
            curveTo(19.61f, 21.92f, 20.92f, 20.61f, 20.92f, 19f)
            curveTo(20.92f, 17.39f, 19.61f, 16.08f, 18f, 16.08f)
            close()
        }
    }.build()
}

/**
 * Streak Celebration Sheet matching `_design_ref/Habit Completion.jpeg` 1:1
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakCelebrationSheet(
    habitName: String,
    streakCount: Int,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState()
) {
    val context = LocalContext.current

    val streakText = "$streakCount-Day Streak!"
    val encouragement = if (streakCount <= 1) {
        "Great start! You've completed your habit today. Keep it going and build a longer streak!"
    } else {
        "Keep the momentum alive! You've maintained this habit for $streakCount consecutive days. Consistency creates mastery!"
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SlateGraphite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(ElevatedSteel)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // "ACHIEVEMENT UNLOCKED!"
            Text(
                text = "ACHIEVEMENT UNLOCKED!",
                color = SlateGray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            // Large Golden Medal Graphic
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(TacticalAmber.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MedalStarIcon,
                    contentDescription = "Achievement Medal",
                    tint = TacticalAmber,
                    modifier = Modifier.size(56.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Habit Name
            Text(
                text = habitName,
                color = TacticalAmber,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Streak Title
            Text(
                text = streakText,
                color = CrispWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Encouragement Subtitle
            Text(
                text = encouragement,
                color = SlateGray,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Action Buttons: Share & Close matching Habit Completion.jpeg
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Share Button (Left)
                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Habit Achievement Unlocked!")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "I just reached a $streakCount-Day Streak on $habitName with Personal Vault! 🔥"
                            )
                        }
                        BiometricLockManager.suppressNextRelock()
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "Share Achievement"))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedSteel,
                        contentColor = CrispWhite
                    ),
                    shape = CircleShape
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = ShareIcon,
                            contentDescription = "Share",
                            tint = CrispWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Close Button (Right)
                Button(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = DeepObsidian
                    ),
                    shape = CircleShape
                ) {
                    Text(
                        text = "Close",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

