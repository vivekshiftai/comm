package com.ShiftAI.Communication.Infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ConfigurationValidator implements CommandLineRunner {

    @Value("${openai.api.key:}")
    private String openaiApiKey;

    @Value("${openai.model:text-embedding-ada-002}")
    private String openaiModel;

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String openaiBaseUrl;

    @Override
    public void run(String... args) throws Exception {
        log.info("Validating configuration...");
        
        // Check OpenAI API key
        if (openaiApiKey == null || openaiApiKey.trim().isEmpty() || openaiApiKey.equals("your-openai-api-key-here")) {
            log.error("❌ OPENAI_API_KEY is not configured properly!");
            log.error("Please set your OpenAI API key in the .env file or as an environment variable.");
            log.error("Example: OPENAI_API_KEY=sk-your-actual-api-key-here");
            log.error("Make sure your .env file is in the project root directory.");
            throw new IllegalStateException("OpenAI API key is not configured. Please set OPENAI_API_KEY in .env file or environment variables.");
        }
        
        log.info("✅ OpenAI API Key: {}", maskApiKey(openaiApiKey));
        log.info("✅ OpenAI Model: {}", openaiModel);
        log.info("✅ OpenAI Base URL: {}", openaiBaseUrl);
        log.info("✅ Configuration validation completed successfully!");
    }

    private String maskApiKey(String apiKey) {
        if (apiKey == null || apiKey.length() < 8) {
            return "***";
        }
        return apiKey.substring(0, 4) + "..." + apiKey.substring(apiKey.length() - 4);
    }
} 