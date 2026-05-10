import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.stream.*;

public class SchedulingSimulator extends JFrame {

    static final Color C_BG      = new Color(0x08, 0x0C, 0x14);
    static final Color C_SURF    = new Color(0x0E, 0x14, 0x24);
    static final Color C_SURF2   = new Color(0x13, 0x1C, 0x30);
    static final Color C_SURF3   = new Color(0x1A, 0x25, 0x3E);
    static final Color C_BORDER  = new Color(0x22, 0x33, 0x55);
    static final Color C_TEXT    = new Color(0xD0, 0xDF, 0xFF);
    static final Color C_MUTED   = new Color(0x40, 0x55, 0x80);
    static final Color C_SJF     = new Color(0x00, 0xE5, 0xC8);
    static final Color C_PR      = new Color(0xFF, 0x6E, 0xB4);
    static final Color C_GREEN   = new Color(0x2E, 0xFF, 0x9A);
    static final Color C_RED     = new Color(0xFF, 0x5A, 0x5A);
    static final Color C_YELLOW  = new Color(0xFF, 0xD0, 0x60);

    static final Color[] PALETTE = {
            new Color(0x00,0xE5,0xC8), new Color(0xFF,0x6E,0xB4),
            new Color(0x2E,0xFF,0x9A), new Color(0xFF,0xD0,0x60),
            new Color(0xFF,0x5A,0x5A), new Color(0xA0,0x80,0xFF),
            new Color(0x55,0xA8,0xFF), new Color(0xFF,0x90,0x30),
            new Color(0xE8,0x70,0xF8), new Color(0x30,0xD8,0x90)
    };

    static final Font F_MONO  = new Font("Monospaced", Font.PLAIN,  13);
    static final Font F_MONOB = new Font("Monospaced", Font.BOLD,   13);
    static final Font F_SMALL = new Font("Monospaced", Font.PLAIN,  11);

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    static class Process {
        String pid; int at, bt, pr, rem; Color color;
        Process(String pid, int at, int bt, int pr, Color color) {
            this.pid=pid; this.at=at; this.bt=bt; this.pr=pr; this.rem=bt; this.color=color;
        }
    }

    static class Block {
        String pid; Color color; int start, end;
        Block(String pid, Color color, int start, int end) {
            this.pid=pid; this.color=color; this.start=start; this.end=end;
        }
        int dur() { return end - start; }
    }

    static class Metric {
        String pid; Color color;
        int at, bt, pr, ct, tat, wt, rt;
        Metric(Process p, int ct, int firstRun) {
            pid=p.pid; color=p.color;
            at=p.at; bt=p.bt; pr=p.pr;
            this.ct=ct;
            tat=ct-p.at; wt=tat-p.bt; rt=firstRun-p.at;
        }
    }

    static class SimOutput {
        List<Block>  schedule;
        List<Metric> metrics;
    }

    static SimOutput runSJF(List<Process> procs) {
        return simulate(procs, Comparator
                .comparingInt((Process p) -> p.rem)
                .thenComparingInt(p -> p.at)
                .thenComparing(p -> p.pid));
    }

    static SimOutput runPriority(List<Process> procs) {
        return simulate(procs, Comparator
                .comparingInt((Process p) -> p.pr)
                .thenComparingInt(p -> p.at)
                .thenComparing(p -> p.pid));
    }

    static SimOutput simulate(List<Process> procs, Comparator<Process> cmp) {
        int n = procs.size();
        int[] ct = new int[n], firstRun = new int[n];
        Arrays.fill(firstRun, -1);

        List<Block> rawSchedule = new ArrayList<>();
        int time = 0, completed = 0;
        int lastIdx = -1, blockStart = 0;

        for (Process p : procs) p.rem = p.bt;

        while (completed < n) {
            List<Integer> avail = new ArrayList<>();
            for (int i = 0; i < n; i++)
                if (procs.get(i).rem > 0 && procs.get(i).at <= time) avail.add(i);

            if (avail.isEmpty()) {
                if (lastIdx != -1) {
                    rawSchedule.add(new Block(procs.get(lastIdx).pid, procs.get(lastIdx).color, blockStart, time));
                    lastIdx = -1;
                }
                int nextTime = Integer.MAX_VALUE;
                for (int i = 0; i < n; i++)
                    if (procs.get(i).rem > 0) nextTime = Math.min(nextTime, procs.get(i).at);
                time = nextTime;
                continue;
            }

            avail.sort((a, b) -> cmp.compare(procs.get(a), procs.get(b)));
            int idx = avail.get(0);
            Process p = procs.get(idx);

            if (firstRun[idx] == -1) firstRun[idx] = time;

            if (lastIdx != idx) {
                if (lastIdx != -1) {
                    rawSchedule.add(new Block(procs.get(lastIdx).pid, procs.get(lastIdx).color, blockStart, time));
                }
                blockStart = time;
                lastIdx = idx;
            }

            p.rem--;
            time++;

            if (p.rem == 0) {
                completed++;
                ct[idx] = time;
                rawSchedule.add(new Block(p.pid, p.color, blockStart, time));
                lastIdx = -1;
            }
        }

        List<Block> merged = new ArrayList<>();
        if (!rawSchedule.isEmpty()) {
            Block curr = rawSchedule.get(0);
            for (int i = 1; i < rawSchedule.size(); i++) {
                Block next = rawSchedule.get(i);
                if (next.pid.equals(curr.pid) && next.start == curr.end) {
                    curr.end = next.end;
                } else {
                    merged.add(curr);
                    curr = next;
                }
            }
            merged.add(curr);
        }

        List<Metric> metrics = new ArrayList<>();
        for (int i = 0; i < n; i++)
            metrics.add(new Metric(procs.get(i), ct[i], firstRun[i]));

        SimOutput out = new SimOutput();
        out.schedule = merged;
        out.metrics  = metrics;
        return out;
    }

    static double avg(List<Metric> m, java.util.function.ToIntFunction<Metric> fn) {
        return m.stream().mapToInt(fn).average().orElse(0);
    }

    static class GanttPanel extends JPanel {
        List<Block> schedule;
        static final int BH = 56, TH = 24, PX = 60, PAD = 20;

        GanttPanel() {
            setBackground(C_SURF2);
            setBorder(new EmptyBorder(10,10,10,10));
            setPreferredSize(new Dimension(400, BH + TH + 28));
        }

        void setSchedule(List<Block> s) {
            schedule = s;
            if (s != null && !s.isEmpty()) {
                int total = s.get(s.size()-1).end - s.get(0).start;
                setPreferredSize(new Dimension(Math.max(total*PX+PAD*2+40, 400), BH+TH+28));
            }
            revalidate(); repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (schedule == null || schedule.isEmpty()) {
                g0.setColor(C_MUTED); g0.setFont(F_SMALL);
                g0.drawString("No data.", PAD, 30); return;
            }
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int tMin = schedule.get(0).start;
            int x = PAD, y = 8;

            for (Block b : schedule) {
                int w = b.dur() * PX;

                g.setColor(alpha(b.color, 30));
                g.fillRoundRect(x-2, y-2, w+4, BH+4, 12, 12);

                GradientPaint gp = new GradientPaint(x,y, b.color.brighter(), x, y+BH, alpha(b.color, 180));
                g.setPaint(gp);
                g.fillRoundRect(x, y, w, BH, 10, 10);

                g.setColor(alpha(b.color, 200));
                g.setStroke(new BasicStroke(1.2f));
                g.drawRoundRect(x, y, w, BH, 10, 10);

                if (w >= 22) {
                    g.setColor(new Color(8, 12, 24, 230));
                    g.setFont(F_MONOB);
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(b.pid, x+(w-fm.stringWidth(b.pid))/2,
                            y+(BH+fm.getAscent()-fm.getDescent())/2);
                }
                x += w;
            }

            g.setFont(F_SMALL);
            Set<Integer> times = new LinkedHashSet<>();
            for (Block b : schedule) { times.add(b.start); times.add(b.end); }

            for (int t : times) {
                int px = PAD + (t - tMin) * PX;
                String lbl = String.valueOf(t);
                g.setColor(C_MUTED);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(lbl, px - fm.stringWidth(lbl)/2, y+BH+18);
                g.setColor(C_BORDER);
                g.drawLine(px, y+BH+2, px, y+BH+6);
            }
        }
    }

    static JLabel sectionTitle(String text, Color accent) {
        JLabel l = new JLabel("  ▌  " + text);
        l.setFont(new Font("Monospaced", Font.BOLD, 11));
        l.setForeground(accent);
        l.setBorder(new EmptyBorder(0, 0, 10, 0));
        return l;
    }

    static JPanel card(Color accent) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(C_SURF);
        p.setBorder(new CompoundBorder(
                new MatteBorder(2, 0, 0, 0, accent),
                new CompoundBorder(
                        new LineBorder(C_BORDER, 1),
                        new EmptyBorder(16, 16, 16, 16)
                )
        ));
        return p;
    }

    static JTable styledTable(DefaultTableModel model) {
        JTable t = new JTable(model) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                boolean avg = row == getRowCount()-1 && "— Avg".equals(model.getValueAt(row,0));
                c.setBackground(avg ? C_SURF3 : (row%2==0 ? C_SURF2 : C_SURF));
                c.setForeground(avg ? C_GREEN : C_TEXT);
                ((JComponent)c).setFont(avg ? F_MONOB : F_MONO);
                return c;
            }
        };
        t.setBackground(C_SURF2); t.setForeground(C_TEXT);
        t.setFont(F_MONO); t.setRowHeight(27);
        t.setGridColor(C_BORDER);
        t.setSelectionBackground(C_SURF3); t.setSelectionForeground(C_TEXT);
        t.setShowGrid(true); t.setIntercellSpacing(new Dimension(1,1));
        JTableHeader h = t.getTableHeader();
        h.setBackground(C_SURF3); h.setForeground(C_MUTED);
        h.setFont(F_SMALL); h.setBorder(new LineBorder(C_BORDER,1));
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < t.getColumnCount(); i++)
            t.getColumnModel().getColumn(i).setCellRenderer(center);
        t.setEnabled(false);
        return t;
    }

    static JScrollPane scrollTable(JTable t) {
        JScrollPane sp = new JScrollPane(t);
        sp.setBackground(C_SURF2); sp.getViewport().setBackground(C_SURF2);
        sp.setBorder(new LineBorder(C_BORDER,1));
        sp.setAlignmentX(LEFT_ALIGNMENT);
        sp.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        return sp;
    }

    static JButton makeBtn(String text, Color fg, Color bg) {
        JButton b = new JButton(text);
        b.setFont(F_SMALL); b.setForeground(fg); b.setBackground(bg);
        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(
                new LineBorder(C_BORDER,1,true), new EmptyBorder(5,12,5,12)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(C_SURF3); }
            public void mouseExited (MouseEvent e) { b.setBackground(bg); }
        });
        return b;
    }

    static JPanel hSep() {
        JPanel sep = new JPanel(); sep.setBackground(C_BORDER);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        sep.setAlignmentX(LEFT_ALIGNMENT); return sep;
    }

    static final Object[][][] SAMPLES = {
            {{"P1","0","7","3"},{"P2","2","4","1"},{"P3","4","1","4"},{"P4","5","4","2"},{"P5","7","2","2"}},
            {{"P1","0","10","1"},{"P2","1","2","4"},{"P3","2","6","2"},{"P4","3","1","5"},{"P5","4","8","1"}},
            {{"P1","0","3","1"},{"P2","0","2","1"},{"P3","0","9","4"},{"P4","0","4","2"},{"P5","0","1","1"}},
    };

    DefaultTableModel inputModel;
    JTable inputTable;
    JLabel errorLabel;
    ActionListener runListener;

    JPanel buildInputPanel() {
        JPanel p = card(C_SJF);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        p.add(sectionTitle("INPUT — PROCESS TABLE", C_SJF));

        JTextArea rule = new JTextArea(
                "Priority Rule: Lower number = Higher priority (1 runs before 3).\n" +
                        "Both algorithms are Preemptive.  Tie-breaking: earliest AT → PID alpha.");
        rule.setFont(F_SMALL); rule.setForeground(C_PR); rule.setBackground(C_SURF3);
        rule.setEditable(false); rule.setLineWrap(true); rule.setWrapStyleWord(true);
        rule.setBorder(new CompoundBorder(
                new LineBorder(alpha(C_PR,80),1,true), new EmptyBorder(8,12,8,12)));
        rule.setAlignmentX(LEFT_ALIGNMENT);
        rule.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        p.add(rule); p.add(Box.createVerticalStrut(10));

        String[] cols = {"Process ID","Arrival Time","Burst Time","Priority"};
        inputModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return true; }
        };
        inputTable = new JTable(inputModel) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                c.setBackground(row%2==0 ? C_SURF2 : C_SURF3);
                c.setForeground(C_TEXT); ((JComponent)c).setFont(F_MONO);
                return c;
            }
        };
        inputTable.setBackground(C_SURF2); inputTable.setForeground(C_TEXT);
        inputTable.setFont(F_MONO); inputTable.setRowHeight(28);
        inputTable.setGridColor(C_BORDER);
        inputTable.setSelectionBackground(C_SURF3); inputTable.setSelectionForeground(C_TEXT);
        inputTable.setShowGrid(true); inputTable.setIntercellSpacing(new Dimension(1,1));
        JTableHeader th = inputTable.getTableHeader();
        th.setBackground(C_SURF3); th.setForeground(C_MUTED);
        th.setFont(F_SMALL); th.setBorder(new LineBorder(C_BORDER,1));
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i=0;i<inputTable.getColumnCount();i++)
            inputTable.getColumnModel().getColumn(i).setCellRenderer(center);

        JScrollPane ts = new JScrollPane(inputTable);
        ts.setBackground(C_SURF2); ts.getViewport().setBackground(C_SURF2);
        ts.setBorder(new LineBorder(C_BORDER,1));
        ts.setPreferredSize(new Dimension(0,165));
        ts.setMaximumSize(new Dimension(Integer.MAX_VALUE, 165));
        ts.setAlignmentX(LEFT_ALIGNMENT);
        p.add(ts); p.add(Box.createVerticalStrut(8));

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));
        btnRow.setBackground(C_SURF); btnRow.setAlignmentX(LEFT_ALIGNMENT);
        JButton addBtn    = makeBtn("＋ Add Row",    C_TEXT, C_SURF2);
        JButton delBtn    = makeBtn("− Remove Last", C_RED,  C_SURF2);
        JButton sA        = makeBtn("⊡ Sample A",   C_TEXT, C_SURF2);
        JButton sB        = makeBtn("⊡ Sample B",   C_TEXT, C_SURF2);
        JButton sC        = makeBtn("⊡ Sample C",   C_TEXT, C_SURF2);
        JButton clrBtn    = makeBtn("✕ Clear",       C_RED,  C_SURF2);
        btnRow.add(addBtn); btnRow.add(delBtn); btnRow.add(sA);
        btnRow.add(sB); btnRow.add(sC); btnRow.add(clrBtn);
        p.add(btnRow);

        errorLabel = new JLabel(" ");
        errorLabel.setFont(F_SMALL); errorLabel.setForeground(C_RED);
        errorLabel.setBorder(new EmptyBorder(4,2,4,2));
        errorLabel.setAlignmentX(LEFT_ALIGNMENT);
        p.add(errorLabel);

        p.add(Box.createVerticalStrut(6));
        p.add(hSep());
        p.add(Box.createVerticalStrut(12));

        JButton runBtn = new JButton("▶   RUN SIMULATION");
        runBtn.setFont(new Font("SansSerif", Font.BOLD, 15));
        runBtn.setBackground(C_SJF); runBtn.setForeground(new Color(6,10,18));
        runBtn.setFocusPainted(false);
        runBtn.setBorder(new CompoundBorder(
                new LineBorder(C_SJF.darker(),1,true), new EmptyBorder(12,34,12,34)));
        runBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        runBtn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { runBtn.setBackground(C_SJF.brighter()); }
            public void mouseExited (MouseEvent e) { runBtn.setBackground(C_SJF); }
        });
        runBtn.setAlignmentX(LEFT_ALIGNMENT);

        addBtn.addActionListener(e -> addRow());
        delBtn.addActionListener(e -> delRow());
        sA.addActionListener(e -> loadSample(0));
        sB.addActionListener(e -> loadSample(1));
        sC.addActionListener(e -> loadSample(2));
        clrBtn.addActionListener(e -> clearInput());
        runBtn.addActionListener(e -> { if (runListener!=null) runListener.actionPerformed(e); });

        p.add(runBtn);
        loadSample(0);
        return p;
    }

    void addRow() {
        inputModel.addRow(new Object[]{"P"+(inputModel.getRowCount()+1),"","",""});
    }
    void delRow() { int n=inputModel.getRowCount(); if(n>1) inputModel.removeRow(n-1); }
    void clearInput() { inputModel.setRowCount(0); addRow(); addRow(); addRow(); errorLabel.setText(" "); }
    void loadSample(int idx) {
        inputModel.setRowCount(0); errorLabel.setText(" ");
        for (Object[] row : SAMPLES[idx]) inputModel.addRow(row);
    }

    List<Process> getProcesses() {
        if (inputTable.isEditing()) inputTable.getCellEditor().stopCellEditing();
        List<Process> list = new ArrayList<>();
        List<String> errs = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (int r=0; r<inputModel.getRowCount(); r++) {
            String pid = cell(r,0), atS=cell(r,1), btS=cell(r,2), prS=cell(r,3);
            String lbl = "Row "+(r+1);
            if (pid.isEmpty()) { errs.add(lbl+": Process ID required."); continue; }
            if (seen.contains(pid)) { errs.add(lbl+": Duplicate PID \""+pid+"\"."); continue; }
            seen.add(pid);
            int at,bt,pr;
            try { at=Integer.parseInt(atS); } catch(NumberFormatException e) { errs.add(lbl+": Arrival Time must be a number."); continue; }
            if (at<0) { errs.add(lbl+": Arrival Time cannot be negative."); continue; }
            try { bt=Integer.parseInt(btS); } catch(NumberFormatException e) { errs.add(lbl+": Burst Time required."); continue; }
            if (bt<=0) { errs.add(lbl+": Burst Time must be > 0."); continue; }
            try { pr=Integer.parseInt(prS); } catch(NumberFormatException e) { errs.add(lbl+": Priority required."); continue; }
            if (pr<1) { errs.add(lbl+": Priority must be ≥ 1."); continue; }
            list.add(new Process(pid, at, bt, pr, PALETTE[list.size()%PALETTE.length]));
        }
        if (!errs.isEmpty()) { errorLabel.setText("<html><font color='#FF5A5A'>✗ "+String.join("<br>✗ ",errs)+"</font></html>"); return null; }
        if (list.size()<2) { errorLabel.setText("<html><font color='#FF5A5A'>✗ Enter at least 2 processes.</font></html>"); return null; }
        errorLabel.setText(" ");
        return list;
    }

    String cell(int r, int c) { Object v=inputModel.getValueAt(r,c); return v==null?"":v.toString().trim(); }

    static JPanel buildResultsTable(String title, Color accent, List<Metric> metrics) {
        JPanel p = card(accent);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        p.add(sectionTitle(title, accent));

        String[] cols = {"PID","AT","BT","PRI","CT","TAT","WT","RT"};
        DefaultTableModel model = new DefaultTableModel(cols,0) {
            @Override public boolean isCellEditable(int r,int c){ return false; }
        };
        double sumTAT=0,sumWT=0,sumRT=0;
        for (Metric m : metrics) {
            model.addRow(new Object[]{m.pid,m.at,m.bt,m.pr,m.ct,m.tat,m.wt,m.rt});
            sumTAT+=m.tat; sumWT+=m.wt; sumRT+=m.rt;
        }
        int n=metrics.size();
        if (n>0) model.addRow(new Object[]{"— Avg","","","","",
                String.format("%.2f",sumTAT/n),
                String.format("%.2f",sumWT/n),
                String.format("%.2f",sumRT/n)});

        JTable t = styledTable(model);
        p.add(scrollTable(t));
        return p;
    }

    static JPanel buildComparison(List<Metric> sjfM, List<Metric> prM) {
        JPanel p = card(C_TEXT);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        p.add(sectionTitle("COMPARISON SUMMARY", C_TEXT));

        double sjfWT=avg(sjfM,m->m.wt), prWT=avg(prM,m->m.wt);
        double sjfTAT=avg(sjfM,m->m.tat), prTAT=avg(prM,m->m.tat);
        double sjfRT=avg(sjfM,m->m.rt), prRT=avg(prM,m->m.rt);

        JPanel hdr = new JPanel(new GridLayout(1,3,8,0));
        hdr.setBackground(C_SURF); hdr.setAlignmentX(LEFT_ALIGNMENT);
        hdr.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        hdr.add(centLabel("◆  SJF", C_SJF, Font.BOLD, 14));
        hdr.add(centLabel("Metric", C_MUTED, Font.PLAIN, 11));
        hdr.add(centLabel("★  Priority", C_PR, Font.BOLD, 14));
        p.add(hdr); p.add(Box.createVerticalStrut(8));

        String[][] rows = {
                {"Avg Waiting Time",    String.format("%.2f",sjfWT),  String.format("%.2f",prWT)},
                {"Avg Turnaround Time", String.format("%.2f",sjfTAT), String.format("%.2f",prTAT)},
                {"Avg Response Time",   String.format("%.2f",sjfRT),  String.format("%.2f",prRT)},
        };
        double[] sjfVals = {sjfWT,sjfTAT,sjfRT};
        double[] prVals  = {prWT, prTAT, prRT};

        for (int i=0; i<rows.length; i++) {
            boolean sjfWins = sjfVals[i] <= prVals[i];
            JPanel row = new JPanel(new GridLayout(1,3,8,0));
            row.setBackground(C_SURF); row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
            row.add(valBox(rows[i][1], sjfWins));
            row.add(centLabel(rows[i][0], C_MUTED, Font.PLAIN, 11));
            row.add(valBox(rows[i][2], !sjfWins));
            p.add(row); p.add(Box.createVerticalStrut(6));
        }

        double avgWTpr = prWT;
        List<Metric> starved = prM.stream()
                .filter(m -> m.wt > avgWTpr*2.2 && m.wt > 8)
                .collect(Collectors.toList());
        if (!starved.isEmpty()) {
            p.add(Box.createVerticalStrut(8));
            JTextArea warn = new JTextArea();
            warn.setFont(F_SMALL); warn.setForeground(C_YELLOW);
            warn.setBackground(new Color(0x1A,0x14,0x05));
            warn.setEditable(false); warn.setLineWrap(true); warn.setWrapStyleWord(true);
            warn.setBorder(new CompoundBorder(
                    new LineBorder(alpha(C_YELLOW,80),1,true), new EmptyBorder(10,12,10,12)));
            warn.setAlignmentX(LEFT_ALIGNMENT);
            StringBuilder sb = new StringBuilder("⚠  Starvation Risk (Priority Scheduling):\n");
            for (Metric m : starved)
                sb.append(String.format("  • %s (Priority %d, Burst %d) waited %d units — avg %.1f units.\n",
                        m.pid, m.pr, m.bt, m.wt, avgWTpr));
            warn.setText(sb.toString().trim());
            p.add(warn);
        }
        return p;
    }

    static JLabel centLabel(String text, Color c, int style, int size) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Monospaced", style, size));
        l.setForeground(c); return l;
    }

    static JPanel valBox(String val, boolean win) {
        JPanel vp = new JPanel(new BorderLayout());
        vp.setBackground(win ? new Color(0x06,0x20,0x12) : C_SURF2);
        vp.setBorder(new CompoundBorder(
                new LineBorder(win ? C_GREEN : C_BORDER, 1, true),
                new EmptyBorder(8,8,8,8)));
        JLabel l = new JLabel(val, SwingConstants.CENTER);
        l.setFont(new Font("Monospaced", Font.BOLD, 17));
        l.setForeground(win ? C_GREEN : C_MUTED);
        vp.add(l, BorderLayout.CENTER); return vp;
    }

    static JPanel buildAnalysis(List<Metric> sjfM, List<Metric> prM) {
        JPanel p = card(C_YELLOW);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        p.add(sectionTitle("ANALYSIS QUESTIONS", C_YELLOW));

        double sjfWT=avg(sjfM,m->m.wt), prWT=avg(prM,m->m.wt);
        double sjfTAT=avg(sjfM,m->m.tat), prTAT=avg(prM,m->m.tat);
        double sjfRT=avg(sjfM,m->m.rt), prRT=avg(prM,m->m.rt);

        List<Metric> byBT = new ArrayList<>(sjfM);
        byBT.sort(Comparator.comparingInt(m -> m.bt));
        int half=(byBT.size()+1)/2;
        double shortWT = avg(byBT.subList(0,half),m->m.wt);
        double longWT  = byBT.size()>half ? avg(byBT.subList(half,byBT.size()),m->m.wt) : shortWT;

        double avgWTpr = prWT;
        List<Metric> starved = prM.stream().filter(m->m.wt>avgWTpr*2.2&&m.wt>8).collect(Collectors.toList());
        int minPr = prM.stream().mapToInt(m->m.pr).min().orElse(1);
        List<Metric> topPri = prM.stream().filter(m->m.pr==minPr).collect(Collectors.toList());

        Object[][] qa = {
                {"Which algorithm had lower average waiting time?",
                        String.format("%s — SJF WT: %.2f | Priority WT: %.2f. %s",
                                sjfWT<=prWT?"SJF":"Priority", sjfWT, prWT,
                                sjfWT<=prWT?"SJF minimizes waiting by always choosing the shortest burst."
                                        :"Priority scheduling served high-priority processes quickly."),
                        C_SJF},
                {"Which algorithm had lower average turnaround time?",
                        String.format("%s — SJF TAT: %.2f | Priority TAT: %.2f.",
                                sjfTAT<=prTAT?"SJF":"Priority", sjfTAT, prTAT),
                        C_SJF},
                {"Did SJF favor short burst jobs over long ones?",
                        shortWT<longWT
                                ? String.format("Yes. Short jobs avg WT=%.2f vs %.2f for longer ones. SJF clearly favors short bursts.",shortWT,longWT)
                                : String.format("Difference was small (short WT: %.2f, long WT: %.2f), likely due to AT distribution.",shortWT,longWT),
                        C_SJF},
                {"Did Priority Scheduling benefit urgent processes?",
                        !topPri.isEmpty()
                                ? String.format("Yes. Process(es) %s (priority %d) had avg WT=%.2f — among the lowest in the Priority run.",
                                topPri.stream().map(m->m.pid).collect(Collectors.joining(", ")), minPr, avg(topPri,m->m.wt))
                                : "Priority 1 processes received preferential treatment.",
                        C_PR},
                {"Was starvation or unfair delay observed?",
                        !starved.isEmpty()
                                ? "⚠ Yes — "+starved.stream().map(m->m.pid+" (priority "+m.pr+") waited "+m.wt+" units")
                                .collect(Collectors.joining(", "))+" under Priority Scheduling."
                                : "No severe starvation detected. However, Priority Scheduling always carries starvation risk in dynamic systems.",
                        C_YELLOW},
                {"Which algorithm would you recommend for this workload?",
                        (sjfWT+sjfTAT)<=(prWT+prTAT)
                                ? String.format("SJF — better avg WT (%.2f) and TAT (%.2f). Best for batch workloads with known burst times.",sjfWT,sjfTAT)
                                : String.format("Priority — better avg WT (%.2f) and TAT (%.2f). Best when urgency must be respected.",prWT,prTAT),
                        C_GREEN},
        };

        for (Object[] item : qa) {
            String q=(String)item[0], a=(String)item[1]; Color acc=(Color)item[2];
            JPanel qp = new JPanel();
            qp.setLayout(new BoxLayout(qp, BoxLayout.Y_AXIS));
            qp.setBackground(C_SURF2);
            qp.setBorder(new CompoundBorder(
                    new MatteBorder(0,3,0,0,acc),
                    new CompoundBorder(new LineBorder(C_BORDER,1), new EmptyBorder(10,14,10,14))));
            qp.setAlignmentX(LEFT_ALIGNMENT);
            qp.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            JLabel ql = new JLabel(q); ql.setFont(new Font("Monospaced",Font.BOLD,10));
            ql.setForeground(C_MUTED); ql.setBorder(new EmptyBorder(0,0,5,0));
            ql.setAlignmentX(LEFT_ALIGNMENT);
            JTextArea al = new JTextArea(a);
            al.setFont(F_MONO); al.setForeground(C_TEXT); al.setBackground(C_SURF2);
            al.setEditable(false); al.setLineWrap(true); al.setWrapStyleWord(true);
            al.setAlignmentX(LEFT_ALIGNMENT);
            qp.add(ql); qp.add(al);
            p.add(qp); p.add(Box.createVerticalStrut(8));
        }
        return p;
    }

    static JPanel buildConclusion(List<Metric> sjfM, List<Metric> prM) {
        JPanel p = card(C_GREEN);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        p.add(sectionTitle("FINAL CONCLUSION", C_GREEN));

        double sjfWT=avg(sjfM,m->m.wt), prWT=avg(prM,m->m.wt);
        double sjfTAT=avg(sjfM,m->m.tat), prTAT=avg(prM,m->m.tat);
        double sjfRT=avg(sjfM,m->m.rt), prRT=avg(prM,m->m.rt);

        double avgWTpr=prWT;
        List<Metric> starved = prM.stream().filter(m->m.wt>avgWTpr*2.2&&m.wt>8).collect(Collectors.toList());
        String starvText = starved.isEmpty()
                ? "No starvation detected. Priority Scheduling still carries this risk in busier systems."
                : "Starvation detected — "+starved.stream().map(m->m.pid+" waited "+m.wt+" units").collect(Collectors.joining(", "))
                +" under Priority.\nIn practice, aging would be required to prevent indefinite delay.";

        String overall = (sjfWT+sjfTAT)<=(prWT+prTAT)?"SJF":"Priority";

        JTextArea body = new JTextArea(String.format(
                "Simulation on %d processes | Preemptive Scheduling\n\n" +
                        "  Avg Waiting Time    : SJF %.2f  vs  Priority %.2f  →  %s wins\n" +
                        "  Avg Turnaround Time : SJF %.2f  vs  Priority %.2f  →  %s wins\n" +
                        "  Avg Response Time   : SJF %.2f  vs  Priority %.2f  →  %s wins\n\n" +
                        "Trade-off:\n" +
                        "  SJF optimizes throughput — always picks the shortest available job.\n" +
                        "  Priority respects urgency — critical processes run first regardless of burst.\n\n" +
                        "Starvation:\n  %s\n\n" +
                        "Fairness:\n" +
                        "  SJF is fair to short jobs but can starve long ones indefinitely.\n" +
                        "  Priority is fair to urgent processes but can freeze low-priority ones.\n\n" +
                        "Overall Recommendation: %s\n  %s",
                sjfM.size(),
                sjfWT, prWT,  sjfWT<=prWT?"SJF":"Priority",
                sjfTAT,prTAT, sjfTAT<=prTAT?"SJF":"Priority",
                sjfRT, prRT,  sjfRT<=prRT?"SJF":"Priority",
                starvText,
                overall,
                overall.equals("SJF")
                        ? "Best for batch systems where burst times are known in advance."
                        : "Best for real-time systems where task urgency must be respected."
        ));
        body.setFont(F_MONO); body.setForeground(C_TEXT); body.setBackground(C_SURF2);
        body.setEditable(false); body.setLineWrap(true); body.setWrapStyleWord(true);
        body.setBorder(new EmptyBorder(14,16,14,16));
        body.setAlignmentX(LEFT_ALIGNMENT);
        p.add(body);
        return p;
    }

    class MainScrollPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) { return Math.max(20, visibleRect.height - 20); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    GanttPanel sjfGantt, prGantt;
    JPanel     ganttSection, resultsSection, cmpSection, analysisSection, conclusionSection;

    SchedulingSimulator() {
        super("CPU Scheduling Simulator — SJF vs Priority");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(800, 600));

        MainScrollPanel root = new MainScrollPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(C_BG);
        root.setBorder(new EmptyBorder(18,18,18,18));

        root.add(buildHeader());
        root.add(Box.createVerticalStrut(16));

        JPanel inp = buildInputPanel();
        root.add(inp);
        root.add(Box.createVerticalStrut(16));

        sjfGantt = new GanttPanel(); prGantt = new GanttPanel();
        ganttSection = buildGanttSection();
        ganttSection.setVisible(false); ganttSection.setAlignmentX(LEFT_ALIGNMENT);
        root.add(ganttSection); root.add(Box.createVerticalStrut(16));

        resultsSection  = new JPanel(new BorderLayout()); resultsSection.setBackground(C_BG);
        resultsSection.setAlignmentX(LEFT_ALIGNMENT); resultsSection.setVisible(false);
        root.add(resultsSection); root.add(Box.createVerticalStrut(16));

        cmpSection = new JPanel(new BorderLayout()); cmpSection.setBackground(C_BG);
        cmpSection.setAlignmentX(LEFT_ALIGNMENT); cmpSection.setVisible(false);
        root.add(cmpSection); root.add(Box.createVerticalStrut(16));

        analysisSection = new JPanel(new BorderLayout()); analysisSection.setBackground(C_BG);
        analysisSection.setAlignmentX(LEFT_ALIGNMENT); analysisSection.setVisible(false);
        root.add(analysisSection); root.add(Box.createVerticalStrut(16));

        conclusionSection = new JPanel(new BorderLayout()); conclusionSection.setBackground(C_BG);
        conclusionSection.setAlignmentX(LEFT_ALIGNMENT); conclusionSection.setVisible(false);
        root.add(conclusionSection);

        JScrollPane scroll = new JScrollPane(root);
        scroll.setBackground(C_BG); scroll.getViewport().setBackground(C_BG);
        scroll.setBorder(null); scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        setContentPane(scroll);

        runListener = e -> runSimulation();
        pack(); setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustResponsiveness();
            }
        });
    }

    void adjustResponsiveness() {
        int currentWidth = getWidth();
        boolean isMobileSize = currentWidth < 950;

        if (ganttSection != null && ganttSection.getLayout() instanceof GridLayout) {
            GridLayout gl = (GridLayout) ganttSection.getLayout();
            gl.setRows(isMobileSize ? 2 : 1);
            gl.setColumns(isMobileSize ? 1 : 2);
        }

        if (resultsSection != null && resultsSection.getComponentCount() > 0) {
            Component child = resultsSection.getComponent(0);
            if (child instanceof JPanel && ((JPanel) child).getLayout() instanceof GridLayout) {
                GridLayout gl = (GridLayout) ((JPanel) child).getLayout();
                gl.setRows(isMobileSize ? 2 : 1);
                gl.setColumns(isMobileSize ? 1 : 2);
            }
        }

        revalidate();
        repaint();
    }

    void runSimulation() {
        List<Process> procs = getProcesses();
        if (procs == null) return;

        SimOutput sjfOut = runSJF(procs);
        SimOutput prOut  = runPriority(procs);

        sjfGantt.setSchedule(sjfOut.schedule);
        prGantt.setSchedule(prOut.schedule);
        ganttSection.setVisible(true);

        JPanel resRow = new JPanel(new GridLayout(1,2,14,0));
        resRow.setBackground(C_BG); resRow.setAlignmentX(LEFT_ALIGNMENT);
        resRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        resRow.add(buildResultsTable("◆  SJF — RESULTS", C_SJF, sjfOut.metrics));
        resRow.add(buildResultsTable("★  PRIORITY — RESULTS", C_PR, prOut.metrics));
        resultsSection.removeAll(); resultsSection.add(resRow, BorderLayout.CENTER);
        resultsSection.setVisible(true);

        cmpSection.removeAll(); cmpSection.add(buildComparison(sjfOut.metrics, prOut.metrics), BorderLayout.CENTER);
        cmpSection.setVisible(true);

        analysisSection.removeAll(); analysisSection.add(buildAnalysis(sjfOut.metrics, prOut.metrics), BorderLayout.CENTER);
        analysisSection.setVisible(true);

        conclusionSection.removeAll(); conclusionSection.add(buildConclusion(sjfOut.metrics, prOut.metrics), BorderLayout.CENTER);
        conclusionSection.setVisible(true);

        adjustResponsiveness();

        SwingUtilities.invokeLater(() -> {
            revalidate(); repaint();
            JScrollPane sp = (JScrollPane) getContentPane();
            sp.getVerticalScrollBar().setValue(sp.getVerticalScrollBar().getMaximum());
        });
    }

    JPanel buildGanttSection() {
        JPanel sec = new JPanel(new GridLayout(1,2,14,0));
        sec.setBackground(C_BG);
        sec.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));

        JPanel sjfCard = card(C_SJF);
        JLabel sjfLbl = sectionTitle("◆  Shortest Job First (SJF)", C_SJF);
        sjfCard.add(sjfLbl);
        JScrollPane sjfScroll = new JScrollPane(sjfGantt);
        sjfScroll.setBorder(null); sjfScroll.setBackground(C_SURF2);
        sjfScroll.getViewport().setBackground(C_SURF2); sjfScroll.setAlignmentX(LEFT_ALIGNMENT);
        sjfCard.add(sjfScroll); sjfCard.setAlignmentX(LEFT_ALIGNMENT);

        JPanel prCard = card(C_PR);
        JLabel prLbl = sectionTitle("★  Priority Scheduling", C_PR);
        prCard.add(prLbl);
        JScrollPane prScroll = new JScrollPane(prGantt);
        prScroll.setBorder(null); prScroll.setBackground(C_SURF2);
        prScroll.getViewport().setBackground(C_SURF2); prScroll.setAlignmentX(LEFT_ALIGNMENT);
        prCard.add(prScroll); prCard.setAlignmentX(LEFT_ALIGNMENT);

        sec.add(sjfCard); sec.add(prCard);
        return sec;
    }

    JPanel buildHeader() {
        JPanel h = new JPanel();
        h.setLayout(new BoxLayout(h, BoxLayout.Y_AXIS));
        h.setBackground(C_SURF);
        h.setBorder(new CompoundBorder(
                new LineBorder(C_BORDER,1,true), new EmptyBorder(28,24,22,24)));
        h.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        h.setAlignmentX(LEFT_ALIGNMENT);

        JLabel t1 = new JLabel("CPU Scheduling Simulator", SwingConstants.CENTER);
        t1.setFont(new Font("SansSerif",Font.BOLD,27)); t1.setForeground(C_SJF);
        t1.setAlignmentX(CENTER_ALIGNMENT);
        JLabel t2 = new JLabel("SJF  ·  Priority Scheduling  ·  Preemptive  ·  Operating Systems", SwingConstants.CENTER);
        t2.setFont(F_SMALL); t2.setForeground(C_MUTED); t2.setAlignmentX(CENTER_ALIGNMENT);

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.CENTER,12,0));
        chips.setBackground(C_SURF); chips.setAlignmentX(CENTER_ALIGNMENT);
        chips.add(chip("● Shortest Job First (SJF) — Preemptive", C_SJF));
        chips.add(chip("★ Priority Scheduling — Preemptive", C_PR));

        h.add(t1); h.add(Box.createVerticalStrut(6));
        h.add(t2); h.add(Box.createVerticalStrut(14)); h.add(chips);
        return h;
    }

    static JLabel chip(String text, Color c) {
        JLabel l = new JLabel(text); l.setFont(F_SMALL); l.setForeground(c);
        l.setBackground(alpha(c,22)); l.setOpaque(true);
        l.setBorder(new CompoundBorder(
                new LineBorder(alpha(c,90),1,true), new EmptyBorder(4,14,4,14)));
        return l;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new SchedulingSimulator().setVisible(true);
        });
    }
}