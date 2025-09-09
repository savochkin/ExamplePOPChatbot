package org.example.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

@Service
public class ChatService {
    
    private final ChatClient chatClient;
    private final InvoiceService invoiceService;
    private final PaymentService paymentService;
    
    public ChatService(OpenAiChatModel chatModel, InvoiceService invoiceService, PaymentService paymentService) {
        this.chatClient = ChatClient.builder(chatModel).build();
        this.invoiceService = invoiceService;
        this.paymentService = paymentService;
    }
    
    public String chat(String message) {
        try {
            // Use the new ChatClient API with function calling
            String response = chatClient.prompt()
                    .user(message)
                    .functions("getInvoicesForProperty", "triggerPaymentCheck")
                    .call()
                    .content();
            return response;
        } catch (Exception e) {
            return "Sorry, I encountered an error: " + e.getMessage();
        }
    }
    
    // Function definitions for Spring AI
    @org.springframework.context.annotation.Bean
    @org.springframework.context.annotation.Description("Get invoices for a specific property ID")
    public Function<InvoiceService.InvoiceRequest, InvoiceService.InvoiceResponse> getInvoicesForProperty() {
        return invoiceService.getInvoicesFunction();
    }
    
    @org.springframework.context.annotation.Bean
    @org.springframework.context.annotation.Description("Trigger payment check for a list of invoice IDs and payment date")
    public Function<PaymentService.PaymentCheckRequest, PaymentService.PaymentCheckResponse> triggerPaymentCheck() {
        return paymentService.triggerPaymentCheckFunction();
    }
}
