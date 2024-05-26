package live.lingting.subconverter

import live.lingting.subconvertter.Gist
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * @author lingting 2024-05-24 18:08
 */
class MainTest {

    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * .\gradlew clean test --tests live.lingting.subconverter.MainTest
     */
    @Test
    fun convert() {
        val username = System.getenv("GIST_USERNAME")
        assertNotNull(username)
        val token = System.getenv("GIST_TOKEN")
        val id = System.getenv("GIST_ID")
        assertNotNull(id)
        log.warn("start convert.")
        val gist = Gist(username,token, id)

        val atomic = AtomicInteger(0)
        for ((index, url) in gist.remotes().withIndex()) {
            atomic.incrementAndGet()
            Thread {
                try {
                    gist.handler(index, url)
                } catch (e: Exception) {
                    log.error("handler error! index: $index; url: $url", e)
                } finally {
                    atomic.decrementAndGet()
                }
            }.start()
        }

        while (atomic.get() > 0) {
            Thread.sleep(1000)
        }

        log.warn("end convert.")
    }

}