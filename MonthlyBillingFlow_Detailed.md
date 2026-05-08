# Chi tiết Luồng hoạt động: Chức năng Quản lý & Tạo hóa đơn hàng tháng (Module 2B)

Tài liệu này giải thích chi tiết luồng dữ liệu, các thành phần tham gia và các bước gọi hàm trong chức năng Quản lý & Tạo hóa đơn hàng tháng, dựa trên mã nguồn thực tế và mô tả trong [Module2B.md](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Module2B.md).

***

## 1. Giai đoạn 1: Bảng điều khiển Hóa đơn (Dashboard Flow)

Giai đoạn này sử dụng **Orchestrator** để tổng hợp dữ liệu từ nhiều service nhằm xác định trạng thái sẵn sàng của từng phòng trong một kỳ thanh toán.

1. **Giao diện (Frontend):**
   - Người dùng truy cập trang Dashboard hóa đơn tại file [billing-dashboard.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/billing-dashboard.html).
   - Người dùng chọn **Tháng/Năm** (mặc định là tháng hiện tại).
2. **Client Server (BFF):**
   - Hàm xử lý: `dashboard(Integer month, Integer year, Model model)`
   - File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L416-L439)
   - **Hành động:** Gọi API `GET /orchestrator/dashboard?month={m}&year={y}` của **Monthly Billing Orchestrator**.
3. **Monthly Billing Orchestrator:**
   - Hàm xử lý: `getDashboard(int month, int year)`
   - File: [OrchestratorService.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/MonthlyBillingOrchestrator/src/main/java/com/kttk/monthlybillingorchestrator/OrchestratorService.java#L47-L101)
   - **Quy trình điều phối chi tiết:**
     - **Bước 1: Lấy danh sách Hợp đồng (Contracts)**
       - Gọi hàm: `getActiveContracts()`
       - API: `GET /rentals/active-contracts` của **Rental Service**.
       - Dữ liệu nhận được: `List<Contract>` (Mỗi bản ghi chứa: `id`, `room` {`name`}, `customer` {`name`}, `priceSnapshot`).
     - **Bước 2: Lấy danh sách Hóa đơn đã có (Invoices)**
       - Gọi hàm: `getInvoicesForMonth(month, year)`
       - API: `GET /billings/invoices?month={m}&year={y}` của **Billing Service**.
       - Dữ liệu nhận được: `List<Invoice>` (Chứa thông tin các hóa đơn đã được tạo và lưu trong DB cho kỳ này).
     - **Bước 3: Lấy danh sách Chỉ số dịch vụ (Utility Readings)**
       - Gọi hàm: `getAllUtilityReadingsForMonth(month, year)`
       - API: `GET /billings/utility-readings/all-for-month?month={m}&year={y}` của **Billing Service**.
       - Dữ liệu nhận được: `List<UtilityReading>` (Chứa toàn bộ các bản ghi chỉ số điện/nước đã nhập trong tháng).
     - **Bước 4: Logic phân loại trạng thái (Classification Logic):**
       - Hệ thống khởi tạo 2 Map để tra cứu nhanh:
         - `invoiceMap`: Map từ `contractId` sang đối tượng `Invoice`.
         - `readingCountByContract`: Map từ `contractId` sang **số lượng** chỉ số đã nhập (Điện + Nước).
       - **Thuật toán duyệt:** Duyệt qua từng `Contract` trong danh sách ở Bước 1:
         1. **Nếu** **`invoiceMap`** **chứa** **`contractId`:**
            - Trạng thái: `HAS_INVOICE` (Badge 🟢).
            - Gán Invoice thực từ DB vào kết quả để hiển thị thông tin thanh toán.
         2. **Nếu KHÔNG có hóa đơn:**
            - Kiểm tra `readingCount`:
              - **Nếu** **`count < 2`:** (Nghĩa là chưa nhập đủ cả Điện và Nước).
                - Trạng thái: `MISSING_READING` (Badge 🔴).
              - **Nếu** **`count >= 2`:** (Đã đủ chỉ số cơ bản).
                - Trạng thái: `NO_INVOICE` (Badge 🔵).
4. **Dữ liệu trả về (Response Data):**
   - Danh sách `List<Invoice>` tổng hợp. Trong đó, mỗi `Invoice` mang một thuộc tính mở rộng `billingStatus` dùng để render giao diện.
   - Ví dụ 1 dòng dữ liệu:
     ```json
     {
       "contract": { "id": "CT001", "room": { "name": "Phòng 101" }, "customer": { "name": "Nguyễn Văn A" } },
       "month": 5, "year": 2026,
       "billingStatus": "NO_INVOICE" // Trạng thái dùng để hiển thị nút/badge
     }
     ```
5. **Kết quả:** BFF nhận danh sách này, đưa vào `Model` và hiển thị lên Dashboard. Nút "Tạo hóa đơn" chỉ được kích hoạt nếu `billingStatus == 'NO_INVOICE'`.

***

## 2. Giai đoạn 2: Xem trước Hóa đơn (Auto-Preview Flow)

Khi người dùng nhấn vào một phòng có trạng thái "Chưa có hóa đơn", hệ thống sẽ tính toán bản nháp "on-the-fly" mà không lưu vào Database.

1.  **Giao diện (Frontend):**
    *   Frontend gọi router `/billings/preview/{contractId}?month={m}&year={y}`.
2.  **Client Server (BFF):**
    *   Hàm xử lý: `preview(String contractId, int month, int year, Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L442-L475)
    *   **Hành động:** Đóng gói `contractId, month, year` vào một Map và gửi yêu cầu `POST /orchestrator/preview` đến Orchestrator.
3.  **Monthly Billing Orchestrator:**
    *   Hàm xử lý: `preview(String contractId, int month, int year)`
    *   File: [OrchestratorService.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/MonthlyBillingOrchestrator/src/main/java/com/kttk/monthlybillingorchestrator/OrchestratorService.java#L114-L200)
    *   **Quy trình tính toán chi tiết (Logic tính toán):**
        *   **Bước 1: Lấy thông tin Hợp đồng gốc**
            *   Gọi hàm: `getContractById(contractId)`
            *   Mục đích: Lấy `priceSnapshot` (giá thuê phòng đã chốt khi ký HĐ) và thông tin Phòng/Khách hàng.
        *   **Bước 2: Tạo dòng Tiền phòng (ROOM_RENT)**
            *   Tạo `InvoiceDetail` mới.
            *   Description: "Tiền phòng [Tên phòng]".
            *   Đơn giá & Thành tiền: Lấy từ `priceSnapshot` của hợp đồng.
        *   **Bước 3: Xử lý Dịch vụ cố định (FIXED Services)**
            *   Gọi hàm: `getAllServicesByContractId(contractId)` để lấy danh sách dịch vụ đi kèm hợp đồng.
            *   Lọc các dịch vụ có `ServiceType.FIXED` (ví dụ: Phí vệ sinh, Internet cố định).
            *   Tạo `InvoiceDetail` cho mỗi dịch vụ: `Amount = Quantity * UnitPrice`.
        *   **Bước 4: Xử lý Dịch vụ đo đếm (METERED Services - Điện/Nước)**
            *   Lọc các dịch vụ có `ServiceType.METERED`.
            *   Gọi hàm: `getUtilityReadings(contractId, month, year)` để lấy chỉ số đã nhập.
            *   **Logic tính toán:**
                *   `Consumed = newIndex - oldIndex`.
                *   `Amount = Consumed * UnitPrice`.
                *   Cập nhật Description kèm chỉ số: "[Tên dịch vụ] (Chỉ số cũ -> Chỉ số mới)".
        *   **Bước 5: Tổng hợp và Tính tổng (Total Calculation)**
            *   Gán danh sách chi tiết vào `draft.listInvoiceDetail`.
            *   Gọi hàm: `draft.recalcTotal()` để cộng dồn tất cả các dòng `Amount`.
4.  **Dữ liệu trả về (Response Data):**
    *   Một đối tượng `Invoice` tạm thời (Draft).
    *   Cấu trúc JSON ví dụ:
        ```json
        {
          "contract": { "id": "CT001" },
          "month": 5, "year": 2026,
          "total": 3550000,
          "listInvoiceDetail": [
            { "type": "ROOM_RENT", "amount": 3000000, "contractService": { "service": { "name": "Tiền phòng 101" } } },
            { "type": "ROOM_SERVICE", "quantity": 1, "unitPrice": 50000, "amount": 50000, "contractService": { "service": { "name": "Internet" } } },
            { "type": "ROOM_SERVICE", "quantity": 100, "unitPrice": 3500, "amount": 350000, "contractService": { "service": { "name": "Điện (1200 -> 1300 kWh)" } } }
          ]
        }
        ```
5.  **Kết quả:** BFF nhận bản nháp này và render lên trang [billing-preview.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/billing-preview.html). Tại đây, người dùng có thể kiểm tra lại các con số hoặc nhập thêm ghi chú trước khi chốt.

***

## 3. Giai đoạn 3: Chốt Hóa đơn & Lưu DB (Commit Flow)

Khi người dùng nhấn nút "Chốt & Xuất Hóa Đơn", dữ liệu sẽ được lưu chính thức vào cơ sở dữ liệu.

1. **Giao diện (Frontend):**
   - Gửi toàn bộ thông tin bản nháp (bao gồm cả các phụ phí tự nhập) lên BFF qua `POST /billings/generate`.
2. **Client Server (BFF):**
   - Hàm xử lý: `generate(...)`
   - File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L527-L596)
   - **Hành động:** Đóng gói dữ liệu thành đối tượng `Invoice` và gọi `POST /orchestrator/generate`.
3. **Monthly Billing Orchestrator:**
   - Hàm xử lý: `generate(Invoice req)`
   - File: [OrchestratorService.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/MonthlyBillingOrchestrator/src/main/java/com/kttk/monthlybillingorchestrator/OrchestratorService.java#L210-L260)
   - **Quy trình Commit:**
     - **Bước 1:** Gọi **Billing Service** `POST /invoices` để lưu thông tin hóa đơn và các dòng chi tiết vào DB (Trạng thái mặc định: `UNPAID`).
     - **Bước 2:** Gọi **Billing Service** `PUT /utility-readings/{id}/lock` để khóa các bản ghi chỉ số điện nước của tháng đó, ngăn chặn việc chỉnh sửa sau khi đã ra hóa đơn.
4. **Kết quả:** Trả về `invoiceId` mới tạo. BFF thực hiện redirect sang trang hiển thị hóa đơn cuối cùng.

***

## 4. Giai đoạn 4: Hiển thị & In ấn (View & Print Flow)

1. **Giao diện (Frontend):**
   - Hiển thị hóa đơn tại [billing-invoice.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/billing-invoice.html).
2. **Client Server (BFF):**
   - Hàm xử lý: `viewInvoice(String invoiceId, ...)`
   - File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L478-L524)
   - **Hành động:** Gọi API `GET /billings/invoices/{invoiceId}` của **Billing Service** để lấy dữ liệu hóa đơn đã chốt.
3. **Dữ liệu API trả về (Dạng JSON):**
   ```json
   {
     "id": "INV-2026-05-001",
     "month": 5,
     "year": 2026,
     "total": 3500000,
     "status": "UNPAID",
     "listInvoiceDetail": [
       { "type": "ROOM_RENT", "amount": 3000000, "contractService": { "service": { "name": "Tiền phòng P101" } } },
       { "type": "ROOM_SERVICE", "amount": 150000, "contractService": { "service": { "name": "Điện (100 -> 150 kWh)" } } }
     ]
   }
   ```
4. **In ấn:** Frontend sử dụng lệnh `window.print()` hoặc thư viện PDF để xuất hóa đơn dựa trên template HTML đã có đầy đủ thông tin.

***

## 5. Giải thích chi tiết mã nguồn hàm `preview()` (OrchestratorService)

Dưới đây là giải thích từng dòng code của hàm `preview()` trong file [OrchestratorService.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/MonthlyBillingOrchestrator/src/main/java/com/kttk/monthlybillingorchestrator/OrchestratorService.java#L114-L205):

| Dòng code | Giải thích chi tiết |
| :--- | :--- |
| `Invoice draft = new Invoice();` | Khởi tạo đối tượng `Invoice` trống để làm bản nháp. |
| `Contract contractRef = new Contract();` | Tạo một tham chiếu `Contract` tạm thời để gán vào hóa đơn. |
| `draft.setMonth(month);` | Thiết lập tháng cho bản nháp hóa đơn. |
| `List<InvoiceDetail> details = new ArrayList<>();` | Khởi tạo danh sách các dòng chi tiết hóa đơn (tiền phòng, điện, nước...). |
| `Contract contract = getContractById(contractId);` | Gọi API sang **Rental Service** để lấy thông tin đầy đủ của hợp đồng (bao gồm giá thuê gốc). |
| `if (contract == null) { throw ... }` | Kiểm tra an toàn: Nếu không thấy hợp đồng thì dừng lại và báo lỗi. |
| `InvoiceDetail roomRent = new InvoiceDetail();` | Tạo dòng chi tiết đầu tiên: **Tiền thuê phòng**. |
| `roomSvc.setName("Tiền phòng " + ...);` | Gán tên dịch vụ kèm tên phòng thực tế (ví dụ: "Tiền phòng 101"). |
| `roomRent.setUnitPrice(contract.getPriceSnapshot());` | Lấy giá thuê đã chốt tại thời điểm ký hợp đồng (`priceSnapshot`) làm đơn giá. |
| `roomRent.setType(InvoiceDetailType.ROOM_RENT);` | Đánh dấu loại dòng này là tiền thuê phòng (khác với tiền dịch vụ). |
| `List<ContractService> contractServices = ...;` | Lấy danh sách tất cả dịch vụ (điện, nước, internet...) gắn với hợp đồng này. |
| `fixedServices = contractServices.stream().filter(...);` | Lọc ra các dịch vụ có đơn giá cố định hàng tháng (`FIXED`). |
| `for (ContractService cs : fixedServices) { ... }` | Duyệt qua từng dịch vụ cố định để tạo các dòng chi tiết tương ứng. |
| `d.setAmount(qty * cs.getUnitPrice());` | Tính thành tiền cho dịch vụ cố định (thường `qty` mặc định là 1). |
| `meteredServices = contractServices.stream().filter(...);` | Lọc ra các dịch vụ tính theo chỉ số tiêu thụ (`METERED` - Điện, Nước). |
| `readings = getUtilityReadings(...);` | Lấy các bản ghi chỉ số điện/nước đã nhập của tháng này từ **Billing Service**. |
| `readingMap = readings.stream().collect(...);` | Chuyển danh sách chỉ số thành `Map` để tra cứu nhanh theo `serviceId`. |
| `double consumed = reading.getNewIndex() - ...;` | **Logic quan trọng:** Tính lượng tiêu thụ = Chỉ số mới - Chỉ số cũ. |
| `svcWithDesc.setName(cs.getService().getName() + ...);` | Tự động tạo mô tả chi tiết kèm chỉ số (Ví dụ: "Điện (100 -> 150 kWh)"). |
| `d.setUtilityReading(reading);` | Gán tham chiếu chỉ số vào dòng chi tiết (dùng để khóa chỉ số sau khi chốt). |
| `draft.setListInvoiceDetail(details);` | Đưa toàn bộ các dòng đã tạo vào đối tượng hóa đơn nháp. |
| `draft.recalcTotal();` | Gọi hàm tính toán lại tổng cộng tiền của tất cả các dòng chi tiết. |
***

## 6. Giải thích chi tiết mã nguồn hàm `generate()` (OrchestratorService)

Dưới đây là giải thích từng dòng code của hàm `generate()` trong file [OrchestratorService.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/MonthlyBillingOrchestrator/src/main/java/com/kttk/monthlybillingorchestrator/OrchestratorService.java#L210-L260):

| Dòng code | Giải thích chi tiết |
| :--- | :--- |
| `if (req.getContract() == null \|\| ...)` | Kiểm tra tính hợp lệ của dữ liệu đầu vào: phải có Hợp đồng và danh sách chi tiết hóa đơn. |
| `Invoice invoice = new Invoice();` | Khởi tạo đối tượng `Invoice` chính thức để chuẩn bị gửi sang **Billing Service**. |
| `invoice.setCreatedDate(LocalDate.now());` | Ghi nhận ngày tạo hóa đơn là ngày hiện tại. |
| `invoice.setStatus(InvoiceStatus.UNPAID);` | Mặc định trạng thái hóa đơn mới tạo là **Chưa thanh toán** (`UNPAID`). |
| `invoice.setNote(req.getNote() != null ? ...);` | Lưu lại ghi chú của chủ nhà (nếu có). |
| `for (InvoiceDetail d : req.getListInvoiceDetail()) { ... }` | Duyệt qua danh sách chi tiết hóa đơn (từ bản nháp gửi lên). |
| `detail.setQuantity(d.getQuantity());` | Gán số lượng tiêu thụ (số kWh điện, khối nước, hoặc 1 đối với phí cố định). |
| `detail.setUnitPrice(d.getUnitPrice());` | Gán đơn giá của dịch vụ tại thời điểm chốt. |
| `detail.setAmount(d.getAmount());` | Gán thành tiền của dòng chi tiết đó. |
| `detail.setUtilityReading(d.getUtilityReading());` | **Quan trọng:** Gán tham chiếu đến bản ghi chỉ số điện/nước để lưu vết. |
| `HttpEntity<Invoice> entity = new HttpEntity<>(invoice, headers);` | Đóng gói đối tượng hóa đơn vào request body kèm header JSON. |
| `restTemplate.exchange(billingUrl + "/invoices", ...)` | **Gọi API:** Gửi yêu cầu lưu hóa đơn sang **Billing Service**. |
| `Invoice saved = resp.getBody();` | Nhận kết quả phản hồi chứa đối tượng hóa đơn đã được cấp ID từ Database. |
| `if (saved == null \|\| saved.getId() == null) { throw ... }` | Kiểm tra nếu lưu thất bại hoặc không nhận được ID thì báo lỗi hệ thống. |
| `readings = getUtilityReadings(...);` | Lấy lại danh sách chỉ số điện/nước của kỳ này để chuẩn bị khóa. |
| `for (UtilityReading ur : readings) { ... }` | Duyệt qua từng bản ghi chỉ số đã dùng để tính hóa đơn. |
| `restTemplate.put(billingUrl + "/utility-readings/" + ur.getId() + "/lock", null);` | **Gọi API:** Yêu cầu **Billing Service** khóa bản ghi chỉ số (set `is_locked = 1`). |
***

## 7. Giải thích logic "Thêm Phụ phí" và "Ghi chú"

Logic này cho phép chủ nhà linh hoạt thêm các khoản phí phát sinh ngoài hợp đồng (như phí gửi xe tháng đầu, phí vệ sinh đột xuất) và để lại lời nhắn cho khách thuê.

### 7.1. Tại Frontend (Giao diện)
*   **Vị trí:** File [billing-preview.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/billing-preview.html#L112-L135).
*   **Hoạt động của nút "+ Thêm":**
    *   Khi nhấn, hàm JavaScript `addSurcharge()` được gọi.
    *   Hàm này lấy giá trị từ ô "Mô tả" và "Số tiền", sau đó chèn thêm một dòng `<tr>` vào bảng hóa đơn hiện tại.
    *   **Cơ chế truyền dữ liệu:** Dòng mới được thêm chứa các thẻ `<input type="hidden">` với `name="type"` có giá trị là `SURCHARGE`. Điều này giúp Backend phân biệt được đâu là phụ phí tự nhập.
    *   Hàm `recalcTotal()` được gọi để cập nhật ngay lập tức tổng tiền hiển thị trên màn hình.
*   **Hoạt động của ô "Ghi chú":**
    *   Được đặt trong thẻ `<input name="note">`. Giá trị này sẽ được gửi kèm trong form khi nhấn "Chốt hóa đơn".

### 7.2. Tại Client Server (BFF)
*   **Vị trí:** Hàm `generate()` trong [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L527-L596).
*   **Hoạt động:**
    *   BFF nhận các mảng dữ liệu (`desc`, `qty`, `price`, `type`) từ Form.
    *   Nó duyệt qua các mảng này, nếu gặp `type` là `SURCHARGE`, nó vẫn tạo đối tượng `InvoiceDetail` như bình thường nhưng gán loại tương ứng.
    *   Trường `note` cũng được lấy từ request và gán vào đối tượng `Invoice`.

### 7.3. Tại Orchestrator & Database
*   **Vị trí:** Hàm `generate()` trong [OrchestratorService.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/MonthlyBillingOrchestrator/src/main/java/com/kttk/monthlybillingorchestrator/OrchestratorService.java#L210-L260).
*   **Hoạt động:**
    *   Orchestrator nhận đối tượng `Invoice` từ BFF (đã bao gồm các phụ phí và ghi chú).
    *   Nó chuyển tiếp toàn bộ dữ liệu này sang **Billing Service** để lưu vào Database.
    *   Các phụ phí này sẽ tồn tại trong bảng `invoice_details` với cột `type = 'SURCHARGE'`, giúp hệ thống phân tách được doanh thu từ dịch vụ cố định và phụ phí phát sinh.

