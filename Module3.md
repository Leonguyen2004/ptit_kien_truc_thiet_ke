### Chức năng 3 — Thống kê doanh thu theo khách hàng

Luồng này áp dụng **Decorator Pattern** để làm giàu dữ liệu qua 3 tầng (BFF/Orchestrator không lưu DB).

1. Người dùng yêu cầu thống kê. BFF → `StatisticOrchestrator` với `{startDate, endDate}`.
2. Orchestrator → GET `/billings/revenue-summary` → `BillingService`.
    - Nhận `List<{contractId, totalRevenue, totalInvoicesPaid}>` (chỉ tính hóa đơn PAID).
    - *(Lưu ý: BillingService thực hiện gom nhóm SQL `GROUP BY contractId` ở bước này).*
3. Orchestrator trích xuất tập `contractId`, gọi POST `/rentals/contracts/batch-customers` → `RentalService`.
    - Nhận Map mapping: `contractId -> customerId`.
4. Orchestrator trích xuất tập `customerId` (đã xóa trùng lặp), gọi POST `/customers/batch` → `CustomerService`.
    - Nhận `List<Customer>`.
5. **Gom nhóm và khởi tạo Object (OOP):**
    - Do 1 khách hàng có thể có nhiều `contractId`, Orchestrator thực hiện gom nhóm (Sum `totalRevenue`, Sum `totalInvoicesPaid`) theo `customerId`.
    - Với mỗi `customerId` đã gom nhóm:
        - Khởi tạo đối tượng `CustomerStat` (extends `CustomerDecorator`).
        - Inject instance của `Customer` vào.
        - Gán `totalRevenue` và `totalInvoicesPaid`.
6. Orchestrator sắp xếp `List<CustomerStat>` theo `totalRevenue` giảm dần và trả về BFF.