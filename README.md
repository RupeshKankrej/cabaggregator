# **🚗 Cab Aggregator \- Spring Boot Backend Service**

This repository contains the backend service built with Spring Boot, Java, and Maven/Gradle. Its primary function is to act as an **aggregator** and **proxy** for multiple external ride-sharing APIs (Ola, Uber, Rapido, etc.), comparing their fare quotes for a given route and returning the results to the mobile (Flutter) frontend.

## **💡 Architecture & Responsibilities**

The service performs the following key actions:

1. Receives a single POST request with source and destination coordinates (latitude/longitude).  
2. **Google Maps Integration:** Uses the Google Maps API to calculate the definitive trip distance and estimated travel time, which is used as a baseline for the frontend display.  
3. **Redis Caching:** Implements Redis to cache responses from third-party cab providers and Google Maps lookups, significantly reducing latency and external API costs for repeated requests.  
4. Makes parallel, time-sensitive calls to each external ride-sharing provider's API.  
5. Aggregates the responses, normalizes the fare data, and calculates overall trip distance/duration.  
6. Returns a unified, structured JSON response to the Flutter frontend.

## **⚙️ Prerequisites and Setup**

To run this application locally, you need:

* **Java Development Kit (JDK) 17+**  
* **Maven** (if using Maven for the build) or **Gradle** (if using Gradle)  
* A locally running **Redis Server** instance.  
* Access to the external **API Keys** (See Configuration below).

### **1\. Clone the Repository**

git clone \<your-backend-repo-url\>  
cd cab-aggregator

### **2\. Configuration (API Keys & Caching)**

This service requires valid API keys for both ride providers and Google Maps, as well as connection details for Redis.

**Action:** You must configure these details in your src/main/resources/application.yml or via environment variables.

*Example Configuration:*

\# Example settings in application.yml  
\# \--- Caching Configuration \---  
spring:  
  data:  
    redis:  
      host: localhost \# Update if Redis is on a different machine  
      port: 6379

\# \--- Third-Party API Keys \---  
cab-providers:  
  ola:  
    base-url: "\[https://api.olacabs.com/v1\](https://api.olacabs.com/v1)"  
    api-key: "YOUR\_OLA\_API\_KEY\_HERE"  
  uber:  
    base-url: "\[https://api.uber.com/v1.2\](https://api.uber.com/v1.2)"  
    server-token: "YOUR\_UBER\_SERVER\_TOKEN"  
  rapido:  
    base-url: "\[https://api.rapidobike.com/v1\](https://api.rapidobike.com/v1)"  
    client-secret: "YOUR\_RAPIDO\_CLIENT\_SECRET"

\# \--- Mapping Service Key \---  
google:  
  maps:  
    api-key: "YOUR\_GOOGLE\_MAPS\_API\_KEY\_HERE"

## **🚀 How to Run the Application**

The service defaults to running on **port 8080**.

### **Option A: Using Maven/Gradle Wrapper (Development)**

This is the easiest method for local development as it rebuilds and runs in one step.

| Build Tool | Command |
| :---- | :---- |
| **Maven** | mvn spring-boot:run |
| **Gradle** | ./gradlew bootRun |

### **Option B: Running the Executable JAR (Production/Deployment)**

1. **Build the Project:**  
   * mvn clean package (for Maven)  
2. **Run the JAR:**  
   * java \-jar target/cab-aggregator-0.0.1-SNAPSHOT.jar

## **📞 API Endpoints**

The primary endpoint for comparing fares requires an HTTP POST request with a JSON body containing the necessary coordinates.

### **POST /api/v1/compare**

Compares ride fares between the specified origin and destination.

| Detail | Value |
| :---- | :---- |
| **Method** | POST |
| **URL** | http://localhost:8080/api/v1/compare |

#### **Request Body (CompareRequestDTO)**

The request body should be sent as application/json.

{  
    "fromLat": 12.9716,     
    "fromLon": 77.5946,     
    "toLat": 13.0475,       
    "toLon": 77.6067  
}

#### **Successful Response Body (CompareResponseDTO)**

The response returns a list of quotes (fareQuotes) along with overall route information.

{  
    "fareQuotes": \[  
        {  
            "provider": "RAPIDO",  
            "rideType": "Bike",  
            "estimatedFare": 82.83,  
            "distanceInKm": 14.57,  
            "etaSeconds": 161  
        },  
        // ... other quotes  
    \],  
    "distanceInKm": 14.565,  
    "durationInMinutes": 30.31,  
    "timeStamp": 1761482358474  
}  
