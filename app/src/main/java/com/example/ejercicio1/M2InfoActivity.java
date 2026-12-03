package com.example.ejercicio1;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Módulo 2: PYME — Funcionalidad 3: Información.
 * Muestra el listado y estado de órdenes generadas y las estadísticas de kilos
 * reciclados por tipo de material y periodo.
 */
public class M2InfoActivity extends AppCompatActivity {

    private Spinner spnPeriodo, spnEstado;
    private TextView txtResumenGlobal, txtTituloOrdenes;
    private LinearLayout contenedorMateriales, contenedorOrdenes;
    private BottomNavigationView bottomNav;

    private M2PymeBD bd;
    private String usuarioActivo;

    private final String[] periodos = {"Todo el historial", "Noviembre 2026 (11/2026)", "Diciembre 2026 (12/2026)"};
    private final String[] estados = {"Todas", "Pendiente", "En curso", "Pausada", "Completada", "Cancelada"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m2_info);

        Toolbar toolbar = findViewById(R.id.toolbarM2Info);
        setSupportActionBar(toolbar);

        bd = new M2PymeBD(this);
        usuarioActivo = M2PymeBD.obtenerUsuarioActivo(this);
        bd.asegurarDatosInicialesPyme(usuarioActivo);

        spnPeriodo = findViewById(R.id.m2InfoSpnPeriodo);
        spnEstado = findViewById(R.id.m2InfoSpnEstado);
        txtResumenGlobal = findViewById(R.id.m2InfoTxtResumenGlobal);
        txtTituloOrdenes = findViewById(R.id.m2InfoTxtTituloOrdenes);
        contenedorMateriales = findViewById(R.id.m2InfoContenedorMateriales);
        contenedorOrdenes = findViewById(R.id.m2InfoContenedorOrdenes);
        bottomNav = findViewById(R.id.m2BottomNav);

        ArrayAdapter<String> adPer = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, periodos);
        adPer.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnPeriodo.setAdapter(adPer);

        ArrayAdapter<String> adEst = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, estados);
        adEst.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnEstado.setAdapter(adEst);

        spnPeriodo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                cargarEstadisticasReciclaje();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        spnEstado.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                cargarListadoOrdenes();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        M2PymeHubActivity.configurarBarraInferior(this, bottomNav, R.id.m2_nav_info);
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.m2_nav_info);
        cargarEstadisticasReciclaje();
        cargarListadoOrdenes();
    }

    private String obtenerFiltroMesAnio() {
        int pos = spnPeriodo.getSelectedItemPosition();
        if (pos == 1) return "11/2026";
        if (pos == 2) return new SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(new Date());
        return "";
    }

    private void cargarEstadisticasReciclaje() {
        String filtroMes = obtenerFiltroMesAnio();
        List<M2PymeBD.OrdenPyme> completadas = bd.obtenerOrdenes(usuarioActivo, "Completada");
        double totalKg = 0.0;
        double totalValor = 0.0;
        int retiros = 0;

        for (M2PymeBD.OrdenPyme o : completadas) {
            if (!filtroMes.isEmpty() && !o.fechaRetiro.endsWith(filtroMes)) continue;
            totalKg += o.totalKg;
            totalValor += o.valorEstimado;
            retiros++;
        }

        double co2 = totalKg * 1.85;
        txtResumenGlobal.setText(String.format(Locale.US,
                "Retiros completados: %d\nTotal reciclado: %.1f kg\nValor generado: $%.2f\nCO₂ evitado estimado: %.1f kg",
                retiros, totalKg, totalValor, co2));

        contenedorMateriales.removeAllViews();
        Map<String, Double> porMaterial = bd.obtenerKilosPorMaterial(usuarioActivo, filtroMes);

        if (porMaterial.isEmpty()) {
            TextView vacio = new TextView(this);
            vacio.setText("Sin retiros completados en el periodo seleccionado.");
            vacio.setTextColor(ContextCompat.getColor(this, R.color.gris_neutro));
            vacio.setTextSize(12f);
            contenedorMateriales.addView(vacio);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        for (Map.Entry<String, Double> entry : porMaterial.entrySet()) {
            double kgMat = entry.getValue();
            int pct = totalKg > 0 ? (int) Math.round((kgMat / totalKg) * 100.0) : 0;

            TextView lbl = new TextView(this);
            lbl.setText(String.format(Locale.US, "• %s: %.1f kg (%d%%)", entry.getKey(), kgMat, pct));
            lbl.setTextColor(ContextCompat.getColor(this, R.color.texto_oscuro));
            lbl.setTextSize(13f);
            lbl.setTypeface(null, Typeface.BOLD);
            contenedorMateriales.addView(lbl);

            ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress(pct);
            bar.setProgressTintList(ContextCompat.getColorStateList(this, R.color.verde_primario));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (int) (14 * d));
            lp.bottomMargin = (int) (8 * d);
            bar.setLayoutParams(lp);
            contenedorMateriales.addView(bar);
        }
    }

    private void cargarListadoOrdenes() {
        contenedorOrdenes.removeAllViews();
        String estadoSel = spnEstado.getSelectedItem() != null
                ? spnEstado.getSelectedItem().toString() : "Todas";

        List<M2PymeBD.OrdenPyme> ordenes = bd.obtenerOrdenes(usuarioActivo, estadoSel);
        txtTituloOrdenes.setText("Órdenes Generadas (" + ordenes.size() + ")");

        if (ordenes.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No existen órdenes con estado \"" + estadoSel + "\".");
            tv.setTextColor(ContextCompat.getColor(this, R.color.gris_neutro));
            contenedorOrdenes.addView(tv);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        for (M2PymeBD.OrdenPyme o : ordenes) {
            CardView card = new CardView(this);
            card.setRadius(12 * d);
            card.setCardElevation(3 * d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (8 * d);
            card.setLayoutParams(lp);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (12 * d);
            box.setPadding(pad, pad, pad, pad);

            TextView titulo = new TextView(this);
            titulo.setText("Orden #" + o.id + " (" + o.tipoOrden
                    + ("Recurrente".equals(o.tipoOrden) ? " - " + o.frecuencia : "")
                    + ") • " + o.estado);
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setTextColor(ContextCompat.getColor(this, R.color.verde_oscuro));
            titulo.setTextSize(13f);
            box.addView(titulo);

            TextView info = new TextView(this);
            info.setText(String.format(Locale.US, "Fecha retiro: %s (%s)\nPeso: %.1f kg | Monto: $%.2f\n%s",
                    o.fechaRetiro, o.horario, o.totalKg, o.valorEstimado, o.materialesDetalle));
            info.setTextColor(ContextCompat.getColor(this, R.color.texto_oscuro));
            info.setTextSize(12f);
            info.setPadding(0, (int) (4 * d), 0, 0);
            box.addView(info);

            card.addView(box);
            contenedorOrdenes.addView(card);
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
