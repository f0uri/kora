package com.youssef.kora.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.kora.R
import com.youssef.kora.data.UpdateChecker
import com.youssef.kora.data.update.ApkInstaller
import com.youssef.kora.ui.theme.KoraAccent
import com.youssef.kora.ui.theme.KoraSurface
import com.youssef.kora.ui.theme.KoraText
import com.youssef.kora.ui.theme.KoraTextDim
import kotlinx.coroutines.launch
import java.io.File

/**
 * The update banner. Tapping it downloads the release, checks the file is really this app signed
 * with this app's certificate, and opens the system installer. One tap to start, one tap to install.
 */
@Composable
fun UpdateBanner(update: UpdateChecker.Update, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val installer = remember { ApkInstaller(context) }
    var phase by remember(update.versionName) { mutableStateOf<Phase>(Phase.Idle) }

    fun start() {
        if (!installer.canInstall()) {
            phase = Phase.NeedsPermission(null)
            return
        }
        phase = Phase.Downloading(0)
        scope.launch {
            val result = installer.downloadAndInstall(update.apkUrl, update.versionName) { percent ->
                phase = if (percent >= 100) Phase.Verifying else Phase.Downloading(percent)
            }
            phase = when (result) {
                is ApkInstaller.Result.InstallerOpened -> Phase.Ready(result.file)
                is ApkInstaller.Result.NeedsPermission -> Phase.NeedsPermission(result.file)
                is ApkInstaller.Result.Failed -> Phase.Failed(result.reason)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(KoraSurface)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.update_available),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KoraText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = phaseLine(phase, update.versionName),
                    fontSize = 11.sp,
                    color = KoraTextDim,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            when (val current = phase) {
                Phase.Idle, is Phase.Failed -> BannerButton(stringResource(R.string.update_download)) { start() }
                is Phase.Downloading, Phase.Verifying -> Unit
                is Phase.Ready -> BannerButton(stringResource(R.string.update_install)) {
                    if (!installer.open(current.file)) phase = Phase.Failed(ApkInstaller.Reason.NoInstaller)
                }
                is Phase.NeedsPermission -> Row {
                    BannerButton(stringResource(R.string.update_permission_action)) {
                        context.startActivity(installer.permissionIntent())
                    }
                    val file = current.file
                    if (file != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        BannerButton(stringResource(R.string.update_install)) {
                            if (installer.canInstall()) {
                                if (!installer.open(file)) phase = Phase.Failed(ApkInstaller.Reason.NoInstaller)
                            } else {
                                context.startActivity(installer.permissionIntent())
                            }
                        }
                    }
                }
            }
        }
        if (phase is Phase.Downloading) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (phase as Phase.Downloading).percent / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = KoraAccent,
                trackColor = Color(0x22FFFFFF),
            )
        }
    }
}

private sealed interface Phase {
    data object Idle : Phase
    data class Downloading(val percent: Int) : Phase
    data object Verifying : Phase
    data class Ready(val file: File) : Phase
    data class NeedsPermission(val file: File?) : Phase
    data class Failed(val reason: ApkInstaller.Reason) : Phase
}

@Composable
private fun phaseLine(phase: Phase, version: String): String = when (phase) {
    Phase.Idle -> stringResource(R.string.update_version, version)
    is Phase.Downloading -> stringResource(R.string.update_downloading, phase.percent)
    Phase.Verifying -> stringResource(R.string.update_verifying)
    is Phase.Ready -> stringResource(R.string.update_ready)
    is Phase.NeedsPermission -> stringResource(R.string.update_permission)
    is Phase.Failed -> when (phase.reason) {
        ApkInstaller.Reason.Download -> stringResource(R.string.update_failed_download)
        ApkInstaller.Reason.NotOurPackage,
        ApkInstaller.Reason.WrongCertificate,
        ApkInstaller.Reason.NotNewer,
        -> stringResource(R.string.update_failed_verify)
        ApkInstaller.Reason.NoInstaller -> stringResource(R.string.update_failed_installer)
    }
}

@Composable
private fun BannerButton(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.Black,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(KoraAccent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}
