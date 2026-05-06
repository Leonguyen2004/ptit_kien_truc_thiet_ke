## Biểu đồ tuần tự – RentalService làm trung tâm (Module 2A & 2B)

```mermaid
sequenceDiagram
autonumber

%% ===== BÊN NGOÀI (Caller - Hộp đen) =====
box rgba(173, 216, 230, 0.2) Caller (Hộp đen)
    participant ClientController<br/>/OrchestratorService<br/>(BFF)
end

%% ===== RENTAL SERVICE (Trung tâm) =====
box rgba(255, 235, 205, 0.3) RentalService (Trung tâm)
    participant RentalController
    participant RentalDAO
    participant RentalServiceDAO<br/>(Base DAO)
end

%% ===== DAO / JDBC LAYER =====
box rgba(220, 220, 220, 0.3) JDBC / Database Layer
    participant PreparedStatement
    participant ResultSet
    participant MySQL Database
end

%% ===== MODEL =====
box rgba(200, 230, 200, 0.2) Model (Shared Library)
    participant Contract
    participant Room
    participant Customer
    participant ContractService
    participant Service
end

%% ==============================================================
%% LUỒNG 1 – getActiveContracts()   [Module 2A – Nhập chỉ số]
%% ==============================================================
rect rgb(240, 248, 255)
    note right of ClientController<br/>/OrchestratorService<br/>(BFF): [LUỒNG 1] getActiveContracts() — Module 2A

    ClientController<br/>/OrchestratorService<br/>(BFF)->>RentalController: GET /rentals/active-contracts

    RC->>DAO: getActiveContracts()

    DAO->>BDAO: getConnection()
    BDAO-->>DAO: Connection

    note over DAO: query = "SELECT c.id, c.customer_id,<br/>r.id, r.name FROM contracts c<br/>JOIN rooms r... WHERE c.status='ACTIVE'"

    DAO->>PS: connection.prepareStatement(query)
    DAO->>PS: executeQuery()
    PS->>DB: Thực thi SQL
    DB-->>PS: Dữ liệu thô (RowSet)
    PS-->>RS: Sinh đối tượng ResultSet

    loop rs.next() == true
        RS-->>DAO: Đọc 1 dòng dữ liệu
        DAO->>RM: new Room()
        note over RM: set id, name
        RM-->>DAO: room

        DAO->>CUS: new Customer()
        note over CUS: set id
        CUS-->>DAO: customer

        DAO->>CTR: new Contract()
        note over CTR: set id, room, customer
        CTR-->>DAO: contract

        note over DAO: result.add(contract)
    end

    DAO->>RS: close()
    DAO->>PS: close()

    DAO-->>RentalController: List&lt;Contract&gt;
    RentalController-->>ClientController<br/>/OrchestratorService<br/>(BFF): List&lt;Contract&gt; (JSON)
end

%% ==============================================================
%% LUỒNG 2 – getContractsByIds()   [Module 2A – Nhập chỉ số]
%% ==============================================================
rect rgb(240, 248, 255)
    note right of ClientController<br/>/OrchestratorService<br/>(BFF): [LUỒNG 2] getContractsByIds() — Module 2A

    ClientController<br/>/OrchestratorService<br/>(BFF)->>RentalController: POST /rentals/customers-by-contracts<br/>(Body: List&lt;String&gt; contractIds)

    RentalController->>RentalDAO: getContractsByIds(contractIds)

    RentalDAO->>RentalServiceDAO<br/>(Base DAO): getConnection()
    RentalServiceDAO<br/>(Base DAO)-->>RentalDAO: Connection

    note over RentalDAO: Tạo SQL động: placeholders = ?, ?...<br/>query = "SELECT ... WHERE c.id IN (...)"

    RentalDAO->>PreparedStatement: connection.prepareStatement(query)

    loop Với mỗi contractId
        RentalDAO->>PreparedStatement: setString(index, contractId)
    end

    RentalDAO->>PreparedStatement: executeQuery()
    PreparedStatement->>MySQL Database: Thực thi SQL
    MySQL Database-->>PreparedStatement: Dữ liệu thô (RowSet)
    PreparedStatement-->>ResultSet: Sinh đối tượng ResultSet

    loop rs.next() == true
        ResultSet-->>RentalDAO: Đọc 1 dòng dữ liệu
        RentalDAO->>Room: new Room()
        note over Room: set id, name
        Room-->>RentalDAO: room

        RentalDAO->>Customer: new Customer()
        note over Customer: set id
        Customer-->>RentalDAO: customer

        RentalDAO->>Contract: new Contract()
        note over Contract: set id, room, customer
        Contract-->>RentalDAO: contract

        note over RentalDAO: result.add(contract)
    end

    RentalDAO->>ResultSet: close()
    RentalDAO->>PreparedStatement: close()

    RentalDAO-->>RentalController: List&lt;Contract&gt;
    RentalController-->>ClientController<br/>/OrchestratorService<br/>(BFF): List&lt;Contract&gt; (JSON)
end

%% ==============================================================
%% LUỒNG 3 – getMeteredServices()   [Module 2A – Nhập chỉ số]
%% ==============================================================
rect rgb(240, 248, 255)
    note right of ClientController<br/>/OrchestratorService<br/>(BFF): [LUỒNG 3] getMeteredServices() — Module 2A

    ClientController<br/>/OrchestratorService<br/>(BFF)->>RentalController: GET /rentals/{contractId}/metered-services

    RentalController->>RentalDAO: getMeteredServicesByContractId(contractId)

    RentalDAO->>RentalServiceDAO<br/>(Base DAO): getConnection()
    RentalServiceDAO<br/>(Base DAO)-->>RentalDAO: Connection

    note over RentalDAO: query = "SELECT cs.*, s.*<br/>FROM contract_services cs JOIN services s...<br/>WHERE cs.contract_id=? AND s.type='METERED'"

    RentalDAO->>PreparedStatement: connection.prepareStatement(query)
    RentalDAO->>PreparedStatement: setString(1, contractId)
    RentalDAO->>PreparedStatement: executeQuery()
    PreparedStatement->>MySQL Database: Thực thi SQL
    MySQL Database-->>PreparedStatement: Dữ liệu thô (RowSet)
    PreparedStatement-->>ResultSet: Sinh đối tượng ResultSet

    loop rs.next() == true
        ResultSet-->>RentalDAO: Đọc 1 dòng dữ liệu
        RentalDAO->>Service: new Service()
        note over Service: set id, name, basePrice, unit, type
        Service-->>RentalDAO: service

        RentalDAO->>ContractService: new ContractService()
        note over ContractService: set id, unitPrice, quantity, service...
        ContractService-->>RentalDAO: contractService

        note over RentalDAO: result.add(contractService)
    end

    RentalDAO->>ResultSet: close()
    RentalDAO->>PreparedStatement: close()

    RentalDAO-->>RentalController: List&lt;ContractService&gt;
    RentalController-->>ClientController<br/>/OrchestratorService<br/>(BFF): List&lt;ContractService&gt; (JSON)
end

%% ==============================================================
%% LUỒNG 4 – getContractById()   [Module 2B – Hóa đơn]
%% ==============================================================
rect rgb(255, 245, 238)
    note right of ClientController<br/>/OrchestratorService<br/>(BFF): [LUỒNG 4] getContractById() — Module 2B

    ClientController<br/>/OrchestratorService<br/>(BFF)->>RentalController: GET /rentals/contracts/{contractId}

    RentalController->>RentalDAO: getContractById(contractId)

    RentalDAO->>RentalServiceDAO<br/>(Base DAO): getConnection()
    RentalServiceDAO<br/>(Base DAO)-->>RentalDAO: Connection

    note over RentalDAO: query = "SELECT c.*, r.* <br/>FROM contracts c JOIN rooms r...<br/>WHERE c.id = ?"

    RentalDAO->>PreparedStatement: connection.prepareStatement(query)
    RentalDAO->>PreparedStatement: setString(1, contractId)
    RentalDAO->>PreparedStatement: executeQuery()
    PreparedStatement->>MySQL Database: Thực thi SQL
    MySQL Database-->>PreparedStatement: Dữ liệu thô (RowSet)
    PreparedStatement-->>ResultSet: Sinh đối tượng ResultSet

    alt Có dữ liệu (rs.next() == true)
        ResultSet-->>RentalDAO: Đọc 1 dòng dữ liệu
        RentalDAO->>Room: new Room()
        note over Room: set id, name
        Room-->>RentalDAO: room

        RentalDAO->>Customer: new Customer()
        note over Customer: set id
        Customer-->>RentalDAO: customer

        RentalDAO->>Contract: new Contract()
        note over Contract: set id, priceSnapshot, room, customer
        Contract-->>RentalDAO: contract

        RentalDAO->>ResultSet: close()
        RentalDAO->>PreparedStatement: close()

        RentalDAO-->>RentalController: Contract
        RentalController-->>ClientController<br/>/OrchestratorService<br/>(BFF): Contract (JSON)
    else Không tìm thấy rỗng (rs rỗng)
        RentalDAO->>ResultSet: close()
        RentalDAO->>PreparedStatement: close()
        RentalDAO-->>RentalController: null
        RentalController-->>ClientController<br/>/OrchestratorService<br/>(BFF): (Rỗng / null)
    end
end

%% ==============================================================
%% LUỒNG 5 – getAllServices()   [Module 2B – Hóa đơn]
%% ==============================================================
rect rgb(255, 245, 238)
    note right of ClientController<br/>/OrchestratorService<br/>(BFF): [LUỒNG 5] getAllServices() — Module 2B

    ClientController<br/>/OrchestratorService<br/>(BFF)->>RentalController: GET /rentals/{contractId}/all-services

    RentalController->>RentalDAO: getAllServicesByContractId(contractId)

    RentalDAO->>RentalServiceDAO<br/>(Base DAO): getConnection()
    RentalServiceDAO<br/>(Base DAO)-->>RentalDAO: Connection

    note over RentalDAO: query = "SELECT cs.*, s.*<br/>FROM contract_services cs JOIN services s...<br/>WHERE cs.contract_id=?"

    RentalDAO->>PreparedStatement: connection.prepareStatement(query)
    RentalDAO->>PreparedStatement: setString(1, contractId)
    RentalDAO->>PreparedStatement: executeQuery()
    PreparedStatement->>MySQL Database: Thực thi SQL
    MySQL Database-->>PreparedStatement: Dữ liệu thô (RowSet)
    PreparedStatement-->>ResultSet: Sinh đối tượng ResultSet

    loop rs.next() == true
        ResultSet-->>RentalDAO: Đọc 1 dòng dữ liệu
        RentalDAO->>Service: new Service()
        note over Service: set id, name, basePrice, unit, type
        Service-->>RentalDAO: service

        RentalDAO->>ContractService: new ContractService()
        note over ContractService: set id, unitPrice, quantity, service...
        ContractService-->>RentalDAO: contractService

        note over RentalDAO: result.add(contractService)
    end

    RentalDAO->>ResultSet: close()
    RentalDAO->>PreparedStatement: close()

    RentalDAO-->>RentalController: List&lt;ContractService&gt;
    RentalController-->>ClientController<br/>/OrchestratorService<br/>(BFF): List&lt;ContractService&gt; (JSON)
end
```
