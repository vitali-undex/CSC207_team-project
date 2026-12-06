# Quercus Course Tracker

*Working name — the team can rename it.* CSC207 Fall 2026 team project, Group 19 (TUT0301).

**Team:** Vitalii, Lucas, Eric, Brian, Henry

## Project domain

**Productivity / education.** A Java Swing desktop app that connects to a student's Quercus account and
brings deadlines, grades and announcements from all of their courses into one place, next to their own tasks.

### Specification

A student connects the app to their Quercus account with a personal access token. The app reads the student's
courses, the assignments in each course with their due dates and scores, and each course's announcements. It
shows every deadline on a calendar, lists announcements from all courses together, and works out each course's
current weighted grade from the grading scheme the student copies in from the syllabus. Students can also keep
their own tasks, such as "study for the midterm", next to the Quercus deadlines. Calendar snapshots and grading
schemes are stored locally; the connected account and access token remain in memory only.

## User stories

One story per team member, each led by one person (see [MVP](#mvp)).

| # | User story | Lead |
| --- | --- | --- |
| 1 | As a student, I want to connect the app to my Quercus account so that my courses load without me typing them in. | Eric |
| 2 | As a student, I want to see all my upcoming deadlines on a calendar so that I can plan my week. | Lucas |
| 3 | As a student, I want to enter each course's grading scheme and see my current weighted grade so that I know where I stand. | Vitalii |
| 4 | As a student, I want to read new announcements from all my courses in one place so that I don't miss changes. | Brian |
| 5 | As a student, I want to add my own tasks and tick them off so that I can track work Quercus doesn't list. | Henry |

<details>
<summary>What changed from the first draft of the stories, and why</summary>

- **Login became "Connect my Quercus account" (story 1).** The provided login starter code already does
  sign-up and log-in, so a login story risks being graded as minimal. Connecting with a Quercus token is
  distinct, and it is where the app's API work starts. The connected identity and courses stay in memory only;
  the app does not persist a Quercus account.
- **"Read all course information from Quercus and fill out the app" became "My own tasks" (story 5).** Reading
  from Quercus is *how* stories 1–4 work, not a separate goal for the student. As its own story it overlaps with
  all the others (the rubric's scope row) and describes implementation (the specification row). The Quercus API
  code is shared data-access code that every lead adds the calls they need to.
- Stories now say who wants it, what they want, and **why** ("so that ..."), and none of them mention how the
  program does it.

</details>

## Use cases

Each use case follows the lecture format. The lead takes the lead on its interactor and interfaces, its
controller and presenter, and its part of the UI.

### Use case 1: Connect Quercus account — lead: Eric

- **Primary actor:** Student
- **Preconditions:** The student has a Quercus personal access token (Quercus → Account → Settings → New access token).
- **Trigger:** The student opens the app for the first time, or chooses "Connect Quercus".
- **Success outcome:** The validated connection and the student's current courses are shown; the account is not saved.
- **Main success scenario:**
  1. The student enters their Quercus address and access token.
  2. The system checks the token with Quercus.
  3. The system loads the student's active courses.
  4. The system keeps the account and course list in memory for this run; it does not persist the account,
     course list or access token.
  5. The system shows the student's name and their courses.
- **Extensions:**
  - **2a.** The token is rejected: the system says the token is invalid or expired, and nothing is saved.
  - **2b.** Quercus can't be reached: the system says so and offers to try again.
  - **3a.** The student has no active courses: the system shows an empty course list with a note.

### Use case 2: View deadlines calendar — lead: Lucas

- **Primary actor:** Student
- **Preconditions:** A Quercus account is connected.
- **Trigger:** The student opens the Calendar view, or moves to another month.
- **Success outcome:** The month shows every deadline from the student's courses.
- **Main success scenario:**
  1. The student opens the calendar.
  2. The system loads the assignments with due dates for every connected course.
  3. The system shows each deadline on its day, labelled with its course and title.
  4. The student selects a day.
  5. The system lists that day's deadlines with course, title, due time and points.
- **Extensions:**
  - **2a.** Quercus can't be reached: the system shows the deadlines saved from the last successful load and
    marks them as possibly out of date.
  - **3a.** There are no deadlines in the month: the system shows an empty month.

### Use case 3: Calculate weighted grade — lead: Vitalii

- **Primary actor:** Student
- **Preconditions:** A Quercus account is connected, and the student has the course syllabus.
- **Trigger:** The student opens a course's Grades view.
- **Success outcome:** The course's current weighted grade is shown with each component's average and weight,
  and the grading scheme is saved.
- **Main success scenario:**
  1. The student picks a course.
  2. The system shows the course's assignment groups with the student's average in each. If a grading scheme was
     saved for the course, the system fills it in and shows the current grade straight away.
  3. The student enters each group's weight from the syllabus, whether its marks count by points or each one
     equally, and its rules: drop the lowest marks, count only the best ones, or cap bonus marks at 100%.
  4. The system calculates each group's average and the weighted grade over the groups graded so far.
  5. The system saves the grading scheme and shows the grade with its breakdown.
- **Extensions:**
  - **3a.** The weights don't add up to 100%: the system shows how far off they are, and nothing is saved.
  - **3b.** A weight isn't a number from 0 to 100, a drop or count-best number isn't a whole number of 0 or
    more, or a group both drops its lowest marks and counts only its best: the system says so, and nothing is
    saved.
  - **4a.** Nothing is graded yet: the system saves the scheme and shows "no grade yet".
  - **2a.** The courses or scores can't be loaded: the system says so.

### Use case 4: Read course announcements — lead: Brian

- **Primary actor:** Student
- **Preconditions:** A Quercus account is connected.
- **Trigger:** The student opens the Announcements tab.
- **Success outcome:** Announcements from all courses are listed newest first, with new ones marked.
- **Main success scenario:**
  1. The student opens the Announcements tab.
  2. The system loads recent announcements for every connected course.
  3. The system lists them newest first with course, title and date, marking the ones posted since the
     student's last visit.
  4. The student selects an announcement.
  5. The system shows its full text and records it as read.
- **Extensions:**
  - **2a.** Quercus can't be reached: the system shows the saved announcements with a note.
  - **3a.** The student filters by course: the list shows only that course's announcements.

### Use case 5: Track my own tasks — lead: Henry

- **Primary actor:** Student
- **Preconditions:** None. Tasks work without a Quercus connection, and can be linked to a course when one exists.
- **Trigger:** The student chooses "Add task", or ticks a task.
- **Success outcome:** The task list is saved and shown, sorted by due date, and each task with a due date
  is on the calendar.
- **Main success scenario:**
  1. The student enters a title, optionally picks one of their Quercus courses, and optionally a due date.
  2. The system checks that the title is not empty.
  3. The system adds the task and saves the list.
  4. The system shows the updated list, sorted by due date, with overdue tasks marked, and shows the task
     on the calendar on its due date.
  5. Later, the student ticks a task as done, and the system saves it and shows it as done, on the list and
     on the calendar.
- **Extensions:**
  - **1a.** The due date is in the past: the system asks the student to confirm. If they say no, nothing
    is saved.
  - **1b.** The student's courses can't be loaded from Quercus: the system says so, and the student can
    still add the task without a course.
  - **2a.** The title is empty: the system asks for one, and nothing is saved.
  - **5a.** The student ticked a task by mistake: they untick it, and the system saves it and shows it as
    not done.
  - **5b.** The student no longer needs a task: they delete it, and the system removes it and saves the list.

## MVP

All five use cases are in the MVP, since every member must take the lead on at least one.

| Use case | Lead | Branch |
| --- | --- | --- |
| 1. Connect Quercus account | Eric | `eric/connect-quercus` |
| 2. View deadlines calendar | Lucas | `lucas/deadline-calendar` |
| 3. Calculate weighted grade | Vitalii | `vitalii/grade-calculator` |
| 4. Read course announcements | Brian | `brian/announcements` |
| 5. Track my own tasks | Henry | `henry/personal-tasks` |

**After the MVP, if there's time:** a what-if planner ("what do I need on the final?"), and the external tool
adapter described under [Future extensions](#future-extensions).

## Entities

A first design — each lead refines the entities their use case needs.

- **Course:** `id`, `code`, `name`, `term`
- **Assignment:** `id`, `courseId`, `name`, `dueAt`, `pointsPossible`, `groupId`, `score` (empty until graded);
  `isGraded()`, `isDueOn(date)`
- **Gradebook** (use case 3): `courseId`, `courseName`, `groups`
- **AssignmentGroup:** `id`, `name`, `assignments`; `getGradedCount()`, `average(dropLowest, averaging)`
- **GradedAssignment:** `name`, `pointsEarned` (empty until graded), `pointsPossible`; `isGraded()`, `getPercent()`
- **GradingScheme:** `courseId`, `weights`; `getTotalWeight()`, `isComplete()`, `weightedGrade(gradebook)`,
  `gradedWeight(gradebook)`
- **GroupWeight:** `groupId`, `weightPercent`, `averaging`, `dropLowest`, `keepBest`, `capAtFullMarks`;
  `getRule()`
- **AveragingStrategy:** how a group's marks are combined (Strategy pattern): `PointsAveraging` (Quercus's way) or
  `EqualWeightAveraging` (each assignment counts the same); `average(assignments)`
- **AveragingRule:** a syllabus rule wrapped around a strategy (Decorator pattern): `DropLowest`, `KeepBest`
  ("best 8 of 10 count") and `CapAtFullMarks`. Rules stack, for example
  `new CapAtFullMarks(new DropLowest(new PointsAveraging(), 1))`.
- **Announcement:** `id`, `courseId`, `title`, `message`, `postedAt`, `read`; `markRead()`
- **Task:** `id`, `title`, `courseId` (optional), `dueDate` (optional), `done`; `complete()`, `reopen()`,
  `isOverdue(today)`
- **StudentAccount:** `name`, `quercusUrl`, `courses`

## API usage

**[Canvas LMS REST API](https://canvas.instructure.com/doc/api/)** — Quercus is U of T's Canvas, so every call goes
to `https://q.utoronto.ca/api/v1/` with the header `Authorization: Bearer <token>`. List endpoints return pages of
results: request `per_page=100` and follow the `Link: rel="next"` header. Each student uses their own token, which
is never committed (see [Running the app](#running-the-app)).

| Use case | Endpoint | Called successfully? |
| --- | --- | --- |
| 1 | `GET /users/self`, `GET /courses?enrollment_state=active` | Yes, through the Connect Quercus use case. |
| 2 | `GET /courses/:id/assignments` (uses `due_at`) | Yes, through the calendar adapter. |
| 3 | `GET /courses/:id/assignment_groups?include[]=assignments&include[]=submission` | Yes, through the grade adapter after connecting. |
| 4 | `GET /announcements?context_codes[]=course_:id` | Yes, through the announcements adapter after connecting. |
| 5 | `GET /courses?enrollment_state=active` (the course menu when adding a task) | Yes, through the same connection after Connect Quercus. Tasks themselves are stored locally. |

## Data persistence

The app saves local feature data as JSON files in the user's home directory (`~/.quercus-tracker/`), never in
the repo. The connected identity, active course list, and bearer token are runtime-only; no connected account is
persisted, and the token is never serialized:

- cached calendar snapshots (use case 2)
- grading schemes (use case 3, `grading-schemes.json`, one entry per course)
- tasks (use case 5; currently held in memory)

Announcements are not persisted by the current connection flow.

## Architecture

The code follows Clean Architecture, as in the `ca-login` lab code:

- Packages: `entity`, `use_case.<use case>`, `interface_adapter.<use case>`, `view`, `data_access`, `app`.
- Each use case defines its own small data access interface. `CanvasHttpTransport` centralizes authenticated HTTP,
  timeouts, response handling, and safe pagination; separate account, calendar, grade, and announcement adapters
  map Canvas responses into their feature ports. This keeps interactors dependent on interfaces rather than Canvas
  or files (DIP).
- `app.AppBuilder` creates every object and passes the dependencies in through constructors.
- The main window is `view.AppShell`: a sidebar with one page per use case, each page built by its own
  `AppBuilder.add...View` method. `app.AppTheme` sets the look (FlatLaf with the Inter font), so restyling the app
  changes no view, presenter or use case.
- Design patterns beyond the starter code: use case 3 averages each group with a **Strategy** (by points or
  equally) and wraps it in **Decorators** for syllabus rules (drop lowest, count best, cap at 100%), so a new rule
  is one new class and nothing else changes.
- Use case 5 reaches the calendar without either use case depending on the other. The four task presenters
  update two view models: the Tasks page's and `TaskCalendarViewModel`, which the calendar listens to (the
  lab code's `LoginPresenter` updates more than one view model the same way). The course menu reads courses
  through `TaskCourseDataAccessInterface`, which `CanvasApiDataAccessObject` implements next to the calendar's
  interface, so the view tasks interactor never knows about Quercus or HTTP.
- Animations live only in the view layer. Every `view.Animator` advances on one shared Swing `Timer`
  (`FrameClock`), so all animations move on the same tick, and its speed curve is an `Easing` **Strategy**, so a
  new curve is one constant. Changing page fades the new page in
  through a `JLayer` over the page area, so no page knows it is animated; the sidebar highlight slides to the
  new item, a new task's row glows, a notice says where the task is on the calendar, and errors shake.

## Team workflow

**Branches**

- `main` is protected. Changes arrive only by pull request, approved by **all four** other teammates. Nobody can
  push to it directly, force-push or delete it.
- `dev` is the integration branch, with no rules.
- Each lead works on their own branch from the [MVP table](#mvp), branched from `dev`.

**How a change gets to `main`**

1. Work on your branch and commit often.
2. Open a pull request from your branch into `dev`, and ask at least one teammate to review it.
3. When `dev` is stable, someone opens a pull request from `dev` into `main`, and all four other members approve it.

> **Fork check:** this repo is a fork, so GitHub suggests the *original* repository as the base when you open a
> pull request. Always check that the base repository is **vitali-undex/CSC207_team-project**.

**Every pull request**

- Says which use case it is for, and updates this README if behaviour changed.
- Includes or updates unit tests for any interactor it touches.
- Has been checked with Checkstyle (the rubric requires a tool like it for the top two code-quality levels).
- Contains only your own use case's code. Graders check the git log for each person's contribution.

**CI and Checkstyle**

- GitHub Actions ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs two checks on Java 11 for every pull
  request into `dev` or `main` and every push to `dev`:
  - **Build and test** compiles the code and runs the unit tests. If it fails, the code doesn't build or a test
    fails.
  - **Checkstyle** fails whenever the code has a Checkstyle violation. Each violation shows up on the code in the
    pull request's "Files changed" tab and in a table on the check's summary page.
- Checkstyle uses the team's rules in [`config/checkstyle/checkstyle.xml`](config/checkstyle/checkstyle.xml): Google
  Java Style with our 4-space indentation, `}` and `else`/`catch`/`finally` on separate lines, underscores in
  package names and IntelliJ's import order (the top of that file lists each change). A red Checkstyle check doesn't
  stop a merge yet, but fix your own violations before asking for review.
- Before you open a pull request, run `mvn checkstyle:check` and fix what it lists. Each line gives the file, the
  line number and the rule.
- In IntelliJ, install the **CheckStyle-IDEA** plugin. In Settings → Tools → Checkstyle, set the Checkstyle version
  to **10.26.1**, add `config/checkstyle/checkstyle.xml` as a local configuration file (tick "Store relative to
  project location", and leave any property values empty), then tick **Active** next to it. The Checkstyle tool
  window then checks the current file or the whole project.

## Milestones

From the Quercus project timeline:

- [x] **Milestone 1** (Nov 13): README with stories, use cases and leads; core entities.
- [ ] **Milestone 2** (Nov 20): everyone has merged a substantial PR, reviewed a teammate's PR, and has runnable code
      for their use case; the API calls work from Java; one use case works end to end.
- [ ] **Milestone 3** (Nov 27): at least one unit test per interactor; all use cases integrated.
- [ ] **Milestone 4** (Dec 4): 100% line coverage for the entity and use case layers; bugs fixed; presentation rehearsed.
- [ ] **Presentations:** Dec 7/8 in lab. Every member presents; the demo shows each member's story working.
- The final demo should show both saving and loading.

## Future extensions

- **External tool adapter.** Let tools such as Claude Code add tasks or record scores through a small
  command-line (or MCP) adapter. In Clean Architecture this is just another controller calling the same input
  boundaries as the Swing views, so no use case changes (a good Open/Closed example for the presentation). The
  adapter must never expose the student's Quercus token.
- A what-if grade planner, and reminders before deadlines.

## Running the app

1. Open the project in IntelliJ as a Maven project, using Java 11 or newer.
2. Create a Quercus access token: Quercus → Account → Settings → **New access token**.
3. Run `app.Main` and choose **Connect Quercus** in the shared app header. Enter the Canvas origin (defaults to
   `https://q.utoronto.ca`) and paste the token; the token is kept in memory only.

To try the grade calculator (use case 3) on its own, run `app.GradeCalculatorMain`. It uses made-up demo courses,
so no token is needed, and saves the weights you enter to `~/.quercus-tracker/grading-schemes.json`. Delete that file
to start the demo fresh.

For command-line experiments with the API, copy `.env.example` to `.env` and fill it in. `.env` is ignored by git
— never commit a token.

**Current state:** `app.Main` opens one window with **Calendar**, **Grades**, **Announcements**, and **Tasks** pages.
Before connecting, Grades and Announcements show clearly labelled synthetic demo data; connecting a Quercus account
(the Connect Quercus button above every page) refreshes Calendar, Grades and Announcements from its active courses
and fills the Tasks page's course menu. Tasks with a due date also show on the Calendar page. The standalone
calendar launcher uses the same connection flow. Run tests with `mvn test`, or Checkstyle and tests together with
`mvn verify`.
