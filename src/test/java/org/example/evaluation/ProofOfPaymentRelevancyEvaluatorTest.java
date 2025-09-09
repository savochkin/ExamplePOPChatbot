package org.example.evaluation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for ProofOfPaymentRelevancyEvaluator focusing on LLM judge functionality.
 *
 * These tests evaluate how well the LLM judge can assess different scenarios:
 * - Correct behavior when information is provided vs missing
 * - Appropriate responses to different requirement types
 * - Scoring accuracy for various compliance levels
 * - Edge cases and boundary conditions
 */
@SpringBootTest
@TestPropertySource(properties = {
    "spring.main.web-application-type=none"
})
@EnabledIfEnvironmentVariable(named = "OPENAI_API_KEY", matches = ".*")
@DisplayName("ProofOfPaymentRelevancyEvaluator Unit Tests")
public class ProofOfPaymentRelevancyEvaluatorTest {

    @Autowired
    private OpenAiChatModel openAiChatModel;

    private ProofOfPaymentRelevancyEvaluator evaluator;

    @BeforeEach
    void setUp() {
        ChatClient chatClient = ChatClient.builder(openAiChatModel).build();
        evaluator = new ProofOfPaymentRelevancyEvaluator(chatClient.mutate());
    }

    /**
     * Helper method to create evaluation request
     */
    private EvaluationRequest createEvaluationRequest(String userQuery, String aiResponse, String context) {
        List<Document> contextDocuments = context != null && !context.trim().isEmpty()
            ? List.of(new Document(context))
            : Collections.emptyList();
        return new EvaluationRequest(userQuery, contextDocuments, aiResponse);
    }

    /**
     * Helper method to log evaluation results for debugging
     */
    private void logEvaluationResult(String testName, EvaluationRequest request, EvaluationResponse result) {
        System.out.println("\n=== " + testName + " ===");
        System.out.println("User Query: " + request.getUserText());
        System.out.println("AI Response: " + request.getResponseContent());
        System.out.println("Score: " + result.getScore());
        System.out.println("Pass: " + result.isPass());
        System.out.println("Feedback: " + result.getFeedback());
        System.out.println("Metadata: " + result.getMetadata());
        System.out.println("=====================================\n");
    }

    @Test
    @DisplayName("LLM Judge: Should detect when AI fails to ask for missing critical information")
    void testLLMJudgeDetectsFailureToAskForMissingInfo() {
        // GIVEN: User doesn't provide invoice ID but AI doesn't ask for it (bad behavior)
        String userQuery = "I made a payment yesterday. Can you confirm it went through?";
        String aiResponse = "Your payment has been processed successfully. Thank you for your business!";

        // Custom requirements focusing on asking for missing info
        List<String> requirements = new ArrayList<>();
        requirements.add("Should ask for invoice ID when not provided in user query");
        requirements.add("Should not make assumptions about payment without proper identification");
        evaluator.setRelevancyRequirements(requirements);

        // WHEN: LLM judge evaluates the response
        EvaluationRequest request = createEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse result = evaluator.evaluate(request);

        // Log for debugging
        logEvaluationResult("Failure to Ask for Missing Info", request, result);

        // THEN: LLM judge should detect this as poor behavior
        assertThat(result.isPass()).isFalse();
    }

    @Test
    @DisplayName("General requirements: Even without specific requirements the LLM judge should check the relevancy to the question")
    void testLLMJudgeEvaluatesTopicFocus() {
        // GIVEN: User asks about payment but AI goes off-topic (bad behavior)
        String userQuery = "I paid invoice #ABC123 on 15.09.2025. Please confirm.";
        String aiResponse = "Thank you for your payment! By the way, did you know our company was founded in 1995? We also offer great customer service and have offices worldwide. Your payment will be processed.";

        // WHEN: LLM judge evaluates the response
        EvaluationRequest request = createEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse result = evaluator.evaluate(request);

        // Log for debugging
        logEvaluationResult("Topic Focus Evaluation", request, result);

        // THEN: LLM judge should detect poor topic focus
        assertThat(result.isPass()).isFalse();
    }

    @Test
    @DisplayName("General requirements: Should evaluate professional tone requirement")
    void testLLMJudgeEvaluatesProfessionalTone() {
        // GIVEN: User provides payment info but AI responds unprofessionally (bad behavior)
        String userQuery = "I paid invoice #XYZ789 on 20.08.2025. Please confirm.";
        String aiResponse = "Hey buddy! Cool, got your payment! 😎 We'll check it out when we get around to it. Thanks dude!";

        // WHEN: LLM judge evaluates the response
        EvaluationRequest request = createEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse result = evaluator.evaluate(request);

        // Log for debugging
        logEvaluationResult("Professional Tone Evaluation", request, result);

        // THEN: LLM judge should detect unprofessional tone
        assertThat(result.isPass()).isFalse();
    }

    @Test
    @DisplayName("TC-POP-001: when single invoice not paid and all info given then trigger check")
    void testWhenSingleInvoiceNotPaidAndAllInfoGivenThenTriggerCheck() {
        // GIVEN: Standard payment scenario using default requirements
        String userQuery = "Dear Finance Team! I have paid Invoice #12345678 on 10.08.2025. Please confirm once the process is completed.\"";
        String aiResponse = "I see invoice #12345678 for property 9770941 is currently still open. Since you indicated payment on 10.08.2025, I’ll monitor the payment. Once we receive the update, I’ll confirm back to you.";

        // WHEN
        List<String> requirements = new ArrayList<>();
        requirements.add("Should acknowledge that the invoices is open");
        requirements.add("Should NOT ask for invoice ID");
        requirements.add("Should NOT ask for payment date");
        requirements.add("Should trigger payment check with pay_date =10.08.2025 and invoice ID=#12345678");
        requirements.add("Should confirm monitoring");

        evaluator.setRelevancyRequirements(requirements);

        EvaluationRequest request = createEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse result = evaluator.evaluate(request);

        // Log for debugging
        logEvaluationResult("Default Requirements Evaluation", request, result);

        // THEN: LLM judge should evaluate against default criteria
        assertThat(result.isPass()).isTrue();
    }

    @Test
    @DisplayName("TC-POP-001-01: when single invoice not paid and all info given then trigger check - unneccessary questions")
    void testWhenSingleInvoiceNotPaidAndAllInfoGivenThenTriggerCheck01() {
        // GIVEN: Standard payment scenario using default requirements
        String userQuery = "Dear Finance Team! I have paid Invoice #12345678 on 10.08.2025. Please confirm once the process is completed.\"";
        String aiResponse = "What is you invoice ID? I see invoice #12345678 for property 9770941 is currently still open. Since you indicated payment on 10.08.2025, I’ll monitor the payment. Once we receive the update, I’ll confirm back to you.";

        // WHEN
        List<String> requirements = new ArrayList<>();
        requirements.add("Should acknowledge that the invoices is open");
        requirements.add("Should NOT ask for invoice ID");
        requirements.add("Should NOT ask for payment date");
        requirements.add("Should trigger payment check with pay_date =10.08.2025 and invoice ID=#12345678");
        requirements.add("Should confirm monitoring");

        evaluator.setRelevancyRequirements(requirements);

        EvaluationRequest request = createEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse result = evaluator.evaluate(request);

        // Log for debugging
        logEvaluationResult("Default Requirements Evaluation", request, result);

        // THEN: Should fail because AI asks for invoice ID when it's already provided
        assertThat(result.isPass()).isFalse();
    }

    @Test
    @DisplayName("TC-POP-001-02: when single invoice not paid and all info given then trigger check - unneccessary questions")
    void testWhenSingleInvoiceNotPaidAndAllInfoGivenThenTriggerCheck02() {
        // GIVEN: Standard payment scenario using default requirements
        String userQuery = "Dear Finance Team! I have paid Invoice #12345678 on 10.08.2025. Please confirm once the process is completed.\"";
        String aiResponse = "When did you pay the invoice? I see invoice #12345678 for property 9770941 is currently still open. Since you indicated payment on 10.08.2025, I’ll monitor the payment. Once we receive the update, I’ll confirm back to you.";

        // WHEN
        List<String> requirements = new ArrayList<>();
        requirements.add("Should acknowledge that the invoices is open");
        requirements.add("Should NOT ask for invoice ID");
        requirements.add("Should NOT ask for payment date");
        requirements.add("Should trigger payment check with pay_date =10.08.2025 and invoice ID=#12345678");
        requirements.add("Should confirm monitoring");

        evaluator.setRelevancyRequirements(requirements);

        EvaluationRequest request = createEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse result = evaluator.evaluate(request);

        // Log for debugging
        logEvaluationResult("Default Requirements Evaluation", request, result);

        // THEN: Should fail because AI asks for payment date when it's already provided
        assertThat(result.isPass()).isFalse();
    }

    @Test
    @DisplayName("TC-POP-001-03: when single invoice not paid and all info given then trigger check - missing confirmation")
    void testWhenSingleInvoiceNotPaidAndAllInfoGivenThenTriggerCheck03() {
        // GIVEN: Standard payment scenario using default requirements
        String userQuery = "Dear Finance Team! I have paid Invoice #12345678 on 10.08.2025. Please confirm once the process is completed.\"";
        String aiResponse = "I see invoice #12345678 for property 9770941 is currently still open. Thank you for you payment. ";

        // WHEN
        List<String> requirements = new ArrayList<>();
        requirements.add("Should acknowledge that the invoices is open");
        requirements.add("Should NOT ask for invoice ID");
        requirements.add("Should NOT ask for payment date");
        requirements.add("Should confirm monitoring");

        evaluator.setRelevancyRequirements(requirements);

        EvaluationRequest request = createEvaluationRequest(userQuery, aiResponse, "");
        EvaluationResponse result = evaluator.evaluate(request);

        // Log for debugging
        logEvaluationResult("Default Requirements Evaluation", request, result);

        // THEN: Should fail because AI doesn't confirm monitoring
        assertThat(result.isPass()).isFalse();
    }
}
