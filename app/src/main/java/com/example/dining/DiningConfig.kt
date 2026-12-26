package com.example.dining

enum class TableShape {
    ROUND,
    RECT
}

data class TableConfig(
    val id: String,
    val label: String,
    val area: String,
    val seats: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val shape: TableShape,
    val tableCode: String
)

data class RoomFixture(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class RoomLayoutConfig(
    val viewBoxWidth: Float,
    val viewBoxHeight: Float,
    val fixtures: List<RoomFixture>
)

object DiningFlags {
    const val STAFF_PIN_ENABLED = false
    const val STAFF_PIN = "4821"
    const val TABLE_CODE_REQUIRED = false
    const val ORDER_COOLDOWN_SECONDS = 15
    const val MAX_NEW_ORDERS_PER_TABLE = 3
    const val HIGHLIGHT_DURATION_MS = 10_000L
    const val CLOCK_TICK_MS = 30_000L
}

object OrderLimits {
    const val MIN_ITEM_QTY = 1
    const val MAX_ITEM_QTY = 20
    const val MAX_TOTAL_UNITS = 25
    const val MAX_ORDER_AMOUNT_INR = 25_000
    const val MAX_GUEST_NAME_LEN = 40
    const val MAX_ITEM_NOTE_LEN = 120
    const val MAX_ORDER_NOTE_LEN = 200
    const val MIN_MENU_PRICE_INR = 1
    const val MAX_MENU_PRICE_INR = 9_999
}

object DiningTables {
    val TABLES: List<TableConfig> = listOf(
        TableConfig(
            id = "table-1",
            label = "Table 1",
            area = "Window",
            seats = 2,
            x = 165f,
            y = 175f,
            width = 112f,
            height = 112f,
            shape = TableShape.ROUND,
            tableCode = "1111"
        ),
        TableConfig(
            id = "table-2",
            label = "Table 2",
            area = "Family",
            seats = 4,
            x = 425f,
            y = 180f,
            width = 154f,
            height = 98f,
            shape = TableShape.RECT,
            tableCode = "2222"
        ),
        TableConfig(
            id = "table-3",
            label = "Table 3",
            area = "Banquet",
            seats = 6,
            x = 310f,
            y = 365f,
            width = 214f,
            height = 102f,
            shape = TableShape.RECT,
            tableCode = "3333"
        ),
        TableConfig(
            id = "table-4",
            label = "Table 4",
            area = "Terrace",
            seats = 4,
            x = 685f,
            y = 265f,
            width = 132f,
            height = 132f,
            shape = TableShape.ROUND,
            tableCode = "4444"
        )
    )

    val ROOM_LAYOUT = RoomLayoutConfig(
        viewBoxWidth = 840f,
        viewBoxHeight = 490f,
        fixtures = listOf(
            RoomFixture(
                id = "entrance",
                label = "Entrance",
                x = 28f,
                y = 416f,
                width = 148f,
                height = 46f
            ),
            RoomFixture(
                id = "kitchen",
                label = "Kitchen Pass",
                x = 310f,
                y = 24f,
                width = 250f,
                height = 48f
            )
        )
    )
}
