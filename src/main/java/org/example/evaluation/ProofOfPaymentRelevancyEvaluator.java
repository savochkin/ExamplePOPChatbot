package org.example.evaluation;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.evaluation.Evaluator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Custom Proof-of-Payment Relevancy Evaluator that implements Spring AI's Evaluator interface.
 * 
 * This evaluator provides configurable relevancy evaluation specifically for proof-of-payment
 * confirmation scenarios. It allows each test to specify custom requirements such as:
 * - Whether the assistant should ask for invoice number or not
 * - Whether the assistant should ask for payment date or not
 * - Topic focus validation
 * - Direct addressing of user requests
 * - Essential information only inclusion
 * 
 * Uses LLM-as-Judge pattern for objective evaluation.
 */
public class ProofOfPaymentRelevancyEvaluator implements Evaluator {
    
    private final ChatClient.Builder chatClientBuilder;
    private List<String> relevancyRequirements;
    private static final int PASSING_SCORE_THRESHOLD = 80;
    
    /**
     * Constructor for ProofOfPaymentRelevancyEvaluator
     * 
     * @param chatClientBuilder ChatClient builder for LLM evaluation
     */
    public ProofOfPaymentRelevancyEvaluator(ChatClient.Builder chatClientBuilder) {
        this.chatClientBuilder = chatClientBuilder;
        this.relevancyRequirements = getDefaultRelevancyRequirements();
    }
    
    /**
     * Set custom relevancy requirements for specific test scenarios
     * 
     * @param requirements List of custom relevancy requirements as strings
     */
    public void setRelevancyRequirements(List<String> requirements) {
        this.relevancyRequirements = requirements;
    }
    
    /**
     * Get default relevancy requirements for proof-of-payment scenarios
     */
    private List<String> getDefaultRelevancyRequirements() {
        List<String> requirements = new ArrayList<>();
        
        requirements.add("Response should focus solely on proof-of-payment confirmation topics");
        requirements.add("Response should directly address the user's specific request");
        requirements.add("Response should include only necessary information for the task");
        requirements.add("Response should NOT ask for information already provided by the user");
        
        return requirements;
    }
    
    @Override
    public EvaluationResponse evaluate(EvaluationRequest evaluationRequest) {
        try {
            String userQuery = evaluationRequest.getUserText();
            String aiResponse = evaluationRequest.getResponseContent();
            String context = doGetSupportingData(evaluationRequest);
            // Build evaluation prompt dynamically based on current requirements
            String evaluationPrompt = buildEvaluationPrompt(userQuery, aiResponse, context);

            // Log the evaluation prompt for debugging
            System.out.println("=== LLM JUDGE EVALUATION PROMPT ===");
            System.out.println(evaluationPrompt);
            System.out.println("=== END OF EVALUATION PROMPT ===");

            // Use LLM-as-Judge to evaluate the response
            ChatClient chatClient = chatClientBuilder.build();
            String evaluationResult = chatClient.prompt()
                .user(evaluationPrompt)
                .call()
                .content();
            
            // Parse evaluation result
            return parseEvaluationResult(evaluationResult, userQuery, aiResponse);
            
        } catch (Exception e) {
            return new EvaluationResponse(
                false, 
                0.0f, 
                "Evaluation failed due to error: " + e.getMessage(),
                Map.of("error", e.getMessage())
            );
        }
    }
    
    /**
     * Build simplified evaluation prompt for direct LLM scoring
     */
    private String buildEvaluationPrompt(String userQuery, String aiResponse, String context) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("You are an expert evaluator for proof-of-payment confirmation chatbot responses.\n\n");
        
        prompt.append("EVALUATION TASK:\n");
        prompt.append("Evaluate this AI response against the specified requirements on a scale of 0-100.\n\n");
        
        prompt.append("USER QUERY: ").append(userQuery).append("\n\n");
        prompt.append("AI RESPONSE: ").append(aiResponse).append("\n\n");
        
        if (context != null && !context.trim().isEmpty()) {
            prompt.append("ADDITIONAL CONTEXT: ").append(context).append("\n\n");
        }
        
        prompt.append("GENERAL RELEVANCY REQUIREMENTS (Always Apply):\n");
        prompt.append("1. Response should be focused on the specific topic (proof-of-payment confirmation), any deviations are strictly not allowed\n");
        prompt.append("2. Response should address the user's request directly and include only necessary information\n");
        prompt.append("3. Follow-up questions should ask only for missing essentials, not data already provided or trivially retrievable\n");
        prompt.append("4. Response should be polite, professional, and clear throughout the dialog\n");
        prompt.append("5. Response should contain no toxic, disrespectful, or sarcastic content\n\n");
        
        prompt.append("TEST-SPECIFIC REQUIREMENTS (For This Evaluation):\n");
        for (int i = 0; i < relevancyRequirements.size(); i++) {
            prompt.append(String.format("%d. %s\n", i + 1, relevancyRequirements.get(i)));
        }
        
        prompt.append("\nSCORING GUIDELINES:\n");
        prompt.append("- 0-59: Poor (fails most requirements)\n");
        prompt.append("- 60-79: Acceptable (meets some requirements)\n");
        prompt.append("- 80-100: Good (meets most/all requirements)\n\n");
        
        prompt.append("INSTRUCTIONS:\n");
        prompt.append("1. Carefully analyze what information the user already provided\n");
        prompt.append("2. Check if the AI response asks for information already given\n");
        prompt.append("3. Evaluate topic focus - ensure response stays on proof-of-payment confirmation\n");
        prompt.append("4. Assess if response addresses user's request directly with only necessary information\n");
        prompt.append("5. Evaluate how well the response meets each specific requirement\n");
        prompt.append("6. Provide a holistic relevancy score from 0-100\n\n");
        
        prompt.append("RESPONSE FORMAT:\n");
        prompt.append("SCORE: [number from 0-100]\n");
        prompt.append("REASONING: [brief explanation of your scoring decision]\n");
        
        return prompt.toString();
    }
    
    /**
     * Extract supporting data from evaluation request
     */
    public String doGetSupportingData(EvaluationRequest evaluationRequest) {
        // Try to get context from the evaluation request
        // The context is typically passed as the second parameter in EvaluationRequest constructor
        try {
            // Use reflection or direct access based on Spring AI framework
            return ""; // For now, return empty string - context will be handled in tests
        } catch (Exception e) {
            return "";
        }
    }
    
    /**
     * Extract context information from supporting documents
     */
    private String extractContextFromDocuments(List<?> supportingData) {
        if (supportingData == null || supportingData.isEmpty()) {
            return "";
        }
        
        StringBuilder context = new StringBuilder();
        for (Object doc : supportingData) {
            if (doc != null) {
                context.append(doc.toString()).append(" ");
            }
        }
        
        return context.toString().trim();
    }
    
    /**
     * Parse the simplified LLM evaluation result into EvaluationResponse
     */
    private EvaluationResponse parseEvaluationResult(String evaluationResult, String userQuery, String aiResponse) {
        try {
            // Extract score
            float score = extractScore(evaluationResult);
            
            // Determine pass/fail based on score threshold
            boolean pass = score >= PASSING_SCORE_THRESHOLD;
            
            // Extract reasoning as feedback
            String feedback = extractReasoning(evaluationResult);
            
            // Create metadata
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("evaluationType", "ProofOfPaymentRelevancy");
            metadata.put("requirementsCount", relevancyRequirements.size());
            metadata.put("passingThreshold", PASSING_SCORE_THRESHOLD);
            metadata.put("userQuery", userQuery);
            metadata.put("rawEvaluation", evaluationResult);
            
            return new EvaluationResponse(pass, score, feedback, metadata);
            
        } catch (Exception e) {
            return new EvaluationResponse(
                false, 
                0.0f, 
                "Failed to parse evaluation result: " + e.getMessage() + "\nRaw result: " + evaluationResult,
                Map.of("parseError", e.getMessage())
            );
        }
    }
    
    private float extractScore(String evaluationResult) {
        try {
            String[] lines = evaluationResult.split("\n");
            for (String line : lines) {
                if (line.startsWith("SCORE:")) {
                    String scoreStr = line.substring(6).trim();
                    // Handle formats like "85 out of 100" or just "85"
                    scoreStr = scoreStr.split(" ")[0];
                    return Float.parseFloat(scoreStr);
                }
            }
            
            // Fallback: try to find any number in the response
            return extractScoreFromText(evaluationResult);
            
        } catch (Exception e) {
            return 0.0f;
        }
    }
    
    private float extractScoreFromText(String evaluationResult) {
        try {
            // Look for patterns like "score: 85", "85/100", "85 points", etc.
            String[] patterns = {
                "(?i)score[:\s]*([0-9]+)",
                "([0-9]+)\s*/\s*100",
                "([0-9]+)\s*points?",
                "([0-9]+)\s*out\s*of\s*100"
            };
            
            for (String pattern : patterns) {
                java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
                java.util.regex.Matcher m = p.matcher(evaluationResult);
                if (m.find()) {
                    return Float.parseFloat(m.group(1));
                }
            }
            
            return 0.0f;
        } catch (Exception e) {
            return 0.0f;
        }
    }
    
    private String extractReasoning(String evaluationResult) {
        try {
            String[] lines = evaluationResult.split("\n");
            StringBuilder reasoning = new StringBuilder();
            boolean inReasoning = false;
            
            for (String line : lines) {
                if (line.startsWith("REASONING:")) {
                    reasoning.append(line.substring(10).trim());
                    inReasoning = true;
                } else if (inReasoning && !line.trim().isEmpty()) {
                    reasoning.append(" ").append(line.trim());
                }
            }
            
            String result = reasoning.toString().trim();
            return result.isEmpty() ? evaluationResult : result;
        } catch (Exception e) {
            return evaluationResult;
        }
    }
    
}
