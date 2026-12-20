package de.geosphere.congregationplaner.congregation.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.testing.FakeCongregationMetadataRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ObserveOwnCongregationUseCaseTest {
    private val own = CongregationMetadata(id = testCongregation.congregationId, name = "Berlin", hallAddress = "Saal")
    private val other = CongregationMetadata(id = "other", name = "Hamburg")

    @Test
    fun `emits the own congregation of the circuit`() = runBlocking {
        val repository = FakeCongregationMetadataRepository(listOf(other, own))
        val user = AppUser(uid = "u1", approved = true, congregation = testCongregation)

        assertEquals(own, ObserveOwnCongregationUseCase(repository)(user).first())
        assertEquals(listOf(testCongregation.circuitIds), repository.requestedCircuits)
    }

    @Test
    fun `emits null without a congregation`() = runBlocking {
        val repository = FakeCongregationMetadataRepository(listOf(own))

        assertNull(ObserveOwnCongregationUseCase(repository)(AppUser(uid = "u1")).first())
        assertTrue(repository.requestedCircuits.isEmpty())
    }
}
