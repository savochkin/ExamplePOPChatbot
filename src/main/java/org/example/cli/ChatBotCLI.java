package org.example.cli;

import org.example.service.ChatService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Scanner;

@Component
public class ChatBotCLI implements CommandLineRunner {
    
    private final ChatService chatService;
    
    public ChatBotCLI(ChatService chatService) {
        this.chatService = chatService;
    }
    
    @Override
    public void run(String... args) throws Exception {
        System.out.println("=== Spring AI ChatBot ===");
        System.out.println("Powered by OpenAI GPT");
        System.out.println("Type 'quit' or 'exit' to stop the chat");
        System.out.println("==========================");
        
        // Check if we have console input available
        if (System.console() == null && System.in.available() == 0) {
            System.out.println("No console input detected. Running in non-interactive mode.");
            System.out.println("To run interactively, use: java -jar build/libs/ExamplePOPChatbot-1.0-SNAPSHOT.jar");
            return;
        }
        
        Scanner scanner = new Scanner(System.in);
        
        try {
            while (true) {
                System.out.print("\nYou: ");
                
                if (!scanner.hasNextLine()) {
                    System.out.println("\nNo more input available. Exiting...");
                    break;
                }
                
                String userInput = scanner.nextLine().trim();
                
                if (userInput.equalsIgnoreCase("quit") || userInput.equalsIgnoreCase("exit")) {
                    System.out.println("Goodbye! Thanks for chatting!");
                    break;
                }
                
                if (userInput.isEmpty()) {
                    System.out.println("Please enter a message or type 'quit' to exit.");
                    continue;
                }
                
                System.out.print("Bot: ");
                String response = chatService.chat(userInput);
                System.out.println(response);
            }
        } catch (Exception e) {
            System.out.println("Input error: " + e.getMessage());
            System.out.println("For interactive mode, run the JAR file directly or use a proper terminal.");
        } finally {
            scanner.close();
        }
    }
}
