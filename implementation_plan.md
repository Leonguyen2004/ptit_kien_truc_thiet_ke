# Module 2B — Quản lý & Tạo Hóa đơn Hàng Tháng

## Mô tả

Module 2B xây dựng luồng tạo hóa đơn hàng tháng theo nghiệp vụ thực tế, gồm 4 giai đoạn:
1. **Dashboard** — Chọn Tháng/Năm → hiển thị danh sách phòng kèm badge trạng thái  
2. **Xem trước hóa đơn** — Click vào phòng → Auto-preview bản nháp (hoặc xem hóa đơn đã có)  
3. **Chốt hóa đơn** — Lưu Invoice + InvoiceDetail vào DB, khóa UtilityReading  
4. **In PDF** — Hiển thị nút In PDF với template HTML đầy đủ (Logo, QR VietQR, bảng kê)  

---

## Kiến trúc hiện tại

| Service | Port | DB |
|---------|------|----|
| Client (BFF) | 8080 | — |
| CustomerService | 8081 | customer_db |
| RentalService | 8082 | rental_db |
| BillingService | 8083 | billing_db |
| MonthlyBillingOrchestrator | (chưa có port) | — |

---

## Proposed Changes

### 1. MonthlyBillingOrchestrator (Service mới)

Service này chịu trách nhiệm **tính toán on-the-fly** (preview) và **chốt hóa đơn** (generate).  
Hiện tại chỉ có `MonthlyBillingOrchestratorApplication.java` rỗng. Cần thêm đầy đủ:

#### [MODIFY] `pom.xml`
Thêm dependencies: `spring-boot-starter-web`, model jar, để có thể làm REST API.

#### [NEW] `application.properties`
Thêm port (8084), URL các service phụ thuộc.

#### [NEW] `OrchestratorController.java`
REST controller với 3 endpoint:
- `POST /orchestrator/preview` — tính toán bản nháp hóa đơn (không lưu DB)
- `POST /orchestrator/generate` — chốt & lưu hóa đơn vào BillingService
- `GET /orchestrator/dashboard?month=&year=` — gộp trạng thái tất cả phòng

#### [NEW] `OrchestratorService.java`
Logic nghiệp vụ:
- Gọi RentalService lấy active contracts + services (FIXED + METERED)
- Gọi BillingService lấy UtilityReadings, Invoices
- Tính toán `InvoiceDetail` từng hạng mục

---

### 2. BillingService (Mở rộng)

#### [MODIFY] `BillingController.java`
Thêm các endpoint mới:
- `GET /billings/invoices?contractId=&month=&year=` — lấy hóa đơn theo tháng
- `GET /billings/invoices/{invoiceId}` — lấy chi tiết hóa đơn
- `POST /billings/invoices` — lưu Invoice + InvoiceDetail
- `PUT /billings/invoices/{invoiceId}/payment` — cập nhật trạng thái thanh toán
- `GET /billings/utility-readings/all-for-month?month=&year=` — lấy tất cả UtilityReading trong tháng (để dashboard check)
- `PUT /billings/utility-readings/{id}/lock` — khóa bản ghi UtilityReading

#### [MODIFY] `BillingDAO.java`
Thêm các phương thức:
- `getInvoicesByMonth(month, year)` 
- `getInvoiceById(invoiceId)`
- `saveInvoice(invoice)` — lưu invoice + details
- `updateInvoicePayment(invoiceId, status)`
- `getAllUtilityReadingsForMonth(month, year)`
- `lockUtilityReading(id)`

#### [MODIFY] `BillingServiceDAO.java`
Thêm DDL tạo bảng `invoices` và `invoice_details`, thêm cột `is_locked` vào `utility_readings`.

---

### 3. RentalService (Mở rộng nhỏ)

#### [MODIFY] `RentalController.java`
Thêm endpoint:
- `GET /rentals/{contractId}/all-services` — lấy tất cả ContractService (FIXED + METERED) của 1 hợp đồng
- `GET /rentals/contracts/{contractId}` — lấy chi tiết 1 contract (priceSnapshot, customer, room)

#### [MODIFY] `RentalDAO.java`
Thêm:
- `getContractById(contractId)` — lấy contract đầy đủ (priceSnapshot, room, customerId)
- `getAllServicesByContractId(contractId)` — lấy tất cả services (FIXED + METERED)

---

### 4. Client / BFF (Mở rộng)

#### [NEW] `BillingController.java` (trong Client)
Controller mới xử lý luồng hóa đơn:
- `GET /billings/dashboard` — gọi Orchestrator dashboard, render template
- `GET /billings/invoices/{invoiceId}` — xem hóa đơn đã có (Case B)
- `POST /billings/preview` — gọi Orchestrator preview (nhận JSON)
- `POST /billings/generate` — gọi Orchestrator generate (nhận JSON)
- `POST /billings/invoices/{invoiceId}/payment` — cập nhật thanh toán

#### [NEW] Templates Thymeleaf
- `billing-dashboard.html` — Dashboard + bộ lọc tháng/năm + danh sách phòng với badge
- `billing-preview.html` — Bản nháp hóa đơn (có phụ phí, nút Chốt)
- `billing-invoice.html` — Hóa đơn đã chốt (read-only, nút In PDF, nút Cập nhật thanh toán)

#### [MODIFY] `application.yml`
Thêm URL Orchestrator: `app.services.orchestrator: http://localhost:8084/orchestrator`

#### [MODIFY] `home.html`
Thêm link đến trang Dashboard Hóa đơn.

---

## Luồng dữ liệu chi tiết

### Dashboard (Giai đoạn 1)
```
Client GET /billings/dashboard?month=M&year=Y
  → Orchestrator GET /orchestrator/dashboard?month=M&year=Y
      → RentalService GET /rentals/active-contracts
      → BillingService GET /billings/invoices-by-month?month=M&year=Y (danh sách invoiceIds theo contractId)
      → BillingService GET /billings/utility-readings/all-for-month?month=M&year=Y
      → Trả về List<RoomBillingStatus> {contractId, roomName, customerName, status: MISSING_READING|NO_INVOICE|HAS_INVOICE, invoiceId?, invoiceStatus?}
  → Render billing-dashboard.html
```

### Preview (Giai đoạn 2A)
```
Client POST /billings/preview {contractId, month, year}
  → Orchestrator POST /orchestrator/preview
      → RentalService GET /rentals/contracts/{contractId} (priceSnapshot)
      → RentalService GET /rentals/{contractId}/all-services (FIXED + METERED)
      → BillingService GET /billings/utility-readings?contractId=&month=&year= (METERED readings)
      → Tính toán on-the-fly: InvoiceDraft {details: [ROOM_RENT, FIXED services, METERED services]}
      → Trả về InvoiceDraft (JSON)
  → Render billing-preview.html với bản nháp
```

### Generate (Giai đoạn 3)
```
Client POST /billings/generate {contractId, month, year, details[]}
  → Orchestrator POST /orchestrator/generate
      → Validate data
      → BillingService POST /billings/invoices (lưu Invoice + InvoiceDetail, status=UNPAID)
      → BillingService PUT /billings/utility-readings/{id}/lock (khóa các UtilityReading)
      → Trả về {invoiceId}
  → Client redirect sang /billings/invoices/{invoiceId}
```

---

## DTO mới cần tạo (trong Client)

```java
// RoomBillingStatus — dùng cho Dashboard
class RoomBillingStatus {
    String contractId, roomName, customerName;
    String status; // MISSING_READING, NO_INVOICE, HAS_INVOICE
    String invoiceId;
    String invoiceStatus; // PAID, UNPAID
}

// InvoiceDraft — dùng cho Preview/Generate
class InvoiceDraft {
    String contractId;
    int month, year;
    List<InvoiceDraftDetail> details;
    double total;
}

class InvoiceDraftDetail {
    String description;
    double quantity, unitPrice, amount;
    String type; // ROOM_RENT, ROOM_SERVICE, SURCHARGE
}
```

---

## Verification Plan

### Luồng test thủ công:
1. Truy cập `http://localhost:8080/billings/dashboard` → thấy danh sách phòng với badge
2. Click phòng "Chưa có hóa đơn" → xem bản nháp tự động tính toán
3. Thêm phụ phí → bấm "Chốt & Xuất Hóa Đơn" → redirect sang trang hóa đơn
4. Bấm "In Hóa Đơn ra PDF" → browser mở print dialog
5. Click phòng "Đã có hóa đơn" → xem hóa đơn read-only, nút "Cập nhật thanh toán"
