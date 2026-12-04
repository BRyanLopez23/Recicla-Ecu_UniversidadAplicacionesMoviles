package com.example.ejercicio1;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Gestor de la base de datos SQLite para la aplicación Recicla-Ecu.
 * Administra 3 tablas relacionadas: usuarios (con control de roles),
 * puntos_reciclaje y recolecciones, incluyendo operaciones CRUD completas.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "recicla_ecu.db";
    public static final int DB_VERSION = 3;

    public static final String TABLA_USUARIOS = "usuarios";
    public static final String TABLA_PUNTOS = "puntos_reciclaje";
    public static final String TABLA_RECOLECCIONES = "recolecciones";

    private static final String CREATE_TABLE_USUARIOS =
            "CREATE TABLE " + TABLA_USUARIOS + " (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "cedula TEXT UNIQUE NOT NULL, " +
                    "usuario TEXT UNIQUE NOT NULL, " +
                    "clave TEXT NOT NULL, " +
                    "rol TEXT NOT NULL DEFAULT 'Usuario', " +
                    "nombres TEXT NOT NULL, " +
                    "apellidos TEXT NOT NULL, " +
                    "edad INTEGER, " +
                    "nacionalidad TEXT, " +
                    "genero TEXT, " +
                    "estado_civil TEXT, " +
                    "fecha_nacimiento TEXT, " +
                    "nivel_ingles REAL" +
                    ")";

    private static final String CREATE_TABLE_PUNTOS =
            "CREATE TABLE " + TABLA_PUNTOS + " (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "nombre TEXT NOT NULL, " +
                    "direccion TEXT NOT NULL, " +
                    "sector TEXT NOT NULL, " +
                    "tipo_material TEXT NOT NULL, " +
                    "horario TEXT, " +
                    "activo INTEGER DEFAULT 1" +
                    ")";

    private static final String CREATE_TABLE_RECOLECCIONES =
            "CREATE TABLE " + TABLA_RECOLECCIONES + " (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "usuario TEXT NOT NULL, " +
                    "punto_id INTEGER, " +
                    "punto_nombre TEXT NOT NULL, " +
                    "tipo_material TEXT NOT NULL, " +
                    "peso_kg REAL NOT NULL, " +
                    "estado_material TEXT NOT NULL, " +
                    "fecha TEXT NOT NULL, " +
                    "puntos_ganados INTEGER NOT NULL, " +
                    "FOREIGN KEY(punto_id) REFERENCES " + TABLA_PUNTOS + "(id) ON DELETE SET NULL" +
                    ")";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_USUARIOS);
        db.execSQL(CREATE_TABLE_PUNTOS);
        db.execSQL(CREATE_TABLE_RECOLECCIONES);


        // Usuario 1 (Administrador): Grupo02 / 1357
        ContentValues adminInicial = buildUsuarioValues(
                "0900000001", "Grupo02", "1357", "Administrador",
                "Grupo 02", "Recicla-Ecu", 22,
                "Ecuatoriana", "Otro", "Soltero/a", "01/01/2004", 4.0f
        );
        db.insert(TABLA_USUARIOS, null, adminInicial);

        // Usuario 2 (Usuario común de prueba): usuario1 / 1234
        ContentValues usuarioComun = buildUsuarioValues(
                "0900000002", "usuario1", "1234", "Usuario",
                "Juan", "Perez", 21,
                "Ecuatoriana", "Masculino", "Soltero/a", "15/05/2005", 3.0f
        );
        db.insert(TABLA_USUARIOS, null, usuarioComun);

        ContentValues rolRecicladorprueba = buildUsuarioValues(
                "0900000003", "Recolector01", "5678", "Recolector",
                "Recolector 01", "Recicla-Ecu", 25,
                "Ecuatoriana", "Hombre", "Soltero/a", "01/02/2003", 3.0f
        );

        db.insert(TABLA_USUARIOS, null, rolRecicladorprueba);

        // Puntos de reciclaje iniciales de ejemplo
        ContentValues punto1 = new ContentValues();
        punto1.put("nombre", "EcoPunto Parque Samanes");
        punto1.put("direccion", "Av. Francisco de Orellana");
        punto1.put("sector", "Norte (Samanes / Alborada / Sauces)");
        punto1.put("tipo_material", "Plástico (PET)");
        punto1.put("horario", "08:00 - 18:00");
        punto1.put("activo", 1);
        db.insert(TABLA_PUNTOS, null, punto1);

        ContentValues punto2 = new ContentValues();
        punto2.put("nombre", "Centro Verde Malecón 2000");
        punto2.put("direccion", "Malecón Simón Bolívar");
        punto2.put("sector", "Centro");
        punto2.put("tipo_material", "Papel y Cartón");
        punto2.put("horario", "09:00 - 17:00");
        punto2.put("activo", 1);
        db.insert(TABLA_PUNTOS, null, punto2);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLA_RECOLECCIONES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLA_PUNTOS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLA_USUARIOS);
        onCreate(db);
    }

    // =========================================================================
    // CRUD DE TABLA 1: USUARIOS
    // =========================================================================

    private ContentValues buildUsuarioValues(String cedula, String usuario, String clave, String rol,
                                             String nombres, String apellidos, int edad,
                                             String nacionalidad, String genero,
                                             String estadoCivil, String fechaNac, float nivelIngles) {
        ContentValues values = new ContentValues();
        if (cedula != null) {
            values.put("cedula", cedula);
        }
        values.put("usuario", usuario);
        values.put("clave", clave);
        values.put("rol", (rol == null || rol.trim().isEmpty()) ? "Usuario" : rol);
        values.put("nombres", nombres);
        values.put("apellidos", apellidos);
        values.put("edad", edad);
        values.put("nacionalidad", nacionalidad);
        values.put("genero", genero);
        values.put("estado_civil", estadoCivil);
        values.put("fecha_nacimiento", fechaNac);
        values.put("nivel_ingles", nivelIngles);
        return values;
    }

    public long insertarUsuario(String cedula, String usuario, String clave,
                                String nombres, String apellidos, int edad,
                                String nacionalidad, String genero,
                                String estadoCivil, String fechaNac, float nivelIngles,
                                String rol) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = buildUsuarioValues(cedula, usuario, clave, rol, nombres, apellidos,
                edad, nacionalidad, genero, estadoCivil, fechaNac, nivelIngles);
        return db.insert(TABLA_USUARIOS, null, values);
    }

    public boolean validarLogin(String usuarioOCedula, String clave) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT id FROM " + TABLA_USUARIOS +
                            " WHERE (usuario = ? OR cedula = ?) AND clave = ?",
                    new String[]{usuarioOCedula, usuarioOCedula, clave}
            );
            return cursor.moveToFirst();
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public String obtenerNombreUsuarioPorCredencial(String usuarioOCedula) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT usuario FROM " + TABLA_USUARIOS + " WHERE usuario = ? OR cedula = ?",
                    new String[]{usuarioOCedula, usuarioOCedula}
            );
            if (cursor.moveToFirst()) {
                return cursor.getString(0);
            }
            return usuarioOCedula;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public String obtenerRolPorCredencial(String usuarioOCedula) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT rol FROM " + TABLA_USUARIOS + " WHERE usuario = ? OR cedula = ?",
                    new String[]{usuarioOCedula, usuarioOCedula}
            );
            if (cursor.moveToFirst()) {
                String rol = cursor.getString(0);
                if (rol != null && !rol.trim().isEmpty()) {
                    return rol;
                }
            }
            return "Usuario";
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public Cursor buscarUsuarioPorCedula(String cedula) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLA_USUARIOS + " WHERE cedula = ?",
                new String[]{cedula}
        );
    }

    public Cursor obtenerTodosUsuarios() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLA_USUARIOS + " ORDER BY id ASC",
                null
        );
    }

    public int actualizarUsuario(String cedula, String usuario, String clave,
                                 String nombres, String apellidos, int edad,
                                 String nacionalidad, String genero,
                                 String estadoCivil, String fechaNac, float nivelIngles,
                                 String rol) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = buildUsuarioValues(null, usuario, clave, rol, nombres, apellidos,
                edad, nacionalidad, genero, estadoCivil, fechaNac, nivelIngles);
        return db.update(TABLA_USUARIOS, values, "cedula = ?", new String[]{cedula});
    }

    public int eliminarUsuario(String cedula) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLA_USUARIOS, "cedula = ?", new String[]{cedula});
    }

    // =========================================================================
    // CRUD DE TABLA 2: PUNTOS DE RECICLAJE
    // =========================================================================

    private ContentValues buildPuntoValues(String nombre, String direccion, String sector,
                                           String tipoMaterial, String horario, int activo) {
        ContentValues values = new ContentValues();
        values.put("nombre", nombre);
        values.put("direccion", direccion);
        values.put("sector", sector);
        values.put("tipo_material", tipoMaterial);
        values.put("horario", horario);
        values.put("activo", activo);
        return values;
    }

    public long insertarPunto(String nombre, String direccion, String sector,
                              String tipoMaterial, String horario, int activo) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = buildPuntoValues(nombre, direccion, sector, tipoMaterial, horario, activo);
        return db.insert(TABLA_PUNTOS, null, values);
    }

    public Cursor buscarPuntoPorId(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLA_PUNTOS + " WHERE id = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public Cursor obtenerTodosPuntos() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLA_PUNTOS + " ORDER BY id ASC",
                null
        );
    }


    public Cursor obtenerPuntosActivos() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLA_PUNTOS + " WHERE activo = 1 ORDER BY id ASC",
                null
        );
    }

    public int actualizarPunto(int id, String nombre, String direccion, String sector,
                               String tipoMaterial, String horario, int activo) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = buildPuntoValues(nombre, direccion, sector, tipoMaterial, horario, activo);
        return db.update(TABLA_PUNTOS, values, "id = ?", new String[]{String.valueOf(id)});
    }

    public int eliminarPunto(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLA_PUNTOS, "id = ?", new String[]{String.valueOf(id)});
    }

    // =========================================================================
    // CRUD DE TABLA 3: RECOLECCIONES
    // =========================================================================

    private ContentValues buildRecoleccionValues(String usuario, Integer puntoId, String puntoNombre,
                                                 String tipoMaterial, double pesoKg,
                                                 String estadoMaterial, String fecha, int puntosGanados) {
        ContentValues values = new ContentValues();
        if (usuario != null) {
            values.put("usuario", usuario);
        }
        if (puntoId != null && puntoId > 0) {
            values.put("punto_id", puntoId);
        } else {
            values.putNull("punto_id");
        }
        values.put("punto_nombre", puntoNombre);
        values.put("tipo_material", tipoMaterial);
        values.put("peso_kg", pesoKg);
        values.put("estado_material", estadoMaterial);
        values.put("fecha", fecha);
        values.put("puntos_ganados", puntosGanados);
        return values;
    }

    public long insertarRecoleccion(String usuario, Integer puntoId, String puntoNombre,
                                    String tipoMaterial, double pesoKg,
                                    String estadoMaterial, String fecha, int puntosGanados) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = buildRecoleccionValues(usuario, puntoId, puntoNombre,
                tipoMaterial, pesoKg, estadoMaterial, fecha, puntosGanados);
        return db.insert(TABLA_RECOLECCIONES, null, values);
    }

    public Cursor buscarRecoleccionPorId(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLA_RECOLECCIONES + " WHERE id = ?",
                new String[]{String.valueOf(id)}
        );
    }

    public Cursor obtenerTodasRecolecciones() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLA_RECOLECCIONES + " ORDER BY id DESC",
                null
        );
    }

    public int actualizarRecoleccion(int id, Integer puntoId, String puntoNombre,
                                     String tipoMaterial, double pesoKg,
                                     String estadoMaterial, String fecha, int puntosGanados) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = buildRecoleccionValues(null, puntoId, puntoNombre,
                tipoMaterial, pesoKg, estadoMaterial, fecha, puntosGanados);
        return db.update(TABLA_RECOLECCIONES, values, "id = ?", new String[]{String.valueOf(id)});
    }

    public int eliminarRecoleccion(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLA_RECOLECCIONES, "id = ?", new String[]{String.valueOf(id)});
    }

    // =========================================================================
    // RESUMEN PARA PANEL PRINCIPAL
    // =========================================================================

    public int contarRegistros(String tabla) {
        if (!TABLA_USUARIOS.equals(tabla)
                && !TABLA_PUNTOS.equals(tabla)
                && !TABLA_RECOLECCIONES.equals(tabla)) {
            return 0;
        }
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT COUNT(*) FROM " + tabla, null);
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 0;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public int obtenerTotalEcoPuntos() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT IFNULL(SUM(puntos_ganados), 0) FROM " + TABLA_RECOLECCIONES, null);
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 0;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }
}
