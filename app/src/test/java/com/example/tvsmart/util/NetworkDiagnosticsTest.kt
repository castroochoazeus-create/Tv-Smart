package com.example.tvsmart.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkDiagnosticsTest {

    private val ok = NetworkDiagnostics.CheckResult(NetworkDiagnostics.Level.OK, "ok")
    private val warn = NetworkDiagnostics.CheckResult(NetworkDiagnostics.Level.WARN, "aviso")
    private val fail = NetworkDiagnostics.CheckResult(NetworkDiagnostics.Level.FAIL, "fallo")

    @Test
    fun report_allVerified_onlyWhenEveryLinkIsOk() {
        val report = NetworkDiagnostics.Report(
            equipment = ok,
            modem = ok,
            internet = ok,
            server = ok
        )

        assertTrue(report.allOk)
        assertTrue(report.allVerified)
        assertFalse(report.hasFailure)
    }

    @Test
    fun report_withWarnings_isRestoredButNotFullyVerified() {
        val report = NetworkDiagnostics.Report(
            equipment = ok,
            modem = warn,
            internet = ok,
            server = warn
        )

        assertTrue(report.allOk)
        assertFalse(report.allVerified)
        assertFalse(report.hasFailure)
    }

    @Test
    fun report_anyFailedLink_keepsDiagnosticsActive() {
        val failures = listOf(
            NetworkDiagnostics.Report(fail, ok, ok, ok),
            NetworkDiagnostics.Report(ok, fail, ok, ok),
            NetworkDiagnostics.Report(ok, ok, fail, ok),
            NetworkDiagnostics.Report(ok, ok, ok, fail)
        )

        failures.forEach { report ->
            assertTrue(report.hasFailure)
            assertFalse(report.allOk)
            assertFalse(report.allVerified)
        }
    }
}
