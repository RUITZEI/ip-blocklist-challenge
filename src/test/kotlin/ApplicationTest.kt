import org.koin.test.KoinTest

class ApplicationTest : KoinTest {
/*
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


 */
}
