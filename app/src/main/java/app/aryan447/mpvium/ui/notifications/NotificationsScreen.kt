package app.aryan447.mpvium.ui.notifications

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.aryan447.mpvium.R
import app.aryan447.mpvium.preferences.AppearancePreferences
import app.aryan447.mpvium.preferences.preference.collectAsState
import app.aryan447.mpvium.presentation.Screen
import app.aryan447.mpvium.ui.browser.states.EmptyState
import app.aryan447.mpvium.ui.preferences.PreferenceCard
import app.aryan447.mpvium.ui.preferences.PreferenceDivider
import app.aryan447.mpvium.ui.preferences.PreferenceRowIcon
import app.aryan447.mpvium.ui.preferences.PreferenceSectionHeader
import app.aryan447.mpvium.ui.preferences.SettingsTopBar
import app.aryan447.mpvium.ui.streaming.series.SeriesDetailScreen
import app.aryan447.mpvium.ui.theme.spacing
import app.aryan447.mpvium.ui.utils.LocalBackStack
import app.aryan447.mpvium.utils.announcement.Announcement
import app.aryan447.mpvium.utils.announcement.NotificationItem
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import java.text.DateFormat
import java.util.Date

@Serializable
object NotificationsScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val backstack = LocalBackStack.current
    val haptic = LocalHapticFeedback.current
    val appearancePreferences = koinInject<AppearancePreferences>()

    val inbox by appearancePreferences.notificationInbox.collectAsState()
    val subscriptions by appearancePreferences.episodeSubscriptions.collectAsState()

    LaunchedEffect(Unit) {
      appearancePreferences.markAllNotificationsRead()
    }

    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        SettingsTopBar(
          title = stringResource(R.string.notifications_title),
          actions = {
            if (inbox.isNotEmpty()) {
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  appearancePreferences.clearNotificationInbox()
                },
              ) {
                Icon(
                  imageVector = Icons.Outlined.DeleteSweep,
                  contentDescription = stringResource(R.string.notifications_clear_all),
                )
              }
            }
          },
        )
      },
    ) { paddingValues ->
      if (inbox.isEmpty() && subscriptions.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = MaterialTheme.spacing.medium),
          contentAlignment = Alignment.Center,
        ) {
          EmptyState(
            icon = Icons.Outlined.Notifications,
            title = stringResource(R.string.notifications_empty_title),
            message = stringResource(R.string.notifications_empty_subtitle),
          )
        }
        return@Scaffold
      }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(paddingValues),
        contentAlignment = Alignment.TopCenter,
      ) {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
          contentPadding = PaddingValues(
            horizontal = MaterialTheme.spacing.medium,
            vertical = MaterialTheme.spacing.smaller,
          ),
          verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
        ) {
          if (inbox.isNotEmpty()) {
            item(key = "inbox_card") {
              PreferenceCard {
                inbox.forEachIndexed { index, item ->
                  if (index > 0) {
                    PreferenceDivider()
                  }
                  NotificationInboxRow(
                    item = item,
                    onClick = {
                      val url = item.url?.takeIf {
                        it.startsWith("https://", ignoreCase = true) ||
                          it.startsWith("http://", ignoreCase = true)
                      }
                      if (url != null) {
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                        }
                      } else if (!item.seriesId.isNullOrBlank()) {
                        backstack.add(SeriesDetailScreen(seriesId = item.seriesId))
                      }
                    },
                    onDelete = {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      appearancePreferences.deleteNotificationFromInbox(item.id)
                    },
                  )
                }
              }
            }
          } else {
            item(key = "empty_inbox") {
              Spacer(Modifier.height(MaterialTheme.spacing.large))
              EmptyState(
                icon = Icons.Outlined.Notifications,
                title = stringResource(R.string.notifications_empty_title),
                message = stringResource(R.string.notifications_empty_subtitle),
              )
            }
          }

          if (subscriptions.isNotEmpty()) {
            item(key = "subs_header") {
              PreferenceSectionHeader(title = stringResource(R.string.notifications_subscribed_shows))
            }
            item(key = "subs_card") {
              PreferenceCard {
                subscriptions.forEachIndexed { index, sub ->
                  if (index > 0) {
                    PreferenceDivider()
                  }
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        backstack.add(SeriesDetailScreen(seriesId = sub.seriesId))
                      }
                      .padding(
                        horizontal = MaterialTheme.spacing.medium,
                        vertical = MaterialTheme.spacing.small,
                      ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
                  ) {
                    PreferenceRowIcon(icon = Icons.Outlined.LiveTv)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = sub.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "S%02dE%02d+".format(sub.lastNotifiedSeason, sub.lastNotifiedEpisode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    TextButton(
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        appearancePreferences.unsubscribeFromSeries(sub.seriesId)
                      },
                    ) {
                      Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.size(MaterialTheme.spacing.extraSmall))
                      Text(stringResource(R.string.notifications_unsubscribe))
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NotificationInboxRow(
  item: NotificationItem,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  val icon = when (item.type) {
    Announcement.TYPE_UPDATE -> Icons.Outlined.SystemUpdate
    NotificationItem.TYPE_EPISODE -> Icons.Outlined.LiveTv
    else -> Icons.Outlined.Campaign
  }
  val dateLabel = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
    .format(Date(item.receivedAtMillis))

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(
        enabled = !item.url.isNullOrBlank() || !item.seriesId.isNullOrBlank(),
        onClick = onClick,
      )
      .padding(
        horizontal = MaterialTheme.spacing.medium,
        vertical = MaterialTheme.spacing.small,
      ),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small),
  ) {
    PreferenceRowIcon(icon = icon)
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.extraSmall),
    ) {
      Text(
        text = item.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = item.body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = dateLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
      )
    }
    IconButton(onClick = onDelete) {
      Icon(
        imageVector = Icons.Outlined.Delete,
        contentDescription = stringResource(R.string.notifications_delete_item),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
