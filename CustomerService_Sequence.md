## Biểu đồ tuần tự – CustomerService làm trung tâm

```mermaid
sequenceDiagram
autonumber

%% ===== BÊN NGOÀI (Caller - Hộp đen) =====
box rgba(173, 216, 230, 0.2) Caller (Hộp đen)
    participant BFF as ClientController<br/>(BFF)
end

%% ===== CUSTOMER SERVICE (Trung tâm) =====
box rgba(255, 235, 205, 0.3) CustomerService (Trung tâm)
    participant CC  as CustomerController
    participant DAO as CustomerDAO
end

%% ===== MODEL =====
box rgba(200, 230, 200, 0.2) Model (Shared Library)
    participant CM as Customer
end

%% ==============================================================
%% LUỒNG 1 – getCustomersByIds()   [Module 2A – Nhập chỉ số]
%% ==============================================================
rect rgb(240, 248, 255)
    note right of BFF: [LUỒNG 1] getCustomersByIds() — Module 2A

    BFF->>CC: getCustomersByIds(List&lt;String&gt; ids)

    CC->>DAO: getCustomersByIds(ids)

    note over DAO: Khởi tạo: List&lt;Customer&gt; customers = new ArrayList&lt;&gt;()
    note over DAO: Tạo SQL động: placeholders = ids.stream()<br/>.map(id → "?").collect(joining(", "))<br/>query = "SELECT * FROM customers WHERE id IN (" + placeholders + ")"

    loop Mỗi hàng trong ResultSet
        DAO->>CM: new Customer()
        note over CM: set: id, name, dateOfBirth,<br/>gender, cccd, phoneNumber,<br/>email, address, bankAccount,<br/>bankName, status
        CM-->>DAO: customer (đã điền đủ trường)
        note over DAO: customers.add(customer)
    end

    DAO-->>CC: List&lt;Customer&gt; customers
    CC-->>BFF: List&lt;Customer&gt; (JSON)
end

%% ==============================================================
%% LUỒNG 2 – getCustomer(id)   [Module 2B – Xem hóa đơn]
%% ==============================================================
rect rgb(255, 245, 238)
    note right of BFF: [LUỒNG 2] getCustomerById() — Module 2B

    BFF->>CC: getCustomer(String id)

    CC->>DAO: getCustomerById(id)

    note over DAO: query = "SELECT * FROM customers WHERE id = ?"

    alt ResultSet có dữ liệu (rs.next() == true)
        DAO->>CM: new Customer()
        note over CM: set: id, name, dateOfBirth,<br/>gender, cccd, phoneNumber,<br/>email, address, bankAccount,<br/>bankName, status
        CM-->>DAO: customer (đã điền đủ trường)
        DAO-->>CC: Customer customer
        CC-->>BFF: ResponseEntity.ok(customer)
    else Không tìm thấy (rs rỗng)
        DAO-->>CC: null
        CC-->>BFF: ResponseEntity.notFound().build()
    end
end

```
