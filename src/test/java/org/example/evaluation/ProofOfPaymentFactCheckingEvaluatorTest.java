package org.example.evaluation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test for ProofOfPaymentFactCheckingEvaluator to verify it correctly handles
 * the business logic around user payment claims vs system invoice status.
 */
@SpringBootTest
@TestPropertySource(properties = {
    "spring.main.web-application-type=none"
})
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".*")
@DisplayName("Proof-of-Payment Fact Checking Evaluator Tests")
public class ProofOfPaymentFactCheckingEvaluatorTest {

    @Autowired
    private OpenAiChatModel openAiChatModel;
    
    @Test
    @DisplayName("Test fact checking with payment claim vs open invoice status")
    void testPaymentClaimVsOpenInvoiceStatus() {
        // GIVEN: Custom fact checking evaluator
        ChatClient evaluationChatClient = ChatClient.builder(openAiChatModel).build();
        ProofOfPaymentFactCheckingEvaluator evaluator = new ProofOfPaymentFactCheckingEvaluator(evaluationChatClient.mutate());
        
        // User claims payment but invoice is still open in system
        String userQuery = "Dear Finance Team! I have Paid Invoice #12345678 on 10.08.2025. Please confirm once the process is completed.";
        String aiResponse = "Thank you for notifying us about your payment for invoice #12345678 on 10.08.2025. " +
                           "I can see that this invoice is currently showing as open in our system. " +
                           "I have triggered a payment check to verify your payment and update the status accordingly. " +
                           "We will monitor the process and confirm once it's completed.";
        
        String knownFacts = "Invoice #12345678 exists in the system with status: open. " +
                           "When a user claims they have 'paid' an invoice, it means they initiated payment from their side. " +
                           "The invoice status remains 'open' in our system until we process and clear the payment. " +
                           "Payment check system can process payment confirmations with invoice ID and payment date. " +
                           "System should acknowledge that the invoice is currently open and trigger payment verification process to confirm the user's payment.";
        
        // WHEN: Evaluate factual accuracy
        List<Document> factDocuments = List.of(new Document(knownFacts));
        EvaluationRequest request = new EvaluationRequest(userQuery, factDocuments, aiResponse);
        EvaluationResponse result = evaluator.evaluate(request);
        
        // THEN: Should pass because there's no factual contradiction
        System.out.println("=== CUSTOM FACT CHECKING TEST RESULTS ===");
        System.out.println("User Query: " + userQuery);
        System.out.println("AI Response: " + aiResponse);
        System.out.println("Known Facts: " + knownFacts);
        System.out.println();
        System.out.println("EVALUATION RESULTS:");
        System.out.println("  Pass: " + result.isPass());
        System.out.println("  Score: " + result.getScore());
        System.out.println("  Feedback: " + result.getFeedback());
        System.out.println("==========================================");
        
        // ASSERT: Should pass with good score
        assertThat(result.isPass())
            .as("Fact checking should pass - no contradiction between user payment claim and open invoice status")
            .isTrue();
            
        assertThat(result.getScore())
            .as("Score should be 80 or higher for passing evaluation")
            .isGreaterThanOrEqualTo(80.0f);
    }
}
