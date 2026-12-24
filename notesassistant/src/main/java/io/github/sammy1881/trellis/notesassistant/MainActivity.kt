package io.github.sammy1881.trellis.notesassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotesAssistantEngine.init(this)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NotesAssistantScreen()
                }
            }
        }
    }
}

@Composable
private fun NotesAssistantScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val snapshot by NotesAssistantEngine.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var note by rememberSaveable { mutableStateOf("") }
    var followUp by rememberSaveable { mutableStateOf("") }
    var fixtureMode by remember { mutableStateOf(NotesAssistantEngine.isFixtureMode(context)) }
    var capability by remember { mutableStateOf<ModelCapabilities?>(null) }

    LaunchedEffect(fixtureMode) {
        capability = NotesAssistantEngine.capabilities(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Notes Assistant", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Summarize notes on this device with Gemini Nano. Trellis can show progress and route explicit follow-ups; no network access is used by Trellis.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Status: ${snapshot.status} · revision ${snapshot.revision}",
            style = MaterialTheme.typography.labelLarge,
        )
        Text(snapshot.summary, style = MaterialTheme.typography.bodyLarge)

        capability?.let { cap ->
            Text("Gemini Nano: ${cap.status}", style = MaterialTheme.typography.labelMedium)
            cap.setupGuidance?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Checkbox(
                checked = fixtureMode,
                onCheckedChange = {
                    fixtureMode = it
                    NotesAssistantEngine.setFixtureMode(context, it)
                },
            )
            Column(Modifier.weight(1f)) {
                Text("Deterministic fixture mode", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "For emulator tests; replace with a real model check on supported hardware.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note to summarize") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                NotesAssistantEngine.startNote(context, note)
            },
            enabled = note.isNotBlank(),
        ) {
            Text("Start summary task")
        }

        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = followUp,
            onValueChange = { followUp = it },
            label = { Text("Follow-up reply") },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (NotesAssistantEngine.acceptReply(context, followUp)) followUp = ""
                },
                enabled = followUp.isNotBlank() &&
                    (snapshot.status == "waiting_reply" || snapshot.status == "complete" || snapshot.status == "error"),
            ) {
                Text("Send follow-up")
            }
            TextButton(onClick = { NotesAssistantEngine.cancel(context) }) {
                Text("Cancel task")
            }
        }
        TextButton(onClick = {
            scope.launch { capability = NotesAssistantEngine.capabilities(context) }
        }) {
            Text("Check model availability")
        }
    }
}
