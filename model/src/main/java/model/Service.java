package model;

import model.enums.ServiceType;

public class Service {
    private String id;
    private String name;
    private double basePrice;
    private String unit;
    private ServiceType type;

    public Service() {
    }

    public Service(String id, String name, double basePrice, String unit, ServiceType type) {
        this.id = id;
        this.name = name;
        this.basePrice = basePrice;
        this.unit = unit;
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public ServiceType getType() {
        return type;
    }

    public void setType(ServiceType type) {
        this.type = type;
    }
}
