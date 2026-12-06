package br.edu.uea.passanorte

import br.edu.uea.passanorte.data.Enrollment
import br.edu.uea.passanorte.data.NetworkModule
import br.edu.uea.passanorte.data.RewardOperation
import br.edu.uea.passanorte.data.VisitResult
import br.edu.uea.passanorte.ui.viewmodels.RouteWithProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class Android3ContractTest {
    @Test
    fun acceptedVisitCanHavePendingCredit() {
        val response = NetworkModule.json.decodeFromString<VisitResult>(
            """{"status":"validated","tourist_spot_id":"spot","reward_status":"pending","operation_id":"credit","balance":null}""",
        )
        assertEquals("validated", response.status)
        assertEquals("pending", response.rewardStatus)
        assertEquals("credit", response.operationId)
        assertNull(response.balance)
    }

    @Test
    fun confirmedOperationCarriesLedgerBalance() {
        val response = NetworkModule.json.decodeFromString<RewardOperation>(
            """{"reward_status":"confirmed","operation_id":"credit","balance":5}""",
        )
        assertEquals("confirmed", response.rewardStatus)
        assertEquals(5L, response.balance)
    }

    @Test
    fun fullProgressDoesNotReplaceServerCompletionState() {
        val enrollment = Enrollment(
            id = "enrollment", routeId = "route", routeName = "Tour", status = "in_progress",
            visited = listOf("spot"), percent = 100.0,
        )
        val progress = RouteWithProgress(null, enrollment)
        assertEquals(1, progress.totalPoints)
        assertEquals(1, progress.visitedCount)
        assertFalse(progress.completed)
    }
}
