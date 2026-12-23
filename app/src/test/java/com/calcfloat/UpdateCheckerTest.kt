package com.calcfloat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun versionComparisonWorksAcrossMajorMinorPatch() {
        assertTrue(UpdateChecker.isRemoteNewer("1.2", "1.3"))
        assertTrue(UpdateChecker.isRemoteNewer("1.2", "1.2.1"))
        assertTrue(UpdateChecker.isRemoteNewer("1.9", "2.0"))
        assertFalse(UpdateChecker.isRemoteNewer("1.3", "1.3"))
        assertFalse(UpdateChecker.isRemoteNewer("1.3", "1.2"))
    }

    @Test
    fun sanitizeVersionForFilenameBlocksPathTraversal() {
        assertEquals("1.3", UpdateChecker.sanitizeVersionForFilename("1.3"))
        val sanitized = UpdateChecker.sanitizeVersionForFilename("../../etc/passwd")
        assertFalse(sanitized.contains('/'))
        assertFalse(sanitized.contains(".."))
    }

    @Test
    fun trustedGitHubAndHttpsUrlChecks() {
        assertTrue(UpdateChecker.isTrustedGitHubUrl("https://github.com/amsi72/CalcFloat/releases/download/v1.3/CalcFloat-v1.3.apk"))
        assertTrue(UpdateChecker.isTrustedGitHubUrl("https://objects.githubusercontent.com/some/path.apk"))
        assertFalse(UpdateChecker.isTrustedGitHubUrl("http://github.com/amsi72/CalcFloat/releases/download/v1.3/CalcFloat-v1.3.apk"))
        assertFalse(UpdateChecker.isTrustedGitHubUrl("https://evil.example.com/CalcFloat.apk"))
        assertFalse(UpdateChecker.isHttpsUrl("http://example.com/file.apk"))
        assertTrue(UpdateChecker.isHttpsUrl("https://example.com/file.apk"))
    }

    @Test
    fun parseChangelogMarkdownExtractsVersionsAndNotes() {
        val sample = """
            # Histórico de Versões

            ## v1.3
            - Correção de segurança.
            - Melhoria de estabilidade.

            ## v1.2
            - Novo ícone.
        """.trimIndent()

        val parsed = UpdateChecker.parseChangelogMarkdown(sample)
        assertEquals(2, parsed.size)
        assertEquals("v1.3", parsed[0].version)
        assertEquals(2, parsed[0].notes.size)
        assertEquals("v1.2", parsed[1].version)
        assertEquals(1, parsed[1].notes.size)
    }
}
