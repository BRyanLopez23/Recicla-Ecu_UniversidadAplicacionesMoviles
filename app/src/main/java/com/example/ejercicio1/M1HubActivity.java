package com.example.ejercicio1;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Locale;

public class M1HubActivity extends AppCompatActivity {

    TextView txtSaludo, txtSaldo, txtPuntos, txtContadores;
    BottomNavigationView bottomNav;
    String usuarioActivo = "usuario1";
    String rolActual = "Usuario";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m1_hub);

        txtSaludo = findViewById(R.id.m1TxtSaludo);
        txtSaldo = findViewById(R.id.m1TxtSaldo);
        txtPuntos = findViewById(R.id.m1TxtPuntos);
        txtContadores = findViewById(R.id.m1TxtContadores);
        bottomNav = findViewById(R.id.m1BottomNav);

        // Leemos el usuario y rol de las SharedPreferences compartidas de Recicla-Ecu
        usuarioActivo = M1RecycleanBD.obtenerUsuarioActivo(this);
        rolActual = M1RecycleanBD.obtenerRolActivo(this);

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        bdHelper.asegurarBilleteraUsuario(usuarioActivo);

        txtSaludo.setText("Hola, " + usuarioActivo + " (" + rolActual + ")");

        // Menu inferior oficial con las 5 opciones del modulo
        configurarBarraInferior(this, bottomNav, R.id.m1_nav_inicio);
    }

    // Configura la misma barra inferior en todas las vistas del modulo para navegar directo entre pestanas
    public static void configurarBarraInferior(AppCompatActivity actual, BottomNavigationView bottomNav, int idActivo) {
        bottomNav.setSelectedItemId(idActivo);
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == idActivo) {
                return true;
            }

            Class<?> destino = null;
            if (itemId == R.id.m1_nav_inicio) {
                destino = M1HubActivity.class;
            } else if (itemId == R.id.m1_nav_ordenes_activas) {
                destino = M1CotizadorActivity.class;
            } else if (itemId == R.id.m1_nav_ordenes) {
                destino = M1OrdenesActivity.class;
            } else if (itemId == R.id.m1_nav_info) {
                destino = M1InfoActivity.class;
            } else if (itemId == R.id.m1_nav_wallet) {
                destino = M1WalletActivity.class;
            }

            if (destino == null) {
                return false;
            }

            Intent intent = new Intent(actual, destino);
            if (destino == M1HubActivity.class) {
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                actual.startActivity(intent);
                actual.overridePendingTransition(0, 0);
                actual.finish();
            } else {
                actual.startActivity(intent);
                actual.overridePendingTransition(0, 0);
                if (!(actual instanceof M1HubActivity)) {
                    actual.finish();
                }
            }
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.m1_nav_inicio);
        cargarResumen();
    }

    private void cargarResumen() {
        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();

        Cursor cBil = db.rawQuery(
                "SELECT saldo_actual, puntos FROM m1_billetera WHERE usuario = ?",
                new String[]{usuarioActivo}
        );
        if (cBil != null && cBil.moveToFirst()) {
            double saldo = cBil.getDouble(cBil.getColumnIndexOrThrow("saldo_actual"));
            int puntos = cBil.getInt(cBil.getColumnIndexOrThrow("puntos"));
            txtSaldo.setText(String.format(Locale.US, "$%.2f", saldo));
            txtPuntos.setText(puntos + " pts");
        }
        if (cBil != null) cBil.close();

        int totalCot = 0;
        Cursor cCot = db.rawQuery(
                "SELECT COUNT(*) FROM m1_cotizacion WHERE usuario = ?",
                new String[]{usuarioActivo}
        );
        if (cCot != null && cCot.moveToFirst()) {
            totalCot = cCot.getInt(0);
        }
        if (cCot != null) cCot.close();

        int totalOrd = 0;
        Cursor cOrd = db.rawQuery(
                "SELECT COUNT(*) FROM m1_orden WHERE usuario = ?",
                new String[]{usuarioActivo}
        );
        if (cOrd != null && cOrd.moveToFirst()) {
            totalOrd = cOrd.getInt(0);
        }
        if (cOrd != null) cOrd.close();

        db.close();
        txtContadores.setText("Cotizaciones: " + totalCot + " | Ordenes registradas: " + totalOrd);
    }

    public void abrirCotizador(View view) {
        startActivity(new Intent(this, M1CotizadorActivity.class));
    }

    public void abrirOrdenes(View view) {
        startActivity(new Intent(this, M1OrdenesActivity.class));
    }

    public void abrirInfo(View view) {
        startActivity(new Intent(this, M1InfoActivity.class));
    }

    public void abrirWallet(View view) {
        startActivity(new Intent(this, M1WalletActivity.class));
    }

    // Al integrarse en Recicla-Ecu regresa directo a PrincipalActivity
    public void volverPanel(View view) {
        finish();
    }
}
