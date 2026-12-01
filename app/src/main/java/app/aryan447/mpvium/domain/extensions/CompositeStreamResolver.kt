package app.aryan447.mpvium.domain.extensions

/**
 * Delegates stream resolution to the first registered [StreamResolver] that supports the stream,
 * falling back to [DirectUrlStreamResolver].
 */
class CompositeStreamResolver(
  private val resolvers: List<StreamResolver>,
  private val fallback: StreamResolver = DirectUrlStreamResolver(),
) : StreamResolver {

  override fun canResolve(stream: ExtensionStream): Boolean = true

  override suspend fun resolve(
    stream: ExtensionStream,
    fallbackTitle: String,
  ): StreamResolutionResult {
    val target = resolvers.firstOrNull { it.canResolve(stream) } ?: fallback
    return target.resolve(stream, fallbackTitle)
  }
}
