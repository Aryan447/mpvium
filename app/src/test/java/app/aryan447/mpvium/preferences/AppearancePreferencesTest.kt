package app.aryan447.mpvium.preferences

import app.aryan447.mpvium.preferences.preference.Preference
import app.aryan447.mpvium.preferences.preference.PreferenceStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearancePreferencesTest {

  private class InMemoryPreferenceStore(
    initial: Map<String, Any> = emptyMap(),
  ) : PreferenceStore {
    val store = initial.toMutableMap()
    private val flows = mutableMapOf<String, MutableStateFlow<Any?>>()

    private fun getOrCreateFlow(key: String, default: Any?): MutableStateFlow<Any?> {
      return flows.getOrPut(key) { MutableStateFlow(store[key] ?: default) }
    }

    override fun getString(key: String, defaultValue: String): Preference<String> =
      createPref(key, defaultValue)

    override fun getLong(key: String, defaultValue: Long): Preference<Long> =
      createPref(key, defaultValue)

    override fun getInt(key: String, defaultValue: Int): Preference<Int> =
      createPref(key, defaultValue)

    override fun getFloat(key: String, defaultValue: Float): Preference<Float> =
      createPref(key, defaultValue)

    override fun getBoolean(key: String, defaultValue: Boolean): Preference<Boolean> =
      createPref(key, defaultValue)

    override fun getStringSet(key: String, defaultValue: Set<String>): Preference<Set<String>> =
      createPref(key, defaultValue)

    override fun <T> getObject(
      key: String,
      defaultValue: T,
      serializer: (T) -> String,
      deserializer: (String) -> T,
    ): Preference<T> {
      val flow = getOrCreateFlow(key, serializer(defaultValue))
      return object : Preference<T> {
        override fun key(): String = key

        override fun get(): T {
          val raw = store[key] as? String ?: return defaultValue
          return deserializer(raw)
        }

        override fun set(value: T) {
          val serialized = serializer(value)
          store[key] = serialized
          flow.value = serialized
        }

        override fun isSet(): Boolean = store.containsKey(key)

        override fun delete() {
          store.remove(key)
          flow.value = serializer(defaultValue)
        }

        override fun defaultValue(): T = defaultValue

        override fun changes(): Flow<T> = throw UnsupportedOperationException()

        override fun stateIn(scope: CoroutineScope): StateFlow<T> =
          MutableStateFlow(get()).asStateFlow()
      }
    }

    override fun getAll(): Map<String, *> = store.toMap()

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> createPref(key: String, defaultValue: T): Preference<T> {
      val flow = getOrCreateFlow(key, defaultValue)
      return object : Preference<T> {
        override fun key(): String = key
        override fun get(): T = (store[key] as? T) ?: defaultValue
        override fun set(value: T) {
          store[key] = value
          flow.value = value
        }
        override fun isSet(): Boolean = store.containsKey(key)
        override fun delete() {
          store.remove(key)
          flow.value = defaultValue
        }
        override fun defaultValue(): T = defaultValue
        override fun changes(): Flow<T> = throw UnsupportedOperationException()
        override fun stateIn(scope: CoroutineScope): StateFlow<T> =
          MutableStateFlow(get()).asStateFlow()
      }
    }
  }

  @Test
  fun defaultsMatchExpectations() {
    val store = InMemoryPreferenceStore()
    val prefs = AppearancePreferences(store)

    assertEquals(BottomNavLabels.Selected, prefs.bottomNavLabels.get())
    assertTrue(prefs.compactNavigationBar.get())
  }

  @Test
  fun migratesLegacyTrueToAlwaysAndDeletesOldKey() {
    val store = InMemoryPreferenceStore(mapOf("show_bottom_nav_labels" to true))
    val prefs = AppearancePreferences(store)

    assertEquals(BottomNavLabels.Selected, prefs.bottomNavLabels.get())
    assertFalse(store.getAll().containsKey("show_bottom_nav_labels"))
  }

  @Test
  fun migratesLegacyFalseToNeverAndDeletesOldKey() {
    val store = InMemoryPreferenceStore(mapOf("show_bottom_nav_labels" to false))
    val prefs = AppearancePreferences(store)

    assertEquals(BottomNavLabels.Never, prefs.bottomNavLabels.get())
    assertFalse(store.getAll().containsKey("show_bottom_nav_labels"))
  }
}
