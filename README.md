# RentIQ – Vehicle Rental Management System

RentIQ is a Java-based Vehicle Rental Management System designed to simplify the process of managing vehicles, customers, and rental bookings. It provides separate functionalities for administrators and customers through a console-based interface.

The application uses Java, JDBC, and MySQL to manage vehicle information, customer accounts, and rental transactions while maintaining persistent data in a relational database.

---

## Features

### 1. User Management
- Customer registration and login.
- Administrator login.
- Secure password storage using password hashing.
- Role-based access for administrators and customers.

### 2. Vehicle Management
- Add new vehicles.
- Update vehicle details.
- Remove vehicles.
- View available vehicles.
- Search vehicles using different criteria.
- Sort vehicles based on selected attributes.
- Compare vehicles.

### 3. Vehicle Availability
- Manage vehicle availability status.
- Display vehicles available for rent.
- Update availability based on booking operations.

### 4. Rental Booking Management
- Book vehicles for selected rental dates.
- Check vehicle availability before booking.
- Prevent overlapping bookings.
- View booking history.
- Cancel eligible bookings.
- Manage booking status.

### 5. Recently Viewed Vehicles
- Maintain a history of recently viewed vehicles.
- Avoid duplicate entries.
- Store recently viewed information persistently.
- Retrieve recently viewed vehicles across login sessions.

### 6. Database Management
- Store application data in MySQL.
- Use JDBC for database connectivity.
- Perform CRUD operations.
- Maintain relationships using primary keys and foreign keys.

---

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Core application development |
| MySQL | Relational database management |
| JDBC | Database connectivity |
| Maven | Project and dependency management |
| Git & GitHub | Version control and collaboration |

---

## Project Structure

```text
RentIQ-Java/
│
├── backend-java/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/rentiq/
│   │   │   │       ├── config/
│   │   │   │       ├── database/
│   │   │   │       ├── model/
│   │   │   │       ├── service/
│   │   │   │       └── ui/
│   │   │   │
│   │   │   └── resources/
│   │   │
│   │   └── test/
│   │
│   ├── pom.xml
│   └── mvnw.cmd
│
├── database/
│   ├── schema.sql
│   └── sample-data.sql
│
└── README.md
```

*Note: The package and file structure may vary slightly depending on the latest project implementation.*

---

## Database Design

RentIQ uses **MySQL** as its database management system.

**Database Name:** `rentiq_db`

The database maintains information related to:

- Users and administrator accounts.
- Vehicles and their details.
- Rental bookings.
- Recently viewed vehicles.
- Other application-related records.

### Database Operations

The application uses JDBC to communicate with MySQL and performs the following operations:

- **Create:** Add customers, vehicles, and bookings.
- **Read:** Retrieve vehicle, customer, and booking information.
- **Update:** Modify vehicle details and booking statuses.
- **Delete:** Remove eligible records.

Foreign keys maintain relationships between related tables, while constraints help preserve data integrity.

---

## Application Workflow

```text
             START
               |
               v
        Application Launch
               |
               v
          Main Menu
               |
        +------+------+
        |             |
        v             v
     Admin         Customer
     Login          Login
        |             |
        v             v
   Admin Menu    Customer Menu
        |             |
        v             v
 Vehicle Management  Browse Vehicles
 Booking Management  Search Vehicles
 User Management     Book Vehicles
                     Booking History
                     Recently Viewed
        |             |
        +------+------+
               |
               v
        MySQL Database
               |
               v
              END
```

---

## Prerequisites

Before running RentIQ, ensure the following are installed:

1. Java Development Kit (JDK).
2. MySQL Server.
3. MySQL Workbench (recommended for database management).
4. Git (optional, for cloning the repository).

---

## Installation and Setup

### 1. Clone the Repository

```bash
git clone https://github.com/arorakhushal23/RentIQ-Java.git
```

Navigate to the project directory:

```bash
cd RentIQ-Java
```

### 2. Configure MySQL

1. Start your MySQL Server.
2. Open MySQL Workbench.
3. Execute the SQL scripts provided in the `database` folder.
4. Create and initialize the `rentiq_db` database.
5. Configure the database connection details in the application configuration.

### 3. Configure Database Connection

Update the database connection settings according to your MySQL installation.

Provide the appropriate:
- Database URL.
- MySQL username.
- MySQL password.

### 4. Run the Application

Navigate to the Java backend directory:

```bash
cd backend-java
```

Run the application using Maven:

```bash
.\mvnw.cmd exec:java
```

The RentIQ console application will start.

---

## Application Interface

RentIQ provides a menu-driven console interface that allows administrators and customers to access their respective functionalities.

Users can navigate through the available options by entering the corresponding menu numbers.

---

## Version Control

The project uses Git for source code management and GitHub for repository hosting.

Repository: https://github.com/arorakhushal23/RentIQ-Java