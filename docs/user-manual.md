<title>User Manual — Smart Employee Management System</title>
> This guide is for **employees** and **managers**. Administrators should also refer to the Admin Manual.
> System URL: `https://sems.thdc..co.in` (contact IT for your organisation's URL)

--- action/roles

## 1 Getting Started

### 1.1 First Login
1. Open the SEMS login page
2. Enter your **username** and **password** (provided by HR/IT)
3. Click **Sign in**
4. On first login, you may be prompted to **enroll your face** for attendance check-in

### 1.2 Dashboard
After login you land on the **Dashboard** which shows:
- Your attendance summary for today / this week / this month
- Pending leave requests
- Recent notifications
- Quick-action buttons for common tasks

### 1.3 Logging Out
Click your **profile icon** (top-right) → **Sign out**. Your session is invalidated immediately.

--- action/roles

## 2 Profile Management

### 2.1 Viewing Your Profile
**Dashboard** → Click your name or **Profile** in the sidebar.

### 2.2 Editing Your Profile
1. Navigate to **Settings → My Profile**
2. Update fields: phone, emergency contact
3. Click **Save Changes** — changes are saved immediately

### 2.3 Changing Your Password
1. Navigate to **Settings → Change Password**
2. Enter your **current password**
3. Enter a **new password** (min. 8 characters, must include a number)
4. Confirm the new password
5. Click **Update Password**

--- action/roles

## 3 Attendance Recording

### 3.1 Check-In via Face Recognition
> Check-in captures your identity using your enrolled face profile. Liveness detection prevents photo-spoofing.

1. Navigate to **Attendance**
2. Click **Check In**
3. Allow camera access when prompted
4. Look directly at the camera; do not wear sunglasses or heavy accessories
5. Blink once when requested (liveness check)
6. System confirms: *"Check-in recorded at HH:MM:SS"*

### 3.2 Check-Out
1. Navigate to **Attendance**
2. Click **Check Out**
3. Follow the same face verification process as check-in
4. System confirms your total hours worked for the day

### 3.3 Viewing Attendance Records
**Attendance** → **My Records** tab shows a calendar view with colour-coded days:
- 🟢 Green — Present (on time)
- 🟡 Yellow — Late
- 🔴 Red — Absent
- 🔵 Blue — Leave

Click any day to see check-in/check-out times, duration, and device used.

### 3.4 Requesting Regularisation
> If you missed marking attendance, you can request a correction.

1. Navigate to **Attendance** → **My Records**
2. Click **Request Regularisation** on the affected day
3. Provide a **reason** for the missed attendance
4. Submit — your manager will review and approve/reject

--- action/roles

## 4 Leave Management

### 4.1 Viewing Your Leave Balance
Navigate to **Leave** → **My Balances**. Each leave type shows:
- **Entitled** — total days allocated for the year
- **Used** — days already taken
- **Pending** — days awaiting approval
- **Available** — remaining usable days

### 4.2 Applying for Leave
1. Navigate to **Leave** → **Apply for Leave**
2. Select **Leave Type** (CL, PL, SL, etc.)
3. Choose **Start Date** and **End Date**
4. Toggle **Half Day** if applicable
5. Write a brief **Reason**
6. Click **Submit**
7. Your request enters the approval chain — you'll be notified when decisions are made

### 4.3 Half-Day Leave
Enable the **Half Day** toggle. Select which session (Morning/Afternoon) — configured by your organisation.

### 4.4 Leave Calendar
Navigate to **Leave** → **Calendar** to see:
- Company holidays (marked in grey)
- Your approved leaves (blue)
- Pending requests (striped blue)
- Team members' approved leaves (light blue, manager view only)

### 4.5 Cancelling a Leave Request
1. Navigate to **Leave** → **My Requests**
2. Find the pending request
3. Click **Cancel** — the request is immediately withdrawn

### 4.6 Viewing Leave Status
All your requests appear in **Leave** → **My Requests** with statuses:
- **Pending** — awaiting manager approval
- **Approved** — confirmed; balance deducted
- **Rejected** — not approved; balance unchanged
- **Cancelled** — withdrawn by you

--- action/roles

## 5 Notifications

### 5.1 In-App Notifications
The **bell icon** (top-right) shows a badge with unread count.

Click the bell to open the notification panel:
- Each notification shows title, body, and timestamp
- Click a notification to open the relevant page
- Click the **three dots** menu to mark as read or delete

### 5.2 Notification Types
| Notification | When you receive it |
|---|---|
| Leave Request Submitted | After you submit a leave request |
| Leave Approved/Rejected | When your manager decides your request |
| Leave Reminder | 1 day before approved leave starts |
| Attendance Alert | Missed check-in reminder |
| Profile Update | Admin updates your profile |

### 5.3 Marking as Read
- **Single**: click the notification or the ✓ button
- **All**: click **Mark all as read** at the top of the panel

--- action/roles

## 6 Reports (Manager View)

### 6.1 Team Attendance Report
Manager: Navigate to **Reports** → **Attendance**
- Select date range (this week, this month, custom)
- View each team member's check-in/out times, total hours, late count
- Export to **PDF** or **Excel**

### 6.2 Team Leave Report
Manager: Navigate to **Reports** → **Leave**
- Select department and date range
- See each employee's leave taken vs. entitled, by type
- Export to **PDF** or **Excel**

--- action/roles

## 7 Face Enrollment (First-Time Setup)

> Face enrollment is required for attendance check-in. Your face is stored as a numerical vector, not an image.

1. Navigate to **Settings** → **Face Enrollment**
2. Click **Start Enrollment**
3. Allow camera access
4. Hold your face steady in the oval guide — ensure good lighting
5. Click **Capture** — system evaluates image quality
6. If quality is acceptable, click **Confirm**; otherwise re-take
7. System confirms: *"Face enrolled successfully"*

You can update your enrolled face at any time from the same page.

--- action/roles

## 8 Keyboard Shortcuts

| Shortcut | Action |
|---|---|
| `Ctrl + K` | Open global search |
| `G then D` | Go to Dashboard |
| `G then E` | Go to Employees |
| `G then A` | Go to Attendance |
| `G then L` | Go to Leave |
| `Esc` | Close dialogs/panels |

--- action/roles

## 9 Troubleshooting

| Issue | Solution |
|---|---|
| Camera not working | Allow camera permission in browser settings |
| Face not recognised | Ensure good lighting; remove sunglasses/hat; re-enroll if appearance changed significantly |
| "Session expired" | Click **Sign in again** — your refresh token has expired |
| Leave balance shows 0 | Contact HR — you may need accrual or allocation |
| Can't submit leave | Check dates are not in the past; ensure you have available balance |