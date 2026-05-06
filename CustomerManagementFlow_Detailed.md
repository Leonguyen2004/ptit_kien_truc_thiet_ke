# Chi tiết Luồng hoạt động: Chức năng Quản lý thông tin khách hàng

Tài liệu này giải thích chi tiết luồng dữ liệu và các thành phần tham gia trong chức năng Quản lý thông tin khách hàng, dựa trên mã nguồn thực tế và mô tả trong [Module1.md](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Module1.md).

---

## 1. Giai đoạn 1: Hiển thị danh sách & Tìm kiếm (Read Flow)

Luồng này bắt đầu khi người quản lý truy cập vào trang danh sách khách hàng hoặc thực hiện tìm kiếm.

1.  **Giao diện (Frontend):**
    *   Người dùng truy cập `/customers` hoặc nhập từ khóa tìm kiếm vào ô input trong file [customers.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/customers.html).
2.  **Client Server (BFF - Backend For Frontend):**
    *   Hàm xử lý: `customerList(String search, Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L54-L69)
    *   **Hành động:** Gọi API `GET /customers?search={keyword}` của `Customer Service` bằng `RestTemplate`.
3.  **Customer Service (Microservice):**
    *   Hàm xử lý: `searchCustomers(String search)`
    *   File: [CustomerController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/controller/CustomerController.java#L17-L20)
    *   **Hành động:** Chuyển tiếp yêu cầu xuống lớp DAO.
4.  **Lớp Truy cập Dữ liệu (DAO):**
    *   Hàm xử lý: `searchCustomer(String keyword)`
    *   File: [CustomerDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/dao/CustomerDAO.java#L15-L35)
    *   **Hành động:**
        *   Mở kết nối DB qua [CustomerServiceDAO.getConnection()](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/dao/CustomerServiceDAO.java#L14).
        *   Thực thi câu lệnh SQL: `SELECT * FROM customers WHERE LOWER(name) LIKE ?`.
        *   Ánh xạ kết quả từ `ResultSet` sang danh sách đối tượng `Customer`.
5.  **Kết quả:** Danh sách khách hàng được trả ngược lại từ `Customer Service` -> `Client Server` -> Hiển thị lên [customers.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/customers.html).

---

## 2. Giai đoạn 2: Xem chi tiết khách hàng (Read Flow)

Luồng này xảy ra khi người quản lý muốn xem hoặc chuẩn bị cập nhật thông tin một khách hàng cụ thể.

1.  **Giao diện (Frontend):**
    *   Người dùng nhấn vào link "Xem chi tiết/Cập nhật" của một khách hàng trên trang [customers.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/customers.html).
2.  **Client Server:**
    *   Hàm xử lý: `customerDetail(String id, Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L72-L83)
    *   **Hành động:** Gọi API `GET /customers/{id}` của `Customer Service`.
3.  **Customer Service:**
    *   Hàm xử lý: `getCustomer(String id)`
    *   File: [CustomerController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/controller/CustomerController.java#L22-L29)
4.  **Lớp Truy cập Dữ liệu (DAO):**
    *   Hàm xử lý: `getCustomerById(String id)`
    *   File: [CustomerDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/dao/CustomerDAO.java#L37-L50)
    *   **Hành động:** Thực thi SQL `SELECT * FROM customers WHERE id = ?`.
5.  **Kết quả:** Đối tượng `Customer` đầy đủ thông tin được trả về và điền vào form trong [customer-detail.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/customer-detail.html).

---

## 3. Giai đoạn 3: Cập nhật thông tin (Write Flow)

Luồng này thực hiện việc lưu các thay đổi thông tin khách hàng vào cơ sở dữ liệu.

1.  **Giao diện (Frontend):**
    *   Người dùng sửa thông tin trên form [customer-detail.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/customer-detail.html) và nhấn "Lưu".
2.  **Client Server:**
    *   Hàm xử lý: `updateCustomer(String id, Customer customer, Model model)`
    *   File: [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java#L85-L100)
    *   **Hành động:** Nhận dữ liệu từ Form (được Spring tự động map vào đối tượng `Customer`), sau đó gọi API `PUT /customers/{id}` của `Customer Service` với body là JSON chứa thông tin khách hàng mới.
3.  **Customer Service:**
    *   Hàm xử lý: `updateCustomer(String id, Customer customer)`
    *   File: [CustomerController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/controller/CustomerController.java#L31-L38)
4.  **Lớp Truy cập Dữ liệu (DAO):**
    *   Hàm xử lý: `updateCustomer(String id, Customer customer)`
    *   File: [CustomerDAO.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/CustomerService/src/main/java/com/kttk/customerservice/dao/CustomerDAO.java#L75-L100)
    *   **Hành động:**
        *   Thực thi câu lệnh SQL `UPDATE customers SET name = ?, date_of_birth = ?, ... WHERE id = ?`.
        *   Nếu thành công, gọi lại `getCustomerById(id)` để trả về đối tượng đã cập nhật.
5.  **Kết quả:** Sau khi `Customer Service` trả về kết quả thành công, `Client Server` thực hiện `redirect:/customers` để đưa người dùng quay lại trang danh sách với dữ liệu mới nhất.
