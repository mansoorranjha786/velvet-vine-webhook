# Velvet & Vine Webhook Middleware

This repository contains the Ship-to-Smile middleware service for Velvet & Vine. It listens for shipping carrier webhooks, validates signatures, transforms payloads, and dispatches the data to internal loyalty and notification systems.

## Prerequisites

- Java 17+
- Maven

## Running the Application Locally

1. Open your terminal and navigate to the root directory of this project.
2. Start the Spring Boot application using Maven:

```bash
./mvnw spring-boot:run
```

The application will start on port `8080`.

## Testing the Webhooks Locally

We provide two easy ways to test the webhook scenarios: via Postman or via cURL.

### Method 1: Using Postman (Recommended)
1. Open Postman or Insomnia.
2. Click **Import** and select the `sample_payloads.json` file located in the root of this project.
3. This will instantly create a collection named **"Velvet & Vine Webhook Tests"**.
4. Open the collection to find three pre-configured `POST` requests. The URLs, JSON formatted payloads, and strictly calculated `X-Webhook-Signature` HMAC headers are already set up perfectly!
5. Make sure your local server is running and click **Send** on any request to see it in action!

### Method 2: Using cURL
If you prefer the command line, we have provided raw test payloads in the `test-payloads` directory. You can use the following `curl` commands to test the scenarios.

### 1. Success Scenario (Valid Delivery Event)

This simulates a valid delivery event with a correct HMAC signature. The middleware will process this and attempt to call the downstream mock APIs.

```bash
curl -X POST http://localhost:8080/webhooks/shipping \
  -H "Content-Type: application/json" \
  -H "X-Webhook-Signature: $(cat test-payloads/success-delivered-signature.txt)" \
  -d @test-payloads/success-delivered.json
```

### 2. Failure/Ignored Scenario (In-Transit Event)

This simulates a valid webhook, but for an event type that the middleware is configured to ignore (e.g., `in_transit`). You should see a `200 OK` response but notice in the application logs that the event was skipped.

```bash
curl -X POST http://localhost:8080/webhooks/shipping \
  -H "Content-Type: application/json" \
  -H "X-Webhook-Signature: $(cat test-payloads/ignored-in-transit-signature.txt)" \
  -d @test-payloads/ignored-in-transit.json
```

### 3. Invalid Signature Scenario

This simulates a webhook with an invalid HMAC signature. The application will reject the payload and return a `400 Bad Request` or `401 Unauthorized` response to prevent tampering.

```bash
curl -X POST http://localhost:8080/webhooks/shipping \
  -H "Content-Type: application/json" \
  -H "X-Webhook-Signature: wrong-signature-12345" \
  -d @test-payloads/invalid-signature.json
```

## Configuration

By default, the webhook expects the HMAC signature secret to be `velvet-vine-super-secret-key-2024`. This can be overridden using the `WEBHOOK_SECRET` environment variable.

The downstream API URLs can be mocked using the `LOYALTY_API_URL` and `NOTIFICATION_API_URL` properties.

Enjoy integrating Ship-to-Smile!
