# Spring AI ChatBot Application

A command-line chatbot application built with Spring Boot and Spring AI that uses OpenAI's GPT models for conversational AI.

## Features

- Interactive command-line interface
- Integration with OpenAI GPT-3.5-turbo
- Spring Boot framework
- Easy configuration and setup

## Prerequisites

- Java 17 or higher
- OpenAI API key
- Gradle (wrapper included)

## Setup Instructions

1. **Get an OpenAI API Key**
   - Visit [OpenAI Platform](https://platform.openai.com/)
   - Create an account and generate an API key

2. **Configure OpenAI API Key**
   
   Create a `.env` file in the project root and add your API key:
   ```bash
   echo "OPENAI_API_KEY=your_openai_api_key_here" > .env
   ```
   
   Alternatively, you can set it as an environment variable:
   ```bash
   export OPENAI_API_KEY=your_openai_api_key_here
   ```

3. **Build the Application**
   ```bash
   ./gradlew build
   ```

4. **Run the Application**
   
   For interactive mode, run the JAR directly:
   ```bash
   java -jar build/libs/ExamplePOPChatbot-1.0-SNAPSHOT.jar
   ```
   
   Alternative (may have input issues in some terminals):
   ```bash
   ./gradlew bootRun
   ```

## Usage

Once the application starts, you'll see a command-line interface. The chatbot now has access to two specialized tools:

### Basic Chat
```
=== Spring AI ChatBot ===
Powered by OpenAI GPT
Type 'quit' or 'exit' to stop the chat
==========================

You: Hello, how are you?
Bot: Hello! I'm doing well, thank you for asking. How can I help you today?
```

### Function Calling Examples

**Get Invoices for a Property:**
```
You: Show me all invoices for property PROP001
Bot: I'll retrieve the invoices for property PROP001...
[The bot will call the getInvoicesForProperty function and display the results]
```

**Trigger Payment Check:**
```
You: Please trigger a payment check for invoices INV001 and INV003 with payment date 2024-01-15
Bot: I'll trigger the payment check for those invoices...
[The bot will call the triggerPaymentCheck function and log the payment check]
```

**Combined Operations:**
```
You: Get all invoices for PROP002 and then trigger payment check for any open invoices
Bot: [The bot will first get invoices, identify open ones, and then trigger payment checks]
```

### Available Tools

1. **Get Invoices**: Retrieves invoices for a specific property ID
   - Sample properties: PROP001, PROP002, PROP003
   - Returns: Invoice ID, status (paid/open), amount, property ID

2. **Trigger Payment Check**: Initiates payment verification process
   - Requires: List of invoice IDs and payment date
   - Action: Logs payment check details (mock implementation)

```
You: quit
Goodbye! Thanks for chatting!
```

## Configuration

The application can be configured in `src/main/resources/application.properties`:

- `spring.ai.openai.chat.options.model`: Change the GPT model (default: gpt-3.5-turbo)
- `spring.ai.openai.chat.options.temperature`: Adjust response creativity (0.0-1.0)

## Project Structure

```
src/
├── main/
│   ├── java/
│   │   └── org/example/
│   │       ├── ChatBotApplication.java      # Main application class
│   │       ├── cli/
│   │       │   └── ChatBotCLI.java          # Command-line interface
│   │       └── service/
│   │           └── ChatService.java         # OpenAI integration service
│   └── resources/
│       └── application.properties           # Configuration file
```

## Troubleshooting

- **API Key Issues**: Ensure your OPENAI_API_KEY environment variable is set correctly
- **Network Issues**: Check your internet connection for OpenAI API access
- **Java Version**: Make sure you're using Java 17 or higher
