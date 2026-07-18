# MotorPH Employee App

A Java Swing desktop application developed for the MO-IT103 Computer Programming 2 course. The system allows users to manage employee records and process payroll using CSV-based data storage. It includes employee record management, payroll computation, report generation, and CSV export to a user-selected location.

This project was developed by **Group 10**.

---

# Team Details

| Name | Role |
|------|------|
| Rowell C. Verdejo | Project Manager, Lead Developer, QA, Documentation |
| Chandyll Park | Developer, UI/UX, QA, Documentation |
| Venn Harold Cacao | UI/UX, Documentation |
| Anne Margarette Pascual | Developer, Documentation |
| Rosella Fabillar | Developer, QA, Documentation |

---

# Overview

The MotorPH Employee App simulates an employee management and payroll processing system for MotorPH.

The application provides two user roles:

- Employee
- Payroll Staff

Employee information and attendance records are stored using CSV files. The application allows payroll staff to maintain employee records, compute payroll, generate reports, and export reports as CSV files to any folder selected by the user.

---

# Features

## Authentication

- Secure login
- Role-based access
- Employee account
- Payroll Staff account

---

## Employee Module

Employees can:

- Log in to the system
- Search employee records
- View employee information

---

## Employee Records Management

Payroll Staff can:

- Add employee records
- Update employee information
- Delete employee records
- Search employees
- View employee details
- Validate employee inputs
- Prevent duplicate employee numbers

---

## Payroll Processing

Payroll Staff can:

- Compute payroll for an individual employee
- Compute payroll for all employees
- View payroll summaries
- Generate salary reports
- Calculate government deductions

---

## Report Export

The application supports exporting reports as CSV files.

Users can export:

- Salary Report
- Payroll Summary Report

Unlike the previous implementation, users can now choose their preferred save location before exporting the generated report.

---

# System Workflow

1. User logs in using valid credentials.
2. The system validates the user account.
3. Employee and attendance records are loaded from CSV files.
4. The appropriate dashboard is displayed based on the user's role.
5. Payroll Staff may manage employee records or process payroll.
6. Payroll reports are generated.
7. Users choose the folder where reports will be saved.
8. Reports are exported as CSV files.

---

# Repository Structure

```
MotorPH-Employee-App
│
├── src
│   └── main
│       ├── java
│       │   ├── attendance
│       │   ├── authentication
│       │   ├── employee
│       │   ├── gui
│       │   ├── payroll
│       │   ├── utilities
│       │   └── Main.java
│       │
│       └── resources
│           ├── employee_database.csv
│           └── employee_attendance.csv
│
├── README.md
└── pom.xml
```

---

# Technologies Used

- Java
- Java Swing
- Apache Commons CSV
- Maven
- Java Collections Framework
- Java Time API

---

# Dependencies

```
org.apache.commons:commons-csv
```

---

# How to Run

1. Clone the repository.

```
git clone https://github.com/Lambda-luminaries/MotorPH-Employee-App.git
```

2. Open the project using IntelliJ IDEA.

3. Allow Maven to download the required dependencies.

4. Run **Main.java**.

5. Log in using the appropriate user credentials.

6. Access the Employee or Payroll Staff module.

7. Generate reports and choose your preferred folder when exporting CSV files.

---

# Key Modules

### Authentication

Handles user login and role validation.

### Employee Module

Displays employee information and search functionality.

### Employee Records

Handles adding, updating, deleting, and searching employee records.

### Payroll Module

Processes payroll computations and generates payroll reports.

### Utilities

Provides reusable helper classes for CSV handling and parsing.

---

# Data Files

The application uses CSV files located inside the **resources** folder.

### employee_database.csv

Contains employee information including:

- Employee Number
- Name
- Birthday
- Position
- Status
- Basic Salary
- Allowances
- Hourly Rate

### employee_attendance.csv

Contains attendance records including:

- Employee Number
- Date
- Time In
- Time Out

---

# Output

The application generates:

- Payroll Summary Report
- Salary Report

Reports are exported as CSV files and can be saved to any folder selected by the user.

---

## Project Documents

- **[Test Case Document](https://docs.google.com/spreadsheets/d/1UZaDSv_c6gxDkmsxxrLilyE6BxBIdqN7xQVDUqFtm6E/edit?usp=sharing)**  
  Contains the system test cases, expected results, and actual results.

- **[Change Request Document](https://docs.google.com/spreadsheets/d/10g4Tex5NPvGETDnIYc0wDUqFZLo0E3eby0a1aUc9Q0s/edit?usp=sharing)**  
  Contains the approved change requests implemented during the project.

  ---

# Future Improvements

- Database integration
- Password encryption
- Advanced search and filtering
- Dashboard analytics
- Report printing (PDF)
- User account management

---

# License

This project was developed for educational purposes as part of the **MO-IT103 Computer Programming 2** course.
