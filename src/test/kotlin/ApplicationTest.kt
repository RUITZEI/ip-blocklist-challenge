import com.ruitzei.createHttpClient
import com.ruitzei.module
import com.ruitzei.prueba.MockPruebaImpl
import com.ruitzei.prueba.Prueba
import com.ruitzei.real.BlockListCacheImpl
import com.ruitzei.real.BlockListService
import com.ruitzei.real.BlocklistServiceImpl
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.koin.java.KoinJavaComponent.inject
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest: KoinTest {

    @get:Rule
    val koinTestRule = KoinTestRule.create {
        modules(
            org.koin.dsl.module {
                // Infrastructure - HttpClient (singleton, shared across app)
                single<HttpClient> {
                    createHttpClient()
                }
                single<BlockListService> {
                    BlocklistServiceImpl(get())
                }
            })
    }

    val blockListService: BlockListService by inject()

    @Test
    fun testRoot() = testApplication {
        application {
            module()
        }
        client.get("/").apply {
            assertEquals(HttpStatusCode.OK, status)
        }
    }

    @Test
    fun testSomething() = runTest {
//        val list = blockListService.fetchBlockList()
//        println(list)

        val etag = blockListService.fetchBlockListETag()
        println(etag)
    }

}
