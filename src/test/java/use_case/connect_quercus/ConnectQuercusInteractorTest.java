package use_case.connect_quercus;

import entity.Course;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ConnectQuercusInteractorTest {
    @Test
    void presentsValidatedAccountData() {
        final ConnectQuercusOutputData account = new ConnectQuercusOutputData("7", "Ada",
                List.of(new Course("42", "CSC207", "CSC 207")));
        final TestPresenter presenter = new TestPresenter();
        final ConnectQuercusInteractor interactor = new ConnectQuercusInteractor(
                (origin, token) -> account, presenter);

        interactor.execute(new ConnectQuercusInputData("https://q.utoronto.ca", "secret"));

        assertSame(account, presenter.success);
        assertEquals("", presenter.failure);
    }

    @Test
    void reportsInvalidInputAndDataAccessFailures() {
        final TestPresenter presenter = new TestPresenter();
        final ConnectQuercusInteractor interactor = new ConnectQuercusInteractor(
                (origin, token) -> {
                    throw new IOException("Canvas returned HTTP 401.");
                }, presenter);

        interactor.execute(new ConnectQuercusInputData(" ", "secret"));
        assertEquals("Enter a Canvas server address.", presenter.failure);
        interactor.execute(new ConnectQuercusInputData("https://q.utoronto.ca", "secret"));
        assertEquals("Canvas returned HTTP 401.", presenter.failure);
    }

    @Test
    void asksForATokenAndExplainsAFailureWithNoMessage() {
        final TestPresenter presenter = new TestPresenter();
        final ConnectQuercusInteractor interactor = new ConnectQuercusInteractor(
                (origin, token) -> {
                    throw new IOException();
                }, presenter);

        interactor.execute(new ConnectQuercusInputData("https://canvas.example", " "));
        assertEquals("Enter your Quercus access token.", presenter.failure);
        interactor.execute(new ConnectQuercusInputData("https://canvas.example", "secret"));
        assertEquals("Could not connect to Quercus.", presenter.failure);
    }

    private static final class TestPresenter implements ConnectQuercusOutputBoundary {
        private ConnectQuercusOutputData success;
        private String failure = "";

        @Override
        public void prepareSuccessView(ConnectQuercusOutputData outputData) {
            success = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            failure = errorMessage;
        }
    }
}