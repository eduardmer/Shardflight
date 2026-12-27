package com.shardflight.engine.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CardColor = Color(0xB81E1A3A)
private val Gold = Color(0xFFFFD76A)

/** Card shown before the first tap. It does not catch touches, so the tap starts the game. */
@Composable
fun ReadyCard(title: String, line: String, hint: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(horizontal = 36.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(CardColor, RoundedCornerShape(22.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BasicText(title, style = TextStyle(color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
            BasicText(line, style = TextStyle(color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold))
            BasicText(hint, style = TextStyle(color = Color(0xFFDCD8F2), fontSize = 14.sp, textAlign = TextAlign.Center))
        }
    }
}

/** Short banner when an endless run reaches a new stage. */
@Composable
fun StageBanner(text: String, modifier: Modifier = Modifier) {
    BasicText(
        "$text!",
        modifier
            .background(Color(0xBF1E1A3A), RoundedCornerShape(26.dp))
            .padding(horizontal = 28.dp, vertical = 10.dp),
        style = TextStyle(color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold),
    )
}
