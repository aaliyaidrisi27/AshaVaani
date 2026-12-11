package com.example.ashavaani.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.ashavaani.R
import com.example.ashavaani.data.PermissionRepository
import com.example.ashavaani.speech.MicPermissionState
import com.example.ashavaani.speech.micPermissionState
import com.example.ashavaani.ui.components.InfoCard
import com.example.ashavaani.ui.components.PrimaryButton
import com.example.ashavaani.ui.components.ScreenScaffold
import com.example.ashavaani.ui.components.SecondaryButton
import com.example.ashavaani.ui.theme.AppText
import com.example.ashavaani.ui.theme.BrandOnBackground
import com.example.ashavaani.ui.theme.Dimens

/**
 * Stage 3 permission screen: microphone only (notifications belong to the reminders stage).
 * The system dialog is requested only after the user taps "Allow microphone".
 * Built from the shared Stage 1 components so the v2 restyle can repaint it later.
 */
@Composable
fun PermissionsScreen(
    onGranted: () -> Unit,
    onTypeInstead: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val repository = remember(context) { PermissionRepository(context) }

    fun currentState(): MicPermissionState = micPermissionState(
        granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED,
        askedBefore = repository.hasAskedMic(),
        showRationale = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.RECORD_AUDIO
        )
    )

    var permissionState by remember { mutableStateOf(currentState()) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionState = currentState()
    }

    fun requestMicViaLauncher() {
        repository.setAskedMic()
        launcher.launch(Manifest.permission.RECORD_AUDIO)
    }

    // Returning from system settings: refresh, then forward when access was granted.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permissionState = currentState()
    }
    LaunchedEffect(permissionState) {
        if (permissionState == MicPermissionState.GRANTED) onGranted()
    }

    ScreenScaffold(showBack = true, onBack = onBack) {
        when (permissionState) {
            MicPermissionState.NOT_ASKED -> {
                Text(
                    text = stringResource(R.string.permission_title),
                    style = AppText.title,
                    color = BrandOnBackground
                )
                Spacer(Modifier.height(Dimens.BlockGap))
                InfoCard {
                    Text(
                        text = stringResource(R.string.permission_rationale),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                }
                Spacer(Modifier.height(Dimens.BlockGap))
                PrimaryButton(
                    labelRes = R.string.permission_allow,
                    onClick = { requestMicViaLauncher() }
                )
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    labelRes = R.string.permission_not_now,
                    onClick = onTypeInstead,
                    minor = true
                )
            }

            MicPermissionState.DENIED -> {
                Text(
                    text = stringResource(R.string.permission_denied_title),
                    style = AppText.title,
                    color = BrandOnBackground
                )
                Spacer(Modifier.height(Dimens.BlockGap))
                InfoCard {
                    Text(
                        text = stringResource(R.string.permission_denied_message),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                }
                Spacer(Modifier.height(Dimens.BlockGap))
                PrimaryButton(labelRes = R.string.type_instead, onClick = onTypeInstead)
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    labelRes = R.string.try_microphone_again,
                    onClick = { requestMicViaLauncher() },
                    minor = true
                )
            }

            MicPermissionState.PERMANENTLY_DENIED -> {
                Text(
                    text = stringResource(R.string.permission_denied_title),
                    style = AppText.title,
                    color = BrandOnBackground
                )
                Spacer(Modifier.height(Dimens.BlockGap))
                InfoCard {
                    Text(
                        text = stringResource(R.string.permission_denied_message),
                        style = AppText.body,
                        color = BrandOnBackground
                    )
                }
                Spacer(Modifier.height(Dimens.BlockGap))
                PrimaryButton(labelRes = R.string.type_instead, onClick = onTypeInstead)
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    labelRes = R.string.open_app_settings,
                    onClick = { context.openAppSettings() },
                    minor = true
                )
            }

            MicPermissionState.GRANTED -> {
                // LaunchedEffect above moves to Listening; keep the frame calm meanwhile.
                Text(
                    text = stringResource(R.string.permission_title),
                    style = AppText.title,
                    color = BrandOnBackground
                )
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }
}
