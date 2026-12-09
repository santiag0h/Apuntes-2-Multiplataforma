package es.curso.ad.consumidor;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;
import es.curso.ad.componente.Juguete;
import es.curso.ad.componente.ResumenCategoria;
import es.curso.ad.componente.RepositorioJuguetes;
import es.curso.ad.componente.RepositorioMysql;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class Main {
    public static void main(String[] args) throws SQLException {
        // Crea el repositorio y realiza las comprobaciones del enunciado.
        String url = "jdbc:mysql://localhost:3307/navidad_modelo_01?connectionTimeZone=UTC";//segunda linea del database.sql
        RepositorioJuguetes repositorio = new RepositorioMysql(url, "ad_user", "ad_pass");
        List<Juguete> buscar = repositorio.juguetesDisponibles(5, new BigDecimal("25.00"));
        System.out.println("Jueguetes encontrados: " + buscar.size());
        for (Juguete juguete : buscar) {
            System.out.println(juguete);
        }

        System.out.println("Juguetes disponibles: " + repositorio.juguetesDisponibles(100, new BigDecimal("25.00")));


        for (ResumenCategoria resumen : repositorio.resumenCategorias()) {
            System.out.println(resumen);
        }

        try {
            System.out.println("Juguetes disponibles: " + repositorio.juguetesDisponibles(100, new BigDecimal("-25.00")));
        } catch (IllegalArgumentException e) {
            System.out.println("Rechazado: " + e.getMessage());
        }
    }
}
