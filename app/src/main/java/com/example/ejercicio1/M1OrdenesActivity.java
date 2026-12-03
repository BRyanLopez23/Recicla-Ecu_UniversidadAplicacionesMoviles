package com.example.ejercicio1;

import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class M1OrdenesActivity extends AppCompatActivity {

    TextInputEditText txtIdCot, txtValRec, txtValUsr, txtValAcep, txtFecha, txtLat, txtLon, txtRef, txtBuscarId;
    Spinner spnHorario;
    CheckBox chkLimpio;
    Button btnGuardar, btnActualizar;
    TextView txtModoEdicion, txtDetalleConsulta;
    LinearLayout panelResultado;

    String usuarioActivo = "usuario1";
    int idOrdenConsultada = -1;
    int idOrdenEnEdicion = -1;
    String estadoOrdenConsultada = "";
    int idCotOrdenConsultada = -1;
    double valorAceptadoConsultado = 0.0;

    String[] horarios = {"08:00 - 12:00", "12:00 - 16:00", "16:00 - 20:00"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m1_ordenes);

        usuarioActivo = M1RecycleanBD.obtenerUsuarioActivo(this);

        txtIdCot = findViewById(R.id.m1OrdIdCotizacion);
        txtValRec = findViewById(R.id.m1OrdValorRecomendado);
        txtValUsr = findViewById(R.id.m1OrdValorUsuario);
        txtValAcep = findViewById(R.id.m1OrdValorAceptado);
        txtFecha = findViewById(R.id.m1OrdFecha);
        txtLat = findViewById(R.id.m1OrdLatitud);
        txtLon = findViewById(R.id.m1OrdLongitud);
        txtRef = findViewById(R.id.m1OrdReferencia);
        txtBuscarId = findViewById(R.id.m1OrdBuscarId);

        spnHorario = findViewById(R.id.m1OrdSpnHorario);
        chkLimpio = findViewById(R.id.m1OrdChkLimpio);
        btnGuardar = findViewById(R.id.m1OrdBtnGuardar);
        btnActualizar = findViewById(R.id.m1OrdBtnActualizar);
        txtModoEdicion = findViewById(R.id.m1OrdTxtModoEdicion);
        txtDetalleConsulta = findViewById(R.id.m1OrdTxtDetalleConsulta);
        panelResultado = findViewById(R.id.m1OrdPanelResultado);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, horarios
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnHorario.setAdapter(adapter);

        int idCotIntent = getIntent().getIntExtra("id_cotizacion", -1);
        double valRecIntent = getIntent().getDoubleExtra("valor_recomendado", -1.0);
        if (idCotIntent > 0) {
            txtIdCot.setText(String.valueOf(idCotIntent));
        }
        if (valRecIntent >= 0) {
            String valStr = String.format(Locale.US, "%.2f", valRecIntent);
            txtValRec.setText(valStr);
            txtValUsr.setText(valStr);
            txtValAcep.setText(valStr);
        }

        BottomNavigationView bottomNav = findViewById(R.id.m1BottomNav);
        M1HubActivity.configurarBarraInferior(this, bottomNav, R.id.m1_nav_ordenes);

        int idOrdenVer = getIntent().getIntExtra("ver_id_orden", -1);
        if (idOrdenVer > 0) {
            txtBuscarId.setText(String.valueOf(idOrdenVer));
            consultarOrden(null);
        }
    }

    // Esto lo investigue aparte para abrir el calendario y elegir la fecha sin permitir dias pasados
    public void abrirCalendario(View view) {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(
                this,
                (datePicker, year, month, day) -> {
                    String fechaElegida = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, day);
                    txtFecha.setText(fechaElegida);
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
        );
        picker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        picker.show();
    }

    public void ponerUbicacionDemo(View view) {
        txtLat.setText("-2.1894");
        txtLon.setText("-79.8891");
    }

    public void traerCotizacion(View view) {
        String idCotStr = obtenerTexto(txtIdCot);
        if (idCotStr.isEmpty()) {
            Toast.makeText(this, "Ingresa un ID de cotizacion", Toast.LENGTH_SHORT).show();
            return;
        }

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT valor_recomendado, material FROM m1_cotizacion WHERE id_cotizacion = ?",
                new String[]{idCotStr}
        );

        if (c != null && c.moveToFirst()) {
            double valor = c.getDouble(c.getColumnIndexOrThrow("valor_recomendado"));
            String material = c.getString(c.getColumnIndexOrThrow("material"));
            String valStr = String.format(Locale.US, "%.2f", valor);

            txtValRec.setText(valStr);
            if (obtenerTexto(txtValUsr).isEmpty()) txtValUsr.setText(valStr);
            if (obtenerTexto(txtValAcep).isEmpty()) txtValAcep.setText(valStr);

            Toast.makeText(this, "Cotizacion cargada: " + material, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "No existe esa cotizacion en la base", Toast.LENGTH_SHORT).show();
        }

        if (c != null) c.close();
        db.close();
    }

    public void guardarOrden(View view) {
        ContentValues cv = validarYConstruirValores();
        if (cv == null) return;

        cv.put("usuario", usuarioActivo);
        cv.put("estado", "Pendiente");

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getWritableDatabase();
        long idNuevo = db.insert("m1_orden", null, cv);
        db.close();

        if (idNuevo != -1) {
            Toast.makeText(this, "Orden #" + idNuevo + " guardada", Toast.LENGTH_LONG).show();
            txtBuscarId.setText(String.valueOf(idNuevo));
            limpiarFormulario();
        } else {
            Toast.makeText(this, "No se pudo guardar la orden", Toast.LENGTH_SHORT).show();
        }
    }

    public void actualizarOrden(View view) {
        if (idOrdenEnEdicion <= 0) {
            Toast.makeText(this, "Primero consulta y pulsa Editar en una orden", Toast.LENGTH_SHORT).show();
            return;
        }

        ContentValues cv = validarYConstruirValores();
        if (cv == null) return;

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getWritableDatabase();
        int filas = db.update("m1_orden", cv, "id_orden = ?", new String[]{String.valueOf(idOrdenEnEdicion)});
        db.close();

        if (filas > 0) {
            Toast.makeText(this, "Orden #" + idOrdenEnEdicion + " actualizada", Toast.LENGTH_SHORT).show();
            txtBuscarId.setText(String.valueOf(idOrdenEnEdicion));
            limpiarFormulario();
            consultarOrden(null);
        } else {
            Toast.makeText(this, "No se pudo actualizar la orden", Toast.LENGTH_SHORT).show();
        }
    }

    public void consultarOrden(View view) {
        String idStr = obtenerTexto(txtBuscarId);
        if (idStr.isEmpty()) {
            Toast.makeText(this, "Ingresa el ID de orden a consultar", Toast.LENGTH_SHORT).show();
            return;
        }

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id_orden, id_cotizacion, valor_recomendado, valor_usuario, valor_aceptado, " +
                "fecha, horario, latitud, longitud, referencia, material_limpio, estado " +
                "FROM m1_orden WHERE id_orden = ? AND usuario = ?",
                new String[]{idStr, usuarioActivo}
        );

        if (c != null && c.moveToFirst()) {
            idOrdenConsultada = c.getInt(c.getColumnIndexOrThrow("id_orden"));
            int idxCot = c.getColumnIndexOrThrow("id_cotizacion");
            idCotOrdenConsultada = c.isNull(idxCot) ? -1 : c.getInt(idxCot);
            double vRec = c.getDouble(c.getColumnIndexOrThrow("valor_recomendado"));
            double vUsr = c.getDouble(c.getColumnIndexOrThrow("valor_usuario"));
            valorAceptadoConsultado = c.getDouble(c.getColumnIndexOrThrow("valor_aceptado"));
            String fecha = c.getString(c.getColumnIndexOrThrow("fecha"));
            String horario = c.getString(c.getColumnIndexOrThrow("horario"));
            double lat = c.getDouble(c.getColumnIndexOrThrow("latitud"));
            double lon = c.getDouble(c.getColumnIndexOrThrow("longitud"));
            String ref = c.getString(c.getColumnIndexOrThrow("referencia"));
            estadoOrdenConsultada = c.getString(c.getColumnIndexOrThrow("estado"));

            String resumen = "Orden #" + idOrdenConsultada +
                    "\nEstado: " + estadoOrdenConsultada +
                    "\nCotizacion: " + (idCotOrdenConsultada > 0 ? "#" + idCotOrdenConsultada : "Sin cotizacion") +
                    String.format(Locale.US, "\nRec: $%.2f | Usuario: $%.2f | Aceptado: $%.2f", vRec, vUsr, valorAceptadoConsultado) +
                    "\nFecha: " + fecha + " (" + horario + ")" +
                    String.format(Locale.US, "\nUbicacion: %.4f, %.4f", lat, lon) +
                    "\nReferencia: " + ref;

            txtDetalleConsulta.setText(resumen);
            panelResultado.setVisibility(View.VISIBLE);
        } else {
            idOrdenConsultada = -1;
            panelResultado.setVisibility(View.GONE);
            Toast.makeText(this, "Orden no encontrada para tu usuario", Toast.LENGTH_SHORT).show();
        }

        if (c != null) c.close();
        db.close();
    }

    public void cargarParaEditar(View view) {
        if (idOrdenConsultada <= 0) return;

        if (!"Pendiente".equalsIgnoreCase(estadoOrdenConsultada)) {
            Toast.makeText(this, "Solo puedes editar ordenes en estado Pendiente", Toast.LENGTH_SHORT).show();
            return;
        }

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM m1_orden WHERE id_orden = ?", new String[]{String.valueOf(idOrdenConsultada)});

        if (c != null && c.moveToFirst()) {
            int idxCot = c.getColumnIndexOrThrow("id_cotizacion");
            txtIdCot.setText(c.isNull(idxCot) ? "" : String.valueOf(c.getInt(idxCot)));
            txtValRec.setText(String.format(Locale.US, "%.2f", c.getDouble(c.getColumnIndexOrThrow("valor_recomendado"))));
            txtValUsr.setText(String.format(Locale.US, "%.2f", c.getDouble(c.getColumnIndexOrThrow("valor_usuario"))));
            txtValAcep.setText(String.format(Locale.US, "%.2f", c.getDouble(c.getColumnIndexOrThrow("valor_aceptado"))));
            txtFecha.setText(c.getString(c.getColumnIndexOrThrow("fecha")));
            txtLat.setText(String.valueOf(c.getDouble(c.getColumnIndexOrThrow("latitud"))));
            txtLon.setText(String.valueOf(c.getDouble(c.getColumnIndexOrThrow("longitud"))));
            txtRef.setText(c.getString(c.getColumnIndexOrThrow("referencia")));
            chkLimpio.setChecked(c.getInt(c.getColumnIndexOrThrow("material_limpio")) == 1);

            String horario = c.getString(c.getColumnIndexOrThrow("horario"));
            for (int i = 0; i < horarios.length; i++) {
                if (horarios[i].equals(horario)) {
                    spnHorario.setSelection(i);
                    break;
                }
            }

            idOrdenEnEdicion = idOrdenConsultada;
            txtModoEdicion.setText("Modo: Editando Orden #" + idOrdenEnEdicion);
            btnActualizar.setEnabled(true);
            btnGuardar.setEnabled(false);
            Toast.makeText(this, "Datos cargados arriba para editar", Toast.LENGTH_SHORT).show();
        }
        if (c != null) c.close();
        db.close();
    }

    public void eliminarOrden(View view) {
        if (idOrdenConsultada <= 0) return;

        // Esto de AlertDialog lo investigue aparte para confirmar antes de borrar
        new AlertDialog.Builder(this)
                .setTitle("Eliminar orden")
                .setMessage("¿Seguro que deseas eliminar la Orden #" + idOrdenConsultada + "?")
                .setPositiveButton("Si, eliminar", (dialog, which) -> {
                    M1RecycleanBD bdHelper = new M1RecycleanBD(this);
                    SQLiteDatabase db = bdHelper.getWritableDatabase();
                    int borrados = db.delete("m1_orden", "id_orden = ?", new String[]{String.valueOf(idOrdenConsultada)});
                    db.close();

                    if (borrados > 0) {
                        Toast.makeText(this, "Orden #" + idOrdenConsultada + " eliminada", Toast.LENGTH_SHORT).show();
                        panelResultado.setVisibility(View.GONE);
                        if (idOrdenEnEdicion == idOrdenConsultada) {
                            limpiarFormulario();
                        }
                        idOrdenConsultada = -1;
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    public void simularOrdenCompletada(View view) {
        if (idOrdenConsultada <= 0) return;

        if ("Completada".equalsIgnoreCase(estadoOrdenConsultada)) {
            Toast.makeText(this, "Esta orden ya fue completada", Toast.LENGTH_SHORT).show();
            return;
        }

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        bdHelper.asegurarBilleteraUsuario(usuarioActivo);
        SQLiteDatabase db = bdHelper.getWritableDatabase();

        int puntosGanados = (int) Math.max(10, Math.round(valorAceptadoConsultado * 20));
        if (idCotOrdenConsultada > 0) {
            Cursor cCot = db.rawQuery(
                    "SELECT puntos_estimados FROM m1_cotizacion WHERE id_cotizacion = ?",
                    new String[]{String.valueOf(idCotOrdenConsultada)}
            );
            if (cCot != null && cCot.moveToFirst()) {
                puntosGanados = cCot.getInt(cCot.getColumnIndexOrThrow("puntos_estimados"));
            }
            if (cCot != null) cCot.close();
        }

        ContentValues cvOrden = new ContentValues();
        cvOrden.put("estado", "Completada");
        db.update("m1_orden", cvOrden, "id_orden = ?", new String[]{String.valueOf(idOrdenConsultada)});

        db.execSQL(
                "UPDATE m1_billetera SET saldo_actual = saldo_actual + ?, puntos = puntos + ? WHERE usuario = ?",
                new Object[]{valorAceptadoConsultado, puntosGanados, usuarioActivo}
        );

        String fechaHoy = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        ContentValues cvMov = new ContentValues();
        cvMov.put("usuario", usuarioActivo);
        cvMov.put("id_orden", idOrdenConsultada);
        cvMov.put("tipo", "INGRESO");
        cvMov.put("monto", valorAceptadoConsultado);
        cvMov.put("puntos", puntosGanados);
        cvMov.put("descripcion", "Retiro completado Orden #" + idOrdenConsultada);
        cvMov.put("fecha", fechaHoy);
        db.insert("m1_movimiento_wallet", null, cvMov);

        db.close();

        Toast.makeText(
                this,
                String.format(Locale.US, "Orden completada: +$%.2f y +%d pts acreditados", valorAceptadoConsultado, puntosGanados),
                Toast.LENGTH_LONG
        ).show();
        consultarOrden(null);
    }

    private ContentValues validarYConstruirValores() {
        String idCotStr = obtenerTexto(txtIdCot);
        String vRecStr = obtenerTexto(txtValRec);
        String vUsrStr = obtenerTexto(txtValUsr);
        String vAcepStr = obtenerTexto(txtValAcep);
        String fecha = obtenerTexto(txtFecha);
        String latStr = obtenerTexto(txtLat);
        String lonStr = obtenerTexto(txtLon);
        String ref = obtenerTexto(txtRef);

        if (vRecStr.isEmpty() || vUsrStr.isEmpty() || vAcepStr.isEmpty() || fecha.isEmpty() || latStr.isEmpty() || lonStr.isEmpty() || ref.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos obligatorios de la orden", Toast.LENGTH_SHORT).show();
            return null;
        }

        if (!chkLimpio.isChecked()) {
            Toast.makeText(this, "Debes confirmar que el material esta limpio y separado", Toast.LENGTH_SHORT).show();
            return null;
        }

        double vRec, vUsr, vAcep, lat, lon;
        try {
            vRec = Double.parseDouble(vRecStr);
            vUsr = Double.parseDouble(vUsrStr);
            vAcep = Double.parseDouble(vAcepStr);
            lat = Double.parseDouble(latStr);
            lon = Double.parseDouble(lonStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Revisa los valores numericos o coordenadas", Toast.LENGTH_SHORT).show();
            return null;
        }

        ContentValues cv = new ContentValues();
        if (idCotStr.isEmpty()) {
            cv.putNull("id_cotizacion");
        } else {
            M1RecycleanBD bdHelper = new M1RecycleanBD(this);
            SQLiteDatabase dbR = bdHelper.getReadableDatabase();
            Cursor c = dbR.rawQuery("SELECT id_cotizacion FROM m1_cotizacion WHERE id_cotizacion = ?", new String[]{idCotStr});
            boolean existe = (c != null && c.moveToFirst());
            if (c != null) c.close();
            dbR.close();

            if (!existe) {
                Toast.makeText(this, "El ID de cotizacion #" + idCotStr + " no existe", Toast.LENGTH_SHORT).show();
                return null;
            }
            cv.put("id_cotizacion", Integer.parseInt(idCotStr));
        }

        cv.put("valor_recomendado", vRec);
        cv.put("valor_usuario", vUsr);
        cv.put("valor_aceptado", vAcep);
        cv.put("fecha", fecha);
        cv.put("horario", spnHorario.getSelectedItem().toString());
        cv.put("latitud", lat);
        cv.put("longitud", lon);
        cv.put("referencia", ref);
        cv.put("material_limpio", chkLimpio.isChecked() ? 1 : 0);

        return cv;
    }

    private void limpiarFormulario() {
        idOrdenEnEdicion = -1;
        txtModoEdicion.setText("Modo: Nueva orden de retiro");
        btnGuardar.setEnabled(true);
        btnActualizar.setEnabled(false);

        txtIdCot.setText("");
        txtValRec.setText("");
        txtValUsr.setText("");
        txtValAcep.setText("");
        txtFecha.setText("");
        txtLat.setText("");
        txtLon.setText("");
        txtRef.setText("");
        chkLimpio.setChecked(false);
    }

    private String obtenerTexto(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
