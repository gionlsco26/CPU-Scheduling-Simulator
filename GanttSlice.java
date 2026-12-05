package model;

/** One block of the Gantt chart: a process (or idle CPU) running from start to end. */
public class GanttSlice {
    public static final String IDLE = "Idle";

    private final String processId;
    private final int start;
    private final int end;

    public GanttSlice(String processId, int start, int end) {
        this.processId = processId;
        this.start = start;
        this.end = end;
    }

    public String getProcessId() { return processId; }
    public int getStart() { return start; }
    public int getEnd() { return end; }
    public boolean isIdle() { return IDLE.equals(processId); }
}
