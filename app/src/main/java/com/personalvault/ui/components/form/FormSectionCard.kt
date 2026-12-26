package com.personalvault.ui.components.form

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalvault.ui.theme.CrispWhite
import com.personalvault.ui.theme.SlateGraphite
import com.personalvault.ui.theme.SlateGray

enum class SectionBadge(val label: String, val textColor: Color, val bgColor: Color) {
    REQUIRED("required", Color(0xFFF87171), Color(0x33EF4444)),
    OPTIONAL("optional", SlateGray, Color(0x229CA3AF))
}

@Composable
fun FormSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    badge: SectionBadge? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Section Header with Title and Optional Badge
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
        ) {
            Text(
                text = title,
                color = CrispWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            badge?.let {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(it.bgColor)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = it.label,
                        color = it.textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Card Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SlateGraphite)
                .padding(16.dp),
            content = content
        )
    }
}

