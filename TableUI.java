package gui;

import employee.Employee;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SearchForm {

    private static final Logger LOGGER = Logger.getLogger(SearchForm.class.getName());

    private static final YearMonth ALL_PAY_COVERAGE_MONTHS = YearMonth.of(9999, 12);

    // Color palette.
    private static final Color DARK_BLUE = new Color(30, 58, 138);
    private static final Color LIGHT_GRAY = new Color(245, 245, 245);
    private static final Color WHITE = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(200, 200, 200);
    private static final Color HINT_GRAY = new Color(160, 160, 160);
    private static final Color LABEL_DARK = new Color(40, 40, 40);

    private static JFrame parentFrame = null;
    private final Map<Integer, Employee> employeeMap;

    private final Map<String, Integer> nameToIdMap;

    private boolean isUpdating = false;

    private static Consumer<FormResult> onValidSearch;

    private static Runnable onClear;

    public record FormResult(String employeeNumber, String employeeName, YearMonth yearMonth, String selectedCutoff) {}

    public SearchForm(JFrame parentFrame, Map<Integer, Employee> employeeMap, Consumer<FormResult> onValidSearch, Runnable onClear) {
        SearchForm.parentFrame = parentFrame;
        this.employeeMap   = employeeMap;
        SearchForm.onValidSearch = onValidSearch;
        SearchForm.onClear = onClear;
        this.nameToIdMap = buildNameToIdMap();
    }

    public JPanel createPanel() {
        return buildSearchFormSection();
    }

    public static boolean isAllPayCoverageMonths(YearMonth yearMonth) {
        return ALL_PAY_COVERAGE_MONTHS.equals(yearMonth);
    }

    private Map<String, Integer> buildNameToIdMap() {
        List<String> sortedNames = new ArrayList<>();
        Map<String, Integer> tempMap = new HashMap<>();

        for (Map.Entry<Integer, Employee> entry : employeeMap.entrySet()) {
            Employee emp = entry.getValue();
            String displayName = emp.firstName() + " " + emp.lastName();
            sortedNames.add(displayName);
            tempMap.put(displayName, emp.employeeID());
        }

        Collections.sort(sortedNames);

        Map<String, Integer> sorted = new LinkedHashMap<>();
        for (String name : sortedNames) {
            sorted.put(name, tempMap.get(name));
        }

        return sorted;
    }

    private JPanel buildSearchFormSection() {
        JPanel searchPanel = new JPanel(new BorderLayout());
        searchPanel.setBackground(LIGHT_GRAY);

        JPanel infoSection = new JPanel(new GridBagLayout());
        infoSection.setBackground(WHITE);
        infoSection.setPreferredSize(new Dimension(400, 290));
        infoSection.setMaximumSize(new Dimension(400, Integer.MAX_VALUE));
        infoSection.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(6, 6, 6, 6);
        constraints.fill   = GridBagConstraints.HORIZONTAL;

        JLabel infoTitle = new JLabel("Employee Information");
        infoTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        infoTitle.setForeground(DARK_BLUE);

        constraints.gridx = 0; constraints.gridy = 0;
        constraints.gridwidth = 2; constraints.weightx = 1;
        infoSection.add(infoTitle, constraints);
        constraints.gridwidth = 1;

        JTextField employeeNumberField = createHintField("Positive whole number only");
        addFormRow(infoSection, constraints, 1, "Employee Number:", employeeNumberField);

        JTextField employeeNameField   = createHintField("Auto-filled after Employee Number is entered");
        addFormRow(infoSection, constraints, 2, "Employee Name:",   employeeNameField);

        JList<String> suggestionList = new JList<>();
        JWindow suggestionPopup = buildSuggestionWindow(suggestionList);

        JComboBox<YearMonth> monthDropdown  = createMonthDropdown();
        JComboBox<String>    cutoffDropdown = createDropdown(new String[]{ "Select Cutoff" });
        cutoffDropdown.setEnabled(false);

        JPanel payCoveragePanel = new JPanel(new BorderLayout(8, 0));
        payCoveragePanel.setBackground(WHITE);
        payCoveragePanel.add(monthDropdown,  BorderLayout.WEST);
        payCoveragePanel.add(cutoffDropdown, BorderLayout.CENTER);
        addFormRow(infoSection, constraints, 3, "Pay Coverage:", payCoveragePanel);

        JButton processButton = createButton("PROCESS", DARK_BLUE, WHITE);
        JButton clearButton   = createButton("CLEAR", BORDER_GRAY, LABEL_DARK);
        processButton.setEnabled(false);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttonPanel.setBackground(WHITE);
        buttonPanel.add(processButton);
        buttonPanel.add(clearButton);

        constraints.gridx = 0; constraints.gridy = 4;
        constraints.gridwidth = 2; constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(14, 6, 6, 6);
        infoSection.add(buttonPanel, constraints);

        JLabel noteLabel = new JLabel(
                "PROCESS button is disabled until Employee Number and Pay Coverage are completed.");
        noteLabel.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        noteLabel.setForeground(HINT_GRAY);
        noteLabel.setHorizontalAlignment(SwingConstants.CENTER);

        constraints.gridx = 0; constraints.gridy = 5;
        constraints.gridwidth = 2; constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(10, 6, 2, 6);
        infoSection.add(noteLabel, constraints);

        searchPanel.add(infoSection, BorderLayout.CENTER);

        wireEventHandlers(employeeNumberField, employeeNameField, suggestionList, suggestionPopup, monthDropdown, cutoffDropdown, processButton, clearButton);

        return searchPanel;
    }

    private static JWindow buildSuggestionWindow(JList<String> suggestionList) {
        suggestionList.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        suggestionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        suggestionList.setBackground(WHITE);
        suggestionList.setForeground(LABEL_DARK);
        suggestionList.setFixedCellHeight(24);

        JScrollPane scroll = new JScrollPane(suggestionList);
        scroll.setBorder(null);
        scroll.setPreferredSize(new Dimension(220, 130));
        scroll.getVerticalScrollBar().setUnitIncrement(24);

        JPanel container = new JPanel(new BorderLayout());
        container.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));
        container.add(scroll);

        JWindow popupwindow = new JWindow(parentFrame);
        popupwindow.setFocusableWindowState(false);
        popupwindow.setContentPane(container);

        return popupwindow;
    }

    private static void showSuggestions(JTextField employeeNameField, JList<String> suggestionList, JWindow suggestionWindow, List<String> matches) {

        suggestionList.setListData(matches.toArray(new String[0]));

        try {
            Point location = employeeNameField.getLocationOnScreen();
            suggestionWindow.setLocation(location.x, location.y + employeeNameField.getHeight());
            suggestionWindow.setSize(employeeNameField.getWidth(), 130);
            suggestionWindow.setVisible(true);
        } catch (IllegalComponentStateException _) {
        }
    }

    private void wireEventHandlers(JTextField employeeNumberField,
                                   JTextField employeeNameField,
                                   JList<String> suggestionList,
                                   JWindow suggestionPopup,
                                   JComboBox<YearMonth> monthDropdown,
                                   JComboBox<String> cutoffDropdown,
                                   JButton processButton,
                                   JButton clearButton) {

        employeeNumberField.getDocument().addDocumentListener(new DocumentListener() {
            private void handleChange() {
                if (!isUpdating) {
                    autoFillEmployeeName(employeeNumberField, employeeNameField, suggestionPopup);
                    updateProcessButtonState(employeeNumberField, monthDropdown, cutoffDropdown, processButton);
                }
            }
            @Override public void insertUpdate(DocumentEvent e)  { handleChange(); }
            @Override public void removeUpdate(DocumentEvent e)  { handleChange(); }
            @Override public void changedUpdate(DocumentEvent e) { handleChange(); }
        });

        employeeNameField.getDocument().addDocumentListener(new DocumentListener() {
            private void handleChange() {
                if (isUpdating) return;

                String query = employeeNameField.getText().trim();

                if (query.isEmpty()) {
                    suggestionPopup.setVisible(false);
                    return;
                }

                List<String> matches = filterNames(query);

                if (matches.isEmpty()) {
                    suggestionPopup.setVisible(false);
                    return;
                }

                showSuggestions(employeeNameField, suggestionList, suggestionPopup, matches);
            }

            @Override
            public void insertUpdate(DocumentEvent e) { handleChange(); }

            @Override
            public void removeUpdate(DocumentEvent e) { handleChange(); }

            @Override
            public void changedUpdate(DocumentEvent e) { handleChange(); }
        });

        suggestionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                String selectedName = suggestionList.getSelectedValue();
                if (selectedName == null) return;

                Integer empId = nameToIdMap.get(selectedName);
                if (empId != null) {
                    isUpdating = true;
                    employeeNameField.setText(selectedName);
                    employeeNumberField.setText(String.valueOf(empId));
                    isUpdating = false;

                    suggestionPopup.setVisible(false);
                    updateProcessButtonState(employeeNumberField, monthDropdown, cutoffDropdown, processButton);
                    employeeNumberField.requestFocus();
                }
            }
        });

        monthDropdown.addActionListener(_ -> {
            YearMonth selectedMonth = (YearMonth) monthDropdown.getSelectedItem();
            updateCutoffDropdown(selectedMonth, cutoffDropdown);
            updateProcessButtonState(employeeNumberField, monthDropdown,
                    cutoffDropdown, processButton);
        });

        cutoffDropdown.addActionListener(_ ->
                updateProcessButtonState(employeeNumberField, monthDropdown,
                        cutoffDropdown, processButton));

        clearButton.addActionListener(_ -> {
            clearForm(employeeNumberField, employeeNameField,
                    monthDropdown, cutoffDropdown, processButton);
            if (onClear != null) onClear.run();
        });

        processButton.addActionListener(_ ->
                handleProcessClick(employeeNumberField, employeeNameField,
                        monthDropdown, cutoffDropdown));
    }

    private List<String> filterNames(String query) {
        List<String> matches = new ArrayList<>();
        String lowerQuery = query.toLowerCase();

        for (String name: nameToIdMap.keySet()) {
            if (name.toLowerCase().contains(lowerQuery)) {
                matches.add(name);
            }
        }

        return matches;
    }

    private void autoFillEmployeeName(JTextField employeeNumberField, JTextField employeeNameField, JWindow suggestionPopup) {

        String empNumberText = employeeNumberField.getText().trim();

        if (empNumberText.isEmpty() || !empNumberText.matches("\\d+")) {
            isUpdating = true;
            employeeNameField.setText("");
            isUpdating = false;
            suggestionPopup.setVisible(false);
            return;
        }

        int id = Integer.parseInt(empNumberText);
        if (id <= 0) {
            isUpdating = true;
            employeeNameField.setText("");
            isUpdating = false;
            suggestionPopup.setVisible(false);
            return;
        }

        try {
            Employee employee = Employee.findById(employeeMap, id);
            isUpdating = true;
            employeeNameField.setText(employee.firstName() + " " + employee.lastName());
            isUpdating = false;
            suggestionPopup.setVisible(false);

        } catch (IllegalArgumentException _) {
            isUpdating = true;
            employeeNameField.setText("");
            isUpdating = false;
            suggestionPopup.setVisible(false);
        }
    }

    private void handleProcessClick(JTextField employeeNumberField,
                                    JTextField employeeNameField,
                                    JComboBox<YearMonth> monthDropdown,
                                    JComboBox<String> cutoffDropdown) {
        try {
            String employeeNumberText = employeeNumberField.getText().trim();
            String employeeName       = employeeNameField.getText().trim();

            validateEmployeeNumber(employeeNumberText);

            if (employeeName.isEmpty()) {
                throw new IllegalArgumentException(
                        "Employee record not found. Please enter a valid Employee Number.");
            }
            if (monthDropdown.getSelectedIndex() == 0) {
                throw new IllegalArgumentException("Please select a month.");
            }
            if (cutoffDropdown.getSelectedIndex() == 0) {
                throw new IllegalArgumentException("Please select a cutoff.");
            }

            YearMonth selectedMonth  = (YearMonth) monthDropdown.getSelectedItem();
            String    selectedCutoff = (String) cutoffDropdown.getSelectedItem();

            LOGGER.info("Valid search: emp=" + employeeNumberText
                    + " month=" + selectedMonth + " cutoff=" + selectedCutoff);

            if (onValidSearch != null) {
                onValidSearch.accept(new FormResult(
                        employeeNumberText, employeeName, selectedMonth, selectedCutoff));
            }

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(parentFrame, ex.getMessage(),
                    "Validation Warning", JOptionPane.WARNING_MESSAGE);
            LOGGER.log(Level.WARNING, "Validation warning: {0}", ex.getMessage());

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parentFrame,
                    "Unexpected error occurred:\n" + ex.getMessage(),
                    "System Error", JOptionPane.ERROR_MESSAGE);
            LOGGER.log(Level.SEVERE, "Unexpected system error", ex);
        }
    }

    private static void validateEmployeeNumber(String employeeNumberText) {
        if (employeeNumberText.isEmpty()) {
            throw new IllegalArgumentException("Please enter an Employee Number.");
        }
        if (!employeeNumberText.matches("\\d+")) {
            throw new IllegalArgumentException(
                    "Invalid input. Employee Number must contain whole numbers only.");
        }
        if (Integer.parseInt(employeeNumberText) <= 0) {
            throw new IllegalArgumentException("Employee Number must be a positive number.");
        }
    }

    private static void updateProcessButtonState(JTextField employeeNumberField,
                                                 JComboBox<YearMonth> monthDropdown,
                                                 JComboBox<String> cutoffDropdown,
                                                 JButton processButton) {
        boolean hasEmployeeNumber = !employeeNumberField.getText().trim().isEmpty();
        boolean hasMonth          = monthDropdown.getSelectedIndex() > 0;
        boolean hasCutoff         = cutoffDropdown.getSelectedIndex() > 0;
        processButton.setEnabled(hasEmployeeNumber && hasMonth && hasCutoff);
    }

    private static void updateCutoffDropdown(YearMonth selectedMonth,
                                             JComboBox<String> cutoffDropdown) {
        cutoffDropdown.removeAllItems();
        cutoffDropdown.addItem("Select Cutoff");

        if (selectedMonth == null) {
            cutoffDropdown.setEnabled(false);
            return;
        }

        if (ALL_PAY_COVERAGE_MONTHS.equals(selectedMonth)) {
            cutoffDropdown.addItem("All Cutoffs");
            cutoffDropdown.setEnabled(true);
            cutoffDropdown.setSelectedIndex(1);
            return;
        }

        String monthLabel = selectedMonth.getMonth()
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + selectedMonth.getYear();
        int lastDay = selectedMonth.lengthOfMonth();

        cutoffDropdown.addItem("1st Cutoff ("   + monthLabel + " 1 - 15)");
        cutoffDropdown.addItem("2nd Cutoff ("   + monthLabel + " 16 - " + lastDay + ")");
        cutoffDropdown.addItem("Both Cutoffs (" + monthLabel + " 1 - " + lastDay + ")");

        cutoffDropdown.setEnabled(true);
        cutoffDropdown.setSelectedIndex(0);
    }

    private static void clearForm(JTextField employeeNumberField,
                                  JTextField employeeNameField,
                                  JComboBox<YearMonth> monthDropdown,
                                  JComboBox<String> cutoffDropdown,
                                  JButton processButton) {
        employeeNumberField.setText("");
        employeeNameField.setText("");
        monthDropdown.setSelectedIndex(0);
        cutoffDropdown.removeAllItems();
        cutoffDropdown.addItem("Select Cutoff");
        cutoffDropdown.setSelectedIndex(0);
        cutoffDropdown.setEnabled(false);
        processButton.setEnabled(false);
        employeeNumberField.requestFocus();
    }

    private static void addFormRow(JPanel panel, GridBagConstraints constraints,
                                   int row, String labelText, Component inputComponent) {
        constraints.gridx = 0; constraints.gridy = row;
        constraints.weightx = 0; constraints.anchor = GridBagConstraints.LINE_END;
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(LABEL_DARK);
        panel.add(label, constraints);

        constraints.gridx = 1; constraints.weightx = 1;
        constraints.anchor = GridBagConstraints.LINE_START;
        panel.add(inputComponent, constraints);
    }

    private static JTextField createHintField(String hint) {
        JTextField field = new JTextField(20) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    g.setColor(HINT_GRAY);
                    g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                    int pad = getInsets().left;
                    int y   = (getHeight() - g.getFontMetrics().getHeight()) / 2
                            + g.getFontMetrics().getAscent();
                    g.drawString(hint, pad + 2, y);
                }
            }
        };
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        return field;
    }

    private static JComboBox<YearMonth> createMonthDropdown() {
        YearMonth[] months = {
                null,
                ALL_PAY_COVERAGE_MONTHS,
                YearMonth.of(2024, Month.JUNE),    YearMonth.of(2024, Month.JULY),
                YearMonth.of(2024, Month.AUGUST),  YearMonth.of(2024, Month.SEPTEMBER),
                YearMonth.of(2024, Month.OCTOBER), YearMonth.of(2024, Month.NOVEMBER),
                YearMonth.of(2024, Month.DECEMBER)
        };

        JComboBox<YearMonth> dropdown = new JComboBox<>(months) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(160, super.getPreferredSize().height);
            }
        };

        dropdown.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        dropdown.setBackground(WHITE);
        dropdown.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));
        dropdown.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value == null) {
                    setText("Select Month");
                } else if (ALL_PAY_COVERAGE_MONTHS.equals(value)) {
                    setText("All Pay Coverage Months");
                } else {
                    YearMonth ym = (YearMonth) value;
                    setText(ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                            + " " + ym.getYear());
                }
                return this;
            }
        });
        return dropdown;
    }

    private static JComboBox<String> createDropdown(String[] options) {
        JComboBox<String> box = new JComboBox<>(options) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(160, super.getPreferredSize().height);
            }
        };

        box.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        box.setBackground(WHITE);
        box.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                label.setText(value == null ? "" : value.toString());

                if (index == -1) {
                    label.setToolTipText(value == null ? null : value.toString());
                }
                return label;
            }
        });

        return box;
    }

    private static JButton createButton(String text, Color bg, Color fg) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setBackground(bg);
        button.setForeground(fg);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        return button;
    }
}