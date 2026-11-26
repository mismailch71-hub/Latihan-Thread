import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProductDao {
    public boolean insertWithTransaction(Product product) throws SQLException {
        String sql = "INSERT INTO product (name, price, stock) VALUES (?, ?, ?)";
        Connection conn = null;

        try {
            conn = Database.getConnection();
            conn.setAutoCommit(false);

            if (product.getPrice() < 0 || product.getStock() < 0) {
                throw new SQLException("Price dan stock tidak boleh negatif.");
            }
            
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, product.getName());
                ps.setDouble(1, product.getPrice());
                ps.setInt(3, product.getStock());
                int affected = ps.executeUpdate();

                conn.commit();
                return affected > 0;
            }
        } catch (SQLException ex) {
            if (conn !=null) {
                try {
                    conn.rollback();
                } catch (SQLException rbEx) {
                    ex.addSuppressed(rbEx);
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException closeEx) {
                    closeEx.printStackTrace();
                }
            }
        }
    }

    public List<Product> findAll() throws SQLException {
        String sql = "SELECT id, name, price, stock FROM product ORDER BY id DESC";
        List<Product> list = new ArrayList<>();

        try (Connection conn = Database.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    list.add(new Product(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getDouble("price"),
                        rs.getInt("stock")
                    ));
                }
            }
            return list;
    }

    public boolean updateStock(int id, int newStock) throws SQLException {
        String sql = "UPDATE product set stock = ? WHERE id = ?";
        Connection conn = null;

        try {
            conn = Database.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, newStock);
                ps.setInt(2, id);
                int rows = ps.executeUpdate();
                conn.commit();
                return rows > 0;
            }
        } catch (SQLException ex) {
            if (conn != null) {
                conn.rollback();
            }
            throw ex;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM product WHERE id = ?";
        Connection conn = null;

        try {
            conn = Database.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, id);
                int rows = ps.executeUpdate();
                conn.commit();
                return rows > 0;
            }
        } catch (SQLException ex) {
            if (conn != null) {
                conn.rollback();
            }
            throw ex;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }
}