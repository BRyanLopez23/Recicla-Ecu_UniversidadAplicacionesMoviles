package com.example.ejercicio1;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Módulo 2: PYME — Funcionalidad 1: Cotizador Multimaterial.
 * Usa la tabla de precios por kilo definida para el Administrador, permite agregar varios
 * materiales a la vez, guarda la cotización y la convierte directamente en una Orden de Retiro.
 */
public class M2CotizadorActivity extends AppCompatActivity {

    private Spinner spnMaterial;
    private EditText txtKilos;
    private LinearLayout contenedorItems, contenedorHistorial;
    private TextView txtTotales, txtTituloHistorial;
    private BottomNavigationView bottomNav;

    private M2PymeBD bd;
    private String usuarioActivo;
    private List<M2PymeBD.MaterialPrecio> preciosDisponibles = new ArrayList<>();
    private final List<M2PymeBD.ItemCotizacion> itemsActuales = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m2_cotizador);

        Toolbar toolbar = findViewById(R.id.toolbarM2Cotizador);
        setSupportActionBar(toolbar);

        bd = new M2PymeBD(this);
        usuarioActivo = M2PymeBD.obtenerUsuarioActivo(this);
        bd.asegurarDatosInicialesPyme(usuarioActivo);

        spnMaterial = findViewById(R.id.m2CotSpnMaterial);
        txtKilos = findViewById(R.id.m2CotTxtKilos);
        contenedorItems = findViewById(R.id.m2CotContenedorItems);
        contenedorHistorial = findViewById(R.id.m2CotContenedorHistorial);
        txtTotales = findViewById(R.id.m2CotTxtTotales);
        txtTituloHistorial = findViewById(R.id.m2CotTxtTituloHistorial);
        bottomNav = findViewById(R.id.m2BottomNav);

        Button btnAgregar = findViewById(R.id.m2CotBtnAgregar);
        Button btnLimpiar = findViewById(R.id.m2CotBtnLimpiar);
        Button btnGuardar = findViewById(R.id.m2CotBtnGuardar);
        Button btnConvertir = findViewById(R.id.m2CotBtnConvertirOrden);

        cargarSpinnerPrecios();

        btnAgregar.setOnClickListener(v -> agregarMaterialALote());
        btnLimpiar.setOnClickListener(v -> {
            itemsActuales.clear();
            txtKilos.setText("");
            renderizarLoteActual();
        });
        btnGuardar.setOnClickListener(v -> guardarCotizacionActual(false));
        btnConvertir.setOnClickListener(v -> guardarCotizacionActual(true));

        M2PymeHubActivity.configurarBarraInferior(this, bottomNav, R.id.m2_nav_cotizador);
        renderizarLoteActual();
        cargarHistorialCotizaciones();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.m2_nav_cotizador);
        cargarHistorialCotizaciones();
    }

    private void cargarSpinnerPrecios() {
        preciosDisponibles = bd.obtenerPreciosMateriales();
        ArrayAdapter<M2PymeBD.MaterialPrecio> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, preciosDisponibles);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnMaterial.setAdapter(adapter);
    }

    private void agregarMaterialALote() {
        if (preciosDisponibles.isEmpty()) {
            Toast.makeText(this, "No hay precios registrados", Toast.LENGTH_SHORT).show();
            return;
        }
        String kilosStr = txtKilos.getText().toString().trim().replace(",", ".");
        if (kilosStr.isEmpty()) {
            txtKilos.setError("Ingrese la cantidad en kilos");
            return;
        }
        double kilos;
        try {
            kilos = Double.parseDouble(kilosStr);
        } catch (NumberFormatException e) {
            txtKilos.setError("Número inválido");
            return;
        }
        if (kilos <= 0) {
            txtKilos.setError("Debe ser mayor a 0 kg");
            return;
        }

        M2PymeBD.MaterialPrecio seleccionado = (M2PymeBD.MaterialPrecio) spnMaterial.getSelectedItem();
        // Si ya está agregado el mismo material, acumular los kilos
        boolean acumulado = false;
        for (M2PymeBD.ItemCotizacion it : itemsActuales) {
            if (it.materialCodigo.equals(seleccionado.codigo)) {
                it.kilos += kilos;
                it.subtotal = it.kilos * it.precioKg;
                acumulado = true;
                break;
            }
        }
        if (!acumulado) {
            itemsActuales.add(new M2PymeBD.ItemCotizacion(
                    seleccionado.codigo, seleccionado.nombre, kilos, seleccionado.precioKg));
        }

        txtKilos.setText("");
        renderizarLoteActual();
    }

    private void renderizarLoteActual() {
        contenedorItems.removeAllViews();
        double totalKg = 0.0;
        double totalMonto = 0.0;

        if (itemsActuales.isEmpty()) {
            TextView vacio = new TextView(this);
            vacio.setText("Aún no has agregado materiales. Selecciona uno arriba y presiona \"+ Agregar Material\".");
            vacio.setTextColor(ContextCompat.getColor(this, R.color.gris_neutro));
            vacio.setTextSize(12f);
            contenedorItems.addView(vacio);
        } else {
            float d = getResources().getDisplayMetrics().density;
            for (int i = 0; i < itemsActuales.size(); i++) {
                final int idx = i;
                M2PymeBD.ItemCotizacion it = itemsActuales.get(i);
                totalKg += it.kilos;
                totalMonto += it.subtotal;

                LinearLayout fila = new LinearLayout(this);
                fila.setOrientation(LinearLayout.HORIZONTAL);
                fila.setGravity(Gravity.CENTER_VERTICAL);
                fila.setBackgroundColor(ContextCompat.getColor(this, R.color.verde_suave));
                int pad = (int) (8 * d);
                fila.setPadding(pad, pad, pad, pad);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = (int) (6 * d);
                fila.setLayoutParams(lp);

                TextView tv = new TextView(this);
                tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                tv.setText(String.format(Locale.US, "• %s\n   %.1f kg × $%.2f/kg = $%.2f",
                        it.materialNombre, it.kilos, it.precioKg, it.subtotal));
                tv.setTextColor(ContextCompat.getColor(this, R.color.texto_oscuro));
                tv.setTextSize(13f);
                fila.addView(tv);

                Button btnQuitar = new Button(this);
                btnQuitar.setText("✕");
                btnQuitar.setTextColor(ContextCompat.getColor(this, R.color.white));
                btnQuitar.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.rojo_eliminar));
                LinearLayout.LayoutParams lpBtn = new LinearLayout.LayoutParams(
                        (int) (42 * d), (int) (38 * d));
                btnQuitar.setLayoutParams(lpBtn);
                btnQuitar.setPadding(0, 0, 0, 0);
                btnQuitar.setOnClickListener(v -> {
                    itemsActuales.remove(idx);
                    renderizarLoteActual();
                });
                fila.addView(btnQuitar);

                contenedorItems.addView(fila);
            }
        }

        txtTotales.setText(String.format(Locale.US, "Total: %.1f kg | Estimado: $%.2f", totalKg, totalMonto));
    }

    private void guardarCotizacionActual(boolean abrirOrdenInmediatamente) {
        if (itemsActuales.isEmpty()) {
            Toast.makeText(this, "Agrega al menos un material para cotizar", Toast.LENGTH_SHORT).show();
            return;
        }

        double totalKg = 0.0;
        double totalMonto = 0.0;
        StringBuilder detalle = new StringBuilder();
        for (int i = 0; i < itemsActuales.size(); i++) {
            M2PymeBD.ItemCotizacion it = itemsActuales.get(i);
            totalKg += it.kilos;
            totalMonto += it.subtotal;
            if (i > 0) detalle.append(" | ");
            detalle.append(String.format(Locale.US, "%s: %.1f kg ($%.2f/kg = $%.2f)",
                    it.materialNombre, it.kilos, it.precioKg, it.subtotal));
        }

        long idCot = bd.guardarCotizacion(usuarioActivo, itemsActuales);
        if (idCot <= 0) {
            Toast.makeText(this, "No se pudo guardar la cotización", Toast.LENGTH_SHORT).show();
            return;
        }

        itemsActuales.clear();
        renderizarLoteActual();
        cargarHistorialCotizaciones();

        if (abrirOrdenInmediatamente) {
            abrirOrdenDesdeCotizacion((int) idCot, detalle.toString(), totalKg, totalMonto);
        } else {
            Toast.makeText(this, "Cotización #" + idCot + " guardada en SQLite", Toast.LENGTH_SHORT).show();
        }
    }

    private void abrirOrdenDesdeCotizacion(int idCot, String detalle, double totalKg, double valor) {
        Intent intent = new Intent(this, M2OrdenesActivity.class);
        intent.putExtra("cot_id", idCot);
        intent.putExtra("cot_materiales", detalle);
        intent.putExtra("cot_kilos", totalKg);
        intent.putExtra("cot_valor", valor);
        startActivity(intent);
    }

    private void cargarHistorialCotizaciones() {
        contenedorHistorial.removeAllViews();
        List<M2PymeBD.CotizacionResumen> lista = bd.obtenerCotizaciones(usuarioActivo);
        txtTituloHistorial.setText("Cotizaciones Guardadas (" + lista.size() + ")");

        if (lista.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No tienes cotizaciones guardadas todavía.");
            tv.setTextColor(ContextCompat.getColor(this, R.color.gris_neutro));
            contenedorHistorial.addView(tv);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        for (M2PymeBD.CotizacionResumen cot : lista) {
            CardView card = new CardView(this);
            card.setRadius(12 * d);
            card.setCardElevation(3 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (10 * d);
            card.setLayoutParams(lp);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (12 * d);
            box.setPadding(pad, pad, pad, pad);

            TextView titulo = new TextView(this);
            String estadoTag = cot.convertidaOrden ? " [Convertida a Orden]" : " [Borrador]";
            titulo.setText("Cotización #" + cot.id + estadoTag);
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setTextColor(ContextCompat.getColor(this, R.color.verde_oscuro));
            titulo.setTextSize(14f);
            box.addView(titulo);

            TextView info = new TextView(this);
            info.setText(String.format(Locale.US, "Fecha: %s\nTotal: %.1f kg | Valor estimado: $%.2f\n%s",
                    cot.fecha, cot.totalKg, cot.totalEstimado, cot.resumenMateriales));
            info.setTextColor(ContextCompat.getColor(this, R.color.texto_oscuro));
            info.setTextSize(12f);
            info.setPadding(0, (int) (4 * d), 0, (int) (8 * d));
            box.addView(info);

            LinearLayout acciones = new LinearLayout(this);
            acciones.setOrientation(LinearLayout.HORIZONTAL);

            Button btnUsar = new Button(this);
            btnUsar.setText("Convertir a Orden");
            btnUsar.setTextSize(12f);
            btnUsar.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnUsar.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.verde_primario));
            LinearLayout.LayoutParams lpU = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lpU.rightMargin = (int) (6 * d);
            btnUsar.setLayoutParams(lpU);
            btnUsar.setOnClickListener(v -> abrirOrdenDesdeCotizacion(
                    cot.id, cot.resumenMateriales, cot.totalKg, cot.totalEstimado));
            acciones.addView(btnUsar);

            Button btnDel = new Button(this);
            btnDel.setText("Eliminar");
            btnDel.setTextSize(12f);
            btnDel.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnDel.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.rojo_eliminar));
            btnDel.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Eliminar Cotización")
                    .setMessage("¿Deseas eliminar la cotización #" + cot.id + "?")
                    .setPositiveButton("Eliminar", (dialog, which) -> {
                        bd.eliminarCotizacion(cot.id);
                        cargarHistorialCotizaciones();
                    })
                    .setNegativeButton("Cancelar", null)
                    .show());
            acciones.addView(btnDel);

            box.addView(acciones);
            card.addView(box);
            contenedorHistorial.addView(card);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (M2PymeHubActivity.manejarMenuSuperior(this, item)) return true;
        return super.onOptionsItemSelected(item);
    }
}
