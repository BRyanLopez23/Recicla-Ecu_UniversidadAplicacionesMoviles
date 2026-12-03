package com.example.ejercicio1;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Base de datos propia del Modulo 1 para no tocar ni dañar el DatabaseHelper de Recicla-Ecu
public class M1RecycleanBD extends SQLiteOpenHelper {

    public static final String nameBD = "m1_recyclean.db";
    public static final int version = 1;

    // 1. Billetera ligada por el nombre de usuario de Recicla-Ecu
    private static final String tableBilletera =
            "CREATE TABLE IF NOT EXISTS m1_billetera(" +
            "usuario TEXT PRIMARY KEY, " +
            "saldo_actual REAL NOT NULL DEFAULT 0.0, " +
            "puntos INTEGER NOT NULL DEFAULT 0)";

    // 2. Cotizaciones guardadas (manuales o con foto IA)
    private static final String tableCotizacion =
            "CREATE TABLE IF NOT EXISTS m1_cotizacion(" +
            "id_cotizacion INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "usuario TEXT NOT NULL, " +
            "material TEXT NOT NULL, " +
            "cantidad REAL NOT NULL, " +
            "unidad TEXT NOT NULL, " +
            "factor_merma REAL NOT NULL, " +
            "img_uri TEXT, " +
            "resultado_trama TEXT NOT NULL, " +
            "valor_recomendado REAL NOT NULL, " +
            "puntos_estimados INTEGER NOT NULL, " +
            "fecha_cotizacion TEXT NOT NULL)";

    // 3. Ordenes de retiro ligadas a la cotizacion y al usuario
    private static final String tableOrden =
            "CREATE TABLE IF NOT EXISTS m1_orden(" +
            "id_orden INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "usuario TEXT NOT NULL, " +
            "id_cotizacion INTEGER, " +
            "valor_recomendado REAL NOT NULL, " +
            "valor_usuario REAL NOT NULL, " +
            "valor_aceptado REAL NOT NULL, " +
            "fecha TEXT NOT NULL, " +
            "horario TEXT NOT NULL, " +
            "latitud REAL NOT NULL, " +
            "longitud REAL NOT NULL, " +
            "referencia TEXT NOT NULL, " +
            "material_limpio INTEGER NOT NULL DEFAULT 1, " +
            "estado TEXT NOT NULL DEFAULT 'Pendiente', " +
            "FOREIGN KEY(id_cotizacion) REFERENCES m1_cotizacion(id_cotizacion))";

    // 4. Movimientos de saldo y puntos de la wallet
    private static final String tableMovimientoWallet =
            "CREATE TABLE IF NOT EXISTS m1_movimiento_wallet(" +
            "id_movimiento INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "usuario TEXT NOT NULL, " +
            "id_orden INTEGER, " +
            "tipo TEXT NOT NULL, " +
            "monto REAL NOT NULL DEFAULT 0.0, " +
            "puntos INTEGER NOT NULL DEFAULT 0, " +
            "descripcion TEXT NOT NULL, " +
            "fecha TEXT NOT NULL)";

    public M1RecycleanBD(Context context) {
        super(context, nameBD, null, version);
    }

    // Esto lo investigue aparte para que SQLite valide bien las llaves foraneas
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase sqBD) {
        sqBD.execSQL(tableBilletera);
        sqBD.execSQL(tableCotizacion);
        sqBD.execSQL(tableOrden);
        sqBD.execSQL(tableMovimientoWallet);
    }

    @Override
    public void onUpgrade(SQLiteDatabase sqLiteDatabase, int i, int i1) {
    }

    // Lee el usuario que inicio sesion usando exactamente las mismas claves que Recicla-Ecu
    public static String obtenerUsuarioActivo(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("datos_login", Context.MODE_PRIVATE);
        return prefs.getString("usuario_actual", prefs.getString("usuario", "usuario1"));
    }

    public static String obtenerRolActivo(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("datos_login", Context.MODE_PRIVATE);
        return prefs.getString("rol_actual", prefs.getString("rol", "Usuario"));
    }

    // Si un usuario entra desde Recicla-Ecu por primera vez, le creamos su billetera automaticamente
    public void asegurarBilleteraUsuario(String usuario) {
        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery(
                "SELECT usuario FROM m1_billetera WHERE usuario = ?",
                new String[]{usuario}
        );
        boolean existe = (c != null && c.moveToFirst());
        if (c != null) c.close();

        if (!existe) {
            ContentValues cvBil = new ContentValues();
            cvBil.put("usuario", usuario);
            cvBil.put("saldo_actual", 2.50);
            cvBil.put("puntos", 120);
            db.insert("m1_billetera", null, cvBil);

            String fechaHoy = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            ContentValues cvMov = new ContentValues();
            cvMov.put("usuario", usuario);
            cvMov.putNull("id_orden");
            cvMov.put("tipo", "INGRESO");
            cvMov.put("monto", 2.50);
            cvMov.put("puntos", 120);
            cvMov.put("descripcion", "Bono inicial de bienvenida por reciclaje");
            cvMov.put("fecha", fechaHoy);
            db.insert("m1_movimiento_wallet", null, cvMov);
        }
        db.close();
    }
}
