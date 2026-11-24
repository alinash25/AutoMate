package com.example.automate.feature.diagnostics.data

import com.example.automate.feature.diagnostics.data.mapper.toDomainOrNull
import com.example.automate.feature.diagnostics.data.remote.dto.AnalyzeResponseDto
import com.example.automate.feature.diagnostics.domain.model.DiagnosisSource
import com.example.automate.feature.diagnostics.domain.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosisMapperTest {

    private fun fullDto() = AnalyzeResponseDto(
        code = "P0301",
        problem = "Пропуски запалювання в першому циліндрі",
        possible_causes = listOf("Свічка", "Котушка"),
        severity = "medium",
        recommendations = listOf("Перевірити свічку"),
        needs_service = true,
        source = "ai_model",
        request_id = "abc123",
    )

    @Test
    fun `повна відповідь перетворюється у доменну модель`() {
        val diagnosis = fullDto().toDomainOrNull()

        assertEquals("P0301", diagnosis?.code)
        assertEquals(Severity.MEDIUM, diagnosis?.severity)
        assertEquals(2, diagnosis?.possibleCauses?.size)
        assertEquals("abc123", diagnosis?.requestId)
        assertEquals(DiagnosisSource.AI_MODEL, diagnosis?.source)
        assertEquals(true, diagnosis?.needsService)
    }

    @Test
    fun `відповідь без коду не перетворюється`() {
        assertNull(fullDto().copy(code = null).toDomainOrNull())
        assertNull(fullDto().copy(code = "  ").toDomainOrNull())
    }

    @Test
    fun `відповідь без опису проблеми не перетворюється`() {
        assertNull(fullDto().copy(problem = null).toDomainOrNull())
    }

    @Test
    fun `невідоме значення severity стає UNKNOWN`() {
        assertEquals(Severity.UNKNOWN, fullDto().copy(severity = "critical").toDomainOrNull()?.severity)
        assertEquals(Severity.UNKNOWN, fullDto().copy(severity = null).toDomainOrNull()?.severity)
    }

    @Test
    fun `регістр severity не має значення`() {
        assertEquals(Severity.HIGH, fullDto().copy(severity = "HIGH").toDomainOrNull()?.severity)
    }

    @Test
    fun `порожні рядки у списках відфільтровуються`() {
        val diagnosis = fullDto()
            .copy(possible_causes = listOf("Свічка", "", "   "))
            .toDomainOrNull()

        assertEquals(listOf("Свічка"), diagnosis?.possibleCauses)
    }

    @Test
    fun `відсутні списки стають порожніми, а не null`() {
        val diagnosis = fullDto()
            .copy(possible_causes = null, recommendations = null)
            .toDomainOrNull()

        assertTrue(diagnosis!!.possibleCauses.isEmpty())
        assertTrue(diagnosis.recommendations.isEmpty())
    }

    @Test
    fun `відсутній needs_service трактується як потреба у сервісі`() {
        assertEquals(true, fullDto().copy(needs_service = null).toDomainOrNull()?.needsService)
    }

    @Test
    fun `джерело розбору читається з відповіді`() {
        assertEquals(DiagnosisSource.AI_MODEL, fullDto().toDomainOrNull()?.source)
        assertEquals(
            DiagnosisSource.KNOWLEDGE_BASE,
            fullDto().copy(source = "knowledge_base").toDomainOrNull()?.source
        )
        assertEquals(
            DiagnosisSource.CODE_STRUCTURE,
            fullDto().copy(source = "code_structure").toDomainOrNull()?.source
        )
    }

    @Test
    fun `невідоме або відсутнє джерело стає UNKNOWN`() {
        assertEquals(DiagnosisSource.UNKNOWN, fullDto().copy(source = null).toDomainOrNull()?.source)
        assertEquals(DiagnosisSource.UNKNOWN, fullDto().copy(source = "магія").toDomainOrNull()?.source)
    }
}
