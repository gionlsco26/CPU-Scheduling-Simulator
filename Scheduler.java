package scheduler;

import model.GanttSlice;
import model.SimProcess;
import model.SimulationResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Base class of all scheduling algorithms. */
public abstract class Scheduler {

    public abstract String getName();

    /** Runs the simulation. The given processes are not modified; copies are used. */
    public abstract SimulationResult run(List<SimProcess> input);

    protected List<SimProcess> copyAll(List<SimProcess> input) {
        List<SimProcess> copies = new ArrayList<>();
        for (SimProcess p : input) {
            copies.add(p.copy());
        }
        return copies;
    }

    /** Stable sort: processes with the same arrival time keep the order the user entered. */
    protected List<SimProcess> sortedByArrival(List<SimProcess> processes) {
        List<SimProcess> sorted = new ArrayList<>(processes);
        sorted.sort(Comparator.comparingInt(SimProcess::getArrivalTime));
        return sorted;
    }

    /** Adds a Gantt block, merging it with the previous one if the same process keeps running. */
    protected void addSlice(List<GanttSlice> gantt, String id, int start, int end) {
        if (end <= start) {
            return;
        }
        if (!gantt.isEmpty()) {
            GanttSlice last = gantt.get(gantt.size() - 1);
            if (last.getProcessId().equals(id) && last.getEnd() == start) {
                gantt.set(gantt.size() - 1, new GanttSlice(id, last.getStart(), end));
                return;
            }
        }
        gantt.add(new GanttSlice(id, start, end));
    }

    /**
     * CT  = time the process finishes
     * TAT = CT - AT
     * WT  = TAT - BT
     */
    protected void complete(SimProcess p, int finishTime) {
        p.setCompletionTime(finishTime);
        p.setTurnaroundTime(finishTime - p.getArrivalTime());
        p.setWaitingTime(p.getTurnaroundTime() - p.getBurstTime());
    }
}
