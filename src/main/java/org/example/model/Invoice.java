package org.example.model;

public class Invoice {
    private String invoiceID;
    private String status; // "paid" or "open"
    private double amount;
    private String propertyID;
    
    public Invoice() {}
    
    public Invoice(String invoiceID, String status, double amount, String propertyID) {
        this.invoiceID = invoiceID;
        this.status = status;
        this.amount = amount;
        this.propertyID = propertyID;
    }
    
    public String getInvoiceID() {
        return invoiceID;
    }
    
    public void setInvoiceID(String invoiceID) {
        this.invoiceID = invoiceID;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public double getAmount() {
        return amount;
    }
    
    public void setAmount(double amount) {
        this.amount = amount;
    }
    
    public String getPropertyID() {
        return propertyID;
    }
    
    public void setPropertyID(String propertyID) {
        this.propertyID = propertyID;
    }
    
    @Override
    public String toString() {
        return "Invoice{" +
                "invoiceID='" + invoiceID + '\'' +
                ", status='" + status + '\'' +
                ", amount=" + amount +
                ", propertyID='" + propertyID + '\'' +
                '}';
    }
}
