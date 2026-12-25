package com.example.ui.parent

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.AppPrefs
import com.example.data.sync.LinkResult
import com.example.data.sync.WebLink
import com.example.ui.components.InfoCard
import com.example.ui.components.TactileOutlinedButton
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors
import kotlinx.coroutines.launch

/** Settings card that links this phone to the parent page on the web. */
@Composable
fun WebLinkCard(prefs: AppPrefs, webLink: WebLink) {
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<LinkResult?>(null) }

    InfoCard(cornerRadius = 22.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.web_title), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NamoboColors.Ink)
            val body = when {
                !webLink.available -> stringResource(R.string.web_soon)
                prefs.demoMode -> stringResource(R.string.web_demo)
                prefs.webToken.isNotEmpty() && prefs.webSyncedMs == 0L -> stringResource(R.string.web_linked_waiting)
                prefs.webToken.isNotEmpty() -> stringResource(R.string.web_linked, DateUtils.getRelativeTimeSpanString(prefs.webSyncedMs).toString())
                else -> stringResource(R.string.web_intro)
            }
            Text(body, style = MaterialTheme.typography.bodyMedium, color = NamoboColors.InkMuted)
            if (webLink.available && !prefs.demoMode) {
                if (prefs.webToken.isNotEmpty()) {
                    TactilePrimaryButton(stringResource(R.string.web_send_now), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        scope.launch { busy = true; problem = if (webLink.sync()) null else LinkResult.OFFLINE; busy = false }
                    })
                    TactileOutlinedButton(stringResource(R.string.web_unlink), enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        scope.launch { webLink.unlink(); problem = null }
                    })
                } else {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { v -> code = v.uppercase().filter { it.isLetterOrDigit() }.take(WebLink.CODE_LENGTH); problem = null },
                        label = { Text(stringResource(R.string.web_code)) },
                        singleLine = true,
                        isError = problem != null,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("web_code_input")
                    )
                    TactilePrimaryButton(stringResource(R.string.web_link), enabled = !busy && code.length == WebLink.CODE_LENGTH, modifier = Modifier.fillMaxWidth(), onClick = {
                        scope.launch { busy = true; problem = webLink.link(code).takeIf { it != LinkResult.OK }; if (problem == null) code = ""; busy = false }
                    })
                }
                problem?.let {
                    Text(stringResource(if (it == LinkResult.BAD_CODE) R.string.web_bad_code else R.string.web_offline), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
