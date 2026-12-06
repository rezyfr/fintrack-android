package com.fidriyanto.banktracker.data.repository

import com.fidriyanto.banktracker.data.datasource.TransactionLocalDataSource
import com.fidriyanto.banktracker.data.datasource.TransactionSyncDataSource
import com.fidriyanto.banktracker.data.db.TransactionEntity
import com.fidriyanto.banktracker.data.model.TransactionEdit
import com.fidriyanto.banktracker.data.model.TransactionStatus
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapturedTransactionRepositoryImplTest {
    private val local = mockk<TransactionLocalDataSource>(relaxed = true)
    private val sync = mockk<TransactionSyncDataSource>()
    private val repo = CapturedTransactionRepositoryImpl(local, sync)

    private fun row(remoteId: Long?, status: TransactionStatus) = TransactionEntity(
        id = 5, item = "Other", amount = 65.0, category = "Other", dateIso = "2026-12-01", referenceNo = "",
        status = status, wallet = "BBL", remoteId = remoteId,
    )

    @Test fun deleteRemovesTheServerRowThenTheLocalRow() = runBlocking {
        coEvery { local.getById(5) } returns row(900, TransactionStatus.SYNCED)
        coEvery { sync.delete(900) } returns Result.success(Unit)
        assertTrue(repo.delete(5).isSuccess)
        coVerify { sync.delete(900) }
        coVerify { local.deleteById(5) }
    }

    @Test fun deleteOfAnUnsentRowOnlyRemovesTheLocalRow() = runBlocking {
        coEvery { local.getById(5) } returns row(null, TransactionStatus.SYNC_FAILED)
        assertTrue(repo.delete(5).isSuccess)
        coVerify(exactly = 0) { sync.delete(any()) }
        coVerify { local.deleteById(5) }
    }

    @Test fun aFailedServerDeleteKeepsTheLocalRow() = runBlocking {
        coEvery { local.getById(5) } returns row(900, TransactionStatus.SYNCED)
        coEvery { sync.delete(900) } returns Result.failure(Exception("offline"))
        assertTrue(repo.delete(5).isFailure)
        coVerify(exactly = 0) { local.deleteById(any()) }
    }

    @Test fun deleteOfASentRowWithoutAServerIdFails() = runBlocking {
        coEvery { local.getById(5) } returns row(null, TransactionStatus.SYNCED)
        assertTrue(repo.delete(5).isFailure)
        coVerify(exactly = 0) { local.deleteById(any()) }
    }

    @Test fun renameChangesOnlyTheDescriptionOnTheServer() = runBlocking {
        coEvery { local.getById(5) } returns row(900, TransactionStatus.SYNCED)
        val sent = slot<TransactionEdit>()
        coEvery { sync.update(900, capture(sent)) } returns Result.success(Unit)
        assertTrue(repo.rename(5, "  Lunch  ").isSuccess)
        assertEquals("Lunch", sent.captured.item)
        assertEquals(65.0, sent.captured.amount, 0.0)
        assertEquals("Other", sent.captured.category)
        assertEquals("BBL", sent.captured.wallet)
        coVerify { local.update(match { it.item == "Lunch" }) }
    }

    @Test fun aFailedServerRenameRestoresTheLocalRow() = runBlocking {
        val original = row(900, TransactionStatus.SYNCED)
        coEvery { local.getById(5) } returns original
        coEvery { sync.update(900, any()) } returns Result.failure(Exception("offline"))
        assertTrue(repo.rename(5, "Lunch").isFailure)
        coVerify { local.update(original) }
    }

    @Test fun renameOfAnUnsentRowChangesOnlyTheLocalRow() = runBlocking {
        coEvery { local.getById(5) } returns row(null, TransactionStatus.PENDING_SYNC)
        assertTrue(repo.rename(5, "Lunch").isSuccess)
        coVerify(exactly = 0) { sync.update(any(), any()) }
        coVerify { local.update(match { it.item == "Lunch" }) }
    }

    @Test fun anEmptyDescriptionIsRefused() = runBlocking {
        coEvery { local.getById(5) } returns row(900, TransactionStatus.SYNCED)
        assertTrue(repo.rename(5, "   ").isFailure)
        coVerify(exactly = 0) { local.update(any()) }
    }
}
