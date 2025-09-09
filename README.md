# Spring Boot Template

A production-ready Spring Boot 3 template with best practices, scalable architecture, and commonly used features pre-configured.

## Features

### Core
- **Spring Boot 3.2.3** with Java 21
- **Reactive Programming** support with WebFlux
- **PostgreSQL** database with JPA/Hibernate
- **Redis** for caching and rate limiting
- **Flyway** for database migrations
- **LangChain4j** for advanced AI capabilities

### Security
- JWT-based authentication
- Role-based access control (RBAC)
- Rate limiting with Bucket4j
- CORS configuration
- Method-level security

### API & Documentation
- RESTful API design
- OpenAPI 3.0 (Swagger) documentation
- Consistent error handling
- Request/Response validation

### Monitoring & Resilience
- Circuit breakers with Resilience4j
- Retry mechanisms
- Health checks and metrics
- Prometheus integration
- Structured logging

### Development
- Multiple profiles (local, prod, test)
- Docker support
- Hot reload capability
- Comprehensive base classes

### AI & LangChain4j
- Chat completions with memory
- Text embeddings and semantic search
- Sentiment analysis and text classification
- Content moderation and fact-checking
- Multi-language support
- Streaming responses
- Token counting and optimization

### WhatsApp Integration
- Multi-provider support (Twilio, Business API)
- Text, image, video, document messaging
- Interactive buttons and list messages
- Template message support
- Webhook handling with signature validation
- Media download and processing
- Rate limiting per message type
- Sandbox and production modes

## Quick Start

### Prerequisites
- Java 21
- PostgreSQL
- Redis
- Gradle 8.x

### Local Setup

1. **Clone and navigate to template:**
```bash
cd spring-boot-template
```

2. **Start required services:**
```bash
# Start PostgreSQL
docker run --name postgres -e POSTGRES_PASSWORD=password -e POSTGRES_DB=template_db -p 5432:5432 -d postgres:latest

# Start Redis
docker run --name redis -p 6379:6379 -d redis:latest
```

3. **Configure environment (optional):**
Create `.env` file for local development:
```env
DATABASE_URL=jdbc:postgresql://localhost:5432/template_db
DATABASE_USERNAME=postgres
DATABASE_PASSWORD=password
REDIS_HOST=localhost
REDIS_PORT=6379
JWT_SECRET=your-secret-key-minimum-256-bits
# Optional: Enable AI features
LANGCHAIN4J_ENABLED=true
LANGCHAIN4J_OPENAI_API_KEY=your-openai-api-key

# Optional: Enable WhatsApp integration
WHATSAPP_TWILIO_ENABLED=true
TWILIO_ACCOUNT_SID=your-twilio-account-sid
TWILIO_AUTH_TOKEN=your-twilio-auth-token
```

4. **Run the application:**
```bash
./gradlew bootRun
```

5. **Access the application:**
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- AI Endpoints: http://localhost:8080/api/v1/ai/*
- WhatsApp Endpoints: http://localhost:8080/api/v1/whatsapp/*

## Project Structure

```
spring-boot-template/
├── src/main/java/com/template/core/
│   ├── annotation/       # Custom annotations (RateLimited, etc.)
│   ├── aspect/          # AOP aspects (rate limiting, logging)
│   ├── config/          # Configuration classes
│   │   ├── RedisConfig.java
│   │   ├── SecurityConfig.java
│   │   └── WebConfig.java
│   ├── controller/      # REST controllers
│   │   └── BaseController.java
│   ├── dto/            # Data Transfer Objects
│   │   ├── BaseResponse.java
│   │   └── PageResponse.java
│   ├── entity/         # JPA entities
│   │   └── BaseEntity.java
│   ├── exception/      # Custom exceptions
│   │   ├── BusinessException.java
│   │   ├── GlobalExceptionHandler.java
│   │   └── ResourceNotFoundException.java
│   ├── repository/     # Data repositories
│   ├── security/       # Security components
│   │   ├── JwtTokenProvider.java
│   │   └── JwtAuthenticationFilter.java
│   ├── service/        # Business logic
│   │   ├── BaseService.java
│   │   └── AbstractBaseService.java
│   └── util/           # Utility classes
└── src/main/resources/
    ├── application.yml
    ├── application-local.yml
    └── application-prod.yml
```

## Usage Examples

### Creating a New Entity

```java
@Entity
@Table(name = "products")
@Data
@EqualsAndHashCode(callSuper = true)
public class Product extends BaseEntity {
    
    @Column(nullable = false)
    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    @Column(nullable = false)
    private BigDecimal price;
}
```

### Creating a Service

```java
@Service
@Slf4j
public class ProductService extends AbstractBaseService<Product, ProductDTO, ProductRepository> {
    
    public ProductService(ProductRepository repository) {
        super(repository, Product.class);
    }
    
    @Override
    protected Product mapToEntity(ProductDTO dto) {
        // Map DTO to entity
    }
    
    @Override
    protected Product updateEntity(Product entity, ProductDTO dto) {
        // Update entity with DTO values
    }
}
```

### Creating a Controller

```java
@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "Product management endpoints")
public class ProductController extends BaseController<Product, ProductDTO> {
    
    public ProductController(ProductService service) {
        super(service);
    }
    
    @GetMapping("/search")
    @RateLimited(value = 50, window = 1, timeUnit = TimeUnit.MINUTES)
    public ResponseEntity<BaseResponse<List<Product>>> search(@RequestParam String query) {
        // Custom search implementation
    }
}
```

### Adding Rate Limiting

```java
@PostMapping("/sensitive-operation")
@RateLimited(value = 10, window = 1, timeUnit = TimeUnit.HOURS, perUser = true)
public ResponseEntity<BaseResponse<String>> sensitiveOperation() {
    // This endpoint allows 10 requests per hour per user
}
```

## AI Features (LangChain4j)

### Enabling AI Features

Set the following environment variables:
```bash
LANGCHAIN4J_ENABLED=true
LANGCHAIN4J_OPENAI_API_KEY=your-openai-api-key
```

### AI Endpoints

#### Chat Completion
```bash
POST /api/v1/ai/chat
{
  "message": "Hello, how are you?",
  "temperature": 0.7,
  "maxTokens": 1000
}
```

#### Chat with Memory
```bash
POST /api/v1/ai/chat/{sessionId}
{
  "message": "Remember our previous conversation",
  "useMemory": true
}
```

#### Text Analysis
```bash
# Sentiment Analysis
POST /api/v1/ai/sentiment
"This is a great product!"

# Entity Extraction
POST /api/v1/ai/entities
"John Smith works at Microsoft in Seattle"

# Text Summarization
POST /api/v1/ai/summarize?text=long-text&maxLength=100&style=bullet-points

# Content Moderation
POST /api/v1/ai/moderate
"Content to check for safety"
```

#### Embeddings & Search
```bash
# Generate embeddings
POST /api/v1/ai/embeddings
"Text to embed"

# Batch embeddings
POST /api/v1/ai/embeddings/batch
["Text 1", "Text 2", "Text 3"]
```

#### Advanced AI Features
```bash
# Fact checking
POST /api/v1/ai/fact-check?claim=Earth is flat

# Translation
POST /api/v1/ai/translate?text=Hello World&targetLanguage=Spanish

# Question answering
POST /api/v1/ai/answer?question=What is AI?&context=Artificial Intelligence context

# Text classification
POST /api/v1/ai/classify?text=Sample text&categories=positive,negative,neutral
```

### Custom AI Service

Create your own AI service by extending the base service:

```java
@Service
public class CustomAIService {
    
    private final AIService aiService;
    
    public Mono<String> customAnalysis(String text) {
        GenerationRequest request = GenerationRequest.builder()
                .prompt("Analyze this text: " + text)
                .build();
        
        return aiService.generate(request)
                .map(GenerationResponse::getGeneratedText);
    }
}
```

## WhatsApp Integration

The template supports both Twilio and WhatsApp Business API providers with a unified interface.

### Setup WhatsApp

**Option 1: Twilio (Recommended for Development)**
```bash
# Environment variables
WHATSAPP_TWILIO_ENABLED=true
TWILIO_ACCOUNT_SID=your-account-sid
TWILIO_AUTH_TOKEN=your-auth-token
TWILIO_WHATSAPP_FROM=whatsapp:+14155238886
```

**Option 2: WhatsApp Business API**
```bash
# Environment variables
WHATSAPP_BUSINESS_API_ENABLED=true
WHATSAPP_PHONE_NUMBER_ID=your-phone-number-id
WHATSAPP_ACCESS_TOKEN=your-access-token
WHATSAPP_APP_SECRET=your-app-secret
WHATSAPP_VERIFY_TOKEN=your-verify-token
```

### WhatsApp Endpoints

#### Send Messages
```bash
# Send text message
POST /api/v1/whatsapp/messages/text
{
  "to": "1234567890",
  "message": "Hello from the template!"
}

# Send button message
POST /api/v1/whatsapp/messages/buttons
{
  "to": "1234567890",
  "message": "Choose an option:",
  "buttons": [
    {"id": "option1", "title": "Option 1"},
    {"id": "option2", "title": "Option 2"}
  ]
}

# Send list message
POST /api/v1/whatsapp/messages/list
{
  "to": "1234567890",
  "message": "Select from menu:",
  "buttonText": "View Options",
  "sections": [
    {
      "title": "Main Options",
      "rows": [
        {"id": "item1", "title": "Item 1", "description": "Description 1"},
        {"id": "item2", "title": "Item 2", "description": "Description 2"}
      ]
    }
  ]
}

# Send image message
POST /api/v1/whatsapp/messages/image
{
  "to": "1234567890",
  "imageUrl": "https://example.com/image.jpg",
  "caption": "Check out this image!"
}
```

#### Webhook Endpoints
```bash
# Twilio webhook (for receiving messages)
POST /api/v1/whatsapp/twilio/webhook

# Business API webhook (for receiving messages)
POST /api/v1/whatsapp/webhook
GET /api/v1/whatsapp/webhook?hub.mode=subscribe&hub.verify_token=token&hub.challenge=challenge
```

### Custom WhatsApp Service

```java
@Service
public class CustomWhatsAppService {
    
    private final WhatsAppService whatsAppService;
    
    public Mono<Void> sendWelcomeMessage(String phoneNumber) {
        List<QuickReplyButton> buttons = List.of(
            new QuickReplyButton("start", "Get Started"),
            new QuickReplyButton("help", "Help")
        );
        
        return whatsAppService.sendButtonMessage(
            phoneNumber,
            "Welcome! How can I help you today?",
            buttons
        ).then();
    }
    
    public Mono<Void> processIncomingMessage(WhatsAppMessage message) {
        // Your custom message processing logic
        if (message.getContent().equalsIgnoreCase("help")) {
            return whatsAppService.sendTextMessage(
                message.getFrom(),
                "Here's how I can help you..."
            ).then();
        }
        
        return Mono.empty();
    }
}
```

### Provider Switching

Switch between providers using configuration:
```yaml
whatsapp:
  active-provider: twilio  # or business-api
```

The service automatically uses the configured provider while maintaining the same API interface.

## Configuration

### Database Configuration
Configure in `application.yml` or via environment variables:
```yaml
spring:
  datasource:
    url: ${DATABASE_URL:jdbc:postgresql://localhost:5432/template_db}
    username: ${DATABASE_USERNAME:postgres}
    password: ${DATABASE_PASSWORD:password}
```

### Security Configuration
JWT settings:
```yaml
app:
  jwt:
    secret: ${JWT_SECRET:your-256-bit-secret}
    expiration: ${JWT_EXPIRATION:86400000} # 24 hours
```

### Cache Configuration
Redis cache settings:
```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
```

## API Documentation

Once running, full API documentation is available at:
- JSON: http://localhost:8080/v3/api-docs
- Swagger UI: http://localhost:8080/swagger-ui.html

## Testing

```bash
# Run all tests
./gradlew test

# Run with coverage
./gradlew test jacocoTestReport
```

## Docker

Build and run with Docker:

```bash
# Build image
docker build -t spring-template .

# Run container
docker run -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5432/template_db \
  -e REDIS_HOST=host.docker.internal \
  spring-template
```

## Production Deployment

### Environment Variables
Essential production environment variables:
```bash
SPRING_PROFILES_ACTIVE=prod
DATABASE_URL=<production-db-url>
DATABASE_USERNAME=<db-username>
DATABASE_PASSWORD=<db-password>
REDIS_HOST=<redis-host>
REDIS_PASSWORD=<redis-password>
JWT_SECRET=<strong-secret-key>
```

### Health Checks
- Liveness: `/actuator/health/liveness`
- Readiness: `/actuator/health/readiness`
- Full health: `/actuator/health`

### Monitoring
Prometheus metrics available at `/actuator/prometheus`

## Customization Guide

### Adding New Features
1. Create entity extending `BaseEntity`
2. Create DTO for data transfer
3. Create repository extending `JpaRepository`
4. Create service extending `AbstractBaseService`
5. Create controller extending `BaseController`
6. Add custom business logic as needed

### Modifying Security
- Update `SecurityConfig.java` for endpoint security
- Modify `JwtTokenProvider.java` for token customization
- Adjust rate limiting in `RateLimitAspect.java`

### Database Migrations
Add Flyway migrations to `src/main/resources/db/migration/`:
```sql
-- V1__Create_products_table.sql
CREATE TABLE products (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price DECIMAL(10,2) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    version BIGINT
);
```

## Best Practices

1. **Use DTOs** for API requests/responses
2. **Extend base classes** for common functionality
3. **Apply rate limiting** to protect endpoints
4. **Use caching** for frequently accessed data
5. **Implement circuit breakers** for external services
6. **Write comprehensive tests** for business logic
7. **Use profiles** for environment-specific configs
8. **Monitor application** health and metrics
9. **Document APIs** with OpenAPI annotations
10. **Handle exceptions** globally and consistently

## Troubleshooting

### Common Issues

**Database connection errors:**
- Verify PostgreSQL is running
- Check connection URL and credentials
- Ensure database exists

**Redis connection errors:**
- Verify Redis is running
- Check host and port configuration
- Test connection with `redis-cli`

**JWT errors:**
- Ensure secret key is at least 256 bits
- Check token expiration settings
- Verify token format in requests

## License

This template is open source and available for use in your projects.

## Support

For issues or questions, please check the documentation or create an issue in the repository.