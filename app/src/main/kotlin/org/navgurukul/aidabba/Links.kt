package org.navgurukul.aidabba

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

/** Everything that leaves the app for another one. Nothing is sent without the person pressing send there. */
object Links {
    private const val PLAY = "https://play.google.com/store/apps/details?id=org.navgurukul.aidabba"

    /** The app is GPL-3.0: whoever has it can get its source here. */
    const val SOURCE = "https://github.com/navgurukul/ai-dabba"

    fun open(ctx: Context, intent: Intent): Boolean = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) { false }

    fun page(ctx: Context, url: String) = open(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    fun rate(ctx: Context) = page(ctx, PLAY)

    fun share(ctx: Context, words: String, title: String) = open(ctx, Intent.createChooser(
        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "$words\n$PLAY"), title))

    fun problem(ctx: Context, subject: String): Boolean {
        val version = ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        return open(ctx, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:hi@navgurukul.org")).putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, "\n\n${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, $version"))
    }

    /** This app's page in the phone's settings, for a person who once refused the microphone. */
    fun ownSettings(ctx: Context) = open(ctx, Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))

    /** The phone's own page for choosing a voice. */
    fun voiceSettings(ctx: Context) = open(ctx, Intent("com.android.settings.TTS_SETTINGS")) ||
        open(ctx, Intent(android.provider.Settings.ACTION_SETTINGS))
}
