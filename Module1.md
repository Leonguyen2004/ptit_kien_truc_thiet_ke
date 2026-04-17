## Chức năng 1 — Quản lý thông tin khách hàng

**Giai đoạn 1: Hiển thị danh sách & Tìm kiếm (Read Flow)**

1. Quản lý truy cập màn hình Khách hàng, nhập từ khóa tìm kiếm (nếu có).
2. **Client Server** gọi API `GET /customers` (kèm query param `?search={keyword}`) của **Customer Service**.
3. **Customer Service** truy vấn Database và trả về danh sách tóm tắt các đối tượng `Customer`.
4. **Client Server** trả dữ liệu về cho Frontend hiển thị thành bảng danh sách khách hàng.

**Giai đoạn 2: Xem chi tiết khách hàng (Read Flow)**

1. Quản lý click chọn 1 khách hàng cụ thể muốn cập nhật.
2. **Client Server** gọi API `GET /customers/{customerId}` của **Customer Service**.
    - *Tham số truyền:* `customerId`.
    - *Dữ liệu nhận về:* Đối tượng `Customer` chứa thông tin chi tiết đầy đủ.
3. **Client Server** trả đối tượng `Customer` về cho Frontend để điền sẵn (fill) vào form cập nhật.

**Giai đoạn 3: Cập nhật thông tin (Write Flow)**

1. Người dùng sửa thông tin trên form và bấm "Lưu".
2. **Client Server** nhận dữ liệu Form, gọi API `PUT /customers/{customerId}` của **Customer Service**.
    
    *Tham số truyền:* `customerId` và đối tượng `Customer` chứa dữ liệu mới.
    
3. **Customer Service** lưu xuống Database và trả về thông báo `Success`.
4. **Client Server** trả kết quả cập nhật thành công cho giao diện.