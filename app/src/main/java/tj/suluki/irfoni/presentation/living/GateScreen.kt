package tj.suluki.irfoni.presentation.living

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import tj.suluki.irfoni.data.extra.GateStore
import tj.suluki.irfoni.presentation.navigation.LocalAppContainer
import tj.suluki.irfoni.presentation.theme.SulukColors

/** What the app shows until the phone is registered: the living tasbih and nothing else. */
@Composable
fun GateScreen() {
    val c = LocalAppContainer.current
    var asking by rememberSaveable { mutableStateOf(false) }
    LivingTasbihScreen(nav = null, startId = "", onSecret = { asking = true })
    if (asking) RegisterPhoneDialog(c.gate.id, onDismiss = { asking = false }, onSave = { c.gate.register(it) })
}

/** Shows the ID of this phone and asks for it. [onSave] returns false when the ID is another one. */
@Composable
private fun RegisterPhoneDialog(id: String, onDismiss: () -> Unit, onSave: (String) -> Boolean) {
    var typed by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    val full = typed.length == id.length
    fun save() {
        if (full) wrong = !onSave(typed)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        // the fingers are still tapping the star when this appears: such a touch must not close it
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("Сабти телефон", color = SulukColors.GoldLight) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("ID-и ин телефон:", color = SulukColors.Ivory)
                Text(
                    GateStore.spaced(id),
                    style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.sp),
                    color = SulukColors.GoldLight,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = typed,
                    onValueChange = {
                        typed = GateStore.digits(it).take(id.length)
                        wrong = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = wrong,
                    label = { Text("ID-ро ин ҷо нависед") },
                    supportingText = if (wrong) { { Text("ID мувофиқ нест. Рақами болоро бинед.") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SulukColors.Ivory, unfocusedTextColor = SulukColors.Ivory,
                        focusedLabelColor = SulukColors.Gold, unfocusedLabelColor = SulukColors.Muted,
                        focusedBorderColor = SulukColors.Gold, unfocusedBorderColor = SulukColors.Gold.copy(alpha = 0.4f), cursorColor = SulukColors.Gold,
                    ),
                )
            }
        },
        confirmButton = { TextButton(onClick = { save() }, enabled = full) { Text("Сабт", color = if (full) SulukColors.Gold else SulukColors.Muted) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Бекор", color = SulukColors.Muted) } },
        containerColor = SulukColors.Emerald,
    )
}
