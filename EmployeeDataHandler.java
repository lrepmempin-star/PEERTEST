package gui;

import attendance.Attendance;
import employee.Employee;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import payroll.PayrollService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class PayrollSummaryPanel {

    private static final Color DARK_BLUE = new Color(30, 58, 138);
    private static final Color BLUE = new Color(30, 64, 175);
    private static final Color LIGHT_GRAY = new Color(245, 245, 245);
    private static final Color WHITE = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(220, 220, 220);
    private static final Color LABEL_DARK = new Color(40, 40, 40);
    private static final Color GREEN = new Color(22, 163, 74);
    private static final Color RED = new Color(220, 38, 38);
    private static final Color PURPLE = new Color(126, 34, 206);

    private static JLabel totalEmployeesValue;
    private static JLabel totalGrossValue;
    private static JLabel totalDeductionsValue;
    private static JLabel averageNetValue;

    private static JLabel detailEmployeesValue;
    private static JLabel detailGrossValue;
    private static JLabel detailDeductionsValue;
    private static JLabel detailNetValue;
    private static JLabel detailAverageValue;

    private static JLabel reportStatusValue;
    private static JLabel generatedOnValue;

    private static String latestSummary = null;

    public static JPanel createPanel(JFrame parentFrame,
                                     List<Employee> employees,
                                     Map<String, List<Attendance>> attendances) {

        latestSummary = null;

        PayrollService payrollService = new PayrollService(attendances);

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(LIGHT_GRAY);
        root.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(LIGHT_GRAY);

        JLabel title = new JLabel("Payroll Summary");
        title.setFont(new Font("Segoe UI", Font.BOLD, 30));
        title.setForeground(DARK_BLUE);

        JLabel subtitle = new JLabel("Overview of the company's payroll statistics.");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        subtitle.setForeground(LABEL_DARK);

        JPanel textHeader = new JPanel();
        textHeader.setLayout(new BoxLayout(textHeader, BoxLayout.Y_AXIS));
        textHeader.setBackground(LIGHT_GRAY);
        textHeader.add(title);
        textHeader.add(Box.createVerticalStrut(6));
        textHeader.add(subtitle);

        JButton generateButton = createButton("Generate Payroll Summary", WHITE, DARK_BLUE);
        generateButton.setPreferredSize(new Dimension(250, 48));
        generateButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(DARK_BLUE, 2),
                new EmptyBorder(12, 22, 12, 22)
        ));

        JButton exportButton = createButton("Export Payroll Summary (CSV)", WHITE, DARK_BLUE);
        exportButton.setPreferredSize(new Dimension(250, 48));
        exportButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY),
                new EmptyBorder(12, 22, 12, 22)
        ));
        exportButton.setEnabled(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        buttonPanel.setBackground(LIGHT_GRAY);
        buttonPanel.add(generateButton);
        buttonPanel.add(exportButton);

        headerPanel.add(textHeader, BorderLayout.WEST);
        headerPanel.add(buttonPanel, BorderLayout.EAST);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 18));
        centerPanel.setBackground(LIGHT_GRAY);

        JPanel cardsPanel = new JPanel(new GridLayout(1, 4, 14, 0));
        cardsPanel.setBackground(LIGHT_GRAY);
        cardsPanel.setPreferredSize(new Dimension(0, 130));

        totalEmployeesValue = new JLabel("-");
        totalGrossValue = new JLabel("₱0.00");
        totalDeductionsValue = new JLabel("₱0.00");
        averageNetValue = new JLabel("₱0.00");

        cardsPanel.add(createSummaryCard("TOTAL EMPLOYEES", totalEmployeesValue, "Employees", "👥", BLUE));
        cardsPanel.add(createSummaryCard("TOTAL GROSS PAY", totalGrossValue, "Total Gross Pay", "💰", GREEN));
        cardsPanel.add(createSummaryCard("TOTAL DEDUCTIONS", totalDeductionsValue, "Total Deductions", "📄", RED));
        cardsPanel.add(createSummaryCard("AVERAGE NET PAY", averageNetValue, "Average Net Pay", "📊", PURPLE));

        JPanel lowerPanel = new JPanel(new BorderLayout(18, 0));
        lowerPanel.setBackground(LIGHT_GRAY);

        JPanel reportInfoPanel = createReportInfoPanel();
        JPanel detailsCard = createDetailsCard();

        lowerPanel.add(reportInfoPanel, BorderLayout.WEST);
        lowerPanel.add(detailsCard, BorderLayout.CENTER);

        centerPanel.add(cardsPanel, BorderLayout.NORTH);
        centerPanel.add(lowerPanel, BorderLayout.CENTER);

        root.add(headerPanel, BorderLayout.NORTH);
        root.add(centerPanel, BorderLayout.CENTER);

        generateButton.addActionListener(_ -> {
            PayrollSummaryData data = computePayrollSummary(employees, payrollService);

            if (data == null) {
                JOptionPane.showMessageDialog(
                        parentFrame,
                        "No payroll records found. Please check employee and attendance data.",
                        "Payroll Summary",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            updateSummaryDisplay(data);
            latestSummary = buildSummaryText(data);
            exportButton.setEnabled(true);

            JOptionPane.showMessageDialog(
                    parentFrame,
                    "Payroll Summary Report Generated",
                    "Payroll Summary",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });

        exportButton.addActionListener(_ -> {
            if (latestSummary == null) {
                JOptionPane.showMessageDialog(
                        parentFrame,
                        "Please generate the payroll summary first before exporting.",
                        "Export Warning",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            PayrollSummaryData data = computePayrollSummary(employees, payrollService);

            if (data == null) {
                JOptionPane.showMessageDialog(
                        parentFrame,
                        "No payroll records to export.",
                        "Export Warning",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            exportPayrollSummary(data);

        });

        return root;
    }

    private static JPanel createReportInfoPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(WHITE);
        panel.setPreferredSize(new Dimension(340, 0));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY),
                new EmptyBorder(18, 18, 18, 18)
        ));

        JLabel title = new JLabel("Report Information");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(0, 80, 180));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        reportStatusValue = new JLabel("Not generated");
        generatedOnValue = new JLabel("-");

        panel.add(title);
        panel.add(Box.createVerticalStrut(18));
        panel.add(createReportInfoRow("Report Status", reportStatusValue));
        panel.add(createReportInfoRow("Payroll Coverage", "Cutoff 1 & Cutoff 2"));
        panel.add(createReportInfoRow("Generated By", "Payroll Staff"));
        panel.add(createReportInfoRow("Generated On", generatedOnValue));

        return panel;
    }

    private static JPanel createReportInfoRow(String label, String value) {
        JLabel valueLabel = new JLabel(value);
        return createReportInfoRow(label, valueLabel);
    }

    private static JPanel createReportInfoRow(String label, JLabel valueLabel) {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setBackground(WHITE);
        row.setBorder(new EmptyBorder(8, 0, 12, 0));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel labelText = new JLabel(label);
        labelText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        labelText.setForeground(new Color(90, 100, 120));

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        valueLabel.setForeground(LABEL_DARK);

        row.add(labelText);
        row.add(Box.createVerticalStrut(3));
        row.add(valueLabel);

        return row;
    }

    private static JPanel createSummaryCard(String title, JLabel valueLabel,
                                            String subtitle, String iconText, Color valueColor) {

        JPanel card = new JPanel(new BorderLayout(8, 0));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY),
                new EmptyBorder(18, 14, 18, 14)
        ));

        JLabel icon = new JLabel(iconText);
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 30));
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        icon.setPreferredSize(new Dimension(48, 58));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(new Color(70, 80, 100));

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        valueLabel.setForeground(valueColor);

        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitleLabel.setForeground(new Color(80, 90, 110));

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setBackground(WHITE);
        textPanel.add(titleLabel);
        textPanel.add(Box.createVerticalStrut(7));
        textPanel.add(valueLabel);
        textPanel.add(Box.createVerticalStrut(5));
        textPanel.add(subtitleLabel);

        card.add(icon, BorderLayout.WEST);
        card.add(textPanel, BorderLayout.CENTER);

        return card;
    }

    private static JPanel createDetailsCard() {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY),
                new EmptyBorder(18, 18, 18, 18)
        ));

        JLabel title = new JLabel("Summary Details");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(new Color(0, 80, 180));

        JPanel table = new JPanel();
        table.setLayout(new BoxLayout(table, BoxLayout.Y_AXIS));
        table.setBackground(WHITE);
        table.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        table.add(createHeaderRow());

        detailEmployeesValue = new JLabel("-");
        detailGrossValue = new JLabel("₱0.00");
        detailDeductionsValue = new JLabel("₱0.00");
        detailNetValue = new JLabel("₱0.00");
        detailAverageValue = new JLabel("₱0.00");

        table.add(createDetailRow("Total Employees", detailEmployeesValue, LABEL_DARK));
        table.add(createDetailRow("Total Gross Pay", detailGrossValue, GREEN));
        table.add(createDetailRow("Total Deductions", detailDeductionsValue, RED));
        table.add(createDetailRow("Total Net Pay", detailNetValue, BLUE));
        table.add(createDetailRow("Average Net Pay", detailAverageValue, PURPLE));

        card.add(title, BorderLayout.NORTH);
        card.add(table, BorderLayout.CENTER);

        return card;
    }

    private static JPanel createHeaderRow() {
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(new Color(248, 250, 252));
        row.setBorder(new EmptyBorder(12, 12, 12, 12));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JLabel left = new JLabel("DESCRIPTION");
        left.setFont(new Font("Segoe UI", Font.BOLD, 13));
        left.setForeground(DARK_BLUE);

        JLabel right = new JLabel("AMOUNT");
        right.setFont(new Font("Segoe UI", Font.BOLD, 13));
        right.setForeground(DARK_BLUE);
        right.setHorizontalAlignment(SwingConstants.RIGHT);

        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);

        return row;
    }

    private static JPanel createDetailRow(String description, JLabel valueLabel, Color valueColor) {
        JPanel row = new JPanel(new BorderLayout());
        row.setBackground(WHITE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_GRAY),
                new EmptyBorder(11, 12, 11, 12)
        ));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        JLabel desc = new JLabel(description);
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        desc.setForeground(LABEL_DARK);

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        valueLabel.setForeground(valueColor);
        valueLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        row.add(desc, BorderLayout.WEST);
        row.add(valueLabel, BorderLayout.EAST);

        return row;
    }

    private static PayrollSummaryData computePayrollSummary(List<Employee> employees,
                                                            PayrollService payrollService) {

        if (employees == null || employees.isEmpty()) {
            return null;
        }

        List<PayrollService.SalaryResult> results = payrollService.computeAll(employees);

        if (results.isEmpty()) {
            return null;
        }

        int totalEmployees = employees.size();
        double totalGrossPay = 0;
        double totalDeductions = 0;
        double totalNetPay = 0;

        for (PayrollService.SalaryResult result : results) {
            totalGrossPay += result.grossPay;
            totalDeductions += result.totalDeductions;
            totalNetPay += result.netPay;
        }

        double averageNetPay = totalNetPay / totalEmployees;

        return new PayrollSummaryData(
                totalEmployees,
                totalGrossPay,
                totalDeductions,
                totalNetPay,
                averageNetPay
        );
    }

    private static void updateSummaryDisplay(PayrollSummaryData data) {
        totalEmployeesValue.setText(String.valueOf(data.totalEmployees));
        totalGrossValue.setText(formatCurrency(data.totalGrossPay));
        totalDeductionsValue.setText(formatCurrency(data.totalDeductions));
        averageNetValue.setText(formatCurrency(data.averageNetPay));

        detailEmployeesValue.setText(String.valueOf(data.totalEmployees));
        detailGrossValue.setText(formatCurrency(data.totalGrossPay));
        detailDeductionsValue.setText(formatCurrency(data.totalDeductions));
        detailNetValue.setText(formatCurrency(data.totalNetPay));
        detailAverageValue.setText(formatCurrency(data.averageNetPay));

        reportStatusValue.setText("Generated");
        reportStatusValue.setForeground(GREEN);

        generatedOnValue.setText(
                LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))
                        + " • "
                        + LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a"))
        );
    }

    private static String buildSummaryText(PayrollSummaryData data) {
        return """
                === MotorPH Payroll Summary ===

                Total Employees      : %d
                Total Gross Pay      : %s
                Total Deductions     : %s
                Total Net Pay        : %s
                Average Net Pay      : %s
                """.formatted(
                data.totalEmployees,
                formatCurrency(data.totalGrossPay),
                formatCurrency(data.totalDeductions),
                formatCurrency(data.totalNetPay),
                formatCurrency(data.averageNetPay)
        );
    }

    private static void exportPayrollSummary(PayrollSummaryData data) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Payroll Summary?");
        fileChooser.setSelectedFile(new File("Payroll_Summary.csv"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));

        int userSelection = fileChooser.showSaveDialog(null);

        if (userSelection != JFileChooser.APPROVE_OPTION) {
            System.out.println("Export cancelled by user.");
            return;
        }

        File fileToSave = fileChooser.getSelectedFile();

        if (!fileToSave.getName().toLowerCase().endsWith(".csv")) {
            fileToSave = new File(fileToSave.getAbsolutePath() + ".csv");
        }


        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileToSave, false));
            CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.builder().setHeader("Metric", "Value").build())) {

            printer.printRecord("Total Employees", data.totalEmployees);
            printer.printRecord("Total Gross Pay", formatCurrency(data.totalGrossPay));
            printer.printRecord("Total Deductions", formatCurrency(data.totalDeductions));
            printer.printRecord("Total Net Pay", formatCurrency(data.totalNetPay));
            printer.printRecord("Average Net Pay", formatCurrency(data.averageNetPay));

            printer.flush();

            JOptionPane.showMessageDialog(
                    null,
                    "Payroll summary exported successfully.",
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (IOException e) {
            System.out.println("Error exporting payroll summary: " + e.getMessage());
        }
    }

    private static String formatCurrency(double value) {
        return "₱" + String.format("%,.2f", value);
    }

    private static JButton createButton(String text, Color bg, Color fg) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(12, 22, 12, 22));
        return button;
    }

    private static class PayrollSummaryData {
        int totalEmployees;
        double totalGrossPay;
        double totalDeductions;
        double totalNetPay;
        double averageNetPay;

        PayrollSummaryData(int totalEmployees,
                           double totalGrossPay,
                           double totalDeductions,
                           double totalNetPay,
                           double averageNetPay) {
            this.totalEmployees = totalEmployees;
            this.totalGrossPay = totalGrossPay;
            this.totalDeductions = totalDeductions;
            this.totalNetPay = totalNetPay;
            this.averageNetPay = averageNetPay;
        }
    }
}