package gui;

import employee.Employee;
import utilities.EmployeeDataHandler;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

public class EmployeeRecords {

    private static final Color DARK_BLUE = new Color(30, 58, 138);
    private static final Color LIGHT_GRAY = new Color(245, 245, 245);
    private static final Color WHITE = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(150, 150, 150);
    private static final Color FIELD_BORDER = new Color(200, 200, 200);
    private static final Color HINT_GRAY = new Color(150, 150, 150);
    private static final Color LABEL_DARK = new Color(40, 40, 40);
    private static final Color DISABLED_FIELD = new Color(238, 238, 238);

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("MM/dd/yyyy");

    private static final DecimalFormat MONEY_FORMAT =
            new DecimalFormat("#,##0.00");

    public static JPanel createPanel(JFrame parentFrame, String employeeCsvPath) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(LIGHT_GRAY);
        root.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel mainPanel = new JPanel(new GridLayout(1, 2, 16, 0));
        mainPanel.setBackground(LIGHT_GRAY);

        DefaultTableModel tableModel = new DefaultTableModel(
                EmployeeDataHandler.getHeader(),
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable employeeTable = new JTable(tableModel);
        employeeTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        employeeTable.setRowHeight(26);
        employeeTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        employeeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        employeeTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        employeeTable.setDefaultEditor(Object.class, null);

        employeeTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int selectedRow = employeeTable.getSelectedRow();

                    if (selectedRow != -1) {
                        int modelRow = employeeTable.convertRowIndexToModel(selectedRow);
                        TableModel model = employeeTable.getModel();

                        StringBuilder details = new StringBuilder();

                        for (int col = 0; col < employeeTable.getColumnCount(); col++) {
                            String columnName = employeeTable.getColumnName(col);
                            Object value = model.getValueAt(modelRow, col);

                            details.append(columnName)
                                    .append(": ")
                                    .append(value)
                                    .append("\n");
                        }

                        JTextArea detailsArea = new JTextArea(details.toString());
                        detailsArea.setEditable(false);
                        detailsArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                        detailsArea.setLineWrap(true);
                        detailsArea.setWrapStyleWord(true);

                        JScrollPane detailsScrollPane = new JScrollPane(detailsArea);
                        detailsScrollPane.setPreferredSize(new Dimension(420, 350));

                        JOptionPane.showMessageDialog(
                                parentFrame,
                                detailsScrollPane,
                                "Employee Details",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                    }
                }
            }
        });

        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(tableModel);
        employeeTable.setRowSorter(sorter);

        JLabel totalRecordsLabel = new JLabel();

        final List<Employee> loadedEmployees = new ArrayList<>();

        Runnable refreshTable = () -> {
            loadEmployeeTable(employeeCsvPath, tableModel, loadedEmployees);
            totalRecordsLabel.setText("Total Records: " + tableModel.getRowCount());
        };

        JPanel recordsPanel = buildRecordsPanel(
                employeeTable,
                sorter,
                totalRecordsLabel,
                refreshTable
        );

        JPanel addPanel = buildAddEmployeePanel(
                parentFrame,
                employeeCsvPath,
                refreshTable,
                employeeTable,
                loadedEmployees
        );

        mainPanel.add(recordsPanel);
        mainPanel.add(addPanel);

        root.add(mainPanel, BorderLayout.CENTER);

        refreshTable.run();

        return root;
    }

    private static JPanel buildRecordsPanel(
            JTable employeeTable,
            TableRowSorter<DefaultTableModel> sorter,
            JLabel totalRecordsLabel,
            Runnable refreshTable
    ) {
        JPanel card = createCard();

        JLabel title = createTitle("Employee Records");
        card.add(title, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setBackground(WHITE);

        JPanel searchPanel = new JPanel(new BorderLayout(8, 0));
        searchPanel.setBackground(WHITE);

        JTextField searchField = createTextField("Search by employee number, first name, or last name");

        JButton searchButton = createNeutralButton("SEARCH");
        JButton refreshButton = createNeutralButton("REFRESH");

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.setBackground(WHITE);
        buttonPanel.add(searchButton);
        buttonPanel.add(refreshButton);

        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(buttonPanel, BorderLayout.EAST);

        searchButton.addActionListener(_ -> {
            String searchText = searchField.getText().trim();

            if (searchText.isEmpty()) {
                sorter.setRowFilter(null);
            } else {
                sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(searchText)));
            }
        });

        refreshButton.addActionListener(_ -> {
            searchField.setText("");
            sorter.setRowFilter(null);
            refreshTable.run();
        });

        JScrollPane tableScrollPane = new JScrollPane(employeeTable);
        tableScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        totalRecordsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        totalRecordsLabel.setForeground(LABEL_DARK);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(WHITE);
        bottomPanel.add(totalRecordsLabel, BorderLayout.WEST);

        JPanel notesPanel = buildNotesPanel();

        content.add(searchPanel, BorderLayout.NORTH);
        content.add(tableScrollPane, BorderLayout.CENTER);
        content.add(bottomPanel, BorderLayout.SOUTH);

        card.add(content, BorderLayout.CENTER);
        card.add(notesPanel, BorderLayout.SOUTH);

        return card;
    }

    private static JPanel buildAddEmployeePanel(
            JFrame parentFrame,
            String employeeCsvPath,
            Runnable refreshTable,
            JTable employeeTable,
            List<Employee> loadedEmployees
    ) {
        JPanel card = createCard();

        JLabel title = createTitle("Employee Record Form");
        card.add(title, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(WHITE);

        JTextField employeeNumberField = createTextField("Auto-generated employee number");
        employeeNumberField.setEditable(false);
        employeeNumberField.setFocusable(false);
        employeeNumberField.setBackground(DISABLED_FIELD);
        JTextField lastNameField = createTextField("");
        JTextField firstNameField = createTextField("");
        JTextField birthdayField = createTextField("MM/dd/yyyy");

        addBirthdayAutoSlash(birthdayField);

        JTextArea addressArea = new JTextArea(2, 20);
        addressArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        addressArea.setLineWrap(true);
        addressArea.setWrapStyleWord(true);
        addressArea.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                new EmptyBorder(4, 6, 4, 6)
        ));

        JTextField phoneField = createTextField("Format: 123-456-789");
        JTextField sssField = createTextField("Format: 12-3456789-0");
        JTextField philHealthField = createTextField("Format: 12-345678901-2");
        JTextField tinField = createTextField("Format: 123-456-789-000");
        JTextField pagIbigField = createTextField("Format: 1234-5678-9012");

        addAutoDashFormat(phoneField, 3, 3, 3);
        addAutoDashFormat(sssField, 2, 7, 1);
        addAutoDashFormat(philHealthField, 2, 9, 1);
        addAutoDashFormat(tinField, 3, 3, 3, 3);
        addAutoDashFormat(pagIbigField, 4, 4, 4);

        JComboBox<String> statusDropdown = new JComboBox<>(new String[]{
                "Select Status",
                "Regular",
                "Probationary"
        });

        JTextField positionField = createTextField("");

        JComboBox<String> supervisorDropdown = new JComboBox<>(
                EmployeeDataHandler.getSupervisorOptions(employeeCsvPath)
        );

        JTextField basicSalaryField = createTextField("Example: 90,000.00");
        JTextField riceSubsidyField = createTextField("Example: 1,500.00");
        JTextField phoneAllowanceField = createTextField("Example: 2,000.00");
        JTextField clothingAllowanceField = createTextField("Example: 1,000.00");
        JTextField grossSemiMonthlyField = createTextField("Auto-computed from Basic Salary");
        JTextField hourlyRateField = createTextField("Auto-computed from Basic Salary");

        grossSemiMonthlyField.setEditable(false);
        hourlyRateField.setEditable(false);
        grossSemiMonthlyField.setBackground(DISABLED_FIELD);
        hourlyRateField.setBackground(DISABLED_FIELD);

        addMoneyAutoFormat(basicSalaryField);
        addMoneyAutoFormat(riceSubsidyField);
        addMoneyAutoFormat(phoneAllowanceField);
        addMoneyAutoFormat(clothingAllowanceField);

        addAutoSalaryComputation(
                basicSalaryField,
                grossSemiMonthlyField,
                hourlyRateField
        );

        statusDropdown.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        supervisorDropdown.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        employeeNumberField.setText(String.valueOf(EmployeeDataHandler.generateNextEmployeeNumber(employeeCsvPath)));

        int row = 0;

        addFormRow(formPanel, row++, "Employee Number:", employeeNumberField);
        addFormRow(formPanel, row++, "Last Name:", lastNameField);
        addFormRow(formPanel, row++, "First Name:", firstNameField);
        addFormRow(formPanel, row++, "Birthday:", birthdayField);
        addFormRow(formPanel, row++, "Address:", new JScrollPane(addressArea));
        addFormRow(formPanel, row++, "Phone Number:", phoneField);
        addFormRow(formPanel, row++, "SSS #:", sssField);
        addFormRow(formPanel, row++, "PhilHealth #:", philHealthField);
        addFormRow(formPanel, row++, "TIN #:", tinField);
        addFormRow(formPanel, row++, "Pag-IBIG #:", pagIbigField);
        addFormRow(formPanel, row++, "Status:", statusDropdown);
        addFormRow(formPanel, row++, "Position:", positionField);
        addFormRow(formPanel, row++, "Immediate Supervisor:", supervisorDropdown);
        addFormRow(formPanel, row++, "Basic Salary:", basicSalaryField);
        addFormRow(formPanel, row++, "Rice Subsidy:", riceSubsidyField);
        addFormRow(formPanel, row++, "Phone Allowance:", phoneAllowanceField);
        addFormRow(formPanel, row++, "Clothing Allowance:", clothingAllowanceField);
        addFormRow(formPanel, row++, "Gross Semi-monthly Rate:", grossSemiMonthlyField);
        addFormRow(formPanel, row, "Hourly Rate:", hourlyRateField);

        JScrollPane formScrollPane = new JScrollPane(formPanel);
        formScrollPane.setBorder(null);
        formScrollPane.getViewport().setBackground(WHITE);
        formScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        formScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        JButton addButton = createPrimaryButton("ADD RECORD");
        JButton updateButton = createPrimaryButton("UPDATE EMPLOYEE");
        JButton deleteButton = createNeutralButton("DELETE EMPLOYEE");
        JButton clearButton = createNeutralButton("CLEAR");

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttonPanel.setBackground(WHITE);
        buttonPanel.add(addButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(clearButton);

        JLabel noteLabel = new JLabel("Fill in the required employee details. New records and changes are saved to Employee Database.");
        noteLabel.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        noteLabel.setForeground(HINT_GRAY);
        noteLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout(0, 8));
        bottomPanel.setBackground(WHITE);
        bottomPanel.add(buttonPanel, BorderLayout.CENTER);
        bottomPanel.add(noteLabel, BorderLayout.SOUTH);

        card.add(formScrollPane, BorderLayout.CENTER);
        card.add(bottomPanel, BorderLayout.SOUTH);

        final String[] selectedEmployeeNumber = {null};

        Runnable clearForm = () -> {
            selectedEmployeeNumber[0] = null;

            employeeNumberField.setText(String.valueOf(EmployeeDataHandler.generateNextEmployeeNumber(employeeCsvPath)));
            lastNameField.setText("");
            firstNameField.setText("");
            birthdayField.setText("");
            addressArea.setText("");
            phoneField.setText("");
            sssField.setText("");
            philHealthField.setText("");
            tinField.setText("");
            pagIbigField.setText("");
            statusDropdown.setSelectedIndex(0);
            positionField.setText("");

            supervisorDropdown.setModel(new DefaultComboBoxModel<>(
                    EmployeeDataHandler.getSupervisorOptions(employeeCsvPath)
            ));
            supervisorDropdown.setSelectedIndex(0);

            basicSalaryField.setText("");
            riceSubsidyField.setText("");
            phoneAllowanceField.setText("");
            clothingAllowanceField.setText("");
            grossSemiMonthlyField.setText("");
            hourlyRateField.setText("");

            employeeTable.clearSelection();
        };

        Function<Boolean, Employee> buildEmployee = isAdd -> {
            String employeeNumber = employeeNumberField.getText().trim();

            validateRequired(employeeNumber, "Employee Number");
            validateRequired(lastNameField.getText(), "Last Name");
            validateRequired(firstNameField.getText(), "First Name");
            validateRequired(birthdayField.getText(), "Birthday");
            validateRequired(addressArea.getText(), "Address");
            validateRequired(phoneField.getText(), "Phone Number");
            validateRequired(sssField.getText(), "SSS #");
            validateRequired(philHealthField.getText(), "PhilHealth #");
            validateRequired(tinField.getText(), "TIN #");
            validateRequired(pagIbigField.getText(), "Pag-IBIG #");
            validateRequired(positionField.getText(), "Position");
            validateRequired(basicSalaryField.getText(), "Basic Salary");
            validateRequired(riceSubsidyField.getText(), "Rice Subsidy");
            validateRequired(phoneAllowanceField.getText(), "Phone Allowance");
            validateRequired(clothingAllowanceField.getText(), "Clothing Allowance");

            if (!employeeNumber.matches("\\d+")) {
                throw new IllegalArgumentException("Employee Number must contain numbers only.");
            }

            validateDigitsLength(phoneField.getText(), "Phone Number", 9);
            validateDigitsLength(sssField.getText(), "SSS #", 10);
            validateDigitsLength(philHealthField.getText(), "PhilHealth #", 12);
            validateDigitsLength(tinField.getText(), "TIN #", 12);
            validateDigitsLength(pagIbigField.getText(), "Pag-IBIG #", 12);

            if (isAdd && EmployeeDataHandler.employeeIdExists(employeeCsvPath, Integer.parseInt(employeeNumber))) {
                throw new IllegalArgumentException("Employee Number already exists.");
            }

            if (!isAdd && selectedEmployeeNumber[0] == null) {
                throw new IllegalArgumentException("Please select an employee record first.");
            }

            if (!isAdd && !employeeNumber.equals(selectedEmployeeNumber[0])) {
                throw new IllegalArgumentException("Employee Number cannot be changed during update.");
            }

            try {
                LocalDate.parse(birthdayField.getText().trim(), DATE_FORMATTER);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Birthday must follow MM/dd/yyyy format.");
            }

            if (statusDropdown.getSelectedIndex() == 0) {
                throw new IllegalArgumentException("Please select a status.");
            }

            if (supervisorDropdown.getSelectedIndex() == 0) {
                throw new IllegalArgumentException("Please select an immediate supervisor.");
            }

            validateMoney(basicSalaryField.getText(), "Basic Salary");
            validateMoney(riceSubsidyField.getText(), "Rice Subsidy");
            validateMoney(phoneAllowanceField.getText(), "Phone Allowance");
            validateMoney(clothingAllowanceField.getText(), "Clothing Allowance");

            updateComputedSalaryFields(
                    basicSalaryField,
                    grossSemiMonthlyField,
                    hourlyRateField
            );

            validateRequired(grossSemiMonthlyField.getText(), "Gross Semi-monthly Rate");
            validateRequired(hourlyRateField.getText(), "Hourly Rate");

            String selectedSupervisor = (String) supervisorDropdown.getSelectedItem();
            String supervisorValue = EmployeeDataHandler.getSupervisorNameOnly(selectedSupervisor);

            return new Employee(
                    Integer.parseInt(employeeNumber),
                    firstNameField.getText().trim(),
                    lastNameField.getText().trim(),
                    LocalDate.parse(birthdayField.getText().trim(), DATE_FORMATTER),
                    addressArea.getText().trim(),
                    phoneField.getText().trim(),
                    sssField.getText().trim(),
                    philHealthField.getText().trim(),
                    tinField.getText().trim(),
                    pagIbigField.getText().trim(),
                    (String) statusDropdown.getSelectedItem(),
                    positionField.getText().trim(),
                    supervisorValue,
                    parseMoney(basicSalaryField.getText()),
                    parseMoney(riceSubsidyField.getText()),
                    parseMoney(phoneAllowanceField.getText()),
                    parseMoney(clothingAllowanceField.getText()),
                    parseMoney(grossSemiMonthlyField.getText()),
                    parseMoney(hourlyRateField.getText())
            );
        };

        employeeTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && employeeTable.getSelectedRow() != -1) {
                int viewRow = employeeTable.getSelectedRow();
                int modelRow = employeeTable.convertRowIndexToModel(viewRow);

                if (modelRow < 0 || modelRow >= loadedEmployees.size()) {
                    return;
                }

                Employee selected = loadedEmployees.get(modelRow);

                selectedEmployeeNumber[0] = String.valueOf(selected.employeeID());

                employeeNumberField.setText(String.valueOf(selected.employeeID()));
                lastNameField.setText(selected.lastName());
                firstNameField.setText(selected.firstName());
                birthdayField.setText(selected.birthDate().format(DATE_FORMATTER));
                addressArea.setText(selected.address());
                phoneField.setText(selected.contactNo());
                sssField.setText(selected.sss());
                philHealthField.setText(selected.philHealth());
                tinField.setText(selected.tin());
                pagIbigField.setText(selected.pagIBIG());
                statusDropdown.setSelectedItem(selected.status());
                positionField.setText(selected.position());

                supervisorDropdown.setModel(new DefaultComboBoxModel<>(
                        EmployeeDataHandler.getSupervisorOptions(employeeCsvPath)
                ));

                selectSupervisorOption(
                        supervisorDropdown,
                        selected.supervisor()
                );

                basicSalaryField.setText(formatMoney(selected.basicSalary()));
                riceSubsidyField.setText(formatMoney(selected.riceAllowance()));
                phoneAllowanceField.setText(formatMoney(selected.phoneAllowance()));
                clothingAllowanceField.setText(formatMoney(selected.clothingAllowance()));

                updateComputedSalaryFields(
                        basicSalaryField,
                        grossSemiMonthlyField,
                        hourlyRateField
                );
            }
        });

        clearButton.addActionListener(_ -> clearForm.run());

        addButton.addActionListener(_ -> {
            try {
                Employee newEmployee = buildEmployee.apply(true);

                boolean saved = EmployeeDataHandler.appendEmployee(employeeCsvPath, newEmployee);

                if (!saved) {
                    throw new IllegalArgumentException("Failed to save the new employee record.");
                }

                JOptionPane.showMessageDialog(
                        parentFrame,
                        "New employee record was added successfully.",
                        "Record Added",
                        JOptionPane.INFORMATION_MESSAGE
                );

                refreshTable.run();
                clearForm.run();

            } catch (IllegalArgumentException error) {
                JOptionPane.showMessageDialog(
                        parentFrame,
                        error.getMessage(),
                        "Validation Warning",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        });

        updateButton.addActionListener(_ -> {
            try {
                if (selectedEmployeeNumber[0] == null) {
                    throw new IllegalArgumentException("Please select an employee record to update.");
                }

                Employee updatedEmployee = buildEmployee.apply(false);

                int confirm = JOptionPane.showConfirmDialog(
                        parentFrame,
                        "Are you sure you want to update employee #" + selectedEmployeeNumber[0] + "?",
                        "Confirm Update",
                        JOptionPane.YES_NO_OPTION
                );

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }

                boolean updated = EmployeeDataHandler.updateEmployee(
                        employeeCsvPath,
                        updatedEmployee
                );

                if (!updated) {
                    throw new IllegalArgumentException("Failed to update the employee record.");
                }

                JOptionPane.showMessageDialog(
                        parentFrame,
                        "Employee record was updated successfully.",
                        "Record Updated",
                        JOptionPane.INFORMATION_MESSAGE
                );

                refreshTable.run();
                clearForm.run();

            } catch (IllegalArgumentException error) {
                JOptionPane.showMessageDialog(
                        parentFrame,
                        error.getMessage(),
                        "Validation Warning",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        });

        deleteButton.addActionListener(_ -> {
            try {
                if (selectedEmployeeNumber[0] == null) {
                    throw new IllegalArgumentException("Please select an employee record to delete.");
                }

                int confirm = JOptionPane.showConfirmDialog(
                        parentFrame,
                        "Are you sure you want to delete employee #" + selectedEmployeeNumber[0] + "?\nThis action cannot be undone.",
                        "Confirm Delete",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }

                boolean deleted = EmployeeDataHandler.deleteEmployee(
                        employeeCsvPath,
                        Integer.parseInt(selectedEmployeeNumber[0])
                );

                if (!deleted) {
                    throw new IllegalArgumentException("Failed to delete the employee record.");
                }

                JOptionPane.showMessageDialog(
                        parentFrame,
                        "Employee record was deleted successfully.",
                        "Record Deleted",
                        JOptionPane.INFORMATION_MESSAGE
                );

                refreshTable.run();
                clearForm.run();

            } catch (IllegalArgumentException error) {
                JOptionPane.showMessageDialog(
                        parentFrame,
                        error.getMessage(),
                        "Validation Warning",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        });

        return card;
    }

    private static void loadEmployeeTable(String employeeCsvPath, DefaultTableModel tableModel, List<Employee> loadedEmployees) {
        tableModel.setRowCount(0);
        loadedEmployees.clear();

        List<Employee> employees = EmployeeDataHandler.readAllEmployees(employeeCsvPath);

        for (Employee employee : employees) {
            loadedEmployees.add(employee);
            tableModel.addRow(EmployeeDataHandler.toRow(employee));
        }
    }

    private static JPanel buildNotesPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(BORDER_GRAY),
                new EmptyBorder(12, 16, 12, 16)
        ));

        JLabel title = new JLabel("User Guide:");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(DARK_BLUE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel note1 = createNoteLabel("• Employee Number is auto-generated and cannot be manually edited.");
        JLabel note2 = createNoteLabel("• Select an employee from the table to load the record into the form.");
        JLabel note3 = createNoteLabel("• Add Record saves a new employee to the employee database.");
        JLabel note4 = createNoteLabel("• Update Employee saves changes made to the selected employee record.");
        JLabel note5 = createNoteLabel("• Delete Employee removes the selected record after confirmation.");
        JLabel note6 = createNoteLabel("• Double-click a row to view full employee details.");

        panel.add(title);
        panel.add(Box.createVerticalStrut(8));
        panel.add(note1);
        panel.add(Box.createVerticalStrut(4));
        panel.add(note2);
        panel.add(Box.createVerticalStrut(4));
        panel.add(note3);
        panel.add(Box.createVerticalStrut(4));
        panel.add(note4);
        panel.add(Box.createVerticalStrut(4));
        panel.add(note5);
        panel.add(Box.createVerticalStrut(4));
        panel.add(note6);

        return panel;
    }

    private static JLabel createNoteLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(LABEL_DARK);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static void addFormRow(JPanel panel, int row, String labelText, Component input) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(LABEL_DARK);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.anchor = GridBagConstraints.LINE_END;
        panel.add(label, gbc);

        input.setPreferredSize(new Dimension(280, 30));

        gbc.gridx = 1;
        gbc.gridy = row;
        gbc.weightx = 1;
        gbc.anchor = GridBagConstraints.LINE_START;
        panel.add(input, gbc);
    }

    private static JPanel createCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(14, 18, 14, 18)
        ));

        return card;
    }

    private static JLabel createTitle(String text) {
        JLabel title = new JLabel(text);
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(DARK_BLUE);
        return title;
    }

    private static JTextField createTextField(String tooltip) {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setToolTipText(tooltip);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                new EmptyBorder(4, 8, 4, 8)
        ));

        return field;
    }

    private static JButton createBaseButton(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static JButton createPrimaryButton(String text) {
        JButton button = createBaseButton(text);
        button.setBackground(DARK_BLUE);
        button.setForeground(WHITE);
        button.setBorder(new EmptyBorder(8, 18, 8, 18));
        return button;
    }

    private static JButton createNeutralButton(String text) {
        JButton button = createBaseButton(text);
        button.setBackground(new Color(220, 220, 220));
        button.setForeground(LABEL_DARK);
        button.setBorder(new EmptyBorder(8, 16, 8, 16));
        return button;
    }

    private static void validateRequired(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
    }

    private static void validateMoney(String value, String fieldName) {
        try {
            double amount = parseMoney(value);

            if (amount < 0) {
                throw new IllegalArgumentException(fieldName + " must be non-negative.");
            }

        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(fieldName + " must be a valid number.");
        }
    }

    private static void validateDigitsLength(String value, String fieldName, int expectedDigits) {
        String numbersOnly = value.replaceAll("[^0-9]", "");

        if (numbersOnly.length() != expectedDigits) {
            throw new IllegalArgumentException(
                    fieldName + " must contain exactly " + expectedDigits + " digits."
            );
        }
    }

    private static void selectSupervisorOption(JComboBox<String> supervisorDropdown, String supervisorName) {
        if (supervisorName == null || supervisorName.trim().isEmpty()) {
            supervisorDropdown.setSelectedIndex(0);
            return;
        }

        if (supervisorName.equals("N/A")) {
            supervisorDropdown.setSelectedItem("N/A");
            return;
        }

        for (int i = 0; i < supervisorDropdown.getItemCount(); i++) {
            String option = supervisorDropdown.getItemAt(i);

            if (option.endsWith(supervisorName.trim())) {
                supervisorDropdown.setSelectedIndex(i);
                return;
            }
        }

        supervisorDropdown.setSelectedIndex(0);
    }

    private static void addMoneyAutoFormat(JTextField field) {
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                String value = field.getText().trim();

                if (value.isEmpty()) {
                    return;
                }

                try {
                    field.setText(formatMoney(parseMoney(value)));
                } catch (NumberFormatException error) {
                    field.setText(value);
                }
            }
        });
    }

    private static void addAutoSalaryComputation(
            JTextField basicSalaryField,
            JTextField grossSemiMonthlyField,
            JTextField hourlyRateField
    ) {
        basicSalaryField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateComputedSalaryFields(
                        basicSalaryField,
                        grossSemiMonthlyField,
                        hourlyRateField
                );
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateComputedSalaryFields(
                        basicSalaryField,
                        grossSemiMonthlyField,
                        hourlyRateField
                );
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateComputedSalaryFields(
                        basicSalaryField,
                        grossSemiMonthlyField,
                        hourlyRateField
                );
            }
        });
    }

    private static void updateComputedSalaryFields(
            JTextField basicSalaryField,
            JTextField grossSemiMonthlyField,
            JTextField hourlyRateField
    ) {
        String basicSalaryText = basicSalaryField.getText().trim();

        if (basicSalaryText.isEmpty()) {
            grossSemiMonthlyField.setText("");
            hourlyRateField.setText("");
            return;
        }

        try {
            double basicSalary = parseMoney(basicSalaryText);

            double grossSemiMonthly = basicSalary / 2;
            double hourlyRate = basicSalary / 21 / 8; // Basic Salary / number of working days in a month / number of working hours in a day

            grossSemiMonthlyField.setText(formatMoney(grossSemiMonthly));
            hourlyRateField.setText(formatMoney(hourlyRate));

        } catch (NumberFormatException error) {
            grossSemiMonthlyField.setText("");
            hourlyRateField.setText("");
        }
    }

    private static double parseMoney(String value) {
        return Double.parseDouble(value.replace(",", "").trim());
    }

    private static String formatMoney(double value) {
        return MONEY_FORMAT.format(value);
    }

    private static void addBirthdayAutoSlash(JTextField birthdayField) {
        birthdayField.getDocument().addDocumentListener(new DocumentListener() {
            private boolean updating = false;

            @Override
            public void insertUpdate(DocumentEvent e) {
                formatBirthday();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                formatBirthday();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                formatBirthday();
            }

            private void formatBirthday() {
                if (updating) {
                    return;
                }

                SwingUtilities.invokeLater(() -> {
                    updating = true;

                    String numbersOnly = birthdayField.getText().replaceAll("[^0-9]", "");

                    if (numbersOnly.length() > 8) {
                        numbersOnly = numbersOnly.substring(0, 8);
                    }

                    StringBuilder formatted = new StringBuilder();

                    for (int i = 0; i < numbersOnly.length(); i++) {
                        if (i == 2 || i == 4) {
                            formatted.append("/");
                        }

                        formatted.append(numbersOnly.charAt(i));
                    }

                    birthdayField.setText(formatted.toString());

                    updating = false;
                });
            }
        });
    }

    private static void addAutoDashFormat(JTextField field, int... groups) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            private boolean updating = false;

            @Override
            public void insertUpdate(DocumentEvent e) {
                formatText();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                formatText();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                formatText();
            }

            private void formatText() {
                if (updating) {
                    return;
                }

                SwingUtilities.invokeLater(() -> {
                    updating = true;

                    String numbersOnly = field.getText().replaceAll("[^0-9]", "");

                    int maxLength = 0;

                    for (int group : groups) {
                        maxLength += group;
                    }

                    if (numbersOnly.length() > maxLength) {
                        numbersOnly = numbersOnly.substring(0, maxLength);
                    }

                    field.setText(applyDashFormat(numbersOnly, groups));

                    updating = false;
                });
            }
        });
    }

    private static String applyDashFormat(String numbersOnly, int[] groups) {
        StringBuilder formatted = new StringBuilder();
        int index = 0;

        for (int i = 0; i < groups.length; i++) {
            int groupSize = groups[i];

            for (int j = 0; j < groupSize && index < numbersOnly.length(); j++) {
                formatted.append(numbersOnly.charAt(index));
                index++;
            }

            if (i < groups.length - 1 && index < numbersOnly.length()) {
                formatted.append("-");
            }
        }

        return formatted.toString();
    }
}