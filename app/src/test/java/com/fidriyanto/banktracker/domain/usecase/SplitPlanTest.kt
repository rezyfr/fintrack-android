package com.fidriyanto.banktracker.domain.usecase

import com.fidriyanto.banktracker.data.model.LedgerTab
import com.fidriyanto.banktracker.data.model.TransactionStatus
import com.fidriyanto.banktracker.domain.model.TransactionUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SplitPlanTest {
    private fun expense(amount: Double) =
        TransactionUiModel(1, "Shopee", "Shopping", amount, "2026-11-20", "BBL", "expense", TransactionStatus.SYNCED)

    private fun transfer(amount: Double, received: Double?) = TransactionUiModel(
        2, "Transfer ke BCA", "Transfer", amount, "2026-11-17", "BBL", "transfer", TransactionStatus.SYNCED,
        toWallet = "BCA", toAmount = received,
    )

    private fun part(amount: Double, category: String = "Groceries", toWallet: String? = null, toAmount: Double? = null, cur: String? = null) =
        SplitPart("Part", amount, category, null, toWallet, toAmount, cur)

    @Test fun expense_part_one_keeps_what_is_left() {
        val plan = planSplit(expense(1000.0), listOf(part(300.0), part(200.0)), null, LedgerTab.EXPENSES).plan!!
        assertEquals(500.0, plan.first.amount, 0.0)
        assertEquals("Shopping", plan.first.category)
        assertEquals(listOf(300.0, 200.0), plan.others.map { it.amount })
        assertEquals("BBL", plan.others.first().wallet)
        assertEquals("2026-11-20", plan.others.first().date.toString())
    }

    @Test fun transfer_part_one_keeps_the_fee_and_the_received_amount_left() {
        val original = transfer(35000.0, 18_000_000.0)
        val parts = listOf(part(3500.0, "Transfer", "INVESTMENT", 1_647_180.0, "IDR"), part(2987.0, "Transfer", "MANDIRI", 1_606_091.0, "IDR"))
        val plan = planSplit(original, parts, "IDR", LedgerTab.EXPENSES).plan!!
        assertEquals(28513.0, plan.first.amount, 0.0)
        assertEquals(18_000_000.0 - 1_647_180.0 - 1_606_091.0, plan.first.toAmount!!, 0.0)
        assertEquals("BCA", plan.first.toWallet)
        assertEquals(listOf("INVESTMENT", "MANDIRI"), plan.others.map { it.toWallet })
    }

    @Test fun a_part_to_another_currency_does_not_reduce_the_received_amount() {
        val original = transfer(1000.0, 500.0)
        val plan = planSplit(original, listOf(part(100.0, "Transfer", "BBL2", null, "THB")), "IDR", LedgerTab.EXPENSES).plan!!
        assertEquals(500.0, plan.first.toAmount!!, 0.0)
    }

    @Test fun parts_that_use_all_of_the_amount_are_refused() {
        assertEquals(SplitError.NOTHING_LEFT, planSplit(expense(500.0), listOf(part(300.0), part(200.0)), null, LedgerTab.EXPENSES).error)
        assertEquals(SplitError.NOTHING_LEFT, planSplit(expense(500.0), listOf(part(600.0)), null, LedgerTab.EXPENSES).error)
    }

    @Test fun a_part_without_an_amount_is_refused() {
        assertEquals(SplitError.AMOUNT, planSplit(expense(500.0), listOf(part(0.0)), null, LedgerTab.EXPENSES).error)
        assertEquals(SplitError.NO_PART, planSplit(expense(500.0), emptyList(), null, LedgerTab.EXPENSES).error)
    }

    @Test fun a_transfer_part_needs_a_target() {
        assertEquals(SplitError.DESTINATION, planSplit(transfer(1000.0, null), listOf(part(100.0)), null, LedgerTab.EXPENSES).error)
    }

    @Test fun received_amounts_that_use_all_of_it_are_refused() {
        val original = transfer(1000.0, 500.0)
        val parts = listOf(part(100.0, "Transfer", "MANDIRI", 500.0, "IDR"))
        assertEquals(SplitError.RECEIVED_LEFT, planSplit(original, parts, "IDR", LedgerTab.EXPENSES).error)
    }

    @Test fun decimal_amounts_do_not_leave_a_rounding_remainder() {
        val plan = planSplit(expense(0.3), listOf(part(0.1), part(0.1)), null, LedgerTab.EXPENSES).plan!!
        assertEquals(0.1, plan.first.amount, 0.0)
        assertNull(plan.first.toAmount)
    }

    @Test fun every_part_gets_the_same_new_group_id() {
        val plan = planSplit(expense(1000.0), listOf(part(300.0), part(200.0)), null, LedgerTab.EXPENSES, newGroupId = "g-new").plan!!
        assertEquals("g-new", plan.first.splitGroupId)
        assertEquals(listOf("g-new", "g-new"), plan.others.map { it.splitGroupId })
    }

    @Test fun splitting_a_part_of_a_group_keeps_its_group() {
        val inGroup = expense(1000.0).copy(splitGroupId = "g-old")
        val plan = planSplit(inGroup, listOf(part(100.0)), null, LedgerTab.EXPENSES, newGroupId = "g-new").plan!!
        assertEquals("g-old", plan.first.splitGroupId)
        assertEquals("g-old", plan.others.single().splitGroupId)
    }
}
