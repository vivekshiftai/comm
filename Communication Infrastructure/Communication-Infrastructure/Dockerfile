FROM openjdk:24-slim

# Set working directory
WORKDIR /app

# Install Maven and curl for health checks
RUN apt-get update && apt-get install -y \
    maven \
    curl \
    && rm -rf /var/lib/apt/lists/*

# Copy Maven wrapper and pom.xml
COPY mvnw .
COPY mvnw.cmd .
COPY pom.xml .
COPY .mvn/ .mvn/

# Make mvnw executable
RUN chmod +x mvnw

# Copy source code
COPY src/ src/

# Build the application
RUN ./mvnw clean install -DskipTests

# Expose port
EXPOSE 8080

# Command to run the application
CMD ["./mvnw", "spring-boot:run"] 