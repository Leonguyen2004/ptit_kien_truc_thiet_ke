# Chi tiết Luồng hoạt động: Chức năng Ghi chỉ số dịch vụ (Điện, Nước)

Tài liệu này giải thích chi tiết luồng dữ liệu và các thành phần tham gia trong chức năng Ghi chỉ số dịch vụ, dựa trên mã nguồn thực tế và mô tả trong [Module2A.md](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Module2A.md).

---

## 1. Giai đoạn 1: Hiển thị danh sách phòng & Khách thuê (Aggregator Pattern)

Giai đoạn này sử dụng **Aggregator Pattern** để thu thập dữ liệu từ hai microservice khác nhau (`Rental` và `Customer`) và gộp lại để hiển thị cho người dùng.

1.  **Giao diện (Frontend):**
    *   Người dùng truy cập `/utility-readings` trên file [utility-list.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/utility-list.html).
2.  **Client Server (BFF):**
    *   Hàm xử lý: `utilityList(Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L104-L161)
    *   **Bước A:** Gọi API `GET /rentals/active-contracts` của **Rental Service** để lấy danh sách hợp đồng đang hoạt động.
    *   **Bước B:** Trích xuất danh sách `customerId` từ các hợp đồng nhận được.
    *   **Bước C:** Gọi API `POST /customers/batch` của **Customer Service** để lấy thông tin chi tiết của tất cả khách hàng trong danh sách ID đó.
    *   **Bước D:** Gộp (Map) thông tin khách hàng vào từng hợp đồng tương ứng và đưa vào `Model`.
3.  **Rental Service:**
    *   Hàm xử lý: `getActiveContracts()`
    *   File: [RentalController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/RentalService/src/main/java/com/kttk/rentalservice/controller/RentalController.java#L26-L29)
    *   DAO xử lý: `getActiveContracts()` trong [RentalDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/RentalService/src/main/java/com/kttk/rentalservice/dao/RentalDAO.java#L25-L40).
4.  **Customer Service:**
    *   Hàm xử lý: `getCustomersByIds(List<String> ids)`
    *   File: [CustomerController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/controller/CustomerController.java#L41-L44)
    *   DAO xử lý: `getCustomersByIds(List<String> ids)` trong [CustomerDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/dao/CustomerDAO.java#L53-L73).

---

## 2. Giai đoạn 2: Lấy dữ liệu khởi tạo Form

Khi người dùng chọn một hợp đồng để nhập chỉ số, hệ thống cần lấy chỉ số cũ (thường là chỉ số mới của tháng trước) để hiển thị.

1.  **Giao diện (Frontend):**
    *   Người dùng nhấn "Nhập số" cho một hợp đồng, chuyển đến trang [utility-form.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/utility-form.html).
2.  **Client Server (BFF):**
    *   Hàm xử lý: `utilityForm(String contractId, Integer month, Integer year, Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L164-L245)
    *   **Hành động:**
        *   Gọi API `GET /billings/utility-readings?contractId={id}&month={m}&year={y}` của **Billing Service** để kiểm tra xem tháng này đã nhập chưa.
        *   Nếu chưa có, gọi API `GET /billings/utility-readings/previous?contractId={id}&serviceId={s}&month={m}&year={y}` để lấy chỉ số cũ từ kỳ trước.
3.  **Billing Service:**
    *   Hàm xử lý: `getUtilityReadings` và `getPreviousReading`.
    *   File: [BillingController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/controller/BillingController.java#L43-L69)
    *   DAO xử lý: `getUtilityReadings` và `getPreviousMonthReading` trong [BillingDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/dao/BillingDAO.java#L30-L87).

---

## 3. Giai đoạn 3: Nhập, Validate và Lưu chỉ số (Upsert)

1.  **Giao diện (Frontend):**
    *   Người dùng nhập `Chỉ số mới` (`newIndex`), có thể đính kèm `Ảnh minh chứng` (`imageProofUrl`), và bấm "Lưu".
2.  **Client Server (BFF):**
    *   Hàm xử lý: `submitUtilityReadings(...)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L247-L289)
    *   **Hành động:** Đóng gói dữ liệu thành đối tượng `UtilityReading` và gọi API `POST /billings/utility-readings` của **Billing Service**.
3.  **Billing Service:**
    *   Hàm xử lý: `saveUtilityReading(UtilityReading reading)`
    *   File: [BillingController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/controller/BillingController.java#L71-L84)
4.  **Lớp Truy cập Dữ liệu (DAO):**
    *   Hàm xử lý: `upsertUtilityReading(UtilityReading reading)`
    *   File: [BillingDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/BillingService/src/main/java/com/kttk/billingservice/dao/BillingDAO.java#L101-L151)
    *   **Hành động:**
        *   **Validate:** Kiểm tra `newIndex >= oldIndex`. Nếu không thỏa mãn, ném ra `IllegalArgumentException`.
        *   **Kiểm tra tồn tại:** Gọi `findExistingId` để xem bản ghi cho Hợp đồng - Dịch vụ - Tháng - Năm này đã tồn tại chưa.
        *   **Upsert:**
            *   Nếu **đã có**: Thực thi lệnh `UPDATE` để cập nhật chỉ số mới và ảnh minh chứng.
            *   Nếu **chưa có**: Thực thi lệnh `INSERT` để tạo bản ghi mới.
        *   **Audit:** Tự động gán `recordedAt = now()` để ghi lại thời điểm thực hiện.
5.  **Kết quả:** Trả về mã `201 Created` nếu thêm mới thành công hoặc `200 OK` nếu cập nhật thành công. Client Server sau đó điều hướng người dùng quay lại trang danh sách.
