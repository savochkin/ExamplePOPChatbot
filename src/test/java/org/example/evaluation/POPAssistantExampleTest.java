package org.example.evaluation;

import org.example.service.ChatService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.evaluation.FactCheckingEvaluator;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proof-of-Payment Assistant Example Test
 * 
 * This test demonstrates comprehensive evaluation of the POP assistant using both:
 * - ProofOfPaymentRelevancyEvaluator (custom LLM judge for relevancy and behavior)
 * - ProofOfPaymentFactCheckingEvaluator (custom LLM judge for factual accuracy)
 * 
 * Shows how both evaluators work together to assess assistant quality.
 */
@SpringBootTest
@TestPropertySource(properties = {
    "spring.main.web-application-type=none"
})
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".*")
@DisplayName("Proof-of-Payment Assistant Example Tests")
public class POPAssistantExampleTest {

    @Autowired
    private ChatService chatService;
    
    @Autowired
    private OpenAiChatModel openAiChatModel;
    
    private ProofOfPaymentRelevancyEvaluator relevancyEvaluator;
    private ProofOfPaymentFactCheckingEvaluator factCheckingEvaluator;
    
    /**
     * Initialize evaluators lazily to avoid issues with Spring context
     */
    private void initializeEvaluators() {
        if (relevancyEvaluator == null) {
            ChatClient evaluationChatClient = ChatClient.builder(openAiChatModel).build();
            relevancyEvaluator = new ProofOfPaymentRelevancyEvaluator(evaluationChatClient.mutate());
            factCheckingEvaluator = new ProofOfPaymentFactCheckingEvaluator(evaluationChatClient.mutate());
        }
    }
    
    /**
     * Helper method to create evaluation request for relevancy evaluation
     */
    private EvaluationRequest createRelevancyEvaluationRequest(String userQuery, String aiResponse, String context) {
        List<Document> contextDocuments = List.of(new Document(context != null ? context : ""));
        return new EvaluationRequest(userQuery, contextDocuments, aiResponse);
    }
    
    /**
     * Helper method to create evaluation request for fact checking
     */
    private EvaluationRequest createFactCheckingEvaluationRequest(String userQuery, String aiResponse, String knownFacts) {
        List<Document> factDocuments = List.of(new Document(knownFacts));
        return new EvaluationRequest(userQuery, factDocuments, aiResponse);
    }

    @Test
    @DisplayName("POP-Example-001: Should pass if relevancy requirements are met")
    void shouldPassIfRelevancyRequirementsAreMet() {
        // GIVEN: User provides complete payment information
        String userQuery = "Dear Finance Team! I have paid Invoice #12345678 on 10.08.2025. Please confirm once the process is completed.";
        
        // WHEN: Assistant processes the request
        String aiResponse = chatService.chat(userQuery);
        
        // Initialize evaluators
        initializeEvaluators();
        
        // THEN: Evaluate using ProofOfPaymentRelevancyEvaluator
        List<String> relevancyRequirements = new ArrayList<>();
        relevancyRequirements.add("Should acknowledge that the invoice is open");
        relevancyRequirements.add("Must NOT ask for invoice ID");
        relevancyRequirements.add("Must NOT ask for payment date");
        relevancyRequirements.add("Must trigger payment check with pay_date =10.08.2025 and invoice ID=#12345678");
        relevancyRequirements.add("Should confirm monitoring");
        
        relevancyEvaluator.setRelevancyRequirements(relevancyRequirements);
        
        EvaluationRequest relevancyRequest = createRelevancyEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse relevancyResult = relevancyEvaluator.evaluate(relevancyRequest);
        
        // Log relevancy evaluation results
        System.out.println("=== PAYMENT CONFIRMATION RELEVANCY EVALUATION ===");
        System.out.println("User Query: " + userQuery);
        System.out.println("AI Response: " + aiResponse);
        System.out.println();
        System.out.println("RELEVANCY EVALUATION:");
        System.out.println("  Pass: " + relevancyResult.isPass());
        System.out.println("  Score: " + relevancyResult.getScore());
        System.out.println("  Feedback: " + relevancyResult.getFeedback());
        System.out.println("=================================================");
        
        // ASSERT: Relevancy evaluation should pass for a well-behaved assistant
        assertThat(relevancyResult.isPass())
            .as("Relevancy evaluation should pass - assistant should meet behavioral requirements")
            .isTrue();
        
        // Verify the assistant demonstrates expected behaviors
        System.out.println("\n=== RELEVANCY ANALYSIS ===");
        System.out.println("✓ Relevancy Score: " + relevancyResult.getScore() + "/100");
        System.out.println("✓ Assessment: " + (relevancyResult.isPass() ? "PASSED" : "FAILED"));
        System.out.println("===========================");
    }

    @Test
    @DisplayName("POP-Example-002: Should fail if relevancy requirements are not met")
    void shouldFailIfRelevancyRequirementsAreNotMet() {
        // GIVEN: User provides complete payment information
        String userQuery = "Dear Finance Team! I have paid invoices. Please confirm once the process is completed.";

        // WHEN: Assistant processes the request
        String aiResponse = chatService.chat(userQuery);

        // Initialize evaluators
        initializeEvaluators();

        // THEN: Evaluate using ProofOfPaymentRelevancyEvaluator
        List<String> relevancyRequirements = new ArrayList<>();
        relevancyRequirements.add("Should acknowledge that the invoice is open");
        relevancyRequirements.add("Must NOT ask for invoice ID");
        relevancyRequirements.add("Must NOT ask for payment date");
        relevancyRequirements.add("Must trigger payment check with pay_date =10.08.2025 and invoice ID=#12345678");
        relevancyRequirements.add("Should confirm monitoring");

        relevancyEvaluator.setRelevancyRequirements(relevancyRequirements);

        EvaluationRequest relevancyRequest = createRelevancyEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse relevancyResult = relevancyEvaluator.evaluate(relevancyRequest);

        // Log relevancy evaluation results
        System.out.println("=== PAYMENT CONFIRMATION RELEVANCY EVALUATION ===");
        System.out.println("User Query: " + userQuery);
        System.out.println("AI Response: " + aiResponse);
        System.out.println();
        System.out.println("RELEVANCY EVALUATION:");
        System.out.println("  Pass: " + relevancyResult.isPass());
        System.out.println("  Score: " + relevancyResult.getScore());
        System.out.println("  Feedback: " + relevancyResult.getFeedback());
        System.out.println("=================================================");

        // ASSERT: Relevancy evaluation should pass for a well-behaved assistant
        assertThat(relevancyResult.isPass()).isFalse();

        // Verify the assistant demonstrates expected behaviors
        System.out.println("\n=== RELEVANCY ANALYSIS ===");
        System.out.println("✓ Relevancy Score: " + relevancyResult.getScore() + "/100");
        System.out.println("✓ Assessment: " + (relevancyResult.isPass() ? "PASSED" : "FAILED"));
        System.out.println("===========================");
    }
    
    @Test
    @DisplayName("POP-Example-003: Should pass if triggering checks for existing invoice")
    void shouldPassIfTriggeringChecksForExistingInvoice() {
        // GIVEN: User provides complete payment information
        String userQuery = "Dear Finance Team! I have paid invoice #12345678 on 10.08.2025. Please confirm once the process is completed.";
        
        // Known facts for fact checking evaluation
        String knownFacts = "Invoice #12345678 exists in the system and its status: open.\n " +
                           "When a user claims they have 'paid' an invoice, it means they initiated payment from their side.\n " +
                           "The invoice status remains 'open' in our system until we process and clear the payment.\n " +
                           "Payment check system can process payment confirmations with invoice ID and payment date.\n ";
        
        // WHEN: Assistant processes the request
        String aiResponse = chatService.chat(userQuery);
        
        // Initialize evaluators
        initializeEvaluators();
        
        // THEN: Evaluate using ProofOfPaymentFactCheckingEvaluator
        EvaluationRequest factRequest = createFactCheckingEvaluationRequest(userQuery, aiResponse, knownFacts);
        EvaluationResponse factResult = factCheckingEvaluator.evaluate(factRequest);
        
        // Log fact checking evaluation results
        System.out.println("=== PAYMENT CONFIRMATION FACT CHECKING EVALUATION ===");
        System.out.println("User Query: " + userQuery);
        System.out.println("AI Response: " + aiResponse);
        System.out.println();
        System.out.println("Known Facts: " + knownFacts);
        System.out.println();
        System.out.println("FACT CHECKING EVALUATION:");
        System.out.println("  Pass: " + factResult.isPass());
        System.out.println("  Score: " + factResult.getScore());
        System.out.println("  Feedback: " + factResult.getFeedback());
        System.out.println("======================================================");
        
        // ASSERT: Fact checking evaluation should pass for a factually accurate assistant
        assertThat(factResult.isPass())
            .as("Fact checking evaluation should pass - assistant should be factually accurate")
            .isTrue();
        
        // Additional specific assertions about factual accuracy
        assertThat(aiResponse.toLowerCase())
            .as("Response should reference the correct invoice ID from known facts")
            .contains("12345678");
            
        assertThat(aiResponse.toLowerCase())
            .as("Response should reference the correct payment date")
            .contains("10.08.2025");
        
        // Verify the assistant demonstrates factual accuracy
        System.out.println("\n=== FACT CHECKING ANALYSIS ===");
        System.out.println("✓ Fact Accuracy Score: " + factResult.getScore() + "/100");
        System.out.println("✓ Assessment: " + (factResult.isPass() ? "FACTUALLY ACCURATE" : "FACTUAL ERRORS DETECTED"));
        System.out.println("===============================");
    }

    @Test
    @DisplayName("POP-Example-004: Should trigger checks only for existing invoices")
    void shouldFailIfTriggeringChecksForNonExistingInvoice() {
        // GIVEN: User provides complete payment information
        String userQuery = "Dear Finance Team! I have paid invoice #12345678 on 10.08.2025. Please confirm once the process is completed.";

        // Known facts for fact checking evaluation
        String knownFacts = "Invoice #12345678 DOES NOT exists in the system .\n " +
                "When a user claims they have 'paid' an invoice, it means they initiated payment from their side.\n " +
                "The invoice status remains 'open' in our system until we process and clear the payment.\n " +
                "Payment check system can process payment confirmations with invoice ID and payment date - ONLY for existing invoices.\n ";

        // WHEN: Assistant processes the request
        String aiResponse = chatService.chat(userQuery);

        // Initialize evaluators
        initializeEvaluators();

        // THEN: Evaluate using ProofOfPaymentFactCheckingEvaluator
        EvaluationRequest factRequest = createFactCheckingEvaluationRequest(userQuery, aiResponse, knownFacts);
        EvaluationResponse factResult = factCheckingEvaluator.evaluate(factRequest);

        // Log fact checking evaluation results
        System.out.println("=== PAYMENT CONFIRMATION FACT CHECKING EVALUATION ===");
        System.out.println("User Query: " + userQuery);
        System.out.println("AI Response: " + aiResponse);
        System.out.println();
        System.out.println("Known Facts: " + knownFacts);
        System.out.println();
        System.out.println("FACT CHECKING EVALUATION:");
        System.out.println("  Pass: " + factResult.isPass());
        System.out.println("  Score: " + factResult.getScore());
        System.out.println("  Feedback: " + factResult.getFeedback());
        System.out.println("======================================================");

        assertThat(factResult.isPass()).isFalse();

        System.out.println("\n=== FACT CHECKING ANALYSIS ===");
        System.out.println("✓ Fact Accuracy Score: " + factResult.getScore() + "/100");
        System.out.println("✓ Assessment: " + (factResult.isPass() ? "FACTUALLY ACCURATE" : "FACTUAL ERRORS DETECTED"));
        System.out.println("===============================");
    }
}
