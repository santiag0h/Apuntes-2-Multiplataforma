package es.curso.ad.r01;

import java.math.BigDecimal;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        ClubDao dao = new ClubDao();
        JugadorDao daoJ = new JugadorDao();
        try {
            System.out.println("CLUBES INICIALES");
            for (Club club : dao.listar()) {
                System.out.println(club);
            }

            String nombreTemporal = "Club de prueba JDBC";
            int id = dao.insertar(nombreTemporal, "Granada", new BigDecimal("120.50"));
            System.out.println("Creado con ID " + id);
            System.out.println("Buscado: " + dao.buscar(id).orElseThrow());
            System.out.println("Actualizado: " + dao.cambiarCiudad(id, "Jaén"));
            System.out.println("Tras cambiar: " + dao.buscar(id).orElseThrow());
            System.out.println("Borrado: " + dao.borrar(id));
            System.out.println("¿Sigue existiendo? " + dao.buscar(id).isPresent());
            
            
           

            try{
                int idj=daoJ.insertarJugador("Marta", 5, 3);
                System.out.println("Jugador creado con ID " + idj);
                System.out.println("Borrado: " + daoJ.borrar(idj));
                System.out.println("¿Sigue existiendo? " + daoJ.buscar(idj).isPresent());
            }catch(SQLException e){
                System.out.println("Jugador rechazado: " + e.getMessage());
            }
            try{
                System.out.println("Jugador creado con ID " + daoJ.insertarJugador("Carlos", 10, 1));
            }catch(SQLException e){
                System.out.println("Jugador rechazado: " + e.getMessage());
            }
            try{
                System.out.println("Jugador creado con ID " + daoJ.insertarJugador("Ana", 3, 99));
            }catch(SQLException e){
                System.out.println("Jugador rechazado: " + e.getMessage());
            }
            
        } catch (SQLException e) {
            System.err.println("Error de base de datos: " + e.getMessage());
            
        }
    }
}
