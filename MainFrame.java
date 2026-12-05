package ui;

import model.SimProcess;
import model.SimulationResult;
import scheduler.FCFSScheduler;
import scheduler.PriorityScheduler;
import scheduler.RoundRobinScheduler;
import scheduler.SJFScheduler;
import scheduler.Scheduler;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Main window. The user moves through three steps (wizard style):
 *   1. Choose Algorithm   2. Enter Processes   3. View Results
 * A navy sidebar shows the steps, the center shows the current step, and a bottom bar holds Back / Next.
 */
public class MainFrame extends JFrame {

    // ---- theme (change these to re-color the whole app) ----
    private static final Color BG = new Color(245, 247, 250);
    private static final Color SIDEBAR = new Color(24, 38, 64);
    private static final Color ACCENT = new Color(0, 168, 150);
    private static final Color CORAL = new Color(240, 98, 80);
    private static final Color SKY = new Color(66, 133, 244);
    private static final Color TEXT = new Color(33, 43, 66);
    private static final Color MUTED = new Color(110, 120, 140);
    private static final Color BORDER = new Color(218, 223, 233);

    private static final int FCFS = 0, SJF = 1, RR = 2, PRIORITY = 3;
    private static final String[] ALGO_NAMES = {
            "First Come First Serve", "Shortest Job First / Next", "Round Robin", "Priority Scheduling"};
    private static final String[] ALGO_SHORT = {"FCFS", "SJF / SJN", "RR", "PRIORITY"};
    private static final String[] ALGO_DESC = {
            "Processes run in the order they arrive. Simple and fair, but a long job can make the others wait.",
            "Among the processes that have arrived, the one with the shortest burst time runs next.",
            "Every process gets a fixed time slice (the quantum), then goes to the back of the queue.",
            "The process with the highest priority runs next. A lower number means a higher priority."};
    private static final String[] ALGO_TAG = {"Non-preemptive", "Non-preemptive", "Preemptive", "Non-preemptive"};
    private static final String[] STEP_NAMES = {"1   Choose Algorithm", "2   Enter Processes", "3   View Results"};

    /** Practical safety limit for the spinner (not a design limit). */
    private static final int MAX_PROCESSES = 100_000;

    // ---- navigation ----
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageHost = new JPanel(pageLayout);
    private final StepItem[] steps = new StepItem[3];
    private final JButton backButton = styledButton("", new Color(110, 120, 140));
    private final JButton nextButton = styledButton("", ACCENT);
    private final JButton replayButton = styledButton("\u21BB  Replay Gantt", SKY);
    private int page = 0;
    private boolean hasResult = false;

    // ---- step 1 ----
    private final AlgoCard[] cards = new AlgoCard[4];
    private int selectedAlgo = FCFS;
    private final JSpinner countSpinner = new JSpinner(new SpinnerNumberModel(4, 1, MAX_PROCESSES, 1));
    private final JSpinner quantumSpinner = new JSpinner(new SpinnerNumberModel(2, 1, MAX_PROCESSES, 1));
    private final JPanel quantumBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

    // ---- step 2 ----
    private final InputTableModel inputModel = new InputTableModel();
    private final JTable inputTable = new JTable(inputModel);
    private final JLabel processHint = new JLabel();

    // ---- step 3 ----
    private final JLabel resultTitle = new JLabel("-");
    private final JPanel chipsPanel = new JPanel();
    private final JLabel tatValue = new JLabel("-");
    private final JLabel wtValue = new JLabel("-");
    private final JLabel timeValue = new JLabel("-");
    private final GanttPanel gantt = new GanttPanel();
    private final JTable resultTable = new JTable();
    private Timer animTimer;

    public MainFrame() {
        super("CPU Scheduling Simulator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BG);
        pageHost.setOpaque(false);
        pageHost.add(buildAlgorithmPage(), "0");
        pageHost.add(buildProcessPage(), "1");
        pageHost.add(buildResultPage(), "2");
        main.add(pageHost, BorderLayout.CENTER);
        main.add(buildNavBar(), BorderLayout.SOUTH);
        add(main, BorderLayout.CENTER);

        loadSample();
        selectAlgorithm(FCFS);
        goToPage(0);

        setSize(1280, 780);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
    }

    // =====================================================================
    //  Layout: sidebar, pages, navigation bar
    // =====================================================================

    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(SIDEBAR);
        side.setPreferredSize(new Dimension(250, 0));

        JLabel title = new JLabel("CPU Scheduler");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        title.setBorder(new EmptyBorder(28, 24, 2, 12));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Simulator");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 15));
        sub.setForeground(new Color(140, 190, 255));
        sub.setBorder(new EmptyBorder(0, 24, 30, 12));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(title);
        side.add(sub);

        for (int i = 0; i < steps.length; i++) {
            steps[i] = new StepItem(i, STEP_NAMES[i]);
            side.add(steps[i]);
        }

        side.add(Box.createVerticalGlue());
        JLabel foot = new JLabel("<html>FCFS \u2022 SJF/SJN<br>Round Robin \u2022 Priority</html>");
        foot.setFont(new Font("SansSerif", Font.PLAIN, 12));
        foot.setForeground(new Color(120, 135, 165));
        foot.setBorder(new EmptyBorder(10, 24, 24, 12));
        foot.setAlignmentX(Component.LEFT_ALIGNMENT);
        side.add(foot);
        return side;
    }

    private JPanel buildNavBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER), new EmptyBorder(12, 24, 12, 24)));

        backButton.addActionListener(e -> goToPage(page - 1));
        nextButton.addActionListener(e -> onNext());
        replayButton.addActionListener(e -> playAnimation());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(replayButton);
        right.add(nextButton);
        bar.add(backButton, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    /** Step 1: pick an algorithm card, number of processes and (for RR) the time quantum. */
    private JPanel buildAlgorithmPage() {
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(24, 28, 16, 28));

        page.add(pageHeader("Choose a scheduling algorithm",
                new JLabel("Click a card to select it. You can come back and change it any time before running.")),
                BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);
        for (int i = 0; i < cards.length; i++) {
            cards[i] = new AlgoCard(i);
            grid.add(cards[i]);
        }
        page.add(grid, BorderLayout.CENTER);

        JPanel settings = card("Configuration");
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 6));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(0, 8, 8, 8));

        row.add(boldLabel("Number of processes"));
        countSpinner.setFont(new Font("SansSerif", Font.PLAIN, 15));
        countSpinner.setPreferredSize(new Dimension(90, 30));
        countSpinner.addChangeListener(e -> inputModel.setRowCount((Integer) countSpinner.getValue()));
        row.add(countSpinner);

        quantumBox.setOpaque(false);
        quantumBox.add(boldLabel("      Time quantum"));
        quantumSpinner.setFont(new Font("SansSerif", Font.PLAIN, 15));
        quantumSpinner.setPreferredSize(new Dimension(90, 30));
        quantumBox.add(quantumSpinner);
        row.add(quantumBox);

        settings.add(row, BorderLayout.CENTER);
        page.add(settings, BorderLayout.SOUTH);
        return page;
    }

    /** Step 2: process table with add / remove buttons. */
    private JPanel buildProcessPage() {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(24, 28, 16, 28));

        page.add(pageHeader("Enter process details", processHint), BorderLayout.NORTH);

        styleTable(inputTable);
        inputTable.setRowHeight(32);
        inputTable.setDefaultRenderer(Object.class, new CenterRenderer(false));
        inputTable.setDefaultRenderer(Integer.class, new CenterRenderer(false));
        inputTable.setSurrendersFocusOnKeystroke(true);
        JScrollPane scroll = new JScrollPane(inputTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        page.add(scroll, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        JButton add = styledButton("+  Add Process", ACCENT);
        JButton remove = styledButton("\u2212  Remove Last", CORAL);
        JButton sample = styledButton("Load Sample Data", SKY);
        add.addActionListener(e -> changeCount(1));
        remove.addActionListener(e -> changeCount(-1));
        sample.addActionListener(e -> loadSample());
        buttons.add(add);
        buttons.add(remove);
        buttons.add(sample);
        page.add(buttons, BorderLayout.SOUTH);
        return page;
    }

    /** Step 3: summary tiles, execution order chips, Gantt chart and result table. */
    private JPanel buildResultPage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(24, 28, 16, 28));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        resultTitle.setFont(new Font("SansSerif", Font.BOLD, 24));
        resultTitle.setForeground(TEXT);
        resultTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(resultTitle);
        top.add(Box.createVerticalStrut(10));

        JLabel orderLabel = new JLabel("Process execution order");
        orderLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        orderLabel.setForeground(MUTED);
        orderLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(orderLabel);

        chipsPanel.setLayout(new BoxLayout(chipsPanel, BoxLayout.X_AXIS));
        chipsPanel.setOpaque(false);
        JScrollPane chipScroll = new JScrollPane(chipsPanel,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        chipScroll.setBorder(null);
        chipScroll.setOpaque(false);
        chipScroll.getViewport().setOpaque(false);
        chipScroll.setPreferredSize(new Dimension(0, 62));
        chipScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        chipScroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(chipScroll);
        top.add(Box.createVerticalStrut(6));

        JPanel tiles = new JPanel(new GridLayout(1, 3, 12, 0));
        tiles.setOpaque(false);
        tiles.setPreferredSize(new Dimension(0, 80));
        tiles.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        tiles.setAlignmentX(Component.LEFT_ALIGNMENT);
        tiles.add(statTile("Average Turnaround Time", tatValue, ACCENT));
        tiles.add(statTile("Average Waiting Time", wtValue, CORAL));
        tiles.add(statTile("Total Time", timeValue, SKY));
        top.add(tiles);
        page.add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);

        JPanel ganttCard = card("Gantt Chart");
        JScrollPane ganttScroll = new JScrollPane(gantt,
                JScrollPane.VERTICAL_SCROLLBAR_NEVER, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        ganttScroll.setBorder(null);
        ganttScroll.setPreferredSize(new Dimension(0, 140));
        ganttCard.add(ganttScroll, BorderLayout.CENTER);
        center.add(ganttCard, BorderLayout.NORTH);

        JPanel tableCard = card("Completion, Turnaround and Waiting Time");
        styleTable(resultTable);
        resultTable.setRowHeight(30);
        resultTable.setDefaultRenderer(Object.class, new CenterRenderer(true));
        resultTable.setModel(emptyResultModel(false));
        JScrollPane tableScroll = new JScrollPane(resultTable);
        tableScroll.setBorder(null);
        tableCard.add(tableScroll, BorderLayout.CENTER);
        center.add(tableCard, BorderLayout.CENTER);

        page.add(center, BorderLayout.CENTER);
        return page;
    }

    // =====================================================================
    //  Navigation
    // =====================================================================

    private void goToPage(int target) {
        stopEditing();
        page = Math.max(0, Math.min(2, target));
        pageLayout.show(pageHost, String.valueOf(page));

        for (int i = 0; i < steps.length; i++) {
            steps[i].setState(i == page, i < 2 || hasResult);
        }

        backButton.setVisible(page > 0);
        replayButton.setVisible(page == 2);
        switch (page) {
            case 0:
                nextButton.setText("Next: Enter Processes  \u2192");
                break;
            case 1:
                backButton.setText("\u2190  Back");
                nextButton.setText("\u25B6  Run Simulation");
                break;
            default:
                backButton.setText("\u2190  Edit Processes");
                nextButton.setText("New Simulation");
        }
    }

    private void onNext() {
        if (page == 0) {
            goToPage(1);
        } else if (page == 1) {
            runSimulation();
        } else {
            resetAll();
        }
    }

    // =====================================================================
    //  Actions
    // =====================================================================

    private void selectAlgorithm(int algo) {
        selectedAlgo = algo;
        for (int i = 0; i < cards.length; i++) {
            cards[i].setSelected(i == algo);
        }
        quantumBox.setVisible(algo == RR);
        stopEditing();
        inputModel.setShowPriority(algo == PRIORITY);

        String need = "Fill in the Arrival Time and Burst Time of each process.";
        if (algo == PRIORITY) {
            need = "Fill in Arrival Time, Burst Time and Priority. A lower priority number means a higher priority.";
        } else if (algo == RR) {
            need = "Fill in Arrival Time and Burst Time. The time quantum is set in step 1.";
        }
        processHint.setText(ALGO_NAMES[algo] + "  \u2022  " + need);

        hasResult = false;
        stopAnimation();
        for (int i = 0; i < steps.length; i++) {
            steps[i].setState(i == page, i < 2);
        }
    }

    private void changeCount(int delta) {
        int value = (Integer) countSpinner.getValue() + delta;
        if (value >= 1 && value <= MAX_PROCESSES) {
            stopEditing();
            countSpinner.setValue(value);
        }
    }

    private void runSimulation() {
        stopEditing();
        try {
            countSpinner.commitEdit();
            quantumSpinner.commitEdit();
        } catch (ParseException ex) {
            error("Please enter whole numbers in the number fields.");
            return;
        }

        List<SimProcess> processes = new ArrayList<>();
        for (int i = 0; i < inputModel.rows.size(); i++) {
            int[] r = inputModel.rows.get(i);
            String id = "P" + (i + 1);
            if (r[0] < 0) {
                error(id + ": Arrival Time must be 0 or higher.");
                return;
            }
            if (r[1] < 1) {
                error(id + ": Burst Time must be at least 1.");
                return;
            }
            if (selectedAlgo == PRIORITY && r[2] < 0) {
                error(id + ": Priority must be 0 or higher.");
                return;
            }
            processes.add(new SimProcess(id, r[0], r[1], r[2]));
        }

        Scheduler scheduler;
        switch (selectedAlgo) {
            case SJF:
                scheduler = new SJFScheduler();
                break;
            case RR:
                scheduler = new RoundRobinScheduler((Integer) quantumSpinner.getValue());
                break;
            case PRIORITY:
                scheduler = new PriorityScheduler();
                break;
            default:
                scheduler = new FCFSScheduler();
        }
        showResult(scheduler.run(processes), selectedAlgo == PRIORITY);
        hasResult = true;
        goToPage(2);
        playAnimation();
    }

    private void showResult(SimulationResult result, boolean showPriority) {
        resultTitle.setText(result.getAlgorithmName());

        // execution order chips
        chipsPanel.removeAll();
        List<String> order = result.getExecutionOrder();
        for (int i = 0; i < order.size(); i++) {
            if (i > 0) {
                JLabel arrow = new JLabel("\u2192");
                arrow.setFont(new Font("SansSerif", Font.BOLD, 16));
                arrow.setForeground(MUTED);
                arrow.setBorder(new EmptyBorder(0, 6, 0, 6));
                chipsPanel.add(arrow);
            }
            JLabel chip = new JLabel(order.get(i), SwingConstants.CENTER);
            chip.setOpaque(true);
            chip.setBackground(GanttPanel.colorFor(order.get(i)));
            chip.setForeground(TEXT);
            chip.setFont(new Font("SansSerif", Font.BOLD, 14));
            chip.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(90, 90, 110)), new EmptyBorder(6, 14, 6, 14)));
            chipsPanel.add(chip);
        }
        chipsPanel.revalidate();
        chipsPanel.repaint();

        gantt.setResult(result.getGantt());

        DefaultTableModel model = emptyResultModel(showPriority);
        for (SimProcess p : result.getProcesses()) {
            List<Object> row = new ArrayList<>();
            row.add(p.getId());
            row.add(p.getArrivalTime());
            row.add(p.getBurstTime());
            if (showPriority) {
                row.add(p.getPriority());
            }
            row.add(p.getCompletionTime());
            row.add(p.getTurnaroundTime());
            row.add(p.getWaitingTime());
            model.addRow(row.toArray());
        }
        resultTable.setModel(model);

        tatValue.setText(String.format("%.2f", result.getAverageTurnaroundTime()));
        wtValue.setText(String.format("%.2f", result.getAverageWaitingTime()));
        timeValue.setText(String.valueOf(gantt.getTotalTime()));
    }

    private static DefaultTableModel emptyResultModel(boolean showPriority) {
        List<String> cols = new ArrayList<>(List.of("Process ID", "Arrival Time", "Burst Time"));
        if (showPriority) {
            cols.add("Priority");
        }
        cols.add("Completion (CT)");
        cols.add("Turnaround (TAT)");
        cols.add("Waiting (WT)");
        return new DefaultTableModel(cols.toArray(new String[0]), 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Reveals the Gantt chart one time unit at a time. */
    private void playAnimation() {
        stopAnimation();
        final int total = gantt.getTotalTime();
        if (total == 0) {
            return;
        }
        final int[] t = {0};
        gantt.setReveal(0);
        int delay = Math.max(30, Math.min(300, 2500 / total));
        animTimer = new Timer(delay, e -> {
            t[0]++;
            gantt.setReveal(t[0]);
            if (t[0] >= total) {
                animTimer.stop();
            }
        });
        animTimer.start();
    }

    private void stopAnimation() {
        if (animTimer != null) {
            animTimer.stop();
        }
    }

    private void loadSample() {
        stopEditing();
        int[][] sample = {{0, 5, 2}, {1, 3, 1}, {2, 8, 4}, {3, 6, 3}};
        inputModel.rows.clear();
        for (int[] s : sample) {
            inputModel.rows.add(s.clone());
        }
        inputModel.fireTableDataChanged();
        countSpinner.setValue(sample.length);
        quantumSpinner.setValue(2);
    }

    private void resetAll() {
        stopAnimation();
        stopEditing();
        inputModel.rows.clear();
        for (int i = 0; i < 3; i++) {
            inputModel.rows.add(new int[]{0, 1, 1});
        }
        inputModel.fireTableDataChanged();
        countSpinner.setValue(3);
        quantumSpinner.setValue(2);
        selectAlgorithm(FCFS);
        goToPage(0);
    }

    private void stopEditing() {
        if (inputTable.isEditing()) {
            inputTable.getCellEditor().stopCellEditing();
        }
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Invalid Input", JOptionPane.WARNING_MESSAGE);
    }

    // =====================================================================
    //  Custom components
    // =====================================================================

    /** One item in the sidebar. Click to jump to that step (if it is available). */
    private class StepItem extends JLabel {
        private boolean available = true;

        StepItem(int index, String text) {
            super(text);
            setOpaque(true);
            setBorder(new EmptyBorder(15, 24, 15, 12));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (available) {
                        goToPage(index);
                    }
                }
            });
        }

        void setState(boolean active, boolean available) {
            this.available = available;
            setBackground(active ? ACCENT : SIDEBAR);
            setForeground(active ? Color.WHITE : available ? new Color(200, 210, 230) : new Color(100, 115, 145));
            setFont(new Font("SansSerif", active ? Font.BOLD : Font.PLAIN, 15));
        }
    }

    /** A big clickable card for one algorithm. */
    private class AlgoCard extends JPanel {
        AlgoCard(int index) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JLabel code = new JLabel(ALGO_SHORT[index]);
            code.setFont(new Font("SansSerif", Font.BOLD, 13));
            code.setForeground(ACCENT);
            JLabel name = new JLabel(ALGO_NAMES[index]);
            name.setFont(new Font("SansSerif", Font.BOLD, 20));
            name.setForeground(TEXT);
            JLabel tag = new JLabel(ALGO_TAG[index]);
            tag.setFont(new Font("SansSerif", Font.BOLD, 12));
            tag.setForeground(index==RR ? CORAL : SKY);
            JLabel desc = new JLabel("<html><body style='width:260px'>" + ALGO_DESC[index] + "</body></html>");
            desc.setFont(new Font("SansSerif", Font.PLAIN, 14));
            desc.setForeground(MUTED);

            for (JLabel l : new JLabel[]{code, name, tag, desc}) {
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
            }
            add(code);
            add(Box.createVerticalStrut(4));
            add(name);
            add(Box.createVerticalStrut(4));
            add(tag);
            add(Box.createVerticalStrut(10));
            add(desc);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectAlgorithm(index);
                }
            });
            setSelected(false);
        }

        void setSelected(boolean selected) {
            setBackground(selected ? new Color(224, 247, 244) : Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(selected ? ACCENT : BORDER, selected ? 3 : 1),
                    new EmptyBorder(selected ? 15 : 17, selected ? 18 : 20, 16, 18)));
            repaint();
        }
    }

    /** Rows are {arrival, burst, priority}. The Priority column is only shown for Priority Scheduling. */
    private static class InputTableModel extends AbstractTableModel {
        private static final String[] NAMES = {"Process ID", "Arrival Time", "Burst Time", "Priority"};
        final List<int[]> rows = new ArrayList<>();
        private boolean showPriority;

        void setShowPriority(boolean show) {
            this.showPriority = show;
            fireTableStructureChanged();
        }

        void setRowCount(int n) {
            while (rows.size() < n) {
                rows.add(new int[]{0, 1, 1});
            }
            while (rows.size() > n) {
                rows.remove(rows.size() - 1);
            }
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return showPriority ? 4 : 3; }
        @Override public String getColumnName(int c) { return NAMES[c]; }
        @Override public Class<?> getColumnClass(int c) { return c == 0 ? String.class : Integer.class; }
        @Override public boolean isCellEditable(int r, int c) { return c > 0; }

        @Override
        public Object getValueAt(int r, int c) {
            return c == 0 ? "P" + (r + 1) : rows.get(r)[c - 1];
        }

        @Override
        public void setValueAt(Object value, int r, int c) {
            if (c > 0 && value instanceof Integer) {
                rows.get(r)[c - 1] = (Integer) value;
                fireTableCellUpdated(r, c);
            }
        }
    }

    /** Centered cells; optionally colors the first column with the process color of the Gantt chart. */
    private static class CenterRenderer extends DefaultTableCellRenderer {
        private final boolean colorFirstColumn;

        CenterRenderer(boolean colorFirstColumn) {
            this.colorFirstColumn = colorFirstColumn;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                       boolean focus, int row, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, false, row, col);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            l.setFont(new Font("SansSerif", col == 0 ? Font.BOLD : Font.PLAIN, 15));
            if (colorFirstColumn && col == 0) {
                l.setBackground(GanttPanel.colorFor(String.valueOf(v)));
                l.setForeground(TEXT);
            } else if (!sel) {
                l.setBackground(row % 2 == 0 ? Color.WHITE : new Color(246, 248, 252));
                l.setForeground(TEXT);
            }
            return l;
        }
    }

    // =====================================================================
    //  Styling helpers
    // =====================================================================

    private static JPanel pageHeader(String title, JLabel subtitle) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 26));
        t.setForeground(TEXT);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setBorder(new EmptyBorder(4, 0, 6, 0));
        p.add(t);
        p.add(subtitle);
        return p;
    }

    private static JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createLineBorder(BORDER));
        JLabel h = new JLabel(title);
        h.setFont(new Font("SansSerif", Font.BOLD, 15));
        h.setForeground(TEXT);
        h.setBorder(new EmptyBorder(12, 16, 8, 16));
        p.add(h, BorderLayout.NORTH);
        return p;
    }

    private static JLabel boldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 14));
        l.setForeground(TEXT);
        return l;
    }

    private static JPanel statTile(String title, JLabel value, Color color) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createLineBorder(BORDER));
        JPanel stripe = new JPanel();
        stripe.setBackground(color);
        stripe.setPreferredSize(new Dimension(8, 0));
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.setBorder(new EmptyBorder(8, 16, 8, 8));
        JLabel t = new JLabel(title);
        t.setFont(new Font("SansSerif", Font.BOLD, 13));
        t.setForeground(MUTED);
        value.setFont(new Font("SansSerif", Font.BOLD, 28));
        value.setForeground(color);
        text.add(t);
        text.add(value);
        p.add(stripe, BorderLayout.WEST);
        p.add(text, BorderLayout.CENTER);
        return p;
    }

    private static JButton styledButton(String text, Color color) {
        JButton b = new JButton(text);
        b.setBackground(color);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("SansSerif", Font.BOLD, 14));
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(11, 20, 11, 20));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static void styleTable(JTable table) {
        table.setFont(new Font("SansSerif", Font.PLAIN, 15));
        table.setForeground(TEXT);
        table.setGridColor(new Color(230, 233, 242));
        table.setSelectionBackground(new Color(200, 238, 232));
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                           boolean focus, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, false, false, row, col);
                l.setOpaque(true);
                l.setBackground(SIDEBAR);
                l.setForeground(Color.WHITE);
                l.setFont(new Font("SansSerif", Font.BOLD, 13));
                l.setHorizontalAlignment(SwingConstants.CENTER);
                l.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(60, 78, 110)));
                return l;
            }
        });
    }
}
