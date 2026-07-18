package gui;

import attendance.Attendance;
import employee.Employee;
import payroll.PayrollService;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.format.DateTimeFormatter;


public class Feature1Panel {

    // ── Color palette ─────────────────────────────────────────────────────────
    private static final Color DARK_BLUE  = new Color(30, 58, 138);
    private static final Color LIGHT_GRAY = new Color(245, 245, 245);
    private static final Color WHITE      = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(150, 150, 150);
    private static final Color HINT_GRAY  = new Color(160, 160, 160);
    private static final Color LABEL_DARK = new Color(40, 40, 40);
    private static final Color SECTION_BG = new Color(240, 244, 255);

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private static final int LEFT_COLUMN_WIDTH = 500;

    public static JPanel createPanel(JFrame parentFrame,
                                     Map<Integer, Employee> employeeMap,
                                     Map<String, List<Attendance>> attendances) {

        PayrollService payrollService = new PayrollService(attendances);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(LIGHT_GRAY);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel leftColumn = new JPanel(new GridBagLayout());
        leftColumn.setBackground(LIGHT_GRAY);
        leftColumn.setMinimumSize(new Dimension(LEFT_COLUMN_WIDTH, 0));
        leftColumn.setPreferredSize(new Dimension(LEFT_COLUMN_WIDTH, 0));

        GridBagConstraints leftGbc = new GridBagConstraints();
        leftGbc.fill    = GridBagConstraints.BOTH;
        leftGbc.gridx   = 0;
        leftGbc.weightx = 1;

        JPanel resultsCard = buildCard("Payroll Results");
        resultsCard.setLayout(new BorderLayout());

        JPanel placeholder = new JPanel(new GridBagLayout());
        placeholder.setBackground(WHITE);
        JLabel placeholderLabel = new JLabel("Results will appear here after clicking PROCESS.");
        placeholderLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        placeholderLabel.setForeground(HINT_GRAY);
        placeholder.add(placeholderLabel);

        JPanel resultsContent = new JPanel();
        resultsContent.setLayout(new BoxLayout(resultsContent, BoxLayout.Y_AXIS));
        resultsContent.setBackground(WHITE);
        resultsContent.add(placeholder);

        JScrollPane scrollPane = new JScrollPane(resultsContent);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(WHITE);
        scrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        resultsCard.add(scrollPane, BorderLayout.CENTER);

        SearchForm searchForm = new SearchForm(
                parentFrame,
                employeeMap,
                payload -> {
                    Employee employee;
                    try {
                        employee = Employee.findById(employeeMap,
                                Integer.parseInt(payload.employeeNumber()));
                    } catch (IllegalArgumentException error) {
                        JOptionPane.showMessageDialog(parentFrame,
                                error.getMessage() + "\nPlease check the Employee Number and try again.",
                                "Employee Not Found", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    String employeeIdString = String.valueOf(employee.employeeID());
                    List<Attendance> empAttendance = attendances.getOrDefault(employeeIdString, List.of());
                    YearMonth yearMonth = payload.yearMonth();
                    String    cutoff    = payload.selectedCutoff();

                    boolean isAllMonths = SearchForm.isAllPayCoverageMonths(yearMonth);

                    boolean show1st = cutoff.startsWith("1st") || cutoff.startsWith("Both") || cutoff.startsWith("All");
                    boolean show2nd = cutoff.startsWith("2nd") || cutoff.startsWith("Both") || cutoff.startsWith("All");

                    resultsContent.removeAll();

                    if (isAllMonths) {
                        for (int month = 6; month <= 12; month++) {
                            YearMonth currentMonth = YearMonth.of(2024, month);

                            if (show1st) {
                                PayrollService.CutoffResult cutoff1 = payrollService.computeCutoff(
                                        employee, empAttendance, currentMonth, 1, 15, 1);
                                resultsContent.add(buildFirstCutoffBlock(employee, currentMonth, cutoff1));
                                resultsContent.add(Box.createVerticalStrut(10));
                            }

                            if (show2nd) {
                                PayrollService.CutoffResult cutoff2 = payrollService.computeCutoff(
                                        employee, empAttendance, currentMonth, 16,
                                        currentMonth.lengthOfMonth(), 2);
                                resultsContent.add(buildSecondCutoffBlock(employee, currentMonth, cutoff2));
                                resultsContent.add(Box.createVerticalStrut(10));
                            }
                        }
                    } else {
                        if (show1st) {
                            PayrollService.CutoffResult cutoff1 = payrollService.computeCutoff(
                                    employee, empAttendance, yearMonth, 1, 15, 1);
                            resultsContent.add(buildFirstCutoffBlock(employee, yearMonth, cutoff1));
                            resultsContent.add(Box.createVerticalStrut(10));
                        }

                        if (show2nd) {
                            PayrollService.CutoffResult cutoff2 = payrollService.computeCutoff(
                                    employee, empAttendance, yearMonth, 16,
                                    yearMonth.lengthOfMonth(), 2);
                            resultsContent.add(buildSecondCutoffBlock(employee, yearMonth, cutoff2));
                            resultsContent.add(Box.createVerticalStrut(10));
                        }
                    }

                    resultsContent.revalidate();
                    resultsContent.repaint();
                    SwingUtilities.invokeLater(() ->
                            scrollPane.getVerticalScrollBar().setValue(0));
                },
                () -> {
                    resultsContent.removeAll();
                    resultsContent.add(placeholder);
                    resultsContent.revalidate();
                    resultsContent.repaint();
                }
        );

        JPanel searchPanel = searchForm.createPanel();

        leftGbc.gridy   = 0;
        leftGbc.weighty = 1;
        leftGbc.insets  = new Insets(0, 0, 0, 0);
        leftColumn.add(searchPanel, leftGbc);

        leftGbc.gridy   = 1;
        leftGbc.weighty = 0;
        leftGbc.insets  = new Insets(10, 0, 0, 0);
        leftColumn.add(buildInstructionsPanel(), leftGbc);

        root.add(buildSplitPane(leftColumn, resultsCard), BorderLayout.CENTER);

        return root;
    }

    private static JSplitPane buildSplitPane(JPanel leftColumn, JPanel resultsCard) {
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                leftColumn, resultsCard);
        splitPane.setDividerLocation(LEFT_COLUMN_WIDTH);
        splitPane.setResizeWeight(0.0);
        splitPane.setDividerSize(6);
        splitPane.setBorder(null);
        splitPane.setBackground(LIGHT_GRAY);
        splitPane.setOneTouchExpandable(false);

        return splitPane;
    }

    private static JPanel buildInstructionsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(LIGHT_GRAY);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(BORDER_GRAY),
                new EmptyBorder(15, 20, 20, 20)
        ));

        JLabel title = new JLabel("Instructions");
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(new Color(130, 130, 150));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(title);
        panel.add(Box.createVerticalStrut(14));

        String[] steps = {
                "1. Find an employee by typing their name in the Employee Name field", "  and selecting from the suggestions, or by entering their Employee Number directly.",
                "2. Select the Month and Cutoff for the pay coverage.",
                "3. Click PROCESS to continue and prepare the payroll result.",
                "4. Click CLEAR to reset the form."
        };

        for (String step : steps) {
            JLabel stepLabel = new JLabel(step);
            stepLabel.setFont(new Font("Arial", Font.ITALIC, 12));
            stepLabel.setForeground(new Color(150, 150, 170));
            stepLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(stepLabel);
            panel.add(Box.createVerticalStrut(6));
        }

        return panel;
    }

    private static JPanel buildFirstCutoffBlock(Employee employee,
                                                YearMonth yearMonth,
                                                PayrollService.CutoffResult result) {
        JPanel card = createBaseCard(employee, yearMonth, result, 1);

        card.add(sectionDivider(
                "Cutoff 1: " + yearMonth.format(MONTH_FMT) + " (1-15)"));
        card.add(Box.createVerticalStrut(8));
        card.add(rowLabel("Gross Pay", "₱ " + fmt(result.grossSalary()), false));
        card.add(Box.createVerticalStrut(4));
        card.add(rowLabel("Rice Subsidy",       "₱ " + fmt(employee.riceAllowance()),     false));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("Phone Allowance",    "₱ " + fmt(employee.phoneAllowance()),    false));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("Clothing Allowance", "₱ " + fmt(employee.clothingAllowance()), false));

        appendNetSalaryRow(card, result.netSalary());
        return card;
    }

    private static JPanel buildSecondCutoffBlock(Employee employee,
                                                 YearMonth yearMonth,
                                                 PayrollService.CutoffResult result) {
        JPanel card = createBaseCard(employee, yearMonth, result, 2);
        int lastDay = yearMonth.lengthOfMonth();

        card.add(sectionDivider(
                "Cutoff 2: " + yearMonth.format(MONTH_FMT) + " (16-" + lastDay + ")"));
        card.add(Box.createVerticalStrut(8));
        card.add(rowLabel("Gross Pay", "₱ " + fmt(result.grossSalary()), false));

        card.add(Box.createVerticalStrut(8));
        card.add(sectionDivider("Deductions"));
        card.add(Box.createVerticalStrut(4));
        card.add(rowLabel("SSS",             "₱ " + fmt(result.sss()),            false));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("PhilHealth",      "₱ " + fmt(result.philHealth()),     false));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("Pag-IBIG",        "₱ " + fmt(result.pagIbig()),        false));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("Withholding Tax", "₱ " + fmt(result.withholdingTax()), false));

        appendNetSalaryRow(card, result.netSalary());
        return card;
    }

    private static JPanel createBaseCard(Employee employee,
                                         YearMonth yearMonth, PayrollService.CutoffResult result,
                                         int cutoffNum) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(12, 16, 14, 16)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(rowLabel("Employee Number",
                String.valueOf(employee.employeeID()), true));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("Employee Name",
                employee.firstName() + " " + employee.lastName(), true));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("Pay Coverage",
                yearMonth.format(MONTH_FMT) + " - Cutoff " + cutoffNum, true));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel(
                "Total Hours Worked", String.valueOf(result.hoursWorked()), true));
        card.add(Box.createVerticalStrut(2));
        card.add(rowLabel("Hourly Rate", fmt(employee.hourlyRate()), true));
        card.add(Box.createVerticalStrut(8));

        return card;
    }

    private static void appendNetSalaryRow(JPanel card, double netSalary) {
        card.add(Box.createVerticalStrut(8));

        JSeparator separator = new JSeparator();
        separator.setForeground(BORDER_GRAY);
        separator.setAlignmentX(Component.LEFT_ALIGNMENT);
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        card.add(separator);

        card.add(Box.createVerticalStrut(6));
        card.add(rowLabel("Net Salary", "₱ " + fmt(netSalary), false));
    }

    private static JPanel rowLabel(String label, String value, boolean highlight) {
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(WHITE);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));

        JLabel labelComponent = new JLabel(label);
        labelComponent.setFont(new Font("Segoe UI", highlight ? Font.BOLD : Font.PLAIN, 12));
        labelComponent.setForeground(highlight ? LABEL_DARK : HINT_GRAY);

        JLabel valueComponent = new JLabel(value);
        valueComponent.setFont(new Font("Segoe UI", highlight ? Font.BOLD : Font.PLAIN, 12));
        valueComponent.setForeground(LABEL_DARK);
        valueComponent.setHorizontalAlignment(SwingConstants.RIGHT);

        row.add(labelComponent, BorderLayout.WEST);
        row.add(valueComponent, BorderLayout.EAST);

        return row;
    }

    private static JPanel sectionDivider(String title) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(SECTION_BG);
        bar.setBorder(new EmptyBorder(4, 8, 4, 8));
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel label = new JLabel(title, SwingConstants.LEFT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(DARK_BLUE);
        bar.add(label, BorderLayout.CENTER);

        return bar;
    }

    private static JPanel buildCard(String title) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(10, 14, 14, 14)
        ));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        titleLabel.setForeground(DARK_BLUE);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(titleLabel);
        card.add(Box.createVerticalStrut(8));

        return card;
    }

    private static String fmt(double value) {
        return String.format("%,.2f", value);
    }
}