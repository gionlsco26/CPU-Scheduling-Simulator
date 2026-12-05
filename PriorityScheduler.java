package scheduler;

import model.SimProcess;

import java.util.Comparator;

/** Priority Scheduling (non-preemptive): a LOWER priority number means HIGHER priority. */
public class PriorityScheduler extends NonPreemptiveScheduler {
    @Override
    public String getName() {
        return "Priority Scheduling (lower number = higher priority)";
    }

    @Override
    protected Comparator<SimProcess> selectionOrder() {
        return Comparator.comparingInt(SimProcess::getPriority)
                .thenComparingInt(SimProcess::getArrivalTime);
    }
}
