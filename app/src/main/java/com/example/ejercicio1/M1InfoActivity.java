package com.example.ejercicio1;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;

import java.util.Locale;

// Esta pantalla no necesita tabla propia, solo lee las cotizaciones y ordenes ya guardadas y muestra info fija
public class M1InfoActivity extends AppCompatActivity {

    TextView txtResumenCotizaciones, txtSinCotizaciones, txtResumenOrdenes, txtSinOrdenes;
    LinearLayout contenedorCotizaciones, contenedorOrdenes;
    String usuarioActivo = "usuario1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m1_info);

        usuarioActivo = M1RecycleanBD.obtenerUsuarioActivo(this);

        txtResumenCotizaciones = findViewById(R.id.m1InfoTxtResumenCotizaciones);
        txtSinCotizaciones = findViewById(R.id.m1InfoTxtSinCotizaciones);
        contenedorCotizaciones = findViewById(R.id.m1InfoContenedorCotizaciones);

        txtResumenOrdenes = findViewById(R.id.m1InfoTxtResumenOrdenes);
        txtSinOrdenes = findViewById(R.id.m1InfoTxtSinOrdenes);
        contenedorOrdenes = findViewById(R.id.m1InfoContenedorOrdenes);

        BottomNavigationView bottomNav = findViewById(R.id.m1BottomNav);
        M1HubActivity.configurarBarraInferior(this, bottomNav, R.id.m1_nav_info);

        cargarMisCotizaciones();
        cargarMisOrdenes();
    }

    private void cargarMisCotizaciones() {
        contenedorCotizaciones.removeAllViews();
        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id_cotizacion, material, cantidad, unidad, valor_recomendado, puntos_estimados, fecha_cotizacion " +
                "FROM m1_cotizacion WHERE usuario = ? ORDER BY id_cotizacion DESC",
                new String[]{usuarioActivo}
        );

        int total = 0;
        if (c != null && c.moveToFirst()) {
            do {
                total++;
                int idCot = c.getInt(c.getColumnIndexOrThrow("id_cotizacion"));
                String material = c.getString(c.getColumnIndexOrThrow("material"));
                double cantidad = c.getDouble(c.getColumnIndexOrThrow("cantidad"));
                String unidad = c.getString(c.getColumnIndexOrThrow("unidad"));
                double valor = c.getDouble(c.getColumnIndexOrThrow("valor_recomendado"));
                int pts = c.getInt(c.getColumnIndexOrThrow("puntos_estimados"));
                String fecha = c.getString(c.getColumnIndexOrThrow("fecha_cotizacion"));

                String titulo = "Cotizacion #" + idCot + " • " + material;
                String detalle = String.format(Locale.US, "$%.2f  |  %d pts  |  %.2f %s\n%s",
                        valor, pts, cantidad, unidad, fecha);

                MaterialCardView card = crearTarjetaItem(titulo, detalle, "Ver cotizacion ->", v -> {
                    Intent intent = new Intent(this, M1CotizadorActivity.class);
                    intent.putExtra("ver_id_cotizacion", idCot);
                    startActivity(intent);
                    overridePendingTransition(0, 0);
                    finish();
                });
                contenedorCotizaciones.addView(card);
            } while (c.moveToNext());
        }

        if (c != null) c.close();
        db.close();

        txtResumenCotizaciones.setText("Mis cotizaciones (" + total + ")");
        txtSinCotizaciones.setVisibility(total > 0 ? View.GONE : View.VISIBLE);
    }

    private void cargarMisOrdenes() {
        contenedorOrdenes.removeAllViews();
        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();

        Cursor c = db.rawQuery(
                "SELECT id_orden, id_cotizacion, fecha, valor_aceptado, estado " +
                "FROM m1_orden WHERE usuario = ? ORDER BY id_orden DESC",
                new String[]{usuarioActivo}
        );

        int total = 0;
        if (c != null && c.moveToFirst()) {
            do {
                total++;
                int idOrd = c.getInt(c.getColumnIndexOrThrow("id_orden"));
                int idxCot = c.getColumnIndexOrThrow("id_cotizacion");
                String cotTxt = c.isNull(idxCot) ? "Sin cotizacion" : ("#" + c.getInt(idxCot));
                String fecha = c.getString(c.getColumnIndexOrThrow("fecha"));
                double valor = c.getDouble(c.getColumnIndexOrThrow("valor_aceptado"));
                String estado = c.getString(c.getColumnIndexOrThrow("estado"));

                String titulo = "Orden #" + idOrd + " [" + estado + "]";
                String detalle = String.format(Locale.US, "Cotizacion: %s  |  Fecha: %s  |  Valor: $%.2f",
                        cotTxt, fecha, valor);

                MaterialCardView card = crearTarjetaItem(titulo, detalle, "Abrir orden ->", v -> {
                    Intent intent = new Intent(this, M1OrdenesActivity.class);
                    intent.putExtra("ver_id_orden", idOrd);
                    startActivity(intent);
                    overridePendingTransition(0, 0);
                    finish();
                });
                contenedorOrdenes.addView(card);
            } while (c.moveToNext());
        }

        if (c != null) c.close();
        db.close();

        txtResumenOrdenes.setText("Mis ordenes generadas (" + total + ")");
        txtSinOrdenes.setVisibility(total > 0 ? View.GONE : View.VISIBLE);
    }

    private MaterialCardView crearTarjetaItem(String titulo, String detalle, String accionTexto, View.OnClickListener listener) {
        float dp = getResources().getDisplayMetrics().density;

        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.bottomMargin = Math.round(8 * dp);
        card.setLayoutParams(lp);
        card.setRadius(10 * dp);
        card.setCardElevation(0f);
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.white));
        card.setStrokeColor(ContextCompat.getColor(this, R.color.m1_borde_suave));
        card.setStrokeWidth(Math.round(1 * dp));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(listener);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(12 * dp);
        inner.setPadding(pad, pad, pad, pad);

        TextView tvTitulo = new TextView(this);
        tvTitulo.setText(titulo);
        tvTitulo.setTextSize(14f);
        tvTitulo.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitulo.setTextColor(ContextCompat.getColor(this, R.color.m1_verde_oscuro));

        TextView tvDetalle = new TextView(this);
        tvDetalle.setText(detalle);
        tvDetalle.setTextSize(12.5f);
        tvDetalle.setTextColor(ContextCompat.getColor(this, R.color.m1_texto_oscuro));
        tvDetalle.setPadding(0, Math.round(4 * dp), 0, Math.round(4 * dp));

        TextView tvAccion = new TextView(this);
        tvAccion.setText(accionTexto);
        tvAccion.setTextSize(12f);
        tvAccion.setTypeface(null, android.graphics.Typeface.BOLD);
        tvAccion.setTextColor(ContextCompat.getColor(this, R.color.m1_verde_primario));

        inner.addView(tvTitulo);
        inner.addView(tvDetalle);
        inner.addView(tvAccion);
        card.addView(inner);
        return card;
    }

    public void irANuevaCotizacion(View view) {
        Intent intent = new Intent(this, M1CotizadorActivity.class);
        startActivity(intent);
        overridePendingTransition(0, 0);
        finish();
    }
}
