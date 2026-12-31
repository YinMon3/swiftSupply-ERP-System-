# SwiftSupply ERP System

A Smart Logistics & Supply Chain **ERP System** built with **Java (JDK 21)**, **Spring Boot**, **Maven**, and **MySQL** for managing inventory, warehouses, suppliers, and low-stock alerts.

## Features

- **Inventory & Warehouse Management:** Track products, warehouse locations, and real-time stock levels.
- **Automated Low-Stock Alerts:** Database triggers automatically log low-stock events into the `STOCK_ALERT` audit table when quantities drop below reorder levels.
- **Supplier & Order Workflows:** RESTful API support for authentication, supplier operations, and checkout flows.
- **Database Schema Included:** Ready-to-run SQL setup script (`database_setup.sql`) for creating the `swift_supply_db` database, tables, and triggers.

## Tech Stack

- **Backend:** Java (JDK 21), Spring Boot, Maven (`mvnw`)
- **Database:** MySQL (`swift_supply_db`)
- **Architecture:** RESTful APIs with JSON request/response payloads

## Project Structure

    swiftSupply-ERP-System-/
    ├── swiftSupply/
    │   ├── demo/
    │   │   ├── src/                   # Spring Boot source code & resources
    │   │   ├── pom.xml                # Maven configuration
    │   │   └── mvnw                   # Maven wrapper script
    │   └── database_setup.sql         # MySQL schema, tables, and triggers
    ├── .mvn/wrapper/                  # Root Maven wrapper files
    ├── mvnw / mvnw.cmd                # Root Maven wrapper scripts
    └── .gitignore

## Setup & Run

1. **Clone the repository**

       git clone https://github.com/YinMon3/swiftSupply-ERP-System-.git
       cd swiftSupply-ERP-System-

2. **Set up the MySQL database**
   - Open your MySQL client (or MySQL Workbench) and run `swiftSupply/database_setup.sql` to create `swift_supply_db`, the tables (including `PRODUCT`, `WAREHOUSE`, and `STOCK_ALERT`), and triggers.
   - Update your database URL, username, and password in `swiftSupply/demo/src/main/resources/application.properties`.

3. **Run the application**
   Navigate into the Maven project folder and start Spring Boot:

       cd swiftSupply/demo

   - **macOS / Linux:**

         ./mvnw spring-boot:run

   - **Windows:**

         mvnw.cmd spring-boot:run

4. **Access the app**
   Open your browser or API client (e.g., Postman) and navigate to `http://localhost:8080` (or the port configured in `application.properties`).

## License

This project is intended for educational and portfolio purposes.


