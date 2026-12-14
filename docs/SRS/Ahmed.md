# Ahmed – Events, Authentication and Public Organizer Page

## 2. Introduction

### 2.1 Purpose

EventHub is an online event management system that allows visitors to discover events and allows registered users to participate in them.

The system provides services for account registration, email verification, login, event creation, event management, and public event browsing.

EventHub also provides organizers with a public page where visitors can learn about the organizer and view their completed events.

The purpose of this document is to define the functional and non-functional requirements of EventHub and describe the services that the system shall provide to its users.

### 2.2 Product Scope

EventHub shall provide the following main services:

- Account registration and authentication.
- Email verification using a temporary verification code.
- User login and profile management.
- Event creation and submission by approved organizers.
- Event information management, including event descriptions, dates, images, venues, facilities, and ticket categories.
- Public browsing of published events.
- Public organizer pages displaying organizer information and completed events.
- Event image and venue image uploading.
- Event review and approval by administrators.

The system aims to simplify event discovery and management by providing visitors, participants, organizers, and administrators with services appropriate to their roles.

### 2.3 Product Perspective and External Systems

EventHub is a web-based system that operates through a web browser.

The system consists of a frontend interface, a backend application, and a database.

The backend communicates with external email services to send account verification messages.

| External system | Purpose | Information exchanged |
|---|---|---|
| Email service | Sends account verification messages | Recipient email address, verification code, and message content |
| Web browser | Allows users to access EventHub | User requests and displayed pages |
| MySQL database | Stores application information | User accounts, events, venues, and related records |

The email service shall deliver verification messages to the email addresses supplied during registration.

The web browser shall display the system pages and allow users to interact with the available services.

### 2.4 General Constraints

- Users shall access EventHub through a supported web browser.
- Users shall have an internet connection to access the online system.
- Users shall verify their email addresses before logging in.
- Only approved organizers shall be allowed to submit events.
- Visitors shall be able to browse publicly available events without creating an account.

---

## 6.1 Functional Requirements

### FR-A – Accounts and Authentication

**FR-A1 – Account Registration**

The system shall allow a new user to create an account by providing their full name, email address, password, and required registration information.

**FR-A2 – Email Verification**

The system shall send a six-digit verification code to the email address provided during registration.

**FR-A3 – Verification Code Expiration**

The system shall expire each email verification code after 10 minutes.

**FR-A4 – Verification Attempts**

The system shall allow a maximum of five incorrect attempts when entering an email verification code.

**FR-A5 – Verification Lockout**

The system shall reject further attempts using the same verification code after five incorrect entries and require the user to request a new code.

**FR-A6 – Resending Verification Codes**

The system shall allow a user to request a new verification code once every 60 seconds.

**FR-A7 – User Login**

The system shall allow a user with a verified email address to log in using their registered email address and password.

**FR-A8 – Password Requirements**

The system shall require passwords to contain at least eight characters, including at least one uppercase letter, one lowercase letter, and one number.

---

### FR-E – Event Management

**FR-E1 – Create Events**

The system shall allow an approved organizer to create an event by entering its name, description, start date, end date, and required event information.

**FR-E2 – Update Events**

The system shall allow an organizer to update the information of events they own, subject to the event's current status.

**FR-E3 – Submit Events**

The system shall allow an organizer to submit a created event for administrator review.

**FR-E4 – Event Categories**

The system shall allow an organizer to add one or more ticket categories to an event, including each category's name, price, and available capacity.

**FR-E5 – Venue Information**

The system shall allow an organizer to provide the venue name, location, and optional venue image for an event.

**FR-E6 – Event and Venue Images**

The system shall allow an organizer to upload event and venue images in PNG, JPG, GIF, or WEBP format, with a maximum file size of 5 MB per image.

**FR-E7 – Public Organizer Page**

The system shall provide a public organizer page displaying the organizer's organization name, available profile information, and completed events.

---

## 6.2 Non-Functional Requirements

### Organizational Requirements

**NFR-O1 – Development Process**

The development team shall follow the agreed project development process and maintain the project documentation.

**NFR-O2 – Version Control**

The development team shall use GitHub to manage source code and track changes.

**NFR-O3 – Code Review**

The development team shall review code changes through a pull request before merging them into the main branch.

**NFR-O4 – Documentation**

The development team shall maintain documentation describing the system requirements, architecture, database, and interfaces.

**NFR-O5 – Requirement Consistency**

The development team shall use consistent requirement numbering and the same documentation format throughout the SRS document.

### External Requirements

**NFR-X1 – Personal Data Protection**

The system shall handle users' personal information in accordance with applicable Egyptian personal data protection legislation.

**NFR-X2 – Email Service**

The system shall use an email service capable of sending account verification messages to users.

**NFR-X3 – Browser Compatibility**

The system shall support the agreed web browsers listed in the system's hardware and software requirements.

**NFR-X4 – Data Privacy**

The system shall not display private account information on publicly accessible event or organizer pages.

---

## 8. System Evolution

### 8.1 Assumptions

The following assumptions were considered during the design of EventHub:

- Users shall have access to an internet-connected device and a supported web browser.
- Users shall provide valid email addresses to register.
- The email service shall be available when verification messages are required.
- Organizers shall provide accurate event and venue information.
- Administrators shall be responsible for reviewing submitted events.
- The system may require additional services and features as the number of users and events increases.

### 8.2 Expected Changes

The system may be extended in the future to support the following changes:

- Integration with additional email service providers.
- Additional authentication and account recovery options.
- More event categories and venue management features.
- Enhanced organizer profiles, including additional organization information and statistics.
- Additional public organizer page features, such as event filtering and improved event history.
- Improved image storage and management as the number of uploaded images increases.
- Additional integrations with external services as the system evolves.
