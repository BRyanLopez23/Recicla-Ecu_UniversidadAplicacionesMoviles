package com.example.ejercicio1;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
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

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Locale;

/**
 * Módulo 2: PYME (Responsable: Bryan López León).
 * Pantalla principal (Hub) del perfil empresarial verificado.
 */
public class M2PymeHubActivity extends AppCompatActivity {

    private TextView txtEmpresa, txtRucUsuario, txtDireccionSector, txtBadgeVerificada;
    private TextView kpiKilos, kpiLiquidado, kpiResumenLine;
    private BottomNavigationView bottomNav;

    private M2PymeBD bd;
    private String usuarioActivo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m2_pyme_hub);

        Toolbar toolbar = findViewById(R.id.toolbarM2Hub);
        setSupportActionBar(toolbar);

        bd = new M2PymeBD(this);
        usuarioActivo = M2PymeBD.obtenerUsuarioActivo(this);
        bd.asegurarDatosInicialesPyme(usuarioActivo);

        txtEmpresa = findViewById(R.id.m2TxtEmpresa);
        txtRucUsuario = findViewById(R.id.m2TxtRucUsuario);
        txtDireccionSector = findViewById(R.id.m2TxtDireccionSector);
        txtBadgeVerificada = findViewById(R.id.m2TxtBadgeVerificada);
        kpiKilos = findViewById(R.id.m2KpiKilos);
        kpiLiquidado = findViewById(R.id.m2KpiLiquidado);
        kpiResumenLine = findViewById(R.id.m2KpiResumenLine);
        bottomNav = findViewById(R.id.m2BottomNav);

        Button btnEditarPerfil = findViewById(R.id.m2BtnEditarPerfil);
        Button btnCotizador = findViewById(R.id.m2BtnCotizador);
        Button btnOrdenes = findViewById(R.id.m2BtnOrdenes);
        Button btnInfo = findViewById(R.id.m2BtnInfo);
        Button btnCertificados = findViewById(R.id.m2BtnCertificados);
        Button btnLiquidaciones = findViewById(R.id.m2BtnLiquidaciones);
        Button btnVolverPanel = findViewById(R.id.m2BtnVolverPanel);

        btnEditarPerfil.setOnClickListener(v -> mostrarDialogoEditarPerfil());
        btnCotizador.setOnClickListener(v -> startActivity(new Intent(this, M2CotizadorActivity.class)));
        btnOrdenes.setOnClickListener(v -> startActivity(new Intent(this, M2OrdenesActivity.class)));
        btnInfo.setOnClickListener(v -> startActivity(new Intent(this, M2InfoActivity.class)));
        btnCertificados.setOnClickListener(v -> startActivity(new Intent(this, M2CertificadosActivity.class)));
        btnLiquidaciones.setOnClickListener(v -> startActivity(new Intent(this, M2LiquidacionesActivity.class)));
        btnVolverPanel.setOnClickListener(v -> finish());

        configurarBarraInferior(this, bottomNav, R.id.m2_nav_inicio);
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.m2_nav_inicio);
        cargarResumenHub();
    }

    private void cargarResumenHub() {
        M2PymeBD.PerfilPyme perfil = bd.obtenerPerfil(usuarioActivo);
        txtEmpresa.setText(perfil.razonSocial);
        txtRucUsuario.setText("RUC: " + perfil.ruc + " • Usuario: " + usuarioActivo);
        txtDireccionSector.setText("Dirección: " + perfil.direccionBase + " (" + perfil.sector + ")");
        txtBadgeVerificada.setText(perfil.verificada ? "✓ VERIFICADA" : "PENDIENTE");

        double[] kpis = bd.obtenerResumenHub(usuarioActivo);
        int ordenesActivas = (int) kpis[0];
        double kilosCompletados = kpis[1];
        double totalLiquidado = kpis[2];
        int totalCertificados = (int) kpis[3];
        int totalCotizaciones = (int) kpis[4];

        kpiKilos.setText(String.format(Locale.US, "%.1f kg", kilosCompletados));
        kpiLiquidado.setText(String.format(Locale.US, "$%.2f", totalLiquidado));
        kpiResumenLine.setText("Órdenes activas: " + ordenesActivas
                + " • Cotizaciones: " + totalCotizaciones
                + " • Certificados: " + totalCertificados);
    }

    private void mostrarDialogoEditarPerfil() {
        M2PymeBD.PerfilPyme actual = bd.obtenerPerfil(usuarioActivo);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad / 2, pad, 0);

        EditText etRazon = new EditText(this);
        etRazon.setHint("Razón Social");
        etRazon.setText(actual.razonSocial);
        layout.addView(etRazon);

        EditText etRuc = new EditText(this);
        etRuc.setHint("RUC (13 dígitos)");
        etRuc.setText(actual.ruc);
        layout.addView(etRuc);

        EditText etDir = new EditText(this);
        etDir.setHint("Dirección de planta / bodega");
        etDir.setText(actual.direccionBase);
        layout.addView(etDir);

        EditText etTel = new EditText(this);
        etTel.setHint("Teléfono de contacto");
        etTel.setText(actual.telefono);
        layout.addView(etTel);

        Spinner spnSector = new Spinner(this);
        String[] sectores = getResources().getStringArray(R.array.lista_sectores);
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, sectores);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnSector.setAdapter(adapter);
        for (int i = 0; i < sectores.length; i++) {
            if (sectores[i].equals(actual.sector)) {
                spnSector.setSelection(i);
                break;
            }
        }
        layout.addView(spnSector);

        new AlertDialog.Builder(this)
                .setTitle("Datos de la PYME Verificada")
                .setView(layout)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String razon = etRazon.getText().toString().trim();
                    String ruc = etRuc.getText().toString().trim();
                    String dir = etDir.getText().toString().trim();
                    String tel = etTel.getText().toString().trim();
                    String sec = spnSector.getSelectedItemPosition() > 0
                            ? spnSector.getSelectedItem().toString()
                            : actual.sector;

                    if (razon.isEmpty() || ruc.isEmpty() || dir.isEmpty()) {
                        Toast.makeText(this, "Complete Razón Social, RUC y Dirección", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    bd.actualizarPerfil(usuarioActivo, razon, ruc, dir, sec, tel);
                    cargarResumenHub();
                    Toast.makeText(this, "Perfil PYME actualizado", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    public static void configurarBarraInferior(AppCompatActivity actual, BottomNavigationView bottomNav, int idActivo) {
        bottomNav.setSelectedItemId(idActivo);
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == idActivo) {
                return true;
            }

            Class<?> destino = null;
            if (itemId == R.id.m2_nav_inicio) {
                destino = M2PymeHubActivity.class;
            } else if (itemId == R.id.m2_nav_cotizador) {
                destino = M2CotizadorActivity.class;
            } else if (itemId == R.id.m2_nav_ordenes) {
                destino = M2OrdenesActivity.class;
            } else if (itemId == R.id.m2_nav_info) {
                destino = M2InfoActivity.class;
            } else if (itemId == R.id.m2_nav_docs) {
                destino = M2CertificadosActivity.class;
            }

            if (destino == null) return false;

            Intent intent = new Intent(actual, destino);
            if (destino == M2PymeHubActivity.class) {
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                actual.startActivity(intent);
                actual.overridePendingTransition(0, 0);
                actual.finish();
            } else {
                actual.startActivity(intent);
                actual.overridePendingTransition(0, 0);
                if (!(actual instanceof M2PymeHubActivity)) {
                    actual.finish();
                }
            }
            return true;
        });
    }

    public static boolean manejarMenuSuperior(AppCompatActivity actual, MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_registro) {
            actual.startActivity(new Intent(actual, Registro.class));
            return true;
        } else if (id == R.id.menu_gestion_usuarios) {
            MainActivity.abrirGestionUsuariosSiEsAdmin(actual);
            return true;
        } else if (id == R.id.menu_puntos) {
            actual.startActivity(new Intent(actual, PuntosReciclajeActivity.class));
            return true;
        } else if (id == R.id.menu_recolecciones) {
            actual.startActivity(new Intent(actual, RecoleccionesActivity.class));
            return true;
        } else if (id == R.id.menu_usuario_general) {
            actual.startActivity(new Intent(actual, M1HubActivity.class));
            return true;
        } else if (id == R.id.menu_modulo_pyme) {
            if (!(actual instanceof M2PymeHubActivity)) {
                Intent i = new Intent(actual, M2PymeHubActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                actual.startActivity(i);
                actual.finish();
            }
            return true;
        } else if (id == R.id.menu_acerca_de) {
            actual.startActivity(new Intent(actual, AcercaDe.class));
            return true;
        } else if (id == R.id.menu_salir) {
            actual.finishAffinity();
            return true;
        }
        return false;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (manejarMenuSuperior(this, item)) return true;
        return super.onOptionsItemSelected(item);
    }
}
