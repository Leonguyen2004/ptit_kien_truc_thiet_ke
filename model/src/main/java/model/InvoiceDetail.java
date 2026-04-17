package model;

import model.enums.InvoiceDetailType;

public class InvoiceDetail {
    private String id;
    private double quantity;
    private double unitPrice;
    private double amount;
    private ContractService contractService;
    private UtilityReading utilityReading;
    private InvoiceDetailType type;

    public InvoiceDetail() {
    }

    public InvoiceDetail(String id, double quantity, double unitPrice, double amount, ContractService contractService, UtilityReading utilityReading, InvoiceDetailType type) {
        this.id = id;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.amount = amount;
        this.contractService = contractService;
        this.utilityReading = utilityReading;
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double getQuantity() {
        return quantity;
    }

    public void setQuantity(double quantity) {
        this.quantity = quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public ContractService getContractService() {
        return contractService;
    }

    public void setContractService(ContractService contractService) {
        this.contractService = contractService;
    }

    public UtilityReading getUtilityReading() {
        return utilityReading;
    }

    public void setUtilityReading(UtilityReading utilityReading) {
        this.utilityReading = utilityReading;
    }

    public InvoiceDetailType getType() {
        return type;
    }

    public void setType(InvoiceDetailType type) {
        this.type = type;
    }
}
