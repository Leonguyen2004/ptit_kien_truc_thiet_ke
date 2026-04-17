package model;

import java.time.LocalDate;

public abstract class CustomerDecorator extends Customer {
    protected final Customer customer;

    public CustomerDecorator(Customer customer) {
        this.customer = customer;
    }

    @Override
    public String getId() {
        return customer.getId();
    }

    @Override
    public void setId(String id) {
        customer.setId(id);
    }

    @Override
    public String getName() {
        return customer.getName();
    }

    @Override
    public void setName(String name) {
        customer.setName(name);
    }

    @Override
    public LocalDate getDateOfBirth() {
        return customer.getDateOfBirth();
    }

    @Override
    public void setDateOfBirth(LocalDate dateOfBirth) {
        customer.setDateOfBirth(dateOfBirth);
    }

    @Override
    public String getGender() {
        return customer.getGender();
    }

    @Override
    public void setGender(String gender) {
        customer.setGender(gender);
    }

    @Override
    public String getCccd() {
        return customer.getCccd();
    }

    @Override
    public void setCccd(String cccd) {
        customer.setCccd(cccd);
    }

    @Override
    public String getPhoneNumber() {
        return customer.getPhoneNumber();
    }

    @Override
    public void setPhoneNumber(String phoneNumber) {
        customer.setPhoneNumber(phoneNumber);
    }

    @Override
    public String getEmail() {
        return customer.getEmail();
    }

    @Override
    public void setEmail(String email) {
        customer.setEmail(email);
    }

    @Override
    public String getAddress() {
        return customer.getAddress();
    }

    @Override
    public void setAddress(String address) {
        customer.setAddress(address);
    }

    @Override
    public String getBankAccount() {
        return customer.getBankAccount();
    }

    @Override
    public void setBankAccount(String bankAccount) {
        customer.setBankAccount(bankAccount);
    }

    @Override
    public String getBankName() {
        return customer.getBankName();
    }

    @Override
    public void setBankName(String bankName) {
        customer.setBankName(bankName);
    }

    @Override
    public String getStatus() {
        return customer.getStatus();
    }

    @Override
    public void setStatus(String status) {
        customer.setStatus(status);
    }
}
