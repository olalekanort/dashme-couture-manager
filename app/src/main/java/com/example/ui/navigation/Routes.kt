package com.example.ui.navigation

object Routes {
    // Bottom Nav Roots
    const val HOME = "home"
    const val CUSTOMERS = "customers"
    const val ORDERS = "orders"
    const val FINANCE = "finance"
    const val MORE = "more"

    // Customer & Measurement Routes
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    fun customerDetail(customerId: Long) = "customer_detail/$customerId"

    const val CUSTOMER_FORM = "customer_form?customerId={customerId}"
    fun customerForm(customerId: Long = 0L) = "customer_form?customerId=$customerId"

    const val MEASUREMENTS_HUB = "measurements_hub"
    const val MEASUREMENT_FORM =
        "measurement_form?customerId={customerId}&measurementId={measurementId}&copyFromId={copyFromId}"
    fun measurementForm(
        customerId: Long = 0L,
        measurementId: Long = 0L,
        copyFromId: Long = 0L
    ) = "measurement_form?customerId=$customerId&measurementId=$measurementId&copyFromId=$copyFromId"

    // Order & Receipt Routes
    const val ORDER_DETAIL = "order_detail/{orderId}"
    fun orderDetail(orderId: Long) = "order_detail/$orderId"

    const val ORDER_FORM = "order_form?customerId={customerId}&orderId={orderId}"
    fun orderForm(customerId: Long = 0L, orderId: Long = 0L) =
        "order_form?customerId=$customerId&orderId=$orderId"

    const val RECEIPT_DETAIL = "receipt_detail/{receiptId}"
    fun receiptDetail(receiptId: Long) = "receipt_detail/$receiptId"

    // More Module Routes
    const val STAFF = "staff"
    const val INVENTORY = "inventory"
    const val APPOINTMENTS = "appointments"
    const val EXPENSES = "expenses"
    const val REPORTS = "reports"
    const val BACKUP = "backup"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}
