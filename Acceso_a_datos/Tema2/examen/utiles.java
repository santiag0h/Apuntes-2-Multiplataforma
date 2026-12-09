// =====================================================================================
//  CHULETA DE EXAMEN · ACCESO A DATOS UD2 (JDBC + MySQL + componente Maven)
// -------------------------------------------------------------------------------------
//  CÓMO USARLA
//   1. Busca en el ÍNDICE el bloque que se parece a lo que pide el enunciado.
//   2. Copia el método a tu DAO (parte B) o a tu RepositorioMysql (parte A).
//   3. Cambia TODO lo que lleva el comentario  // CAMBIAR: ...
//   4. Los nombres de columna salen del .sql del examen (busca CREATE TABLE).
//
//  EJEMPLO INVENTADO: un CINE (no es ningún ejercicio). Tablas:
//     pelicula(id, titulo, precio, duracion, activa)
//     sala(id, nombre, aforo)
//     sesion(id, pelicula_id, sala_id, precio, butacas_libres)   FK -> pelicula, sala
//     entrada(id, sesion_id, cliente, cantidad, importe)          FK -> sesion
//     traspaso(id, origen_id, destino_id, butacas)                FK -> sesion x2
//
//  ÍNDICE  (el número entre [] es el apartado de Apuntes_UD2_Repaso.pdf)
//   0  Records ................................................ [3]
//   1  Conexion (parte B) ..................................... [2]
//   2  CRUD: crear / listar / buscar / modificar / borrar ....... [5-9]
//   3  Validaciones típicas .................................... [10]
//   4  Consultas: filtros, JOIN, LEFT JOIN+COUNT, "los que no" .. [11-14]
//   5  Una sola columna: Optional<Integer> y contar ............ [6, 22.5]
//   6  UPDATE condicionado (cambiar estado solo si...) ......... [8]
//   7  TRANSACCIONES (3 modelos distintos) ..................... [15]
//   8  Procedimiento almacenado: SQL + CallableStatement ........ [16, 17]
//   9  COMPONENTE (parte A): interfaz + RepositorioMysql ....... [18]
//  10  CONSUMIDOR (parte A): pom + Main ........................ [19]
//  11  Main de comprobaciones (parte B) ........................ [20]
//
//  Este archivo compila con el JDK (no necesita Maven). No tiene main: es solo consulta.
// =====================================================================================

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class utiles {

    // =================================================================================
    // 0 · RECORDS                                                               [3]
    // CAMBIAR: el nombre y los campos -> copia la firma del enunciado TAL CUAL.
    // Tipos: entero -> int · texto -> String · DECIMAL -> BigDecimal · COUNT -> long
    // =================================================================================
    public record Pelicula(int id, String titulo, BigDecimal precio, int duracion) { }

    // Resumen con un total contado (COUNT siempre es long)
    public record ResumenSala(int id, String nombre, long totalSesiones) { }

    // Record con datos de DOS tablas (sale de un JOIN)
    public record SesionDetalle(int id, String titulo, String sala) { }

    public record Entrada(int id, int sesionId, String cliente, int cantidad,
                          BigDecimal importe) { }

    // =================================================================================
    // 1 · CONEXION (parte B; en la base del examen suele venir hecha)           [2]
    // =================================================================================
    public static final class Conexion {
        private static final String URL =
                "jdbc:mysql://localhost:3307/cine_demo?connectionTimeZone=UTC";
        //                                   ^^^^^^^^^
        // CAMBIAR: cine_demo -> nombre de la base del examen
        //          (línea CREATE DATABASE del .sql, por ejemplo navidad_modelo_01)
        private static final String USUARIO = "ad_user";   // igual siempre
        private static final String CLAVE = "ad_pass";      // igual siempre

        private Conexion() { }

        public static Connection abrir() throws SQLException {
            return DriverManager.getConnection(URL, USUARIO, CLAVE);
        }
    }

    // =================================================================================
    // 2-8 · DAO DE LA PARTE B
    // CAMBIAR: PeliculaDao -> el DAO que te den (ProductoDao, TallerDao, RegaloDao...)
    // =================================================================================
    public static class PeliculaDao {

        private Connection abrir() throws SQLException {
            return Conexion.abrir();
        }

        // -----------------------------------------------------------------------------
        // 2.1 · CREAR y devolver el ID generado                              [7, 10]
        // Enunciado: "int crearX(...)", "devuelve el ID generado"
        // -----------------------------------------------------------------------------
        public int crearPelicula(String titulo, BigDecimal precio, int duracion)
                throws SQLException {
            // --- Validaciones (sección 3 explica cada una) ---
            if (titulo == null || titulo.isBlank()) {              // CAMBIAR: campo de texto
                throw new IllegalArgumentException("El título no puede estar vacío");
            }
            if (precio == null || precio.signum() <= 0 ||
                    precio.stripTrailingZeros().scale() > 2) {     // CAMBIAR: campo decimal
                throw new IllegalArgumentException("Precio positivo, con máximo dos decimales");
            }
            if (duracion < 0) {                                    // CAMBIAR: campo entero
                throw new IllegalArgumentException("La duración no puede ser negativa");
            }

            // CAMBIAR: tabla y columnas. Pon SOLO las que recibe el método;
            //          el resto toma su DEFAULT del .sql. Un ? por cada columna.
            String sql = "INSERT INTO pelicula(titulo, precio, duracion) VALUES (?, ?, ?)";
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(
                         sql, Statement.RETURN_GENERATED_KEYS)) {
                sentencia.setString(1, titulo);        // CAMBIAR: un set por cada ?, en orden
                sentencia.setBigDecimal(2, precio);    //          setString / setBigDecimal / setInt
                sentencia.setInt(3, duracion);
                sentencia.executeUpdate();
                try (ResultSet claves = sentencia.getGeneratedKeys()) {
                    if (claves.next()) {
                        return claves.getInt(1);
                    }
                    throw new SQLException("No se ha generado el ID"); // CAMBIAR: mensaje
                }
            }
        }

        // -----------------------------------------------------------------------------
        // 2.2 · LISTAR todo ordenado por ID                                       [5]
        // Enunciado: "List<X> listarX()", "el listado se ordena por ID"
        // -----------------------------------------------------------------------------
        public List<Pelicula> listarPeliculas() throws SQLException {
            // CAMBIAR: columnas (las del record, con su nombre en la TABLA) y tabla
            String sql = "SELECT id, titulo, precio, duracion FROM pelicula ORDER BY id";
            List<Pelicula> peliculas = new ArrayList<>();      // CAMBIAR: tipo y nombre
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql);
                 ResultSet filas = sentencia.executeQuery()) {   // sin ?: el ResultSet va aquí
                while (filas.next()) {
                    peliculas.add(leerPelicula(filas));
                }
            }
            return peliculas;                                   // vacía si no hay filas
        }

        // -----------------------------------------------------------------------------
        // 2.3 · BUSCAR por ID -> Optional                                         [6]
        // Enunciado: "Optional<X> buscarX(int id)", "Optional.empty() si no existe"
        // -----------------------------------------------------------------------------
        public Optional<Pelicula> buscarPelicula(int id) throws SQLException {
            // CAMBIAR: columnas y tabla (las mismas que en listar)
            String sql = "SELECT id, titulo, precio, duracion FROM pelicula WHERE id = ?";
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setInt(1, id);
                try (ResultSet filas = sentencia.executeQuery()) {  // con ?: try aparte
                    if (filas.next()) {
                        return Optional.of(leerPelicula(filas));
                    }
                }
            }
            return Optional.empty();
        }

        // -----------------------------------------------------------------------------
        // 2.4 · MODIFICAR un campo -> true/false                              [8, 10]
        // Enunciado: "boolean cambiarX(int id, ...)", "true si existe, false si no"
        // -----------------------------------------------------------------------------
        public boolean cambiarPrecio(int id, BigDecimal precio) throws SQLException {
            if (precio == null || precio.signum() <= 0 ||
                    precio.stripTrailingZeros().scale() > 2) {     // CAMBIAR: validación del campo
                throw new IllegalArgumentException("Precio positivo, con máximo dos decimales");
            }
            // CAMBIAR: tabla y columna que cambias
            String sql = "UPDATE pelicula SET precio = ? WHERE id = ?";
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setBigDecimal(1, precio);    // CAMBIAR: set según el tipo
                sentencia.setInt(2, id);
                return sentencia.executeUpdate() == 1; // 1 fila = existía
            }
        }

        // -----------------------------------------------------------------------------
        // 2.5 · BORRAR -> true/false                                           [8, 9]
        // Enunciado: "MySQL debe rechazar el borrado si tiene referencias"
        //  -> NO borres las filas hijas y NO captures la excepción aquí: que salga.
        // -----------------------------------------------------------------------------
        public boolean borrarPelicula(int id) throws SQLException {
            String sql = "DELETE FROM pelicula WHERE id = ?";      // CAMBIAR: tabla
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setInt(1, id);
                return sentencia.executeUpdate() == 1;
            }
        }

        // -----------------------------------------------------------------------------
        // 2.6 · Método privado para construir el record desde una fila            [5]
        // CAMBIAR: un getX por cada campo del record, EN EL ORDEN DEL RECORD.
        //   getX("nombre_columna_en_la_tabla")  ->  ojo: categoria_id, no categoriaId
        //   INT -> getInt · VARCHAR -> getString · DECIMAL -> getBigDecimal · COUNT -> getLong
        // -----------------------------------------------------------------------------
        private Pelicula leerPelicula(ResultSet filas) throws SQLException {
            return new Pelicula(
                    filas.getInt("id"),
                    filas.getString("titulo"),
                    filas.getBigDecimal("precio"),
                    filas.getInt("duracion"));
        }

        // =============================================================================
        // 4 · CONSULTAS                                                     [11-14]
        // =============================================================================

        // 4.1 · Con FILTROS y ORDEN con desempate                         [4, 10, 11]
        // Enunciado: "stock >= mínimo y precio <= máximo, ambos incluidos",
        //            "ordena por precio y, en caso de empate, por nombre"
        public List<Pelicula> peliculasFiltradas(int duracionMaxima, BigDecimal precioMaximo)
                throws SQLException {
            if (duracionMaxima < 1) {                               // CAMBIAR: regla del enunciado
                throw new IllegalArgumentException("La duración máxima debe ser al menos 1");
            }
            if (precioMaximo == null || precioMaximo.signum() <= 0) {
                throw new IllegalArgumentException("El precio máximo debe ser positivo");
            }
            // CAMBIAR: columnas, tabla, condiciones (<= / >= según "máximo"/"mínimo")
            //          y el ORDER BY (primero el criterio principal, luego el desempate)
            String sql = "SELECT id, titulo, precio, duracion FROM pelicula " +
                    "WHERE duracion <= ? AND precio <= ? ORDER BY precio, titulo";
            //          ^ ojo: espacio al final de cada trozo que concatenas
            List<Pelicula> peliculas = new ArrayList<>();
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setInt(1, duracionMaxima);           // ? número 1
                sentencia.setBigDecimal(2, precioMaximo);      // ? número 2
                try (ResultSet filas = sentencia.executeQuery()) {
                    while (filas.next()) {
                        peliculas.add(leerPelicula(filas));
                    }
                }
            }
            return peliculas;
        }

        // 4.2 · JOIN: datos de DOS tablas en un record                         [12]
        // Enunciado: "recupera el nombre del X y el nombre del Y mediante un JOIN"
        public List<SesionDetalle> sesionesDeSala(String nombreSala) throws SQLException {
            if (nombreSala == null || nombreSala.isBlank()) {
                throw new IllegalArgumentException("La sala no puede estar vacía");
            }
            // CAMBIAR:
            //   tabla principal (FROM sesion s)      -> la tabla de lo que listas
            //   tabla unida     (JOIN pelicula p)    -> la tabla de donde sacas el otro dato
            //   ON p.id = s.pelicula_id              -> PK de una = FK de la otra (mira FOREIGN KEY)
            //   AS sala                              -> alias cuando dos columnas se llaman igual
            String sql = "SELECT s.id, p.titulo, sa.nombre AS sala " +
                    "FROM sesion s " +
                    "JOIN pelicula p ON p.id = s.pelicula_id " +
                    "JOIN sala sa ON sa.id = s.sala_id " +
                    "WHERE sa.nombre = ? " +
                    "ORDER BY p.titulo, s.id";
            List<SesionDetalle> resultado = new ArrayList<>();
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setString(1, nombreSala);
                try (ResultSet filas = sentencia.executeQuery()) {
                    while (filas.next()) {
                        resultado.add(new SesionDetalle(
                                filas.getInt("id"),          // en Java SIN el alias de tabla (s.)
                                filas.getString("titulo"),
                                filas.getString("sala")));   // el alias puesto con AS
                    }
                }
            }
            return resultado;
        }

        // 4.3 · LEFT JOIN + COUNT + GROUP BY: contar incluyendo los ceros          [13]
        // Enunciado: "número de X de cada Y", "deben aparecer los Y sin X con total 0"
        public List<ResumenSala> resumenSalas() throws SQLException {
            // CAMBIAR:
            //   FROM sala sa             -> la tabla de lo que quieres listar ENTERO (lado izquierdo)
            //   LEFT JOIN sesion s       -> la tabla de lo que cuentas (tiene la FK)
            //   ON s.sala_id = sa.id     -> FK de la derecha = PK de la izquierda
            //   COUNT(s.id)              -> PK de la tabla de la derecha (NUNCA COUNT(*): daría 1)
            //   AS total_sesiones        -> nombre que tú eliges; el mismo en getLong
            //   GROUP BY                 -> todas las columnas del SELECT que no son COUNT
            //   ORDER BY                 -> lo que pida el enunciado
            String sql = "SELECT sa.id, sa.nombre, COUNT(s.id) AS total_sesiones " +
                    "FROM sala sa " +
                    "LEFT JOIN sesion s ON s.sala_id = sa.id " +
                    "GROUP BY sa.id, sa.nombre " +
                    "ORDER BY sa.nombre";
            List<ResumenSala> resultado = new ArrayList<>();
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql);
                 ResultSet filas = sentencia.executeQuery()) {
                while (filas.next()) {
                    resultado.add(new ResumenSala(
                            filas.getInt("id"),
                            filas.getString("nombre"),
                            filas.getLong("total_sesiones")));   // COUNT -> getLong
                }
            }
            return resultado;
        }

        // 4.4 · "Los que NO tienen ningún ..."                                   [14]
        // Enunciado: "devuelve los X que no tienen ningún Y" (LEFT JOIN + IS NULL o NOT EXISTS)
        public List<Pelicula> peliculasSinSesiones() throws SQLException {
            // CAMBIAR: tabla principal (pelicula), tabla relacionada (sesion) y la FK (pelicula_id)
            String sql = "SELECT p.id, p.titulo, p.precio, p.duracion " +
                    "FROM pelicula p " +
                    "WHERE NOT EXISTS (SELECT 1 FROM sesion s WHERE s.pelicula_id = p.id) " +
                    "ORDER BY p.titulo";
            // Alternativa equivalente con LEFT JOIN:
            //   "SELECT p.id, p.titulo, p.precio, p.duracion FROM pelicula p " +
            //   "LEFT JOIN sesion s ON s.pelicula_id = p.id " +
            //   "WHERE s.id IS NULL ORDER BY p.titulo"
            List<Pelicula> resultado = new ArrayList<>();
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql);
                 ResultSet filas = sentencia.executeQuery()) {
                while (filas.next()) {
                    resultado.add(leerPelicula(filas));
                }
            }
            return resultado;
        }

        // =============================================================================
        // 5 · UNA SOLA COLUMNA                                              [6, 22.5]
        // =============================================================================

        // 5.1 · Optional<Integer> "vacío si no existe la fila"
        // Enunciado: "Optional<Integer> consultarX(int a, int b)"
        public Optional<Integer> consultarButacas(int sesionId) throws SQLException {
            // CAMBIAR: columna que devuelves, tabla y condiciones del WHERE (puede haber dos ?)
            String sql = "SELECT butacas_libres FROM sesion WHERE id = ?";
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setInt(1, sesionId);
                try (ResultSet filas = sentencia.executeQuery()) {
                    if (filas.next()) {
                        return Optional.of(filas.getInt(1));   // 1 = primera columna del SELECT
                    }
                }
            }
            return Optional.empty();
        }

        // 5.2 · Contar filas de una tabla (SIN procedimiento)
        // Enunciado: "int contarX()" para comprobar antes/después
        public int contarEntradas() throws SQLException {
            String sql = "SELECT COUNT(*) FROM entrada";           // CAMBIAR: tabla
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql);
                 ResultSet filas = sentencia.executeQuery()) {
                filas.next();                                      // COUNT siempre devuelve 1 fila
                return filas.getInt(1);
            }
        }

        // =============================================================================
        // 6 · UPDATE CONDICIONADO: cambiar solo si cumple algo                    [8]
        // Enunciado: "cambia X a false únicamente si existe y estaba en true",
        //            "un único UPDATE condicionado", "no elimines registros"
        // =============================================================================
        public boolean desactivarPelicula(int id) throws SQLException {
            // CAMBIAR: tabla, columna que cambias y la condición extra del WHERE
            String sql = "UPDATE pelicula SET activa = FALSE WHERE id = ? AND activa = TRUE";
            try (Connection conexion = abrir();
                 PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setInt(1, id);
                return sentencia.executeUpdate() == 1;  // 0 = no existe o ya estaba desactivada
            }
        }

        // =============================================================================
        // 7 · TRANSACCIONES                                                      [15]
        // Esqueleto común:  setAutoCommit(false) -> try { escrituras; commit } catch { rollback; throw }
        // REGLAS: todas las sentencias con la MISMA conexion · executeUpdate() != 1 -> throw
        //         commit una sola vez al final · un error de MySQL (FK, UNIQUE) también va al catch
        // =============================================================================

        // 7.1 · MODELO "LEER UN DATO + DESCONTAR + REGISTRAR"
        // Enunciado tipo: "obtén el precio, calcula el importe, descuenta solo si hay
        //  suficientes, inserta el registro y devuelve su ID; si falla, rollback"
        public int venderEntradas(int sesionId, String cliente, int cantidad)
                throws SQLException {
            if (cantidad <= 0) {                                    // CAMBIAR: validaciones
                throw new IllegalArgumentException("La cantidad debe ser positiva");
            }
            try (Connection conexion = abrir()) {
                conexion.setAutoCommit(false);
                try {
                    // PASO 1 · leer un dato con la misma conexión
                    // CAMBIAR: columna que lees (precio), tabla y mensaje si no existe
                    BigDecimal precio;
                    String leer = "SELECT precio FROM sesion WHERE id = ?";
                    try (PreparedStatement sentencia = conexion.prepareStatement(leer)) {
                        sentencia.setInt(1, sesionId);
                        try (ResultSet filas = sentencia.executeQuery()) {
                            if (!filas.next()) {
                                throw new SQLException("La sesión no existe");
                            }
                            precio = filas.getBigDecimal("precio");
                        }
                    }
                    BigDecimal importe = precio.multiply(BigDecimal.valueOf(cantidad));

                    // PASO 2 · descontar SOLO si hay suficiente (UPDATE condicionado)
                    // CAMBIAR: tabla, columna que descuentas (butacas_libres -> stock/plazas...)
                    String descontar = "UPDATE sesion SET butacas_libres = butacas_libres - ? " +
                            "WHERE id = ? AND butacas_libres >= ?";
                    try (PreparedStatement sentencia = conexion.prepareStatement(descontar)) {
                        sentencia.setInt(1, cantidad);
                        sentencia.setInt(2, sesionId);
                        sentencia.setInt(3, cantidad);
                        if (sentencia.executeUpdate() != 1) {
                            throw new SQLException("No hay butacas suficientes");
                        }
                    }

                    // PASO 3 · registrar y quedarse con el ID generado
                    // CAMBIAR: tabla del registro (entrada -> pedido...) y sus columnas
                    int entradaId;
                    String registrar = "INSERT INTO entrada(sesion_id, cliente, cantidad, importe) " +
                            "VALUES (?, ?, ?, ?)";
                    try (PreparedStatement sentencia = conexion.prepareStatement(
                            registrar, Statement.RETURN_GENERATED_KEYS)) {
                        sentencia.setInt(1, sesionId);
                        sentencia.setString(2, cliente);
                        sentencia.setInt(3, cantidad);
                        sentencia.setBigDecimal(4, importe);
                        sentencia.executeUpdate();            // si falla la FK, salta al catch
                        try (ResultSet claves = sentencia.getGeneratedKeys()) {
                            if (!claves.next()) {
                                throw new SQLException("No se ha generado el ID");
                            }
                            entradaId = claves.getInt(1);
                        }
                    }

                    conexion.commit();                        // solo aquí, al final
                    return entradaId;
                } catch (SQLException | RuntimeException e) {
                    try {
                        conexion.rollback();                  // deshace TODO lo anterior
                    } catch (SQLException errorRollback) {
                        e.addSuppressed(errorRollback);
                    }
                    throw e;
                }
            }
        }

        // 7.2 · MODELO "RESTAR EN ORIGEN + SUMAR EN DESTINO + REGISTRAR"
        // Enunciado tipo: "traslada unidades de A a B; la fila destino debe existir;
        //  registra el traslado y devuelve su ID; rechaza origen igual a destino"
        public int traspasarButacas(int origenId, int destinoId, int butacas)
                throws SQLException {
            if (origenId == destinoId) {
                throw new IllegalArgumentException("Origen y destino no pueden ser iguales");
            }
            if (butacas <= 0) {
                throw new IllegalArgumentException("Las butacas deben ser positivas");
            }
            try (Connection conexion = abrir()) {
                conexion.setAutoCommit(false);
                try {
                    // 1 · restar en origen solo si hay suficiente
                    // CAMBIAR: tabla, columna y condición del WHERE (puede ser "WHERE a = ? AND b = ?")
                    String restar = "UPDATE sesion SET butacas_libres = butacas_libres - ? " +
                            "WHERE id = ? AND butacas_libres >= ?";
                    try (PreparedStatement sentencia = conexion.prepareStatement(restar)) {
                        sentencia.setInt(1, butacas);
                        sentencia.setInt(2, origenId);
                        sentencia.setInt(3, butacas);
                        if (sentencia.executeUpdate() != 1) {
                            throw new SQLException("Origen inexistente o sin butacas suficientes");
                        }
                    }
                    // 2 · sumar en destino (la fila debe existir: si no, 0 filas -> throw)
                    String sumar = "UPDATE sesion SET butacas_libres = butacas_libres + ? WHERE id = ?";
                    try (PreparedStatement sentencia = conexion.prepareStatement(sumar)) {
                        sentencia.setInt(1, butacas);
                        sentencia.setInt(2, destinoId);
                        if (sentencia.executeUpdate() != 1) {
                            throw new SQLException("El destino no existe");
                        }
                    }
                    // 3 · registrar el movimiento y devolver su ID
                    // CAMBIAR: tabla de historial (traspaso -> traslado/movimiento) y columnas
                    int traspasoId;
                    String registrar = "INSERT INTO traspaso(origen_id, destino_id, butacas) " +
                            "VALUES (?, ?, ?)";
                    try (PreparedStatement sentencia = conexion.prepareStatement(
                            registrar, Statement.RETURN_GENERATED_KEYS)) {
                        sentencia.setInt(1, origenId);
                        sentencia.setInt(2, destinoId);
                        sentencia.setInt(3, butacas);
                        sentencia.executeUpdate();
                        try (ResultSet claves = sentencia.getGeneratedKeys()) {
                            if (!claves.next()) {
                                throw new SQLException("No se ha generado el ID");
                            }
                            traspasoId = claves.getInt(1);
                        }
                    }
                    conexion.commit();
                    return traspasoId;
                } catch (SQLException | RuntimeException e) {
                    try {
                        conexion.rollback();
                    } catch (SQLException errorRollback) {
                        e.addSuppressed(errorRollback);
                    }
                    throw e;
                }
            }
        }

        // 7.3 · MODELO "CAMBIAR DE SITIO" que devuelve boolean y puede SALIR CON false
        // Enunciado tipo: "si no existe o el destino coincide con el origen, devuelve false
        //  sin modificar datos y finaliza la transacción; quita una plaza al destino solo si
        //  tiene; suma una al origen; cambia la referencia; devuelve true tras el commit"
        public boolean cambiarSesionEntrada(int entradaId, int sesionDestinoId)
                throws SQLException {
            try (Connection conexion = abrir()) {
                conexion.setAutoCommit(false);
                try {
                    // 1 · leer el origen (con la misma conexión)
                    // CAMBIAR: columna de la FK que lees (sesion_id -> taller_id...) y tabla
                    int sesionOrigenId;
                    String leer = "SELECT sesion_id FROM entrada WHERE id = ?";
                    try (PreparedStatement sentencia = conexion.prepareStatement(leer)) {
                        sentencia.setInt(1, entradaId);
                        try (ResultSet filas = sentencia.executeQuery()) {
                            if (!filas.next()) {
                                conexion.rollback();          // "finaliza la transacción"
                                return false;                 // no existe -> false sin cambios
                            }
                            sesionOrigenId = filas.getInt("sesion_id");
                        }
                    }
                    if (sesionOrigenId == sesionDestinoId) {
                        conexion.rollback();
                        return false;                         // mismo sitio -> false sin cambios
                    }
                    // 2 · ocupar plaza en destino solo si hay
                    String ocupar = "UPDATE sesion SET butacas_libres = butacas_libres - 1 " +
                            "WHERE id = ? AND butacas_libres >= 1";
                    try (PreparedStatement sentencia = conexion.prepareStatement(ocupar)) {
                        sentencia.setInt(1, sesionDestinoId);
                        if (sentencia.executeUpdate() != 1) {
                            throw new SQLException("Destino inexistente o sin plazas");
                        }
                    }
                    // 3 · liberar plaza en origen
                    String liberar = "UPDATE sesion SET butacas_libres = butacas_libres + 1 WHERE id = ?";
                    try (PreparedStatement sentencia = conexion.prepareStatement(liberar)) {
                        sentencia.setInt(1, sesionOrigenId);
                        if (sentencia.executeUpdate() != 1) {
                            throw new SQLException("No se ha podido liberar la plaza de origen");
                        }
                    }
                    // 4 · cambiar la referencia (si choca con un UNIQUE, MySQL lanza -> rollback)
                    String mover = "UPDATE entrada SET sesion_id = ? WHERE id = ?";
                    try (PreparedStatement sentencia = conexion.prepareStatement(mover)) {
                        sentencia.setInt(1, sesionDestinoId);
                        sentencia.setInt(2, entradaId);
                        if (sentencia.executeUpdate() != 1) {
                            throw new SQLException("No se ha podido mover la entrada");
                        }
                    }
                    conexion.commit();
                    return true;
                } catch (SQLException | RuntimeException e) {
                    try {
                        conexion.rollback();
                    } catch (SQLException errorRollback) {
                        e.addSuppressed(errorRollback);
                    }
                    throw e;
                }
            }
        }

        // =============================================================================
        // 8 · PROCEDIMIENTO ALMACENADO                                       [16, 17]
        // -----------------------------------------------------------------------------
        // 8.1 · El SQL: guárdalo en un archivo procedimiento.sql y cárgalo (ver COMO_COMPILAR.md)
        //
        //   USE cine_demo;                                  -- CAMBIAR: base del examen
        //   DROP PROCEDURE IF EXISTS contar_sesiones_sala;  -- CAMBIAR: nombre del enunciado
        //   DELIMITER //
        //   CREATE PROCEDURE contar_sesiones_sala(IN p_sala_id INT, OUT p_total INT)
        //   BEGIN                                           -- CAMBIAR: firma del enunciado
        //     SELECT COUNT(*) INTO p_total                  -- "número de ..." -> COUNT(*)
        //     FROM sesion WHERE sala_id = p_sala_id;        -- CAMBIAR: tabla y columna
        //   END //
        //   DELIMITER ;
        //
        //   Si pide la SUMA ("suma de unidades", "si no tiene devuelve 0"):
        //     SELECT COALESCE(SUM(butacas_libres), 0) INTO p_total
        //     FROM sesion WHERE pelicula_id = p_pelicula_id;
        //
        // 8.2 · La llamada desde Java
        // =============================================================================
        public int contarSesionesSala(int salaId) throws SQLException {
            try (Connection conexion = abrir();
                 CallableStatement sentencia = conexion.prepareCall(
                         "{call contar_sesiones_sala(?, ?)}")) {   // CAMBIAR: nombre del procedimiento
                sentencia.setInt(1, salaId);                       // el IN
                sentencia.registerOutParameter(2, Types.INTEGER);  // el OUT, ANTES de execute
                sentencia.execute();
                return sentencia.getInt(2);                        // leer el OUT
            }
        }
    }

    // =================================================================================
    // 9 · COMPONENTE (parte A)                                                  [18]
    // En el componente NO hay clase Conexion: url/usuario/clave llegan por el constructor.
    // Nombres que usa el profesor aquí: con, st, filas, resultado, construir(...)
    // =================================================================================

    // 9.1 · La interfaz. CAMBIAR: nombre (RepositorioJuguetes, RepositorioMercadillo...)
    //       y los métodos -> copia las firmas del enunciado, todas con "throws SQLException"
    public interface RepositorioCine {
        List<Pelicula> peliculasBaratas(BigDecimal precioMaximo) throws SQLException;
        List<ResumenSala> resumenSalas() throws SQLException;
        boolean desactivarPelicula(int id) throws SQLException;
    }

    // 9.2 · La implementación. CAMBIAR: "implements RepositorioCine" -> tu interfaz
    //       (en el componente real esta clase se llama RepositorioMysql)
    public static class RepositorioMysqlCine implements RepositorioCine {
        private final String url;
        private final String usuario;
        private final String clave;

        public RepositorioMysqlCine(String url, String usuario, String clave) {
            this.url = url;
            this.usuario = usuario;
            this.clave = clave;
        }

        private Connection abrir() throws SQLException {
            return DriverManager.getConnection(url, usuario, clave);
        }

        @Override
        public List<Pelicula> peliculasBaratas(BigDecimal precioMaximo) throws SQLException {
            if (precioMaximo == null || precioMaximo.signum() <= 0) {
                throw new IllegalArgumentException("El precio máximo debe ser positivo");
            }
            // CAMBIAR: igual que en la sección 4 (columnas, tabla, WHERE, ORDER BY)
            String sql = "SELECT id, titulo, precio, duracion FROM pelicula " +
                    "WHERE precio <= ? ORDER BY precio, titulo";
            List<Pelicula> resultado = new ArrayList<>();
            try (Connection con = abrir();
                 PreparedStatement st = con.prepareStatement(sql)) {
                st.setBigDecimal(1, precioMaximo);
                try (ResultSet filas = st.executeQuery()) {
                    while (filas.next()) {
                        resultado.add(construir(filas));
                    }
                }
            }
            return resultado;
        }

        @Override
        public List<ResumenSala> resumenSalas() throws SQLException {
            // Mismo SQL que la sección 4.3
            String sql = "SELECT sa.id, sa.nombre, COUNT(s.id) AS total_sesiones " +
                    "FROM sala sa LEFT JOIN sesion s ON s.sala_id = sa.id " +
                    "GROUP BY sa.id, sa.nombre ORDER BY sa.nombre";
            List<ResumenSala> resultado = new ArrayList<>();
            try (Connection con = abrir();
                 PreparedStatement st = con.prepareStatement(sql);
                 ResultSet filas = st.executeQuery()) {
                while (filas.next()) {
                    resultado.add(new ResumenSala(filas.getInt("id"),
                            filas.getString("nombre"), filas.getLong("total_sesiones")));
                }
            }
            return resultado;
        }

        @Override
        public boolean desactivarPelicula(int id) throws SQLException {
            // Mismo patrón que la sección 6 (UPDATE condicionado)
            try (Connection con = abrir();
                 PreparedStatement st = con.prepareStatement(
                         "UPDATE pelicula SET activa = FALSE WHERE id = ? AND activa = TRUE")) {
                st.setInt(1, id);
                return st.executeUpdate() == 1;
            }
        }

        private Pelicula construir(ResultSet filas) throws SQLException {
            return new Pelicula(filas.getInt("id"), filas.getString("titulo"),
                    filas.getBigDecimal("precio"), filas.getInt("duracion"));
        }
    }

    // =================================================================================
    // 10 · CONSUMIDOR (parte A)                                                 [19]
    // -------------------------------------------------------------------------------
    // 10.1 · consumidor/pom.xml, dentro de <dependencies> (copiar líneas 7-9 del pom del componente):
    //
    //   <dependency>
    //     <groupId>es.curso.ad</groupId>
    //     <artifactId>componente-cine</artifactId>    <!-- CAMBIAR: artifactId del componente -->
    //     <version>1.0-SNAPSHOT</version>
    //   </dependency>
    //
    // 10.2 · consumidor/.../Main.java. Imports en el real:
    //   import es.curso.ad.componente.Pelicula;          // CAMBIAR: tus records
    //   import es.curso.ad.componente.RepositorioCine;   // CAMBIAR: tu interfaz
    //   import es.curso.ad.componente.RepositorioMysql;
    //   import java.math.BigDecimal;
    //   import java.sql.SQLException;
    //   import java.util.List;
    //
    // El cuerpo (en el Main real va dentro de: public static void main(String[] args) throws SQLException)
    // =================================================================================
    static void ejemploMainConsumidor() throws SQLException {
        // CAMBIAR: cine_demo -> base del examen
        String url = "jdbc:mysql://localhost:3307/cine_demo?connectionTimeZone=UTC";
        // CAMBIAR: RepositorioCine -> tu interfaz; RepositorioMysqlCine -> RepositorioMysql
        RepositorioCine repositorio = new RepositorioMysqlCine(url, "ad_user", "ad_pass");

        // "con X e Y devuelve N productos" -> imprime el size y la lista
        List<Pelicula> baratas = repositorio.peliculasBaratas(new BigDecimal("8.00"));
        System.out.println("Encontradas: " + baratas.size());
        for (Pelicula pelicula : baratas) {
            System.out.println(pelicula);
        }

        // "devuelve una lista vacía" -> se imprime []
        System.out.println("Sin resultados: " + repositorio.peliculasBaratas(new BigDecimal("0.01")));

        // listado de resúmenes
        for (ResumenSala resumen : repositorio.resumenSalas()) {
            System.out.println(resumen);
        }

        // boolean: primera vez true, segunda false, ID inexistente false
        System.out.println("Desactivar 1: " + repositorio.desactivarPelicula(1));
        System.out.println("Otra vez 1: " + repositorio.desactivarPelicula(1));
        System.out.println("ID 99999: " + repositorio.desactivarPelicula(99999));

        // "prueba un valor no válido" -> SIEMPRE dentro de try/catch para que siga el programa
        try {
            repositorio.peliculasBaratas(new BigDecimal("-3"));
        } catch (IllegalArgumentException e) {
            System.out.println("Rechazado: " + e.getMessage());
        }
    }

    // =================================================================================
    // 11 · MAIN DE COMPROBACIONES (parte B)                                     [20]
    // En el real: public static void main(String[] args) throws SQLException { ... }
    // =================================================================================
    static void ejemploMainParteB() throws SQLException {
        PeliculaDao dao = new PeliculaDao();       // CAMBIAR: tu DAO

        // --- "Crea, busca, modifica y borra un X temporal" ---
        int id = dao.crearPelicula("Temporal", new BigDecimal("6.50"), 90);
        System.out.println("Creada con ID " + id);
        System.out.println("Buscar: " + dao.buscarPelicula(id).orElse(null));
        System.out.println("Cambiar precio: " + dao.cambiarPrecio(id, new BigDecimal("7.00")));
        System.out.println("Tras cambiar: " + dao.buscarPelicula(id).orElse(null));
        System.out.println("Borrar: " + dao.borrarPelicula(id));
        System.out.println("Buscar borrada: " + dao.buscarPelicula(id).orElse(null)); // null

        // --- ID inexistente ---
        System.out.println("Cambiar 99999: " + dao.cambiarPrecio(99999, new BigDecimal("5")));

        // --- "MySQL debe rechazar el borrado si tiene referencias" ---
        try {
            dao.borrarPelicula(1);                 // CAMBIAR: un ID que tenga filas hijas
        } catch (SQLException e) {
            System.out.println("Borrado rechazado: " + e.getMessage());
        }

        // --- Validación ---
        try {
            dao.crearPelicula("", new BigDecimal("5"), 90);
        } catch (IllegalArgumentException e) {
            System.out.println("Rechazado: " + e.getMessage());
        }

        // --- Transacción correcta: imprimir ANTES y DESPUÉS ---
        System.out.println("Butacas antes: " + dao.consultarButacas(1).orElse(null));
        int entradaId = dao.venderEntradas(1, "Ana", 2);
        System.out.println("Entrada " + entradaId + " creada");
        System.out.println("Butacas después: " + dao.consultarButacas(1).orElse(null));

        // --- Transacción que debe hacer ROLLBACK: el valor no debe cambiar ---
        Optional<Integer> antes = dao.consultarButacas(1);
        try {
            dao.venderEntradas(1, "Ana", 100000);  // CAMBIAR: provoca el fallo que pide el enunciado
        } catch (SQLException e) {
            System.out.println("Fallo esperado: " + e.getMessage());
        }
        System.out.println("Igual que antes: " + antes.equals(dao.consultarButacas(1)));

        // --- Procedimiento: un ID con datos y uno inexistente ---
        System.out.println("Sesiones sala 1: " + dao.contarSesionesSala(1));
        System.out.println("Sesiones sala 99999: " + dao.contarSesionesSala(99999)); // 0
    }
}
