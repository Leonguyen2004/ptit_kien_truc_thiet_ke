## **CHỨC NĂNG 2A: GHI CHỈ SỐ DỊCH VỤ (ĐIỆN, NƯỚC)**

### Giai đoạn 1: Hiển thị danh sách phòng & Khách thuê (Aggregator Pattern)

1. Người dùng (Chủ nhà/Quản lý) vào màn hình "Nhập chỉ số".
2. **BFF** gọi `GET /rentals/active-contracts` sang **RentalService** -> Nhận `List<{contractId, roomId, roomName, customerId}>`.
3. **BFF** trích xuất tập `customerId`, gọi `POST /customers/batch` sang **CustomerService** -> Nhận `List<Customer>`.
4. **BFF** map dữ liệu và trả về Frontend danh sách hoàn chỉnh: `[Mã phòng | Tên phòng | Tên khách thuê | Mã HĐ]`.

### Giai đoạn 2: Lấy dữ liệu khởi tạo Form

1. Người dùng chọn 1 hợp đồng (phòng) để nhập chỉ số.
2. **BFF** gọi `GET /billings/utility-readings?contractId={x}&month={m}&year={y}` sang **BillingService**.
3. Trả về Frontend để fill sẵn `oldIndex`. Trường này là **Read-only** (Không cho phép sửa).

### Giai đoạn 3: Nhập, Validate và Lưu chỉ số (Upsert & Audit)

1. Người dùng nhập `newIndex`, đính kèm ảnh chụp đồng hồ (`imageProofUrl`), bấm "Lưu".
2. **BFF** -> `POST /billings/utility-readings` sang **BillingService** với payload:
   `{contractId, serviceId, month, year, oldIndex, newIndex, imageProofUrl}`
3. **BillingService Validate:**
   - Kiểm tra `newIndex >= oldIndex` (Chống nhập lùi số/âm).
   - Hỗ trợ **Upsert** (Cập nhật nếu đã có). Nếu tháng/năm này đã có bản ghi -> Thực hiện Update thay vì Insert (để sửa lỗi nhập sai).
4. Gắn thêm thông tin `recordedAt` = now
5. Lưu Database và trả về `200 OK` (nếu update) hoặc `201 Created` (nếu thêm mới).

## Các service tương tác với DB

Các service này quản lý trực tiếp Database, chịu trách nhiệm cho các thao tác CRUD cơ bản và không gọi chéo nhau.

- **1. Customer Service:**
  - **Quản lý bảng:** `Customer`
  - **API cung cấp:** Lấy danh sách khách hàng (có hỗ trợ tìm kiếm theo từ khóa), Lấy thông tin khách hàng theo ID, Lấy danh sách khách hàng theo danh sách ID (Batch), Cập nhật thông tin khách hàng.
- **2. Rental Service:**
  - **Quản lý bảng:** `BoardingHouse`, `Room`, `Contract`, `Service`, `ContractService`.
  - **API cung cấp:** Lấy danh sách hợp đồng đang Active (kèm thông tin phòng), Lấy chi tiết giá dịch vụ của 1 hợp đồng, Tra cứu `customerId` dựa trên danh sách `contractId`.
- **3. Billing Service:**
  - **Quản lý bảng:** `UtilityReading`, `Invoice`, `InvoiceDetail`.
  - **API cung cấp:** Lưu chỉ số điện/nước, Truy xuất chỉ số điện/nước theo tháng/hợp đồng, Tạo hóa đơn, Thống kê tổng doanh thu gom nhóm theo `contractId`.
