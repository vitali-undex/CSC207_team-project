# Connect Quercus Implementation Inventory

This inventory documents the files changed for the shared Canvas connection, multi-feature autofill, and deterministic end-to-end fixture.

## Production code

- `src/main/java/app/AppBuilder.java` — composes the shared connection flow, account-scoped feature adapters, and refresh after successful connection.
- `src/main/java/app/AnnouncementsAppBuilder.java` — adds data-access injection and asynchronous live loading while retaining the demo builder.
- `src/main/java/app/DeadlineCalendarMain.java` — reuses the shared connection use case and account-scoped calendar transport in the standalone launcher.
- `src/main/java/app/GradeCalculatorAppBuilder.java` — adds an asynchronous live-data build path while retaining the existing synchronous path.
- `src/main/java/data_access/CanvasAccountDataAccessObject.java` — validates profile and active courses before atomically activating the candidate session.
- `src/main/java/data_access/CanvasAnnouncementsDataAccessObject.java` — maps paginated announcements for active courses.
- `src/main/java/data_access/CanvasApiDataAccessObject.java` — delegates calendar HTTP and pagination to the shared transport and supports the active session.
- `src/main/java/data_access/CanvasConnectionManager.java` — stores the runtime-only active transport.
- `src/main/java/data_access/CanvasCourseMapper.java` — shares active-course mapping across account and feature adapters.
- `src/main/java/data_access/DemoFallbackAnnouncementsDataAccessObject.java` — selects demo announcements until a session is active.
- `src/main/java/data_access/DemoFallbackGradeDataAccessObject.java` — selects demo grades until a session is active.
- `src/main/java/data_access/CanvasGradeDataAccessObject.java` — maps Canvas assignment groups and submissions to gradebook entities.
- `src/main/java/data_access/CanvasHttpTransport.java` — centralizes authenticated GETs, timeouts, JSON parsing, redirect policy, and pagination safeguards.
- `src/main/java/data_access/CanvasJson.java` — provides shared Canvas-response field readers.
- `src/main/java/data_access/CanvasOriginValidator.java` — validates and normalizes Canvas origins.
- `src/main/java/interface_adapter/calculate_grade/GradeCalculatorPresenter.java` — supports executor-based Swing view-model updates.
- `src/main/java/interface_adapter/connect_quercus/ConnectQuercusController.java` — translates connection form values to the use case.
- `src/main/java/interface_adapter/connect_quercus/ConnectQuercusPresenter.java` — presents results through a UI executor.
- `src/main/java/interface_adapter/connect_quercus/ConnectQuercusViewModel.java` — stores non-secret connection state and preserves the previous account after failed reconnects.
- `src/main/java/interface_adapter/read_announcements/ReadAnnouncementsPresenter.java` — supports executor-based Swing view-model updates.
- `src/main/java/use_case/connect_quercus/ConnectQuercusDataAccessInterface.java` — defines the account-validation port.
- `src/main/java/use_case/connect_quercus/ConnectQuercusInputBoundary.java` — defines the connection input boundary.
- `src/main/java/use_case/connect_quercus/ConnectQuercusInputData.java` — carries the entered origin and runtime token.
- `src/main/java/use_case/connect_quercus/ConnectQuercusInteractor.java` — validates input and coordinates connection success/failure.
- `src/main/java/use_case/connect_quercus/ConnectQuercusOutputBoundary.java` — defines connection result presentation.
- `src/main/java/use_case/connect_quercus/ConnectQuercusOutputData.java` — carries the student identity and courses without a token.
- `src/main/java/view/AnnouncementsView.java` — adds background live loading, disconnected demo guidance, and safe formatted announcement rendering.
- `src/main/java/view/AppShell.java` — hosts a shared connection control and can replace a page body after connection.
- `src/main/java/view/ConnectQuercusView.java` — adds the origin/token dialog, background connection action, and styled account status.
- `src/main/java/view/GradeCalculatorView.java` — adds background live loading, demo guidance, and grading while preserving the existing synchronous path.

## Tests and documentation

- `src/test/java/data_access/CanvasAccountDataAccessObjectTest.java`
- `src/test/java/data_access/DemoFallbackDataAccessObjectTest.java`
- `src/test/java/data_access/CanvasAnnouncementsDataAccessObjectTest.java`
- `src/test/java/data_access/CanvasConnectedFeaturesIntegrationTest.java`
- `src/test/java/data_access/CanvasGradeDataAccessObjectTest.java`
- `src/test/java/data_access/CanvasHttpTransportTest.java`
- `src/test/java/data_access/CanvasOriginValidatorTest.java`
- `src/test/java/interface_adapter/connect_quercus/ConnectQuercusViewModelTest.java`
- `src/test/java/use_case/connect_quercus/ConnectQuercusInteractorTest.java`
- `src/test/java/view/BackgroundFeatureLoadingTest.java`
- `src/test/java/view/AnnouncementsViewTest.java`
- `src/test/java/view/GradeCalculatorViewTest.java`
- `src/test/java/test_support/SyntheticStudentFixture.java`
- `src/test/java/test_support/SyntheticStudentEndToEndTest.java`
- `README.md` — documents the implemented endpoints, runtime-only account and credentials, app flow, and final-demo rubric.
- `.github/pull_request_template.md` — prompts authors to list cross-use-case reviewers when the own-use-case item is unchecked.
- `.junie/plans/quercus-connect-autofill-and-test-fixture.md` — records completed local work and the #11-dependent integration blocker.
- `IMPLEMENTATION_CHANGES.md` — this change and rollback inventory.

## Reversibility

- No commits, destructive resets, migrations, or credential writes were performed; changes remain ordinary project edits.
- Restore modified files from IntelliJ Local History and remove newly added files in this inventory to undo the implementation without discarding unrelated work. The plan file contains only delivery-plan/status updates for this follow-up.
- The existing synchronous grade/announcement builder paths and the standalone calendar entry point remain available; the Canvas calendar adapter also retains its original constructor.

## Notes for reviewers

- This branch crosses use-case boundaries; leave “This PR only contains code for my own use case” unchecked.
- Eric's connection work affects `GradeCalculatorPresenter`, `GradeCalculatorView`, `AppBuilder`, and `AppShell`.
- Lucas's calendar integration affects `CanvasApiDataAccessObject` and `DeadlineCalendarMain`; request review from `@lucasliu0910`.
- Brian's announcement integration affects `AnnouncementsView` and `ReadAnnouncementsPresenter`; request review from `@bxiao7`.
- The demo fallback, disconnected-state copy, course mapping, announcement formatting, README, and synthetic-source tests are included in the inventory above.
- Henry's `TaskCourseDataAccessInterface` integration and the `dev` merge are blocked: local `origin/dev` is still at PR #9, and the interface is not present in this checkout. Resume after #11 lands in `dev`.