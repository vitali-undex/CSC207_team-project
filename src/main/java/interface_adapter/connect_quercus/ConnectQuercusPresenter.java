package interface_adapter.connect_quercus;

import use_case.connect_quercus.ConnectQuercusOutputBoundary;
import use_case.connect_quercus.ConnectQuercusOutputData;

import java.util.concurrent.Executor;

/** Presents connection results on the Swing event dispatch thread. */
public final class ConnectQuercusPresenter implements ConnectQuercusOutputBoundary {
    private final ConnectQuercusViewModel viewModel;
    private final Executor uiExecutor;

    /** Creates a presenter that schedules view-model changes on the supplied executor. */
    public ConnectQuercusPresenter(ConnectQuercusViewModel viewModel, Executor uiExecutor) {
        this.viewModel = viewModel;
        this.uiExecutor = uiExecutor;
    }

    @Override
    public void prepareSuccessView(ConnectQuercusOutputData outputData) {
        uiExecutor.execute(() -> viewModel.showConnected(outputData));
    }

    @Override
    public void prepareFailView(String errorMessage) {
        uiExecutor.execute(() -> viewModel.showFailure(errorMessage));
    }
}