# Semantic Search-Based Context Retrieval System

This document describes the semantic search-based context retrieval system built for the Communication Infrastructure.

## Overview

The system provides a RESTful API that retrieves relevant conversation context based on user queries using semantic search with OpenAI embeddings. It uses a similarity threshold of 0.85+ to ensure high-quality matches.

## Features

- **Semantic Search**: Uses OpenAI embeddings to find semantically relevant conversations and messages
- **High Similarity Threshold**: Only returns results with 0.85+ similarity score
- **Structured Output**: Returns compiled context in a structured format
- **Error Handling**: Comprehensive error handling for various scenarios
- **OpenAPI Documentation**: Full API documentation with Swagger UI

## API Endpoint

### POST `/api/context/retrieve`

Retrieves conversation context based on user query.

#### Request Body

```json
{
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "agentId": "550e8400-e29b-41d4-a716-446655440001",
  "userQuery": "get me the details of the performance report which you have given yesterday"
}
```

#### Response

```json
{
  "compiledPrompt": "Context from Previous Conversations:\n\nCONVERSATION 1 (2024-01-15 14:30:00):\n- Topic: Q4 Performance Report\n- Agent: AnalyticsBot\n- Channel: web\n- Duration: 15 minutes\n\nRelevant Messages:\n- **HUMAN:** Can you show me the Q4 performance report?\n- **BOT:** Here's your Q4 performance report: Revenue increased 15%...\n\n---\n\nCurrent User Query: \"get me the details of the performance report which you have given yesterday\"",
  "userQuery": "get me the details of the performance report which you have given yesterday",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "agentId": "550e8400-e29b-41d4-a716-446655440001",
  "totalConversationsFound": 1,
  "queryTimestamp": "2024-01-16T10:00:00Z"
}
```

## Configuration

### Environment Variables

Create a `.env` file in the project root directory with the following content:

```bash
# OpenAI Configuration
OPENAI_API_KEY=your-openai-api-key-here
```

**Important:** Replace `your-openai-api-key-here` with your actual OpenAI API key.

### Application Properties

The following properties are configured in `application.properties`:

```properties
# OpenAI Configuration
openai.api.key=${OPENAI_API_KEY:}
openai.model=text-embedding-ada-002
openai.base-url=https://api.openai.com/v1
```

The system automatically loads the `.env` file from the project root directory.

## System Architecture

### Components

1. **OpenAIEmbeddingService**: Handles OpenAI API calls for embedding generation
2. **SemanticSearchService**: Performs semantic search on conversations and messages
3. **ContextCompilationService**: Compiles context into structured format
4. **ContextController**: REST API endpoint for context retrieval

### Processing Flow

1. **Input Validation**: Validates user ID, agent ID, and query
2. **User/Agent Lookup**: Retrieves user and agent from database
3. **Conversation Search**: Finds all conversations between user and agent
4. **Semantic Matching**: Uses embeddings to find relevant conversations (≥0.85 similarity)
5. **Message Search**: Searches messages within relevant conversations
6. **Context Compilation**: Compiles context into structured format
7. **Response**: Returns structured JSON response

## Usage Examples

### Example 1: Performance Report Query

```bash
curl -X POST http://localhost:8080/api/context/retrieve \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "agentId": "550e8400-e29b-41d4-a716-446655440001",
    "userQuery": "get me the details of the performance report which you have given yesterday"
  }'
```

### Example 2: Meeting Discussion Query

```bash
curl -X POST http://localhost:8080/api/context/retrieve \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "550e8400-e29b-41d4-a716-446655440000",
    "agentId": "550e8400-e29b-41d4-a716-446655440001",
    "userQuery": "what did we discuss in yesterday's meeting about the new project"
  }'
```

## Error Handling

### HTTP Status Codes

- **200 OK**: Context retrieved successfully
- **400 Bad Request**: Invalid request parameters
- **404 Not Found**: User or agent not found
- **500 Internal Server Error**: Server error or OpenAI API failure

### Error Response Format

```json
{
  "compiledPrompt": "Error: User not found with id: 550e8400-e29b-41d4-a716-446655440000",
  "userQuery": "test query",
  "userId": "550e8400-e29b-41d4-a716-446655440000",
  "agentId": "550e8400-e29b-41d4-a716-446655440001",
  "totalConversationsFound": 0,
  "queryTimestamp": "2024-01-16T10:00:00Z"
}
```

## Testing

### Health Check

```bash
curl http://localhost:8080/api/context/health
```

### Unit Tests

Run the unit tests:

```bash
mvn test
```

## Performance Considerations

- **Embedding Generation**: Uses on-the-fly embedding computation (no pre-stored embeddings)
- **Similarity Calculation**: Optimized cosine similarity calculation
- **API Rate Limiting**: Consider implementing rate limiting for OpenAI API calls
- **Connection Pooling**: WebClient is configured for efficient HTTP connections

## Dependencies

- Spring Boot 3.5.0
- Java 24
- MySQL Database
- OpenAI API
- WebFlux (for HTTP client)
- Jackson (for JSON processing)
- Lombok (for boilerplate reduction)

## Security Considerations

- API key is stored as environment variable
- Input validation on all parameters
- Error messages don't expose sensitive information
- Proper exception handling

## Monitoring and Logging

The system includes comprehensive logging:

- Request processing logs
- Embedding generation logs
- Similarity calculation logs
- Error logs with stack traces
- Performance metrics

## Future Enhancements

1. **Caching**: Implement caching for embeddings to improve performance
2. **Batch Processing**: Support batch context retrieval
3. **Custom Similarity Thresholds**: Allow configurable similarity thresholds
4. **Advanced Filtering**: Add date range and other filters
5. **Analytics**: Add usage analytics and metrics 