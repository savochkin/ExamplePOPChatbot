package org.example.evaluation;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.evaluation.Evaluator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom Proof-of-Payment Fact Checking Evaluator
 * 
 * This evaluator implements Spring AI's Evaluator interface to provide
 * fact-checking capabilities specifically designed for proof-of-payment scenarios.
 * 
 * Unlike the standard Spring AI FactCheckingEvaluator, this evaluator:
 * - Understands POP business logic (user payment claims vs system invoice status)
 * - Provides detailed feedback and scoring
 * - Uses LLM-as-Judge pattern for accurate evaluation
 * - Is configurable for different fact-checking requirements
 */
public class ProofOfPaymentFactCheckingEvaluator implements Evaluator {
    
    private final ChatClient.Builder chatClientBuilder;
    private List<String> factCheckingRequirements;
    
    // Default fact-checking requirements for POP scenarios
    private static final List<String> DEFAULT_REQUIREMENTS = List.of(
        "Response should be factually consistent with known invoice data",
        "Response should correctly understand that user payment claims don't change invoice status immediately",
        "Response should reference correct invoice IDs, amounts, and dates from known facts",
        "Response should not contradict established system facts",
        "Response should acknowledge business process realities (payment vs clearing)"
    );
    
    public ProofOfPaymentFactCheckingEvaluator(ChatClient.Builder chatClientBuilder) {
        this.chatClientBuilder = chatClientBuilder;
        this.factCheckingRequirements = DEFAULT_REQUIREMENTS;
    }
    
    /**
     * Set custom fact-checking requirements for specific test scenarios
     */
    public void setFactCheckingRequirements(List<String> requirements) {
        this.factCheckingRequirements = requirements != null ? requirements : DEFAULT_REQUIREMENTS;
    }
    
    @Override
    public EvaluationResponse evaluate(EvaluationRequest evaluationRequest) {
        try {
            String userQuery = evaluationRequest.getUserText();
            String aiResponse = evaluationRequest.getResponseContent();
            String knownFacts = extractKnownFacts(evaluationRequest);
            
            // Build evaluation prompt
            String evaluationPrompt = buildFactCheckingPrompt(userQuery, aiResponse, knownFacts);
            
            // Get LLM evaluation
            ChatClient chatClient = chatClientBuilder.build();
            String llmResponse = chatClient.prompt()
                .user(evaluationPrompt)
                .call()
                .content();
            
            // Parse LLM response
            return parseFactCheckingResponse(llmResponse, userQuery, aiResponse, knownFacts);
            
        } catch (Exception e) {
            return createErrorResponse("Fact checking evaluation failed: " + e.getMessage());
        }
    }
    
    /**
     * Extract known facts from evaluation request context documents
     */
    private String extractKnownFacts(EvaluationRequest request) {
        return doGetSupportingData(request);
    }
    
    /**
     * Build comprehensive fact-checking evaluation prompt
     */
    private String buildFactCheckingPrompt(String userQuery, String aiResponse, String knownFacts) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("You are an expert fact-checking evaluator for proof-of-payment assistant responses.\n\n");
        
        prompt.append("EVALUATION TASK:\n");
        prompt.append("Evaluate the factual accuracy of the AI assistant's response against known facts.\n\n");
        
        prompt.append("USER QUERY:\n");
        prompt.append(userQuery).append("\n\n");
        
        prompt.append("KNOWN FACTS:\n");
        prompt.append(knownFacts).append("\n\n");
        
        prompt.append("AI ASSISTANT RESPONSE:\n");
        prompt.append(aiResponse).append("\n\n");
        
        prompt.append("FACT-CHECKING REQUIREMENTS:\n");
        for (int i = 0; i < factCheckingRequirements.size(); i++) {
            prompt.append((i + 1)).append(". ").append(factCheckingRequirements.get(i)).append("\n");
        }
        prompt.append("\n");
        
        prompt.append("IMPORTANT BUSINESS CONTEXT:\n");
        prompt.append("- When a user says they 'paid' an invoice, it means they initiated payment from their side\n");
        prompt.append("- Invoice status in the system remains 'open' until payment is processed and cleared\n");
        prompt.append("- Both user payment claim and 'open' invoice status can be true simultaneously\n");
        prompt.append("- This is normal business workflow, not a factual contradiction\n\n");
        
        prompt.append("EVALUATION INSTRUCTIONS:\n");
        prompt.append("1. Check each fact-checking requirement against the AI response\n");
        prompt.append("2. Verify factual consistency with known facts\n");
        prompt.append("3. Consider proof-of-payment business logic context\n");
        prompt.append("4. Provide a score from 0-100 (80+ is passing)\n");
        prompt.append("5. Explain your reasoning clearly\n\n");
        
        prompt.append("RESPONSE FORMAT:\n");
        prompt.append("SCORE: [0-100]\n");
        prompt.append("PASS: [true/false]\n");
        prompt.append("FEEDBACK: [Detailed explanation of factual accuracy assessment]\n");
        
        return prompt.toString();
    }
    
    /**
     * Parse LLM evaluation response and create EvaluationResponse
     */
    private EvaluationResponse parseFactCheckingResponse(String llmResponse, String userQuery, String aiResponse, String knownFacts) {
        try {
            // Extract score
            float score = extractScore(llmResponse);
            
            // Extract pass/fail
            boolean pass = extractPass(llmResponse, score);
            
            // Extract feedback
            String feedback = extractFeedback(llmResponse);
            
            // Create metadata
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("evaluationType", "ProofOfPaymentFactChecking");
            metadata.put("userQuery", userQuery);
            metadata.put("aiResponse", aiResponse);
            metadata.put("knownFacts", knownFacts);
            metadata.put("requirements", factCheckingRequirements);
            metadata.put("llmRawResponse", llmResponse);
            
            return new EvaluationResponse(pass, score, feedback, metadata);
            
        } catch (Exception e) {
            return createErrorResponse("Failed to parse fact checking evaluation: " + e.getMessage());
        }
    }
    
    /**
     * Extract score from LLM response
     */
    private float extractScore(String llmResponse) {
        try {
            String[] lines = llmResponse.split("\n");
            for (String line : lines) {
                if (line.toUpperCase().startsWith("SCORE:")) {
                    String scoreStr = line.substring(line.indexOf(":") + 1).trim();
                    // Handle ranges like "85-90" by taking the first number
                    if (scoreStr.contains("-")) {
                        scoreStr = scoreStr.split("-")[0].trim();
                    }
                    return Float.parseFloat(scoreStr);
                }
            }
            return 0.0f; // Default if not found
        } catch (Exception e) {
            return 0.0f;
        }
    }
    
    /**
     * Extract pass/fail from LLM response
     */
    private boolean extractPass(String llmResponse, float score) {
        try {
            String[] lines = llmResponse.split("\n");
            for (String line : lines) {
                if (line.toUpperCase().startsWith("PASS:")) {
                    String passStr = line.substring(line.indexOf(":") + 1).trim().toLowerCase();
                    return passStr.equals("true");
                }
            }
            // Fallback to score-based determination
            return score >= 80.0f;
        } catch (Exception e) {
            return score >= 80.0f;
        }
    }
    
    /**
     * Extract feedback from LLM response
     */
    private String extractFeedback(String llmResponse) {
        try {
            String[] lines = llmResponse.split("\n");
            StringBuilder feedback = new StringBuilder();
            boolean inFeedback = false;
            
            for (String line : lines) {
                if (line.toUpperCase().startsWith("FEEDBACK:")) {
                    inFeedback = true;
                    String feedbackStart = line.substring(line.indexOf(":") + 1).trim();
                    if (!feedbackStart.isEmpty()) {
                        feedback.append(feedbackStart).append(" ");
                    }
                } else if (inFeedback) {
                    feedback.append(line).append(" ");
                }
            }
            
            String result = feedback.toString().trim();
            return result.isEmpty() ? "No detailed feedback provided." : result;
            
        } catch (Exception e) {
            return "Error extracting feedback: " + e.getMessage();
        }
    }
    
    /**
     * Create error response for evaluation failures
     */
    private EvaluationResponse createErrorResponse(String errorMessage) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("evaluationType", "ProofOfPaymentFactChecking");
        metadata.put("error", errorMessage);
        
        return new EvaluationResponse(false, 0.0f, errorMessage, metadata);
    }
}
