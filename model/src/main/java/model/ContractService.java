package model;

import java.time.LocalDate;

public class ContractService {
    private String id;
    private double unitPrice;
    private Integer quantity;
    private LocalDate effectiveFrom;
    private Contract contract;
    private Service service;

    public ContractService() {
    }

    public ContractService(String id, double unitPrice, Integer quantity, LocalDate effectiveFrom, Contract contract, Service service) {
        this.id = id;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.effectiveFrom = effectiveFrom;
        this.contract = contract;
        this.service = service;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public Contract getContract() {
        return contract;
    }

    public void setContract(Contract contract) {
        this.contract = contract;
    }

    public Service getService() {
        return service;
    }

    public void setService(Service service) {
        this.service = service;
    }
}
