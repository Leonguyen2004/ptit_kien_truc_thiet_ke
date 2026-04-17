package model;

public class Room {
    private String id;
    private String name;
    private double basePrice;
    private int maxTenants;
    private String status;

    public Room() {
    }

    public Room(String id, String name, double basePrice, int maxTenants, String status) {
        this.id = id;
        this.name = name;
        this.basePrice = basePrice;
        this.maxTenants = maxTenants;
        this.status = status;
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

    public int getMaxTenants() {
        return maxTenants;
    }

    public void setMaxTenants(int maxTenants) {
        this.maxTenants = maxTenants;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
