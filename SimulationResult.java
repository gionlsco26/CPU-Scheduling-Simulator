package model;

import java.util.ArrayList;
import java.util.List;

/** Everything produced by one simulation run. */
public class SimulationResult {
    private final String algorithmName;
    private final List<SimProcess> processes; // in the order the user entered them
    private final List<GanttSlice> gantt;
    private final double averageTurnaroundTime;
    private final double averageWaitingTime;

    public SimulationResult(String algorithmName, List<SimProcess> processes, List<GanttSlice> gantt) {
        this.algorithmName = algorithmName;
        this.processes = processes;
        this.gantt = gantt;

        double totalTat = 0;
        double totalWt = 0;
        for (SimProcess p : processes) {
            totalTat += p.getTurnaroundTime();
            totalWt += p.getWaitingTime();
        }
        int n = processes.size();
        this.averageTurnaroundTime = n == 0 ? 0 : totalTat / n;
        this.averageWaitingTime = n == 0 ? 0 : totalWt / n;
    }

    /** Order in which processes got the CPU (idle time is left out). */
    public List<String> getExecutionOrder() {
        List<String> order = new ArrayList<>();
        for (GanttSlice s : gantt) {
            if (!s.isIdle()) {
                order.add(s.getProcessId());
            }
        }
        return order;
    }

    public String getAlgorithmName() { 
        return algorithmName; 
    }
    
    public List<SimProcess> getProcesses() { 
        return processes;
    }
    
    public List<GanttSlice> getGantt() { 
        return gantt; 
    }
    
    public double getAverageTurnaroundTime() { 
        return averageTurnaroundTime; 
    }
    
    public double getAverageWaitingTime() { 
        return averageWaitingTime; 
    }
}
