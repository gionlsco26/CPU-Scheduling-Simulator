package scheduler;

import model.GanttSlice;
import model.SimProcess;
import model.SimulationResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/**
 * Round Robin: each process runs for at most one time quantum, then goes to the back of the queue.
 * Processes that arrive while another one is running join the queue BEFORE the preempted process.
 */
public class RoundRobinScheduler extends Scheduler {
    private final int timeQuantum;

    public RoundRobinScheduler(int timeQuantum) {
        if (timeQuantum < 1) {
            throw new IllegalArgumentException("Time quantum must be at least 1");
        }
        this.timeQuantum = timeQuantum;
    }

    @Override
    public String getName() {
        return "Round Robin (Time Quantum = " + timeQuantum + ")";
    }

    @Override
    public SimulationResult run(List<SimProcess> input) {
        List<SimProcess> processes = copyAll(input);
        List<SimProcess> byArrival = sortedByArrival(processes);
        List<GanttSlice> gantt = new ArrayList<>();
        Queue<SimProcess> queue = new ArrayDeque<>();

        int n = byArrival.size();
        int next = 0;      // next process (by arrival) that has not joined the queue yet
        int finished = 0;
        int time = 0;

        while (finished < n) {
            while (next < n && byArrival.get(next).getArrivalTime() <= time) {
                queue.add(byArrival.get(next++));
            }

            if (queue.isEmpty()) {
                int nextArrival = byArrival.get(next).getArrivalTime();
                addSlice(gantt, GanttSlice.IDLE, time, nextArrival);
                time = nextArrival;
                continue;
            }

            SimProcess current = queue.poll();
            int slice = Math.min(timeQuantum, current.getRemainingTime());
            addSlice(gantt, current.getId(), time, time + slice);
            time += slice;
            current.setRemainingTime(current.getRemainingTime() - slice);

            // New arrivals during this slice go in first...
            while (next < n && byArrival.get(next).getArrivalTime() <= time) {
                queue.add(byArrival.get(next++));
            }
            // ...then the preempted process goes to the back (or finishes).
            if (current.getRemainingTime() > 0) {
                queue.add(current);
            } else {
                complete(current, time);
                finished++;
            }
        }
        return new SimulationResult(getName(), processes, gantt);
    }
}
