package sl;

import java.sql.*;

public class CajaDAO {
    

    private static final int RECEPCIONISTA_ID_FIJO = 3; 
    

 private static final String DB_URL = "jdbc:mysql://localhost:3306/laboratorio";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; 

    public static int obtenerIdCajaAbierta() { 
         String sql = "SELECT id FROM caja_sesiones WHERE usuario_id = ? AND estado = 'ABIERTA'";
         try (Connection c = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
              PreparedStatement ps = c.prepareStatement(sql)) {
             
             ps.setInt(1, RECEPCIONISTA_ID_FIJO); 
             try (ResultSet rs = ps.executeQuery()) {
                 if (rs.next()) {
                     return rs.getInt("id");
                 }
                 return -1;
             }
         } catch (SQLException e) {
             System.err.println("Error al verificar estado de caja: " + e.getMessage());
             return -1;
         }
    }
    
    public static boolean hayCajaAbierta() { 
        return obtenerIdCajaAbierta() != -1;
    }
    
    public static int getUserIdFijo() {
        return RECEPCIONISTA_ID_FIJO;
    }
}