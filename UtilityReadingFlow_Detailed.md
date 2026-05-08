# Chi tiết Luồng hoạt động: Chức năng Ghi chỉ số dịch vụ (Điện, Nước)

Tài liệu này giải thích chi tiết luồng dữ liệu và các thành phần tham gia trong chức năng Ghi chỉ số dịch vụ, dựa trên mã nguồn thực tế và mô tả trong [Module2A.md](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Module2A.md) và [Module2B.md](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Module2B.md).

---

## 1. Giai đoạn 1: Hiển thị danh sách phòng & Khách thuê (Aggregator Pattern)

Giai đoạn này sử dụng **Aggregator Pattern** tại lớp BFF để thu thập dữ liệu từ ba microservice khác nhau (`Rental`, `Customer`, và `Billing`) nhằm hiển thị trạng thái nhập liệu cho người dùng.

1.  **Giao diện (Frontend):**
    *   Người dùng truy cập `/utility-readings?month=5&year=2026` trên file [utility-list.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/utility-list.html).
2.  **Client Server (BFF):**
    *   Hàm xử lý: `utilityList(Integer month, Integer year, Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L168-L245)
    *   **Hành động:**
        *   **Bước 1:** Gọi API `GET /active-contracts` của **Rental Service**. Trả về: `List<Contract>` (chứa ID hợp đồng, ID khách hàng, thông tin phòng).
        *   **Bước 2:** Trích xuất `customerIds`, gọi API `POST /batch` của **Customer Service**. Trả về: `List<Customer>` (thông tin chi tiết tên, số điện thoại khách thuê).
        *   **Bước 3:** Gọi API `GET /utility-readings/all-for-month?month={m}&year={y}` của **Billing Service**. Trả về: `List<UtilityReading>` đã nhập trong tháng.
        *   **Bước 4 (Logic gộp):** Duyệt danh sách hợp đồng, gán thông tin `Customer` tương ứng và kiểm tra xem đã có đủ chỉ số Điện (`SV001`) và Nước (`SV002`) chưa để đặt trạng thái `COMPLETED` hoặc `PENDING`.
3.  **Rental Service:**
    *   API: `GET /rentals/active-contracts` -> [RentalController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/RentalService/src/main/java/com/kttk/rentalservice/controller/RentalController.java#L26-L29)
    *   DAO: `getActiveContracts()` -> [RentalDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/RentalService/src/main/java/com/kttk/rentalservice/dao/RentalDAO.java#L25-L40)
4.  **Customer Service:**
    *   API: `POST /customers/batch` (Body: `List<String> ids`) -> [CustomerController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/controller/CustomerController.java#L41-L44)
    *   DAO: `getCustomersByIds(ids)` -> [CustomerDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/dao/CustomerDAO.java#L53-L73)
5.  **Billing Service:**
    *   API: `GET /billings/utility-readings/all-for-month` -> [BillingController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/controller/BillingController.java#L91-L97)
    *   DAO: `getAllUtilityReadingsForMonth(m, y)` -> [BillingDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/dao/BillingDAO.java#L442-L464)

---

## 2. Giai đoạn 2: Lấy dữ liệu khởi tạo Form (Old Index Retrieval)

Khi người dùng nhấn "Nhập số", hệ thống cần lấy chỉ số cũ (thường là chỉ số mới của tháng trước) để làm mốc tính toán.

1.  **Giao diện (Frontend):**
    *   Chuyển sang trang [utility-form.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/utility-form.html).
2.  **Client Server (BFF):**
    *   Hàm xử lý: `utilityForm(String contractId, Integer month, Integer year, Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L247-L321)
    *   **Hành động:**
        *   **Bước 1:** Gọi `GET /billings/utility-readings?contractId={id}&month={m}&year={y}` để lấy các bản ghi đã nhập (nếu có) để pre-fill.
        *   **Bước 2 (Lấy chỉ số cũ):** Nếu chưa có bản ghi tháng này, BFF gọi `GET /billings/utility-readings/previous?contractId={id}&serviceId={s}&month={m}&year={y}` của **Billing Service**.
3.  **Billing Service:**
    *   Hàm xử lý: `getPreviousReading` -> [BillingController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/controller/BillingController.java#L63-L72)
    *   DAO: `getPreviousMonthReading(contractId, serviceId, m, y)` -> [BillingDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/dao/BillingDAO.java#L70-L98)
    *   **Logic DAO:** Tìm bản ghi có `year * 12 + month` nhỏ nhất nhưng gần với kỳ hiện tại nhất.

---

## 3. Giai đoạn 3: Nhập, Validate và Lưu chỉ số (Upsert Flow)

1.  **Giao diện (Frontend):**
    *   Người dùng nhập `newIndex`, upload ảnh minh chứng và bấm "Lưu".
2.  **Client Server (BFF):**
    *   Hàm xử lý: `saveUtilityReading(...)` -> [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L324-L388)
    *   **Hành động:** 
        *   Lưu file ảnh vào thư mục `Client/uploads/`.
        *   Tạo đối tượng `UtilityReading` (JSON).
        *   Gửi `POST /billings/utility-readings` sang **Billing Service**.
3.  **Billing Service:**
    *   API: `POST /billings/utility-readings` -> [BillingController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/controller/BillingController.java#L74-L86)
    *   DAO: `upsertUtilityReading(reading)` -> [BillingDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/dao/BillingDAO.java#L101-L151)
    *   **Hành động tại DAO:**
        *   **Validate:** `if (reading.getNewIndex() < reading.getOldIndex())` -> Ném `IllegalArgumentException`.
        *   **Upsert:** Kiểm tra tồn tại qua `findExistingId`. 
            *   Nếu có: `UPDATE utility_readings SET ...`. 
            *   Nếu không: `INSERT INTO utility_readings ...`.
    *   **Dữ liệu trả về:** Đối tượng `UtilityReading` đã lưu (kèm ID và ngày ghi nhận `recorded_at`). Mã HTTP: `201 Created` (nếu mới) hoặc `200 OK` (nếu cập nhật).

---

## 4. Tương tác với Module 2B (Billing Dashboard & Locking)

Luồng ghi chỉ số là tiền đề cho việc tạo hóa đơn.

1.  **Dashboard (Module 2B):**
    *   BFF gọi `GET /orchestrator/dashboard` -> Orchestrator gọi Billing Service để kiểm tra chỉ số.
    *   Nếu thiếu chỉ số (chưa đủ Điện/Nước), Dashboard sẽ hiển thị Badge 🔴 **Thiếu chỉ số** và khóa nút "Tạo hóa đơn".
2.  **Khóa chỉ số (Locking):**
    *   Khi người dùng bấm "Chốt hóa đơn" tại Module 2B, Orchestrator gọi API `PUT /billings/utility-readings/{id}/lock` của **Billing Service**.
    *   DAO: `lockUtilityReading(id)` -> [BillingDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/dao/BillingDAO.java#L427-L440).
    *   **Hành động:** Set `is_locked = 1`. Sau khi khóa, các yêu cầu `POST/UPDATE` chỉ số này sẽ bị từ chối (bảo vệ tính toàn vẹn của hóa đơn đã xuất).
