package com.example.saleshub.model

data class ProductBehaviorAnalytics(
    val topSellingProducts: List<ProductSalesData> = emptyList(),
    val lowRotationProducts: List<ProductRotationData> = emptyList(),
    val categoryAnalytics: List<CategorySalesData> = emptyList()
)

data class ProductSalesData(
    val productName: String,
    val unitsSold: Int,
    val revenue: Double,
    val category: String
)

data class CategorySalesData(
    val categoryName: String,
    val totalRevenue: Double,
    val totalUnits: Int,
    val productCount: Int
)

data class ProductRotationData(
    val productName: String,
    val category: String,
    val currentStock: Int,
    val salesCount: Int,
    val status: ProductRotationStatus
)

enum class ProductRotationStatus {
    NO_SALES,
    LOW_ROTATION,
    NORMAL
}

data class ClientBehaviorAnalytics(
    val topSpenders: List<ClientSalesData> = emptyList(),
    val mostFrequent: List<ClientSalesData> = emptyList()
)

data class ClientSalesData(
    val clientId: Int,
    val clientName: String,
    val totalSpent: Double,
    val purchaseCount: Int,
    val averageTicket: Double
)

data class PeriodAnalysisData(
    val chartData: List<ChartDataPoint> = emptyList(),
    val comparison: PeriodComparison = PeriodComparison(),
    val selectedPeriod: TimePeriod = TimePeriod.WEEK,
    val customDateRange: Pair<Long, Long>? = null,
    val isLoading: Boolean = false
)

data class ChartDataPoint(
    val label: String,
    val value: Double,
    val date: Long,
    val formattedDate: String
)

data class PeriodComparison(
    val currentPeriodTotal: Double = 0.0,
    val previousPeriodTotal: Double = 0.0,
    val currentPeriodCount: Int = 0,
    val previousPeriodCount: Int = 0,
    val absoluteChange: Double = 0.0,
    val percentageChange: Double = 0.0,
    val trend: TrendDirection = TrendDirection.NEUTRAL
)

enum class TimePeriod(val displayName: String) {
    DAY("Día"),
    WEEK("Semana"),
    MONTH("Mes"),
    CUSTOM("Personalizado")
}

enum class TrendDirection {
    UP, DOWN, NEUTRAL
}
