package app.aryan447.mpvium.utils

private val HEX_DIGITS = "0123456789abcdef".toCharArray()

/**
 * Lowercase two-digit hex of every byte, identical to
 * `joinToString("") { "%02x".format(it) }` but without allocating a
 * Formatter and a String per byte. Cache file names are derived from it, so
 * the output must never change.
 */
fun ByteArray.toLowerHex(): String {
  val out = CharArray(size * 2)
  for (i in indices) {
    val v = this[i].toInt() and 0xFF
    out[i * 2] = HEX_DIGITS[v ushr 4]
    out[i * 2 + 1] = HEX_DIGITS[v and 0x0F]
  }
  return String(out)
}
