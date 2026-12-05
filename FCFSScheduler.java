package scheduler;

import model.SimProcess;

import java.util.Comparator;

/** First Come First Serve: the earliest arrival runs first. */
public class FCFSScheduler extends NonPreemptiveScheduler {
    @Override
    public String getName() {
        return "First Come First Serve (FCFS)";
    }

    @Override
    protected Comparator<SimProcess> selectionOrder() {
        return Comparator.comparingInt(SimProcess::getArrivalTime);
    }
}
