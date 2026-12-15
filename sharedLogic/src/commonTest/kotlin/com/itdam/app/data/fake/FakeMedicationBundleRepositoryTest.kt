package com.itdam.app.data.fake

import com.itdam.app.core.result.getOrNull
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeMedicationBundleRepositoryTest {
    private val repository = FakeMedicationBundleRepository()

    @Test
    fun delete_removesOnlyThatBundle() =
        runTest {
            val bundles = repository.getBundles().getOrNull().orEmpty()
            val deleted = bundles.first()

            repository.deleteBundle(deleted.id)

            assertEquals(bundles - deleted, repository.getBundles().getOrNull())
        }
}
