package com.udvibin.wedgeit.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.TaskBucket
import com.udvibin.wedgeit.ui.theme.LocalTidalPalette
import com.udvibin.wedgeit.ui.theme.WedgeItTheme
import kotlinx.coroutines.launch

class QuickCaptureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialType = intent.getStringExtra(EXTRA_SPARK_TYPE)
            ?.let { raw -> SparkType.entries.find { it.name == raw } }
            ?: SparkType.IDEA
        val app = application as WedgeItApp
        val mood = app.container.uiState.value.resolvedMood

        setContent {
            val scope = rememberCoroutineScope()
            WedgeItTheme(mood = mood) {
                QuickCaptureSheet(
                    initialType = initialType,
                    onDismiss = { finish() },
                    onSubmit = { text, type, bucket ->
                        scope.launch {
                            app.container.routeQuickCapture(text, type, bucket)
                            finish()
                        }
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_SPARK_TYPE = "spark_type"
    }
}

@Composable
private fun QuickCaptureSheet(
    initialType: SparkType,
    onDismiss: () -> Unit,
    onSubmit: (String, SparkType, TaskBucket) -> Unit
) {
    val palette = LocalTidalPalette.current
    var type by remember { mutableStateOf(initialType) }
    var bucket by remember { mutableStateOf(TaskBucket.DAILY) }
    var text by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss)
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(24.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = when (type) {
                        SparkType.IDEA -> "Spark Vault · 7-day note"
                        SparkType.WATCH -> "Add to Movies Watchlist"
                        SparkType.TASK -> "Add to One-Pager Tasks"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary
                )
                Spacer(Modifier.height(10.dp))

                // Anti-silo destination pills
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SparkType.entries.forEach { t ->
                        val selected = t == type
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (selected) palette.accent else palette.pillBg,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .clickable { type = t }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "+ ${t.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.onAccent else palette.textPrimary
                            )
                        }
                    }
                }

                if (type == SparkType.TASK) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskBucket.entries.forEach { b ->
                            val sel = b == bucket
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (sel) palette.surf else palette.pillBg,
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                    .clickable { bucket = b }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = b.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) palette.onAccent else palette.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = {
                        Text(
                            text = when (type) {
                                SparkType.IDEA -> "Jot the spark before it fades…"
                                SparkType.WATCH -> "Movie title (e.g. Past Lives)…"
                                SparkType.TASK -> "What needs doing?"
                            },
                            color = palette.textSecondary
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (text.isNotBlank()) onSubmit(text, type, bucket)
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                    Button(
                        onClick = { if (text.isNotBlank()) onSubmit(text, type, bucket) },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
