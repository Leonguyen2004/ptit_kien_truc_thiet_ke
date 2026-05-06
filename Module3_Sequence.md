# Module 3 - Thống kê doanh thu theo khách hàng

Sơ đồ tuần tự thể hiện quá trình xử lý thống kê doanh thu theo khách hàng (Module 3) với góc nhìn từ **Client (BFF)**. Các dịch vụ hệ thống thực hiện nghiệp vụ phức tạp được trừu tượng hóa dưới dạng hộp đen.

```mermaid
sequenceDiagram
    autonumber
    actor U as Người dùng (Browser)
    participant View as revenue-statistics.html
    participant C as ClientController (BFF)
    participant O as StatisticOrchestrator (Hộp đen)

    U->>C: Yêu cầu xem báo cáo / Lọc thời gian<br>gọi hàm revenueStatistics(startDate, endDate)
    Note right of C: Xử lý tham số thời gian đầu vào<br/>(sử dụng mặc định là tháng hiện tại nếu null)
    
    C->>O: gọi hàm getRevenueStatistics(startDate, endDate)
    Note right of O: Xử lý nghiệp vụ (hộp đen):<br/>- Tổng hợp Billing<br/>- Liên kết Rental<br/>- Try xuất Customer<br/>- Khởi tạo mảng CustomerStat (Decorator Pattern)
    O-->>C: Trả về danh sách List<CustomerStat>
    
    C->>View: Chuyển dữ liệu với Model<br>{statistics, startDate, endDate}
    View-->>U: Render giao diện thống kê doanh thu
```

---

## Chi tiết nghiệp vụ tại StatisticOrchestrator

Sơ đồ sau làm rõ bên trong "hộp đen" của Orchestrator: cách nó điều phối (orchestrate) gọi tuần tự đến các dịch vụ (Billing, Rental, Customer) thông qua các RESTful API và cách áp dụng Decorator Pattern để làm giàu (enrich) đối tượng Customer với thông tin thống kê.

```mermaid
sequenceDiagram
    autonumber
    participant C as Client (BFF)
    participant O as StatisticOrchestrator
    participant B as BillingService
    participant R as RentalService
    participant Cust as CustomerService

    C->>O: gọi hàm getRevenueStatistics(startDate, endDate)
    
    %% Bước 1: Lấy thông tin thống kê từ Billing
    Note over O, B: 1. Lấy tổng doanh thu theo Hợp đồng
    O->>B: gọi hàm getRevenueSummary(startDate, endDate)
    Note right of B: Lọc các hóa đơn ở trạng thái PAID
    B-->>O: Trả về List<Map<contractId, totalRevenue, totalInvoicesPaid>>
    
    %% Bước 2: Mapping Contract -> Customer
    Note right of O: 2. Lấy thông tin chủ hợp đồng
    O->>R: gọi hàm getBatchCustomers(contractIds)
    Note right of O: Tham số truyền vào: List<String> contractIds
    R-->>O: Trả về Map<String, String> (contractId -> customerId)
    
    %% Bước 3: Fetch Customers
    Note right of O: 3. Lấy thông tin chi tiết Khách hàng
    O->>Cust: gọi hàm getCustomersByIds(customerIds)
    Note right of O: Body: List<String> customerIds
    Cust-->>O: Trả về List<Customer>
    
    %% Bước 4 & 5: Gom nhóm & Object Instantiation
    Note right of O: 4. Gom nhóm doanh thu theo Khách hàng
    Note over O: Map từng contractId thành customerId,<br>cộng dồn doanh thu và số hóa đơn theo customerId.
    
    Note right of O: 5. Decorator Pattern
    Note over O: Với mỗi đối tượng Customer trong List<Customer>:<br/>- Khởi tạo wrapper `CustomerStat(Customer)`<br/>- `setTotalRevenue()`<br/>- `setTotalInvoicesPaid()`
    Note over O: Sắp xếp List<CustomerStat> theo doanh thu giảm dần
    
    O-->>C: Trả về kết quả List<CustomerStat>
```
