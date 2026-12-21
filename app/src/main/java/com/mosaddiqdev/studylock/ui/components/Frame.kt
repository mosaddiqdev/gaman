package com.mosaddiqdev.studylock.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Surface
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.ui.theme.Studio

/** The margins and width every screen shares. */
@Composable
fun AppFrame(content: @Composable () -> Unit) {
    val focus = LocalFocusManager.current
    Surface(Modifier.fillMaxSize(), color = Studio.palette.background) {
        // A tap on empty space puts the keyboard away.
        Box(
            Modifier.fillMaxSize().safeDrawingPadding().pointerInput(Unit) { detectTapGestures { focus.clearFocus() } },
            contentAlignment = Alignment.TopCenter,
        ) {
            // Stay readable on tablets, foldables and phones held sideways.
            Box(Modifier.widthIn(max = 560.dp).fillMaxSize()) { content() }
        }
    }
}

/**
 * One screen: an optional top bar, scrolling content, and actions pinned within thumb reach.
 * Children of [content] are spaced 12 dp apart.
 */
@Composable
fun Page(
    modifier: Modifier = Modifier,
    bar: (@Composable () -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        bar?.invoke()
        BoxWithConstraints(Modifier.weight(1f)) {
            // At least as tall as the space, so weighted spacers work and long pages still scroll.
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = 16.dp)
                    .padding(top = if (bar == null) 16.dp else 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
        if (footer != null) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = footer,
            )
        }
    }
}
