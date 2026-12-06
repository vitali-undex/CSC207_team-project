# Quercus Course Tracker

*Working name — the team can rename it.* CSC207 Fall 2026 team project, Group 19 (TUT0301).

**Team:** Vitalii, Lucas, Eric, Brian, Henry

## Project domain

**Productivity / education.** A Java Swing desktop app that connects to a student's Quercus account and
brings deadlines, grades and announcements from all of their courses into one place, next to their own tasks.

### Specification

Students follow deadlines, marks and announcements across several courses, each on its own Quercus page. Quercus
Course Tracker puts them in one window. Once a student connects their Quercus account, the app:

- shows every assignment deadline from all their courses on a monthly calendar, so they can plan their week;
- works out their current grade in each course from the grading scheme in the syllabus, including rules such as
  "the lowest quiz is dropped" or "the best 8 of 10 labs count", and remembers each scheme for next time;
- lists announcements from all their courses together, newest first, with new ones marked;
- keeps their own to-do items, such as "study for the midterm", and shows the ones with a due date on the calendar
  next to the course deadlines.

The app only reads from Quercus and never changes anything there. It never asks for the student's password, and it
forgets their Quercus connection when it closes.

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

The app saves its own data as JSON files in the student's home folder (`~/.quercus-tracker/`), never in the repo.

| What is saved | Saved when | Loaded when | File |
| --- | --- | --- | --- |
| Grading schemes (use case 3) | The student presses **Calculate grade** and the weights are valid | The student picks that course again, including after restarting the app | `grading-schemes.json` (one entry per course) |
| The last calendar load (use case 2) | Every successful load from Quercus | Quercus can't be reached, so the calendar shows the saved deadlines marked as possibly out of date | `deadlines-<student id>.json` |

- **Never saved:** the access token, the connected account and its course list. They live only in memory and are
  gone when the app closes.
- **Tasks (use case 5)** are kept in memory while the app runs (`InMemoryTaskDataAccessObject`). Because the task
  interactors only see their data access interfaces, a file-backed class can replace it in `AppBuilder` without
  changing any use case.
- **How to show it in the demo:** see [Presentation demo](#presentation-demo), step 3.

## Architecture

The code follows Clean Architecture, as in the `ca-login` lab code. Each arrow below means "depends on" (imports),
and every arrow points inward, toward the entities:

```mermaid
flowchart LR
    subgraph outer["Frameworks and drivers"]
        view["<b>view</b><br>Swing pages: CalendarView,<br>GradeCalculatorView, TasksView, ..."]
        dao["<b>data_access</b><br>Canvas API adapters,<br>JSON files, demo data"]
    end
    subgraph adapters["Interface adapters"]
        ctrl["Controllers"]
        pres["Presenters"]
        vm["View models"]
    end
    subgraph usecases["Use cases"]
        bound["Input and output boundaries,<br>data access interfaces"]
        inter["Interactors"]
    end
    subgraph core["Entities"]
        ent["Course, Assignment, Gradebook,<br>GradingScheme, Announcement, Task, ..."]
    end
    view --> ctrl
    view --> vm
    ctrl --> bound
    pres --> bound
    pres --> vm
    inter --> bound
    inter --> ent
    dao --> bound
    dao --> ent
```

`app.AppBuilder` (not drawn) is the only class that knows every layer: it creates each object and passes its
dependencies in through constructors.

**One use case end to end** (use case 3, Calculate weighted grade). The interactor talks only to interfaces it
owns; the presenter and the data access classes implement them:

```mermaid
sequenceDiagram
    actor Student
    participant V as GradeCalculatorView
    participant C as GradeCalculatorController
    participant I as CalculateGradeInteractor
    participant G as GradeSourceDataAccessInterface<br>(Canvas adapter)
    participant S as GradingSchemeDataAccessInterface<br>(JSON file)
    participant P as GradeCalculatorPresenter
    participant VM as GradeCalculatorViewModel
    Student->>V: enters weights, presses Calculate grade
    V->>C: calculate(courseId, entries)
    C->>I: execute(CalculateGradeInputData)
    I->>G: getGradebook(courseId)
    I->>S: saveScheme(scheme)
    I->>P: prepareSuccessView(CalculateGradeOutputData)
    P->>VM: new state, fires a property change
    VM-->>V: redraws the grade and breakdown
```

- Packages: `entity`, `use_case.<use case>`, `interface_adapter.<use case>`, `view`, `data_access`, `app`.
- **The Dependency Rule is checked by a test.** [`DependencyRuleTest`](src/test/java/architecture/DependencyRuleTest.java)
  reads every source file's imports and fails the build if, for example, a view imports a use case class, an
  interactor imports a data access class, or an entity imports Swing, HTTP or JSON code.
- Views never see use case data: presenters copy output data into view-model types such as `CalendarDeadline`,
  `AnnouncementItem` and `TaskRow`.
- Each use case defines its own small data access interface. `CanvasHttpTransport` handles authenticated HTTP,
  timeouts, response checks and pagination in one place; separate account, calendar, grade and announcement
  adapters map Canvas responses into their use case's interface.
- The main window is `view.AppShell`: a sidebar with one page per use case, each page built by its own
  `AppBuilder.add...View` method. `app.AppTheme` sets the look (FlatLaf with the Inter font), so restyling the app
  changes no view, presenter or use case.
- Use case 5 reaches the calendar without either use case depending on the other. The four task presenters
  update two view models: the Tasks page's and `TaskCalendarViewModel`, which the calendar listens to (the
  lab code's `LoginPresenter` updates more than one view model the same way). The course menu reads courses
  through `TaskCourseDataAccessInterface`, which `CanvasApiDataAccessObject` implements next to the calendar's
  interface, so the view tasks interactor never knows about Quercus or HTTP.
- Animations live only in the view layer. Changing page fades the new page in through a `JLayer` over the page
  area, so no page knows it is animated; the sidebar highlight slides to the new item, a new task's row glows, a
  notice says where the task is on the calendar, and errors shake.

## Design: SOLID principles and design patterns

**SOLID, with examples from our code**

- **Single Responsibility.** Each class has one reason to change. In use case 3, `GradingScheme` knows how weights
  combine into a grade, each `AveragingStrategy` knows how one group's marks are averaged, and
  `JsonGradingSchemeDataAccessObject` knows how schemes are stored. A new file format, a new averaging rule or a
  new weighting rule each touches one class. Likewise `CanvasHttpTransport` is the only class that deals with
  HTTP, and each Canvas adapter only turns one kind of Canvas response into entities.
- **Open/Closed.** New behaviour comes from new classes, not edits. A new syllabus rule (say, "drop the lowest
  two only if the final is higher") is one new `AveragingRule` subclass; `GradingScheme`, the interactor and the
  view don't change. The demo's stand-in Quercus and the demo data classes were added without changing a use case.
- **Liskov Substitution.** Anything that is an `AveragingStrategy`, plain or wrapped in rules, works wherever a
  strategy is expected, and the Canvas, demo and fallback data access classes can be swapped behind the same
  interface without the interactor noticing.
- **Interface Segregation.** Every use case has its own small data access interface (`GradeSourceDataAccessInterface`,
  `GradingSchemeDataAccessInterface`, `CalendarAssignmentDataAccessInterface`, `TaskCourseDataAccessInterface`, ...)
  instead of one large "Quercus" interface. `CanvasApiDataAccessObject` implements two of them, and each
  interactor sees only the methods it calls.
- **Dependency Inversion.** Interactors depend on interfaces in their own `use_case` package; the classes in
  `data_access` implement them, and `AppBuilder` plugs them in. That is why the app runs on real Quercus, the demo
  server or built-in demo data with the same use cases, and why every interactor is tested with simple test doubles.

**Design patterns**

The course notes cover Factory, Builder, Strategy, Observer, Façade and Adapter. We use those, plus three that the
notes don't cover:

| Pattern | Covered in the notes? | Where | What it buys us |
| --- | --- | --- | --- |
| **Decorator** | No | `entity.AveragingRule` and its subclasses `DropLowest`, `KeepBest`, `CapAtFullMarks` each wrap an `AveragingStrategy` and are one themselves | Syllabus rules stack in any order, e.g. `new CapAtFullMarks(new DropLowest(new PointsAveraging(), 1))`, with no class for each combination |
| **Proxy** | No | `DemoFallbackGradeDataAccessObject` and `DemoFallbackAnnouncementsDataAccessObject` stand in for the Canvas adapter behind the same interface and pass each call to it once Quercus is connected, or to demo data before that | Grades and Announcements work before connecting, and the interactors never check whether Quercus is connected |
| **Singleton** | No | `view.FrameClock.shared()`: one Swing timer drives every animation | All animations move on the same tick instead of each starting its own timer |
| Strategy | Yes | `AveragingStrategy` (`PointsAveraging`, `EqualWeightAveraging`); `view.Easing` for animation speed curves | A new way to average marks, or a new curve, is one class or constant |
| Observer | Yes | View models (`interface_adapter.ViewModel`) fire property changes that their views listen to; the calendar listens to `TaskCalendarViewModel` | Presenters never call views directly |
| Builder | Yes | `app.AppBuilder` assembles the window one use case at a time (`addCalendarView()`, `addGradeCalculatorView()`, ...) | `Main` reads as a list of features |
| Factory | Yes | `entity.TaskFactory` creates tasks with fresh ids | Tests pass in a predictable id generator |
| Adapter | Yes | `CanvasAccountDataAccessObject`, `CanvasApiDataAccessObject`, `CanvasGradeDataAccessObject`, `CanvasAnnouncementsDataAccessObject` turn Canvas JSON into our entities behind use case interfaces | Canvas's format never leaks past `data_access` |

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

**Code quality checks**

GitHub Actions ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs on Java 11 for every pull request into
`dev` or `main` and every push to `dev`. A pull request is only reviewed once both checks are green:

- **Build and test** compiles the code and runs every unit test, and fails if:
  - a test fails, including [`DependencyRuleTest`](src/test/java/architecture/DependencyRuleTest.java), which
    checks the Dependency Rule;
  - any line in the `entity` or `use_case` packages is not run by a test (JaCoCo, 100% line coverage). The check's
    summary page shows coverage for each layer and each use case.
- **Checkstyle** fails on any Checkstyle violation (`failOnViolation` in [`pom.xml`](pom.xml)). Each violation
  shows up on the code in the pull request's "Files changed" tab and in a table on the check's summary page.

Checkstyle uses the team's rules in [`config/checkstyle/checkstyle.xml`](config/checkstyle/checkstyle.xml): Google
Java Style with our 4-space indentation, `}` and `else`/`catch`/`finally` on separate lines, underscores in package
names and IntelliJ's import order (the top of that file lists each change).

- Before you open a pull request, run `mvn verify` (tests, coverage and Checkstyle) and fix what it lists. Each
  Checkstyle line gives the file, the line number and the rule.
- In IntelliJ, install the **CheckStyle-IDEA** plugin. In Settings → Tools → Checkstyle, set the Checkstyle version
  to **10.26.1**, add `config/checkstyle/checkstyle.xml` as a local configuration file (tick "Store relative to
  project location", and leave any property values empty), then tick **Active** next to it. The Checkstyle tool
  window then checks the current file or the whole project.

**A representative pull request:** [use case 5's calendar and course menu](https://github.com/vitali-undex/CSC207_team-project/pull/11).
It was opened from the lead's own branch into `dev`, explained what changed and how to try it, passed both checks,
and was merged only after a teammate ran it locally, reviewed it and approved it. Earlier, use case 5 was taken back out of `dev`
([#6](https://github.com/vitali-undex/CSC207_team-project/pull/6)) until it passed Checkstyle, rather than leaving
violations in the shared branch.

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
3. Run `app.Main` and choose **Connect Quercus** in the app header. Enter the Canvas address (it defaults to
   `https://q.utoronto.ca`) and paste the token; the token is kept in memory only.

Before connecting, Grades and Announcements show clearly labelled made-up demo data. Connecting refreshes Calendar,
Grades and Announcements from the student's active courses and fills the Tasks page's course menu. Tasks with a due
date also show on the Calendar page.

To try a single use case on its own, run `app.GradeCalculatorMain`, `app.DeadlineCalendarMain` or
`app.AnnouncementsMain`.

For command-line experiments with the API, copy `.env.example` to `.env` and fill it in. `.env` is ignored by git
— never commit a token.

Run the tests with `mvn test`, or tests, coverage and Checkstyle together with `mvn verify`.

### Presentation demo

No Quercus account or real course data is needed. Run **`app.DemoMain`**: it starts a stand-in Quercus on this
computer (`http://127.0.0.1:8765`) that answers the same Canvas API calls with three made-up courses (DEMO101,
DEMO205, DEMO310), then opens the app. Each step shows one member's story:

1. **Connect Quercus (Eric).** Press **Connect Quercus**. The address is already filled in; type any token, such as
   `demo`. The header shows "Connected as Demo Student · 3 active courses".
2. **Deadlines calendar (Lucas).** Open **Calendar**: this month's deadlines from all three courses. Pick a day to
   see its deadlines with due time and points, or move to next month.
3. **Weighted grade (Vitalii).** Open **Grades** and pick DEMO101. Enter weights 20 / 30 / 20 / 30, set Quizzes to
   drop the lowest 1, and press **Calculate grade**. Then close the app and run `app.DemoMain` again: DEMO101's
   scheme and grade come back straight away. This shows saving and loading.
4. **Announcements (Brian).** Open **Announcements**: one post from each course, newest first, with the new one
   marked. Select one to read it in full.
5. **My own tasks (Henry).** Open **Tasks**, add "Study for the DEMO205 final" with course DEMO205 and a due date,
   then open **Calendar** to see it on that day. Tick it done, then delete it.

To start the demo fresh, delete `grading-schemes.json` and `deadlines-demo-student.json` in `~/.quercus-tracker/`.
