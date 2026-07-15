# Blob Drive

A modern, fullstack Google Drive-like application for secure, effortless file storage and sharing.

## Tech Stack

- **Frontend:** React (Vite), framer-motion, CSS Modules
- **Backend:** Java Spring Boot 3.5, Spring Data MongoDB, Spring Security, JWT, Azure Blob Storage

## Project Structure

```
Blob_Drive_Spring/
├── backend/          # Java Spring Boot backend
│   ├── src/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── ...
├── frontend/         # React (Vite) frontend
│   ├── src/
│   ├── package.json
│   └── ...
└── README.md
```

## Getting Started

### Prerequisites

- Java 17+
- Node.js (v16+ recommended)
- MongoDB instance (local or cloud)
- Azure Blob Storage account (for file storage)

### Setup

#### 1. Configure backend environment variables

Set these environment variables before running the backend:

```
MONGODB_URI=mongodb://localhost:27017/blobdrive
JWT_SECRET=your-secret-key
AZURE_STORAGE_CONNECTION_STRING=your-azure-connection-string
AZURE_STORAGE_CONTAINER_NAME=your-container-name
```

#### 2. Run the backend

```bash
cd backend
./mvnw spring-boot:run
```

Backend runs at: **http://localhost:5000**

#### 3. Install frontend dependencies & run

```bash
cd frontend
npm install
npm run dev
```

Frontend runs at: **http://localhost:5173**

## Features

- User authentication (sign up, sign in)
- Upload, preview, and manage files
- Public and private file sharing with unique links
- Beautiful, animated UI with modern design
- Secure backend with Spring Boot, Spring Security, and MongoDB
- Azure Blob Storage integration for file storage

---

**Blob Drive** — Your files, anywhere. Secure. Effortless. Modern.
