package live.lingting.subconvertter

/**
 * @author lingting 2024-05-28 20:47
 */
object Resources {

    fun string(path: String): String {
        return javaClass.getResource(if (path.startsWith("/")) path else "/$path")?.readText() ?: ""
    }

}