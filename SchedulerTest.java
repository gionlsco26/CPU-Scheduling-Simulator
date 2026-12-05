import model.SimProcess;
import model.SimulationResult;
import scheduler.*;

import java.util.List;

/** Quick console check of the four algorithms against hand-computed answers. */
public class SchedulerTest {
    static int failures = 0;

    public static void main(String[] args) {
        List<SimProcess> input = List.of(
                new SimProcess("P1", 0, 5, 2),
                new SimProcess("P2", 1, 3, 1),
                new SimProcess("P3", 2, 8, 4),
                new SimProcess("P4", 3, 6, 3));

        check("FCFS", new FCFSScheduler().run(input),
                new int[]{5, 8, 16, 22}, 11.25, 5.75, "[P1, P2, P3, P4]");
        check("SJF", new SJFScheduler().run(input),
                new int[]{5, 8, 22, 14}, 10.75, 5.25, "[P1, P2, P4, P3]");
        check("Round Robin q=2", new RoundRobinScheduler(2).run(input),
                new int[]{14, 11, 22, 20}, 15.25, 9.75, "[P1, P2, P3, P1, P4, P2, P3, P1, P4, P3, P4, P3]");
        check("Priority", new PriorityScheduler().run(input),
                new int[]{5, 8, 22, 14}, 10.75, 5.25, "[P1, P2, P4, P3]");

        // Idle gap: P1 arrives at 4, so the CPU is idle from 0 to 4.
        SimulationResult idle = new FCFSScheduler().run(List.of(new SimProcess("P1", 4, 2, 1)));
        boolean ok = idle.getGantt().size() == 2 && idle.getGantt().get(0).isIdle()
                && idle.getProcesses().get(0).getCompletionTime() == 6
                && idle.getProcesses().get(0).getWaitingTime() == 0;
        report("Idle gap", ok);

        System.out.println(failures == 0 ? "\nALL TESTS PASSED" : "\nFAILURES: " + failures);
        System.exit(failures == 0 ? 0 : 1);
    }

    static void check(String name, SimulationResult r, int[] ct, double avgTat, double avgWt, String order) {
        boolean ok = true;
        for (int i = 0; i < ct.length; i++) {
            ok &= r.getProcesses().get(i).getCompletionTime() == ct[i];
        }
        ok &= Math.abs(r.getAverageTurnaroundTime() - avgTat) < 1e-9;
        ok &= Math.abs(r.getAverageWaitingTime() - avgWt) < 1e-9;
        ok &= r.getExecutionOrder().toString().equals(order);
        report(name, ok);
        if (!ok) {
            System.out.println("   got order " + r.getExecutionOrder() + " avgTAT=" + r.getAverageTurnaroundTime()
                    + " avgWT=" + r.getAverageWaitingTime());
        }
    }

    static void report(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (!ok) failures++;
    }
}
