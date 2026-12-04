package com.example.ejercicio1;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class M3RetiroCursoActivity extends AppCompatActivity {

    private TextView tvCantidadRetiros;
    private LinearLayout contenedorRetiros;
    private Button btnVolver;

    private M2PymeBD bd;
    private DatabaseHelper dbHelper;

    private String usuarioRecolector;

    private ArrayList<Integer> idsPuntos = new ArrayList<>();
    private ArrayList<String> nombresPuntos = new ArrayList<>();
    private ArrayList<String> opcionesPuntos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m3_retiros_curso);

        // Referencias del diseño
        btnVolver = findViewById(R.id.btnVolver);
        tvCantidadRetiros = findViewById(R.id.tvCantidadRetiros);
        contenedorRetiros = findViewById(R.id.contenedorRetiros);

        // Bases de datos
        bd = new M2PymeBD(this);
        dbHelper = new DatabaseHelper(this);

        // Identificar al recolector que inició sesión
        SharedPreferences prefs = getSharedPreferences(
                MainActivity.PREFS_NAME, MODE_PRIVATE);

        usuarioRecolector = prefs.getString(
                "credencial_actual",
                prefs.getString("usuario_actual", "Recolector")
        );

        btnVolver.setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarRetirosEnCurso();
    }

    // Consultar las órdenes asignadas al recolector
    private void cargarRetirosEnCurso() {

        contenedorRetiros.removeAllViews();

        List<M2PymeBD.OrdenPyme> lista =
                bd.obtenerRetirosRecolector(usuarioRecolector);

        tvCantidadRetiros.setText(
                "Retiros asignados: " + lista.size());

        if (lista.isEmpty()) {
            TextView mensaje = crearTexto(
                    "No tienes retiros en curso actualmente.",
                    16, Color.GRAY);

            mensaje.setPadding(12, 30, 12, 30);
            contenedorRetiros.addView(mensaje);
            return;
        }

        for (M2PymeBD.OrdenPyme orden : lista) {
            crearTarjetaRetiro(orden);
        }
    }

    // Crear una tarjeta para cada orden
    private void crearTarjetaRetiro(M2PymeBD.OrdenPyme orden) {

        LinearLayout tarjeta = new LinearLayout(this);
        tarjeta.setOrientation(LinearLayout.VERTICAL);
        tarjeta.setPadding(dp(16), dp(14), dp(16), dp(14));

        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(Color.WHITE);
        fondo.setCornerRadius(dp(12));
        fondo.setStroke(dp(1), Color.LTGRAY);
        tarjeta.setBackground(fondo);

        LinearLayout.LayoutParams parametros =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        parametros.setMargins(0, 0, 0, dp(14));
        tarjeta.setLayoutParams(parametros);

        tarjeta.addView(crearTexto(
                "Orden #" + orden.id, 19, Color.BLACK, true));

        tarjeta.addView(crearTexto(
                "PYME: " + orden.usuario, 15, Color.DKGRAY));

        tarjeta.addView(crearTexto(
                "Estado: " + orden.estado, 15, Color.rgb(30, 120, 70)));

        tarjeta.addView(crearTexto(
                "Dirección: " + orden.direccion, 14, Color.DKGRAY));

        tarjeta.addView(crearTexto(
                "Sector: " + orden.sector, 14, Color.DKGRAY));

        tarjeta.addView(crearTexto(
                "Materiales: " + orden.materialesDetalle,
                14, Color.DKGRAY));

        tarjeta.addView(crearTexto(
                "Cantidad: " +
                        String.format(Locale.US, "%.2f", orden.totalKg) +
                        " kg",
                14, Color.DKGRAY));

        tarjeta.addView(crearTexto(
                "Valor estimado: $" +
                        String.format(Locale.US, "%.2f", orden.valorEstimado),
                14, Color.DKGRAY));

        tarjeta.addView(crearTexto(
                "Fecha: " + orden.fechaRetiro,
                14, Color.DKGRAY));

        tarjeta.addView(crearTexto(
                "Horario: " + orden.horario,
                14, Color.DKGRAY));

        Button btnActualizar = new Button(this);
        btnActualizar.setText("Actualizar estado");
        btnActualizar.setAllCaps(false);

        btnActualizar.setOnClickListener(v ->
                mostrarOpcionesEstado(orden));

        tarjeta.addView(btnActualizar);

        Button btnConfirmar = new Button(this);
        btnConfirmar.setText("Confirmar retiro");
        btnConfirmar.setAllCaps(false);

        btnConfirmar.setOnClickListener(v ->
                mostrarDialogoConfirmacion(orden));

        tarjeta.addView(btnConfirmar);

        contenedorRetiros.addView(tarjeta);
    }

    // Mostrar opciones para actualizar el estado
    private void mostrarOpcionesEstado(M2PymeBD.OrdenPyme orden) {

        String[] estados = {
                "En curso",
                "En proceso de recolección"
        };

        new AlertDialog.Builder(this)
                .setTitle("Actualizar estado")
                .setItems(estados, (dialog, posicion) -> {

                    String nuevoEstado = estados[posicion];

                    int filas = bd.cambiarEstadoOrdenRecolector(
                            orden.id,
                            usuarioRecolector,
                            nuevoEstado
                    );

                    if (filas > 0) {
                        Toast.makeText(this,
                                "Estado actualizado",
                                Toast.LENGTH_SHORT).show();

                        cargarRetirosEnCurso();

                    } else {
                        Toast.makeText(this,
                                "No se pudo actualizar el estado",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // Mostrar diálogo con Spinner de puntos de reciclaje
    private void mostrarDialogoConfirmacion(
            M2PymeBD.OrdenPyme orden) {

        cargarPuntosReciclaje();

        if (idsPuntos.isEmpty()) {
            Toast.makeText(this,
                    "No existen puntos de reciclaje activos",
                    Toast.LENGTH_LONG).show();
            return;
        }

        LinearLayout contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setPadding(dp(20), dp(12), dp(20), dp(8));

        TextView descripcion = crearTexto(
                "Selecciona el punto de reciclaje donde se entregará el material:",
                15, Color.DKGRAY);

        contenido.addView(descripcion);

        Spinner spinner = new Spinner(this);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                opcionesPuntos

        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        spinner.setAdapter(adapter);
        contenido.addView(spinner);

        new AlertDialog.Builder(this)
                .setTitle("Confirmar retiro #" + orden.id)
                .setView(contenido)
                .setPositiveButton("Confirmar", (dialog, which) -> {

                    int posicion = spinner.getSelectedItemPosition();

                    if (posicion < 0 || posicion >= idsPuntos.size()) {
                        Toast.makeText(this,
                                "Selecciona un punto de reciclaje",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int idPunto = idsPuntos.get(posicion);
                    String nombrePunto = nombresPuntos.get(posicion);

                    confirmarRetiroOrden(
                            orden, idPunto, nombrePunto);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // Consultar los puntos activos desde DatabaseHelper
    private void cargarPuntosReciclaje() {

        idsPuntos.clear();
        nombresPuntos.clear();
        opcionesPuntos.clear();

        Cursor cursor = dbHelper.obtenerPuntosActivos();

        try {
            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id"));

                String nombre = cursor.getString(
                        cursor.getColumnIndexOrThrow("nombre"));

                String sector = cursor.getString(
                        cursor.getColumnIndexOrThrow("sector"));

                idsPuntos.add(id);
                nombresPuntos.add(nombre);
                opcionesPuntos.add(nombre + " - " + sector);
            }
        } finally {
            cursor.close();
        }
    }

    // Guardar la confirmación del retiro
    private void confirmarRetiroOrden(
            M2PymeBD.OrdenPyme orden,
            int idPunto,
            String nombrePunto) {

        boolean resultado = bd.confirmarRetiro(
                orden.id,
                usuarioRecolector,
                idPunto,
                nombrePunto
        );

        if (resultado) {
            Toast.makeText(this,
                    "Retiro confirmado correctamente",
                    Toast.LENGTH_LONG).show();

            cargarRetirosEnCurso();

        } else {
            Toast.makeText(this,
                    "No se pudo confirmar el retiro",
                    Toast.LENGTH_LONG).show();
        }
    }

    // Métodos auxiliares para los textos
    private TextView crearTexto(
            String contenido, int tamano, int color) {

        return crearTexto(contenido, tamano, color, false);
    }

    private TextView crearTexto(
            String contenido,
            int tamano,
            int color,
            boolean negrita) {

        TextView texto = new TextView(this);
        texto.setText(contenido);
        texto.setTextSize(tamano);
        texto.setTextColor(color);
        texto.setPadding(0, dp(4), 0, dp(4));

        if (negrita) {
            texto.setTypeface(null, Typeface.BOLD);
        }

        return texto;
    }

    private int dp(int valor) {
        return (int) (valor *
                getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (bd != null) {
            bd.close();
        }
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}

