package org.example.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

@Service
public class PaymentService {
    
    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);
    
    /**
     * Trigger payment check for given invoice IDs and payment date
     * For now, this just logs the information
     */
    public String triggerPaymentCheck(List<String> invoiceIDs, String paymentDate) {
        // Handle null parameters gracefully
        List<String> safeInvoiceIDs = invoiceIDs != null ? invoiceIDs : List.of();
        String safePaymentDate = paymentDate != null ? paymentDate : "NOT_SPECIFIED";
        
        logger.info("=== PAYMENT CHECK TRIGGERED ===");
        logger.info("Payment Date: {}", safePaymentDate);
        logger.info("Invoice IDs to check: {}", safeInvoiceIDs);
        
        // Mock processing logic
        for (String invoiceID : safeInvoiceIDs) {
            logger.info("Processing payment check for invoice: {}", invoiceID);
        }
        
        String result = String.format("Payment check triggered for %d invoices on %s. Check logs for details.", 
                                    safeInvoiceIDs.size(), safePaymentDate);
        logger.info("Payment check completed: {}", result);
        
        return result;
    }
    
    /**
     * Function definition for Spring AI function calling
     */
    public Function<PaymentCheckRequest, PaymentCheckResponse> triggerPaymentCheckFunction() {
        return request -> {
            String result = triggerPaymentCheck(request.invoiceIDs(), request.paymentDate());
            return new PaymentCheckResponse(result, true);
        };
    }
    
    public record PaymentCheckRequest(List<String> invoiceIDs, String paymentDate) {}
    public record PaymentCheckResponse(String message, boolean success) {}
}
