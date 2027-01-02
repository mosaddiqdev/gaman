package com.mosaddiqdev.gaman.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mosaddiqdev.gaman.R
import com.mosaddiqdev.gaman.ui.icons.Ph
import com.mosaddiqdev.gaman.ui.theme.Studio
import com.mosaddiqdev.gaman.ui.theme.StudioType

/** 56 dp: a back button, a title, and one optional action on the right. */
@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) SoftButton(Ph.CaretLeftBold, stringResource(R.string.back), onBack)
        Text(
            title,
            style = StudioType.bar,
            color = Studio.palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing()
    }
}

/** The big heading that opens a screen without a bar. */
@Composable
fun Heading(text: String, modifier: Modifier = Modifier, help: String? = null) {
    Column(modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text,
            style = StudioType.title,
            color = Studio.palette.text,
            modifier = Modifier.semantics { heading() },
        )
        if (help != null) Text(help, style = StudioType.body, color = Studio.palette.muted)
    }
}
