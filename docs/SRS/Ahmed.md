# EventHub – SRS Contributions
**Prepared by: Ahmed**

# Introduction

## Purpose

EventHub is a web-based event management system designed to help users discover events, participate in them, and manage event-related activities.

The system allows approved organizers to create, manage, and submit events for review. It also provides visitors with access to published events and public organizer pages, allowing them to learn more about organizers and explore their completed events.

This document describes the functional and non-functional requirements related to account access, event management, organizer functionality, and the expected evolution of the system.

## Product Scope

EventHub shall provide the following services:

- Allow users to register, log in, and manage their accounts.
- Allow approved organizers to create and manage their own events.
- Allow organizers to submit events for administrator review.
- Allow organizers to manage event information, including descriptions, dates, venues, facilities, images, and ticket categories.
- Allow visitors to browse published events without creating an account.
- Provide a public page for each organizer.
- Display organizer information and completed events on public organizer pages.
- Allow administrators to review submitted events and control their publication.

The system aims to simplify event discovery and management by providing visitors, participants, organizers, and administrators with the functionality appropriate to their roles.

## Product Perspective and External Systems

EventHub is a web-based application consisting of a frontend interface, a backend application, and a database. Users interact with the system through a web browser.

The system depends on the following external systems and components:

| External System | Purpose | Information Exchanged |
|---|---|---|
| Web Browser | Provides access to the EventHub interface. | User requests, form submissions, and displayed pages. |
| MySQL Database | Stores and retrieves application data. | User accounts, organizer information, events, venues, and related records. |
| Email Service | Supports communication with users through email. | Recipient email addresses and message content. |

The system shall communicate with the database to store and retrieve application information. It shall use an email service when sending system-generated messages.

## General Constraints

- Users shall access EventHub through a supported web browser.
- Users shall have an internet connection to access the system.
- Users shall only access functionality permitted by their assigned roles.
- Only approved organizers shall be allowed to submit events for administrator review.
- Organizers shall only manage events associated with their accounts.
- Visitors shall be able to browse publicly available events and organizer pages without creating an account.
- Only information intended for public access shall be displayed on public pages.

# Functional Requirements

## Accounts and Authentication

**Account Registration**

The system shall allow new users to create an account by providing their required registration information, including their full name, email address, and password.

**User Login**

The system shall allow registered users to log in using their registered email address and password.

**Password Requirements**

The system shall require passwords to contain at least eight characters, including at least one uppercase letter, one lowercase letter, and one number.

**Account Access**

The system shall restrict access to account-specific features according to the user's assigned role and permissions.

**User Profile Management**

The system shall allow registered users to view and update the profile information they are permitted to modify.

## Event and Organizer Management

**Event Creation**

The system shall allow approved organizers to create events by providing the required event information, including the event name, description, date, and other relevant details.

**Event Information Management**

The system shall allow organizers to manage the information of events associated with their accounts.

**Event Updates**

The system shall allow organizers to update their own events, subject to the event's current status and system permissions.

**Event Submission**

The system shall allow organizers to submit created events for administrator review before publication.

**Event Categories**

The system shall allow organizers to create one or more ticket categories for an event.

Each ticket category shall include a category name, ticket price, and available capacity.

**Venue Management**

The system shall allow organizers to provide venue information for their events, including the venue name and location.

**Event Facilities**

The system shall allow organizers to provide information about the facilities and features available at their event venues.

**Event and Venue Images**

The system shall allow organizers to upload images for their events and venues.

The system shall accept PNG, JPG/JPEG, GIF, and WEBP image formats, with a maximum file size of 5 MB per image.

**Organizer Event Ownership**

The system shall ensure that organizers can manage only events associated with their own accounts.

## Public Organizer Page

**Public Organizer Profile**

The system shall provide a publicly accessible page for each organizer.

**Organizer Information Display**

The public organizer page shall display the organizer's name and available public profile information.

**Completed Events Display**

The public organizer page shall display the organizer's completed events.

**Event Information Access**

The system shall allow visitors to open completed events displayed on an organizer's public page and view their available public information.

**Public Access**

The system shall allow visitors to access public organizer pages without logging in.

**Privacy Protection**

The system shall prevent private account information from appearing on public organizer pages.

# Non-Functional Requirements

## Organizational Requirements

**Development Process**

The development team shall follow an agreed development process to organize tasks, assign responsibilities, and track project progress.

**Version Control**

The development team shall use GitHub to manage source code, track changes, and support collaboration.

**Code Review**

The development team shall review code changes through pull requests before merging them into the main branch.

**Documentation**

The development team shall maintain documentation describing the system requirements, architecture, database structure, and interfaces.

**Requirement Consistency**

The development team shall maintain consistent terminology, formatting, and requirement descriptions throughout the SRS document.

## External Requirements

**Personal Data Protection**

The system shall handle users' personal information in accordance with applicable Egyptian data protection legislation.

**Browser Compatibility**

The system shall support the web browsers agreed upon and documented by the development team.

**Database Dependency**

The system shall depend on the availability of its configured database to store and retrieve application information.

**Email Service Dependency**

The system shall depend on an available email service when sending system-generated email messages.

**Public Information Privacy**

The system shall prevent private user and organizer account information from being exposed through publicly accessible pages.

# System Evolution

## Assumptions and Dependencies

- Users are expected to have an internet-connected device and a supported web browser.
- Users are expected to provide accurate account and profile information.
- Organizers are expected to provide accurate event and venue information.
- Organizers are responsible for managing the events associated with their accounts.
- Administrators are responsible for reviewing submitted events.
- The system depends on the availability of its database and hosting environment.
- The system may require additional features and integrations as the number of users, organizers, and events increases.

## Expected Changes

Future versions of EventHub may include:

- Additional account management and password recovery features.
- More event categories and ticket management options.
- Enhanced organizer profiles with additional public information.
- Improved organizer pages with filtering and browsing options for completed events.
- Additional organizer statistics and event performance information.
- Improved venue and facility management features.
- Improved image storage and management as the number of uploaded images increases.
- Integration with additional external services.
- Improvements to event discovery and organizer management functionality.
