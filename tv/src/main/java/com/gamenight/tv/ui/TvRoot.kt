package com.gamenight.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.tv.server.TvServer
import com.gamenight.tv.server.TvUiState

@Composable
fun TvRoot(server: TvServer) {
    val ui by server.ui.collectAsStateWithLifecycle()
    when (val s = ui) {
        is TvUiState.Waiting -> WaitingScreen(s)
        is TvUiState.Confirming -> ConfirmScreen(s)
        is TvUiState.Showing -> Box(Modifier.fillMaxSize().background(Palette.Background), contentAlignment = Alignment.Center) {
            BasicText(s.screen::class.simpleName.orEmpty(), style = TextStyle(color = Palette.Text, fontSize = 40.sp))
        }
    }
}
