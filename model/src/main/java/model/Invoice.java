package model;

import model.enums.InvoiceStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Invoice {
    private String id;
    private LocalDate createdDate;
    private int month;
    private int year;
    private InvoiceStatus status;
    private String note;
    private List<InvoiceDetail> listInvoiceDetail = new ArrayList<>();
    private Contract contract;

    // --- Transient fields (không lưu DB, dùng để truyền dữ liệu tính toán) ---
    /** Tổng tiền bản nháp — tính từ listInvoiceDetail (dùng thay InvoiceDraft.total) */
    private double total;
    /** Trạng thái hóa đơn trong dashboard: MISSING_READING | NO_INVOICE | HAS_INVOICE
     *  (dùng thay RoomBillingStatus.status) */
    private String billingStatus;

    public Invoice() {
    }

    public Invoice(String id, LocalDate createdDate, int month, int year, InvoiceStatus status, String note, List<InvoiceDetail> listInvoiceDetail, Contract contract) {
        this.id = id;
        this.createdDate = createdDate;
        this.month = month;
        this.year = year;
        this.status = status;
        this.note = note;
        this.listInvoiceDetail = listInvoiceDetail != null ? listInvoiceDetail : new ArrayList<>();
        this.contract = contract;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public LocalDate getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDate createdDate) {
        this.createdDate = createdDate;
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

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public List<InvoiceDetail> getListInvoiceDetail() {
        return listInvoiceDetail;
    }

    public void setListInvoiceDetail(List<InvoiceDetail> listInvoiceDetail) {
        this.listInvoiceDetail = listInvoiceDetail != null ? listInvoiceDetail : new ArrayList<>();
    }

    public void addInvoiceDetail(InvoiceDetail invoiceDetail) {
        if (invoiceDetail != null) {
            listInvoiceDetail.add(invoiceDetail);
        }
    }

    public Contract getContract() {
        return contract;
    }

    public void setContract(Contract contract) {
        this.contract = contract;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }

    /** Tính lại total từ listInvoiceDetail */
    public void recalcTotal() {
        this.total = listInvoiceDetail.stream().mapToDouble(InvoiceDetail::getAmount).sum();
    }

    public String getBillingStatus() {
        return billingStatus;
    }

    public void setBillingStatus(String billingStatus) {
        this.billingStatus = billingStatus;
    }
}
