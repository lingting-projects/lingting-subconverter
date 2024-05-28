package live.lingting.subconverter

import live.lingting.subconvertter.Gist
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import java.util.concurrent.atomic.AtomicInteger

/**
 * @author lingting 2024-05-24 18:08
 */
class GistTest {

    private val log = LoggerFactory.getLogger(javaClass)

    private fun run(consumer: (Gist) -> Unit) {
        val username = System.getenv("GIST_USERNAME")
        assertNotNull(username)
        val token = System.getenv("GIST_TOKEN")
        val id = System.getenv("GIST_ID")
        assertNotNull(id)
        val gist = Gist(username, token, id)
        consumer(gist)
    }

    /**
     * .\gradlew clean test --tests live.lingting.subconverter.GistTest.convert
     */
    @Test
    fun convert() {
        log.warn("start convert.")
        val atomic = AtomicInteger(0)
        run { gist ->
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
        }
        while (atomic.get() > 0) {
            Thread.sleep(1000)
        }
        log.warn("end convert.")
    }

    @Test
    fun rules() {
        log.info("start rules.")
        run { gist ->
            gist.rules()
        }
        log.info("end rules.")
    }
}