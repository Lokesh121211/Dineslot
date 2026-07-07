# DineSlot — No-Wait Restaurant Reservation & Live Table Availability Platform

DineSlot is a Java full stack hackathon project based on PS-80 Restaurant Table-Reservation Map.

## Problem

Restaurants may double-book tables across online, phone, and walk-in channels. DineSlot prevents this using a Java Map-based reservation engine.

## Tech Stack

- Java
- Java HTTP Server
- JDBC
- MySQL
- React CDN
- Bootstrap
- HTML/CSS/JavaScript
- VS Code

## Core Java Collections

### Map

Used to prevent double-booking.

```java
Map<TableSlotKey, Reservation> reservationMap = new ConcurrentHashMap<>();