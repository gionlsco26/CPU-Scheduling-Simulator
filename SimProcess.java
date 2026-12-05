package model;

/** A process to be scheduled, together with the values computed by the simulation. */
public class SimProcess {
    private final String id;
    private final int arrivalTime;
    private final int burstTime;
    private final int priority;

    private int remainingTime;
    private int completionTime;
    private int turnaroundTime;
    private int waitingTime;

    public SimProcess(String id, int arrivalTime, int burstTime, int priority) {
        this.id = id;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.priority = priority;
        this.remainingTime = burstTime;
    }

    public SimProcess copy() {
        return new SimProcess(id, arrivalTime, burstTime, priority);
    }

    public String getId() { 
        return id; 
    }
    
    public int getArrivalTime() { 
        return arrivalTime; 
    }
    
    public int getBurstTime() { 
        return burstTime; 
    }
    
    public int getPriority() { 
        return priority; 
    }

    public int getRemainingTime() { 
        return remainingTime; 
    }
    
    public void setRemainingTime(int remainingTime) { 
        this.remainingTime = remainingTime; 
    }

    public int getCompletionTime() { 
        return completionTime; 
    }
    public void setCompletionTime(int completionTime) { 
        this.completionTime = completionTime; 
    }

    public int getTurnaroundTime() { 
        return turnaroundTime; 
    }
    public void setTurnaroundTime(int turnaroundTime) { 
        this.turnaroundTime = turnaroundTime; 
    }

    public int getWaitingTime() { 
        return waitingTime; 
    }
    
    public void setWaitingTime(int waitingTime) { 
        this.waitingTime = waitingTime; 
    }
}
