# Giải thích Cơ chế Đăng nhập & Cấu hình Web (Authentication & Web Config)

Tài liệu này giải thích chi tiết về cách hệ thống quản lý người dùng, bảo mật các trang web và cấu hình tài nguyên trong dự án.

---

## 1. Cơ chế Đăng nhập (Login Logic)
Khi người dùng thực hiện đăng nhập, luồng xử lý diễn ra như sau:
- **Giao diện**: Người dùng nhập `username` và `password` vào form tại [login.html](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/resources/templates/login.html).
- **Controller**: Phương thức `login` trong [ClientController.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/ClientController.java) nhận dữ liệu và gọi API xác thực sang `Customer Service`.
- **Lưu Session**: Nếu xác thực thành công, thông tin người dùng được lưu vào đối tượng `HttpSession`.
    ```java
    session.setAttribute("user", response.getBody());
    ```
    *Việc này giúp server "nhớ" rằng trình duyệt này đã đăng nhập thành công.*

---

## 2. Session (Phiên làm việc)
- **Định nghĩa**: Session là một khoảng thời gian làm việc giữa người dùng và ứng dụng. 
- **Cách hoạt động**: Server tạo ra một ID duy nhất cho mỗi trình duyệt. Khi bạn lưu dữ liệu vào Session, dữ liệu đó sẽ tồn tại xuyên suốt các trang web cho đến khi bạn đóng trình duyệt hoặc nhấn **Đăng xuất** (`session.invalidate()`).
- **Ứng dụng**: Chúng ta dùng Session để kiểm tra quyền truy cập. Nếu một yêu cầu gửi đến mà Session không có thuộc tính `"user"`, nghĩa là người dùng đó chưa đăng nhập.

---

## 3. AuthInterceptor (Người gác cổng)
[AuthInterceptor.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/AuthInterceptor.java) là một bộ chặn (Interceptor) dùng để bảo vệ các tài nguyên.

- **preHandle**: Phương thức này chạy **trước** khi yêu cầu đi vào Controller.
- **Logic chặn**:
    - Nó lấy session hiện tại từ request.
    - Kiểm tra nếu `session.getAttribute("user") == null` và trang đang truy cập không phải là trang công khai (như `/login`, `/register`, hay file CSS/JS).
    - Nếu vi phạm, nó dùng `response.sendRedirect("/login")` để ép người dùng phải đăng nhập.

---

## 4. WebConfig (Cấu hình hệ thống)
[WebConfig.java](file:///d:/PTIT/Nam4/Kien_Truc_Thiet_Ke_Phan_Mem/BaoCao/KTTK_Code/Client/src/main/java/com/kttk/client/WebConfig.java) là nơi đăng ký các thiết lập cho Spring MVC.

- **addInterceptors**: Đăng ký `AuthInterceptor` vào hệ thống.
    - `addPathPatterns("/**")`: Áp dụng cho tất cả các đường dẫn.
    - `excludePathPatterns(...)`: Ngoại trừ các trang đăng ký, đăng nhập và các tài nguyên tĩnh (css, js, uploads) để người dùng chưa đăng nhập vẫn có thể thấy giao diện đẹp và thực hiện đăng ký.
- **addResourceHandlers**: Cấu hình để server có thể phục vụ các file vật lý.
    - Ví dụ: Khi bạn gọi `http://localhost:8080/uploads/image.jpg`, Spring sẽ tự động tìm file đó trong thư mục `Client/uploads/` trên ổ cứng của bạn.

---

## Tóm tắt luồng bảo mật:
1. **Truy cập trang**: Trình duyệt gửi request -> **AuthInterceptor** chặn lại.
2. **Kiểm tra**: Nếu chưa có Session -> Chuyển hướng sang `/login`.
3. **Đăng nhập**: User nhập liệu -> Controller xác thực -> Lưu vào Session.
4. **Truy cập lại**: Trình duyệt gửi request kèm Session ID -> **AuthInterceptor** kiểm tra thấy hợp lệ -> Cho phép vào Controller xử lý.
