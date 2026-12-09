package es.curso.ad.componente;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

public class RepositorioMysql implements RepositorioJuguetes {
    private final String url;
    private final String usuario;
    private final String clave;

    public RepositorioMysql(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    private Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    public List<Juguete> juguetesDisponibles(int stockMinimo, BigDecimal precioMaximo) throws SQLException {
        
        if(stockMinimo<1){
            throw new IllegalArgumentException("El stock es incorrecto");
        }
        if(precioMaximo == null||precioMaximo.signum()!=1){
            throw new IllegalArgumentException("El precio es incorrecto");
        }
            List<Juguete> resultado = new ArrayList<>();
            String sql="SELECT id,nombre,precio,stock,categoria_id FROM producto"+
             " WHERE precio <= ? AND stock >=? ORDER BY precio ASC, nombre";
            
            try (Connection con = abrir();
            PreparedStatement st = con.prepareStatement(sql)) {
                st.setBigDecimal(1,precioMaximo);
                st.setInt(2,stockMinimo);
                try (ResultSet filas = st.executeQuery()) {
                while (filas.next()) {
                    resultado.add(new Juguete(
                        filas.getInt("id"),
                        filas.getString("nombre"),
                        filas.getBigDecimal("precio"),
                        filas.getInt("stock"),
                        filas.getInt("categoria_id")));
                }
                
            }
        }
        return resultado;
        
    }

    public List<ResumenCategoria> resumenCategorias() throws SQLException {
        List<ResumenCategoria> resultado = new ArrayList<>();
        String sql="SELECT  c.id, c.nombre, COUNT(p.id) AS total_categorias FROM categoria c   "+
        " LEFT JOIN producto p ON c.id= p.categoria_id GROUP BY c.id, c.nombre  "+
        "ORDER BY c.nombre";
        
        try (Connection con = abrir();
            PreparedStatement st = con.prepareStatement(sql)) {
                try (ResultSet filas = st.executeQuery()) {
                while (filas.next()) {
                    resultado.add(new ResumenCategoria(
                        filas.getInt("id"),
                        filas.getString("nombre"),
                        filas.getLong("total_categorias")));
                        
                }
                
            }
        }
        return resultado;
    }
}
