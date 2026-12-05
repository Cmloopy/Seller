package com.pro.naylaibaonhieu

import com.google.gson.Gson
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.data.model.BackupDailySheet
import com.pro.naylaibaonhieu.data.model.BackupData
import com.pro.naylaibaonhieu.data.model.BackupProduct
import com.pro.naylaibaonhieu.data.model.BackupSaleEntry
import com.pro.naylaibaonhieu.data.model.BackupStore
import com.pro.naylaibaonhieu.data.model.DailySheetWithTotals
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.store_detail.MonthlyGridItem
import com.pro.naylaibaonhieu.store_detail.MonthlySheetGridBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class SalesCalculationAndFormatterTest {

    @Test
    fun parseLong_handlesDotsCommasAndSpaces() {
        assertEquals(150_000L, CurrencyFormatter.parseLong("150.000"))
        assertEquals(1_250_000L, CurrencyFormatter.parseLong("1,250,000 "))
        assertNull(CurrencyFormatter.parseLong("   "))
        assertNull(CurrencyFormatter.parseLong("abc"))
    }

    @Test
    fun productEntity_calculatesUnitProfit() {
        val product = ProductEntity(
            storeId = 1L,
            name = "Áo thun",
            initialQuantity = 20,
            remainingQuantity = 15,
            costPrice = 90_000L,
            sellingPrice = 150_000L
        )
        assertEquals(60_000L, product.unitProfit)
        assertEquals("Áo thun", product.name)
    }

    @Test
    fun dateUtils_formatsDisplayDateAndMillisUntilMidnight() {
        assertEquals("05/12/2026", DateUtils.formatDisplayDate("2026-12-05"))
        val millis = DateUtils.millisUntilNextMidnight()
        assertTrue(millis in 1_000L..86_402_000L)
    }

    @Test
    fun monthlyGridBuilder_separatesMonthsAndMarksEmptyDaysAsNoData() {
        val sheets = listOf(
            DailySheetWithTotals(
                id = 1L,
                storeId = 1L,
                dateKey = "2026-12-06",
                createdAt = 100L,
                entryCount = 0,
                totalQuantitySold = 0,
                totalRevenue = 0L,
                totalProfit = 0L
            ),
            DailySheetWithTotals(
                id = 2L,
                storeId = 1L,
                dateKey = "2026-12-02",
                createdAt = 100L,
                entryCount = 3,
                totalQuantitySold = 5,
                totalRevenue = 500_000L,
                totalProfit = 150_000L
            ),
            DailySheetWithTotals(
                id = 3L,
                storeId = 1L,
                dateKey = "2026-11-20",
                createdAt = 100L,
                entryCount = 2,
                totalQuantitySold = 2,
                totalRevenue = 300_000L,
                totalProfit = 100_000L
            )
        )

        val items = MonthlySheetGridBuilder.buildGridItems(sheets, todayKey = "2026-12-06")
        val headers = items.filterIsInstance<MonthlyGridItem.MonthHeader>()
        assertEquals(2, headers.size)
        assertEquals(YearMonth.of(2026, 12), headers[0].yearMonth)
        assertEquals(1, headers[0].activeDaysCount)
        assertEquals(500_000L, headers[0].totalRevenue)
        assertEquals(YearMonth.of(2026, 11), headers[1].yearMonth)
        assertEquals(1, headers[1].activeDaysCount)
        assertEquals(300_000L, headers[1].totalRevenue)

        val dayCells = items.filterIsInstance<MonthlyGridItem.DayCell>()
        assertEquals(31 + 30, dayCells.size)

        val dec6 = dayCells.first { it.dateKey == "2026-12-06" }
        assertTrue(dec6.isToday)
        assertFalse(dec6.hasData)

        val dec2 = dayCells.first { it.dateKey == "2026-12-02" }
        assertFalse(dec2.isToday)
        assertTrue(dec2.hasData)
        assertEquals(500_000L, dec2.sheet?.totalRevenue)

        val nov20 = dayCells.first { it.dateKey == "2026-11-20" }
        assertTrue(nov20.hasData)

        val filteredNov = MonthlySheetGridBuilder.buildGridItems(
            sheets = sheets,
            todayKey = "2026-12-06",
            filterMonth = YearMonth.of(2026, 11)
        )
        val filteredHeaders = filteredNov.filterIsInstance<MonthlyGridItem.MonthHeader>()
        assertEquals(1, filteredHeaders.size)
        assertEquals(YearMonth.of(2026, 11), filteredHeaders[0].yearMonth)
        assertEquals(30, filteredNov.filterIsInstance<MonthlyGridItem.DayCell>().size)
    }

    @Test
    fun backupData_roundTripJsonPreservesAllFields() {
        val original = BackupData(
            version = BackupData.CURRENT_VERSION,
            exportedAt = 1_796_485_200_000L,
            stores = listOf(
                BackupStore(
                    name = "Cửa hàng 1",
                    description = "Giày dép",
                    products = listOf(
                        BackupProduct(
                            originalId = 10L,
                            name = "Giày thể thao",
                            initialQuantity = 30,
                            remainingQuantity = 25,
                            costPrice = 200_000L,
                            sellingPrice = 350_000L
                        )
                    ),
                    sheets = listOf(
                        BackupDailySheet(
                            dateKey = "2026-12-05",
                            entries = listOf(
                                BackupSaleEntry(
                                    originalProductId = 10L,
                                    productName = "Giày thể thao",
                                    quantity = 5,
                                    costPrice = 200_000L,
                                    sellingPrice = 350_000L,
                                    revenue = 1_750_000L,
                                    profit = 750_000L,
                                    note = "Khách lẻ"
                                )
                            )
                        )
                    )
                )
            )
        )

        val gson = Gson()
        val json = gson.toJson(original)
        val restored = gson.fromJson(json, BackupData::class.java)

        assertNotNull(restored)
        assertEquals(1, restored.stores.size)
        assertEquals("Cửa hàng 1", restored.stores[0].name)
        assertEquals(25, restored.stores[0].products[0].remainingQuantity)
        assertEquals(750_000L, restored.stores[0].sheets[0].entries[0].profit)
    }
}
