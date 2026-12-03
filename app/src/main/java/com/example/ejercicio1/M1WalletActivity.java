package com.example.ejercicio1;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class M1WalletActivity extends AppCompatActivity {

    TextView txtSaldo, txtPuntos, txtMovimientos;
    String usuarioActivo = "usuario1";
    double saldoActual = 0.0;
    int puntosActuales = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m1_wallet);

        usuarioActivo = M1RecycleanBD.obtenerUsuarioActivo(this);

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        bdHelper.asegurarBilleteraUsuario(usuarioActivo);

        txtSaldo = findViewById(R.id.m1WalTxtSaldo);
        txtPuntos = findViewById(R.id.m1WalTxtPuntos);
        txtMovimientos = findViewById(R.id.m1WalTxtMovimientos);

        BottomNavigationView bottomNav = findViewById(R.id.m1BottomNav);
        M1HubActivity.configurarBarraInferior(this, bottomNav, R.id.m1_nav_wallet);

        cargarWallet();
    }

    private void cargarWallet() {
        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getReadableDatabase();

        Cursor cBil = db.rawQuery(
                "SELECT saldo_actual, puntos FROM m1_billetera WHERE usuario = ?",
                new String[]{usuarioActivo}
        );
        if (cBil != null && cBil.moveToFirst()) {
            saldoActual = cBil.getDouble(cBil.getColumnIndexOrThrow("saldo_actual"));
            puntosActuales = cBil.getInt(cBil.getColumnIndexOrThrow("puntos"));
            txtSaldo.setText(String.format(Locale.US, "$%.2f", saldoActual));
            txtPuntos.setText(puntosActuales + " pts");
        }
        if (cBil != null) cBil.close();

        Cursor cMov = db.rawQuery(
                "SELECT tipo, monto, puntos, descripcion, fecha FROM m1_movimiento_wallet WHERE usuario = ? ORDER BY id_movimiento DESC",
                new String[]{usuarioActivo}
        );

        StringBuilder sb = new StringBuilder();
        if (cMov != null && cMov.moveToFirst()) {
            do {
                String tipo = cMov.getString(cMov.getColumnIndexOrThrow("tipo"));
                double monto = cMov.getDouble(cMov.getColumnIndexOrThrow("monto"));
                int pts = cMov.getInt(cMov.getColumnIndexOrThrow("puntos"));
                String desc = cMov.getString(cMov.getColumnIndexOrThrow("descripcion"));
                String fecha = cMov.getString(cMov.getColumnIndexOrThrow("fecha"));

                sb.append("• [").append(tipo).append("] ").append(desc).append("\n")
                        .append(String.format(Locale.US, "  Monto: +$%.2f | Puntos: %+d pts | %s\n\n", monto, pts, fecha));
            } while (cMov.moveToNext());
        }

        if (cMov != null) cMov.close();
        db.close();

        if (sb.length() > 0) {
            txtMovimientos.setText(sb.toString().trim());
        } else {
            txtMovimientos.setText("Sin movimientos registrados.");
        }
    }

    // Canjea 100 puntos por $1.00 actualizando m1_billetera e insertando en m1_movimiento_wallet
    public void canjearPuntos(View view) {
        if (puntosActuales < 100) {
            Toast.makeText(this, "Necesitas al menos 100 puntos para canjear $1.00", Toast.LENGTH_SHORT).show();
            return;
        }

        M1RecycleanBD bdHelper = new M1RecycleanBD(this);
        SQLiteDatabase db = bdHelper.getWritableDatabase();

        ContentValues cvBil = new ContentValues();
        cvBil.put("saldo_actual", saldoActual + 1.00);
        cvBil.put("puntos", puntosActuales - 100);
        db.update("m1_billetera", cvBil, "usuario = ?", new String[]{usuarioActivo});

        String fechaHoy = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        ContentValues cvMov = new ContentValues();
        cvMov.put("usuario", usuarioActivo);
        cvMov.putNull("id_orden");
        cvMov.put("tipo", "CANJE");
        cvMov.put("monto", 1.00);
        cvMov.put("puntos", -100);
        cvMov.put("descripcion", "Canje de 100 puntos por saldo");
        cvMov.put("fecha", fechaHoy);
        db.insert("m1_movimiento_wallet", null, cvMov);

        db.close();

        Toast.makeText(this, "Canje exitoso: +$1.00 agregado a tu saldo", Toast.LENGTH_SHORT).show();
        cargarWallet();
    }
}
