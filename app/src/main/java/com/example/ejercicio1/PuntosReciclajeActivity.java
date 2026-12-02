package com.example.ejercicio1;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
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

/**
 * Módulo 3 (Parte A): Puntos de Reciclaje.
 * - Administrador: Registra nuevos puntos, ve todos los puntos en pantalla y navega
 *   a BuscarPuntoActivity para Buscar/Actualizar/Eliminar.
 * - Usuario común: Solo puede Buscar por ID y Ver los puntos en modo solo consulta.
 */
public class PuntosReciclajeActivity extends AppCompatActivity {

    CardView cardRegistroPuntoAdmin, cardConsultaPuntoUsuario;
    EditText txtNombrePunto, txtDireccionPunto, txtHorarioPunto, txtIdConsultaPunto;
    Spinner spnSectorPunto, spnMaterialPunto;
    CheckBox chkPuntoActivo;
    LinearLayout layoutListaPuntos;
    TextView tvSinPuntos, tvSubtituloListaPuntos;
    Button btnGuardarPunto, btnIrBuscarPunto, btnLimpiarPunto, btnRegresarPunto,
            btnBuscarPuntoUsuario, btnRegresarConsultaUsuario;

    DatabaseHelper dbHelper;
    boolean esAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_puntos_reciclaje);

        dbHelper = new DatabaseHelper(this);
        esAdmin = MainActivity.esAdministrador(this);

        Toolbar toolbar = findViewById(R.id.toolbarPuntos);
        setSupportActionBar(toolbar);

        cardRegistroPuntoAdmin = findViewById(R.id.cardRegistroPuntoAdmin);
        cardConsultaPuntoUsuario = findViewById(R.id.cardConsultaPuntoUsuario);

        txtNombrePunto = findViewById(R.id.txtNombrePunto);
        txtDireccionPunto = findViewById(R.id.txtDireccionPunto);
        txtHorarioPunto = findViewById(R.id.txtHorarioPunto);
        txtIdConsultaPunto = findViewById(R.id.txtIdConsultaPunto);

        spnSectorPunto = findViewById(R.id.spnSectorPunto);
        spnMaterialPunto = findViewById(R.id.spnMaterialPunto);
        chkPuntoActivo = findViewById(R.id.chkPuntoActivo);

        layoutListaPuntos = findViewById(R.id.layoutListaPuntos);
        tvSinPuntos = findViewById(R.id.tvSinPuntos);
        tvSubtituloListaPuntos = findViewById(R.id.tvSubtituloListaPuntos);

        btnGuardarPunto = findViewById(R.id.btnGuardarPunto);
        btnIrBuscarPunto = findViewById(R.id.btnIrBuscarPunto);
        btnLimpiarPunto = findViewById(R.id.btnLimpiarPunto);
        btnRegresarPunto = findViewById(R.id.btnRegresarPunto);
        btnBuscarPuntoUsuario = findViewById(R.id.btnBuscarPuntoUsuario);
        btnRegresarConsultaUsuario = findViewById(R.id.btnRegresarConsultaUsuario);

        if (esAdmin) {
            cardRegistroPuntoAdmin.setVisibility(View.VISIBLE);
            cardConsultaPuntoUsuario.setVisibility(View.GONE);
            tvSubtituloListaPuntos.setText("Toque un punto para buscarlo, actualizarlo o eliminarlo");
        } else {
            cardRegistroPuntoAdmin.setVisibility(View.GONE);
            cardConsultaPuntoUsuario.setVisibility(View.VISIBLE);
            tvSubtituloListaPuntos.setText("Toque un punto para ver todos sus detalles");
        }

        mostrarPuntosEnPantalla();

        // CREATE (Solo Admin)
        btnGuardarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!validarCamposPunto()) {
                    return;
                }

                String nombre = txtNombrePunto.getText().toString().trim();
                String direccion = txtDireccionPunto.getText().toString().trim();
                String sector = spnSectorPunto.getSelectedItem().toString();
                String material = spnMaterialPunto.getSelectedItem().toString();
                String horario = txtHorarioPunto.getText().toString().trim();
                int activo = chkPuntoActivo.isChecked() ? 1 : 0;

                long idNuevo = dbHelper.insertarPunto(nombre, direccion, sector, material, horario, activo);
                if (idNuevo != -1) {
                    Toast.makeText(PuntosReciclajeActivity.this,
                            "Punto #" + idNuevo + " registrado correctamente",
                            Toast.LENGTH_LONG).show();
                    limpiarCampos();
                    mostrarPuntosEnPantalla();
                } else {
                    Toast.makeText(PuntosReciclajeActivity.this,
                            "Error al guardar el punto", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Ir a pantalla separada Buscar / Actualizar / Eliminar (Solo Admin)
        btnIrBuscarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(PuntosReciclajeActivity.this, BuscarPuntoActivity.class));
            }
        });

        btnLimpiarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                limpiarCampos();
                Toast.makeText(PuntosReciclajeActivity.this, "Campos limpios", Toast.LENGTH_SHORT).show();
            }
        });

        btnRegresarPunto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Consulta por ID (Solo Usuario común)
        btnBuscarPuntoUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String idTxt = txtIdConsultaPunto.getText().toString().trim();
                if (idTxt.isEmpty()) {
                    Toast.makeText(PuntosReciclajeActivity.this,
                            "Ingrese el ID del punto a buscar", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    int id = Integer.parseInt(idTxt);
                    mostrarDetallePuntoModal(id);
                } catch (NumberFormatException e) {
                    Toast.makeText(PuntosReciclajeActivity.this, "ID inválido", Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnRegresarConsultaUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarPuntosEnPantalla();
    }

    private void mostrarPuntosEnPantalla() {
        layoutListaPuntos.removeAllViews();

        Cursor cursor = dbHelper.obtenerTodosPuntos();
        int cantidad = 0;
        try {
            while (cursor.moveToNext()) {
                cantidad++;
                final int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                String nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
                String direccion = cursor.getString(cursor.getColumnIndexOrThrow("direccion"));
                String sector = cursor.getString(cursor.getColumnIndexOrThrow("sector"));
                String material = cursor.getString(cursor.getColumnIndexOrThrow("tipo_material"));
                String horario = cursor.getString(cursor.getColumnIndexOrThrow("horario"));
                int activo = cursor.getInt(cursor.getColumnIndexOrThrow("activo"));
                String estado = activo == 1 ? "Activo" : "Inactivo";

                CardView itemCard = new CardView(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, 0, 20);
                itemCard.setLayoutParams(params);
                itemCard.setCardBackgroundColor(Color.WHITE);
                itemCard.setRadius(24f);
                itemCard.setCardElevation(4f);

                TextView tvItem = new TextView(this);
                tvItem.setPadding(32, 24, 32, 24);
                tvItem.setTextColor(Color.parseColor("#1B262C"));
                tvItem.setTextSize(14f);
                tvItem.setLineSpacing(6f, 1.0f);
                tvItem.setText(
                        "ID #" + id + "  •  " + nombre + " (" + estado + ")\n"
                                + "Sector: " + sector + "  |  Material: " + material + "\n"
                                + "Dir.: " + direccion + "  |  Horario: " + horario
                );

                itemCard.addView(tvItem);
                itemCard.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (esAdmin) {
                            Intent intent = new Intent(PuntosReciclajeActivity.this, BuscarPuntoActivity.class);
                            intent.putExtra("id_punto", id);
                            startActivity(intent);
                        } else {
                            mostrarDetallePuntoModal(id);
                        }
                    }
                });

                layoutListaPuntos.addView(itemCard);
            }
        } finally {
            cursor.close();
        }

        tvSinPuntos.setVisibility(cantidad == 0 ? View.VISIBLE : View.GONE);
    }

    private void mostrarDetallePuntoModal(int id) {
        Cursor cursor = dbHelper.buscarPuntoPorId(id);
        try {
            if (cursor.moveToFirst()) {
                String nombre = cursor.getString(cursor.getColumnIndexOrThrow("nombre"));
                String direccion = cursor.getString(cursor.getColumnIndexOrThrow("direccion"));
                String sector = cursor.getString(cursor.getColumnIndexOrThrow("sector"));
                String material = cursor.getString(cursor.getColumnIndexOrThrow("tipo_material"));
                String horario = cursor.getString(cursor.getColumnIndexOrThrow("horario"));
                String estado = cursor.getInt(cursor.getColumnIndexOrThrow("activo")) == 1 ? "Activo" : "Inactivo";

                String detalle = "ID: #" + id + "\n"
                        + "Nombre: " + nombre + "\n"
                        + "Dirección: " + direccion + "\n"
                        + "Sector: " + sector + "\n"
                        + "Material: " + material + "\n"
                        + "Horario: " + horario + "\n"
                        + "Estado: " + estado;

                new AlertDialog.Builder(this)
                        .setTitle("Detalle del Punto de Reciclaje")
                        .setMessage(detalle)
                        .setPositiveButton("Cerrar", null)
                        .show();
            } else {
                Toast.makeText(this, "No existe un punto con ID " + id, Toast.LENGTH_SHORT).show();
            }
        } finally {
            cursor.close();
        }
    }

    private boolean validarCamposPunto() {
        if (txtNombrePunto.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Ingrese el nombre del punto", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtDireccionPunto.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Ingrese la dirección del punto", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnSectorPunto.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione un sector", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (spnMaterialPunto.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Seleccione el tipo de material aceptado", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (txtHorarioPunto.getText().toString().trim().isEmpty()) {
            Toast.makeText(this, "Ingrese el horario de atención", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void limpiarCampos() {
        txtNombrePunto.setText("");
        txtDireccionPunto.setText("");
        txtHorarioPunto.setText("");
        spnSectorPunto.setSelection(0);
        spnMaterialPunto.setSelection(0);
        chkPuntoActivo.setChecked(true);
        txtNombrePunto.requestFocus();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.menu_registro) {
            startActivity(new Intent(this, Registro.class));
            return true;
        } else if (id == R.id.menu_gestion_usuarios) {
            MainActivity.abrirGestionUsuariosSiEsAdmin(this);
            return true;
        } else if (id == R.id.menu_puntos) {
            return true;
        } else if (id == R.id.menu_recolecciones) {
            startActivity(new Intent(this, RecoleccionesActivity.class));
            return true;
        } else if (id == R.id.menu_acerca_de) {
            startActivity(new Intent(this, AcercaDe.class));
            return true;
        } else if (id == R.id.menu_salir) {
            finishAffinity();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
