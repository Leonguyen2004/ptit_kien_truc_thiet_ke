package model;

import java.time.LocalDate;

public class UtilityReading {
    private String id;
    private double oldIndex;
    private double newIndex;
    private String amountProofUrl;
    private int month;
    private int year;
    private Service service;
    private Contract contract;
    private LocalDate recordAt;
    private boolean locked;

    public UtilityReading() {
    }

    public UtilityReading(String id, double oldIndex, double newIndex, String amountProofUrl, int month, int year, Service service, Contract contract, LocalDate recordAt) {
        this.id = id;
        this.oldIndex = oldIndex;
        this.newIndex = newIndex;
        this.amountProofUrl = amountProofUrl;
        this.month = month;
        this.year = year;
        this.service = service;
        this.contract = contract;
        this.recordAt = recordAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double getOldIndex() {
        return oldIndex;
    }

    public void setOldIndex(double oldIndex) {
        this.oldIndex = oldIndex;
    }

    public double getNewIndex() {
        return newIndex;
    }

    public void setNewIndex(double newIndex) {
        this.newIndex = newIndex;
    }

    public String getAmountProofUrl() {
        return amountProofUrl;
    }

    public void setAmountProofUrl(String amountProofUrl) {
        this.amountProofUrl = amountProofUrl;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public Service getService() {
        return service;
    }

    public void setService(Service service) {
        this.service = service;
    }

    public Contract getContract() {
        return contract;
    }

    public void setContract(Contract contract) {
        this.contract = contract;
    }

    public LocalDate getRecordAt() {
        return recordAt;
    }

    public void setRecordAt(LocalDate recordAt) {
        this.recordAt = recordAt;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }
}
