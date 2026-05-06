## Chức năng 2B — Quản lý & Tạo hóa đơn hàng tháng (Nghiệp vụ Thực tế)

Luồng này được thiết kế theo trải nghiệm người dùng (UX-first). **MonthlyBillingOrchestrator** và **BFF (Backend For Frontend)** sẽ đóng vai trò điều phối, gom dữ liệu để giao diện luôn hiển thị trạng thái real-time.

### Giai đoạn 1: Bảng điều khiển Hóa đơn (Dashboard & Chọn Kỳ Thu Tiền)

Ngay khi vào màn hình, người dùng sẽ tương tác với bộ lọc Tháng/Năm và nhìn thấy bức tranh tổng thể.

1. **Giao diện:** Hiển thị bộ lọc "Chọn Tháng/Năm" (mặc định là tháng hiện tại) và danh sách các phòng đang cho thuê.
2. **Logic BFF:** Khi người dùng đổi Tháng/Năm, Frontend gọi `GET /billings/dashboard?month={m}&year={y}`.
   - BFF gọi **RentalService** lấy danh sách phòng đang active.
   - BFF gọi **BillingService** truy vấn bảng `Invoice` xem phòng nào đã có hóa đơn trong tháng đó.
   - BFF truy vấn bảng `UtilityReading` xem phòng nào đã chốt số điện/nước.
3. **Hiển thị danh sách:** Mỗi phòng sẽ đi kèm một Badge trạng thái bên cạnh:
   - 🔴 **Thiếu chỉ số:** Chưa chốt số điện/nước (Không thể click tạo hóa đơn).
   - 🔵 **Chưa có hóa đơn:** Đủ điều kiện, chờ tạo.
   - 🟢 **Đã có hóa đơn:** Hóa đơn đã lưu trong DB (kèm trạng thái Đã thu / Chưa thu tiền).

### Giai đoạn 2: Bấm vào phòng & Xem trước Hóa đơn (Auto-Preview)

Người dùng click vào 1 phòng bất kỳ từ danh sách trên để xem chi tiết. Hệ thống rẽ nhánh dựa vào trạng thái:

**Trường hợp A: Phòng "Chưa có hóa đơn" (Đang tạo mới)**

1. Frontend tự động gọi `POST /billings/preview` (Body: `{contractId, month, year}`).
2. **Orchestrator gom dữ liệu (Tính toán On-the-fly, Chưa lưu DB):**
   - Lấy `priceSnapshot` (Tiền phòng).
   - Lấy dịch vụ cố định (`FIXED`).
   - Lấy chỉ số điện/nước (`METERED`) và tính tiền.
3. **Hiển thị:** Giao diện hiển thị Bản Nháp (Draft) cực kỳ chi tiết. Tại đây, chủ nhà có quyền bấm thêm các khoản "Phụ phí"(khoản này tạo thành 1 InvoiceDetail với type là SURCHARGE).

**Trường hợp B: Phòng "Đã có hóa đơn"**

1. Frontend gọi `GET /billings/invoices/{invoiceId}`.
2. **Hiển thị:** Giao diện hiển thị Hóa đơn đã chốt (Read-only), ẩn nút "Chốt hóa đơn", chỉ hiện nút "In PDF" và "Cập nhật thanh toán".

### Giai đoạn 3: Chốt Hóa đơn & Lưu DB (Commit)

Khi chủ nhà đang ở màn hình Bản Nháp (Trường hợp A) và đồng ý với các con số, họ bấm nút **`[Chốt & Xuất Hóa Đơn]`**.

1. Frontend gửi `POST /billings/generate` kèm toàn bộ dữ liệu của bản nháp (bao gồm các phụ phí tự nhập) lên **Orchestrator**.
2. **Orchestrator xử lý:**
   - Validate lại data.
   - Gọi **BillingService** lưu `Invoice` và các `InvoiceDetail` vào Database với status `UNPAID`.
   - Khóa bản ghi `UtilityReading` của tháng đó để không cho sửa điện nước nữa.
3. Trả về kết quả `SUCCESS` kèm `invoiceId` mới tạo.

### Giai đoạn 4: Hậu kỳ - Hiển thị Nút In PDF

Ngay sau khi API chốt thành công, màn hình Frontend tự động chuyển sang trạng thái "Đã chốt".

1. **Nút hành động chính:** Hiển thị nút **`[🖨️ In Hóa Đơn ra PDF]`** to và rõ ràng.
2. **Chức năng In:** Khi bấm, Frontend render một template HTML chuẩn hóa đơn (có Logo, có Mã QR chuyển khoản VietQR, có bảng kê chi tiết) và gọi hàm in của trình duyệt (hoặc thư viện export PDF) để chủ nhà lưu file hoặc in ra giấy.
