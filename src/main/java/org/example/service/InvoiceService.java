package org.example.service;

import org.example.model.Invoice;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

@Service
public class InvoiceService {

    /**
     * Get invoices for a specific property ID
     * This is a mock implementation with sample data
     */
    public List<Invoice> getInvoicesForProperty(String propertyID) {
        // Handle null or empty property ID
        if (propertyID == null || propertyID.trim().isEmpty()) {
            return Arrays.asList(
                new Invoice("INV999", "open", 500.00, propertyID == null ? "NULL" : propertyID)
            );
        }
        
        // Mock data - in a real application, this would query a database
        return switch (propertyID.toLowerCase()) {
            case "prop001" -> Arrays.asList(
                    new Invoice("INV001", "open", 1500.00, "PROP001"),
                    new Invoice("INV002", "paid", 1200.00, "PROP001"),
                    new Invoice("INV003", "open", 800.00, "PROP001")
            );
            case "prop002" -> Arrays.asList(
                    new Invoice("INV004", "paid", 2000.00, "PROP002"),
                    new Invoice("INV005", "open", 1800.00, "PROP002")
            );
            case "prop003" -> Arrays.asList(
                    new Invoice("INV006", "open", 950.00, "PROP003"),
                    new Invoice("INV007", "open", 1100.00, "PROP003"),
                    new Invoice("INV008", "paid", 750.00, "PROP003")
            );
            case "prop004" -> Arrays.asList(
                    new Invoice("INV009", "paid", 100.00, "PROP004"),
                    new Invoice("INV0010", "paid", 200.00, "PROP004"),
                    new Invoice("INV0011", "paid", 30.00, "PROP004")
            );
            default -> Arrays.asList(
                    new Invoice("INV999", "open", 500.00, propertyID)
            );
        };
    }

    /**
     * Function definition for Spring AI function calling
     */
    public Function<InvoiceRequest, InvoiceResponse> getInvoicesFunction() {
        return request -> {
            List<Invoice> invoices = getInvoicesForProperty(request.propertyID());
            return new InvoiceResponse(invoices);
        };
    }

    public record InvoiceRequest(String propertyID) {
    }

    public record InvoiceResponse(List<Invoice> invoices) {
    }
}
