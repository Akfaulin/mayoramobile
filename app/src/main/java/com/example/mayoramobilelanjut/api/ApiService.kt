package com.example.mayoramobilelanjut.api

import com.example.mayoramobilelanjut.model.*
import retrofit2.Call
import retrofit2.http.*

interface ApiService {
    @POST("login")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    @GET("courier/dashboard")
    fun getDashboard(): Call<CourierDashboardResponse>

    @GET("courier/tasks")
    fun getTasks(
        @Query("filter") filter: String?,
        @Query("search") search: String?,
        @Query("per_page") perPage: Int = 100
    ): Call<TaskResponse>

    @GET("courier/tasks/{id}")
    fun getTaskDetail(@Path("id") id: Long): Call<Order>

    @POST("courier/tasks/pickup-selected")
    fun pickupSelectedTasks(@Body request: BulkPickupRequest): Call<ApiResponse>

    @POST("courier/tasks/pod-selected")
    fun submitBulkPod(@Body request: BulkPodRequest): Call<ApiResponse>

    @POST("courier/tasks/{id}/pickup")
    fun pickupTask(
        @Path("id") id: Long,
        @Body request: PickupRequest
    ): Call<ApiResponse>

    @POST("courier/tasks/{id}/start")
    fun startDelivery(@Path("id") id: Long): Call<ApiResponse>

    @POST("courier/tasks/{id}/pod")
    fun submitPod(
        @Path("id") id: Long,
        @Body request: PodRequest
    ): Call<ApiResponse>

    @POST("courier/tasks/{id}/issue")
    fun reportIssue(
        @Path("id") id: Long,
        @Body request: IssueRequest
    ): Call<ApiResponse>

    @GET("courier/fleets")
    fun getFleets(): Call<List<Fleet>>

    @GET("courier/reports")
    fun getCourierReport(
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int? = 1
    ): Call<CourierReportResponse>

    @GET("mobile/products")
    fun getProducts(): Call<List<Product>>

    @POST("orders")
    fun createOrder(@Body order: Order): Call<ApiResponse>

    @GET("orders")
    fun getOrders(): Call<List<Order>>

    // ==================== AUTH ====================
    @POST("register")
    fun registerReseller(@Body body: Map<String, String>): Call<LoginResponse>

    // ==================== RESELLER & PAYMENT ====================
    @GET("discount-tiers")
    fun getDiscountTiers(): Call<List<DiscountTier>>

    @POST("calculations")
    fun storeCalculation(@Body request: CalculationStoreRequest): Call<PaymentActionResponse>

    @GET("reseller/orders")
    fun getResellerOrders(): Call<TaskResponse>

    @POST("orders/{id}/payment/simulate")
    fun simulateOrderPayment(@Path("id") id: Long): Call<PaymentActionResponse>

    // ==================== WAREHOUSE ====================
    @GET("warehouse/stock")
    fun getWarehouseStock(
        @Query("stock_status") stockStatus: String? = null,
        @Query("search") search: String? = null,
        @Query("per_page") perPage: Int = 50
    ): Call<WarehouseStockResponse>

    @POST("warehouse/stock/{id}/adjust")
    fun adjustWarehouseStock(
        @Path("id") id: Long,
        @Body request: StockAdjustRequest
    ): Call<ApiResponse>

    @GET("warehouse/picking")
    fun getWarehousePicking(
        @Query("filter") filter: String? = "all",
        @Query("search") search: String? = null,
        @Query("per_page") perPage: Int = 50
    ): Call<WarehousePickingResponse>

    @POST("warehouse/picking/{id}/pack")
    fun packOrder(@Path("id") id: Long): Call<ApiResponse>

    @POST("warehouse/picking/pack-selected")
    fun packSelectedOrders(@Body request: PackSelectedRequest): Call<ApiResponse>

    @GET("warehouse/shipping")
    fun getWarehouseShipping(
        @Query("filter") filter: String? = "all",
        @Query("search") search: String? = null,
        @Query("per_page") perPage: Int = 50
    ): Call<WarehouseShippingResponse>

    @POST("warehouse/shipping/assign-selected")
    fun assignSelectedShipments(@Body request: AssignSelectedShipmentRequest): Call<ApiResponse>

    @PUT("warehouse/shipping/{id}/ship")
    fun markOrderShipped(
        @Path("id") id: Long,
        @Body body: Map<String, String>
    ): Call<ApiResponse>

    @PUT("warehouse/shipping/{id}/deliver")
    fun markOrderDelivered(@Path("id") id: Long): Call<ApiResponse>

    @PUT("warehouse/shipping/{id}/resolve-issue")
    fun resolveShipmentIssue(
        @Path("id") id: Long,
        @Body request: ResolveIssueRequest
    ): Call<ApiResponse>

    // ==================== ADMIN ====================
    @GET("admin/overview")
    fun getAdminOverview(): Call<AdminOverviewResponse>

    @GET("admin/calculations")
    fun getAdminOrders(@Query("per_page") perPage: Int = 100): Call<TaskResponse>

    @GET("admin/resellers")
    fun getAdminResellers(@Query("search") search: String? = null): Call<ResellerPaginatedResponse>

    @PUT("admin/resellers/{id}/status")
    fun updateResellerStatus(
        @Path("id") id: Long,
        @Body request: ResellerStatusUpdateRequest
    ): Call<ApiResponse>

    @GET("admin/fleets")
    fun getAdminFleets(): Call<List<Fleet>>

    @POST("admin/fleets")
    fun storeAdminFleet(@Body request: StoreFleetRequest): Call<ApiResponse>

    @GET("admin/couriers")
    fun getAdminCouriers(): Call<List<User>>

    @POST("admin/couriers")
    fun storeAdminCourier(@Body request: StoreCourierRequest): Call<ApiResponse>

    @GET("admin/reports/couriers")
    fun getAdminCourierReports(
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("per_page") perPage: Int = 50
    ): Call<AdminCourierReportResponse>

    @POST("admin/products")
    fun storeAdminProduct(@Body product: Product): Call<ApiResponse>

    @PUT("admin/products/{id}")
    fun updateAdminProduct(@Path("id") id: Long, @Body product: Product): Call<ApiResponse>

    @DELETE("admin/products/{id}")
    fun deleteAdminProduct(@Path("id") id: Long): Call<ApiResponse>

    // ==================== FINANCE ====================
    @GET("finance/summary")
    fun getFinanceSummary(): Call<FinanceSummaryResponse>

    @POST("finance/expenses")
    fun storeFinanceExpense(@Body request: StoreExpenseRequest): Call<ApiResponse>

    // ==================== MOBILE PML INTEGRATION (FCM & AES) ====================
    @POST("mobile/fcm-token")
    fun registerFcmToken(@Body body: Map<String, String>): Call<ApiResponse>

    @GET("mobile/aes-status")
    fun getMobileAesStatus(): Call<Map<String, Any>>
}
