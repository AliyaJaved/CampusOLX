# CampusOLX - Project Components & Working Flow

This document outlines the complete architecture, components, features, and the working flow of the **CampusOLX** Android Project.

## 1. Authentication & Onboarding Components
These activities handle user identity, security, and account creation.
- **SplashActivity**: The entry point of the app. It displays a splash screen, checks if the user is already logged in (via Firebase or SharedPreferences for Admin), checks if the account is banned, and routes the user to either `LoginActivity`, `MainActivity`, or `AdminDashboardActivity`.
- **LoginActivity**: Handles user authentication. It supports Email/Password login and Google Sign-In. It also contains hardcoded credentials (`aliya@gmail.com`) to route directly to the Admin panel. Includes a "Forgot Password" link and an "Eye" toggle for password visibility.
- **RegisterActivity**: Allows new users to create an account using Email/Password.
- **ForgotPasswordActivity**: Handles password recovery using Firebase Authentication password reset emails.
- **ProfileSetupActivity**: After a successful registration or first-time Google Sign-In, users are routed here to complete their profile (e.g., setting Name, Course, Semester) before accessing the main feed.

## 2. Core Student Features
These activities make up the main user-facing application for students reading and sharing notes.
- **MainActivity**: The core dashboard for students. It displays a feed of available notes, allows searching/filtering, and provides navigation to other segments of the application.
- **NoteDetailActivity**: Displays detailed information about a specific note, including description, price, and uploader info. Includes actions to "Buy Now" or "Add to Wishlist".
- **UploadActivity**: Allows students to upload their own study materials (PDFs) to sell or share with others, specifying metadata like subject, semester, and price.
- **PdfViewerActivity**: An in-app PDF viewer that allows users to read the notes they have successfully purchased.
- **NotificationActivity**: Displays system notifications, announcements, or updates regarding a user's uploaded notes/purchases.

## 3. E-commerce & Storage Components
These activities handle transactions, library management, and saving notes.
- **WishlistActivity**: Shows a list of notes the user has bookmarked or saved for later.
- **PurchaseActivity**: The checkout and payment gateway flow for purchasing a premium note.
- **MyPurchasesActivity**: A library/dashboard showing all the notes the student has successfully purchased. Grants access to view the actual PDFs.
- **InvoiceActivity**: Generates and displays a digital receipt/invoice after a successful purchase.
- **MyNotesActivity**: Displays the list of notes the current user has uploaded to the platform, typically showing their approval status.

## 4. Admin Management Panel
These activities are restricted to the platform administrator to enforce moderation, manage data, and view analytics.
- **AdminDashboardActivity**: The main hub for the admin. It provides navigation to all administrative modules.
- **AdminUsersActivity**: Allows the admin to view all registered users and enforce moderation (e.g., applying temporary suspensions or permanent bans).
- **AdminNotesActivity**: Allows the admin to review all notes uploaded by students to either approve them (making them visible on the main feed) or delete them.
- **AdminCategoriesActivity**: Lets the admin dynamically add or remove categories, such as new semesters or courses.
- **AdminAnnouncementsActivity**: Allows the admin to broadcast global announcements to all students.
- **AdminAnalyticsActivity**: Displays high-level analytics (e.g., total sales, active users, number of notes uploaded).
- **AdminReportsActivity**: Manages user reports or reviews about specific notes or content.
- **AdminPaymentsActivity**: Tracks user payments, oversees transaction statuses, and handles refunds (which in turn re-enables the "Buy Now" button for the respective student).

---

## Working Flow of the Project

### Phase 1: Launch & Authentication
1. **App Launch**: The user opens the app and sees the **SplashActivity**.
2. **Session Verification**: 
   - If an Admin is saved in local preferences, they are sent to the **AdminDashboardActivity**.
   - If a Student is logged in via Firebase, their ban status is checked. If clear, they go to **MainActivity**.
   - If no one is logged in, they are sent to **LoginActivity**.
3. **Login / Register**: 
   - A new user clicks "Register", goes to **RegisterActivity**, creates an account, and is then prompted to complete their profile in **ProfileSetupActivity**.
   - Existing users log in via **LoginActivity**.

### Phase 2: Student Experience (Buying & Selling)
1. **Browsing**: The student lands on **MainActivity**. They can browse notes categorized by semester or subject.
2. **Viewing a Note**: Clicking a note opens **NoteDetailActivity**. From here, a student can add it to their wishlist (**WishlistActivity**) or purchase it.
3. **Purchasing**: Clicking "Buy" opens **PurchaseActivity**. After successful payment, an invoice is shown via **InvoiceActivity**. The note is permanently added to **MyPurchasesActivity**, where they can tap it to read the content in **PdfViewerActivity**.
4. **Uploading**: If a student wants to sell notes, they go to **UploadActivity**, attach a PDF, and submit it. The note goes into a pending state visible in **MyNotesActivity** until approved by the admin.

### Phase 3: Admin Moderation
1. **Content Approval**: The admin logs in using specific credentials and lands on the **AdminDashboardActivity**.
2. **Reviewing Uploads**: The admin navigates to **AdminNotesActivity** to review newly uploaded notes from students. They can approve them (making them live on `MainActivity`) or reject them.
3. **User Management**: The admin can visit **AdminUsersActivity** to suspend or ban users who violate platform rules. They can use **AdminCategoriesActivity** to ensure the app stays up-to-date with the latest curriculum structures.
4. **Monitoring Growth**: The admin checks **AdminAnalyticsActivity** and **AdminPaymentsActivity** to monitor revenue, successful transactions, and handle any refund requests.
