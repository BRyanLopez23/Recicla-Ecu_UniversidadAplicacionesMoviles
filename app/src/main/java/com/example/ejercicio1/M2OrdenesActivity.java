package com.example.ejercicio1;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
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
 * Módulo 2: PYME — Funcionalidad 2: Generar y Gestionar Órdenes de Retiro.
 * Soporta órdenes Únicas y Recurrentes (Semanal, Quincenal, Mensual), con edición,
 * pausa/reanudación, cancelación, eliminación y confirmación de retiro (que emite
 * automáticamente Certificado y Liquidación).
 */
public class M2OrdenesActivity extends AppCompatActivity {

    private RadioGroup rgTipo;
    private RadioButton rbUnica, rbRecurrente;
    private LinearLayout panelFrecuencia, contenedorLista;
    private Spinner spnFrecuencia, spnSector, spnHorario;
    private EditText txtMateriales, txtKilos, txtValor, txtDireccion, txtFecha;
    private TextView txtTituloForm, txtModo, txtTituloLista;
    private Button btnGuardar;
    private ScrollView scrollView;
    private BottomNavigationView bottomNav;

    private M2PymeBD bd;
    private String usuarioActivo;
    private int idOrdenEditando = -1;
    private Integer idCotizacionOrigen = null;

    private final String[] frecuencias = {"Semanal", "Quincenal", "Mensual"};
    private final String[] horarios = {
            "08:00 - 11:00",
            "09:00 - 12:00",
            "11:00 - 14:00",
            "14:00 - 17:00",
            "16:00 - 19:00"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_m2_ordenes);

        Toolbar toolbar = findViewById(R.id.toolbarM2Ordenes);
        setSupportActionBar(toolbar);

        bd = new M2PymeBD(this);
        usuarioActivo = M2PymeBD.obtenerUsuarioActivo(this);
        bd.asegurarDatosInicialesPyme(usuarioActivo);

        rgTipo = findViewById(R.id.m2OrdRgTipo);
        rbUnica = findViewById(R.id.m2OrdRbUnica);
        rbRecurrente = findViewById(R.id.m2OrdRbRecurrente);
        panelFrecuencia = findViewById(R.id.m2OrdPanelFrecuencia);
        spnFrecuencia = findViewById(R.id.m2OrdSpnFrecuencia);
        spnSector = findViewById(R.id.m2OrdSpnSector);
        spnHorario = findViewById(R.id.m2OrdSpnHorario);
        txtMateriales = findViewById(R.id.m2OrdTxtMateriales);
        txtKilos = findViewById(R.id.m2OrdTxtKilos);
        txtValor = findViewById(R.id.m2OrdTxtValor);
        txtDireccion = findViewById(R.id.m2OrdTxtDireccion);
        txtFecha = findViewById(R.id.m2OrdTxtFecha);
        txtTituloForm = findViewById(R.id.m2OrdTxtTituloForm);
        txtModo = findViewById(R.id.m2OrdTxtModo);
        txtTituloLista = findViewById(R.id.m2OrdTxtTituloLista);
        contenedorLista = findViewById(R.id.m2OrdContenedorLista);
        btnGuardar = findViewById(R.id.m2OrdBtnGuardar);
        Button btnLimpiar = findViewById(R.id.m2OrdBtnLimpiar);
        scrollView = findViewById(R.id.m2OrdScroll);
        bottomNav = findViewById(R.id.m2BottomNav);

        ArrayAdapter<String> adFrec = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, frecuencias);
        adFrec.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnFrecuencia.setAdapter(adFrec);

        ArrayAdapter<String> adHor = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, horarios);
        adHor.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnHorario.setAdapter(adHor);

        rgTipo.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.m2OrdRbRecurrente) {
                panelFrecuencia.setVisibility(View.VISIBLE);
            } else {
                panelFrecuencia.setVisibility(View.GONE);
            }
        });

        txtFecha.setOnClickListener(v -> {
            DatePickerFragment picker = DatePickerFragment.newInstance((view, year, month, dayOfMonth) -> {
                String fechaFormateada = String.format(Locale.US, "%02d/%02d/%04d", dayOfMonth, month + 1, year);
                txtFecha.setText(fechaFormateada);
            });
            picker.show(getSupportFragmentManager(), "m2DatePicker");
        });

        btnGuardar.setOnClickListener(v -> guardarOActualizarOrden());
        btnLimpiar.setOnClickListener(v -> limpiarFormulario());

        precargarDatosBasePerfil();
        procesarExtrasCotizacion();

        M2PymeHubActivity.configurarBarraInferior(this, bottomNav, R.id.m2_nav_ordenes);
        cargarListaOrdenes();
    }

    @Override
    protected void onResume() {
        super.onResume();
        bottomNav.setSelectedItemId(R.id.m2_nav_ordenes);
        cargarListaOrdenes();
    }

    private void precargarDatosBasePerfil() {
        M2PymeBD.PerfilPyme perfil = bd.obtenerPerfil(usuarioActivo);
        txtDireccion.setText(perfil.direccionBase);
        txtFecha.setText(M2PymeBD.fechaActual());
        seleccionarEnSpinner(spnSector, perfil.sector);
    }

    private void procesarExtrasCotizacion() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("cot_materiales")) {
            int cotId = intent.getIntExtra("cot_id", -1);
            idCotizacionOrigen = cotId > 0 ? cotId : null;
            txtMateriales.setText(intent.getStringExtra("cot_materiales"));
            double kg = intent.getDoubleExtra("cot_kilos", 0.0);
            double val = intent.getDoubleExtra("cot_valor", 0.0);
            txtKilos.setText(String.format(Locale.US, "%.1f", kg));
            txtValor.setText(String.format(Locale.US, "%.2f", val));
            txtModo.setText("Cargada desde Cotización #" + cotId + " — elige Única o Recurrente");
        }
    }

    private void guardarOActualizarOrden() {
        String materiales = txtMateriales.getText().toString().trim();
        String kilosStr = txtKilos.getText().toString().trim().replace(",", ".");
        String valorStr = txtValor.getText().toString().trim().replace(",", ".");
        String direccion = txtDireccion.getText().toString().trim();
        String fecha = txtFecha.getText().toString().trim();

        if (materiales.isEmpty()) {
            txtMateriales.setError("Indique los materiales a retirar");
            return;
        }
        if (kilosStr.isEmpty()) {
            txtKilos.setError("Ingrese el peso aproximado en kg");
            return;
        }
        if (direccion.isEmpty()) {
            txtDireccion.setError("Ingrese la dirección de retiro");
            return;
        }
        if (spnSector.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione un sector de Guayaquil", Toast.LENGTH_SHORT).show();
            return;
        }
        if (fecha.isEmpty()) {
            txtFecha.setError("Seleccione una fecha de retiro");
            return;
        }

        double kilos;
        double valor;
        try {
            kilos = Double.parseDouble(kilosStr);
            valor = valorStr.isEmpty() ? kilos * 0.25 : Double.parseDouble(valorStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Revise los valores numéricos de peso y monto", Toast.LENGTH_SHORT).show();
            return;
        }
        if (kilos <= 0) {
            txtKilos.setError("El peso debe ser mayor a 0");
            return;
        }

        boolean esRecurrente = rbRecurrente.isChecked();
        String tipoOrden = esRecurrente ? "Recurrente" : "Única";
        String frecuencia = esRecurrente ? spnFrecuencia.getSelectedItem().toString() : "Única";
        String sector = spnSector.getSelectedItem().toString();
        String horario = spnHorario.getSelectedItem().toString();

        if (idOrdenEditando > 0) {
            bd.actualizarOrden(idOrdenEditando, tipoOrden, frecuencia, materiales, kilos, valor,
                    direccion, sector, fecha, horario);
            Toast.makeText(this, "Orden #" + idOrdenEditando + " actualizada", Toast.LENGTH_SHORT).show();
        } else {
            long idNueva = bd.insertarOrden(usuarioActivo, idCotizacionOrigen, tipoOrden, frecuencia,
                    materiales, kilos, valor, direccion, sector, fecha, horario);
            Toast.makeText(this, "Orden #" + idNueva + " (" + tipoOrden + ") enviada a Recolectores",
                    Toast.LENGTH_SHORT).show();
        }

        limpiarFormulario();
        cargarListaOrdenes();
    }

    private void cargarOrdenEnFormulario(M2PymeBD.OrdenPyme o) {
        idOrdenEditando = o.id;
        idCotizacionOrigen = o.idCotizacion;
        txtTituloForm.setText("Editando Orden #" + o.id);
        txtModo.setText("Modifica los campos y presiona \"Actualizar Orden\"");
        btnGuardar.setText("Actualizar Orden");

        if ("Recurrente".equals(o.tipoOrden)) {
            rbRecurrente.setChecked(true);
            panelFrecuencia.setVisibility(View.VISIBLE);
            seleccionarEnSpinner(spnFrecuencia, o.frecuencia);
        } else {
            rbUnica.setChecked(true);
            panelFrecuencia.setVisibility(View.GONE);
        }

        txtMateriales.setText(o.materialesDetalle);
        txtKilos.setText(String.format(Locale.US, "%.1f", o.totalKg));
        txtValor.setText(String.format(Locale.US, "%.2f", o.valorEstimado));
        txtDireccion.setText(o.direccion);
        seleccionarEnSpinner(spnSector, o.sector);
        txtFecha.setText(o.fechaRetiro);
        seleccionarEnSpinner(spnHorario, o.horario);
        if (scrollView != null) {
            scrollView.smoothScrollTo(0, 0);
        }
        Toast.makeText(this, "Orden #" + o.id + " cargada para editar", Toast.LENGTH_SHORT).show();
    }

    private void limpiarFormulario() {
        idOrdenEditando = -1;
        idCotizacionOrigen = null;
        txtTituloForm.setText("Generar Orden de Retiro PYME");
        txtModo.setText("Modo: Nueva orden (se envía al módulo Recolectores)");
        btnGuardar.setText("Registrar Orden");
        rbUnica.setChecked(true);
        panelFrecuencia.setVisibility(View.GONE);
        txtMateriales.setText("");
        txtKilos.setText("");
        txtValor.setText("");
        precargarDatosBasePerfil();
    }

    private void seleccionarEnSpinner(Spinner spinner, String valor) {
        if (valor == null) return;
        for (int i = 0; i < spinner.getCount(); i++) {
            if (valor.equalsIgnoreCase(spinner.getItemAtPosition(i).toString())) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void cargarListaOrdenes() {
        contenedorLista.removeAllViews();
        List<M2PymeBD.OrdenPyme> ordenes = bd.obtenerOrdenes(usuarioActivo, "Todas");
        txtTituloLista.setText("Mis Órdenes de Retiro (" + ordenes.size() + ")");

        if (ordenes.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("No hay órdenes registradas todavía.");
            tv.setTextColor(ContextCompat.getColor(this, R.color.gris_neutro));
            contenedorLista.addView(tv);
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
            lp.bottomMargin = (int) (10 * d);
            card.setLayoutParams(lp);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (12 * d);
            box.setPadding(pad, pad, pad, pad);

            String tipoBadge = "Recurrente".equals(o.tipoOrden)
                    ? "Recurrente (" + o.frecuencia + ")" : "Única";

            TextView titulo = new TextView(this);
            titulo.setText("Orden #" + o.id + " • " + tipoBadge + " • [" + o.estado + "]");
            titulo.setTypeface(null, Typeface.BOLD);
            titulo.setTextSize(14f);
            titulo.setTextColor(obtenerColorEstado(o.estado));
            box.addView(titulo);

            TextView detalle = new TextView(this);
            detalle.setText(String.format(Locale.US,
                    "Materiales: %s\nPeso: %.1f kg | Valor est.: $%.2f\nDirección: %s (%s)\nFecha: %s | Horario: %s",
                    o.materialesDetalle, o.totalKg, o.valorEstimado,
                    o.direccion, o.sector, o.fechaRetiro, o.horario));
            detalle.setTextColor(ContextCompat.getColor(this, R.color.texto_oscuro));
            detalle.setTextSize(12f);
            detalle.setPadding(0, (int) (4 * d), 0, (int) (8 * d));
            box.addView(detalle);

            // Fila 1 de acciones: Editar + Pausar/Reanudar (recurrente) + Cancelar
            if (!"Completada".equals(o.estado)) {
                LinearLayout fila1 = new LinearLayout(this);
                fila1.setOrientation(LinearLayout.HORIZONTAL);

                Button btnEdit = crearBotonAccion("Editar", R.color.azul_accion, d);
                btnEdit.setOnClickListener(v -> cargarOrdenEnFormulario(o));
                fila1.addView(btnEdit);

                if ("Recurrente".equals(o.tipoOrden) && !"Cancelada".equals(o.estado)) {
                    boolean pausada = "Pausada".equals(o.estado);
                    Button btnPausa = crearBotonAccion(pausada ? "Reanudar" : "Pausar",
                            R.color.naranja_editar, d);
                    btnPausa.setOnClickListener(v -> {
                        String nuevo = pausada ? "Pendiente" : "Pausada";
                        bd.cambiarEstadoOrden(o.id, nuevo);
                        Toast.makeText(this, "Orden #" + o.id + " → " + nuevo, Toast.LENGTH_SHORT).show();
                        cargarListaOrdenes();
                    });
                    fila1.addView(btnPausa);
                }

                if (!"Cancelada".equals(o.estado)) {
                    Button btnCancelar = crearBotonAccion("Cancelar", R.color.rojo_eliminar, d);
                    btnCancelar.setOnClickListener(v -> {
                        bd.cambiarEstadoOrden(o.id, "Cancelada");
                        Toast.makeText(this, "Orden #" + o.id + " cancelada", Toast.LENGTH_SHORT).show();
                        cargarListaOrdenes();
                    });
                    fila1.addView(btnCancelar);
                } else {
                    Button btnEliminar = crearBotonAccion("Eliminar", R.color.rojo_eliminar, d);
                    btnEliminar.setOnClickListener(v -> {
                        bd.eliminarOrden(o.id);
                        Toast.makeText(this, "Orden #" + o.id + " eliminada", Toast.LENGTH_SHORT).show();
                        cargarListaOrdenes();
                    });
                    fila1.addView(btnEliminar);
                }
                box.addView(fila1);

                // Botón para confirmar retiro (flujo Recolector -> genera Certificado y Liquidación)
                if ("Pendiente".equals(o.estado) || "En curso".equals(o.estado)) {
                    Button btnCompletar = new Button(this);
                    btnCompletar.setText("✓ Confirmar Retiro Completado (Emite Certificado y Liquidación)");
                    btnCompletar.setTextSize(11f);
                    btnCompletar.setTextColor(ContextCompat.getColor(this, R.color.white));
                    btnCompletar.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.verde_primario));
                    LinearLayout.LayoutParams lpC = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lpC.topMargin = (int) (6 * d);
                    btnCompletar.setLayoutParams(lpC);
                    btnCompletar.setOnClickListener(v -> new AlertDialog.Builder(this)
                            .setTitle("Confirmar Retiro Completado")
                            .setMessage("Al confirmar el retiro de la Orden #" + o.id
                                    + " se emitirán automáticamente:\n• Certificado de Reciclaje PDF\n• Liquidación por $"
                                    + String.format(Locale.US, "%.2f", o.valorEstimado))
                            .setPositiveButton("Confirmar", (dialog, which) -> {
                                bd.completarOrdenYGenerarDocumentos(o.id);
                                Toast.makeText(this, "Retiro completado: Certificado y Liquidación generados",
                                        Toast.LENGTH_LONG).show();
                                cargarListaOrdenes();
                            })
                            .setNegativeButton("Cancelar", null)
                            .show());
                    box.addView(btnCompletar);
                }
            } else {
                TextView ok = new TextView(this);
                ok.setText("✓ Retiro verificado — Certificado y Liquidación disponibles en Cert./Liq.");
                ok.setTextColor(ContextCompat.getColor(this, R.color.verde_primario));
                ok.setTextSize(11f);
                ok.setTypeface(null, Typeface.BOLD);
                box.addView(ok);
            }

            card.addView(box);
            contenedorLista.addView(card);
        }
    }

    private Button crearBotonAccion(String texto, int colorRes, float density) {
        Button b = new Button(this);
        b.setText(texto);
        b.setTextSize(11f);
        b.setTextColor(ContextCompat.getColor(this, R.color.white));
        b.setBackgroundTintList(ContextCompat.getColorStateList(this, colorRes));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = (int) (4 * density);
        b.setLayoutParams(lp);
        return b;
    }

    private int obtenerColorEstado(String estado) {
        if ("Completada".equals(estado)) return ContextCompat.getColor(this, R.color.verde_primario);
        if ("Pausada".equals(estado)) return ContextCompat.getColor(this, R.color.naranja_editar);
        if ("Cancelada".equals(estado)) return ContextCompat.getColor(this, R.color.rojo_eliminar);
        return ContextCompat.getColor(this, R.color.verde_oscuro);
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
