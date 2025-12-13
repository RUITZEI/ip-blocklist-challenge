import com.ruitzei.logger.AppLogger
import com.ruitzei.logger.CustomerLogger
import com.ruitzei.prueba.MockPruebaImpl
import com.ruitzei.prueba.Prueba
import com.ruitzei.prueba.PruebaImpl
import io.ktor.server.application.log
import org.junit.Assert
import org.junit.Rule
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.inject
import org.koin.test.mock.declareMock
import kotlin.getValue
import kotlin.test.Test

class FamilyTest: KoinTest {

    @get:Rule
    val koinTestRule = KoinTestRule.create {
        modules(
            module {
                single<Prueba> {
                    MockPruebaImpl()
                }
            })
    }

    val prueba: Prueba by inject()

    @Test
    fun `testing small test`() {
        println("Prueba value: ${prueba.probanding()}")
        Assert.assertTrue(true)
    }
}