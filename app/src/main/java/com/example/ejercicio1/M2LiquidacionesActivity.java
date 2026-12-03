package com.example.ejercicio1;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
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

import java.util.List;
import java.util.Locale;

/**
 * Módulo 2: PYME — Funcionalidad 5: Liquidaciones y Pagos.
 * Muestra los pagos correspondientes a cada retiro con el detalle de materiales, kilos
 * y precios aplicados de la tabla del Administrador, junto al estado e historial de pagos.
 */
public class M2LiquidacionesActivity extends AppCompatActivity {

    private TextView txtTotalPagado, txtTotalPendiente;
    private Spinner spnEstado;
    private LinearLayout contenedorLista;
    private BottomNavigationView bottomNav;

    private M2PymeBD bd;
    private String usuarioActivo;
    private final String[] estados = {"Todas", "Pagada", "Pendiente"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m2_liquidaciones);

        Toolbar toolbar = findViewById(R.id.toolbarM2Liquidaciones);
        setSupportActionBar(toolbar);

        bd = new M2PymeBD(this);
        usuarioActivo = M2PymeBD.obtenerUsuarioActivo(this);
        bd.asegurarDatosInicialesPyme(usuarioActivo);

        txtTotalPagado = findViewById(R.id.m2LiqTxtTotalPagado);
        txtTotalPendiente = findViewById(R.id.m2LiqTxtTotalPendiente);
        spnEstado = findViewById(R.id.m2LiqSpnEstado);
        contenedorLista = findViewById(R.id.m2LiqContenedorLista);
        bottomNav = findViewById(R.id.m2BottomNav);

        Button btnIrCert = findViewById(R.id.m2TabIrCertificados);
        btnIrCert.setOnClickListener(v -> {
            startActivity(new Intent(this, M2CertificadosActivity.class));
            overridePendingTransition(0, 0);
            finish();
        });

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, estados);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnEstado.setAdapter(adapter);
        spnEstado.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                cargarLiquidaciones();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        M2PymeHubActivity.configurarBarraInferior(this, bottomNav, R.id.m2_nav_docs);
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.m2_nav_docs);
        cargarLiquidaciones();
    }

    private void cargarLiquidaciones() {
        // Calcular totales globales
        List<M2PymeBD.LiquidacionPyme> todas = bd.obtenerLiquidaciones(usuarioActivo, "Todas");
        double totalPagado = 0.0;
        double totalPendiente = 0.0;
        for (M2PymeBD.LiquidacionPyme l : todas) {
            if ("Pagada".equals(l.estadoPago)) totalPagado += l.montoTotal;
            else totalPendiente += l.montoTotal;
        }
        txtTotalPagado.setText(String.format(Locale.US, "$%.2f", totalPagado));
        txtTotalPendiente.setText(String.format(Locale.US, "$%.2f", totalPendiente));

        // Filtrar lista visible
        contenedorLista.removeAllViews();
        String filtro = spnEstado.getSelectedItem() != null
                ? spnEstado.getSelectedItem().toString() : "Todas";
        List<M2PymeBD.LiquidacionPyme> lista = bd.obtenerLiquidaciones(usuarioActivo, filtro);

        if (lista.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No existen liquidaciones con estado \"" + filtro + "\".");
            tv.setTextColor(ContextCompat.getColor(this, R.color.gris_neutro));
            contenedorLista.addView(tv);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        for (M2PymeBD.LiquidacionPyme liq : lista) {
            CardView card = new CardView(this);
            card.setRadius(14 * d);
            card.setCardElevation(4 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (12 * d);
            card.setLayoutParams(lp);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (14 * d);
            box.setPadding(pad, pad, pad, pad);

            boolean pagada = "Pagada".equals(liq.estadoPago);
            TextView titulo = new TextView(this);
            titulo.setText(String.format(Locale.US, "💵 %s • $%.2f [%s]",
                    liq.codigo, liq.montoTotal, liq.estadoPago));
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setTextColor(ContextCompat.getColor(this,
                    pagada ? R.color.verde_primario : R.color.naranja_editar));
            titulo.setTextSize(15f);
            box.addView(titulo);

            String infoPago = pagada
                    ? "Fecha de pago recibido: " + liq.fechaPago
                    : "Pendiente de acreditación";
            TextView datos = new TextView(this);
            datos.setText(String.format(Locale.US,
                    "Orden #%d | Emisión: %s\nPeso liquidado: %.1f kg\n%s\n\nDetalle (kilos y precios aplicados):\n• %s",
                    liq.idOrden, liq.fechaEmision, liq.totalKg, infoPago,
                    liq.detalleItems.replace(" | ", "\n• ")));
            datos.setTextColor(ContextCompat.getColor(this, R.color.texto_oscuro));
            datos.setTextSize(12f);
            datos.setPadding(0, (int) (6 * d), 0, (int) (10 * d));
            box.addView(datos);

            LinearLayout acciones = new LinearLayout(this);
            acciones.setOrientation(LinearLayout.HORIZONTAL);

            Button btnComprobante = new Button(this);
            btnComprobante.setText("Ver Detalle");
            btnComprobante.setTextSize(12f);
            btnComprobante.setTextColor(ContextCompat.getColor(this, R.color.white));
            btnComprobante.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.azul_accion));
            LinearLayout.LayoutParams lpC = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lpC.rightMargin = (int) (6 * d);
            btnComprobante.setLayoutParams(lpC);
            btnComprobante.setOnClickListener(v -> mostrarComprobante(liq));
            acciones.addView(btnComprobante);

            if (!pagada) {
                Button btnCobrar = new Button(this);
                btnCobrar.setText("Registrar Pago");
                btnCobrar.setTextSize(12f);
                btnCobrar.setTextColor(ContextCompat.getColor(this, R.color.white));
                btnCobrar.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.verde_primario));
                LinearLayout.LayoutParams lpP = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                btnCobrar.setLayoutParams(lpP);
                btnCobrar.setOnClickListener(v -> new AlertDialog.Builder(this)
                        .setTitle("Confirmar Pago Recibido")
                        .setMessage("¿Marcar la liquidación " + liq.codigo + " por $"
                                + String.format(Locale.US, "%.2f", liq.montoTotal) + " como Pagada?")
                        .setPositiveButton("Confirmar", (d1, w1) -> {
                            bd.marcarLiquidacionPagada(liq.id);
                            Toast.makeText(this, "Pago registrado en historial", Toast.LENGTH_SHORT).show();
                            cargarLiquidaciones();
                        })
                        .setNegativeButton("Cancelar", null)
                        .show());
                acciones.addView(btnCobrar);
            }

            box.addView(acciones);
            card.addView(box);
            contenedorLista.addView(card);
        }
    }

    private void mostrarComprobante(M2PymeBD.LiquidacionPyme liq) {
        String msg = "COMPROBANTE DE LIQUIDACIÓN PYME\n"
                + "====================================\n"
                + "Código: " + liq.codigo + "\n"
                + "Orden de Retiro: #" + liq.idOrden + "\n"
                + "Fecha Emisión: " + liq.fechaEmision + "\n"
                + "Estado: " + liq.estadoPago
                + ("Pagada".equals(liq.estadoPago) ? " (" + liq.fechaPago + ")" : "") + "\n\n"
                + "DESGLOSE DE MATERIALES Y PRECIOS (Tabla Admin):\n• "
                + liq.detalleItems.replace(" | ", "\n• ") + "\n\n"
                + String.format(Locale.US, "Peso Total: %.1f kg\n", liq.totalKg)
                + String.format(Locale.US, "MONTO TOTAL LIQUIDADO: $%.2f", liq.montoTotal);

        new AlertDialog.Builder(this)
                .setTitle("Liquidación " + liq.codigo)
                .setMessage(msg)
                .setPositiveButton("Aceptar", null)
                .show();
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
