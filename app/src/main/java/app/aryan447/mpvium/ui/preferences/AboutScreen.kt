package app.aryan447.mpvium.ui.preferences

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import app.aryan447.mpvium.BuildConfig
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.presentation.crash.CrashActivity.Companion.collectDeviceInfo
import app.aryan447.mpvium.ui.onboarding.OnboardingScreen
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.ui.utils.LocalIsTv
import app.aryan447.mpvium.utils.announcement.AnnouncementNotificationHelper
import app.aryan447.mpvium.utils.announcement.AnnouncementWorker
import app.aryan447.mpvium.utils.announcement.NotificationCheckInterval
import app.aryan447.mpvium.utils.update.UpdateViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import me.zhanghai.compose.preference.ProvidePreferenceLocals
import org.koin.compose.koinInject

@Serializable
object AboutScreen : Screen {
  @Suppress("DEPRECATION")
  @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val appearancePreferences = koinInject<AppearancePreferences>()
    val packageManager: PackageManager = context.packageManager
    val packageInfo = packageManager.getPackageInfo(context.packageName, 0)
    val versionName = packageInfo.versionName?.substringBefore('-') ?: packageInfo.versionName ?: BuildConfig.VERSION_NAME
    val buildType = BuildConfig.BUILD_TYPE
    val deviceInfo = remember { collectDeviceInfo() }
    var deviceInfoCopied by remember { mutableStateOf(false) }
    val iconEnter = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val iconExit = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    fun copyDeviceInfo() {
      clipboardManager.setText(AnnotatedString(deviceInfo))
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      deviceInfoCopied = true
    }

    LaunchedEffect(deviceInfoCopied) {
      if (deviceInfoCopied) {
        delay(1600)
        deviceInfoCopied = false
      }
    }

    LaunchedEffect(Unit) {
      SettingsHighlight.consume(AboutScreen)
    }

    // Conditionally initialize update feature based on build config
    val updateViewModel: UpdateViewModel? = if (BuildConfig.ENABLE_UPDATE_FEATURE) {
      viewModel(context as androidx.activity.ComponentActivity)
    } else {
      null
    }
    val updateState by (updateViewModel?.updateState ?: MutableStateFlow(UpdateViewModel.UpdateState.Idle)).collectAsState()

    // Show toast when no update is available after manual check (only if update feature is enabled)
    LaunchedEffect(updateState) {
        if (BuildConfig.ENABLE_UPDATE_FEATURE && updateViewModel != null && updateState is UpdateViewModel.UpdateState.NoUpdate) {
            Toast.makeText(context, "Already using latest version", Toast.LENGTH_SHORT).show()
            updateViewModel.dismissNoUpdate()
        }
    }

    Scaffold(
      topBar = {
        SettingsTopBar(title = stringResource(id = R.string.pref_about_title))
      },
    ) { paddingValues ->
      val cs = MaterialTheme.colorScheme
      val colorPrimary = cs.primaryContainer
      val colorTertiary = cs.tertiaryContainer
      val transition = rememberInfiniteTransition()
      val fraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(durationMillis = 5000),
            repeatMode = RepeatMode.Reverse,
          ),
      )
      val cornerRadius = 24.dp

      ProvidePreferenceLocals {
        Column(
          modifier =
            Modifier
              .padding(paddingValues)
              .verticalScroll(rememberScrollState()),
        ) {
          PreferenceCard {
            Box(
              modifier =
                Modifier
                  .drawWithCache {
                    val cx = size.width - size.width * fraction
                    val cy = size.height * fraction

                    val gradient =
                      Brush.radialGradient(
                        colors = listOf(colorPrimary, colorTertiary),
                        center = Offset(cx, cy),
                        radius = 800f,
                      )

                    onDrawBehind {
                      drawRoundRect(
                        brush = gradient,
                        cornerRadius =
                          CornerRadius(
                            cornerRadius.toPx(),
                            cornerRadius.toPx(),
                          ),
                      )
                    }
                  },
            ) {
              // Decorative orbs, clipped to the card shape.
              Box(
                modifier = Modifier
                  .size(140.dp)
                  .align(Alignment.TopEnd)
                  .offset(x = 56.dp, y = (-56).dp)
                  .clip(CircleShape)
                  .background(cs.onPrimaryContainer.copy(alpha = 0.12f)),
              )
              Box(
                modifier = Modifier
                  .size(180.dp)
                  .align(Alignment.BottomStart)
                  .offset(x = (-64).dp, y = 64.dp)
                  .clip(CircleShape)
                  .background(cs.onPrimaryContainer.copy(alpha = 0.08f)),
              )
              Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Box(
                    modifier = Modifier
                      .size(56.dp)
                      .clip(CircleShape)
                      .background(cs.onPrimaryContainer.copy(alpha = 0.18f))
                      .padding(8.dp),
                  ) {
                    AndroidView(
                      modifier = Modifier.matchParentSize(),
                      factory = { ctx ->
                        ImageView(ctx).apply {
                          setImageResource(R.mipmap.ic_launcher)
                        }
                      },
                    )
                  }

                  Spacer(modifier = Modifier.width(16.dp))

                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "mpvium",
                      style = MaterialTheme.typography.headlineMedium,
                      fontWeight = FontWeight.Bold,
                      color = cs.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Surface(
                      shape = CircleShape,
                      color = cs.onPrimaryContainer.copy(alpha = 0.16f),
                    ) {
                      Text(
                        text = "v$versionName $buildType",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(20.dp))

                val librariesLabel = stringResource(id = R.string.pref_about_oss_libraries)
                ButtonGroup(
                  overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState)
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  clickableItem(
                    onClick = { backstack.add(LibrariesScreen) },
                    label = librariesLabel,
                    icon = {
                      Icon(
                        imageVector = Icons.Outlined.LibraryBooks,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                    weight = 1f,
                  )

                  clickableItem(
                    onClick = {
                      context.startActivity(
                        Intent(
                          Intent.ACTION_VIEW,
                          context.getString(R.string.github_repo_url).toUri(),
                        ),
                      )
                    },
                    label = "GitHub",
                    icon = {
                      Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                    },
                    weight = 1f,
                  )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val socialLinks =
                  listOf(
                    Triple("Discord", R.drawable.ic_discord_24, R.string.discord_url),
                    Triple("Telegram", R.drawable.ic_telegram_24, R.string.telegram_url),
                    Triple("Reddit", R.drawable.ic_reddit_24, R.string.reddit_url),
                  )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  socialLinks.forEach { (label, iconRes, urlRes) ->
                    Button(
                      onClick = {
                        context.startActivity(
                          Intent(
                            Intent.ACTION_VIEW,
                            context.getString(urlRes).toUri(),
                          ),
                        )
                      },
                      modifier = Modifier.weight(1f),
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                      Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                  onClick = {
                    appearancePreferences.onboardingCompleted.set(false)
                    backstack.add(OnboardingScreen)
                  },
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .height(56.dp),
                  shape = RoundedCornerShape(20.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = cs.secondaryContainer,
                      contentColor = cs.onSecondaryContainer,
                    ),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = stringResource(id = R.string.onboarding_replay),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(16.dp))
                      .background(cs.onPrimaryContainer.copy(alpha = 0.10f))
                      .clickable(onClick = ::copyDeviceInfo)
                      .padding(12.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.Smartphone,
                      contentDescription = "Device Info",
                      modifier = Modifier.size(20.dp),
                      tint = cs.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = "Device Info",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = cs.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    FilledTonalIconButton(
                      onClick = ::copyDeviceInfo,
                      modifier = Modifier.size(36.dp),
                    ) {
                      AnimatedContent(
                        targetState = deviceInfoCopied,
                        transitionSpec = {
                          fadeIn(animationSpec = iconEnter) togetherWith
                            fadeOut(animationSpec = iconExit)
                        },
                        label = "device_info_copy",
                      ) { copied ->
                        Icon(
                          imageVector =
                            if (copied) {
                              Icons.Outlined.CheckCircle
                            } else {
                              Icons.Outlined.ContentCopy
                            },
                          contentDescription = if (copied) "Copied" else "Copy device info",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(8.dp))
                  Text(
                    text = deviceInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(8.dp))

          // Updates Section (only show if update feature is enabled)
          if (BuildConfig.ENABLE_UPDATE_FEATURE && updateViewModel != null) {
            PreferenceSectionHeader(title = "Updates")
            PreferenceCard {
              val isAutoUpdateEnabled by updateViewModel.isAutoUpdateEnabled.collectAsState()
              val isCheckingForUpdate = updateState is UpdateViewModel.UpdateState.Loading
              HapticSwitchPreference(
                value = isAutoUpdateEnabled,
                onValueChange = { updateViewModel.toggleAutoUpdate(it) },
                icon = { PreferenceRowIcon(icon = Icons.Outlined.Update) },
                title = {
                  Text(
                    text = "Auto Check for Updates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                  )
                },
                summary = {
                  Text(
                    text = "Check on startup",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                  )
                },
              )

              PreferenceDivider()

              Column(modifier = Modifier.padding(16.dp)) {
                Button(
                  onClick = { updateViewModel.checkForUpdate(manual = true) },
                  modifier = Modifier.fillMaxWidth().height(50.dp),
                  enabled = !isCheckingForUpdate,
                  shape = SettingsTileShape,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                  ),
                  elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                ) {
                  AnimatedContent(
                    targetState = isCheckingForUpdate,
                    transitionSpec = {
                      fadeIn(animationSpec = iconEnter) togetherWith
                        fadeOut(animationSpec = iconExit)
                    },
                    label = "update_check_icon",
                  ) { checking ->
                    if (checking) {
                      LoadingIndicator(
                        modifier = Modifier.size(18.dp),
                        color = LocalContentColor.current,
                      )
                    } else {
                      Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(18.dp))
                    }
                  }
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = stringResource(R.string.check_for_updates_now),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            Spacer(Modifier.height(8.dp))
          }

          val isTv = LocalIsTv.current
          val announcementsEnabled by appearancePreferences.announcementsEnabled.collectAsState()
          val notificationInterval by appearancePreferences.notificationCheckInterval.collectAsState()
          var hasNotificationPermission by remember {
            mutableStateOf(AnnouncementNotificationHelper.hasNotificationPermission(context))
          }
          val notificationPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
          ) { granted ->
            hasNotificationPermission = granted
          }

          PreferenceSectionHeader(title = stringResource(R.string.pref_announcements_section))
          PreferenceCard {
            HapticSwitchPreference(
              value = announcementsEnabled && notificationInterval != NotificationCheckInterval.Never,
              onValueChange = { enabled ->
                appearancePreferences.announcementsEnabled.set(enabled)
                if (enabled) {
                  val targetInterval = if (notificationInterval == NotificationCheckInterval.Never) {
                    NotificationCheckInterval.Every6Hours.also {
                      appearancePreferences.notificationCheckInterval.set(it)
                    }
                  } else {
                    notificationInterval
                  }
                  AnnouncementWorker.schedulePeriodic(context, targetInterval)
                  if (!isTv &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !AnnouncementNotificationHelper.hasNotificationPermission(context)
                  ) {
                    appearancePreferences.notificationPermissionPrompted.set(true)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                } else {
                  AnnouncementWorker.cancel(context)
                }
              },
              icon = { PreferenceRowIcon(icon = Icons.Outlined.Campaign) },
              title = {
                Text(
                  text = stringResource(R.string.pref_announcements_title),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = cs.onSurface,
                )
              },
              summary = {
                val summaryRes = when {
                  !announcementsEnabled || notificationInterval == NotificationCheckInterval.Never ->
                    R.string.pref_announcements_summary_disabled
                  isTv || !hasNotificationPermission -> R.string.pref_announcements_summary_in_app
                  else -> R.string.pref_announcements_summary_enabled
                }
                Text(
                  text = stringResource(summaryRes),
                  style = MaterialTheme.typography.bodyMedium,
                  color = cs.onSurfaceVariant,
                )
              },
            )

            PreferenceDivider()

            ExpressiveListPreference(
              value = notificationInterval,
              onValueChange = { selected ->
                appearancePreferences.notificationCheckInterval.set(selected)
                if (selected == NotificationCheckInterval.Never) {
                  appearancePreferences.announcementsEnabled.set(false)
                  AnnouncementWorker.cancel(context)
                } else {
                  appearancePreferences.announcementsEnabled.set(true)
                  AnnouncementWorker.schedulePeriodic(context, selected)
                  if (!isTv &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !AnnouncementNotificationHelper.hasNotificationPermission(context)
                  ) {
                    appearancePreferences.notificationPermissionPrompted.set(true)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                }
              },
              values = NotificationCheckInterval.entries,
              icon = { PreferenceRowIcon(icon = Icons.Outlined.Schedule) },
              title = {
                Text(
                  text = stringResource(R.string.pref_notifications_interval_title),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = cs.onSurface,
                )
              },
              summary = {
                Text(
                  text = stringResource(notificationInterval.titleRes),
                  style = MaterialTheme.typography.bodyMedium,
                  color = cs.onSurfaceVariant,
                )
              },
              valueToText = { AnnotatedString(context.getString(it.titleRes)) },
            )
          }

          Spacer(Modifier.height(8.dp))

          if (BuildConfig.ENABLE_SUPPORT_LINK) {
            PreferenceCard {
              SettingsPreferenceRow(
                title = stringResource(id = R.string.pref_about_support_title),
                summary = stringResource(id = R.string.pref_about_support_summary),
                icon = Icons.Outlined.FavoriteBorder,
                onClick = {
                  context.startActivity(
                    Intent(
                      Intent.ACTION_VIEW,
                      context.getString(R.string.support_url).toUri(),
                    ),
                  )
                },
              )
            }

            Spacer(Modifier.height(12.dp))
          }
        }
      }
    }
  }
}

@Suppress("DEPRECATION")
@Serializable
object LibrariesScreen : Screen {
  private data class LibraryInfo(
    val name: String,
    val copyright: String,
    val license: String,
    val url: String,
  )

  private val libraries = listOf(
    LibraryInfo(
      name = "mpv",
      copyright = "Copyright (c) the mpv contributors",
      license = "GPL-2.0-or-later — playback engine (libmpv)",
      url = "https://mpv.io",
    ),
    LibraryInfo(
      name = "mpv-android",
      copyright = "Copyright (c) the mpv-android contributors",
      license = "GPL-3.0-or-later — Android player bridge",
      url = "https://github.com/mpv-android/mpv-android",
    ),
    LibraryInfo(
      name = "FFmpeg",
      copyright = "Copyright (c) the FFmpeg developers",
      license = "LGPL-2.1-or-later / GPL-2.0-or-later — bundled codecs",
      url = "https://ffmpeg.org",
    ),
    LibraryInfo(
      name = "MediaInfo",
      copyright = "Copyright (c) MediaArea.net SARL",
      license = "BSD-2-Clause — media analysis",
      url = "https://mediaarea.net/MediaInfo",
    ),
    LibraryInfo(
      name = "Anime4K shaders",
      copyright = "Copyright (c) 2019-2021 bloc97",
      license = "MIT — upscaling shaders",
      url = "https://github.com/bloc97/Anime4K",
    ),
    LibraryInfo(
      name = "Fossify File Manager",
      copyright = "Copyright (c) the Fossify contributors",
      license = "GPL-3.0-or-later — file-browser logic adapted",
      url = "https://github.com/FossifyOrg/File-Manager",
    ),
    LibraryInfo(
      name = "Android Jetpack & Compose",
      copyright = "Copyright (c) Google LLC / AOSP",
      license = "Apache-2.0",
      url = "https://source.android.com",
    ),
  )

  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    Scaffold(
      topBar = {
        SettingsTopBar(title = stringResource(id = R.string.pref_about_oss_libraries))
      },
    ) { paddingValues ->
      Column(
        modifier =
          Modifier
            .padding(paddingValues)
            .verticalScroll(rememberScrollState()),
      ) {
        PreferenceSectionHeader(title = "This app (GPL-3.0-or-later)")
        PreferenceCard {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PreferenceIconBox(icon = Icons.Outlined.Description)
            Spacer(modifier = Modifier.width(16.dp))
            Text(
              text = "mpvium as a whole is distributed under the GNU General Public License v3 or later. See LICENSE in the source repository. Individual components below keep their own licenses.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
            )
          }
        }
        PreferenceSectionHeader(title = "Open-source components", count = libraries.size)
        PreferenceCard {
          libraries.forEachIndexed { index, lib ->
            if (index > 0) PreferenceDivider()
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    context.startActivity(Intent(Intent.ACTION_VIEW, lib.url.toUri()))
                  }
                  .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PreferenceIconBox(icon = Icons.Outlined.LibraryBooks)
              Spacer(modifier = Modifier.width(16.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = lib.name,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = lib.copyright,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = lib.license,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Outlined.OpenInNew,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
