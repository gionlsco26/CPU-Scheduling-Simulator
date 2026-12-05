package scheduler;

import model.GanttSlice;
import model.SimProcess;
import model.SimulationResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Shared engine for the non-preemptive algorithms (FCFS, SJF, Priority).
 * Whenever the CPU is free, the process with the "best" value according to
 * {@link #selectionOrder()} among those that already arrived runs to completion.
 */
public abstract class NonPreemptiveScheduler extends Scheduler {

    /** Smaller = chosen first. Ties are broken by arrival time, then by input order. */
    protected abstract Comparator<SimProcess> selectionOrder();

    @Override
    public SimulationResult run(List<SimProcess> input) {
        List<SimProcess> processes = copyAll(input);
        List<SimProcess> pending = sortedByArrival(processes);
        List<GanttSlice> gantt = new ArrayList<>();
        int time = 0;

        while (!pending.isEmpty()) {
            List<SimProcess> ready = new ArrayList<>();
            for (SimProcess p : pending) {
                if (p.getArrivalTime() <= time) {
                    ready.add(p);
                }
            }

            if (ready.isEmpty()) {
                // Nobody has arrived yet: CPU idles until the next arrival.
                int nextArrival = pending.get(0).getArrivalTime();
                addSlice(gantt, GanttSlice.IDLE, time, nextArrival);
                time = nextArrival;
                continue;
            }

            // 'ready' keeps arrival/input order, so min() returns the first of equal candidates.
            SimProcess chosen = Collections.min(ready, selectionOrder());
            addSlice(gantt, chosen.getId(), time, time + chosen.getBurstTime());
            time += chosen.getBurstTime();
            chosen.setRemainingTime(0);
            complete(chosen, time);
            pending.remove(chosen);
        }
        return new SimulationResult(getName(), processes, gantt);
    }
}
