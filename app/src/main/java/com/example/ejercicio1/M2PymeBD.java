package com.example.ejercicio1;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Base de datos SQLite independiente del Módulo 2: PYME (Bryan López León).
 * Mantiene intactos DatabaseHelper.java y M1RecycleanBD.java para evitar conflictos entre ramas.
 */
public class M2PymeBD extends SQLiteOpenHelper {

    public static final String DB_NAME = "m2_pyme_reciclaecu.db";
    public static final int DB_VERSION = 4;

    public static final String TABLA_PERFIL = "m2_perfil_pyme";
    public static final String TABLA_PRECIOS = "m2_precios_materiales";
    public static final String TABLA_COTIZACION = "m2_cotizacion";
    public static final String TABLA_COTIZACION_DET = "m2_cotizacion_detalle";
    public static final String TABLA_ORDENES = "m2_orden_pyme";
    public static final String TABLA_CERTIFICADOS = "m2_certificado";
    public static final String TABLA_LIQUIDACIONES = "m2_liquidacion";

    public static class MaterialPrecio {
        public String codigo;
        public String nombre;
        public double precioKg;

        public MaterialPrecio(String codigo, String nombre, double precioKg) {
            this.codigo = codigo;
            this.nombre = nombre;
            this.precioKg = precioKg;
        }

        @Override
        public String toString() {
            return String.format(Locale.US, "%s ($%.2f/kg)", nombre, precioKg);
        }
    }

    public static class ItemCotizacion {
        public String materialCodigo;
        public String materialNombre;
        public double kilos;
        public double precioKg;
        public double subtotal;

        public ItemCotizacion(String materialCodigo, String materialNombre, double kilos, double precioKg) {
            this.materialCodigo = materialCodigo;
            this.materialNombre = materialNombre;
            this.kilos = kilos;
            this.precioKg = precioKg;
            this.subtotal = kilos * precioKg;
        }
    }

    public static class PerfilPyme {
        public String usuario;
        public String razonSocial;
        public String ruc;
        public String direccionBase;
        public String sector;
        public String telefono;
        public boolean verificada;
        public String estadoCuenta;
    }

    public static class CotizacionResumen {
        public int id;
        public String usuario;
        public double totalKg;
        public double totalEstimado;
        public String resumenMateriales;
        public String fecha;
        public boolean convertidaOrden;
    }

    public static class OrdenPyme {
        public int id;
        public String usuario;
        public Integer idCotizacion;
        public String tipoOrden;      // "Única" | "Recurrente"
        public String frecuencia;     // "Única" | "Semanal" | "Quincenal" | "Mensual"
        public String materialesDetalle;
        public double totalKg;
        public double valorEstimado;
        public String direccion;
        public String sector;
        public String fechaRetiro;
        public String horario;
        public String estado;         // "Pendiente" | "En curso" | "Pausada" | "Completada" | "Cancelada"
        public String fechaCreacion;
        public String recolectorAsignado;
        public String puntoRetiro;
        public String fechaConfirmacion;
    }

    public static class CertificadoPyme {
        public int id;
        public String codigo;
        public int idOrden;
        public String usuario;
        public String razonSocial;
        public String ruc;
        public String materialesDetalle;
        public double totalKg;
        public double co2EvitadoKg;
        public String fechaEmision;
        public String rutaArchivo;
    }

    public static class LiquidacionPyme {
        public int id;
        public String codigo;
        public int idOrden;
        public String usuario;
        public String detalleItems;
        public double totalKg;
        public double montoTotal;
        public String estadoPago; // "Pagada" | "Pendiente"
        public String fechaEmision;
        public String fechaPago;
    }

    public M2PymeBD(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLA_PERFIL + " (" +
                "usuario TEXT PRIMARY KEY, " +
                "razon_social TEXT NOT NULL, " +
                "ruc TEXT NOT NULL, " +
                "direccion_base TEXT NOT NULL, " +
                "sector TEXT NOT NULL, " +
                "telefono TEXT, " +
                "verificada INTEGER NOT NULL DEFAULT 1, " +
                "estado_cuenta TEXT NOT NULL DEFAULT 'Verificada')");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLA_PRECIOS + " (" +
                "codigo TEXT PRIMARY KEY, " +
                "nombre TEXT NOT NULL, " +
                "precio_kg REAL NOT NULL, " +
                "ultima_actualizacion TEXT NOT NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLA_COTIZACION + " (" +
                "id_cotizacion INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "usuario TEXT NOT NULL, " +
                "total_kg REAL NOT NULL, " +
                "total_estimado REAL NOT NULL, " +
                "resumen_materiales TEXT NOT NULL, " +
                "fecha TEXT NOT NULL, " +
                "convertida_orden INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLA_COTIZACION_DET + " (" +
                "id_detalle INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "id_cotizacion INTEGER NOT NULL, " +
                "material_codigo TEXT NOT NULL, " +
                "material_nombre TEXT NOT NULL, " +
                "kilos REAL NOT NULL, " +
                "precio_kg REAL NOT NULL, " +
                "subtotal REAL NOT NULL, " +
                "FOREIGN KEY(id_cotizacion) REFERENCES " + TABLA_COTIZACION + "(id_cotizacion) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLA_ORDENES + " (" +
                "id_orden INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "usuario TEXT NOT NULL, " +
                "id_cotizacion INTEGER, " +
                "id_punto_retiro INTEGER, " +
                "tipo_orden TEXT NOT NULL, " +
                "frecuencia TEXT NOT NULL, " +
                "materiales_detalle TEXT NOT NULL, " +
                "total_kg REAL NOT NULL, " +
                "valor_estimado REAL NOT NULL, " +
                "direccion TEXT NOT NULL, " +
                "sector TEXT NOT NULL, " +
                "fecha_retiro TEXT NOT NULL, " +
                "horario TEXT NOT NULL, " +
                "estado TEXT NOT NULL DEFAULT 'Pendiente', " +
                "fecha_creacion TEXT NOT NULL, " +
                "recolector_asignado TEXT, " +
                "punto_retiro TEXT, " +
                "fecha_confirmacion TEXT, " +
                "FOREIGN KEY(id_cotizacion) REFERENCES " + TABLA_COTIZACION + "(id_cotizacion) ON DELETE SET NULL)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLA_CERTIFICADOS + " (" +
                "id_certificado INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "codigo_certificado TEXT UNIQUE NOT NULL, " +
                "id_orden INTEGER NOT NULL, " +
                "usuario TEXT NOT NULL, " +
                "razon_social TEXT NOT NULL, " +
                "ruc TEXT NOT NULL, " +
                "materiales_detalle TEXT NOT NULL, " +
                "total_kg REAL NOT NULL, " +
                "co2_evitado_kg REAL NOT NULL, " +
                "fecha_emision TEXT NOT NULL, " +
                "ruta_archivo TEXT, " +
                "FOREIGN KEY(id_orden) REFERENCES " + TABLA_ORDENES + "(id_orden) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLA_LIQUIDACIONES + " (" +
                "id_liquidacion INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "codigo_liquidacion TEXT UNIQUE NOT NULL, " +
                "id_orden INTEGER NOT NULL, " +
                "usuario TEXT NOT NULL, " +
                "detalle_items TEXT NOT NULL, " +
                "total_kg REAL NOT NULL, " +
                "monto_total REAL NOT NULL, " +
                "estado_pago TEXT NOT NULL DEFAULT 'Pendiente', " +
                "fecha_emision TEXT NOT NULL, " +
                "fecha_pago TEXT, " +
                "FOREIGN KEY(id_orden) REFERENCES " + TABLA_ORDENES + "(id_orden) ON DELETE CASCADE)");

        insertarPreciosBase(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Conserva datos si no hay cambios destructivos en versión 1
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLA_ORDENES +
                    " ADD COLUMN recolector_asignado TEXT");
        }

        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLA_ORDENES +
                    " ADD COLUMN punto_retiro TEXT");

            db.execSQL("ALTER TABLE " + TABLA_ORDENES +
                    " ADD COLUMN fecha_confirmacion TEXT");
        }

        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + TABLA_ORDENES +
                    " ADD COLUMN punto_retiro_id INTEGER");
        }
    }

    private void insertarPreciosBase(SQLiteDatabase db) {
        String hoy = fechaActual();
        Object[][] base = {
                {"plastico_pet", "Plástico (PET)", 0.35},
                {"carton", "Cartón Industrial", 0.15},
                {"papel", "Papel de Oficina", 0.20},
                {"vidrio", "Vidrio", 0.10},
                {"cobre", "Cobre", 6.40},
                {"aluminio", "Aluminio / Latas", 1.25},
                {"acero_hierro", "Acero / Hierro", 0.21},
                {"mixto_raee", "Electrónicos / RAEE", 0.52}
        };
        for (Object[] fila : base) {
            ContentValues cv = new ContentValues();
            cv.put("codigo", (String) fila[0]);
            cv.put("nombre", (String) fila[1]);
            cv.put("precio_kg", (Double) fila[2]);
            cv.put("ultima_actualizacion", hoy);
            db.insertWithOnConflict(TABLA_PRECIOS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    public static String obtenerUsuarioActivo(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString("usuario_actual", prefs.getString("usuario", "Grupo02"));
    }

    public static String obtenerRolActivo(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString("rol_actual", prefs.getString("rol", MainActivity.ROL_USUARIO));
    }

    public static String fechaActual() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
    }

    public static String fechaHoraActual() {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());
    }

    public static String mesAnioActual() {
        return new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(new Date());
    }

    public static String mesAnioAnterior() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.MONTH, -1);
        return new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(cal.getTime());
    }

    /**
     * Inicializa el perfil verificado de PYME y datos demostrativos realistas la primera vez
     * que el usuario ingresa al Módulo 2.
     */
    public void asegurarDatosInicialesPyme(String usuario) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery("SELECT usuario FROM " + TABLA_PERFIL + " WHERE usuario = ?",
                new String[]{usuario});
        boolean existe = (c != null && c.moveToFirst());
        if (c != null) c.close();

        if (!existe) {
            String mesAnterior = mesAnioAnterior();
            String fechaMesAnterior = "18/" + mesAnterior;
            String fechaMesAnteriorCreacion = "15/" + mesAnterior;
            String fechaMesAnteriorPago = "19/" + mesAnterior;
            String fechaHoy = fechaActual();

            ContentValues perfil = new ContentValues();
            perfil.put("usuario", usuario);
            perfil.put("razon_social", "EcoIndustrias Guayas S.A.");
            perfil.put("ruc", "0992847561001");
            perfil.put("direccion_base", "Km 12.5 Vía a la Costa, Parque Industrial");
            perfil.put("sector", "Vía a la Costa");
            perfil.put("telefono", "0994512870");
            perfil.put("verificada", 1);
            perfil.put("estado_cuenta", "Verificada");
            db.insert(TABLA_PERFIL, null, perfil);

            // Orden 1: Completada (Única - mes anterior) -> con Certificado y Liquidación Pagada
            ContentValues o1 = new ContentValues();
            o1.put("usuario", usuario);
            o1.putNull("id_cotizacion");
            o1.put("tipo_orden", "Única");
            o1.put("frecuencia", "Única");
            o1.put("materiales_detalle", "Cartón Industrial: 120.0 kg ($0.15/kg = $18.00) | Plástico (PET): 60.0 kg ($0.35/kg = $21.00)");
            o1.put("total_kg", 180.0);
            o1.put("valor_estimado", 39.00);
            o1.put("direccion", "Km 12.5 Vía a la Costa, Bodega 4");
            o1.put("sector", "Vía a la Costa");
            o1.put("fecha_retiro", fechaMesAnterior);
            o1.put("horario", "08:00 - 12:00");
            o1.put("estado", "Completada");
            o1.put("fecha_creacion", fechaMesAnteriorCreacion);
            long idO1 = db.insert(TABLA_ORDENES, null, o1);

            if (idO1 > 0) {
                crearCertificadoInterno(db, (int) idO1, usuario, "EcoIndustrias Guayas S.A.",
                        "0992847561001", o1.getAsString("materiales_detalle"), 180.0, fechaMesAnterior);
                crearLiquidacionInterna(db, (int) idO1, usuario, o1.getAsString("materiales_detalle"),
                        180.0, 39.00, "Pagada", fechaMesAnterior, fechaMesAnteriorPago);
            }

            // Orden 2: Completada (Recurrente Quincenal - mes actual) -> con Certificado y Liquidación Pendiente
            ContentValues o2 = new ContentValues();
            o2.put("usuario", usuario);
            o2.putNull("id_cotizacion");
            o2.put("tipo_orden", "Recurrente");
            o2.put("frecuencia", "Quincenal");
            o2.put("materiales_detalle", "Aluminio / Latas: 30.0 kg ($1.25/kg = $37.50) | Papel de Oficina: 80.0 kg ($0.20/kg = $16.00)");
            o2.put("total_kg", 110.0);
            o2.put("valor_estimado", 53.50);
            o2.put("direccion", "Av. Juan Tanca Marengo Km 4.5");
            o2.put("sector", "Norte (Samanes / Alborada / Sauces)");
            o2.put("fecha_retiro", fechaHoy);
            o2.put("horario", "14:00 - 17:00");
            o2.put("estado", "Completada");
            o2.put("fecha_creacion", fechaHoy);
            long idO2 = db.insert(TABLA_ORDENES, null, o2);

            if (idO2 > 0) {
                crearCertificadoInterno(db, (int) idO2, usuario, "EcoIndustrias Guayas S.A.",
                        "0992847561001", o2.getAsString("materiales_detalle"), 110.0, fechaHoy);
                crearLiquidacionInterna(db, (int) idO2, usuario, o2.getAsString("materiales_detalle"),
                        110.0, 53.50, "Pendiente", fechaHoy, "");
            }

            // Orden 3: Recurrente Activa (Pendiente) para probar Pausar / Editar / Confirmar Retiro
            ContentValues o3 = new ContentValues();
            o3.put("usuario", usuario);
            o3.putNull("id_cotizacion");
            o3.put("tipo_orden", "Recurrente");
            o3.put("frecuencia", "Semanal");
            o3.put("materiales_detalle", "Plástico (PET): 95.0 kg ($0.35/kg = $33.25) | Cartón Industrial: 150.0 kg ($0.15/kg = $22.50)");
            o3.put("total_kg", 245.0);
            o3.put("valor_estimado", 55.75);
            o3.put("direccion", "Km 12.5 Vía a la Costa, Parque Industrial");
            o3.put("sector", "Vía a la Costa");
            o3.put("fecha_retiro", fechaHoy);
            o3.put("horario", "09:00 - 12:00");
            o3.put("estado", "Pendiente");
            o3.put("fecha_creacion", fechaHoy);
            db.insert(TABLA_ORDENES, null, o3);
        }
        db.close();
    }

    private void crearCertificadoInterno(SQLiteDatabase db, int idOrden, String usuario,
                                         String razonSocial, String ruc, String detalle,
                                         double totalKg, String fecha) {
        String codigo = String.format(Locale.US, "CERT-PYME-%04d", idOrden);
        ContentValues cv = new ContentValues();
        cv.put("codigo_certificado", codigo);
        cv.put("id_orden", idOrden);
        cv.put("usuario", usuario);
        cv.put("razon_social", razonSocial);
        cv.put("ruc", ruc);
        cv.put("materiales_detalle", detalle);
        cv.put("total_kg", totalKg);
        cv.put("co2_evitado_kg", totalKg * 1.85);
        cv.put("fecha_emision", fecha);
        cv.put("ruta_archivo", "");
        db.insertWithOnConflict(TABLA_CERTIFICADOS, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void crearLiquidacionInterna(SQLiteDatabase db, int idOrden, String usuario,
                                         String detalle, double totalKg, double montoTotal,
                                         String estadoPago, String fechaEmision, String fechaPago) {
        String codigo = String.format(Locale.US, "LIQ-PYME-%04d", idOrden);
        ContentValues cv = new ContentValues();
        cv.put("codigo_liquidacion", codigo);
        cv.put("id_orden", idOrden);
        cv.put("usuario", usuario);
        cv.put("detalle_items", detalle);
        cv.put("total_kg", totalKg);
        cv.put("monto_total", montoTotal);
        cv.put("estado_pago", estadoPago);
        cv.put("fecha_emision", fechaEmision);
        cv.put("fecha_pago", fechaPago);
        db.insertWithOnConflict(TABLA_LIQUIDACIONES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    // ==================== PERFIL PYME ====================

    public PerfilPyme obtenerPerfil(String usuario) {
        SQLiteDatabase db = getReadableDatabase();
        PerfilPyme p = new PerfilPyme();
        p.usuario = usuario;
        p.razonSocial = "PYME Verificada";
        p.ruc = "0990000000001";
        p.direccionBase = "Guayaquil";
        p.sector = "Centro";
        p.telefono = "";
        p.verificada = true;
        p.estadoCuenta = "Verificada";

        Cursor c = db.rawQuery("SELECT * FROM " + TABLA_PERFIL + " WHERE usuario = ?",
                new String[]{usuario});
        if (c != null && c.moveToFirst()) {
            p.razonSocial = c.getString(c.getColumnIndexOrThrow("razon_social"));
            p.ruc = c.getString(c.getColumnIndexOrThrow("ruc"));
            p.direccionBase = c.getString(c.getColumnIndexOrThrow("direccion_base"));
            p.sector = c.getString(c.getColumnIndexOrThrow("sector"));
            p.telefono = c.getString(c.getColumnIndexOrThrow("telefono"));
            p.verificada = c.getInt(c.getColumnIndexOrThrow("verificada")) == 1;
            p.estadoCuenta = c.getString(c.getColumnIndexOrThrow("estado_cuenta"));
        }
        if (c != null) c.close();
        db.close();
        return p;
    }

    public int actualizarPerfil(String usuario, String razonSocial, String ruc,
                                String direccion, String sector, String telefono) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("razon_social", razonSocial);
        cv.put("ruc", ruc);
        cv.put("direccion_base", direccion);
        cv.put("sector", sector);
        cv.put("telefono", telefono);
        int filas = db.update(TABLA_PERFIL, cv, "usuario = ?", new String[]{usuario});
        db.close();
        return filas;
    }

    // ==================== TABLA DE PRECIOS ====================

    public List<MaterialPrecio> obtenerPreciosMateriales() {
        List<MaterialPrecio> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT codigo, nombre, precio_kg FROM " + TABLA_PRECIOS + " ORDER BY nombre ASC", null);
        if (c != null) {
            while (c.moveToNext()) {
                lista.add(new MaterialPrecio(
                        c.getString(0),
                        c.getString(1),
                        c.getDouble(2)
                ));
            }
            c.close();
        }
        db.close();
        return lista;
    }

    // ==================== COTIZADOR MULTIMATERIAL ====================

    public long guardarCotizacion(String usuario, List<ItemCotizacion> items) {
        double totalKg = 0.0;
        double totalEstimado = 0.0;
        StringBuilder resumen = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            ItemCotizacion it = items.get(i);
            totalKg += it.kilos;
            totalEstimado += it.subtotal;
            if (i > 0) resumen.append(" | ");
            resumen.append(String.format(Locale.US, "%s: %.1f kg ($%.2f/kg = $%.2f)",
                    it.materialNombre, it.kilos, it.precioKg, it.subtotal));
        }

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("usuario", usuario);
        cv.put("total_kg", totalKg);
        cv.put("total_estimado", totalEstimado);
        cv.put("resumen_materiales", resumen.toString());
        cv.put("fecha", fechaHoraActual());
        cv.put("convertida_orden", 0);
        long idCot = db.insert(TABLA_COTIZACION, null, cv);

        if (idCot > 0) {
            for (ItemCotizacion it : items) {
                ContentValues det = new ContentValues();
                det.put("id_cotizacion", idCot);
                det.put("material_codigo", it.materialCodigo);
                det.put("material_nombre", it.materialNombre);
                det.put("kilos", it.kilos);
                det.put("precio_kg", it.precioKg);
                det.put("subtotal", it.subtotal);
                db.insert(TABLA_COTIZACION_DET, null, det);
            }
        }
        db.close();
        return idCot;
    }

    public List<CotizacionResumen> obtenerCotizaciones(String usuario) {
        List<CotizacionResumen> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id_cotizacion, usuario, total_kg, total_estimado, resumen_materiales, fecha, convertida_orden " +
                        "FROM " + TABLA_COTIZACION + " WHERE usuario = ? ORDER BY id_cotizacion DESC",
                new String[]{usuario}
        );
        if (c != null) {
            while (c.moveToNext()) {
                CotizacionResumen r = new CotizacionResumen();
                r.id = c.getInt(0);
                r.usuario = c.getString(1);
                r.totalKg = c.getDouble(2);
                r.totalEstimado = c.getDouble(3);
                r.resumenMateriales = c.getString(4);
                r.fecha = c.getString(5);
                r.convertidaOrden = c.getInt(6) == 1;
                lista.add(r);
            }
            c.close();
        }
        db.close();
        return lista;
    }

    public int eliminarCotizacion(int idCotizacion) {
        SQLiteDatabase db = getWritableDatabase();
        int filas = db.delete(TABLA_COTIZACION, "id_cotizacion = ?",
                new String[]{String.valueOf(idCotizacion)});
        db.close();
        return filas;
    }

    // ==================== ÓRDENES DE RETIRO (ÚNICAS Y RECURRENTES) ====================

    public long insertarOrden(String usuario, Integer idCotizacion, String tipoOrden, String frecuencia,
                              String materialesDetalle, double totalKg, double valorEstimado,
                              String direccion, String sector, String fechaRetiro, String horario) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("usuario", usuario);
        if (idCotizacion != null && idCotizacion > 0) {
            cv.put("id_cotizacion", idCotizacion);
        } else {
            cv.putNull("id_cotizacion");
        }
        cv.put("tipo_orden", tipoOrden);
        cv.put("frecuencia", frecuencia);
        cv.put("materiales_detalle", materialesDetalle);
        cv.put("total_kg", totalKg);
        cv.put("valor_estimado", valorEstimado);
        cv.put("direccion", direccion);
        cv.put("sector", sector);
        cv.put("fecha_retiro", fechaRetiro);
        cv.put("horario", horario);
        cv.put("estado", "Pendiente");
        cv.put("fecha_creacion", fechaActual());

        long idOrden = db.insert(TABLA_ORDENES, null, cv);

        if (idOrden > 0 && idCotizacion != null && idCotizacion > 0) {
            ContentValues upd = new ContentValues();
            upd.put("convertida_orden", 1);
            db.update(TABLA_COTIZACION, upd, "id_cotizacion = ?",
                    new String[]{String.valueOf(idCotizacion)});
        }
        db.close();
        return idOrden;
    }

    public int actualizarOrden(int idOrden, String tipoOrden, String frecuencia,
                               String materialesDetalle, double totalKg, double valorEstimado,
                               String direccion, String sector, String fechaRetiro, String horario) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("tipo_orden", tipoOrden);
        cv.put("frecuencia", frecuencia);
        cv.put("materiales_detalle", materialesDetalle);
        cv.put("total_kg", totalKg);
        cv.put("valor_estimado", valorEstimado);
        cv.put("direccion", direccion);
        cv.put("sector", sector);
        cv.put("fecha_retiro", fechaRetiro);
        cv.put("horario", horario);
        int filas = db.update(TABLA_ORDENES, cv, "id_orden = ?", new String[]{String.valueOf(idOrden)});
        db.close();
        return filas;
    }

    public int cambiarEstadoOrden(int idOrden, String nuevoEstado) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("estado", nuevoEstado);
        int filas = db.update(TABLA_ORDENES, cv, "id_orden = ?", new String[]{String.valueOf(idOrden)});
        db.close();
        return filas;
    }

    public int cambiarEstadoOrdenRecolector(
            int idOrden, String recolector, String nuevoEstado) {

        if (!nuevoEstado.equals("En curso") &&
                !nuevoEstado.equals("En proceso de recolección")) {
            return 0;
        }

        SQLiteDatabase db = getWritableDatabase();

        ContentValues cv = new ContentValues();
        cv.put("estado", nuevoEstado);

        int filas = db.update(
                TABLA_ORDENES,
                cv,
                "id_orden = ? AND recolector_asignado = ? " +
                        "AND estado IN ('En curso', 'En proceso de recolección')",
                new String[]{
                        String.valueOf(idOrden),
                        recolector
                }
        );

        db.close();
        return filas;
    }

    /**
     * Marca una orden como Completada (flujo que en producción confirma el Módulo Recolectores)
     * y genera automáticamente el Certificado de Reciclaje y la Liquidación de pago.
     */

    public boolean confirmarRetiro(
            int idOrden, String recolector,int idPunto, String puntoRetiro) {

        if (puntoRetiro == null || puntoRetiro.trim().isEmpty()) {
            return false;
        }

        OrdenPyme orden = obtenerOrdenPorId(idOrden);

        if (orden == null) {
            return false;
        }

        PerfilPyme perfil = obtenerPerfil(orden.usuario);

        if (perfil == null) {
            return false;
        }

        SQLiteDatabase db = getWritableDatabase();

        db.beginTransaction();

        try {
            String hoy = fechaActual();

            ContentValues cv = new ContentValues();
            cv.put("estado", "Completada");
            cv.put("id_punto_retiro", idPunto);
            cv.put("punto_retiro", puntoRetiro.trim());
            cv.put("fecha_confirmacion", hoy);

            int filas = db.update(
                    TABLA_ORDENES,
                    cv,
                    "id_orden = ? AND recolector_asignado = ? " +
                            "AND estado IN ('En curso', 'En proceso de recolección')",
                    new String[]{
                            String.valueOf(idOrden),
                            recolector
                    }
            );

            if (filas != 1) {
                return false;
            }

            crearCertificadoInterno(
                    db, idOrden, orden.usuario,
                    perfil.razonSocial, perfil.ruc,
                    orden.materialesDetalle, orden.totalKg, hoy
            );

            crearLiquidacionInterna(
                    db, idOrden, orden.usuario,
                    orden.materialesDetalle, orden.totalKg,
                    orden.valorEstimado, "Pendiente", hoy, ""
            );

            db.setTransactionSuccessful();
            return true;

        } finally {
            db.endTransaction();
            db.close();
        }
    }
    public boolean completarOrdenYGenerarDocumentos(int idOrden) {
        OrdenPyme orden = obtenerOrdenPorId(idOrden);
        if (orden == null) return false;

        PerfilPyme perfil = obtenerPerfil(orden.usuario);
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("estado", "Completada");
        int filas = db.update(TABLA_ORDENES, cv, "id_orden = ?", new String[]{String.valueOf(idOrden)});

        if (filas > 0) {
            String hoy = fechaActual();
            crearCertificadoInterno(db, idOrden, orden.usuario, perfil.razonSocial, perfil.ruc,
                    orden.materialesDetalle, orden.totalKg, hoy);
            crearLiquidacionInterna(db, idOrden, orden.usuario, orden.materialesDetalle,
                    orden.totalKg, orden.valorEstimado, "Pendiente", hoy, "");
        }
        db.close();
        return filas > 0;
    }

    public int eliminarOrden(int idOrden) {
        SQLiteDatabase db = getWritableDatabase();
        int filas = db.delete(TABLA_ORDENES, "id_orden = ?", new String[]{String.valueOf(idOrden)});
        db.close();
        return filas;
    }

    public OrdenPyme obtenerOrdenPorId(int idOrden) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM " + TABLA_ORDENES + " WHERE id_orden = ?",
                new String[]{String.valueOf(idOrden)});
        OrdenPyme o = null;
        if (c != null && c.moveToFirst()) {
            o = cursorAOrden(c);
        }
        if (c != null) c.close();
        db.close();
        return o;
    }

    /**
     * Parte asignada para que funcione Ordenes activas de los recolectores
     */
    public List<OrdenPyme> obtenerOrdenes(String usuario, String filtroEstado) {
        List<OrdenPyme> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (filtroEstado == null || filtroEstado.isEmpty() || "Todas".equals(filtroEstado)) {
            c = db.rawQuery("SELECT * FROM " + TABLA_ORDENES + " WHERE usuario = ? ORDER BY id_orden DESC",
                    new String[]{usuario});
        } else {
            c = db.rawQuery("SELECT * FROM " + TABLA_ORDENES + " WHERE usuario = ? AND estado = ? ORDER BY id_orden DESC",
                    new String[]{usuario, filtroEstado});
        }
        if (c != null) {
            while (c.moveToNext()) {
                lista.add(cursorAOrden(c));
            }
            c.close();
        }
        db.close();
        return lista;
    }

    /**
     * Parte asignada para que funcione Ordenes activas de los recolectores
     */
    public List<OrdenPyme> obtenerOrdenesDisponibles() {

        List<OrdenPyme> lista = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLA_ORDENES +
                        " WHERE estado = 'Pendiente' " +
                        "AND recolector_asignado IS NULL " +
                        "ORDER BY id_orden DESC",
                null
        );

        if (c != null) {
            while (c.moveToNext()) {
                lista.add(cursorAOrden(c));
            }
            c.close();
        }

        db.close();

        return lista;
    }

    public List<OrdenPyme> obtenerRetirosRecolector(String recolector) {

        List<OrdenPyme> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLA_ORDENES +
                        " WHERE recolector_asignado = ?" +
                        " AND estado IN ('En curso', 'En proceso de recolección')" +
                        " ORDER BY fecha_retiro ASC",
                new String[]{recolector}
        );

        try {
            while (c.moveToNext()) {
                lista.add(cursorAOrden(c));
            }
        } finally {
            c.close();
            db.close();
        }

        return lista;
    }

    public int asignarOrdenARecolector(int idOrden, String recolector) {

        SQLiteDatabase db = getWritableDatabase();

        ContentValues cv = new ContentValues();

        cv.put("estado", "En curso");
        cv.put("recolector_asignado", recolector);

        int filas = db.update(
                TABLA_ORDENES,
                cv,
                "id_orden = ? AND estado = 'Pendiente' " +
                        "AND recolector_asignado IS NULL",
                new String[]{String.valueOf(idOrden)}
        );

        db.close();

        return filas;
    }
    private OrdenPyme cursorAOrden(Cursor c) {
        OrdenPyme o = new OrdenPyme();
        o.id = c.getInt(c.getColumnIndexOrThrow("id_orden"));
        o.usuario = c.getString(c.getColumnIndexOrThrow("usuario"));
        int idxCot = c.getColumnIndexOrThrow("id_cotizacion");
        o.idCotizacion = c.isNull(idxCot) ? null : c.getInt(idxCot);
        o.tipoOrden = c.getString(c.getColumnIndexOrThrow("tipo_orden"));
        o.frecuencia = c.getString(c.getColumnIndexOrThrow("frecuencia"));
        o.materialesDetalle = c.getString(c.getColumnIndexOrThrow("materiales_detalle"));
        o.totalKg = c.getDouble(c.getColumnIndexOrThrow("total_kg"));
        o.valorEstimado = c.getDouble(c.getColumnIndexOrThrow("valor_estimado"));
        o.direccion = c.getString(c.getColumnIndexOrThrow("direccion"));
        o.sector = c.getString(c.getColumnIndexOrThrow("sector"));
        o.fechaRetiro = c.getString(c.getColumnIndexOrThrow("fecha_retiro"));
        o.horario = c.getString(c.getColumnIndexOrThrow("horario"));
        o.estado = c.getString(c.getColumnIndexOrThrow("estado"));
        o.fechaCreacion = c.getString(c.getColumnIndexOrThrow("fecha_creacion"));
        o.recolectorAsignado = c.getString(c.getColumnIndexOrThrow("recolector_asignado"));
        o.puntoRetiro = c.getString(c.getColumnIndexOrThrow("punto_retiro"));
        o.fechaConfirmacion = c.getString(c.getColumnIndexOrThrow("fecha_confirmacion"));
        return o;
    }

    // ==================== ESTADÍSTICAS E INFORMACIÓN DE RECICLAJE ====================

    public Map<String, Double> obtenerKilosPorMaterial(String usuario, String filtroMesAnio) {
        Map<String, Double> mapa = new LinkedHashMap<>();
        List<OrdenPyme> completadas = obtenerOrdenes(usuario, "Completada");
        for (OrdenPyme o : completadas) {
            if (filtroMesAnio != null && !filtroMesAnio.isEmpty() && !o.fechaRetiro.endsWith(filtroMesAnio)) {
                continue;
            }
            String[] partes = o.materialesDetalle.split("\\|");
            boolean algunoParseado = false;
            for (String p : partes) {
                String limpio = p.trim();
                int idxDosPuntos = limpio.indexOf(':');
                int idxKg = limpio.toLowerCase(Locale.ROOT).indexOf("kg");
                if (idxDosPuntos > 0 && idxKg > idxDosPuntos) {
                    String mat = limpio.substring(0, idxDosPuntos).trim();
                    String numStr = limpio.substring(idxDosPuntos + 1, idxKg).trim().replace(",", ".");
                    try {
                        double kg = Double.parseDouble(numStr);
                        Double previo = mapa.get(mat);
                        mapa.put(mat, (previo == null ? 0.0 : previo) + kg);
                        algunoParseado = true;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            if (!algunoParseado) {
                Double previo = mapa.get("Materiales Mixtos");
                mapa.put("Materiales Mixtos", (previo == null ? 0.0 : previo) + o.totalKg);
            }
        }
        return mapa;
    }

    // ==================== CERTIFICADOS ====================

    public List<CertificadoPyme> obtenerCertificados(String usuario) {
        List<CertificadoPyme> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLA_CERTIFICADOS + " WHERE usuario = ? ORDER BY id_certificado DESC",
                new String[]{usuario}
        );
        if (c != null) {
            while (c.moveToNext()) {
                CertificadoPyme cert = new CertificadoPyme();
                cert.id = c.getInt(c.getColumnIndexOrThrow("id_certificado"));
                cert.codigo = c.getString(c.getColumnIndexOrThrow("codigo_certificado"));
                cert.idOrden = c.getInt(c.getColumnIndexOrThrow("id_orden"));
                cert.usuario = c.getString(c.getColumnIndexOrThrow("usuario"));
                cert.razonSocial = c.getString(c.getColumnIndexOrThrow("razon_social"));
                cert.ruc = c.getString(c.getColumnIndexOrThrow("ruc"));
                cert.materialesDetalle = c.getString(c.getColumnIndexOrThrow("materiales_detalle"));
                cert.totalKg = c.getDouble(c.getColumnIndexOrThrow("total_kg"));
                cert.co2EvitadoKg = c.getDouble(c.getColumnIndexOrThrow("co2_evitado_kg"));
                cert.fechaEmision = c.getString(c.getColumnIndexOrThrow("fecha_emision"));
                cert.rutaArchivo = c.getString(c.getColumnIndexOrThrow("ruta_archivo"));
                lista.add(cert);
            }
            c.close();
        }
        db.close();
        return lista;
    }

    public void actualizarRutaCertificado(int idCertificado, String ruta) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("ruta_archivo", ruta);
        db.update(TABLA_CERTIFICADOS, cv, "id_certificado = ?", new String[]{String.valueOf(idCertificado)});
        db.close();
    }

    // ==================== LIQUIDACIONES ====================

    public List<LiquidacionPyme> obtenerLiquidaciones(String usuario, String filtroEstado) {
        List<LiquidacionPyme> lista = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (filtroEstado == null || filtroEstado.isEmpty() || "Todas".equals(filtroEstado)) {
            c = db.rawQuery("SELECT * FROM " + TABLA_LIQUIDACIONES + " WHERE usuario = ? ORDER BY id_liquidacion DESC",
                    new String[]{usuario});
        } else {
            c = db.rawQuery("SELECT * FROM " + TABLA_LIQUIDACIONES + " WHERE usuario = ? AND estado_pago = ? ORDER BY id_liquidacion DESC",
                    new String[]{usuario, filtroEstado});
        }
        if (c != null) {
            while (c.moveToNext()) {
                LiquidacionPyme liq = new LiquidacionPyme();
                liq.id = c.getInt(c.getColumnIndexOrThrow("id_liquidacion"));
                liq.codigo = c.getString(c.getColumnIndexOrThrow("codigo_liquidacion"));
                liq.idOrden = c.getInt(c.getColumnIndexOrThrow("id_orden"));
                liq.usuario = c.getString(c.getColumnIndexOrThrow("usuario"));
                liq.detalleItems = c.getString(c.getColumnIndexOrThrow("detalle_items"));
                liq.totalKg = c.getDouble(c.getColumnIndexOrThrow("total_kg"));
                liq.montoTotal = c.getDouble(c.getColumnIndexOrThrow("monto_total"));
                liq.estadoPago = c.getString(c.getColumnIndexOrThrow("estado_pago"));
                liq.fechaEmision = c.getString(c.getColumnIndexOrThrow("fecha_emision"));
                liq.fechaPago = c.getString(c.getColumnIndexOrThrow("fecha_pago"));
                lista.add(liq);
            }
            c.close();
        }
        db.close();
        return lista;
    }

    public int marcarLiquidacionPagada(int idLiquidacion) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("estado_pago", "Pagada");
        cv.put("fecha_pago", fechaActual());
        int filas = db.update(TABLA_LIQUIDACIONES, cv, "id_liquidacion = ?",
                new String[]{String.valueOf(idLiquidacion)});
        db.close();
        return filas;
    }

    // ==================== CONTADORES PARA HUB ====================

    public double[] obtenerResumenHub(String usuario) {
        // [0] ordenesActivas, [1] kilosCompletados, [2] totalLiquidado, [3] totalCertificados, [4] totalCotizaciones
        double[] res = new double[5];
        SQLiteDatabase db = getReadableDatabase();

        Cursor c1 = db.rawQuery("SELECT COUNT(*) FROM " + TABLA_ORDENES +
                " WHERE usuario = ? AND estado IN ('Pendiente','En curso')", new String[]{usuario});
        if (c1 != null && c1.moveToFirst()) res[0] = c1.getInt(0);
        if (c1 != null) c1.close();

        Cursor c2 = db.rawQuery("SELECT IFNULL(SUM(total_kg),0) FROM " + TABLA_ORDENES +
                " WHERE usuario = ? AND estado = 'Completada'", new String[]{usuario});
        if (c2 != null && c2.moveToFirst()) res[1] = c2.getDouble(0);
        if (c2 != null) c2.close();

        Cursor c3 = db.rawQuery("SELECT IFNULL(SUM(monto_total),0) FROM " + TABLA_LIQUIDACIONES +
                " WHERE usuario = ?", new String[]{usuario});
        if (c3 != null && c3.moveToFirst()) res[2] = c3.getDouble(0);
        if (c3 != null) c3.close();

        Cursor c4 = db.rawQuery("SELECT COUNT(*) FROM " + TABLA_CERTIFICADOS +
                " WHERE usuario = ?", new String[]{usuario});
        if (c4 != null && c4.moveToFirst()) res[3] = c4.getInt(0);
        if (c4 != null) c4.close();

        Cursor c5 = db.rawQuery("SELECT COUNT(*) FROM " + TABLA_COTIZACION +
                " WHERE usuario = ?", new String[]{usuario});
        if (c5 != null && c5.moveToFirst()) res[4] = c5.getInt(0);
        if (c5 != null) c5.close();

        db.close();
        return res;
    }
}
