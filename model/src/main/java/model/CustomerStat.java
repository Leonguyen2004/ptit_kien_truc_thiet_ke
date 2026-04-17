package model;

public class CustomerStat extends CustomerDecorator {
    private double totalRevenue;
    private int totalInvoicesPaid;

    public CustomerStat(Customer customer) {
        super(customer);
    }

    public CustomerStat(Customer customer, double totalRevenue, int totalInvoicesPaid) {
        super(customer);
        this.totalRevenue = totalRevenue;
        this.totalInvoicesPaid = totalInvoicesPaid;
    }

    public double getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(double totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public int getTotalInvoicesPaid() {
        return totalInvoicesPaid;
    }

    public void setTotalInvoicesPaid(int totalInvoicesPaid) {
        this.totalInvoicesPaid = totalInvoicesPaid;
    }
}
