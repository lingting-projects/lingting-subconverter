package live.lingting.subconverter

import live.lingting.subconvertter.Gist
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import java.time.LocalDateTime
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
        val ruleId = System.getenv("GIST_RULE_ID")
        assertNotNull(ruleId)
        val gist = Gist(username, token, id, ruleId)
        consumer(gist)
    }

    /**
     * .\gradlew clean test --tests live.lingting.subconverter.GistTest.convert
     */
    @Test
    fun convert() {
        val remoteUrl = System.getenv("GIST_SUBCONVERTER")
        assertNotNull(remoteUrl)
        log.warn("start convert.")
        val now = LocalDateTime.now()
        val atomic = AtomicInteger(0)
        run { gist ->
            for ((index, url) in gist.remotes(remoteUrl).withIndex()) {
                atomic.incrementAndGet()
                Thread {
                    try {
                        gist.handler(index, url, now)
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