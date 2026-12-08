package app.alya.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.alya.R
import app.alya.core.voice.PiperVoice

/** The heads-up card's button for a missing voice: "Download Alya voice (67 MB)". The voice is
 *  offered as the Alya voice, not by the speaker's name ("HFC Female"), which means nothing on a
 *  card; the voice library names it. Outside [MapScreen], which is at its size limits. */
@Composable
internal fun voiceDownloadLabel(v: PiperVoice): String =
    stringResource(R.string.mapscreen_download_voice, stringResource(R.string.mapscreen_alya_voice), v.sizeMb)
