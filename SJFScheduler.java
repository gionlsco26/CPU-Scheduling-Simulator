package scheduler;

import model.SimProcess;

import java.util.Comparator;

/** Shortest Job First / Shortest Job Next (non-preemptive): the shortest burst time runs first. */
public class SJFScheduler extends NonPreemptiveScheduler {
    @Override
    public String getName() {
        return "Shortest Job First / Shortest Job Next (SJF/SJN)";
    }

    @Override
    protected Comparator<SimProcess> selectionOrder() {
        return Comparator.comparingInt(SimProcess::getBurstTime)
                .thenComparingInt(SimProcess::getArrivalTime);
    }
}
