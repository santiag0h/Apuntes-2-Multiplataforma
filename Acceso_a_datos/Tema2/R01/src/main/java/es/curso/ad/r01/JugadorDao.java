package es.curso.ad.r01;

import java.sql.PreparedStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class JugadorDao {
    public int insertarJugador(String nombre, int dorsal, int clubId) throws SQLException {
        String sql = "INSERT INTO jugador(nombre,dorsal,club_id) VALUES (?,?,?)";
        try (Connection conexion = Conexion.abrir();
                PreparedStatement sentencia = conexion.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setString(1, nombre);
            sentencia.setInt(2, dorsal);
            sentencia.setInt(3, clubId);
            sentencia.executeUpdate();
            try (ResultSet claves = sentencia.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
                throw new SQLException("No se ha generado el ID del Jugador");
            }
        }
    }
    public boolean borrar(int id) throws SQLException {
        String sql = "DELETE FROM jugador WHERE id = ?";
        try (Connection conexion = Conexion.abrir();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            return sentencia.executeUpdate() == 1;
        }
    }
    private Jugador leerJugador(ResultSet filas) throws SQLException {
        return new Jugador(
                filas.getInt("id"),
                filas.getString("nombre"),
                filas.getInt("dorsal"),
                filas.getInt("club_id"));
    }
    public Optional<Jugador> buscar(int id) throws SQLException {
        String sql = "SELECT id, nombre, dorsal,club_id FROM jugador WHERE id = ?";
        try (Connection conexion = Conexion.abrir();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, id);
            try (ResultSet filas = sentencia.executeQuery()) {
                if (filas.next()) {
                    return Optional.of(leerJugador(filas));
                }
            }
        }
        return Optional.empty();
    }
}
