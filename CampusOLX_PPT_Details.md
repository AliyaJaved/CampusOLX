# CampusOLX - PPT Details

Use this as slide-by-slide content for your presentation.

## Slide 1: Title Slide
- **Project Name:** CampusOLX
- **Tagline:** Buy, Sell, and Share Study Notes in One Campus Marketplace
- **Team:** (Add team members)
- **Guide/Mentor:** (Add name)

## Slide 2: Problem Statement
- Students struggle to find quality, semester-specific study materials in one trusted place.
- Sharing notes is often informal, unorganized, and hard to monetize fairly.
- There is no dedicated campus-focused platform combining notes discovery, secure purchase, and admin moderation.

## Slide 3: Proposed Solution
- CampusOLX is an Android app for students to upload, discover, buy, and read notes.
- It offers a structured marketplace with categories, search/filter, wishlist, payments, and purchase history.
- Admin controls ensure content quality, user moderation, and platform transparency.

## Slide 4: Objectives
- Build a student-first digital marketplace for study notes.
- Enable student creators to sell/share notes and earn.
- Provide smooth and secure purchase-to-access flow.
- Ensure trust through admin review and policy enforcement.

## Slide 5: Core Features (Student Side)
- User Authentication: Email/Password + Google Sign-In.
- Profile Setup after registration.
- Main feed with real-time Search and Filters.
- Note detail page with pricing and uploader info.
- Wishlist, Purchase flow, Invoice generation.
- My Purchases library with in-app PDF Viewer.
- Upload notes with metadata (subject, semester, price).
- Notifications for important updates.

## Slide 6: Core Features (Admin Side)
- Admin Dashboard as centralized control panel.
- Manage users (suspend/ban if needed).
- Review uploaded notes (approve/reject).
- Manage categories (courses/semesters).
- Publish announcements to all users.
- Track analytics, payments, and refunds.

## Slide 7: Technology Stack
- **Platform:** Android (Kotlin)
- **Backend Services:** Firebase Authentication, Firestore/Realtime DB (as configured), Firebase Storage
- **Content Type:** PDF notes with metadata
- **Build System:** Gradle
- **Architecture:** Activity-based modular flow

## Slide 8: App Workflow
- Splash checks login state and role (student/admin).
- User logs in/registers and completes profile.
- Student browses notes -> views details -> wishlists or buys.
- Successful payment -> invoice generated -> note added to My Purchases.
- Purchased notes open in in-app PDF Viewer.
- Student uploads notes -> pending review -> admin approves to publish.

## Slide 9: Module Breakdown
- **Authentication Module:** Splash, Login, Register, Forgot Password, Profile Setup.
- **Marketplace Module:** Main feed, search/filter, note details.
- **Transaction Module:** Purchase, invoice, wallet/payment handling.
- **Library Module:** My Purchases + PDF viewing.
- **Creator Module:** Upload + My Notes status tracking.
- **Admin Module:** Users, notes, categories, analytics, reports, payments.

## Slide 10: Testing and Validation
- Search and filter behavior tested with runtime logs.
- Semester chips and category filtering validated.
- Wallet deduction and balance refresh checked post-purchase.
- Notification delivery verified across user accounts.
- UI action logs used for debugging setup and flow consistency.

## Slide 11: Security and Moderation
- Authentication-based access control.
- Role-based routing (student vs admin).
- Ban/suspension checks before granting access.
- Admin content approval pipeline to prevent low-quality/unsafe uploads.
- Refund-aware purchase state handling.

## Slide 12: Benefits and Impact
- Centralized note ecosystem for campus students.
- Saves time in discovering relevant study material.
- Encourages peer-to-peer academic contribution.
- Creates earning opportunities for note creators.
- Improves trust via moderation and transparent transactions.

## Slide 13: Future Enhancements
- In-app chat between buyer and seller.
- Recommendation engine based on semester/subject behavior.
- Rating and review system for notes.
- Razorpay/UPI deep integration and transaction analytics.
- Web panel for admin and broader scalability.

## Slide 14: Conclusion
- CampusOLX simplifies academic content sharing with marketplace features and moderation.
- It bridges the gap between students needing notes and students creating value.
- The platform is practical, scalable, and directly useful in campus environments.

## Slide 15: Demo / Thank You
- Live demo flow:
  - Login
  - Browse + Search
  - Note Purchase
  - My Purchases PDF View
  - Upload + Admin Approval
- **Thank You**
- **Q&A**

