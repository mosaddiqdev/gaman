package com.mosaddiqdev.studylock.ui.screens.setup

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.studylock.R
import com.mosaddiqdev.studylock.ui.components.*
import com.mosaddiqdev.studylock.ui.icons.Ph
import com.mosaddiqdev.studylock.ui.screens.home.DayDots
import com.mosaddiqdev.studylock.ui.theme.Studio
import com.mosaddiqdev.studylock.ui.theme.StudioType
import kotlinx.coroutines.launch

private const val CARDS = 3

/** Screen 1: three short cards, one idea each. Skip and the last button both go on to the name. */
@Composable
fun WelcomeScreen(onStart: () -> Unit, startPage: Int = 0) {
    val pager = rememberPagerState(initialPage = startPage) { CARDS }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == CARDS - 1
    Page(
        footer = {
            Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(CARDS) { index ->
                    val on = index == pager.currentPage
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (on) 24.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(if (on) Studio.palette.text else androidx.compose.ui.graphics.Color(0xFF3A3A3D)),
                    )
                }
            }
            KeyButton(
                stringResource(if (last) R.string.get_started else R.string.welcome_next),
                { if (last) onStart() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            )
        },
    ) {
        Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterEnd) {
            if (!last) {
                Box(
                    Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onStart).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.skip), style = StudioType.chip, color = Studio.palette.muted) }
            }
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Spacer(Modifier.weight(1f))
                when (page) {
                    0 -> Tray {
                        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(Ph.BookOpen, Ph.MusicNotes, Ph.NotePencil, Ph.Calculator, Ph.Phone).forEach { IconTile(it, size = 52) }
                            }
                            Text(stringResource(R.string.welcome_1_visual), style = StudioType.detail, color = Studio.palette.muted)
                        }
                    }
                    1 -> Tray {
                        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar("R", 64)
                                IconTile(Ph.Key, size = 64)
                            }
                            Text(stringResource(R.string.welcome_2_visual), style = StudioType.detail, color = Studio.palette.muted)
                        }
                    }
                    else -> Tray {
                        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.welcome_3_name), style = StudioType.detail, color = Studio.palette.muted)
                            Text("7:00 – 9:00 PM", style = StudioType.figures(32f), color = Studio.palette.text)
                            Spacer(Modifier.height(4.dp))
                            DayDots(setOf(1, 3, 5))
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(listOf(R.string.welcome_1, R.string.welcome_2, R.string.welcome_3)[page]),
                        style = StudioType.hero.copy(fontSize = StudioType.sp(36f), lineHeight = StudioType.sp(39f)),
                        color = Studio.palette.text,
                        minLines = 2,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(stringResource(listOf(R.string.welcome_1_help, R.string.welcome_2_help, R.string.welcome_3_help)[page]), style = StudioType.body, color = Studio.palette.muted)
                }
            }
        }
    }
}
