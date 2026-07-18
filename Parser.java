package gui;

import employee.Employee;
import attendance.Attendance;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import payroll.PayrollService;
import utilities.AppConfig;
import utilities.Parser;
import utilities.TableUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SalaryPanel (Feature 3)
 * \n
 * Contains a "Compute Salaries" button that triggers full payroll computation
 * for all employees using SalaryComputationModule.  Results are displayed in
 * a JTable with gross pay, deductions per type, and net pay columns.
 * \n
 * The panel also shows a per-employee summary card on row selection.
 * \n
 * Validation: computation is blocked if no data is loaded, and every numeric
 * result is range-checked before display (negative net pay is highlighted red).
 */
public class SalaryPanel {

    private static final NumberFormat PHP = NumberFormat.getCurrencyInstance(Locale.of("fil", "PH"));

    private static final String[] COLUMNS = {
            "Emp #", "Name", "Month", "Cut", "Hours Worked", "Hourly Rate", "Base Salary", "Rice Allowance", "Phone Allowance", "Clothing Allowance", "Gross Pay", "SSS", "PhilHealth", "Pag-IBIG", "W/H Tax", "Total Deductions", "Net Pay"
    };

    private static final int[] COL_WIDTHS = {
            55, 160, 90, 60, 50, 50, 90, 90, 105, 95, 75, 85, 75, 85, 115, 95
    };

    // Table model shared between the table and the computation worker
    private static final DefaultTableModel resultModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };

    // Column index constants for clarity
    private static final int COL_NAME = 1;
    private static final int COL_MONTH = 2;
    private static final int COL_CUTOFF = 3;
    private static final int COL_HOURS_WORKED = 4;
    private static final int COL_HOURLY = 5;
    private static final int COL_BASE = 6;
    private static final int COL_RICEALLOWANCE = 7;
    private static final int COL_PHONEALLOWANCE = 8;
    private static final int COL_CLOTHINGALLOWANCE = 9;
    private static final int COL_GROSS = 10;
    private static final int COL_SSS = 11;
    private static final int COL_PHILHEALTH = 12;
    private static final int COL_PAGIBIG = 13;
    private static final int COL_TAX = 14;
    private static final int COL_TOTAL_DED = 15;
    private static final int COL_NET = 16;

    // ── JLabels ──────────────────────────────────────────────────────────────
    // Summary-card value labels — populated on row selection
    private static JLabel cardName;
    private static JLabel cardMonth;
    private static JLabel cardCutoff;
    private static JLabel cardHoursWorked;
    private static JLabel cardHourlyRate;
    private static JLabel cardBaseSalary;
    private static JLabel cardRiceAllowance;
    private static JLabel cardPhoneAllowance;
    private static JLabel cardClothingAllowance;
    private static JLabel cardGross;
    private static JLabel cardSSS;
    private static JLabel cardPH;
    private static JLabel cardPI;
    private static JLabel cardTax;
    private static JLabel cardDeduct;
    private static JLabel cardNet;

    // ── Private constructor — use createPanel() ──────────────────────────────
    private SalaryPanel() {}

    /**
     * Builds and returns a fully wired salary panel.
     *
     * @param parentFrame the owning frame, used as parent for dialogs
     * @param csvPath     reserved for future use (currently unused; paths are
     *                    hard-coded in {@link Parser})
     * @return a ready-to-use {@link JPanel}
     */
    public static JPanel createPanel(JFrame parentFrame, String csvPath) {
        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setBackground(new Color(245, 247, 250));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Toolbar
        JLabel statusLabel = new JLabel("  No computation run yet.");
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 12));
        statusLabel.setForeground(new Color(100, 116, 139));

        JButton computeBtn = makeButton("Compute Salaries", new Color(22, 163, 74));
        JButton exportReportBtn = makeButton("Export Report", new Color(180, 180, 180));
        exportReportBtn.setEnabled(false);

        JButton viewPayrollSummaryBtn = makeButton("View Payroll Summary", new Color(180, 180, 180));
        viewPayrollSummaryBtn.setEnabled(false);

        computeBtn.addActionListener(_ -> runComputation(parentFrame, statusLabel, csvPath, exportReportBtn, viewPayrollSummaryBtn));
        exportReportBtn.addActionListener(_ -> exportSalaryReport());

        viewPayrollSummaryBtn.addActionListener(_ -> openPayrollSummaryDialog(parentFrame, csvPath));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(computeBtn);
        toolbar.add(statusLabel);
        toolbar.add(exportReportBtn);
        toolbar.add(viewPayrollSummaryBtn);

        // Table
        JTable resultTable = buildTable();
        JScrollPane scroll = new JScrollPane(resultTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(200, 208, 224)));

        // Summary card
        JPanel card = buildCard();

        root.add(toolbar, BorderLayout.NORTH);
        root.add(scroll,  BorderLayout.CENTER);
        root.add(card,    BorderLayout.EAST);

        return root;
    }

    // ── Table builder ────────────────────────────────────────────────────

    private static JTable buildTable() {
        JTable table = new JTable(resultModel) {
            @Override
            public Component prepareRenderer(
                    javax.swing.table.TableCellRenderer r, int row, int col) {

                Component c = super.prepareRenderer(r, row, col);
                String netVal = (String) getModel().getValueAt(row, COL_NET);

                if (netVal != null && netVal.startsWith("-")) {
                    // Negative net pay — red background
                    c.setBackground(new Color(254, 226, 226));
                    c.setForeground(new Color(153, 27, 27));
                } else if (!isRowSelected(row)) {
                    // Alternating row stripe
                    c.setBackground(
                            row % 2 == 0 ? Color.WHITE : new Color(248, 250, 252));
                    c.setForeground(Color.BLACK);
                }
                return c;
            }
        };

        TableUI.styleTableHeader(table);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setRowHeight(24);
        table.setGridColor(new Color(220, 225, 235));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(199, 210, 254));
        table.setSelectionForeground(Color.BLACK);

        for (int i = 0; i < COL_WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(COL_WIDTHS[i]);
        }

        // Update the summary card whenever the selection changes
        table.getSelectionModel().addListSelectionListener(ev -> {
            if (!ev.getValueIsAdjusting()) {
                updateCard(table.getSelectedRow());
            }
        });

        return table;
    }

    // ── Card builder ─────────────────────────────────────────────────────

    private static JPanel buildCard() {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 208, 224)),
                new EmptyBorder(14, 16, 14, 16)));
        card.setPreferredSize(new Dimension(220, 0));
        card.setMinimumSize(new Dimension(220, 0));
        card.setMaximumSize(new Dimension(220, Integer.MAX_VALUE));

        JLabel title = new JLabel("Selected Record");
        title.setFont(new Font("SansSerif", Font.BOLD, 13));
        title.setForeground(new Color(30, 58, 138));
        title.setHorizontalAlignment(SwingConstants.LEFT);

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(Color.WHITE);
        titlePanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titlePanel.add(title, BorderLayout.CENTER);
        titlePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, title.getPreferredSize().height));

        card.add(titlePanel);
        card.add(Box.createVerticalStrut(10));

        // Store references so updateCard() can mutate them
        cardName   = addCardRow(card, "Employee");
        cardMonth  = addCardRow(card, "Month");
        cardCutoff = addCardRow(card, "Cutoff");
        cardHoursWorked = addCardRow(card, "Hours Worked");
        cardHourlyRate = addCardRow(card, "Hourly Rate");
        card.add(new JSeparator());
        card.add(Box.createVerticalStrut(6));
        cardBaseSalary = addCardRow(card, "Base Salary");
        cardRiceAllowance = addCardRow(card, "Rice Allowance");
        cardPhoneAllowance = addCardRow(card, "Phone Allowance");
        cardClothingAllowance = addCardRow(card, "Clothing Allowance");
        card.add(new JSeparator());
        card.add(Box.createVerticalStrut(6));
        cardGross  = addCardRow(card, "Gross Pay");
        card.add(new JSeparator());
        card.add(Box.createVerticalStrut(6));
        cardSSS    = addCardRow(card, "SSS");
        cardPH     = addCardRow(card, "PhilHealth");
        cardPI     = addCardRow(card, "Pag-IBIG");
        cardTax    = addCardRow(card, "W/H Tax");
        card.add(new JSeparator());
        card.add(Box.createVerticalStrut(6));
        cardDeduct = addCardRow(card, "Total Deductions");
        cardNet    = addCardRow(card, "Net Pay");

        clearCard();
        return card;
    }

    /**
     * Adds a label/value row to {@code card} and returns the value
     * {@link JLabel} so the caller can store a reference.
     */
    private static JLabel addCardRow(JPanel card, String label) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);              // match titlePanel
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        row.setMinimumSize(new Dimension(0, 22));                  // never inflate the shared xTotal

        JLabel key = new JLabel(label + ":");
        key.setFont(new Font("SansSerif", Font.PLAIN, 11));
        key.setForeground(new Color(80, 90, 110));

        JLabel val = new JLabel("—");
        val.setFont(new Font("SansSerif", Font.BOLD, 11));
        val.setForeground(new Color(30, 41, 59));

        row.add(key, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        card.add(row);
        card.add(Box.createVerticalStrut(2));
        return val;
    }

    // ── Card state helpers ───────────────────────────────────────────────

    /** Resets every card value label to its placeholder. */
    static void clearCard() {
        JLabel[] all = {
                cardName, cardMonth, cardCutoff, cardHoursWorked, cardHourlyRate, cardBaseSalary, cardRiceAllowance, cardPhoneAllowance, cardClothingAllowance, cardGross, cardSSS, cardPH, cardPI, cardTax, cardDeduct, cardNet
        };

        for (JLabel lbl : all) {
            if (lbl != null) {
                lbl.setText("—");
                lbl.setForeground(new Color(30, 41, 59));
            }
        }
    }

    /** Populates the card from the selected table row, or clears it. */
    static void updateCard(int selectedRow) {
        if (selectedRow < 0) {
            clearCard();
            return;
        }

        cardName.setText((String) resultModel.getValueAt(selectedRow, COL_NAME));
        cardMonth.setText((String) resultModel.getValueAt(selectedRow, COL_MONTH));
        cardCutoff.setText((String) resultModel.getValueAt(selectedRow, COL_CUTOFF));
        cardHoursWorked.setText((String) resultModel.getValueAt(selectedRow, COL_HOURS_WORKED));
        cardHourlyRate.setText((String) resultModel.getValueAt(selectedRow, COL_HOURLY));
        cardBaseSalary.setText((String) resultModel.getValueAt(selectedRow, COL_BASE));
        cardRiceAllowance.setText((String) resultModel.getValueAt(selectedRow, COL_RICEALLOWANCE));
        cardPhoneAllowance.setText((String) resultModel.getValueAt(selectedRow, COL_PHONEALLOWANCE));
        cardClothingAllowance.setText((String) resultModel.getValueAt(selectedRow, COL_CLOTHINGALLOWANCE));
        cardGross.setText((String) resultModel.getValueAt(selectedRow, COL_GROSS));
        cardSSS.setText((String) resultModel.getValueAt(selectedRow, COL_SSS));
        cardPH.setText((String) resultModel.getValueAt(selectedRow, COL_PHILHEALTH));
        cardPI.setText((String) resultModel.getValueAt(selectedRow, COL_PAGIBIG));
        cardTax.setText((String) resultModel.getValueAt(selectedRow, COL_TAX));
        cardDeduct.setText((String) resultModel.getValueAt(selectedRow, COL_TOTAL_DED));

        String net = (String) resultModel.getValueAt(selectedRow, COL_NET);
        cardNet.setText(net);
        boolean negative = net != null && net.startsWith("-");
        cardNet.setForeground(
                negative ? new Color(153, 27, 27) : new Color(21, 128, 61));
    }

    // ── Computation ──────────────────────────────────────────────────────

    /**
     * Runs payroll computation on a background thread (via {@link SwingWorker})
     * to keep the EDT responsive, then populates {@link #resultModel} on
     * completion.
     */
    static void runComputation(JFrame parentFrame, JLabel statusLabel, String csvPath, JButton generateReportButton, JButton viewPayrollSummaryButton) {
        statusLabel.setText("  Computing…");
        resultModel.setRowCount(0);
        clearCard();

        SwingWorker<List<PayrollService.SalaryResult>, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected List<PayrollService.SalaryResult> doInBackground() {
                        List<Employee> employees = Parser.employeeParser(csvPath);

                        String attendanceCSV = AppConfig.attendancePathFor(csvPath);

                        Map<String, List<Attendance>> attendances =
                                Parser.attendanceParser(attendanceCSV);

                        if (employees.isEmpty()) return null;
                        return new PayrollService(attendances).computeAll(employees);
                    }

                    @Override
                    protected void done() {
                        try {
                            List<PayrollService.SalaryResult> results = get();

                            if (results == null || results.isEmpty()) {
                                JOptionPane.showMessageDialog(
                                        parentFrame,
                                        "No employee data found. "
                                                + "Ensure the CSV files are loaded.",
                                        "Computation Error",
                                        JOptionPane.WARNING_MESSAGE);
                                statusLabel.setText("  No data loaded.");
                                return;
                            }

                            populateTable(results);
                            generateReportButton.setBackground(new Color(37, 99, 235));
                            generateReportButton.setEnabled(true);

                            viewPayrollSummaryButton.setBackground(new Color(30, 58, 138));
                            viewPayrollSummaryButton.setEnabled(true);

                            statusLabel.setText(
                                    "  ✔  Computation complete — "
                                            + results.size() + " records.");

                            JOptionPane.showMessageDialog(
                                    parentFrame,
                                    "Salary computation complete!\n"
                                            + results.size() + " payroll records generated.",
                                    "Success",
                                    JOptionPane.INFORMATION_MESSAGE);

                        } catch (Exception ex) {
                            statusLabel.setText("  Error during computation.");
                            JOptionPane.showMessageDialog(
                                    parentFrame,
                                    "Computation failed: " + ex.getMessage(),
                                    "Error",
                                    JOptionPane.ERROR_MESSAGE);
                        }
                    }
                };

        worker.execute();
    }

    /** Adds one row to {@link #resultModel} for each {@link PayrollService.SalaryResult}. */
    static void populateTable(List<PayrollService.SalaryResult> results) {
        for (PayrollService.SalaryResult r : results) {
            boolean isCutoff1 = r.cutoff == 1;
            boolean isCutoff2 = r.cutoff == 2;
            resultModel.addRow(new Object[]{
                    r.employeeId,
                    r.employeeName,
                    r.yearMonth,
                    "Cutoff " + r.cutoff,
                    String.valueOf(r.hoursWorked),
                    String.format("%.2f", r.hourlyRate),
                    PHP.format(r.baseSalary),
                    isCutoff1 ? PHP.format(r.riceAllowance) : "—",
                    isCutoff1 ? PHP.format(r.phoneAllowance) : "—",
                    isCutoff1 ? PHP.format(r.clothingAllowance): "—",
                    PHP.format(r.grossPay),
                    isCutoff2 ? PHP.format(r.sss)             : "—",
                    isCutoff2 ? PHP.format(r.philHealth)      : "—",
                    isCutoff2 ? PHP.format(r.pagIbig)         : "—",
                    isCutoff2 ? PHP.format(r.withholdingTax)  : "—",
                    isCutoff2 ? PHP.format(r.totalDeductions) : "—",
                    PHP.format(r.netPay)
            });
        }
    }

    // ── Static helpers (no state) ────────────────────────────────────────────

    private static void openPayrollSummaryDialog(JFrame parentFrame, String csvPath) {
        List<Employee> employees = Parser.employeeParser(csvPath);

        String attendanceCSV = AppConfig.attendancePathFor(csvPath);

        Map<String, List<Attendance>> attendances =
                Parser.attendanceParser(attendanceCSV);

        if (employees.isEmpty()) {
            JOptionPane.showMessageDialog(
                    parentFrame,
                    "No employee data found. Please check the employee database.",
                    "Payroll Summary",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        JDialog dialog = new JDialog(parentFrame, "Payroll Summary", true);
        dialog.setContentPane(PayrollSummaryPanel.createPanel(parentFrame, employees, attendances));
        dialog.setSize(1150, 620);
        dialog.setLocationRelativeTo(parentFrame);
        dialog.setVisible(true);
        dialog.setResizable(false);
    }

    private static JButton makeButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(7, 16, 7, 16));
        return btn;
    }

    // ── Report generation ────────────────────────────────────────────
    private static void exportSalaryReport() {

        if (resultModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                    null,
                    "No data to export. Run computation first.",
                    "Export",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Payroll Report");
        fileChooser.setSelectedFile(new File("Salary_Report.csv"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", ".csv"));

        int userSelection = fileChooser.showSaveDialog(null);

        if (userSelection != JFileChooser.APPROVE_OPTION) {
            System.out.println("Export cancelled by user.");
            return;
        }

        File file = fileChooser.getSelectedFile();

        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getPath() + ".csv");
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, false));
        CSVPrinter printer = new CSVPrinter(bw, CSVFormat.DEFAULT.builder().setHeader(COLUMNS).build())) {

            for (int row = 0; row < resultModel.getRowCount(); row++) {
                Object[] rowData = new Object[resultModel.getColumnCount()];

                for (int col = 0; col < resultModel.getColumnCount(); col++) {
                    rowData[col] = resultModel.getValueAt(row, col);
                }

                printer.printRecord(rowData);
            }

            printer.flush();

            JOptionPane.showMessageDialog(null, "Salary Report generated successfully.\n" + resultModel.getRowCount() + " payroll records exported.", "Success", JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Failed to generate salary report:\n" + e.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
