import com.ruitzei.createHttpClient
import com.ruitzei.module
import com.ruitzei.real.BlocklistClient
import com.ruitzei.real.BlocklistClientImpl
import com.ruitzei.real.SyncMetadataDao
import com.ruitzei.real.metadata.SyncMetadataDaoImpl
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import kotlin.test.Test
import kotlin.test.assertEquals

class ApplicationTest : KoinTest {

    @get:Rule
    val koinTestRule = KoinTestRule.create {
        modules(
            org.koin.dsl.module {
                // Infrastructure - HttpClient (singleton, shared across app)
                single<HttpClient> {
                    createHttpClient()
                }
                single<BlocklistClient> {
                    BlocklistClientImpl(get())
                }

                single<SyncMetadataDao> {
                    SyncMetadataDaoImpl(get(), get())
                }
            })
    }

    val blocklistClient: BlocklistClient by inject()

    val syncMetadataDao: SyncMetadataDao by inject()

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

//        val etag = blocklistClient.fetchBlockListETag()
//        println(etag)

        val metadata = syncMetadataDao.getIpsumMetadata()
        println("metadata: $metadata")
    }

}
