package model;

import model.enums.ContractStatus;
import java.time.LocalDate;

public class Contract {
    private String id;
    private LocalDate startDate;
    private LocalDate endDate;
    private double priceSnapshot;
    private double deposit;
    private ContractStatus status;
    private Room room;
    private Customer customer;

    public Contract() {
    }

    public Contract(String id, LocalDate startDate, LocalDate endDate, double priceSnapshot, double deposit, ContractStatus status, Room room) {
        this.id = id;
        this.startDate = startDate;
        this.endDate = endDate;
        this.priceSnapshot = priceSnapshot;
        this.deposit = deposit;
        this.status = status;
        this.room = room;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public double getPriceSnapshot() {
        return priceSnapshot;
    }

    public void setPriceSnapshot(double priceSnapshot) {
        this.priceSnapshot = priceSnapshot;
    }

    public double getDeposit() {
        return deposit;
    }

    public void setDeposit(double deposit) {
        this.deposit = deposit;
    }

    public ContractStatus getStatus() {
        return status;
    }

    public void setStatus(ContractStatus status) {
        this.status = status;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }
}
