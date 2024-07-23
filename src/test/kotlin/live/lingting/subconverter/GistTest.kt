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

    @Test
    fun rules() {
        log.info("start rules.")
        run { gist ->
            gist.rules()
        }
        log.info("end rules.")
    }
}