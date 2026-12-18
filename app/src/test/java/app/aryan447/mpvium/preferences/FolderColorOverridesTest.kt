package app.aryan447.mpvium.preferences

import app.aryan447.mpvium.preferences.preference.Preference
import app.aryan447.mpvium.preferences.preference.PreferenceStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderColorOverridesTest {

  private class InMemoryPreferenceStore : PreferenceStore {
    private val store = mutableMapOf<String, Any>()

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
    ): Preference<T> = object : Preference<T> {
      override fun key(): String = key
      override fun get(): T {
        val raw = store[key] as? String ?: return defaultValue
        return deserializer(raw)
      }

      override fun set(value: T) {
        store[key] = serializer(value)
      }

      override fun isSet(): Boolean = store.containsKey(key)
      override fun delete() {
        store.remove(key)
      }

      override fun defaultValue(): T = defaultValue
      override fun changes(): Flow<T> = throw UnsupportedOperationException()
      override fun stateIn(scope: CoroutineScope): StateFlow<T> =
        MutableStateFlow(get()).asStateFlow()
    }

    override fun getAll(): Map<String, *> = store.toMap()

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> createPref(key: String, defaultValue: T): Preference<T> {
      return object : Preference<T> {
        override fun key(): String = key
        override fun get(): T = (store[key] as? T) ?: defaultValue
        override fun set(value: T) {
          store[key] = value
        }

        override fun isSet(): Boolean = store.containsKey(key)
        override fun delete() {
          store.remove(key)
        }

        override fun defaultValue(): T = defaultValue
        override fun changes(): Flow<T> = throw UnsupportedOperationException()
        override fun stateIn(scope: CoroutineScope): StateFlow<T> =
          MutableStateFlow(get()).asStateFlow()
      }
    }
  }

  @Test
  fun normalizePath_handlesTrailingAndDuplicateSlashes() {
    assertEquals(
      "/storage/emulated/0/Pictures/Twitter",
      FolderColorOverrides.normalizePath(" /storage/emulated/0//Pictures/Twitter/ "),
    )
    assertEquals("/", FolderColorOverrides.normalizePath("/"))
    assertEquals("", FolderColorOverrides.normalizePath("   "))
  }

  @Test
  fun sameNamedFoldersOnDifferentVolumes_haveDistinctKeysAndIsolatedColors() {
    val prefs = FoldersPreferences(InMemoryPreferenceStore())
    val internalBucket = "1001"
    val internalPath = "/storage/emulated/0/Pictures/Twitter"
    val sdBucket = "2002"
    val sdPath = "/storage/1234-5678/Pictures/Twitter"

    assertNotEquals(
      FolderColorOverrides.folderKey(internalBucket, internalPath),
      FolderColorOverrides.folderKey(sdBucket, sdPath),
    )

    val orange = 0xFFF97316.toInt()
    val teal = 0xFF14B8A6.toInt()
    prefs.setFolderColor(internalBucket, internalPath, orange)
    prefs.setFolderColor(sdBucket, sdPath, teal)

    assertEquals(orange, prefs.getFolderColorArgb(internalBucket, internalPath))
    assertEquals(teal, prefs.getFolderColorArgb(sdBucket, sdPath))
  }

  @Test
  fun samePathWithDifferentBucketIds_remainsIsolated() {
    val prefs = FoldersPreferences(InMemoryPreferenceStore())
    val path = "/Movies/Twitter"
    val colorA = 0xFFE11D48.toInt()
    val colorB = 0xFF3B82F6.toInt()

    prefs.setFolderColor("vol-a", path, colorA)
    prefs.setFolderColor("vol-b", path, colorB)

    assertEquals(colorA, prefs.getFolderColorArgb("vol-a", path))
    assertEquals(colorB, prefs.getFolderColorArgb("vol-b", path))
  }

  @Test
  fun pathOnlyBucketId_resolvesMediaStoreOverrideAndViceVersa() {
    val prefs = FoldersPreferences(InMemoryPreferenceStore())
    val path = "/storage/emulated/0/Downloads/Twitter"
    val color = 0xFF10B981.toInt()

    prefs.setFolderColor("-1739773001", "$path/", color)
    assertEquals(color, prefs.getFolderColorArgb(path, path))

    prefs.clearFolderColor(path, path)
    assertNull(prefs.getFolderColorArgb("-1739773001", path))
    assertTrue(prefs.folderColorOverrides.get().isEmpty())
  }

  @Test
  fun resetFolderColor_removesOnlyTargetAndReturnsNull() {
    val prefs = FoldersPreferences(InMemoryPreferenceStore())
    val path1 = "/storage/emulated/0/Movies"
    val path2 = "/storage/1234-5678/Movies"
    val color1 = 0xFF8B5CF6.toInt()
    val color2 = 0xFFEC4899.toInt()

    prefs.setFolderColor("b1", path1, color1)
    prefs.setFolderColor("b2", path2, color2)

    prefs.clearFolderColor("b1", path1)

    assertNull(prefs.getFolderColorArgb("b1", path1))
    assertEquals(color2, prefs.getFolderColorArgb("b2", path2))
  }

  @Test
  fun invalidEntries_safelyFallBackToNull() {
    val malformed = setOf(
      "corrupt-no-newline",
      "missing-tab\n#FF112233",
      "b1\t/storage/emulated/0/Movies\nNOT_A_COLOR",
      "b1\t/storage/emulated/0/Movies\n#123",
      "b1\t\n#FF112233",
    )

    assertNull(FolderColorOverrides.resolveColorArgb(malformed, "b1", "/storage/emulated/0/Movies"))
    assertNull(FolderColorOverrides.resolveColorArgb(emptySet(), "b1", "/storage/emulated/0/Movies"))
  }

  @Test
  fun blankPath_doesNotStoreOrResolveOverride() {
    val prefs = FoldersPreferences(InMemoryPreferenceStore())
    prefs.setFolderColor("playlist-1", "", 0xFFF59E0B.toInt())

    assertTrue(prefs.folderColorOverrides.get().isEmpty())
    assertNull(prefs.getFolderColorArgb("playlist-1", ""))
  }
}
