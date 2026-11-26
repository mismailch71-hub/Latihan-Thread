import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.*;

public class ProductFrame extends JFrame {
    private final ProductDao productDao = new ProductDao();
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();
    private final JTextField nameField = new JTextField(15);
    private final JTextField priceField = new JTextField(10);
    private final JTextField stockField = new JTextField(8);
    private final JButton saveButton = new JButton("Save Product");
    private final JButton refreshButton = new JButton("Refresh");
    private final JButton deleteButton = new JButton("Delete Selected");
    private final JLabel statusLabel = new JLabel("Ready");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Name", "Price", "Stock"}, 0
    );
    private final JTable table = new JTable(tableModel);

    public ProductFrame() {
        setTitle("Thread & JDBC Dao Case Study");
        setSize(760, 450);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        initLayout();
        initListeners();
        loadProductsAsync();
    }

    private void initLayout() {
        JPanel formPanel = new JPanel(new GridLayout(2, 4, 8, 8));
        formPanel.add(new JLabel("Name:"));
        formPanel.add(new JLabel("Price:"));
        formPanel.add(new JLabel("Stock:"));
        formPanel.add(new JLabel("Action:"));
        formPanel.add(nameField);
        formPanel.add(priceField);
        formPanel.add(stockField);
        formPanel.add(saveButton);

        JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        leftButtons.add(refreshButton);
        leftButtons.add(deleteButton);

        JPanel bottomPanel = new JPanel(new BorderLayout(8, 0));
        bottomPanel.add(leftButtons, BorderLayout.WEST);
        bottomPanel.add(statusLabel, BorderLayout.CENTER);

        add(formPanel, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void initListeners() {
        saveButton.addActionListener(e -> {
            String name = nameField.getText().trim();
            double price;
            int stock;

            try {
                price = Double.parseDouble(priceField.getText().trim());
                stock = Integer.parseInt(stockField.getText().trim());
            } catch (NumberFormatException ex) {
                statusLabel.setText("Format Price atau Stock tidak valid.");
                return;
            }

            if (name.isEmpty()) {
                statusLabel.setText("Name tidak boleh kosong.");
                return;
            }

            saveButton.setEnabled(false);
            statusLabel.setText("Saving...");

            dbExecutor.submit(() -> {
                try {
                    Product newProduct = new Product(0, name, price, stock);
                    boolean inserted = productDao.insertWithTransaction(newProduct);
                    List<Product> updatedList = productDao.findAll();
                    
                    SwingUtilities.invokeLater(() -> {
                        refreshTable(updatedList);
                        if (inserted) {
                            nameField.setText("");
                            priceField.setText("");
                            stockField.setText("");
                            statusLabel.setText("Saved successfully");
                        } else {
                            statusLabel.setText("Save failed.");
                        }
                        saveButton.setEnabled(true);
                    });
                } catch (SQLException ex) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("DB Error: " + ex.getMessage());
                        saveButton.setEnabled(true);
                    });
                }
            });
        });

        refreshButton.addActionListener(e -> loadProductsAsync());

        deleteButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow == -1) {
                statusLabel.setText("Pilih baris pada tabel terlebih dahulu.");
                return;
            }

            int id = (int) tableModel.getValueAt(selectedRow, 0);
            deleteButton.setEnabled(false);
            statusLabel.setText("Deleting...");

            dbExecutor.submit(() -> {
                try {
                    boolean deleted = productDao.deleteById(id);
                    List<Product> updatedList = productDao.findAll();
                    SwingUtilities.invokeLater(() -> {
                        refreshTable(updatedList);
                        statusLabel.setText(deleted ? "Deleted ID #" + id : "Deleted failed.");
                        deleteButton.setEnabled(true);
                    });
                } catch (SQLException ex) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Delete Error: " + ex.getMessage());
                        deleteButton.setEnabled(true);
                    });
                }
            });
        });

        addWindowListener(new WindowAdapter() {
            @Override 
            public void windowClosing(WindowEvent e) {
                dbExecutor.shutdown();
            }
        });
    }
    
    private void loadProductsAsync() {
        statusLabel.setText("Loading...");
        dbExecutor.submit(() -> {
            try {
                List<Product> product = productDao.findAll();
                SwingUtilities.invokeLater(() -> {
                    refreshTable(product);
                    statusLabel.setText("Loaded " + product.size() + " item(s).");
                });
            } catch (SQLException ex) {
                SwingUtilities.invokeLater(() ->
                        statusLabel.setText("Load Error: " + ex.getMessage())
                );
            }
        });
    }

    private void refreshTable(List<Product> products) {
        tableModel.setRowCount(0);
        for (Product p : products) {
            tableModel.addRow(new Object[]{p.getId(), p.getName(), p.getPrice(), p.getStock()});
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ProductFrame().setVisible(true));
    }
}
