package com.itdam.app.data.fake

import com.itdam.app.core.result.getOrNull
import com.itdam.app.core.time.FixedTimeProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class FakeMedicationBundleRepositoryTest {
    private val repository = FakeMedicationBundleRepository(FakeMedicationStore(FixedTimeProvider(Instant.parse("2026-12-22T01:00:00Z"))))

    @Test
    fun delete_removesOnlyThatBundle() =
        runTest {
            val bundles = repository.getBundles().getOrNull().orEmpty()
            val deleted = bundles.first()

            repository.deleteBundle(deleted.id)

            assertEquals(bundles - deleted, repository.getBundles().getOrNull())
        }
}
