# Hospital Chatbot - Basic Version

Tech: HTML/CSS/JS (frontend) + Spring Boot (backend) + MySQL (database)
No AI/Python — doctor suggestion is done with simple keyword matching in Spring Boot.

## Folder Structure
```
hospital-chatbot/
├── database/
│   └── setup.sql              <- run this first in MySQL
├── springboot-backend/        <- Spring Boot Maven project
└── frontend/
    └── index.html             <- open this in browser
```

## SETUP STEPS

### 1. Database
Open MySQL (Workbench / CLI) and run:
```
database/setup.sql
```
This creates `hospital_db` with sample doctors + schedules.

### 2. Spring Boot Backend
Open `springboot-backend/src/main/resources/application.properties`
and set your MySQL password:
```
spring.datasource.password=YOUR_MYSQL_PASSWORD
```

Then run:
```bash
cd springboot-backend
mvn spring-boot:run
```

It should start on **http://localhost:8080**

Test it:
```
GET http://localhost:8080/api/chat/health
```
Should return: "Spring Boot Hospital Chatbot Running!"

### 3. Frontend
Just double-click `frontend/index.html` to open it in your browser.
(No server needed for frontend — it's a static file.)

## How to Use
Type symptoms like:
- "I have skin rashes and itching" → Dermatologist
- "I have chest pain" → Cardiologist
- "I have joint pain" → Orthopedic
- "I have a headache" → Neurologist
- "I have fever and cold" → General Physician

The bot will show matching doctor(s), whether available today, and their
full weekly schedule.

## Requirements
- Java 17+
- Maven
- MySQL 8+

## Notes
- Keyword matching logic is in `ChatService.java` (SYMPTOM_MAP) — easy to
  extend with more keywords/specializations.
- To add more doctors, insert rows into `doctors` and `doctor_schedule`
  tables directly.
