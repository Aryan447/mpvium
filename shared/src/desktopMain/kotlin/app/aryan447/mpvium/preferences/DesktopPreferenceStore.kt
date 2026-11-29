package app.aryan447.mpvium.preferences

import app.aryan447.mpvium.platform.Platform
import app.aryan447.mpvium.preferences.preference.Preference
import app.aryan447.mpvium.preferences.preference.PreferenceStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.io.File
import java.util.Properties

/**
 * JVM desktop [PreferenceStore] backed by a properties file in the OS config directory.
 */
class DesktopPreferenceStore(
  private val file: File = File(Platform.configDirPath(), "preferences.properties"),
) : PreferenceStore {
  private val lock = Any()
  private val props = Properties()
  private val keyEvents = MutableSharedFlow<String>(extraBufferCapacity = 64)

  init {
    if (file.exists()) {
      file.inputStream().use { props.load(it) }
    }
  }

  override fun getString(key: String, defaultValue: String): Preference<String> =
    DesktopPreference(
      key = key,
      defaultValue = defaultValue,
      read = { props.getProperty(key) ?: defaultValue },
      write = { props.setProperty(key, it) },
    )

  override fun getLong(key: String, defaultValue: Long): Preference<Long> =
    DesktopPreference(
      key = key,
      defaultValue = defaultValue,
      read = { props.getProperty(key)?.toLongOrNull() ?: defaultValue },
      write = { props.setProperty(key, it.toString()) },
    )

  override fun getInt(key: String, defaultValue: Int): Preference<Int> =
    DesktopPreference(
      key = key,
      defaultValue = defaultValue,
      read = { props.getProperty(key)?.toIntOrNull() ?: defaultValue },
      write = { props.setProperty(key, it.toString()) },
    )

  override fun getFloat(key: String, defaultValue: Float): Preference<Float> =
    DesktopPreference(
      key = key,
      defaultValue = defaultValue,
      read = { props.getProperty(key)?.toFloatOrNull() ?: defaultValue },
      write = { props.setProperty(key, it.toString()) },
    )

  override fun getBoolean(key: String, defaultValue: Boolean): Preference<Boolean> =
    DesktopPreference(
      key = key,
      defaultValue = defaultValue,
      read = { props.getProperty(key)?.toBooleanStrictOrNull() ?: defaultValue },
      write = { props.setProperty(key, it.toString()) },
    )

  override fun getStringSet(key: String, defaultValue: Set<String>): Preference<Set<String>> =
    DesktopPreference(
      key = key,
      defaultValue = defaultValue,
      read = {
        val raw = props.getProperty(key) ?: return@DesktopPreference defaultValue
        if (raw.isEmpty()) emptySet() else raw.split('\u001F').toSet()
      },
      write = { value -> props.setProperty(key, value.joinToString("\u001F")) },
    )

  override fun <T> getObject(
    key: String,
    defaultValue: T,
    serializer: (T) -> String,
    deserializer: (String) -> T,
  ): Preference<T> =
    DesktopPreference(
      key = key,
      defaultValue = defaultValue,
      read = { props.getProperty(key)?.let(deserializer) ?: defaultValue },
      write = { props.setProperty(key, serializer(it)) },
    )

  override fun getAll(): Map<String, *> =
    synchronized(lock) {
      props.stringPropertyNames().associateWith { props.getProperty(it) }
    }

  private fun persistLocked() {
    file.parentFile?.mkdirs()
    file.outputStream().use { props.store(it, "mpvium desktop preferences") }
  }

  private inner class DesktopPreference<T>(
    private val key: String,
    private val defaultValue: T,
    private val read: () -> T,
    private val write: (T) -> Unit,
  ) : Preference<T> {
    override fun key(): String = key

    override fun get(): T = synchronized(lock) { read() }

    override fun set(value: T) {
      synchronized(lock) {
        write(value)
        persistLocked()
      }
      keyEvents.tryEmit(key)
    }

    override fun isSet(): Boolean = synchronized(lock) { props.containsKey(key) }

    override fun delete() {
      synchronized(lock) {
        props.remove(key)
        persistLocked()
      }
      keyEvents.tryEmit(key)
    }

    override fun defaultValue(): T = defaultValue

    override fun changes(): Flow<T> =
      keyEvents
        .filter { it == key }
        .map { get() }
        .onStart { emit(get()) }

    override fun stateIn(scope: CoroutineScope): StateFlow<T> =
      changes().stateIn(scope, SharingStarted.Eagerly, get())
  }
}
